import React, { useState, useEffect, useRef } from 'react';
import { useApp } from '../context/AppContext';
import { Play, Pause, RotateCcw, Waves, Wind } from 'lucide-react';
import { soundManager } from '../utils/soundHaptics';
import { BreathPacerModal } from '../components/modals/BreathPacerModal';

export const UrgeSurfingScreen: React.FC = () => {
  const { state, logUrgeWave, showToast } = useApp();

  const [secondsRemaining, setSecondsRemaining] = useState<number>(600); // 10 minutes default
  const [isRunning, setIsRunning] = useState<boolean>(false);
  const [ambientSound, setAmbientSound] = useState<boolean>(false);
  const [isBreathOpen, setIsBreathOpen] = useState<boolean>(false);

  // Protocol parameters
  const [preIntensity, setPreIntensity] = useState<number>(7);
  const [postIntensity, setPostIntensity] = useState<number>(3);
  const [trigger, setTrigger] = useState<string>('');
  const [want, setWant] = useState<string>('');
  const [choice, setChoice] = useState<string>('Box Breathing & herbal tea');
  const [note, setNote] = useState<string>('');
  const [selectedSensations, setSelectedSensations] = useState<string[]>([
    'Facial Heat / Flush',
    'Chest Tightness'
  ]);
  const [selectedContextTags, setSelectedContextTags] = useState<string[]>([
    'Late Evening',
    'Boredom / Aimless'
  ]);

  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const secondsRef = useRef(secondsRemaining);
  useEffect(() => {
    secondsRef.current = secondsRemaining;
  }, [secondsRemaining]);

  const somaticOptions = [
    'Facial Heat / Flush',
    'Restless Limbs',
    'Clenched Jaw',
    'Chest Tightness',
    'Shallow Breath',
    'Stomach Knot',
    'Racing Thoughts'
  ];

  const contextOptions = [
    'Late Evening',
    'Boredom / Aimless',
    'Screen Trigger',
    'Fatigue / Exhaustion',
    'Work Stress',
    'Social Friction'
  ];

  // Timer countdown
  useEffect(() => {
    if (!isRunning) return;

    const timer = setInterval(() => {
      setSecondsRemaining(prev => {
        if (prev <= 1) {
          setIsRunning(false);
          soundManager.playChime('levelUp');
          showToast('Wave timer complete. Record your post-intensity.');
          return 0;
        }
        return prev - 1;
      });
    }, 1000);

    return () => clearInterval(timer);
  }, [isRunning, showToast]);

  // Sine Wave Canvas Animation - Smooth 60fps loop decoupled from 1-second state ticks
  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const prefersReducedMotion =
      typeof window !== 'undefined' &&
      typeof window.matchMedia === 'function' &&
      window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    let animId = 0;
    let step = 0;

    const drawFrame = () => {
      const width = canvas.width;
      const height = canvas.height;
      const styles = typeof window !== 'undefined' ? getComputedStyle(document.documentElement) : null;
      const emberColor = styles?.getPropertyValue('--ember').trim() || 'rgb(228, 87, 46)';

      ctx.clearRect(0, 0, width, height);
      ctx.beginPath();
      ctx.lineWidth = 2.5;
      ctx.strokeStyle = emberColor;

      const progress = (600 - secondsRef.current) / 600;
      const amplitude = 20 * (1 + Math.sin(progress * Math.PI));

      for (let x = 0; x < width; x++) {
        const y = height / 2 + Math.sin(x * 0.03 + step) * amplitude * Math.cos(step * 0.4);
        if (x === 0) {
          ctx.moveTo(x, y);
        } else {
          ctx.lineTo(x, y);
        }
      }
      ctx.stroke();
    };

    if (prefersReducedMotion) {
      drawFrame();
      return;
    }

    const render = () => {
      step += 0.035;
      drawFrame();
      animId = requestAnimationFrame(render);
    };

    render();

    return () => cancelAnimationFrame(animId);
  }, []);

  const toggleSensation = (s: string) => {
    setSelectedSensations(prev =>
      prev.includes(s) ? prev.filter(item => item !== s) : [...prev, s]
    );
  };

  const toggleContextTag = (t: string) => {
    setSelectedContextTags(prev =>
      prev.includes(t) ? prev.filter(item => item !== t) : [...prev, t]
    );
  };

  const handleToggleAmbient = () => {
    const next = !ambientSound;
    setAmbientSound(next);
    soundManager.toggleAmbient(next);
  };

  const elapsedSec = 600 - secondsRemaining;
  const currentPhase =
    elapsedSec < 150
      ? {
          step: 1,
          name: 'Phase 1: Interoception (0:00–2:30)',
          guidance: 'Notice where the urge lives physically (chest, throat, solar plexus, skin heat). Observe without judging.',
          badgeColor: 'bg-[var(--surface)] text-[var(--cat-mind)] border-[var(--line)]'
        }
      : elapsedSec < 360
      ? {
          step: 2,
          name: 'Phase 2: Cresting (2:30–6:00)',
          guidance: 'Dopamine and autonomic arousal peak here. Inhale 4s, exhale 4s. The wave naturally breaks and flattens.',
          badgeColor: 'bg-[var(--ember-soft)] text-[var(--ember-text)] border-[var(--ember)]/30'
        }
      : {
          step: 3,
          name: 'Phase 3: Subsidence & Choice (6:00–10:00)',
          guidance: 'Physiological arousal is draining. Reconnect with agency and execute your constructive alternative.',
          badgeColor: 'bg-[var(--surface)] text-[var(--ok)] border-[var(--line)]'
        };

  const handleCompleteWave = (status: 'SURFED' | 'RESISTED') => {
    const finalTrigger = trigger.trim() || 'Spontaneous urge wave';
    const finalWant = want.trim() || 'Compulsive habit impulse';
    const finalChoice = choice.trim() || 'Mindful breath & recovery pause';
    const finalNote = note.trim() || `Observed wave crest across ${Math.round((600 - secondsRemaining) / 60)}m.`;

    logUrgeWave({
      trigger: finalTrigger,
      preIntensity,
      postIntensity,
      want: finalWant,
      choice: finalChoice,
      note: finalNote,
      somaticSensations: selectedSensations,
      contextTags: selectedContextTags,
      outcomeStatus: status,
      durationSeconds: 600 - secondsRemaining || 600
    });
    soundManager.playChime('levelUp');
    showToast(`Urge logged: ${status === 'SURFED' ? 'Surfed clean (+35 XP)' : 'Resisted (+25 XP)'}`);
    setSecondsRemaining(600);
    setIsRunning(false);
  };

  const formatTimer = (sec: number) => {
    const m = Math.floor(sec / 60);
    const s = sec % 60;
    return `${m}:${s < 10 ? '0' : ''}${s}`;
  };

  return (
    <div className="flex flex-col gap-4">
      {/* Title */}
      <div className="flex flex-wrap items-center justify-between gap-3 px-1">
        <div>
          <h2 className="text-xl font-semibold tracking-tight text-[var(--text)] flex items-center gap-2">
            <Waves className="w-5 h-5 stroke-[1.75] text-[var(--ember-text)]" />
            <span>Urge Surfing Protocol</span>
          </h2>
          <p className="text-xs text-[var(--text-2)] mt-0.5">
            Marlatt MBRP: Autonomic craving waves crest and dissolve within 10 minutes when observed without reacting
          </p>
        </div>

        <button
          type="button"
          onClick={handleToggleAmbient}
          className={`px-3.5 py-2 min-h-[44px] rounded-xl text-xs font-medium border transition-colors flex items-center gap-2 ${
            ambientSound
              ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)] font-semibold'
              : 'bg-[var(--surface)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
          }`}
        >
          <Waves className="w-4 h-4 stroke-[1.75]" />
          <span>{ambientSound ? 'Ambient On' : 'Brown Noise'}</span>
        </button>
      </div>

      {/* Wave Timer & Harmonic Canvas Card */}
      <div className="rounded-xl bg-[var(--surface)] border border-[var(--line)] p-6 flex flex-col items-center gap-5">
        <canvas
          ref={canvasRef}
          width={400}
          height={100}
          className="w-full max-w-sm h-24 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]"
        />

        <div className="text-5xl font-semibold font-mono tabular-nums tracking-widest text-[var(--ember-text)]">
          {formatTimer(secondsRemaining)}
        </div>

        {/* 3-Phase Biological Wave Guidance */}
        <div className="w-full max-w-sm p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-1.5 text-center">
          <div className="flex items-center justify-center gap-2">
            <span className={`text-[10px] font-semibold px-2.5 py-0.5 rounded-lg border ${currentPhase.badgeColor}`}>
              {currentPhase.name}
            </span>
          </div>
          <p className="text-xs text-[var(--text-2)] font-medium leading-relaxed">
            {currentPhase.guidance}
          </p>
        </div>

        <p className="text-xs text-[var(--text-2)] text-center max-w-xs font-medium leading-relaxed">
          Autonomic Reset: Cyclic Sigh (double inhale 2s+1s, long exhale 6s) or Box (4-4-4-4)
        </p>

        {/* Timer Action Buttons */}
        <div className="flex flex-wrap items-center justify-center gap-2.5">
          <button
            type="button"
            onClick={() => setIsRunning(!isRunning)}
            className="py-3 px-6 min-h-[48px] rounded-xl bg-[var(--primary)] text-[var(--on-primary)] font-semibold text-sm flex items-center gap-2 hover:opacity-90 transition-opacity"
          >
            {isRunning ? <Pause className="w-4 h-4 stroke-[1.75]" /> : <Play className="w-4 h-4 stroke-[1.75]" />}
            <span>{isRunning ? 'Pause Wave' : 'Ride The Wave'}</span>
          </button>
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setIsBreathOpen(true);
            }}
            className="py-3 px-4 min-h-[48px] rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-[var(--text)] font-medium text-xs flex items-center gap-1.5 transition-colors"
          >
            <Wind className="w-4 h-4 stroke-[1.75] text-[var(--ok)]" />
            <span>Cyclic Sigh Pacer</span>
          </button>
          <button
            type="button"
            onClick={() => {
              setIsRunning(false);
              setSecondsRemaining(600);
            }}
            aria-label="Reset wave timer to 10 minutes"
            className="p-3 min-w-[48px] min-h-[48px] rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center transition-colors"
            title="Reset to 10:00"
          >
            <RotateCcw className="w-4 h-4 stroke-[1.75]" />
          </button>
        </div>
      </div>

      {/* Intensity Sliders */}
      <div className="rounded-xl bg-[var(--surface)] border border-[var(--line)] p-5 flex flex-col gap-4">
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div className="p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">
            <div className="flex justify-between items-center text-xs font-medium text-[var(--text)] mb-2">
              <span>Pre-Wave Intensity</span>
              <span className="text-[var(--ember-text)] font-mono tabular-nums font-semibold text-sm">{preIntensity} / 10</span>
            </div>
            <input
              type="range"
              min={1}
              max={10}
              value={preIntensity}
              onChange={e => setPreIntensity(Number(e.target.value))}
              className="w-full accent-[var(--ember)] cursor-pointer"
            />
          </div>

          <div className="p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">
            <div className="flex justify-between items-center text-xs font-medium text-[var(--text)] mb-2">
              <span>Post-Wave Intensity</span>
              <span className="text-[var(--ok)] font-mono tabular-nums font-semibold text-sm">{postIntensity} / 10</span>
            </div>
            <input
              type="range"
              min={0}
              max={10}
              value={postIntensity}
              onChange={e => setPostIntensity(Number(e.target.value))}
              className="w-full accent-[var(--primary)] cursor-pointer"
            />
          </div>
        </div>

        {/* Somatic Sensation Chips */}
        <div>
          <label className="text-[11px] font-semibold text-[var(--text-2)] uppercase tracking-wider block mb-2">
            Body Sensations (Where do you feel it?)
          </label>
          <div className="flex flex-wrap gap-2">
            {somaticOptions.map(s => {
              const active = selectedSensations.includes(s);
              return (
                <button
                  key={s}
                  type="button"
                  onClick={() => toggleSensation(s)}
                  className={`px-3 py-2 min-h-[44px] rounded-lg text-xs font-medium border transition-colors ${
                    active
                      ? 'bg-[var(--primary)] border-[var(--primary)] text-[var(--on-primary)] font-semibold'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
                  }`}
                >
                  {s}
                </button>
              );
            })}
          </div>
        </div>

        {/* Context / Trigger Tags */}
        <div>
          <label className="text-[11px] font-semibold text-[var(--text-2)] uppercase tracking-wider block mb-2">
            Context & Triggers
          </label>
          <div className="flex flex-wrap gap-2">
            {contextOptions.map(t => {
              const active = selectedContextTags.includes(t);
              return (
                <button
                  key={t}
                  type="button"
                  onClick={() => toggleContextTag(t)}
                  className={`px-3 py-2 min-h-[44px] rounded-lg text-xs font-medium border transition-colors ${
                    active
                      ? 'bg-[var(--ember)] border-[var(--ember)] text-[var(--on-ember)] font-semibold'
                      : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] hover:border-[var(--line-strong)]'
                  }`}
                >
                  {t}
                </button>
              );
            })}
          </div>
        </div>

        {/* Reflection Inputs */}
        <div className="flex flex-col gap-2.5">
          <input
            type="text"
            placeholder="What triggered this wave? (e.g. 11pm bedtime scrolling, stressful email)..."
            value={trigger}
            onChange={e => setTrigger(e.target.value)}
            className="w-full min-h-[44px] p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:outline-none focus:border-[var(--primary)]"
          />
          <input
            type="text"
            placeholder="What was the craving pull? (e.g. sweet snack, YouTube rabbit hole, vape)..."
            value={want}
            onChange={e => setWant(e.target.value)}
            className="w-full min-h-[44px] p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:outline-none focus:border-[var(--primary)]"
          />
          <input
            type="text"
            placeholder="Constructive alternative taken (e.g. Box Breathing, cold water wash, tea)..."
            value={choice}
            onChange={e => setChoice(e.target.value)}
            className="w-full min-h-[44px] p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:outline-none focus:border-[var(--primary)]"
          />
          <textarea
            rows={2}
            placeholder="Somatic observation / reflection (e.g. noticed knot in chest peaked at min 3, dissolved with exhale)..."
            value={note}
            onChange={e => setNote(e.target.value)}
            className="w-full p-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:outline-none focus:border-[var(--primary)] resize-none"
          />
        </div>

        {/* Complete Buttons */}
        <div className="flex flex-col sm:flex-row gap-2.5 pt-2">
          <button
            type="button"
            onClick={() => handleCompleteWave('SURFED')}
            className="flex-1 py-3 px-4 min-h-[48px] rounded-xl bg-[var(--primary)] text-[var(--on-primary)] font-semibold text-xs hover:opacity-90 transition-opacity"
          >
            Wave Surfed Clean (+35 XP, +15 coins)
          </button>
          <button
            type="button"
            onClick={() => handleCompleteWave('RESISTED')}
            className="py-3 px-5 min-h-[48px] rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] font-semibold text-xs hover:border-[var(--line-strong)] transition-colors"
          >
            Resisted (+25 XP)
          </button>
        </div>
      </div>

      {/* Urge History Logs */}
      <div className="flex flex-col gap-2.5">
        <h3 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)] px-1">
          Urge Surfing History
        </h3>

        {state.urges.length === 0 ? (
          <div className="p-6 rounded-xl bg-[var(--surface)] border border-dashed border-[var(--line)] text-center text-xs text-[var(--text-2)]">
            No craving waves logged yet. When an urge arises, ride the 10-minute wave here.
          </div>
        ) : (
          state.urges.map(urge => {
            const delta = urge.preIntensity - (urge.postIntensity ?? urge.preIntensity);

            return (
              <div
                key={urge.id}
                className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-2"
              >
                <div className="flex items-center justify-between gap-2">
                  <div className="min-w-0">
                    <h4 className="text-xs font-semibold text-[var(--text)] truncate">
                      {urge.trigger || 'Craving Wave'}
                    </h4>
                    <p className="text-[11px] text-[var(--text-2)] tabular-nums mt-0.5">
                      {urge.d} at {urge.tm} • Choice: {urge.choice}
                    </p>
                  </div>

                  <div className="flex items-center gap-2 shrink-0">
                    <span className="text-[11px] font-medium tabular-nums px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--ok)] border border-[var(--line)]">
                      {delta > 0 ? `-${delta}` : '0'} Drop
                    </span>
                    <span className="text-[11px] font-semibold tabular-nums text-[var(--ember-text)]">
                      +{urge.coinsEarned} coins
                    </span>
                  </div>
                </div>

                {urge.somaticSensations.length > 0 && (
                  <div className="flex flex-wrap gap-1">
                    {urge.somaticSensations.map(s => (
                      <span key={s} className="text-[10px] px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)]">
                        {s}
                      </span>
                    ))}
                  </div>
                )}
              </div>
            );
          })
        )}
      </div>

      {isBreathOpen && (
        <BreathPacerModal
          isOpen={true}
          initialTechnique="sigh"
          onClose={() => setIsBreathOpen(false)}
        />
      )}
    </div>
  );
};
