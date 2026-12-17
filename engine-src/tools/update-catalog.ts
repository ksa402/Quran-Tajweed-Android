/**
 * Adds a backed-up Tilawa release to models/models.json as the new default, if this engine can run it.
 *
 *   npx tsx tools/update-catalog.ts <models-vN> <folder with the release's files>
 *
 * Exit code 0: added (or already there). 3: not compatible or failed the recitation check; nothing is written.
 */
import { execFileSync } from "node:child_process";
import { createHash } from "node:crypto";
import { readdirSync, readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";
import { fileURLToPath } from "node:url";

const [tag, folder] = process.argv.slice(2);
const catalogPath = fileURLToPath(new URL("../../models/models.json", import.meta.url));
const catalog = JSON.parse(readFileSync(catalogPath, "utf8"));
const id = tag.replace(/^models-/, "");
const no = (why: string): never => { console.error(`${tag}: ${why}`); process.exit(3); };
if (catalog.models.some((m: any) => m.id === id)) { console.log(`${tag} is already in the list`); process.exit(0); }

const files = readdirSync(folder);
const manifestFile = files.find((f) => /-full-.*-int8-\d+\.manifest\.json$/.test(f)) ?? no("no full int8 manifest");
const manifest = JSON.parse(readFileSync(join(folder, manifestFile), "utf8"));
const modelFile = manifestFile.replace(".manifest.json", ".onnx");
const version = /-(\d+)\.onnx$/.exec(modelFile)![1];
const sha = (f: string) => createHash("sha256").update(readFileSync(join(folder, f))).digest("hex");
if (!files.includes(modelFile) || sha(modelFile) !== manifest.sha256) no("model file missing or its checksum differs");

// The engine reads audio features and phonemes exactly this way; anything else needs a new engine.
const base = catalog.models.find((m: any) => m.id === catalog.latest);
for (const k of ["schema", "arch", "inventory", "tokens", "blank", "wordBoundary", "sampleRate", "frameMs", "auxFrameMs", "fbank"])
  if (JSON.stringify(manifest[k]) !== JSON.stringify(base.manifest[k])) no(`"${k}" differs from what this engine runs`);

const url = (f: string) => [
  `https://github.com/ksa402/Quran-Tajweed-Android/releases/download/tilawa-backup-${tag}/${f}`,
  `https://github.com/yazinsai/tilawa/releases/download/${tag}/${f}`,
];
const entry: any = {
  id, name: `Tilawa ${id}`, published: new Date().toISOString().slice(0, 10), engine: base.engine,
  modelId: manifest.id, version, bytes: manifest.bytes, sha256: manifest.sha256, urls: url(modelFile), supported: base.supported,
  manifest: Object.fromEntries(Object.keys(base.manifest).filter((k) => k in manifest).map((k) => [k, manifest[k]])),
};
const vf = files.filter((f) => /word-microscope-int8-\d+\.onnx$/.test(f)).sort().at(-1);
if (vf) {
  const [, vid, v] = /^(.*)-(\d+)\.onnx$/.exec(vf)!;
  entry.verifier = { ...base.verifier, name: `Tilawa ${/-(v\d+)-/.exec(vid)?.[1] ?? vid}`, id: vid, version: v, bytes: readFileSync(join(folder, vf)).length, sha256: sha(vf), urls: url(vf) };
} else if (base.verifier) entry.verifier = base.verifier;

writeFileSync("entry.json", JSON.stringify(entry));
try {
  execFileSync("npx", ["tsx", "tools/check-model.ts", "entry.json", join(folder, modelFile), ...(vf ? [join(folder, vf)] : [])], { stdio: "inherit", shell: process.platform === "win32" });
} catch (e: any) {
  // 2: the model failed. Anything else (no audio, no network) is not the model's fault: try again later.
  if (e.status === 2) no("failed the recitation check");
  throw e;
}

catalog.models.unshift(entry);
catalog.latest = id;
writeFileSync(catalogPath, JSON.stringify(catalog));
console.log(`${tag} is now the default`);
