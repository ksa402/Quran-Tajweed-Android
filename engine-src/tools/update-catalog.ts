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
const sha = (f: string) => createHash("sha256").update(readFileSync(join(folder, f))).digest("hex");
const url = (f: string) => [
  `https://github.com/ksa402/Quran-Tajweed-Android/releases/download/tilawa-backup-${tag}/${f}`,
  `https://github.com/yazinsai/tilawa/releases/download/${tag}/${f}`,
];
const common = { id, name: `Tilawa ${id}`, published: new Date().toISOString().slice(0, 10) };

/** v2, v3: the release has the full model with its manifest, and maybe a newer word verifier. */
function fullModel(manifestFile: string): { entry: any; model: string; verifier?: string } {
  const manifest = JSON.parse(readFileSync(join(folder, manifestFile), "utf8"));
  const model = manifestFile.replace(".manifest.json", ".onnx");
  if (!files.includes(model) || sha(model) !== manifest.sha256) no("model file missing or its checksum differs");
  // The engine reads audio features and phonemes exactly this way; anything else needs a new engine.
  const base = catalog.models.find((m: any) => (m.engine ?? 1) === 1) ?? no("no version of this kind is left to compare with");
  for (const k of ["schema", "arch", "inventory", "tokens", "blank", "wordBoundary", "sampleRate", "frameMs", "auxFrameMs", "fbank"])
    if (JSON.stringify(manifest[k]) !== JSON.stringify(base.manifest[k])) no(`"${k}" differs from what this engine runs`);
  const entry: any = {
    ...common, engine: 1, modelId: manifest.id, version: /-(\d+)\.onnx$/.exec(model)![1], bytes: manifest.bytes, sha256: manifest.sha256,
    urls: url(model), supported: base.supported,
    manifest: Object.fromEntries(Object.keys(base.manifest).filter((k) => k in manifest).map((k) => [k, manifest[k]])),
  };
  const verifier = files.filter((f) => /word-microscope-int8-\d+\.onnx$/.test(f)).sort().at(-1);
  if (verifier) {
    const [, vid, v] = /^(.*)-(\d+)\.onnx$/.exec(verifier)!;
    entry.verifier = { ...base.verifier, name: `Tilawa ${/-(v\d+)-/.exec(vid)?.[1] ?? vid}`, id: vid, version: v, bytes: readFileSync(join(folder, verifier)).length, sha256: sha(verifier), urls: url(verifier) };
  } else if (base.verifier) entry.verifier = base.verifier;
  return { entry, model, verifier };
}

/**
 * v6 on: the release has only the ONNX files. What describes them (manifests, confirmation gate) is the engine's own
 * model list, which the backup keeps in its copy of the source.
 */
function streamAndVerifier(): { entry: any; model: string; verifier?: string } {
  const source = files.find((f) => /^tilawa-source-.*\.tar\.gz$/.test(f)) ?? no("neither a full int8 manifest nor the engine source");
  let list: any;
  try {
    list = JSON.parse(execFileSync("tar", ["-xzOf", source, `src/packages/tilawa-core/src/models-${id}.json`], { cwd: folder, maxBuffer: 1 << 26 }).toString("utf8"));
  } catch { no(`no full int8 manifest, and the engine source has no models-${id}.json`); }
  const tier = list.tiers?.[0], v = list.verifier;
  if (tier?.manifest?.schema !== 3 || v?.manifest?.schema !== "tilawa.v6.verifier/1" || !list.gate) no("its model list has a layout this engine does not know");
  const model = `${tier.id}-${tier.version}.onnx`, verifier = `${v.id}-${v.version}.onnx`;
  for (const [f, want] of [[model, tier.sha256], [verifier, v.sha256]])
    if (!files.includes(f) || sha(f) !== want) no(`${f} is missing or its checksum differs`);
  const about = ["checkpointFile", "checkpointSha256", "trainingManifestSha256", "augNoiseSha256", "augRirSha256", "trainingSources"];
  const manifest = Object.fromEntries(Object.entries(tier.manifest).filter(([k]) => !about.includes(k)));
  return {
    entry: {
      ...common, engine: 2, modelId: tier.id, version: tier.version, bytes: tier.bytes, sha256: tier.sha256, urls: url(model),
      supported: tier.supported, manifest, gate: list.gate,
      verifier: { name: `Tilawa ${id}`, required: true, id: v.id, version: v.version, bytes: v.bytes, sha256: v.sha256, urls: url(verifier), manifest: v.manifest },
    },
    model, verifier,
  };
}

const manifestFile = files.find((f) => /-full-.*-int8-\d+\.manifest\.json$/.test(f));
const { entry, model: modelFile, verifier: vf } = manifestFile ? fullModel(manifestFile) : streamAndVerifier();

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
// It may have been skipped by an older engine.
if (catalog.skipped) catalog.skipped = catalog.skipped.filter((x: string) => x !== id);
if (!catalog.skipped?.length) delete catalog.skipped;
writeFileSync(catalogPath, JSON.stringify(catalog));
console.log(`${tag} is now the default`);
