/**
 * One way to start any Tilawa version of the catalog (models/models.json). Its `engine` field says which engine runs it:
 *
 *   1  tilawa-core/  v2 and v3: one large model; the word verifier only adds letter checks and is optional.
 *   2  tilawa-v6/    v6: a small streaming model that always needs its own verifier and confirmation gate.
 *
 * Both give the same sessions and events, so everything after them (guard, app) is shared.
 */
import { createEngine as createEngineV3, loadReferenceIndex as loadReferenceV3 } from "./tilawa-core/index.js";
import { BUNDLED_PHRASES } from "./tilawa-core/tilawa.js";
import { createWordVerifier } from "./tilawa-core/runtime/word-verifier.js";
import type { TilawaSession } from "./tilawa-core/session.js";
import type { ReferenceIndex } from "./tilawa-core/engine/index.js";
import type { InferenceBackend, StateSpec, Tensor } from "./tilawa-core/runtime/model.js";
import { createEngine as createEngineV6 } from "./tilawa-v6/session.js";
import { loadReferenceIndex as loadReferenceV6 } from "./tilawa-v6/engine/index.js";
import { createV6Verifier } from "./tilawa-v6/runtime/v6-verifier.js";
import phrasesV6 from "./tilawa-v6/engine/phrases-v1.json";

/** The highest `engine` this build can run. The app and the site skip newer entries. */
export const ENGINE_LEVEL = 2;

export interface VoiceEngine {
  startMemorization(passage: { surah: number; fromAyah: number; toAyah: number }, policy?: object): TilawaSession;
  startFreeRecitation(policy?: object): TilawaSession;
}

export const engineOf = (entry: any): number => entry.engine ?? 1;

/** The Quran in the engine's own phonemes. The words are the same in both, their phonemes are not. */
export const parseReference = (engine: number, json: unknown): ReferenceIndex =>
  engine >= 2 ? (loadReferenceV6(json as never) as unknown as ReferenceIndex) : loadReferenceV3(json as never);

/** The streaming states of a model: input name, the output that replaces it, shape and type. */
export function statesOf(entry: any): (StateSpec & { out: string })[] {
  const m = entry.manifest;
  if (engineOf(entry) < 2) return m.states.map((s: StateSpec) => ({ ...s, out: `new_${s.name}` }));
  // Inputs are the features then the states; outputs are the four heads then the states, in the same order.
  return m.stateShapes.map((shape: number[], i: number) => ({
    name: m.inputNames[i + 1], out: m.outputNames[i + 4], shape, dtype: m.stateDtypes[i] ?? "float32",
  }));
}

/** One silent step, so the first real one is not slow. */
export function warmupFeeds(entry: any): Record<string, Tensor> {
  const m = entry.manifest, v6 = engineOf(entry) >= 2;
  const frames = v6 ? m.inputWindow10ms : m.window;
  const feeds: Record<string, Tensor> = {
    [v6 ? "fbank" : "x"]: { type: "float32", data: new Float32Array(frames * 80).fill(v6 ? -15 : m.fbank.padValue), dims: [1, frames, 80] },
  };
  for (const s of statesOf(entry)) {
    const n = s.shape.reduce((a, b) => a * b, 1);
    feeds[s.name] = { type: s.dtype, data: s.dtype === "int64" ? new BigInt64Array(n) : new Float32Array(n), dims: s.shape };
  }
  return feeds;
}

export function createVoiceEngine(entry: any, reference: ReferenceIndex, backend: InferenceBackend, verifier: InferenceBackend | null): VoiceEngine {
  if (engineOf(entry) >= 2) {
    if (!verifier) throw new Error(`${entry.name} needs its verifier`);
    return createEngineV6({
      reference: reference as never,
      phrases: phrasesV6 as never,
      model: {
        manifest: entry.manifest, backend: backend as never, supported: entry.supported, gate: entry.gate, shift10ms: entry.manifest.shift10ms,
        verifier: createV6Verifier(entry.verifier.manifest, verifier as never),
      },
      requireVerifier: true,
      info: { modelRelease: entry.version, modelSha256: entry.sha256, tier: "lite", backend: backend.name },
    }) as unknown as VoiceEngine;
  }
  return createEngineV3({
    reference,
    phrases: BUNDLED_PHRASES,
    model: {
      manifest: entry.manifest, backend, supported: entry.supported,
      ...(verifier && { wordVerifier: createWordVerifier({ ...entry.verifier, base: "" }, verifier) }),
    },
    info: { modelRelease: entry.version, modelSha256: entry.sha256, tier: "full", backend: backend.name },
  }) as unknown as VoiceEngine;
}
