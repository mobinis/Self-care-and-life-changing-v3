export interface VoicePracticePrompt {
  id: string;
  title: string;
  category: string;
  durationSec: number;
  prompt: string;
  focusCue: string;
}

export interface VoiceTranscriptMetrics {
  wordCount: number;
  estimatedWpm: number;
  paceLabel: 'Unmeasured' | 'Calm & Slow' | 'Balanced' | 'Brisk';
  fillerTotal: number;
  fillerCounts: Record<string, number>;
}

export interface VoiceRubricScores {
  clarity: number;
  pace: number;
  conciseness: number;
  calmTone: number;
}

export const VOICE_PRACTICE_PROMPTS: VoicePracticePrompt[] = [
  {
    id: 'vp_english_clarity',
    title: 'Clear 60s Explanation',
    category: 'English Clarity',
    durationSec: 60,
    prompt: 'Explain one simple concept you learned this week as if speaking to a curious friend.',
    focusCue: 'Pause cleanly for one full beat at the end of each key sentence.',
  },
  {
    id: 'vp_interview_story',
    title: 'Structured Interview Story',
    category: 'Interview',
    durationSec: 90,
    prompt: 'Share a problem you solved: Context → Action → Measurable Outcome in under 90 seconds.',
    focusCue: 'Lead with the result in the final 15 seconds so it lands crisply.',
  },
  {
    id: 'vp_calm_boundary',
    title: 'Calm Boundary Statement',
    category: 'Boundaries',
    durationSec: 45,
    prompt: 'Politely decline an unscheduled request while preserving goodwill and offering one clear option.',
    focusCue: 'Keep your voice low, steady, and free of over-apologizing.',
  },
  {
    id: 'vp_client_pitch',
    title: 'Value-First Offer Pitch',
    category: 'Communication',
    durationSec: 60,
    prompt: 'Describe who you help, what specific pain you reduce, and one concrete next step.',
    focusCue: 'Use concrete everyday words instead of jargon.',
  },
];

const FILLER_PATTERNS: Array<{ label: string; regex: RegExp }> = [
  { label: 'um', regex: /\bum+\b/gi },
  { label: 'uh', regex: /\buh+\b/gi },
  { label: 'like', regex: /\blike\b/gi },
  { label: 'actually', regex: /\bactually\b/gi },
  { label: 'basically', regex: /\bbasically\b/gi },
  { label: 'you know', regex: /\byou know\b/gi },
  { label: 'sort of', regex: /\bsort of\b/gi },
];

export function formatSecondsClock(totalSeconds: number): string {
  const safe = Math.max(0, Math.floor(Number.isFinite(totalSeconds) ? totalSeconds : 0));
  const m = Math.floor(safe / 60);
  const s = safe % 60;
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
}

export function analyzeVoiceTranscript(
  transcript: string,
  durationSeconds: number
): VoiceTranscriptMetrics {
  const trimmed = transcript.trim();
  const words = trimmed ? trimmed.split(/\s+/).filter(Boolean) : [];
  const wordCount = words.length;
  const safeSec = Math.max(1, Math.floor(Number.isFinite(durationSeconds) ? durationSeconds : 0));
  const estimatedWpm =
    wordCount === 0 || durationSeconds <= 0 ? 0 : Math.round((wordCount / safeSec) * 60);

  let paceLabel: VoiceTranscriptMetrics['paceLabel'] = 'Unmeasured';
  if (estimatedWpm > 0) {
    if (estimatedWpm < 110) paceLabel = 'Calm & Slow';
    else if (estimatedWpm <= 160) paceLabel = 'Balanced';
    else paceLabel = 'Brisk';
  }

  const fillerCounts: Record<string, number> = {};
  let fillerTotal = 0;
  if (trimmed) {
    for (const { label, regex } of FILLER_PATTERNS) {
      const matches = trimmed.match(regex);
      if (matches && matches.length > 0) {
        fillerCounts[label] = matches.length;
        fillerTotal += matches.length;
      }
    }
  }

  return {
    wordCount,
    estimatedWpm,
    paceLabel,
    fillerTotal,
    fillerCounts,
  };
}

export function computeVoiceRubricAverage(scores: VoiceRubricScores): number {
  const clamp = (v: number) => Math.max(1, Math.min(4, Number.isFinite(v) ? v : 1));
  const avg =
    (clamp(scores.clarity) +
      clamp(scores.pace) +
      clamp(scores.conciseness) +
      clamp(scores.calmTone)) /
    4;
  return Math.round(avg * 10) / 10;
}
