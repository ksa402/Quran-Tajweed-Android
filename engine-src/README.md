# Recitation engine (source of `tilawa-engine.js`)

`android-app/app/src/main/assets/tilawa/tilawa-engine.js` is **built from this folder** — don't edit the minified file.

- `tilawa-core/` — the Tilawa engine (MIT, © yazinsai, https://github.com/yazinsai/tilawa), vendored with local fixes:
  - `engine/local.ts`, `engine/checker.ts`: a jump to the middle of an ayah more than 3 words away costs extra, so a
    slipped word that happens to match another word (يؤمنون for يوقنون) is a wrong word, not a restart/skip.
  - `engine/checker-lexical.ts` + `checker.ts` `wrong()`: saying a whole different mushaf word is a wrong word even with
    one consonant changed (pronunciation pairs like ق/ك excepted).
  - `engine/checker.ts` `extraSpeech()`: a clearly heard added word counts without the neighbour comparison that rejected it.
  - `runtime/word-verifier.ts`: before a pause, dropping the last vowel is fine but saying another one is a mistake.
- `tilawa-v6/` — the engine of v6 on (`@tilawa/core` 3.1.0, unmodified: only the files the sessions need). v6 has other
  phonemes, its own Quran reference (`ref-v6-45.bin`) and a verifier it cannot run without, and `@tilawa/core` 3 no
  longer runs v2 and v3, so both engines are kept.
- `voice-engine.ts` — picks the engine from the `engine` field of a models.json entry (1: v2, v3; 2: v6). The website
  has a copy of this file and of both engines. App versions older than an engine skip its entries.
- `recitation-guard.ts` — between the engine and the app: hides accusations made while you talk / pause, shows a red
  mark only after you read on (and keeps it), clears it only when you go back and re-read the word, and ignores far
  position jumps until they're confirmed.
- `android-entry.ts` — the WebView host (`window.TilawaHost`) the Kotlin side calls.
- `sim/sim.ts` — offline scenarios (wrong word, talking mid-ayah, self-correction, skips, …) run through the real
  tracker + checker + guard.

```
npm install
npm run sim      # scenario report
npm run build    # writes the asset
```

The engine in `tilawa-core/` is `@tilawa/core` 2.5.1. Checks on real recitations (needs ffmpeg):

```
npx tsx tools/check-model.ts entry.json model.onnx verifier.onnx   # one entry of models/models.json
npx tsx tools/mistakes-bench.ts entry.json model.onnx verifier.onnx 25   # added / replaced words, wrong vowels: how many are marked
npx tsx tools/update-catalog.ts models-v4 <folder>                 # add a backed-up release as the default
```
