import type { PronunciationConfig } from "./tilawa-core/engine/index.js";

/**
 * What the Tilawa v5 word verifier may mark: a wrong letter or a wrong vowel. Its tajweed classes (ghunna, qalqalah,
 * tafkheem, vowel length, shadda) are left out: on six well-known reciters (67:1-12, 2:2-12, 78; 2070 words) they
 * gave 46 false marks, the letter and vowel classes 4.
 */
export const pronunciationPolicy: PronunciationConfig = {
  classes: [
    "short_vowel", "long_vowel", "consonant_h_ha", "consonant_ain_hamza", "consonant_sad_sin", "consonant_dad_dal",
    "consonant_ta_ta", "consonant_qaf_kaf", "consonant_dhal_zay", "consonant_tha_sin", "consonant_zha_dhal",
    "consonant_kha_ha", "consonant_shin_sin",
  ],
};
