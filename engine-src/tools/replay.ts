/** Replays recorded sessions (mistakes-bench --record) through the guard: seconds instead of minutes. */
import { readFileSync, readdirSync } from "node:fs";
import { gunzipSync } from "node:zlib";
import { loadReferenceIndex } from "../tilawa-core/index.js";
import { RecitationGuard } from "../recitation-guard.js";
const ref = new URL("../../android-app/app/src/main/assets/tilawa/ref-v3.bin", import.meta.url);
const R: any = loadReferenceIndex(JSON.parse(gunzipSync(readFileSync(ref)).toString("utf8")));
const at = new Map<string, number>(R.words.map((w: any, i: number) => [`${w.surah}:${w.ayah}:${w.word}`, i]));
const T: any = {};
for (const f of readdirSync(process.argv[2]).filter((f) => f.endsWith(".jsonl"))) for (const l of readFileSync(`${process.argv[2]}/${f}`, "utf8").split("\n").filter(Boolean)) {
  const c = JSON.parse(l), g = new RecitationGuard(R.words, { surah: c.surah, phonemes: R.phonemes }), shown = new Map<string, any>(), conf = new Set<string>();
  const idx = (e: any) => { const x = e.location.from ?? e.location; return at.get(`${x.surah}:${x.ayah}:${x.word}`)!; };
  const take = (es: any[]) => es.forEach((e) => { if (e.type === "checker") e.state === "resolved" ? shown.delete(e.id) : shown.set(e.id, e); });
  for (const e of c.events) { if (e.type === "checker" && e.state === "confirmed" && Math.abs(idx(e) - c.site) <= 1) conf.add(e.id); take(g.push(e)); }
  take(g.end());
  const t = (T[c.kind] ??= { cases: 0, engine: 0, marked: 0, elsewhere: 0 }), near = (e: any) => Math.abs(idx(e) - c.site) <= 1, real = !["clean", "reciter"].includes(c.kind);
  t.cases++; if (real && conf.size) t.engine++; const hit = real && [...shown.values()].some(near); if (hit) t.marked++;
  t.elsewhere += [...shown.values()].filter((e) => !real || !near(e)).length;
  if (process.argv[3] === "-v" && real && conf.size && !hit) console.log(c.kind, c.note);
}
console.table(T);
