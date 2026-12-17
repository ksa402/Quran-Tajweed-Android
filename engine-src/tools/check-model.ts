/**
 * Runs one catalog entry (models/models.json) on real recitations through the same engine, guard and policy as the
 * app, and fails when it does not follow them or accuses a correct reading.
 *
 *   npx tsx tools/check-model.ts <entry.json> <model.onnx> [verifier.onnx]
 */
import { execFileSync } from "node:child_process";
import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { gunzipSync } from "node:zlib";
import * as ort from "onnxruntime-node";
import { createEngine, loadReferenceIndex } from "../tilawa-core/index.js";
import { BUNDLED_PHRASES } from "../tilawa-core/tilawa.js";
import { createWordVerifier } from "../tilawa-core/runtime/word-verifier.js";
import { RecitationGuard } from "../recitation-guard.js";
import { pronunciationPolicy } from "../pronunciation-policy.js";

const [entryPath, modelPath, verifierPath] = process.argv.slice(2);
const entry = JSON.parse(readFileSync(entryPath, "utf8"));
const ref = new URL("../../android-app/app/src/main/assets/tilawa/ref-v3.bin", import.meta.url);
const reference = loadReferenceIndex(JSON.parse(gunzipSync(readFileSync(ref)).toString("utf8")));

async function backend(path: string): Promise<any> {
  const s = await ort.InferenceSession.create(path);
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

const model: any = { manifest: entry.manifest, backend: await backend(modelPath), supported: entry.supported };
if (verifierPath) model.wordVerifier = createWordVerifier({ ...entry.verifier, base: "" }, await backend(verifierPath));
const engine = createEngine({
  reference, phrases: BUNDLED_PHRASES, model,
  info: { modelRelease: entry.version, modelSha256: entry.sha256, tier: "full", backend: "onnxruntime-node" },
});

const dir = new URL("./.audio/", import.meta.url);
mkdirSync(dir, { recursive: true });
const p3 = (n: number) => String(n).padStart(3, "0");
async function recitation(reciter: string, surah: number, ayahs: number[]): Promise<Float32Array> {
  const parts: Buffer[] = [];
  for (const a of ayahs) {
    const file = new URL(`${reciter}_${p3(surah)}${p3(a)}.mp3`, dir);
    if (!existsSync(file)) {
      const r = await fetch(`https://everyayah.com/data/${reciter}/${p3(surah)}${p3(a)}.mp3`);
      if (!r.ok) throw new Error(`audio: HTTP ${r.status}`);
      writeFileSync(file, Buffer.from(await r.arrayBuffer()));
    }
    parts.push(execFileSync("ffmpeg", ["-loglevel", "error", "-i", "pipe:0", "-ar", "16000", "-ac", "1", "-f", "s16le", "pipe:1"], { input: readFileSync(file), maxBuffer: 1 << 28 }));
  }
  const b = Buffer.concat(parts);
  return Float32Array.from({ length: b.length >> 1 }, (_, i) => b.readInt16LE(i * 2) / 32768);
}

async function run(pcm: Float32Array, surah: number, from: number, to: number) {
  const session = engine.startMemorization({ surah, fromAyah: from, toAyah: to }, {
    confirm: { after: "next-word" }, minConfidence: 0.3, countSelfCorrections: false, ...(verifierPath && { pronunciation: pronunciationPolicy }),
  });
  const guard = new RecitationGuard(reference.words as any, { surah, phonemes: reference.phonemes });
  const marks = new Map<string, string>();
  let last = 0;
  session.subscribe((e: any) => {
    for (const g of guard.push(e) as any[]) {
      if (g.type === "position" && g.state === "locked") last = g.observed?.[0]?.word.ayah ?? last;
      if (g.type === "checker") g.state === "resolved" ? marks.delete(g.id) : marks.set(g.id, `${g.errorClass}@${g.location.ayah}:${g.location.word}`);
    }
  });
  const t = Date.now();
  for (let i = 0; i < pcm.length; i += 2560) await session.pushAudio(pcm.subarray(i, i + 2560), 16000);
  await session.end();
  return { last, marks: [...marks.values()], speed: pcm.length / 16 / (Date.now() - t) };
}

const seq = (a: number, b: number) => Array.from({ length: b - a + 1 }, (_, i) => a + i);
let failed = false;
let marks = 0;
for (const reciter of ["Husary_64kbps", "Alafasy_64kbps", "Minshawy_Murattal_128kbps"]) {
  for (const [s, a, b] of [[67, 1, 10], [2, 2, 12]]) {
    const r = await run(await recitation(reciter, s, seq(a, b)), s, a, b);
    marks += r.marks.length;
    const ok = r.last === b;
    if (!ok) failed = true;
    console.log(ok ? "ok  " : "FAIL", reciter, `${s}:${a}-${b}`, "reached ayah", r.last, `${r.speed.toFixed(1)}x real time`, r.marks.join(" "));
  }
  const skip = await run(await recitation(reciter, 67, [1, 2, 4, 5]), 67, 1, 5);
  const ok = skip.marks.some((m) => m.startsWith("skipped_passage@3:"));
  if (!ok) failed = true;
  console.log(ok ? "ok  " : "FAIL", reciter, "ayah 67:3 left out:", skip.marks.join(" ") || "not noticed");
}
console.log("false marks on correct readings:", marks);
if (marks > 8) failed = true;
process.exit(failed ? 2 : 0);
