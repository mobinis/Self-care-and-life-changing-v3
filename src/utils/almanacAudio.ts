export type AlmanacAudioCue = 'start' | 'complete' | 'rest' | 'pause';

let sharedCtx: AudioContext | null = null;

function getAudioContext(): AudioContext | null {
  if (typeof window === 'undefined') return null;
  const Ctor = window.AudioContext || (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
  if (!Ctor) return null;
  try {
    if (!sharedCtx) sharedCtx = new Ctor();
    if (sharedCtx.state === 'suspended') {
      sharedCtx.resume().catch(() => {});
    }
    return sharedCtx;
  } catch {
    return null;
  }
}

function playTone(
  ctx: AudioContext,
  freq: number,
  startOffset: number,
  duration: number,
  gainPeak: number,
  type: OscillatorType = 'sine'
) {
  const now = ctx.currentTime + startOffset;
  const osc = ctx.createOscillator();
  const gain = ctx.createGain();
  osc.type = type;
  osc.frequency.setValueAtTime(freq, now);

  gain.gain.setValueAtTime(0.0001, now);
  gain.gain.exponentialRampToValueAtTime(gainPeak, now + 0.025);
  gain.gain.exponentialRampToValueAtTime(0.0001, now + duration);

  osc.connect(gain);
  gain.connect(ctx.destination);
  osc.start(now);
  osc.stop(now + duration + 0.04);
}

/**
 * Plays a gentle synthesized harmonic chime with zero external audio assets.
 * Silently no-ops when muted, in headless environments, or if audio playback is blocked.
 */
export function playAlmanacCue(cue: AlmanacAudioCue, enabled: boolean): void {
  if (!enabled) return;
  const ctx = getAudioContext();
  if (!ctx) return;

  try {
    switch (cue) {
      case 'start':
        // Warm rising fifth (D4 -> A4)
        playTone(ctx, 293.66, 0, 0.34, 0.08, 'sine');
        playTone(ctx, 440.0, 0.11, 0.48, 0.07, 'triangle');
        break;
      case 'complete':
        // Gentle singing-bowl major ninth bloom (C5, E5, G5)
        playTone(ctx, 523.25, 0, 0.65, 0.075, 'sine');
        playTone(ctx, 659.25, 0.09, 0.72, 0.06, 'sine');
        playTone(ctx, 783.99, 0.18, 0.85, 0.05, 'triangle');
        break;
      case 'rest':
        // Soft descending warm tone (G4 -> D4)
        playTone(ctx, 392.0, 0, 0.42, 0.06, 'sine');
        playTone(ctx, 293.66, 0.16, 0.65, 0.055, 'sine');
        break;
      case 'pause':
        playTone(ctx, 329.63, 0, 0.22, 0.045, 'sine');
        break;
    }
  } catch {
    // Gracefully ignore blocked autoplay policies
  }
}
