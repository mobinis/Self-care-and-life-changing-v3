import React, { useState, useMemo } from 'react';
import { useApp } from '../../context/AppContext';
import { ExerciseMovementPattern } from '../../types';
import { Flame, CheckCircle2, ChevronRight, Activity, Sparkles } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';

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

  // Dynamic Color Intensity: Fresh (#28332E) -> Emerald (1-3) -> Cyan (4-7) -> Violet (8+)
  const getMuscleFill = (key: MuscleGroupKey, isSelected: boolean) => {
    if (isSelected) return '#E5A93C'; // Amber Gold highlight when tapped
    const sets = muscleVolumeMap[key]?.sets || 0;
    if (sets === 0) return '#202824';
    if (sets < 4) return '#10B981';
    if (sets < 8) return '#06B6D4';
    return '#8B5CF6';
  };

  const getMuscleStroke = (key: MuscleGroupKey, isSelected: boolean) => {
    if (isSelected) return '#FCD34D';
    const sets = muscleVolumeMap[key]?.sets || 0;
    if (sets === 0) return '#33423A';
    if (sets < 4) return '#34D399';
    if (sets < 8) return '#38BDF8';
    return '#A78BFA';
  };

  const muscleMeta: Record<MuscleGroupKey, { name: string; pattern: ExerciseMovementPattern; desc: string; targets: string }> = {
    chest: { name: 'Pectoralis Major & Minor', pattern: 'push', desc: 'Clavicular & sternal chest plates for explosive pressing and dips.', targets: 'Standard Push-ups, Dips, Ring Flies' },
    shoulders: { name: 'Anterior & Lateral Deltoids', pattern: 'push', desc: 'Sculpted capped shoulders powering overhead lockouts and handstands.', targets: 'Pike Push-ups, Handstand Holds, Planche Leans' },
    biceps: { name: 'Biceps Brachii & Brachialis', pattern: 'pull', desc: 'Elbow flexors and forearm supination drivers for vertical pull mastery.', targets: 'Chin-ups, Commando Pull-ups, Inverted Rows' },
    triceps: { name: 'Triceps Horseshoe (3 Heads)', pattern: 'push', desc: 'Lateral, long, and medial heads for lockouts, pushdowns, and dips.', targets: 'Diamond Push-ups, Dips, Tiger Bend Push-ups' },
    abs: { name: 'Rectus Abdominis & Serratus', pattern: 'core', desc: 'Lean 6-pack bricks, external obliques, and serratus anterior "boxer ribs".', targets: 'Hanging Leg Raises, Hollow Body, L-Sit' },
    lats: { name: 'Latissimus Dorsi (V-Taper)', pattern: 'pull', desc: 'Broad V-taper wings sweeping down to the waist for elite pull-up volume.', targets: 'Wide-Grip Pull-ups, Archer Pull-ups, Front Lever' },
    back: { name: 'Trapezius & Rhomboids', pattern: 'pull', desc: 'Upper and mid-back diamond scaffolding for posture and scapular retractions.', targets: 'Face Pulls, Australian Rows, Scapular Pulls' },
    glutes: { name: 'Gluteus Maximus & Medius', pattern: 'legs', desc: 'Posterior chain powerhouse powering hip hinges and explosive jumps.', targets: 'Deep Squats, Bulgarian Split Squats, Glute Bridges' },
    quads: { name: 'Quadriceps Teardrop', pattern: 'legs', desc: 'Rectus femoris and vastus medialis teardrop driving single-leg squat stability.', targets: 'Pistol Squats, Sissy Squats, Step-ups' },
    hamstrings: { name: 'Hamstrings Complex', pattern: 'legs', desc: 'Biceps femoris and semitendinosus for knee flexion and explosive deceleration.', targets: 'Nordic Curls, Single-Leg Romanian Deadlifts' },
    calves: { name: 'Gastrocnemius & Soleus', pattern: 'legs', desc: 'Diamond-tapered calf bellies for elastic recoil and spring ankle stiffness.', targets: 'Single-Leg Calf Raises, Jump Rope, Box Hops' }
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
    <div className="flex flex-col gap-4 p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-lg light:bg-white light:border-[#E5E3DA]">
      {/* 1. Header with Orientation Switcher */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3 pb-3 border-b border-[#384A41]/60 light:border-[#E5E3DA]">
        <div className="flex items-center gap-2.5">
          <div className="w-10 h-10 rounded-2xl bg-gradient-to-br from-[#06B6D4]/20 to-[#3D7D62]/30 text-[#06B6D4] flex items-center justify-center font-bold text-lg border border-[#06B6D4]/30 shadow-xs">
            🧬
          </div>
          <div>
            <h3 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-2">
              <span>Lean Athletic Muscle Heat Map</span>
              <span className="text-[10px] px-2 py-0.5 rounded-full bg-[#242D29] text-[#38BDF8] font-bold border border-[#06B6D4]/30 uppercase tracking-wider">
                7-Day Strain
              </span>
            </h3>
            <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
              Realistic calisthenics physique tracking volume density & muscular recovery
            </p>
          </div>
        </div>

        {/* View Orientation Controls */}
        <div className="flex items-center gap-1 p-1 rounded-xl bg-[#141816] border border-[#384A41]/70 light:bg-[#F7F6F2] light:border-[#E5E3DA]">
          <button
            onClick={() => {
              soundManager.playChime('click');
              setViewOrientation('front');
            }}
            className={`px-3 py-1 rounded-lg text-xs font-bold transition-all ${
              viewOrientation === 'front'
                ? 'bg-[#3D7D62] text-white shadow-xs'
                : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
            }`}
          >
            Anterior (Front)
          </button>
          <button
            onClick={() => {
              soundManager.playChime('click');
              setViewOrientation('back');
            }}
            className={`px-3 py-1 rounded-lg text-xs font-bold transition-all ${
              viewOrientation === 'back'
                ? 'bg-[#3D7D62] text-white shadow-xs'
                : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
            }`}
          >
            Posterior (Back)
          </button>
          <button
            onClick={() => {
              soundManager.playChime('click');
              setViewOrientation('both');
            }}
            className={`px-3 py-1 rounded-lg text-xs font-bold transition-all ${
              viewOrientation === 'both'
                ? 'bg-[#3D7D62] text-white shadow-xs'
                : 'text-[#859A90] hover:text-[#F4F7F4] light:text-[#5C655E]'
            }`}
          >
            Both Views
          </button>
        </div>
      </div>

      {/* 2. Color Intensity Legend */}
      <div className="flex items-center justify-between px-3 py-2 rounded-xl bg-[#141816]/90 border border-[#2D3833] text-[11px] font-bold">
        <div className="flex items-center gap-1.5 text-[#859A90]">
          <span className="w-2.5 h-2.5 rounded-sm bg-[#202824] border border-[#33423A]"></span>
          <span>Fresh (0 sets)</span>
        </div>
        <div className="flex items-center gap-1.5 text-[#34D399]">
          <span className="w-2.5 h-2.5 rounded-sm bg-[#10B981]"></span>
          <span>Light (1–3)</span>
        </div>
        <div className="flex items-center gap-1.5 text-[#38BDF8]">
          <span className="w-2.5 h-2.5 rounded-sm bg-[#06B6D4]"></span>
          <span>Moderate (4–7)</span>
        </div>
        <div className="flex items-center gap-1.5 text-[#C084FC]">
          <span className="w-2.5 h-2.5 rounded-sm bg-[#8B5CF6]"></span>
          <span>Peak (8+)</span>
        </div>
      </div>

      {/* 3. Realistic & Lean Interactive SVG Models */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4 items-center justify-center p-3 rounded-2xl bg-[#121614] border border-[#2D3833]">
        {/* Anterior (Front View) */}
        {(viewOrientation === 'front' || viewOrientation === 'both') && (
          <div className="flex flex-col items-center">
            <span className="text-[11px] font-extrabold text-[#859A90] uppercase tracking-wider mb-2 flex items-center gap-1.5">
              <span>Anterior Profile</span>
              <span className="text-[10px] text-[#06B6D4]">(Front Lean Sculpt)</span>
            </span>
            <div className="w-56 h-96 relative flex items-center justify-center">
              <svg
                viewBox="0 0 220 380"
                className="w-full h-full drop-shadow-xl select-none"
              >
                <defs>
                  <filter id="leanGlow" x="-20%" y="-20%" width="140%" height="140%">
                    <feDropShadow dx="0" dy="2" stdDeviation="2" floodColor="#000" floodOpacity="0.5" />
                  </filter>
                  <linearGradient id="bodySkinGrad" x1="0%" y1="0%" x2="100%" y2="100%">
                    <stop offset="0%" stopColor="#18201C" />
                    <stop offset="100%" stopColor="#0F1412" />
                  </linearGradient>
                </defs>

                {/* --- 1. Realistic Head, Neck & Clavicle Silhouette --- */}
                {/* Cranium & Jawline */}
                <path
                  d="M 110 16 C 96 16, 92 28, 94 42 C 95 50, 102 58, 110 60 C 118 58, 125 50, 126 42 C 128 28, 124 16, 110 16 Z"
                  fill="url(#bodySkinGrad)"
                  stroke="#384A41"
                  strokeWidth="1.2"
                />
                {/* Sternocleidomastoid Neck Columns */}
                <path d="M 103 54 L 100 68 L 108 70 L 106 55 Z" fill="#202824" stroke="#2D3833" strokeWidth="0.8" />
                <path d="M 117 54 L 120 68 L 112 70 L 114 55 Z" fill="#202824" stroke="#2D3833" strokeWidth="0.8" />

                {/* Clavicles (Collarbones) */}
                <path d="M 109 70 C 95 68, 76 64, 66 73" stroke="#4B6155" strokeWidth="1.5" fill="none" strokeLinecap="round" />
                <path d="M 111 70 C 125 68, 144 64, 154 73" stroke="#4B6155" strokeWidth="1.5" fill="none" strokeLinecap="round" />

                {/* --- 2. Shoulders (Deltoids) - Anterior & Lateral Caps --- */}
                <g onClick={() => handleMuscleClick('shoulders')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Shoulder Cap */}
                  <path
                    d="M 66 74 C 54 76, 44 86, 43 98 C 42 108, 48 116, 53 120 C 58 112, 63 94, 68 84 Z"
                    fill={getMuscleFill('shoulders', selectedMuscle === 'shoulders')}
                    stroke={getMuscleStroke('shoulders', selectedMuscle === 'shoulders')}
                    strokeWidth="1.3"
                  />
                  {/* Right Shoulder Cap */}
                  <path
                    d="M 154 74 C 166 76, 176 86, 177 98 C 178 108, 172 116, 167 120 C 162 112, 157 94, 152 84 Z"
                    fill={getMuscleFill('shoulders', selectedMuscle === 'shoulders')}
                    stroke={getMuscleStroke('shoulders', selectedMuscle === 'shoulders')}
                    strokeWidth="1.3"
                  />
                </g>

                {/* --- 3. Chest (Pectoralis Major) - Sculpted Sternal & Clavicular Plates --- */}
                <g onClick={() => handleMuscleClick('chest')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Pec */}
                  <path
                    d="M 68 76 C 85 73, 107 72, 108 77 C 109 95, 108 110, 106 114 C 95 116, 75 116, 64 100 C 62 90, 64 82, 68 76 Z"
                    fill={getMuscleFill('chest', selectedMuscle === 'chest')}
                    stroke={getMuscleStroke('chest', selectedMuscle === 'chest')}
                    strokeWidth="1.3"
                  />
                  {/* Right Pec */}
                  <path
                    d="M 152 76 C 135 73, 113 72, 112 77 C 111 95, 112 110, 114 114 C 125 116, 145 116, 156 100 C 158 90, 156 82, 152 76 Z"
                    fill={getMuscleFill('chest', selectedMuscle === 'chest')}
                    stroke={getMuscleStroke('chest', selectedMuscle === 'chest')}
                    strokeWidth="1.3"
                  />
                  {/* Sternal furrow line */}
                  <line x1="110" y1="74" x2="110" y2="116" stroke="#121614" strokeWidth="1.5" />
                </g>

                {/* --- 4. Biceps Brachii & Forearms --- */}
                <g onClick={() => handleMuscleClick('biceps')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Bicep */}
                  <path
                    d="M 46 114 C 41 126, 42 142, 47 154 C 54 150, 58 138, 56 122 Z"
                    fill={getMuscleFill('biceps', selectedMuscle === 'biceps')}
                    stroke={getMuscleStroke('biceps', selectedMuscle === 'biceps')}
                    strokeWidth="1.2"
                  />
                  {/* Right Bicep */}
                  <path
                    d="M 174 114 C 179 126, 178 142, 173 154 C 166 150, 162 138, 164 122 Z"
                    fill={getMuscleFill('biceps', selectedMuscle === 'biceps')}
                    stroke={getMuscleStroke('biceps', selectedMuscle === 'biceps')}
                    strokeWidth="1.2"
                  />
                </g>

                {/* Forearms (Brachioradialis & Flexors) */}
                <path d="M 46 156 C 38 174, 38 198, 44 212 C 48 212, 53 194, 53 170 Z" fill="#1C2420" stroke="#33423A" strokeWidth="1" />
                <path d="M 174 156 C 182 174, 182 198, 176 212 C 172 212, 167 194, 167 170 Z" fill="#1C2420" stroke="#33423A" strokeWidth="1" />
                {/* Lean Hands */}
                <path d="M 43 214 L 38 230 L 46 230 L 47 215 Z" fill="#18201C" stroke="#2D3833" />
                <path d="M 177 214 L 182 230 L 174 230 L 173 215 Z" fill="#18201C" stroke="#2D3833" />

                {/* --- 5. Core: Lean 6-Pack Rectus Abdominis & Serratus Boxer Striations --- */}
                <g onClick={() => handleMuscleClick('abs')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Serratus Anterior Left Striations */}
                  <path d="M 66 114 C 72 118, 77 122, 78 126 L 73 128 Z" fill="#202824" stroke="#2D3833" />
                  <path d="M 69 128 C 74 132, 78 136, 79 140 L 75 142 Z" fill="#202824" stroke="#2D3833" />
                  {/* Serratus Anterior Right Striations */}
                  <path d="M 154 114 C 148 118, 143 122, 142 126 L 147 128 Z" fill="#202824" stroke="#2D3833" />
                  <path d="M 151 128 C 146 132, 142 136, 141 140 L 145 142 Z" fill="#202824" stroke="#2D3833" />

                  {/* Top Pair (Abs 1 & 2) */}
                  <rect x="88" y="118" width="19" height="15" rx="3.5" fill={getMuscleFill('abs', selectedMuscle === 'abs')} stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" />
                  <rect x="113" y="118" width="19" height="15" rx="3.5" fill={getMuscleFill('abs', selectedMuscle === 'abs')} stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" />

                  {/* Mid Pair (Abs 3 & 4) */}
                  <rect x="88" y="136" width="19" height="16" rx="3.5" fill={getMuscleFill('abs', selectedMuscle === 'abs')} stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" />
                  <rect x="113" y="136" width="19" height="16" rx="3.5" fill={getMuscleFill('abs', selectedMuscle === 'abs')} stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" />

                  {/* Lower Tapered Pair (Abs 5 & 6) */}
                  <path d="M 90 155 L 107 155 L 106 172 C 98 174, 91 168, 90 155 Z" fill={getMuscleFill('abs', selectedMuscle === 'abs')} stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" />
                  <path d="M 113 155 L 130 155 L 130 155 C 129 168, 122 174, 114 172 Z" fill={getMuscleFill('abs', selectedMuscle === 'abs')} stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" />

                  {/* External Obliques / V-Cut Adonis Lines */}
                  <path d="M 78 148 C 82 165, 92 182, 104 186" stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" fill="none" />
                  <path d="M 142 148 C 138 165, 128 182, 116 186" stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" fill="none" />
                </g>

                {/* Pelvis & Inguinal Taper */}
                <path d="M 85 186 C 100 190, 120 190, 135 186 L 134 200 C 110 206, 110 206, 86 200 Z" fill="#18201C" stroke="#28332E" />

                {/* --- 6. Quadriceps (Teardrop, Rectus Femoris, Vastus Lateralis) --- */}
                <g onClick={() => handleMuscleClick('quads')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Quad Outer & Teardrop */}
                  <path
                    d="M 82 200 C 70 220, 68 250, 78 274 C 84 278, 92 278, 98 274 C 106 244, 106 220, 102 202 Z"
                    fill={getMuscleFill('quads', selectedMuscle === 'quads')}
                    stroke={getMuscleStroke('quads', selectedMuscle === 'quads')}
                    strokeWidth="1.3"
                  />
                  {/* Right Quad Outer & Teardrop */}
                  <path
                    d="M 138 200 C 150 220, 152 250, 142 274 C 136 278, 128 278, 122 274 C 114 244, 114 220, 118 202 Z"
                    fill={getMuscleFill('quads', selectedMuscle === 'quads')}
                    stroke={getMuscleStroke('quads', selectedMuscle === 'quads')}
                    strokeWidth="1.3"
                  />
                </g>

                {/* Patella (Kneecaps) */}
                <ellipse cx="88" cy="284" rx="6" ry="7" fill="#18201C" stroke="#384A41" strokeWidth="1.2" />
                <ellipse cx="132" cy="284" rx="6" ry="7" fill="#18201C" stroke="#384A41" strokeWidth="1.2" />

                {/* --- 7. Calves (Tibialis Anterior & Gastrocnemius Flare) --- */}
                <g onClick={() => handleMuscleClick('calves')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Calf */}
                  <path
                    d="M 83 293 C 74 312, 75 338, 83 358 C 89 358, 95 342, 94 320 C 93 302, 92 294, 91 293 Z"
                    fill={getMuscleFill('calves', selectedMuscle === 'calves')}
                    stroke={getMuscleStroke('calves', selectedMuscle === 'calves')}
                    strokeWidth="1.3"
                  />
                  {/* Right Calf */}
                  <path
                    d="M 137 293 C 146 312, 145 338, 137 358 C 131 358, 125 342, 126 320 C 127 302, 128 294, 129 293 Z"
                    fill={getMuscleFill('calves', selectedMuscle === 'calves')}
                    stroke={getMuscleStroke('calves', selectedMuscle === 'calves')}
                    strokeWidth="1.3"
                  />
                </g>

                {/* Feet */}
                <path d="M 78 359 L 70 372 L 91 372 L 88 359 Z" fill="#18201C" stroke="#2D3833" />
                <path d="M 142 359 L 150 372 L 129 372 L 132 359 Z" fill="#18201C" stroke="#2D3833" />
              </svg>
            </div>
          </div>
        )}

        {/* Posterior (Back View) */}
        {(viewOrientation === 'back' || viewOrientation === 'both') && (
          <div className="flex flex-col items-center">
            <span className="text-[11px] font-extrabold text-[#859A90] uppercase tracking-wider mb-2 flex items-center gap-1.5">
              <span>Posterior Profile</span>
              <span className="text-[10px] text-[#8B5CF6]">(Back Athletic V-Taper)</span>
            </span>
            <div className="w-56 h-96 relative flex items-center justify-center">
              <svg
                viewBox="0 0 220 380"
                className="w-full h-full drop-shadow-xl select-none"
              >
                {/* --- 1. Posterior Head & Neck --- */}
                <path
                  d="M 110 16 C 96 16, 92 28, 94 42 C 95 50, 102 58, 110 60 C 118 58, 125 50, 126 42 C 128 28, 124 16, 110 16 Z"
                  fill="url(#bodySkinGrad)"
                  stroke="#384A41"
                  strokeWidth="1.2"
                />

                {/* --- 2. Trapezius Diamond Kite (Neck to Mid-Spine) --- */}
                <g onClick={() => handleMuscleClick('back')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  <path
                    d="M 103 54 C 107 52, 113 52, 117 54 L 144 72 C 132 82, 116 102, 110 114 C 104 102, 88 82, 76 72 Z"
                    fill={getMuscleFill('back', selectedMuscle === 'back')}
                    stroke={getMuscleStroke('back', selectedMuscle === 'back')}
                    strokeWidth="1.3"
                  />
                </g>

                {/* --- 3. Rear Deltoids (Shoulders Posterior) --- */}
                <g onClick={() => handleMuscleClick('shoulders')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  <path
                    d="M 74 72 C 60 76, 44 88, 43 100 C 46 108, 54 114, 58 116 C 63 104, 68 88, 74 76 Z"
                    fill={getMuscleFill('shoulders', selectedMuscle === 'shoulders')}
                    stroke={getMuscleStroke('shoulders', selectedMuscle === 'shoulders')}
                    strokeWidth="1.3"
                  />
                  <path
                    d="M 146 72 C 160 76, 176 88, 177 100 C 174 108, 166 114, 162 116 C 157 104, 152 88, 146 76 Z"
                    fill={getMuscleFill('shoulders', selectedMuscle === 'shoulders')}
                    stroke={getMuscleStroke('shoulders', selectedMuscle === 'shoulders')}
                    strokeWidth="1.3"
                  />
                </g>

                {/* --- 4. Latissimus Dorsi (Broad V-Taper Wings) --- */}
                <g onClick={() => handleMuscleClick('lats')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Lat Wing */}
                  <path
                    d="M 72 84 C 58 108, 62 136, 75 160 C 88 160, 98 152, 106 142 C 104 122, 92 98, 78 84 Z"
                    fill={getMuscleFill('lats', selectedMuscle === 'lats')}
                    stroke={getMuscleStroke('lats', selectedMuscle === 'lats')}
                    strokeWidth="1.4"
                  />
                  {/* Right Lat Wing */}
                  <path
                    d="M 148 84 C 162 108, 158 136, 145 160 C 132 160, 122 152, 114 142 C 116 122, 128 98, 142 84 Z"
                    fill={getMuscleFill('lats', selectedMuscle === 'lats')}
                    stroke={getMuscleStroke('lats', selectedMuscle === 'lats')}
                    strokeWidth="1.4"
                  />
                  {/* Spinal furrow groove */}
                  <line x1="110" y1="65" x2="110" y2="182" stroke="#121614" strokeWidth="1.8" />
                </g>

                {/* --- 5. Triceps Horseshoe (Back of Arm) --- */}
                <g onClick={() => handleMuscleClick('triceps')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Tricep Horseshoe */}
                  <path
                    d="M 44 106 C 39 122, 42 144, 48 156 C 54 154, 57 142, 57 122 Z"
                    fill={getMuscleFill('triceps', selectedMuscle === 'triceps')}
                    stroke={getMuscleStroke('triceps', selectedMuscle === 'triceps')}
                    strokeWidth="1.3"
                  />
                  {/* Right Tricep Horseshoe */}
                  <path
                    d="M 176 106 C 181 122, 178 144, 172 156 C 166 154, 163 142, 163 122 Z"
                    fill={getMuscleFill('triceps', selectedMuscle === 'triceps')}
                    stroke={getMuscleStroke('triceps', selectedMuscle === 'triceps')}
                    strokeWidth="1.3"
                  />
                </g>

                {/* Posterior Forearms */}
                <path d="M 47 158 C 39 176, 39 200, 45 214 C 49 214, 54 196, 54 172 Z" fill="#1C2420" stroke="#33423A" strokeWidth="1" />
                <path d="M 173 158 C 181 176, 181 200, 175 214 C 171 214, 166 196, 166 172 Z" fill="#1C2420" stroke="#33423A" strokeWidth="1" />

                {/* Lower Back Christmas Tree (Erector Spinae) */}
                <path d="M 98 162 L 122 162 L 120 184 L 100 184 Z" fill="#202824" stroke="#2D3833" strokeWidth="1" />

                {/* --- 6. Gluteus Maximus & Medius --- */}
                <g onClick={() => handleMuscleClick('glutes')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Glute */}
                  <path
                    d="M 76 186 C 68 202, 72 226, 92 232 C 104 234, 108 226, 109 190 Z"
                    fill={getMuscleFill('glutes', selectedMuscle === 'glutes')}
                    stroke={getMuscleStroke('glutes', selectedMuscle === 'glutes')}
                    strokeWidth="1.3"
                  />
                  {/* Right Glute */}
                  <path
                    d="M 144 186 C 152 202, 148 226, 128 232 C 116 234, 112 226, 111 190 Z"
                    fill={getMuscleFill('glutes', selectedMuscle === 'glutes')}
                    stroke={getMuscleStroke('glutes', selectedMuscle === 'glutes')}
                    strokeWidth="1.3"
                  />
                </g>

                {/* --- 7. Hamstrings (Biceps Femoris & Semitendinosus) --- */}
                <g onClick={() => handleMuscleClick('hamstrings')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Hamstring */}
                  <path
                    d="M 82 234 C 74 250, 76 270, 84 282 C 92 284, 98 280, 104 274 C 104 256, 102 242, 98 234 Z"
                    fill={getMuscleFill('hamstrings', selectedMuscle === 'hamstrings')}
                    stroke={getMuscleStroke('hamstrings', selectedMuscle === 'hamstrings')}
                    strokeWidth="1.3"
                  />
                  {/* Right Hamstring */}
                  <path
                    d="M 138 234 C 146 250, 144 270, 136 282 C 128 284, 122 280, 116 274 C 116 256, 118 242, 122 234 Z"
                    fill={getMuscleFill('hamstrings', selectedMuscle === 'hamstrings')}
                    stroke={getMuscleStroke('hamstrings', selectedMuscle === 'hamstrings')}
                    strokeWidth="1.3"
                  />
                </g>

                {/* Popliteal Fossa (Knee Fold) */}
                <line x1="84" y1="286" x2="102" y2="286" stroke="#121614" strokeWidth="1.5" />
                <line x1="118" y1="286" x2="136" y2="286" stroke="#121614" strokeWidth="1.5" />

                {/* --- 8. Calves (Gastrocnemius Dual Diamond Bellies) --- */}
                <g onClick={() => handleMuscleClick('calves')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Posterior Calf */}
                  <path
                    d="M 82 292 C 73 310, 75 334, 84 356 C 90 356, 96 338, 96 318 C 96 304, 94 294, 92 292 Z"
                    fill={getMuscleFill('calves', selectedMuscle === 'calves')}
                    stroke={getMuscleStroke('calves', selectedMuscle === 'calves')}
                    strokeWidth="1.3"
                  />
                  {/* Right Posterior Calf */}
                  <path
                    d="M 138 292 C 147 310, 145 334, 136 356 C 130 356, 124 338, 124 318 C 124 304, 126 294, 128 292 Z"
                    fill={getMuscleFill('calves', selectedMuscle === 'calves')}
                    stroke={getMuscleStroke('calves', selectedMuscle === 'calves')}
                    strokeWidth="1.3"
                  />
                </g>

                {/* Achilles Tendon & Heels */}
                <path d="M 81 358 L 72 372 L 92 372 L 91 358 Z" fill="#18201C" stroke="#2D3833" />
                <path d="M 139 358 L 148 372 L 128 372 L 129 358 Z" fill="#18201C" stroke="#2D3833" />
              </svg>
            </div>
          </div>
        )}
      </div>

      {/* 4. Interactive Muscle Inspection Card */}
      {selectedData ? (
        <div className="p-3.5 rounded-2xl bg-[#141816] border border-[#3D7D62]/50 shadow-md">
          <div className="flex items-center justify-between gap-2 mb-2">
            <div className="flex items-center gap-2">
              <span className="w-3 h-3 rounded-full bg-[#E5A93C] shadow-xs shadow-[#E5A93C]/40 animate-pulse"></span>
              <h4 className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E]">
                {selectedData.meta.name}
              </h4>
            </div>
            <div className="flex items-center gap-1.5">
              <span className="text-[10px] font-bold px-2 py-0.5 rounded-md bg-[#242D29] text-[#E5A93C] border border-[#E5A93C]/30">
                {selectedData.sets} Sets This Week
              </span>
              {onSelectRoutinePattern && (
                <button
                  onClick={() => {
                    soundManager.playChime('click');
                    onSelectRoutinePattern(selectedData.meta.pattern);
                  }}
                  className="px-2 py-0.5 rounded-md bg-[#3D7D62] text-[10px] font-bold text-white hover:bg-[#2D6A4F] flex items-center gap-1 transition-all"
                >
                  <span>Filter Routine</span>
                  <ChevronRight className="w-3 h-3" />
                </button>
              )}
            </div>
          </div>

          <p className="text-[11px] text-[#A8BAAF] leading-relaxed mb-2">
            {selectedData.meta.desc}
          </p>

          <div className="flex flex-wrap items-center gap-2 pt-2 border-t border-[#2D3833] text-[11px]">
            <span className="text-[#859A90] font-bold flex items-center gap-1">
              <Sparkles className="w-3 h-3 text-[#E5A93C]" /> Calisthenics Drivers:
            </span>
            <span className="text-[#34D399] font-medium">
              {selectedData.meta.targets}
            </span>
          </div>

          {selectedData.exercises.length > 0 && (
            <div className="mt-2 text-[10px] text-[#859A90] flex items-center gap-1">
              <CheckCircle2 className="w-3 h-3 text-[#10B981]" />
              <span>Logged: {selectedData.exercises.slice(0, 3).join(', ')}</span>
            </div>
          )}
        </div>
      ) : (
        <div className="p-3 text-center text-[11px] text-[#859A90] rounded-xl bg-[#141816] border border-[#2D3833]">
          Tap any muscle group on the front or back silhouette to inspect sets, calisthenics targets & recovery strain.
        </div>
      )}
    </div>
  );
};
export default BodyMuscleHeatmap;
