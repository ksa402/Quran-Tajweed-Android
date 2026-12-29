/** Shared by the tools: a catalog entry and its files as a running engine, on Node. */
import { readFileSync } from "node:fs";
import { gunzipSync } from "node:zlib";
import * as ort from "onnxruntime-node";
import { createVoiceEngine, engineOf, parseReference } from "../voice-engine.js";

export function reference(engine: number): any {
  const file = new URL(`../../android-app/app/src/main/assets/tilawa/${engine >= 2 ? "ref-v6-45" : "ref-v3"}.bin`, import.meta.url);
  return parseReference(engine, JSON.parse(gunzipSync(readFileSync(file)).toString("utf8")));
}

async function backend(path: string, threads?: number): Promise<any> {
  const s = await ort.InferenceSession.create(path, threads ? { intraOpNumThreads: threads, interOpNumThreads: threads } : {});
  return {
    name: "onnxruntime-node",
    async run(feeds: any) {
      const f: any = {};
      for (const k in feeds) f[k] = new ort.Tensor(feeds[k].type, feeds[k].data, feeds[k].dims);
      return (await s.run(f)) as any;
    },
    async release() {},
  };
}

export async function loadEngine(entryPath: string, modelPath: string, verifierPath?: string, threads?: number) {
  const entry = JSON.parse(readFileSync(entryPath, "utf8"));
  const ref = reference(engineOf(entry));
  return { entry, reference: ref, engine: createVoiceEngine(entry, ref, await backend(modelPath, threads), verifierPath ? await backend(verifierPath, threads) : null) };
}
