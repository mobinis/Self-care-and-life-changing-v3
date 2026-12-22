import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Mic,
  MicOff,
  Play,
  RotateCcw,
  ShieldCheck,
  Square,
  Trash2,
} from 'lucide-react';
import {
  VOICE_PRACTICE_PROMPTS,
  analyzeVoiceTranscript,
  computeVoiceRubricAverage,
  formatSecondsClock,
  type VoiceRubricScores,
} from '../engines/voicePracticeEngine';

const RUBRIC_LABELS = ['Emerging', 'Developing', 'Clear', 'Steady'] as const;

export const VoicePracticeStudio: React.FC = () => {
  const [selectedPromptId, setSelectedPromptId] = useState(VOICE_PRACTICE_PROMPTS[0].id);
  const prompt =
    VOICE_PRACTICE_PROMPTS.find((p) => p.id === selectedPromptId) ?? VOICE_PRACTICE_PROMPTS[0];

  const [timerRunning, setTimerRunning] = useState(false);
  const [elapsedSec, setElapsedSec] = useState(0);
  const [micActive, setMicActive] = useState(false);
  const [micNotice, setMicNotice] = useState<string | null>(null);
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  const [transcript, setTranscript] = useState('');
  const [rubric, setRubric] = useState<VoiceRubricScores>({
    clarity: 3,
    pace: 3,
    conciseness: 2,
    calmTone: 3,
  });

  const mediaRecorderRef = useRef<MediaRecorder | null>(null);
  const streamRef = useRef<MediaStream | null>(null);
  const chunksRef = useRef<Blob[]>([]);

  useEffect(() => {
    if (!timerRunning) return;
    const id = window.setInterval(() => {
      setElapsedSec((s) => s + 1);
    }, 1000);
    return () => window.clearInterval(id);
  }, [timerRunning]);

  // Always revoke any in-memory audio URL and stop active mic tracks on unmount
  useEffect(() => {
    return () => {
      if (streamRef.current) {
        streamRef.current.getTracks().forEach((t) => t.stop());
        streamRef.current = null;
      }
      if (previewUrl) {
        URL.revokeObjectURL(previewUrl);
      }
    };
  }, [previewUrl]);

  const discardRecording = () => {
    if (previewUrl) {
      URL.revokeObjectURL(previewUrl);
      setPreviewUrl(null);
    }
    chunksRef.current = [];
  };

  const stopRecording = () => {
    if (mediaRecorderRef.current && mediaRecorderRef.current.state !== 'inactive') {
      mediaRecorderRef.current.stop();
    }
    if (streamRef.current) {
      streamRef.current.getTracks().forEach((t) => t.stop());
      streamRef.current = null;
    }
    setMicActive(false);
    setTimerRunning(false);
  };

  const startLocalRecording = async () => {
    setMicNotice(null);
    if (typeof window === 'undefined' || !navigator.mediaDevices?.getUserMedia || typeof MediaRecorder === 'undefined') {
      setMicNotice('Microphone recording is unavailable in this browser. Zero-Mic Timed Prompt Mode is ready below.');
      return;
    }
    try {
      discardRecording();
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      streamRef.current = stream;
      const recorder = new MediaRecorder(stream);
      chunksRef.current = [];
      recorder.ondataavailable = (ev) => {
        if (ev.data.size > 0) chunksRef.current.push(ev.data);
      };
      recorder.onstop = () => {
        if (chunksRef.current.length > 0) {
          const blob = new Blob(chunksRef.current, { type: recorder.mimeType || 'audio/webm' });
          setPreviewUrl(URL.createObjectURL(blob));
        }
      };
      recorder.start();
      mediaRecorderRef.current = recorder;
      setElapsedSec(0);
      setMicActive(true);
      setTimerRunning(true);
    } catch {
      setMicNotice('Microphone permission was declined or unavailable. Continue cleanly with Zero-Mic Timed Prompt Mode.');
      setMicActive(false);
    }
  };

  const metrics = useMemo(
    () => analyzeVoiceTranscript(transcript, elapsedSec >= 10 ? elapsedSec : prompt.durationSec),
    [transcript, elapsedSec, prompt.durationSec]
  );

  const rubricAvg = useMemo(() => computeVoiceRubricAverage(rubric), [rubric]);

  return (
    <div className="space-y-3">
      <section className="cairn-card space-y-3">
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div className="min-w-0">
            <div className="flex items-center gap-1.5">
              <Mic className="h-4 w-4 text-[var(--ember-text)]" />
              <h3 className="text-sm font-semibold text-[var(--text)]">
                Local-First Voice &amp; Communication Practice
              </h3>
            </div>
            <p className="text-xs text-[var(--text-2)]">
              Optional in-memory audio preview with instant delete, zero uploads, and a full Zero-Mic timed practice mode.
            </p>
          </div>
          <span className="inline-flex items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] px-2 py-1 text-[11px] font-semibold text-[var(--ok)]">
            <ShieldCheck className="h-3.5 w-3.5" /> Local Only · Never Uploaded
          </span>
        </div>

        {/* Prompt Picker */}
        <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 lg:grid-cols-4">
          {VOICE_PRACTICE_PROMPTS.map((item) => {
            const active = item.id === prompt.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => {
                  setSelectedPromptId(item.id);
                  setTimerRunning(false);
                  setElapsedSec(0);
                }}
                className={`min-h-[48px] rounded-[var(--radius-ctrl)] border p-2.5 text-left transition-colors ${
                  active
                    ? 'border-[var(--ember)] bg-[var(--surface)]'
                    : 'border-[var(--line)] bg-[var(--surface-sunken)] hover:border-[var(--line-strong)]'
                }`}
              >
                <p className="font-mono-num text-[10px] font-bold uppercase text-[var(--ember-text)]">
                  {item.category} · {item.durationSec}s
                </p>
                <p className="mt-0.5 text-xs font-semibold text-[var(--text)]">{item.title}</p>
              </button>
            );
          })}
        </div>

        {/* Active Prompt + Timer */}
        <div className="cairn-sunken space-y-2.5 p-3">
          <div className="flex flex-wrap items-start justify-between gap-2">
            <div className="min-w-0 space-y-1">
              <p className="text-xs font-semibold text-[var(--text)]">{prompt.prompt}</p>
              <p className="text-[11px] text-[var(--text-2)]">Focus cue: {prompt.focusCue}</p>
            </div>
            <div className="shrink-0 text-right font-mono-num">
              <p className="text-xl font-bold text-[var(--ember-text)]">
                {formatSecondsClock(elapsedSec)}
              </p>
              <p className="text-[10px] text-[var(--text-2)]">
                Target {formatSecondsClock(prompt.durationSec)}
              </p>
            </div>
          </div>

          <div className="flex flex-wrap gap-2">
            {!micActive ? (
              <button
                type="button"
                onClick={startLocalRecording}
                className="flex min-h-[38px] items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-3 text-xs font-semibold text-[var(--on-ember)]"
              >
                <Mic className="h-3.5 w-3.5" /> Record Locally
              </button>
            ) : (
              <button
                type="button"
                onClick={stopRecording}
                className="flex min-h-[38px] items-center gap-1.5 rounded-[var(--radius-ctrl)] bg-[var(--danger)] px-3 text-xs font-semibold text-[var(--surface)]"
              >
                <Square className="h-3.5 w-3.5" /> Stop Recording
              </button>
            )}
            <button
              type="button"
              onClick={() => setTimerRunning((r) => !r)}
              className="flex min-h-[38px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface)] px-3 text-xs font-semibold text-[var(--text)]"
            >
              {timerRunning ? <Square className="h-3.5 w-3.5" /> : <Play className="h-3.5 w-3.5" />}
              {timerRunning ? 'Pause Zero-Mic Timer' : 'Start Zero-Mic Timer'}
            </button>
            <button
              type="button"
              onClick={() => {
                if (micActive) stopRecording();
                setTimerRunning(false);
                setElapsedSec(0);
              }}
              className="flex min-h-[38px] items-center gap-1.5 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] px-3 text-xs font-semibold text-[var(--text-2)]"
            >
              <RotateCcw className="h-3.5 w-3.5" /> Reset
            </button>
          </div>

          {micNotice && (
            <div className="flex items-start gap-2 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] p-2.5 text-xs text-[var(--text-2)]">
              <MicOff className="mt-0.5 h-3.5 w-3.5 shrink-0 text-[var(--warn)]" />
              <span>{micNotice}</span>
            </div>
          )}

          {previewUrl && (
            <div className="flex flex-wrap items-center gap-2 rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface)] p-2.5">
              <audio controls src={previewUrl} className="h-9 min-w-[200px] flex-1" />
              <button
                type="button"
                onClick={discardRecording}
                className="flex min-h-[36px] items-center gap-1 rounded-[var(--radius-ctrl)] border border-[var(--danger)]/40 bg-[var(--danger-soft)] px-2.5 text-xs font-semibold text-[var(--danger)]"
              >
                <Trash2 className="h-3.5 w-3.5" /> Delete Audio Now
              </button>
            </div>
          )}
        </div>
      </section>

      {/* Tier 1 Transcript Metrics + Tier 3 Self-Rubric */}
      <div className="grid grid-cols-1 gap-3 lg:grid-cols-2">
        <section className="cairn-card space-y-2.5">
          <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
            Tier 1 Local Transcript Pace &amp; Filler Check
          </h4>
          <textarea
            value={transcript}
            onChange={(e) => setTranscript(e.target.value)}
            rows={4}
            placeholder="Paste or type what you said (or key talking points) to estimate speaking pace and filler words offline..."
            className="w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] p-2.5 text-xs text-[var(--text)]"
          />
          <div className="grid grid-cols-3 gap-2 text-center">
            <div className="cairn-sunken p-2">
              <p className="font-mono-num text-sm font-bold text-[var(--text)]">{metrics.wordCount}</p>
              <p className="text-[10px] text-[var(--text-2)]">Words</p>
            </div>
            <div className="cairn-sunken p-2">
              <p className="font-mono-num text-sm font-bold text-[var(--ember-text)]">
                {metrics.estimatedWpm > 0 ? `${metrics.estimatedWpm} wpm` : '—'}
              </p>
              <p className="text-[10px] text-[var(--text-2)]">{metrics.paceLabel}</p>
            </div>
            <div className="cairn-sunken p-2">
              <p className="font-mono-num text-sm font-bold text-[var(--text)]">{metrics.fillerTotal}</p>
              <p className="text-[10px] text-[var(--text-2)]">Filler words</p>
            </div>
          </div>
          {metrics.fillerTotal > 0 && (
            <p className="font-mono-num text-[11px] text-[var(--text-2)]">
              Detected:{' '}
              {Object.entries(metrics.fillerCounts)
                .map(([word, count]) => `"${word}" ×${count}`)
                .join(', ')}
            </p>
          )}
        </section>

        <section className="cairn-card space-y-2.5">
          <div className="flex items-center justify-between gap-2">
            <h4 className="text-xs font-bold uppercase tracking-wider text-[var(--text-2)]">
              Tier 3 Self-Assessment Rubric
            </h4>
            <span className="font-mono-num text-xs font-bold text-[var(--ember-text)]">
              Avg {rubricAvg}/4
            </span>
          </div>
          <div className="space-y-2.5">
            {(
              [
                { key: 'clarity', label: 'Clarity of main point' },
                { key: 'pace', label: 'Calm, deliberate pacing' },
                { key: 'conciseness', label: 'Conciseness & structure' },
                { key: 'calmTone', label: 'Steady, grounded tone' },
              ] as const
            ).map((dim) => (
              <div key={dim.key} className="space-y-1">
                <p className="text-xs font-medium text-[var(--text)]">{dim.label}</p>
                <div className="grid grid-cols-4 gap-1">
                  {RUBRIC_LABELS.map((lbl, idx) => {
                    const val = idx + 1;
                    const active = rubric[dim.key] === val;
                    return (
                      <button
                        key={lbl}
                        type="button"
                        onClick={() => setRubric((prev) => ({ ...prev, [dim.key]: val }))}
                        className={`min-h-[34px] rounded-[var(--radius-ctrl)] border px-1 text-[11px] font-semibold ${
                          active
                            ? 'border-[var(--ember)] bg-[var(--ember-soft)] text-[var(--ember-text)]'
                            : 'border-[var(--line)] bg-[var(--surface-sunken)] text-[var(--text-2)]'
                        }`}
                      >
                        {lbl}
                      </button>
                    );
                  })}
                </div>
              </div>
            ))}
          </div>
          <p className="text-[11px] text-[var(--text-2)]">
            Practice aid only — not speech therapy or clinical assessment. Native Android recording remains intentionally gated pending owner permission review.
          </p>
        </section>
      </div>
    </div>
  );
};
