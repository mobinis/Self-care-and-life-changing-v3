import React, { useState, useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import { ExerciseMovementPattern } from '../../types';
import { Activity, CheckCircle2, ChevronRight, Dumbbell } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { evaluateWeeklyMuscleBalance } from '../../utils/workoutScience';

export type MuscleGroupKey =
  | 'chest'
  | 'shoulders'
  | 'biceps'
  | 'triceps'
  | 'abs'
  | 'lats'
  | 'back'
  | 'glutes'
  | 'quads'
  | 'hamstrings'
  | 'calves';

export const BodyMuscleHeatmap: React.FC<{
  onSelectRoutinePattern?: (pattern: ExerciseMovementPattern) => void;
}> = ({ onSelectRoutinePattern }) => {
  const { state } = useApp();
  const [viewOrientation, setViewOrientation] = useState<'front' | 'back' | 'both'>('both');
  const [selectedMuscle, setSelectedMuscle] = useState<MuscleGroupKey | null>('chest');

  const weeklyBalance = useMemo(
    () => evaluateWeeklyMuscleBalance(state.workoutSessions),
    [state.workoutSessions]
  );

  // Compute 7-day volume per muscle group from workout sessions
  const muscleVolumeMap = useMemo(() => {
    const oneWeekAgo = Date.now() - 7 * 24 * 60 * 60 * 1000;
    const recentSessions = (state.workoutSessions || []).filter(s => s.timestamp >= oneWeekAgo);

    const counts: Record<MuscleGroupKey, { sets: number; exercises: Set<string> }> = {
      chest: { sets: 0, exercises: new Set() },
      shoulders: { sets: 0, exercises: new Set() },
      biceps: { sets: 0, exercises: new Set() },
      triceps: { sets: 0, exercises: new Set() },
      abs: { sets: 0, exercises: new Set() },
      lats: { sets: 0, exercises: new Set() },
      back: { sets: 0, exercises: new Set() },
      glutes: { sets: 0, exercises: new Set() },
      quads: { sets: 0, exercises: new Set() },
      hamstrings: { sets: 0, exercises: new Set() },
      calves: { sets: 0, exercises: new Set() }
    };

    recentSessions.forEach(session => {
      (session.exercises || []).forEach(exLog => {
        const completedSets = (exLog.sets || []).filter(s => s.isCompleted).length;
        if (completedSets === 0) return;

        const name = exLog.exerciseName.toLowerCase();
        const pattern = exLog.pattern;

        if (pattern === 'push' || name.includes('push') || name.includes('dip') || name.includes('press') || name.includes('chest')) {
          counts.chest.sets += completedSets;
          counts.chest.exercises.add(exLog.exerciseName);
          counts.shoulders.sets += Math.ceil(completedSets * 0.7);
          counts.shoulders.exercises.add(exLog.exerciseName);
          counts.triceps.sets += Math.ceil(completedSets * 0.8);
          counts.triceps.exercises.add(exLog.exerciseName);
        } else if (pattern === 'pull' || name.includes('pull') || name.includes('chin') || name.includes('row')) {
          counts.lats.sets += completedSets;
          counts.lats.exercises.add(exLog.exerciseName);
          counts.back.sets += Math.ceil(completedSets * 0.8);
          counts.back.exercises.add(exLog.exerciseName);
          counts.biceps.sets += Math.ceil(completedSets * 0.7);
          counts.biceps.exercises.add(exLog.exerciseName);
        } else if (pattern === 'legs' || name.includes('squat') || name.includes('lunge') || name.includes('jump')) {
          counts.quads.sets += completedSets;
          counts.quads.exercises.add(exLog.exerciseName);
          counts.glutes.sets += Math.ceil(completedSets * 0.8);
          counts.glutes.exercises.add(exLog.exerciseName);
          counts.hamstrings.sets += Math.ceil(completedSets * 0.7);
          counts.hamstrings.exercises.add(exLog.exerciseName);
          counts.calves.sets += Math.ceil(completedSets * 0.5);
          counts.calves.exercises.add(exLog.exerciseName);
        } else if (pattern === 'core' || name.includes('plank') || name.includes('hollow') || name.includes('crunch') || name.includes('leg raise')) {
          counts.abs.sets += completedSets;
          counts.abs.exercises.add(exLog.exerciseName);
        } else {
          counts.abs.sets += Math.ceil(completedSets * 0.5);
          counts.abs.exercises.add(exLog.exerciseName);
        }
      });
    });

    return counts;
  }, [state.workoutSessions]);

  // Ink & Ember 5-step monochromatic ember intensity ramp (--heat-0..4)
  const getMuscleFill = (key: MuscleGroupKey, isSelected: boolean) => {
    if (isSelected) return 'var(--ember)';
    const sets = muscleVolumeMap[key]?.sets || 0;
    if (sets === 0) return 'var(--heat-0)';
    if (sets < 4) return 'var(--heat-1)';
    if (sets < 8) return 'var(--heat-2)';
    return 'var(--heat-3)';
  };

  const getMuscleStroke = (key: MuscleGroupKey, isSelected: boolean) => {
    if (isSelected) return 'var(--text)';
    const sets = muscleVolumeMap[key]?.sets || 0;
    if (sets === 0) return 'var(--line-strong)';
    return 'var(--ember-text)';
  };

  const muscleMeta: Record<MuscleGroupKey, { name: string; pattern: ExerciseMovementPattern; desc: string; targets: string }> = {
    chest: { name: 'Pectoralis Major & Minor', pattern: 'push', desc: 'Clavicular & sternal chest plates for pressing and dips.', targets: 'Standard Push-ups, Dips, Ring Flies' },
    shoulders: { name: 'Anterior & Lateral Deltoids', pattern: 'push', desc: 'Overhead pressing and scapular stabilization.', targets: 'Pike Push-ups, Handstand Holds, Planche Leans' },
    biceps: { name: 'Biceps Brachii & Brachialis', pattern: 'pull', desc: 'Elbow flexors and forearm supination drivers for vertical pulling.', targets: 'Chin-ups, Commando Pull-ups, Inverted Rows' },
    triceps: { name: 'Triceps (3 Heads)', pattern: 'push', desc: 'Lateral, long, and medial heads for lockouts and dips.', targets: 'Diamond Push-ups, Dips, Tiger Bend Push-ups' },
    abs: { name: 'Rectus Abdominis & Obliques', pattern: 'core', desc: 'Anterior core bracing and anti-extension trunk stability.', targets: 'Hanging Leg Raises, Hollow Body, L-Sit' },
    lats: { name: 'Latissimus Dorsi', pattern: 'pull', desc: 'Primary vertical and horizontal pulling musculature.', targets: 'Wide-Grip Pull-ups, Archer Pull-ups, Front Lever' },
    back: { name: 'Trapezius & Rhomboids', pattern: 'pull', desc: 'Upper and mid-back scaffolding for posture and scapular retraction.', targets: 'Face Pulls, Australian Rows, Scapular Pulls' },
    glutes: { name: 'Gluteus Maximus & Medius', pattern: 'legs', desc: 'Posterior chain hip extension and pelvic stability.', targets: 'Deep Squats, Bulgarian Split Squats, Glute Bridges' },
    quads: { name: 'Quadriceps', pattern: 'legs', desc: 'Knee extensors driving squat mechanics and deceleration.', targets: 'Pistol Squats, Sissy Squats, Step-ups' },
    hamstrings: { name: 'Hamstrings Complex', pattern: 'legs', desc: 'Posterior knee flexion and hip hinge control.', targets: 'Nordic Curls, Single-Leg Romanian Deadlifts' },
    calves: { name: 'Gastrocnemius & Soleus', pattern: 'legs', desc: 'Ankle plantarflexion and elastic gait stability.', targets: 'Single-Leg Calf Raises, Jump Rope, Box Hops' }
  };

  const handleMuscleClick = (key: MuscleGroupKey) => {
    soundManager.playChime('click');
    setSelectedMuscle(prev => (prev === key ? null : key));
  };

  const selectedData = selectedMuscle ? {
    key: selectedMuscle,
    meta: muscleMeta[selectedMuscle],
    sets: muscleVolumeMap[selectedMuscle]?.sets || 0,
    exercises: Array.from(muscleVolumeMap[selectedMuscle]?.exercises || [])
  } : null;

  return (
    <div className="flex flex-col gap-4 p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)]">
      {/* 1. Header with Orientation Switcher */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3 pb-3 border-b border-[var(--line)]">
        <div className="flex items-center gap-2.5">
          <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] text-[var(--ember-text)] flex items-center justify-center border border-[var(--line)] shrink-0">
            <Activity className="w-5 h-5 stroke-[1.75]" />
          </div>
          <div>
            <h3 className="text-sm font-semibold text-[var(--text)] flex items-center gap-2 flex-wrap">
              <span>Muscle Stimulus Map</span>
              <span className="text-[11px] px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] text-[var(--text-2)] font-medium border border-[var(--line)] tabular-nums">
                7-Day Volume
              </span>
            </h3>
            <p className="text-xs text-[var(--text-2)]">
              Tracks 7-day working sets per muscle group (Schoenfeld 2017; WHO 2020)
            </p>
          </div>
        </div>

        {/* View Orientation Controls */}
        <div className="flex items-center gap-1 p-1 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setViewOrientation('front');
            }}
            className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium transition-colors ${
              viewOrientation === 'front'
                ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                : 'text-[var(--text-2)] hover:text-[var(--text)]'
            }`}
          >
            Front
          </button>
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setViewOrientation('back');
            }}
            className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium transition-colors ${
              viewOrientation === 'back'
                ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                : 'text-[var(--text-2)] hover:text-[var(--text)]'
            }`}
          >
            Back
          </button>
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setViewOrientation('both');
            }}
            className={`min-h-[44px] px-3 py-1.5 rounded-lg text-xs font-medium transition-colors ${
              viewOrientation === 'both'
                ? 'bg-[var(--primary)] text-[var(--on-primary)] font-semibold'
                : 'text-[var(--text-2)] hover:text-[var(--text)]'
            }`}
          >
            Both
          </button>
        </div>
      </div>

      {/* WHO & Push:Pull Structural Balance Summary */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 text-xs">
        <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-start gap-2">
          <CheckCircle2 className={`w-4 h-4 stroke-[1.75] shrink-0 mt-0.5 ${weeklyBalance.meetsWhoStrengthGuideline ? 'text-[var(--ok)]' : 'text-[var(--text-2)]'}`} />
          <div className="min-w-0">
            <div className="font-semibold text-[var(--text)]">WHO Strength Coverage</div>
            <div className="text-[11px] text-[var(--text-2)] mt-0.5 tabular-nums">{weeklyBalance.whoSummary}</div>
          </div>
        </div>
        <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-start gap-2">
          <Dumbbell className="w-4 h-4 stroke-[1.75] shrink-0 mt-0.5 text-[var(--ember-text)]" />
          <div className="min-w-0">
            <div className="font-semibold text-[var(--text)]">Push : Pull Ratio</div>
            <div className="text-[11px] text-[var(--text-2)] mt-0.5 tabular-nums">{weeklyBalance.pushPullGuidance}</div>
          </div>
        </div>
      </div>

      {/* 2. Ember Intensity Legend */}
      <div className="flex flex-wrap items-center justify-between gap-2 px-3 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] font-medium text-[var(--text-2)] tabular-nums">
        <div className="flex items-center gap-1.5">
          <span className="w-3 h-3 rounded-sm border border-[var(--line-strong)]" style={{ backgroundColor: 'var(--heat-0)' }} />
          <span>Fresh (0 sets)</span>
        </div>
        <div className="flex items-center gap-1.5">
          <span className="w-3 h-3 rounded-sm border border-[var(--line)]" style={{ backgroundColor: 'var(--heat-1)' }} />
          <span>Light (1–3)</span>
        </div>
        <div className="flex items-center gap-1.5">
          <span className="w-3 h-3 rounded-sm border border-[var(--line)]" style={{ backgroundColor: 'var(--heat-2)' }} />
          <span>Building (4–7)</span>
        </div>
        <div className="flex items-center gap-1.5">
          <span className="w-3 h-3 rounded-sm border border-[var(--line)]" style={{ backgroundColor: 'var(--heat-3)' }} />
          <span>Optimal (8+)</span>
        </div>
        <div className="flex items-center gap-1.5 text-[var(--ember-text)]">
          <span className="w-3 h-3 rounded-sm border border-[var(--text)]" style={{ backgroundColor: 'var(--ember)' }} />
          <span>Selected</span>
        </div>
      </div>

      {/* Accessible Muscle Group Chip Selector */}
      <div className="flex flex-wrap gap-1.5" role="group" aria-label="Select muscle group">
        {(Object.keys(muscleMeta) as MuscleGroupKey[]).map(key => {
          const active = selectedMuscle === key;
          const sets = muscleVolumeMap[key]?.sets || 0;
          return (
            <button
              key={key}
              type="button"
              onClick={() => handleMuscleClick(key)}
              aria-pressed={active}
              className={`min-h-[44px] px-2.5 py-1.5 rounded-lg border text-xs font-medium flex items-center gap-1.5 transition-colors tabular-nums ${
                active
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)] font-semibold'
                  : 'bg-[var(--surface-sunken)] text-[var(--text-2)] border-[var(--line)] hover:text-[var(--text)]'
              }`}
            >
              <span className="capitalize">{key}</span>
              <span className="opacity-75 text-[11px]">{sets}</span>
            </button>
          );
        })}
      </div>

      {/* 3. Flat Anatomical SVG Silhouettes */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4 items-center justify-center p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
        {/* Anterior (Front View) */}
        {(viewOrientation === 'front' || viewOrientation === 'both') && (
          <div className="flex flex-col items-center">
            <span className="text-[11px] font-semibold text-[var(--text-2)] uppercase tracking-wider mb-2">
              Anterior (Front)
            </span>
            <div className="w-56 h-96 relative flex items-center justify-center">
              <svg viewBox="0 0 220 380" className="w-full h-full select-none" role="img" aria-label="Anterior muscle group volume diagram">
                {/* Head & Neck */}
                <path
                  d="M 110 16 C 96 16, 92 28, 94 42 C 95 50, 102 58, 110 60 C 118 58, 125 50, 126 42 C 128 28, 124 16, 110 16 Z"
                  fill="var(--surface)"
                  stroke="var(--line-strong)"
                  strokeWidth="1.2"
                />
                <path d="M 103 54 L 100 68 L 108 70 L 106 55 Z" fill="var(--surface)" stroke="var(--line)" strokeWidth="0.8" />
                <path d="M 117 54 L 120 68 L 112 70 L 114 55 Z" fill="var(--surface)" stroke="var(--line)" strokeWidth="0.8" />
                <path d="M 109 70 C 95 68, 76 64, 66 73" stroke="var(--line-strong)" strokeWidth="1.3" fill="none" strokeLinecap="round" />
                <path d="M 111 70 C 125 68, 144 64, 154 73" stroke="var(--line-strong)" strokeWidth="1.3" fill="none" strokeLinecap="round" />

                {/* Shoulders */}
                <g onClick={() => handleMuscleClick('shoulders')} className="cursor-pointer">
                  <path
                    d="M 66 73 C 52 75, 41 86, 39 100 C 38 111, 44 120, 52 124 C 56 116, 61 98, 67 82 Z"
                    fill={getMuscleFill('shoulders', selectedMuscle === 'shoulders')}
                    stroke={getMuscleStroke('shoulders', selectedMuscle === 'shoulders')}
                    strokeWidth="1.3"
                  />
                  <path
                    d="M 154 73 C 168 75, 179 86, 181 100 C 182 111, 176 120, 168 124 C 164 116, 159 98, 153 82 Z"
                    fill={getMuscleFill('shoulders', selectedMuscle === 'shoulders')}
                    stroke={getMuscleStroke('shoulders', selectedMuscle === 'shoulders')}
                    strokeWidth="1.3"
                  />
                </g>

                {/* Chest */}
                <g onClick={() => handleMuscleClick('chest')} className="cursor-pointer">
                  <path
                    d="M 67 75 C 84 72, 107 72, 108 76 C 109 94, 108 112, 106 116 C 94 118, 74 117, 63 103 C 61 92, 63 83, 67 75 Z"
                    fill={getMuscleFill('chest', selectedMuscle === 'chest')}
                    stroke={getMuscleStroke('chest', selectedMuscle === 'chest')}
                    strokeWidth="1.3"
                  />
                  <path
                    d="M 153 75 C 136 72, 113 72, 112 76 C 111 94, 112 112, 114 116 C 126 118, 146 117, 157 103 C 159 92, 157 83, 153 75 Z"
                    fill={getMuscleFill('chest', selectedMuscle === 'chest')}
                    stroke={getMuscleStroke('chest', selectedMuscle === 'chest')}
                    strokeWidth="1.3"
                  />
                  <line x1="110" y1="73" x2="110" y2="117" stroke="var(--bg)" strokeWidth="1.5" />
                </g>

                {/* Biceps */}
                <g onClick={() => handleMuscleClick('biceps')} className="cursor-pointer">
                  <path
                    d="M 45 112 C 40 125, 41 142, 47 155 C 54 151, 58 139, 56 121 C 55 116, 50 113, 45 112 Z"
                    fill={getMuscleFill('biceps', selectedMuscle === 'biceps')}
                    stroke={getMuscleStroke('biceps', selectedMuscle === 'biceps')}
                    strokeWidth="1.2"
                  />
                  <path
                    d="M 175 112 C 180 125, 179 142, 173 155 C 166 151, 162 139, 164 121 C 165 116, 170 113, 175 112 Z"
                    fill={getMuscleFill('biceps', selectedMuscle === 'biceps')}
                    stroke={getMuscleStroke('biceps', selectedMuscle === 'biceps')}
                    strokeWidth="1.2"
                  />
                </g>

                {/* Forearms & Hands */}
                <path d="M 46 156 C 37 174, 37 199, 43 213 C 48 213, 53 195, 54 171 Z" fill="var(--surface)" stroke="var(--line)" strokeWidth="1.1" />
                <path d="M 174 156 C 183 174, 183 199, 177 213 C 172 213, 167 195, 166 171 Z" fill="var(--surface)" stroke="var(--line)" strokeWidth="1.1" />
                <path d="M 42 214 L 37 230 L 46 230 L 47 215 Z" fill="var(--surface)" stroke="var(--line)" />
                <path d="M 178 214 L 183 230 L 174 230 L 173 215 Z" fill="var(--surface)" stroke="var(--line)" />

                {/* Abs */}
                <g onClick={() => handleMuscleClick('abs')} className="cursor-pointer">
                  <path d="M 89 120 C 89 118, 93 118, 107 118 C 108 123, 108 128, 107 133 C 97 134, 91 133, 89 130 Z" fill={getMuscleFill('abs', selectedMuscle === 'abs')} stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" />
                  <path d="M 113 118 C 127 118, 131 118, 131 120 C 129 133, 123 134, 113 133 C 112 128, 112 123, 113 118 Z" fill={getMuscleFill('abs', selectedMuscle === 'abs')} stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" />
                  <path d="M 88 136 C 90 135, 106 135, 107 136 C 107 142, 106 148, 105 152 C 95 153, 90 151, 88 147 Z" fill={getMuscleFill('abs', selectedMuscle === 'abs')} stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" />
                  <path d="M 113 136 C 114 135, 130 135, 132 136 C 130 147, 125 153, 115 152 C 114 148, 113 142, 113 136 Z" fill={getMuscleFill('abs', selectedMuscle === 'abs')} stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" />
                  <path d="M 90 155 C 92 154, 106 154, 106 155 C 105 163, 103 170, 99 173 C 94 172, 91 166, 90 155 Z" fill={getMuscleFill('abs', selectedMuscle === 'abs')} stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" />
                  <path d="M 114 155 C 114 154, 128 154, 130 155 C 129 166, 126 172, 121 173 C 117 170, 115 163, 114 155 Z" fill={getMuscleFill('abs', selectedMuscle === 'abs')} stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" />
                  <path d="M 76 146 C 81 163, 91 180, 104 186" stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" fill="none" />
                  <path d="M 144 146 C 139 163, 129 180, 116 186" stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" fill="none" />
                </g>

                <path d="M 85 186 C 100 190, 120 190, 135 186 L 134 200 C 110 206, 110 206, 86 200 Z" fill="var(--surface)" stroke="var(--line)" />

                {/* Quadriceps */}
                <g onClick={() => handleMuscleClick('quads')} className="cursor-pointer">
                  <path
                    d="M 82 200 C 69 220, 67 250, 77 274 C 84 278, 92 278, 98 274 C 106 244, 106 220, 102 202 Z"
                    fill={getMuscleFill('quads', selectedMuscle === 'quads')}
                    stroke={getMuscleStroke('quads', selectedMuscle === 'quads')}
                    strokeWidth="1.3"
                  />
                  <path
                    d="M 138 200 C 151 220, 153 250, 143 274 C 136 278, 128 278, 122 274 C 114 244, 114 220, 118 202 Z"
                    fill={getMuscleFill('quads', selectedMuscle === 'quads')}
                    stroke={getMuscleStroke('quads', selectedMuscle === 'quads')}
                    strokeWidth="1.3"
                  />
                </g>

                <ellipse cx="88" cy="284" rx="5.5" ry="6.5" fill="var(--surface)" stroke="var(--line)" strokeWidth="1.2" />
                <ellipse cx="132" cy="284" rx="5.5" ry="6.5" fill="var(--surface)" stroke="var(--line)" strokeWidth="1.2" />

                {/* Calves */}
                <g onClick={() => handleMuscleClick('calves')} className="cursor-pointer">
                  <path
                    d="M 83 294 C 73 313, 74 338, 83 358 C 89 358, 95 342, 94 320 C 93 303, 92 295, 91 294 Z"
                    fill={getMuscleFill('calves', selectedMuscle === 'calves')}
                    stroke={getMuscleStroke('calves', selectedMuscle === 'calves')}
                    strokeWidth="1.3"
                  />
                  <path
                    d="M 137 294 C 147 313, 146 338, 137 358 C 131 358, 125 342, 126 320 C 127 303, 128 295, 129 294 Z"
                    fill={getMuscleFill('calves', selectedMuscle === 'calves')}
                    stroke={getMuscleStroke('calves', selectedMuscle === 'calves')}
                    strokeWidth="1.3"
                  />
                </g>

                <path d="M 78 359 L 70 372 L 91 372 L 88 359 Z" fill="var(--surface)" stroke="var(--line)" />
                <path d="M 142 359 L 150 372 L 129 372 L 132 359 Z" fill="var(--surface)" stroke="var(--line)" />
              </svg>
            </div>
          </div>
        )}

        {/* Posterior (Back View) */}
        {(viewOrientation === 'back' || viewOrientation === 'both') && (
          <div className="flex flex-col items-center">
            <span className="text-[11px] font-semibold text-[var(--text-2)] uppercase tracking-wider mb-2">
              Posterior (Back)
            </span>
            <div className="w-56 h-96 relative flex items-center justify-center">
              <svg viewBox="0 0 220 380" className="w-full h-full select-none" role="img" aria-label="Posterior muscle group volume diagram">
                <path
                  d="M 110 16 C 96 16, 92 28, 94 42 C 95 50, 102 58, 110 60 C 118 58, 125 50, 126 42 C 128 28, 124 16, 110 16 Z"
                  fill="var(--surface)"
                  stroke="var(--line-strong)"
                  strokeWidth="1.2"
                />
                <path d="M 104 53 L 102 67 L 118 67 L 116 53 Z" fill="var(--surface)" stroke="var(--line)" strokeWidth="0.8" />

                {/* Upper Back */}
                <g onClick={() => handleMuscleClick('back')} className="cursor-pointer">
                  <path
                    d="M 103 54 C 107 51, 113 51, 117 54 L 145 72 C 133 83, 117 104, 110 115 C 103 104, 87 83, 75 72 Z"
                    fill={getMuscleFill('back', selectedMuscle === 'back')}
                    stroke={getMuscleStroke('back', selectedMuscle === 'back')}
                    strokeWidth="1.3"
                  />
                </g>

                {/* Rear Delts */}
                <g onClick={() => handleMuscleClick('shoulders')} className="cursor-pointer">
                  <path
                    d="M 74 72 C 59 76, 43 88, 41 101 C 44 110, 52 116, 57 118 C 62 105, 68 89, 74 76 Z"
                    fill={getMuscleFill('shoulders', selectedMuscle === 'shoulders')}
                    stroke={getMuscleStroke('shoulders', selectedMuscle === 'shoulders')}
                    strokeWidth="1.3"
                  />
                  <path
                    d="M 146 72 C 161 76, 177 88, 179 101 C 176 110, 168 116, 163 118 C 158 105, 152 89, 146 76 Z"
                    fill={getMuscleFill('shoulders', selectedMuscle === 'shoulders')}
                    stroke={getMuscleStroke('shoulders', selectedMuscle === 'shoulders')}
                    strokeWidth="1.3"
                  />
                </g>

                {/* Lats */}
                <g onClick={() => handleMuscleClick('lats')} className="cursor-pointer">
                  <path
                    d="M 71 85 C 57 108, 61 137, 75 161 C 88 161, 98 153, 106 143 C 104 122, 92 98, 77 85 Z"
                    fill={getMuscleFill('lats', selectedMuscle === 'lats')}
                    stroke={getMuscleStroke('lats', selectedMuscle === 'lats')}
                    strokeWidth="1.3"
                  />
                  <path
                    d="M 149 85 C 163 108, 159 137, 145 161 C 132 161, 122 153, 114 143 C 116 122, 128 98, 143 85 Z"
                    fill={getMuscleFill('lats', selectedMuscle === 'lats')}
                    stroke={getMuscleStroke('lats', selectedMuscle === 'lats')}
                    strokeWidth="1.3"
                  />
                  <line x1="110" y1="67" x2="110" y2="183" stroke="var(--bg)" strokeWidth="1.5" />
                </g>

                {/* Triceps */}
                <g onClick={() => handleMuscleClick('triceps')} className="cursor-pointer">
                  <path
                    d="M 43 106 C 38 122, 41 144, 47 156 C 53 154, 57 142, 57 122 Z"
                    fill={getMuscleFill('triceps', selectedMuscle === 'triceps')}
                    stroke={getMuscleStroke('triceps', selectedMuscle === 'triceps')}
                    strokeWidth="1.3"
                  />
                  <path
                    d="M 177 106 C 182 122, 179 144, 173 156 C 167 154, 163 142, 163 122 Z"
                    fill={getMuscleFill('triceps', selectedMuscle === 'triceps')}
                    stroke={getMuscleStroke('triceps', selectedMuscle === 'triceps')}
                    strokeWidth="1.3"
                  />
                </g>

                <path d="M 47 158 C 38 176, 38 200, 44 214 C 48 214, 53 196, 54 172 Z" fill="var(--surface)" stroke="var(--line)" strokeWidth="1.1" />
                <path d="M 173 158 C 182 176, 182 200, 176 214 C 172 214, 167 196, 166 172 Z" fill="var(--surface)" stroke="var(--line)" strokeWidth="1.1" />
                <path d="M 97 161 L 123 161 L 121 185 L 99 185 Z" fill="var(--surface)" stroke="var(--line)" strokeWidth="1" />

                {/* Glutes */}
                <g onClick={() => handleMuscleClick('glutes')} className="cursor-pointer">
                  <path
                    d="M 76 186 C 68 202, 71 226, 91 233 C 104 235, 108 227, 109 190 Z"
                    fill={getMuscleFill('glutes', selectedMuscle === 'glutes')}
                    stroke={getMuscleStroke('glutes', selectedMuscle === 'glutes')}
                    strokeWidth="1.3"
                  />
                  <path
                    d="M 144 186 C 152 202, 149 226, 129 233 C 116 235, 112 227, 111 190 Z"
                    fill={getMuscleFill('glutes', selectedMuscle === 'glutes')}
                    stroke={getMuscleStroke('glutes', selectedMuscle === 'glutes')}
                    strokeWidth="1.3"
                  />
                  <line x1="110" y1="188" x2="110" y2="234" stroke="var(--bg)" strokeWidth="1.5" />
                </g>

                {/* Hamstrings */}
                <g onClick={() => handleMuscleClick('hamstrings')} className="cursor-pointer">
                  <path
                    d="M 82 235 C 73 251, 75 271, 83 283 C 91 285, 97 281, 103 275 C 104 257, 102 243, 98 235 Z"
                    fill={getMuscleFill('hamstrings', selectedMuscle === 'hamstrings')}
                    stroke={getMuscleStroke('hamstrings', selectedMuscle === 'hamstrings')}
                    strokeWidth="1.3"
                  />
                  <path
                    d="M 138 235 C 147 251, 145 271, 137 283 C 129 285, 123 281, 117 275 C 116 257, 118 243, 122 235 Z"
                    fill={getMuscleFill('hamstrings', selectedMuscle === 'hamstrings')}
                    stroke={getMuscleStroke('hamstrings', selectedMuscle === 'hamstrings')}
                    strokeWidth="1.3"
                  />
                </g>

                {/* Calves */}
                <g onClick={() => handleMuscleClick('calves')} className="cursor-pointer">
                  <path
                    d="M 82 292 C 72 310, 74 334, 83 356 C 89 356, 96 338, 96 318 C 96 304, 94 294, 92 292 Z"
                    fill={getMuscleFill('calves', selectedMuscle === 'calves')}
                    stroke={getMuscleStroke('calves', selectedMuscle === 'calves')}
                    strokeWidth="1.3"
                  />
                  <path
                    d="M 138 292 C 148 310, 146 334, 137 356 C 131 356, 124 338, 124 318 C 124 304, 126 294, 128 292 Z"
                    fill={getMuscleFill('calves', selectedMuscle === 'calves')}
                    stroke={getMuscleStroke('calves', selectedMuscle === 'calves')}
                    strokeWidth="1.3"
                  />
                </g>

                <path d="M 81 358 L 72 372 L 92 372 L 91 358 Z" fill="var(--surface)" stroke="var(--line)" />
                <path d="M 139 358 L 148 372 L 128 372 L 129 358 Z" fill="var(--surface)" stroke="var(--line)" />
              </svg>
            </div>
          </div>
        )}
      </div>

      {/* 4. Interactive Muscle Inspection Card */}
      {selectedData ? (
        <div className="p-3.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line-strong)]">
          <div className="flex flex-wrap items-center justify-between gap-2 mb-2">
            <div className="flex items-center gap-2">
              <span className="w-2.5 h-2.5 rounded-full bg-[var(--ember)] shrink-0" />
              <h4 className="text-xs font-semibold text-[var(--text)]">
                {selectedData.meta.name}
              </h4>
            </div>
            <div className="flex items-center gap-1.5">
              <span className="text-[11px] font-medium px-2 py-0.5 rounded-lg bg-[var(--surface)] text-[var(--ember-text)] border border-[var(--line)] tabular-nums">
                {selectedData.sets} Sets This Week
              </span>
              {onSelectRoutinePattern && (
                <button
                  type="button"
                  onClick={() => {
                    soundManager.playChime('click');
                    onSelectRoutinePattern(selectedData.meta.pattern);
                  }}
                  className="min-h-[44px] px-3 py-1.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1"
                >
                  <span>Filter Routine</span>
                  <ChevronRight className="w-3.5 h-3.5 stroke-[1.75]" />
                </button>
              )}
            </div>
          </div>

          <p className="text-xs text-[var(--text-2)] leading-relaxed mb-2">
            {selectedData.meta.desc}
          </p>

          <div className="flex flex-wrap items-center gap-2 pt-2 border-t border-[var(--line)] text-xs">
            <span className="text-[var(--text-2)] font-semibold">Calisthenics Drivers:</span>
            <span className="text-[var(--ok)] font-medium">{selectedData.meta.targets}</span>
          </div>

          {selectedData.exercises.length > 0 && (
            <div className="mt-2 text-[11px] text-[var(--text-2)] flex items-center gap-1.5">
              <CheckCircle2 className="w-3.5 h-3.5 stroke-[1.75] text-[var(--ok)] shrink-0" />
              <span>Logged: {selectedData.exercises.slice(0, 3).join(', ')}</span>
            </div>
          )}
        </div>
      ) : (
        <div className="p-3 text-center text-xs text-[var(--text-2)] rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
          Tap any muscle group above or on the diagram to inspect weekly sets and calisthenics exercises.
        </div>
      )}
    </div>
  );
};
export default BodyMuscleHeatmap;
