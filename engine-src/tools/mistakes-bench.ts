/**
 * How many deliberate mistakes are marked? Recitations are put together from single-word recordings (quran.com), so a
 * word can be added, replaced by the word of a similar ayah, or by a word that differs in one vowel. Same engine,
 * guard and policy as the app.
 *
 *   npx tsx tools/mistakes-bench.ts <entry.json> <model.onnx> <verifier.onnx> [cases per kind] [-v]
 */
import { execFileSync } from "node:child_process";
import { appendFileSync, existsSync, mkdirSync, readdirSync, readFileSync, writeFileSync } from "node:fs";
import { gunzipSync } from "node:zlib";
import * as ort from "onnxruntime-node";
import { createEngine, loadReferenceIndex } from "../tilawa-core/index.js";
import { BUNDLED_PHRASES } from "../tilawa-core/tilawa.js";
import { createWordVerifier } from "../tilawa-core/runtime/word-verifier.js";
import { RecitationGuard } from "../recitation-guard.js";
import { pronunciationPolicy } from "../pronunciation-policy.js";

const [entryPath, modelPath, verifierPath, nArg = "20"] = process.argv.slice(2);
const verbose = process.argv.includes("-v");
const N = Number(nArg);
/** Cut and join a continuous recitation (with a hesitation in every second case) instead of single-word recordings. */
const joined = process.argv.includes("--joined");
/** The way people try it: open a surah, read one ayah with a mistake anywhere in it, stop. */
const single = process.argv.includes("--single");
const part = /^--part=(\d+)\/(\d+)$/.exec(process.argv.find((a) => a.startsWith("--part=")) ?? "");
const record = process.argv.find((a) => a.startsWith("--record="))?.slice(9);
const entry = JSON.parse(readFileSync(entryPath, "utf8"));
const ref = new URL("../../android-app/app/src/main/assets/tilawa/ref-v3.bin", import.meta.url);
const reference: any = loadReferenceIndex(JSON.parse(gunzipSync(readFileSync(ref)).toString("utf8")));
const words: any[] = reference.words;
const ph = (i: number): string => reference.phonemes.slice(words[i].start, words[i].end);

async function backend(path: string): Promise<any> {
  const s = await ort.InferenceSession.create(path, { intraOpNumThreads: 1, interOpNumThreads: 1 });
  return { name: "node", async run(f0: any) { const f: any = {}; for (const k in f0) f[k] = new ort.Tensor(f0[k].type, f0[k].data, f0[k].dims); return (await s.run(f)) as any; }, async release() {} };
}
const model: any = { manifest: entry.manifest, backend: await backend(modelPath), supported: entry.supported,
  wordVerifier: createWordVerifier({ ...entry.verifier, base: "" }, await backend(verifierPath)) };
const engine = createEngine({ reference, phrases: BUNDLED_PHRASES, model, info: { modelRelease: "1", modelSha256: entry.sha256, tier: "full", backend: "node" } });

// ---- audio of single words
const dir = new URL("./.audio/wbw/", import.meta.url);
mkdirSync(dir, { recursive: true });
const p3 = (n: number) => String(n).padStart(3, "0");
const clips = new Map<number, Float32Array>();
async function clip(i: number): Promise<Float32Array> {
  if (clips.has(i)) return clips.get(i)!;
  const w = words[i], name = `${p3(w.surah)}_${p3(w.ayah)}_${p3(w.word)}.mp3`, file = new URL(name, dir);
  if (!existsSync(file)) {
    const r = await fetch(`https://audio.qurancdn.com/wbw/${name}`);
    if (!r.ok) throw new Error(`audio ${name}: ${r.status}`);
    writeFileSync(file, Buffer.from(await r.arrayBuffer()));
  }
  const b = execFileSync("ffmpeg", ["-loglevel", "error", "-i", "pipe:0", "-af", "silenceremove=start_periods=1:start_threshold=-42dB,areverse,silenceremove=start_periods=1:start_threshold=-42dB,areverse", "-ar", "16000", "-ac", "1", "-f", "s16le", "pipe:1"], { input: readFileSync(file), maxBuffer: 1 << 26 });
  const pcm = Float32Array.from({ length: b.length >> 1 }, (_, k) => b.readInt16LE(k * 2) / 32768);
  clips.set(i, pcm);
  return pcm;
}
/** A word cut from Mishary Alafasy's continuous recitation, with the word times quran.com publishes. */
const ayahAudio = new Map<string, Promise<{ pcm: Float32Array; seg: Map<number, [number, number]> }>>();
function ayahOf(surah: number, ayah: number) {
  const k = `${surah}_${ayah}`;
  if (!ayahAudio.has(k)) ayahAudio.set(k, (async () => {
    const meta = new URL(`../seg_${k}.json`, dir), mp3 = new URL(`../seg_${k}.mp3`, dir);
    if (!existsSync(meta)) {
      const j: any = await (await fetch(`https://api.quran.com/api/v4/recitations/7/by_ayah/${surah}:${ayah}?fields=segments`)).json();
      const f = j.audio_files[0];
      writeFileSync(mp3, Buffer.from(await (await fetch(f.url.startsWith("http") ? f.url : f.url.startsWith("//") ? "https:" + f.url : "https://verses.quran.com/" + f.url)).arrayBuffer()));
      writeFileSync(meta, JSON.stringify(f.segments));
    }
    const b = execFileSync("ffmpeg", ["-loglevel", "error", "-i", "pipe:0", "-ar", "16000", "-ac", "1", "-f", "s16le", "pipe:1"], { input: readFileSync(mp3), maxBuffer: 1 << 28 });
    const seg = new Map<number, [number, number]>();
    for (const x of JSON.parse(readFileSync(meta, "utf8")) as number[][]) { const [w, a, e] = x.length === 4 ? x.slice(1) : x; if (!seg.has(w)) seg.set(w, [a, e]); }
    return { pcm: Float32Array.from({ length: b.length >> 1 }, (_, n) => b.readInt16LE(n * 2) / 32768), seg };
  })());
  return ayahAudio.get(k)!;
}
/** The words in order as one recitation: neighbours in the mushaf stay joined exactly as they were recited. */
async function recite(seq: number[], hesitateAt: number): Promise<Float32Array> {
  const parts: Float32Array[] = [new Float32Array(6000)];
  for (let i = 0; i < seq.length;) {
    let j = i;
    while (j + 1 < seq.length && seq[j + 1] === seq[j] + 1 && key(seq[j + 1]) === key(seq[i])) j++;
    const a = words[seq[i]], b = words[seq[j]], { pcm, seg } = await ayahOf(a.surah, a.ayah);
    const from = seg.get(a.word)?.[0], to = seg.get(b.word)?.[1];
    if (from === undefined || to === undefined) throw new Error("no times");
    const cut = pcm.slice(from * 16, Math.min(pcm.length, to * 16)), fade = 80;
    for (let k = 0; k < fade && k < cut.length; k++) { cut[k] *= k / fade; cut[cut.length - 1 - k] *= k / fade; }
    parts.push(cut);
    if (j === hesitateAt) parts.push(new Float32Array(12800));
    i = j + 1;
  }
  parts.push(new Float32Array(24000));
  const out = new Float32Array(parts.reduce((n, p) => n + p.length, 0));
  let at = 0;
  for (const p of parts) { out.set(p, at); at += p.length; }
  return out;
}
async function speak(seq: number[]): Promise<Float32Array> {
  const parts: Float32Array[] = [new Float32Array(4000)];
  for (const i of seq) parts.push(await clip(i), new Float32Array(320));
  parts.push(new Float32Array(16000));
  const out = new Float32Array(parts.reduce((n, p) => n + p.length, 0));
  let at = 0;
  for (const p of parts) { out.set(p, at); at += p.length; }
  return out;
}

// ---- cases
interface Case { kind: string; seq: number[]; site: number; surah: number; from: number; to: number; note: string }
let seed = 7;
const rnd = (n: number) => (seed = (seed * 1103515245 + 12345) & 0x7fffffff) % n;
const key = (i: number) => `${words[i].surah}:${words[i].ayah}`;
const ayahWords = new Map<string, number[]>();
words.forEach((_, i) => { const k = key(i); ayahWords.has(k) ? ayahWords.get(k)!.push(i) : ayahWords.set(k, [i]); });
const frame = (i: number): { before: number[]; ay: number[]; after: number[]; surah: number; from: number; to: number } => {
  const { surah, ayah } = words[i];
  if (single) return { before: [], ay: ayahWords.get(key(i))!, after: [], surah, from: Math.max(1, ayah - 1), to: words.findLast((w) => w.surah === surah)!.ayah };
  const before = ayahWords.get(`${surah}:${ayah - 1}`) ?? [], after = ayahWords.get(`${surah}:${ayah + 1}`) ?? [];
  return { before: before.slice(-6), ay: ayahWords.get(key(i))!, after: after.slice(0, 6), surah, from: before.length ? ayah - 1 : ayah, to: after.length ? ayah + 1 : ayah };
};
const make = (kind: string, i: number, put: number[], replace: boolean, note: string): Case => {
  const f = frame(i), seq = [...f.before, ...f.ay, ...f.after], k = seq.indexOf(i);
  // replace: the new word instead of `i`; else after `i`
  return { kind, seq: [...seq.slice(0, replace ? k : k + 1), ...put, ...seq.slice(k + 1)], site: i, surah: f.surah, from: f.from, to: f.to, note };
};
const mid = (i: number) => { const a = ayahWords.get(key(i))!; const k = a.indexOf(i); if (single) return k >= 1 && k < a.length - 1 && a.length >= 6 && a.length <= 20; return k >= 2 && k < a.length - 3 && a.length <= 22; };
const cons = (s: string) => s.replace(/[aiuAIU~]/g, "");

const cases: Case[] = [];
const take = (kind: string, list: () => Case | null) => { let n = 0; for (let t = 0; t < 200000 && n < N; t++) { const c = list(); if (c) { cases.push(c); n++; } } };
take("clean", () => { const i = rnd(words.length); return mid(i) ? make("clean", i, [i], true, "") : null; });
take("added", () => { const i = rnd(words.length), j = rnd(words.length); return mid(i) && cons(ph(j)).length >= 3 && cons(ph(j)) !== cons(ph(i)) ? make("added", i, [j], false, `${ph(i)} + ${ph(j)}`) : null; });
take("omitted", () => { const i = rnd(words.length); if (!mid(i) || cons(ph(i)).length < 2) return null; return make("omitted", i, [], true, `- ${ph(i)}`); });
take("replaced", () => { const i = rnd(words.length), j = rnd(words.length); return mid(i) && cons(ph(i)).length >= 3 && cons(ph(j)).length >= 3 && cons(ph(j)) !== cons(ph(i)) ? make("replaced", i, [j], true, `${ph(i)} -> ${ph(j)}`) : null; });
// similar ayahs: the same two words before and after, something else (or nothing) between
const ctx = new Map<string, number[]>();
for (let i = 2; i < words.length - 3; i++) if (key(i - 2) === key(i + 2)) { const k = `${ph(i - 2)} ${ph(i - 1)}`; ctx.has(k) ? ctx.get(k)!.push(i) : ctx.set(k, [i]); }
take("similar-replaced", () => { const i = rnd(words.length); if (!mid(i)) return null; const c = (ctx.get(`${ph(i - 2)} ${ph(i - 1)}`) ?? []).filter((j) => ph(j) !== ph(i) && ph(j + 1) === ph(i + 1) && cons(ph(j)) !== cons(ph(i))); return c.length ? make("similar-replaced", i, [c[rnd(c.length)]], true, `${ph(i)} -> ${ph(c[0])}`) : null; });
take("similar-added", () => { const i = rnd(words.length); if (!mid(i)) return null; const c = (ctx.get(`${ph(i - 1)} ${ph(i)}`) ?? []).filter((j) => ph(j) !== ph(i + 1) && ph(j + 1) === ph(i + 1) && cons(ph(j)).length >= 2); return c.length ? make("similar-added", i, [c[rnd(c.length)]], false, `${ph(i)} + ${ph(c[0])}`) : null; });
const byCons = new Map<string, number[]>();
words.forEach((_, i) => { const k = cons(ph(i)); if (k.length >= 3) byCons.has(k) ? byCons.get(k)!.push(i) : byCons.set(k, [i]); });
const oneVowel = (a: string, b: string) => { if (a.length !== b.length) return -1; let d = -1; for (let k = 0; k < a.length; k++) if (a[k] !== b[k]) { if (d >= 0 || !"aiu".includes(a[k]) || !"aiu".includes(b[k])) return -1; d = k; } return d; };
for (const inner of [true, false]) take(inner ? "vowel-inside" : "vowel-end", () => {
  const i = rnd(words.length); if (!mid(i)) return null;
  const a = ph(i), c = (byCons.get(cons(a)) ?? []).filter((j) => { const d = oneVowel(a, ph(j)); return d >= 0 && (d < a.length - 1) === inner; });
  return c.length ? make(inner ? "vowel-inside" : "vowel-end", i, [c[rnd(c.length)]], true, `${a} -> ${ph(c[0])}`) : null;
});

// Whole ayahs by real reciters (<reciter>_<surah>_<from>_<to>.raw, 16 kHz s16le): every mark on them is false.
const raws = process.argv.find((a) => a.startsWith("--raws="))?.slice(7);
if (raws) {
  cases.length = 0;
  for (const f of readdirSync(raws)) {
    const m = /^(.+)_(\d+)_(\d+)_(\d+)\.raw$/.exec(f);
    if (m) cases.push({ kind: "reciter", seq: [], site: 0, surah: +m[2], from: +m[3], to: +m[4], note: `${raws}/${f}` });
  }
}
const readRaw = (f: string) => { const b = readFileSync(f); return Float32Array.from({ length: b.length >> 1 }, (_, k) => b.readInt16LE(k * 2) / 32768); };

// ---- run
const sum: Record<string, { n: number; engine: number; shown: number; elsewhere: number }> = {};
for (const [n, c] of cases.entries()) {
  if (part && n % Number(part[2]) !== Number(part[1])) continue;
  const events: any[] = [];
  let pcm: Float32Array;
  try { pcm = raws ? readRaw(c.note) : joined ? await recite(c.seq, n % 2 ? c.seq.findIndex((w, k) => k > 0 && w !== c.seq[k - 1] + 1) : -1) : await speak(c.seq); } catch (e) { console.log(String(e)); continue; }
  const session = engine.startMemorization({ surah: c.surah, fromAyah: c.from, toAyah: c.to }, { confirm: { after: "next-word" }, minConfidence: 0.3, countSelfCorrections: false, pronunciation: pronunciationPolicy });
  const guard = new RecitationGuard(words as any, { surah: c.surah, phonemes: reference.phonemes });
  const raw = new Map<string, any>(), shown = new Map<string, any>();
  const idx = (e: any) => { const l = e.location.from ?? e.location; return words.findIndex((w) => w.surah === l.surah && w.ayah === l.ayah && w.word === l.word); };
  session.subscribe((e: any) => {
    events.push(e);
    if (e.type === "checker") raw.set(e.id, { ...e, seen: [...(raw.get(e.id)?.seen ?? []), e.state[0]].join("") });
    for (const g of guard.push(e) as any[]) if (g.type === "checker") g.state === "resolved" ? shown.delete(g.id) : shown.set(g.id, g);
  });
  for (let i = 0; i < pcm.length; i += 2560) await session.pushAudio(pcm.subarray(i, i + 2560), 16000);
  await session.end();
  for (const g of guard.end() as any[]) shown.set(g.id, g);
  if (record) appendFileSync(record, JSON.stringify({ ...c, events }) + "\n");
  const near = (e: any) => Math.abs(idx(e) - c.site) <= 1;
  const s = (sum[c.kind] ??= { n: 0, engine: 0, shown: 0, elsewhere: 0 });
  s.n++;
  const real = c.kind !== "clean" && c.kind !== "reciter";
  if (real && [...raw.values()].some((e) => near(e) && e.state === "confirmed")) s.engine++;
  const hit = real && [...shown.values()].some(near);
  if (hit) s.shown++;
  s.elsewhere += [...shown.values()].filter((e) => !real || !near(e)).length;
  if (verbose && (real ? !hit : shown.size)) {
    const f = (e: any) => `${e.errorClass}/${e.seen ?? e.state}@${idx(e) - c.site}(${e.expected ?? ""}>${e.observed ?? ""} ${(e.confidence ?? 0).toFixed(2)})`;
    console.log(c.kind, key(c.site), `word ${words[c.site].word}/${ayahWords.get(key(c.site))!.length}`, c.note, "| raw", [...raw.values()].map(f).join(" ") || "-", "| shown", [...shown.values()].map(f).join(" ") || "-");
  }
}
console.table(Object.fromEntries(Object.entries(sum).map(([k, s]) => [k, { cases: s.n, "engine found": s.engine, "marked in app": s.shown, "marks elsewhere": s.elsewhere }])));
