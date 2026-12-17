import { createEngine, loadReferenceIndex } from "./tilawa-core/index.js";
import { createWordVerifier } from "./tilawa-core/runtime/word-verifier.js";
import { pronunciationPolicy } from "./pronunciation-policy.js";
import { BUNDLED_PHRASES } from "./tilawa-core/tilawa.js";
import type { InferenceBackend, LoadedModel, StateSpec, Tensor } from "./tilawa-core/runtime/model.js";
import type { TilawaSession } from "./tilawa-core/session.js";
import type { ReferenceIndex } from "./tilawa-core/engine/index.js";
import { RecitationGuard } from "./recitation-guard.js";

declare global {
  interface Window {
    AndroidTilawa?: {
      getRefChunkCount(): number;
      getRefChunk(index: number): string;
      resetInferenceStates(stateSpecsJson: string): string;
      runStep(xB64: string, dimsJson: string): string;
      /** Catalog entry (models/models.json) of the model Kotlin loaded, plus `verifierReady`. */
      getModelSpec(): string;
      runVerifier(fbankB64: string, dimsJson: string): string;
      onEngineEvent(eventJson: string): void;
      onHostReady(): void;
      onSessionReady(): void;
      onHostError(message: string): void;
    };
    TilawaHost?: typeof TilawaHost;
  }
}

function bytesToBase64(bytes: Uint8Array): string {
  let binary = "";
  const chunk = 0x8000;
  for (let i = 0; i < bytes.length; i += chunk) {
    binary += String.fromCharCode(...bytes.subarray(i, Math.min(i + chunk, bytes.length)));
  }
  return btoa(binary);
}

function base64ToBytes(b64: string): Uint8Array {
  const binary = atob(b64);
  const len = binary.length;
  const out = new Uint8Array(len);
  for (let i = 0; i < len; i++) {
    out[i] = binary.charCodeAt(i);
  }
  return out;
}

function decodeTensor(raw: { type: string; dims: number[]; b64: string }): Tensor {
  const bytes = base64ToBytes(raw.b64);
  if (raw.type === "int64") {
    return {
      type: "int64",
      dims: raw.dims,
      data: new BigInt64Array(bytes.buffer, bytes.byteOffset, bytes.byteLength / 8),
    };
  }
  return {
    type: "float32",
    dims: raw.dims,
    data: new Float32Array(bytes.buffer, bytes.byteOffset, bytes.byteLength / 4),
  };
}

let engine: ReturnType<typeof createEngine> | null = null;
let session: TilawaSession | null = null;
let unsubscribe: ((flush: boolean) => void) | null = null;
let initPromise: Promise<void> | null = null;
let activeStateSpecs: StateSpec[] = [];
let referenceIndex: ReferenceIndex | null = null;
/** The model (and verifier) `engine` was made for; it is rebuilt when the app switches version. */
let engineKey = "";
let hasVerifier = false;

/** Engine events go to the app through the recitation guard (see recitation-guard.ts). */
function subscribeGuarded(s: TilawaSession, surah: number | null): (flush: boolean) => void {
  const guard = new RecitationGuard(referenceIndex!.words, { surah, phonemes: referenceIndex!.phonemes });
  const send = (events: unknown[]) => {
    for (const e of events) {
      try {
        window.AndroidTilawa?.onEngineEvent(JSON.stringify(e));
      } catch (_) {}
    }
  };
  const off = s.subscribe((ev) => {
    let out;
    try {
      out = guard.push(ev);
    } catch (_) {
      out = [ev];
    }
    send(out);
  });
  return (flush) => {
    off();
    // Mistakes decided when the session ended (the last words before the reader stopped).
    if (flush) send(guard.end());
  };
}

function createNativeOrtBackend(stateSpecs: StateSpec[]): InferenceBackend {
  const dummyStateTensor: Tensor = { type: "float32", data: new Float32Array(0), dims: [0] };
  return {
    name: "onnxruntime-android",
    async run(feeds: Record<string, Tensor>): Promise<Record<string, Tensor>> {
      const bridge = window.AndroidTilawa;
      if (!bridge) throw new Error("AndroidTilawa bridge unavailable");
      const x = feeds.x;
      if (!x) throw new Error("Missing x input tensor");
      const xBytes = new Uint8Array(x.data.buffer, x.data.byteOffset, x.data.byteLength);
      const xB64 = bytesToBase64(xBytes);
      const responseStr = bridge.runStep(xB64, JSON.stringify(Array.from(x.dims)));
      const parsed = JSON.parse(responseStr) as {
        error?: string;
        outputs?: Record<string, { type: string; dims: number[]; b64: string }>;
      };
      if (parsed.error) {
        throw new Error(parsed.error);
      }
      const result: Record<string, Tensor> = {};
      for (const [k, v] of Object.entries(parsed.outputs || {})) {
        result[k] = decodeTensor(v);
      }
      // Listener only passes new_* states back to feeds; real state tensors live natively in Kotlin
      for (const s of stateSpecs) {
        result[`new_${s.name}`] = dummyStateTensor;
      }
      return result;
    },
    async release(): Promise<void> {
      // Managed natively by Kotlin OrtSession
    },
  };
}

function parseOutputs(json: string): Record<string, Tensor> {
  const parsed = JSON.parse(json) as { error?: string; outputs?: Record<string, { type: string; dims: number[]; b64: string }> };
  if (parsed.error) throw new Error(parsed.error);
  const out: Record<string, Tensor> = {};
  for (const [k, v] of Object.entries(parsed.outputs || {})) out[k] = decodeTensor(v);
  return out;
}

/** The word verifier runs in Kotlin too. A failed run means "nothing found", never a stopped session. */
const verifierBackend: InferenceBackend = {
  name: "onnxruntime-android",
  async run(feeds) {
    try {
      const x = feeds.fbank;
      const bytes = new Uint8Array(x.data.buffer, x.data.byteOffset, x.data.byteLength);
      return parseOutputs(window.AndroidTilawa!.runVerifier(bytesToBase64(bytes), JSON.stringify(Array.from(x.dims))));
    } catch (err) {
      console.error("Word verifier", err);
      return {};
    }
  },
  async release() {},
};

const TilawaHost = {
  async init(): Promise<void> {
    if (initPromise) await initPromise.catch(() => {});
    initPromise = (async () => {
      const bridge = window.AndroidTilawa;
      if (!bridge) throw new Error("AndroidTilawa bridge unavailable");
      const spec = JSON.parse(bridge.getModelSpec());
      const key = `${spec.modelId}@${spec.version}+${spec.verifierReady ? spec.verifier.id : ""}`;
      if (engine && key === engineKey) return;

      if (!referenceIndex) {
        const chunkCount = bridge.getRefChunkCount();
        if (chunkCount <= 0) throw new Error("Failed to read ref-v3.json chunks");
        const parts: string[] = [];
        for (let i = 0; i < chunkCount; i++) parts.push(bridge.getRefChunk(i));
        referenceIndex = loadReferenceIndex(JSON.parse(parts.join("")));
      }

      activeStateSpecs = spec.manifest.states;
      hasVerifier = Boolean(spec.verifierReady);
      const model: LoadedModel = {
        manifest: spec.manifest,
        backend: createNativeOrtBackend(activeStateSpecs),
        supported: spec.supported,
        ...(hasVerifier && { wordVerifier: createWordVerifier({ ...spec.verifier, base: "" }, verifierBackend) }),
      };
      engine = createEngine({
        reference: referenceIndex,
        phrases: BUNDLED_PHRASES,
        model,
        info: { modelRelease: spec.version, modelSha256: spec.sha256, tier: "full", backend: "onnxruntime-android" },
      });
      engineKey = key;
    })();
    return initPromise;
  },

  async startSurah(surah: number, fromAyah: number, toAyah: number, checkLetters: boolean = false): Promise<void> {
    try {
      await this.init();
      await this.stopSession();
      if (!engine) return;

      const resetRes = JSON.parse(
        window.AndroidTilawa?.resetInferenceStates(JSON.stringify(activeStateSpecs)) || "{}"
      ) as { error?: string };
      if (resetRes.error) throw new Error(resetRes.error);

      session = engine.startMemorization(
        { surah, fromAyah, toAyah },
        {
          confirm: { after: "next-word" },
          minConfidence: 0.3,
          countSelfCorrections: false,
          ...(checkLetters && hasVerifier && { pronunciation: pronunciationPolicy }),
        }
      );
      unsubscribe = subscribeGuarded(session, surah);
      window.AndroidTilawa?.onSessionReady();
    } catch (err) {
      window.AndroidTilawa?.onHostError(String(err));
    }
  },

  async startFree(checkLetters: boolean = false): Promise<void> {
    try {
      await this.init();
      await this.stopSession();
      if (!engine) return;

      const resetRes = JSON.parse(
        window.AndroidTilawa?.resetInferenceStates(JSON.stringify(activeStateSpecs)) || "{}"
      ) as { error?: string };
      if (resetRes.error) throw new Error(resetRes.error);

      session = engine.startFreeRecitation({
        confirm: { after: "next-word" },
        minConfidence: 0.3,
        countSelfCorrections: false,
        ...(checkLetters && hasVerifier && { pronunciation: pronunciationPolicy }),
      });
      unsubscribe = subscribeGuarded(session, null);
      window.AndroidTilawa?.onSessionReady();
    } catch (err) {
      window.AndroidTilawa?.onHostError(String(err));
    }
  },

  pushPcm16Base64(b64: string, sampleRate: number = 16000): void {
    if (!session) return;
    const bytes = base64ToBytes(b64);
    const view = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
    const count = bytes.byteLength >> 1;
    const pcm = new Float32Array(count);
    for (let i = 0; i < count; i++) {
      pcm[i] = view.getInt16(i * 2, true) / 32768.0;
    }
    session.pushAudio(pcm, sampleRate).catch((err) => {
      window.AndroidTilawa?.onHostError(String(err));
    });
  },

  async stopSession(): Promise<void> {
    const off = unsubscribe;
    unsubscribe = null;
    if (session) {
      const s = session;
      session = null;
      // end() decides every open mistake, so keep listening until it is done.
      try {
        await s.end();
      } catch (_) {}
      off?.(true);
      try {
        s.dispose();
      } catch (_) {}
    }
  },
};

window.TilawaHost = TilawaHost;
window.AndroidTilawa?.onHostReady();
