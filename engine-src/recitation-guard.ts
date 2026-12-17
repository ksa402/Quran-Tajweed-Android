/**
 * Recitation guard: sits between the Tilawa engine and the app and decides which engine events the reciter sees.
 *
 * The engine reacts to every phoneme. When the reciter pauses and talks to someone, the tracker holds or wanders and
 * the checker accuses words all over the passage; a slip that matches another word can make the position jump. The
 * guard keeps what the reciter sees stable:
 *
 *  - Position: a move to a far place (not the next few words, not an ayah start nearby) is shown only after the
 *    tracker has followed 3 consecutive words there. Non-locked states never move the shown word.
 *  - Mistakes: what the engine confirms is shown (red + vibrate in the app) as soon as the reciter is past it, and what
 *    is confirmed when the session ends is shown then. A mistake often makes the tracker hold or lose its place, and
 *    one can come before the first lock, so neither is a reason to drop it. Only a burst of issues during one such
 *    stretch (TALK_ISSUES), or one far from where the reciter is, is speech that is not recitation. A skip is also
 *    shown without confirmation once three more words were read in order.
 *  - Once shown, a mark stays. It is cleared only by a real self-correction: the reciter went back to the word and
 *    read on past it again without a new issue there. Engine `resolved` / `uncertain` events alone never clear it.
 */
import type { CheckerEvent, EngineEvent, PositionEvent, WordRef } from "./tilawa-core/engine/index.js";

interface WordInfo { surah: number; ayah: number; word: number; start: number; end: number }

/** Moves within this many words of the shown position are ordinary reading, repeats or small skips. */
const NEAR_BACK = 4;
const NEAR_AHEAD = 4;
/** Ayah starts this many ayahs back / ahead are near too (restart, next ayah, a skipped ayah). */
const AYAH_BACK = 2;
const AYAH_AHEAD = 3;
/** Consecutive in-order locked words needed before a far move is shown. */
const FAR_CONFIRM = 3;
/** Words read in order, after a hold or loss, before issues are trusted again. */
const RESUME_WORDS = 2;
/** An issue is plausible only this close to the reciter's position when it was raised. */
const ISSUE_BEHIND = 2;
const ISSUE_AHEAD = 2;
const UNSETTLED_REACH = 8;
/** In-order words past a skip that make it a mistake even before the engine confirms it. */
const SHOW_AFTER_WORDS = 3;
/** This many wrong / added words raised in one unsettled stretch (hold, loss) are talking, not recitation. */
const TALK_ISSUES = 3;
/** Words past a shown mark, after going back to it, that make a self-correction. */
const CORRECTED_AFTER_WORDS = 2;

interface Tracked {
  id: string;
  from: number;
  to: number;
  last: CheckerEvent;
  engineState: string;
  shown: boolean;
  /** Position counters at the time the issue was raised / last re-raised. */
  raisedSeq: number;
  /** After it was shown, the reciter went back to (or before) the word. */
  wentBack: boolean;
  /** Open or raised when the reciter stopped (hold / loss) or before the first lock: only the engine's own confirmation may show it. */
  needsConfirm: boolean;
  /** The unsettled stretch it was raised in, 0 when the reading was steady. */
  stretch: number;
}

export class RecitationGuard {
  private readonly wordIdx = new Map<string, number>();
  private readonly ayahFirst = new Set<number>();
  private readonly ayahOf: number[] = [];
  /** Global word index of the shown position, null before the first lock. */
  private shown: number | null = null;
  /** Candidate far move being confirmed. */
  private far: { at: number; count: number } | null = null;
  /** In-order words read since the last hold / loss / far move. */
  private steady = 0;
  private unstable = false;
  /** Counts the unsettled stretches, and the wrong / added words raised in the current one. */
  private stretch = 1;
  private stretchIssues = 0;
  /** Increases with every accepted in-order step: lets an issue know how far reading went since it was raised. */
  private seq = 0;
  private readonly tracked = new Map<string, Tracked>();
  private readonly dropped = new Set<string>();
  /** The last forward jump of more than two words: where reading left off and where it landed. */
  private lastJump: { from: number; to: number } | null = null;
  private readonly words: WordInfo[];
  /** Memorization of one surah: places in other surahs are never shown (speech that only resembles them). */
  private readonly surah: number | null;
  /** The reference phonemes `words` index into, when given. */
  private readonly phonemes: string | null;

  constructor(words: WordInfo[], options: { surah?: number | null; phonemes?: string } = {}) {
    this.phonemes = options.phonemes ?? null;
    this.words = words;
    this.surah = options.surah ?? null;
    let a = -1;
    words.forEach((w, i) => {
      this.wordIdx.set(`${w.surah}:${w.ayah}:${w.word}`, i);
      const prev = words[i - 1];
      if (!prev || prev.surah !== w.surah || prev.ayah !== w.ayah) {
        a++;
        this.ayahFirst.add(i);
      }
      this.ayahOf.push(a);
    });
  }

  private idx(w: WordRef | null | undefined): number | undefined {
    return w ? this.wordIdx.get(`${w.surah}:${w.ayah}:${w.word}`) : undefined;
  }

  reset(): void {
    this.shown = null;
    this.far = null;
    this.steady = 0;
    this.unstable = false;
    this.seq = 0;
    this.tracked.clear();
    this.dropped.clear();
    this.lastJump = null;
  }

  push(ev: EngineEvent): EngineEvent[] {
    if (ev.type === "position") return this.position(ev);
    if (ev.type === "checker") return this.checker(ev);
    return [ev];
  }

  // ---------------------------------------------------------------------------------------------------------------
  private isNear(from: number, to: number): boolean {
    const d = to - from;
    if (d >= -NEAR_BACK && d <= NEAR_AHEAD) return true;
    // Restarting the current or a previous ayah, starting the next one, or skipping an ayah or two (a mistake the
    // checker reports): ayah starts nearby are ordinary places to land.
    if (this.ayahFirst.has(to)) {
      const da = this.ayahOf[to] - this.ayahOf[from];
      if (da >= -AYAH_BACK && da <= AYAH_AHEAD) return true;
    }
    return false;
  }

  private destabilise(): void {
    if (!this.unstable) {
      for (const t of this.tracked.values()) if (!t.shown) t.needsConfirm = true;
      this.stretch++;
      this.stretchIssues = 0;
    }
    this.unstable = true;
    this.steady = 0;
  }

  private position(ev: PositionEvent): EngineEvent[] {
    const out: EngineEvent[] = [];
    if (ev.state !== "locked") {
      if (this.shown !== null) this.destabilise();
      out.push(ev);
      return out;
    }
    if (ev.hold === "start") this.destabilise();
    const at = this.idx(ev.observed[0]?.word ?? ev.expected);
    if (at === undefined) return [ev];
    if (this.surah !== null && this.words[at].surah !== this.surah) {
      if (this.shown !== null) this.destabilise();
      return [];
    }
    if (this.shown === null) {
      this.shown = at;
      this.steady = 1;
      return [ev];
    }
    if (at === this.shown) return [ev];
    // While unsure (after a hold / loss), the tracker chases speech back and forth. Only forward progress or a
    // restart at an ayah start moves the shown word.
    if (this.unstable && at < this.shown && !this.ayahFirst.has(at)) return [];

    if (!this.isNear(this.shown, at)) {
      // Far move: follow it silently until it proves itself.
      if (this.far && at > this.far.at && at - this.far.at <= 2) this.far = { at, count: this.far.count + 1 };
      else if (!this.far || at !== this.far.at) this.far = { at, count: 1 };
      if (this.far.count < FAR_CONFIRM) return [];
      this.far = null;
      this.destabilise();
      this.shown = at;
      return [ev];
    }
    this.far = null;
    const prev = this.shown;
    this.shown = at;
    const forward = at > prev && at - prev <= 2;
    if (at - prev > 2) this.lastJump = { from: prev, to: at };
    if (forward && ev.hold !== "start") {
      this.steady++;
      this.seq++;
      if (this.unstable && this.steady >= RESUME_WORDS) this.unstable = false;
    } else if (at < prev) {
      this.steady = 0;
    }
    out.push(ev);
    out.push(...this.review(prev, at, this.idx(ev.observed[0]?.span?.start)));
    return out;
  }

  /** After the position moved from `prev` to `at`: show issues the reading has gone past, clear corrected ones. */
  private review(prev: number, at: number, runStart: number | undefined): EngineEvent[] {
    const out: EngineEvent[] = [];
    for (const t of [...this.tracked.values()]) {
      if (!t.shown) {
        if (t.engineState === "resolved" || t.engineState === "uncertain") {
          this.tracked.delete(t.id);
          continue;
        }
        const past = this.seq - t.raisedSeq;
        // A wrong or added word needs the engine's confirmation (it heard the next word right). A skip is shown
        // once reading clearly went on past it.
        const skip = t.last.errorClass === "omitted_word" || t.last.errorClass === "skipped_passage";
        const ready = t.engineState === "confirmed" ? past >= 1 : skip && !t.needsConfirm && past >= SHOW_AFTER_WORDS;
        if (!this.unstable && at > t.to && ready) out.push(this.show(t));
        continue;
      }
      // Went back over the word: landed on or before it, or a run that started on or before it (the tracker reports
      // a restart where its landing settles, often a few words into the ayah).
      if (at < prev && (at <= t.to || (runStart !== undefined && runStart <= t.from))) t.wentBack = true;
      if (t.wentBack && !this.unstable && at >= t.to + CORRECTED_AFTER_WORDS) {
        this.tracked.delete(t.id);
        out.push({ ...t.last, state: "resolved" });
      }
    }
    return out;
  }

  private show(t: Tracked): EngineEvent {
    t.shown = true;
    return { ...t.last, state: "confirmed" };
  }

  /** The session ended: what the engine confirmed and the reader has not seen yet. */
  end(): EngineEvent[] {
    return [...this.tracked.values()].filter((t) => !t.shown && t.engineState === "confirmed").map((t) => this.show(t));
  }

  private range(ev: CheckerEvent): [number, number] | null {
    const loc = ev.location as unknown as WordRef & { from?: WordRef; to?: WordRef };
    const from = this.idx(loc.from ?? loc);
    const to = this.idx(loc.to ?? loc.from ?? loc);
    if (from === undefined || to === undefined) return null;
    return [Math.min(from, to), Math.max(from, to)];
  }

  /**
   * "إنهم هم" (2:12): the word ends with the sounds the next one starts with, and the listener hears the two as one, so
   * the first word looks cut short for every reciter. Never a mistake.
   */
  private mergedWithNext(ev: CheckerEvent, at: number): boolean {
    if (ev.errorClass !== "wrong_word" || !this.phonemes || !ev.observed) return false;
    const w = this.words[at], next = this.words[at + 1];
    if (!next) return false;
    const said = this.phonemes.slice(w.start, w.end);
    if (ev.observed.length < 2 || !said.startsWith(ev.observed)) return false;
    const rest = said.slice(ev.observed.length);
    return rest.length >= 2 && this.phonemes.slice(next.start, next.end).startsWith(rest);
  }

  private checker(ev: CheckerEvent): EngineEvent[] {
    if (this.dropped.has(ev.id)) return [];
    const t = this.tracked.get(ev.id);
    if (t) {
      t.last = { ...ev, state: t.last.state };
      if (ev.state === "suspected" || ev.state === "confirmed") {
        // Raised again for the same word (a new wrong attempt) cancels a pending self-correction.
        if (t.shown) t.wentBack = false;
        else if (t.engineState === "resolved") t.raisedSeq = this.seq;
      }
      t.engineState = ev.state;
      if (ev.state === "confirmed" && !t.shown && !this.unstable && this.shown !== null && this.shown > t.to) return [this.show(t)];
      return [];
    }
    if (ev.state === "resolved" || ev.state === "uncertain") return [];
    const r = this.range(ev);
    if (!r) return [];
    if (this.mergedWithNext(ev, r[0]) || (this.surah !== null && this.words[r[0]].surah !== this.surah)) {
      this.dropped.add(ev.id);
      return [];
    }
    let [from, to] = r;
    const here = this.shown;
    // The engine names a skip by its first word. The skipped words run from there to just before where the reading
    // landed, and the skip begins where reading left off before that jump.
    const skip = ev.errorClass === "omitted_word" || ev.errorClass === "skipped_passage";
    const jump = this.lastJump;
    const skipOfJump = skip && here !== null && jump !== null && from >= jump.from - 1 && from <= jump.from + 2 && jump.to <= here;
    if (skipOfJump && ev.errorClass === "skipped_passage" && to < jump!.to - 1) {
      to = jump!.to - 1;
      const a = this.words[from], b = this.words[to];
      ev = { ...ev, location: { surah: a.surah, ayah: a.ayah, word: a.word, from: { surah: a.surah, ayah: a.ayah, word: a.word }, to: { surah: b.surah, ayah: b.ayah, word: b.word } } as unknown as WordRef };
    }
    const unsettled = this.unstable || here === null;
    // Far from where the reciter is: not recitation. While the place is unsettled, the issue may be ahead of it.
    const plausible = here === null || skipOfJump ||
      (to >= here - (unsettled ? UNSETTLED_REACH : ISSUE_BEHIND) && from <= here + (unsettled ? UNSETTLED_REACH : ISSUE_AHEAD));
    if (!plausible) {
      this.dropped.add(ev.id);
      return [];
    }
    if (this.unstable && !skip && ++this.stretchIssues >= TALK_ISSUES) {
      // A burst: the reciter is talking to someone. None of this stretch's issues are mistakes.
      for (const o of [...this.tracked.values()]) if (!o.shown && o.stretch === this.stretch) {
        this.tracked.delete(o.id);
        this.dropped.add(o.id);
      }
      this.dropped.add(ev.id);
      return [];
    }
    // A new issue on a word that already shows a mark (another attempt) keeps that mark from being cleared.
    for (const o of this.tracked.values()) if (o.shown && o.from <= to && from <= o.to) o.wentBack = false;
    this.tracked.set(ev.id, {
      id: ev.id, from, to, last: ev, engineState: ev.state, shown: false, raisedSeq: this.seq, wentBack: false, needsConfirm: unsettled,
      stretch: this.unstable ? this.stretch : 0,
    });
    const t2 = this.tracked.get(ev.id)!;
    return ev.state === "confirmed" && !this.unstable && here !== null && here > to ? [this.show(t2)] : [];
  }
}
