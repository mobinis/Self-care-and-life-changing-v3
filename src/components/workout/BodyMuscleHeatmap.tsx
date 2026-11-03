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
                    <stop offset="0%" stopColor="#1B221E" />
                    <stop offset="50%" stopColor="#141A17" />
                    <stop offset="100%" stopColor="#0D1210" />
                  </linearGradient>
                  {/* Subtle 3D anatomical sheen for lean muscle definition */}
                  <linearGradient id="muscleSheen" x1="0%" y1="0%" x2="0%" y2="100%">
                    <stop offset="0%" stopColor="#FFFFFF" stopOpacity="0.08" />
                    <stop offset="60%" stopColor="#000000" stopOpacity="0" />
                    <stop offset="100%" stopColor="#000000" stopOpacity="0.25" />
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

                {/* --- 2. Shoulders (Deltoids) - Anterior & Lateral Capped Silhouette --- */}
                <g onClick={() => handleMuscleClick('shoulders')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Deltoid Cap (Anterior & Lateral Heads) */}
                  <path
                    d="M 66 73 C 52 75, 41 86, 39 100 C 38 111, 44 120, 52 124 C 56 116, 61 98, 67 82 Z"
                    fill={getMuscleFill('shoulders', selectedMuscle === 'shoulders')}
                    stroke={getMuscleStroke('shoulders', selectedMuscle === 'shoulders')}
                    strokeWidth="1.3"
                  />
                  {/* Left Deltopectoral Groove Accent */}
                  <path d="M 67 82 C 62 96, 56 112, 53 122" stroke="#121614" strokeWidth="0.9" fill="none" />

                  {/* Right Deltoid Cap (Anterior & Lateral Heads) */}
                  <path
                    d="M 154 73 C 168 75, 179 86, 181 100 C 182 111, 176 120, 168 124 C 164 116, 159 98, 153 82 Z"
                    fill={getMuscleFill('shoulders', selectedMuscle === 'shoulders')}
                    stroke={getMuscleStroke('shoulders', selectedMuscle === 'shoulders')}
                    strokeWidth="1.3"
                  />
                  {/* Right Deltopectoral Groove Accent */}
                  <path d="M 153 82 C 158 96, 164 112, 167 122" stroke="#121614" strokeWidth="0.9" fill="none" />
                </g>

                {/* --- 3. Chest (Pectoralis Major) - Clavicular Upper Shelf & Sternocostal Plates --- */}
                <g onClick={() => handleMuscleClick('chest')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Pec: Clavicular Upper & Sternocostal Lower Plate */}
                  <path
                    d="M 67 75 C 84 72, 107 72, 108 76 C 109 94, 108 112, 106 116 C 94 118, 74 117, 63 103 C 61 92, 63 83, 67 75 Z"
                    fill={getMuscleFill('chest', selectedMuscle === 'chest')}
                    stroke={getMuscleStroke('chest', selectedMuscle === 'chest')}
                    strokeWidth="1.3"
                  />
                  {/* Left Pectoral Upper Clavicular Division Fiber */}
                  <path d="M 72 84 C 86 86, 100 87, 107 88" stroke="#141A17" strokeWidth="0.9" fill="none" strokeDasharray="1 2" />

                  {/* Right Pec: Clavicular Upper & Sternocostal Lower Plate */}
                  <path
                    d="M 153 75 C 136 72, 113 72, 112 76 C 111 94, 112 112, 114 116 C 126 118, 146 117, 157 103 C 159 92, 157 83, 153 75 Z"
                    fill={getMuscleFill('chest', selectedMuscle === 'chest')}
                    stroke={getMuscleStroke('chest', selectedMuscle === 'chest')}
                    strokeWidth="1.3"
                  />
                  {/* Right Pectoral Upper Clavicular Division Fiber */}
                  <path d="M 148 84 C 134 86, 120 87, 113 88" stroke="#141A17" strokeWidth="0.9" fill="none" strokeDasharray="1 2" />

                  {/* Deep Sternal Furrow Cleavage */}
                  <line x1="110" y1="73" x2="110" y2="117" stroke="#0E1311" strokeWidth="1.8" />
                  {/* Xiphoid Process Tip */}
                  <polygon points="110,117 108,121 112,121" fill="#202824" stroke="#2D3833" strokeWidth="0.6" />
                </g>

                {/* --- 4. Biceps Brachii, Brachialis & Forearm Ridge --- */}
                <g onClick={() => handleMuscleClick('biceps')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Bicep with peaked peak contour */}
                  <path
                    d="M 45 112 C 40 125, 41 142, 47 155 C 54 151, 58 139, 56 121 C 55 116, 50 113, 45 112 Z"
                    fill={getMuscleFill('biceps', selectedMuscle === 'biceps')}
                    stroke={getMuscleStroke('biceps', selectedMuscle === 'biceps')}
                    strokeWidth="1.2"
                  />
                  {/* Left Brachialis lateral strip */}
                  <path d="M 41 128 C 40 136, 42 144, 44 148" stroke="#1A221E" strokeWidth="1" fill="none" />

                  {/* Right Bicep with peaked peak contour */}
                  <path
                    d="M 175 112 C 180 125, 179 142, 173 155 C 166 151, 162 139, 164 121 C 165 116, 170 113, 175 112 Z"
                    fill={getMuscleFill('biceps', selectedMuscle === 'biceps')}
                    stroke={getMuscleStroke('biceps', selectedMuscle === 'biceps')}
                    strokeWidth="1.2"
                  />
                  {/* Right Brachialis lateral strip */}
                  <path d="M 179 128 C 180 136, 178 144, 176 148" stroke="#1A221E" strokeWidth="1" fill="none" />
                </g>

                {/* Forearms (Brachioradialis Ridge & Wrist Flexors) */}
                <path d="M 46 156 C 37 174, 37 199, 43 213 C 48 213, 53 195, 54 171 Z" fill="#1C2420" stroke="#33423A" strokeWidth="1.1" />
                <path d="M 174 156 C 183 174, 183 199, 177 213 C 172 213, 167 195, 166 171 Z" fill="#1C2420" stroke="#33423A" strokeWidth="1.1" />
                {/* Lean Athletic Hands */}
                <path d="M 42 214 L 37 230 L 46 230 L 47 215 Z" fill="#18201C" stroke="#2D3833" />
                <path d="M 178 214 L 183 230 L 174 230 L 173 215 Z" fill="#18201C" stroke="#2D3833" />

                {/* --- 5. Core: Lean 6-Pack Rectus Abdominis, Linea Alba & Serratus Anterior Striations --- */}
                <g onClick={() => handleMuscleClick('abs')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Serratus Anterior "Boxer Ribs" Left Striations */}
                  <path d="M 65 113 C 71 117, 76 120, 77 124 L 72 126 Z" fill="#202824" stroke="#2D3833" />
                  <path d="M 68 126 C 73 130, 77 133, 78 137 L 74 139 Z" fill="#202824" stroke="#2D3833" />
                  <path d="M 71 138 C 76 141, 79 144, 80 148 L 76 150 Z" fill="#202824" stroke="#2D3833" />

                  {/* Serratus Anterior "Boxer Ribs" Right Striations */}
                  <path d="M 155 113 C 149 117, 144 120, 143 124 L 148 126 Z" fill="#202824" stroke="#2D3833" />
                  <path d="M 152 126 C 147 130, 143 133, 142 137 L 146 139 Z" fill="#202824" stroke="#2D3833" />
                  <path d="M 149 138 C 144 141, 141 144, 140 148 L 144 150 Z" fill="#202824" stroke="#2D3833" />

                  {/* Top Abdominal Bricks (Upper Abs 1 & 2) */}
                  <path d="M 89 120 C 89 118, 93 118, 107 118 C 108 123, 108 128, 107 133 C 97 134, 91 133, 89 130 Z" fill={getMuscleFill('abs', selectedMuscle === 'abs')} stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" />
                  <path d="M 113 118 C 127 118, 131 118, 131 120 C 129 133, 123 134, 113 133 C 112 128, 112 123, 113 118 Z" fill={getMuscleFill('abs', selectedMuscle === 'abs')} stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" />

                  {/* Middle Abdominal Bricks (Mid Abs 3 & 4) */}
                  <path d="M 88 136 C 90 135, 106 135, 107 136 C 107 142, 106 148, 105 152 C 95 153, 90 151, 88 147 Z" fill={getMuscleFill('abs', selectedMuscle === 'abs')} stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" />
                  <path d="M 113 136 C 114 135, 130 135, 132 136 C 130 147, 125 153, 115 152 C 114 148, 113 142, 113 136 Z" fill={getMuscleFill('abs', selectedMuscle === 'abs')} stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" />

                  {/* Lower Tapered Abdominal Bricks (Lower Abs 5 & 6) */}
                  <path d="M 90 155 C 92 154, 106 154, 106 155 C 105 163, 103 170, 99 173 C 94 172, 91 166, 90 155 Z" fill={getMuscleFill('abs', selectedMuscle === 'abs')} stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" />
                  <path d="M 114 155 C 114 154, 128 154, 130 155 C 129 166, 126 172, 121 173 C 117 170, 115 163, 114 155 Z" fill={getMuscleFill('abs', selectedMuscle === 'abs')} stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.2" />

                  {/* Linea Alba (Vertical Abdominal Midline) */}
                  <line x1="110" y1="120" x2="110" y2="175" stroke="#0E1311" strokeWidth="1.5" />
                  {/* Umbilicus (Navel) */}
                  <ellipse cx="110" cy="153" rx="1.5" ry="2" fill="#0A0E0C" />

                  {/* External Obliques & Inguinal Adonis V-Cut */}
                  <path d="M 76 146 C 81 163, 91 180, 104 186" stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.3" fill="none" />
                  <path d="M 144 146 C 139 163, 129 180, 116 186" stroke={getMuscleStroke('abs', selectedMuscle === 'abs')} strokeWidth="1.3" fill="none" />
                </g>

                {/* Pelvis & Inguinal Taper */}
                <path d="M 85 186 C 100 190, 120 190, 135 186 L 134 200 C 110 206, 110 206, 86 200 Z" fill="#18201C" stroke="#28332E" />

                {/* --- 6. Quadriceps (Outer Vastus Lateralis Sweep & Inner Vastus Medialis Teardrop) --- */}
                <g onClick={() => handleMuscleClick('quads')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Quad Outer Sweep & Teardrop */}
                  <path
                    d="M 82 200 C 69 220, 67 250, 77 274 C 84 278, 92 278, 98 274 C 106 244, 106 220, 102 202 Z"
                    fill={getMuscleFill('quads', selectedMuscle === 'quads')}
                    stroke={getMuscleStroke('quads', selectedMuscle === 'quads')}
                    strokeWidth="1.3"
                  />
                  {/* Left Vastus Medialis Teardrop Inner Bulge */}
                  <path d="M 94 252 C 99 257, 102 268, 97 274 C 93 275, 91 268, 92 258 Z" fill="#1B221E" stroke="#33423A" strokeWidth="0.8" />

                  {/* Right Quad Outer Sweep & Teardrop */}
                  <path
                    d="M 138 200 C 151 220, 153 250, 143 274 C 136 278, 128 278, 122 274 C 114 244, 114 220, 118 202 Z"
                    fill={getMuscleFill('quads', selectedMuscle === 'quads')}
                    stroke={getMuscleStroke('quads', selectedMuscle === 'quads')}
                    strokeWidth="1.3"
                  />
                  {/* Right Vastus Medialis Teardrop Inner Bulge */}
                  <path d="M 126 252 C 121 257, 118 268, 123 274 C 127 275, 129 268, 128 258 Z" fill="#1B221E" stroke="#33423A" strokeWidth="0.8" />
                </g>

                {/* Patella (Kneecaps) with Infrapatellar Tendon */}
                <ellipse cx="88" cy="284" rx="5.5" ry="6.5" fill="#18201C" stroke="#384A41" strokeWidth="1.2" />
                <path d="M 88 290 L 88 295" stroke="#384A41" strokeWidth="1.5" />
                <ellipse cx="132" cy="284" rx="5.5" ry="6.5" fill="#18201C" stroke="#384A41" strokeWidth="1.2" />
                <path d="M 132 290 L 132 295" stroke="#384A41" strokeWidth="1.5" />

                {/* --- 7. Calves (Tibialis Anterior Crest & Gastrocnemius Lateral Flare) --- */}
                <g onClick={() => handleMuscleClick('calves')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Calf */}
                  <path
                    d="M 83 294 C 73 313, 74 338, 83 358 C 89 358, 95 342, 94 320 C 93 303, 92 295, 91 294 Z"
                    fill={getMuscleFill('calves', selectedMuscle === 'calves')}
                    stroke={getMuscleStroke('calves', selectedMuscle === 'calves')}
                    strokeWidth="1.3"
                  />
                  {/* Left Tibialis Anterior Shin Crest */}
                  <path d="M 87 302 L 87 348" stroke="#101513" strokeWidth="0.9" strokeDasharray="2 2" />

                  {/* Right Calf */}
                  <path
                    d="M 137 294 C 147 313, 146 338, 137 358 C 131 358, 125 342, 126 320 C 127 303, 128 295, 129 294 Z"
                    fill={getMuscleFill('calves', selectedMuscle === 'calves')}
                    stroke={getMuscleStroke('calves', selectedMuscle === 'calves')}
                    strokeWidth="1.3"
                  />
                  {/* Right Tibialis Anterior Shin Crest */}
                  <path d="M 133 302 L 133 348" stroke="#101513" strokeWidth="0.9" strokeDasharray="2 2" />
                </g>

                {/* Athletic Feet with Ankle Contour */}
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
                <defs>
                  <linearGradient id="bodySkinGradBack" x1="0%" y1="0%" x2="100%" y2="100%">
                    <stop offset="0%" stopColor="#1B221E" />
                    <stop offset="50%" stopColor="#141A17" />
                    <stop offset="100%" stopColor="#0D1210" />
                  </linearGradient>
                </defs>

                {/* --- 1. Posterior Head, Neck & C7 Vertebra Marker --- */}
                <path
                  d="M 110 16 C 96 16, 92 28, 94 42 C 95 50, 102 58, 110 60 C 118 58, 125 50, 126 42 C 128 28, 124 16, 110 16 Z"
                  fill="url(#bodySkinGradBack)"
                  stroke="#384A41"
                  strokeWidth="1.2"
                />
                {/* Splenius Capitis & Nuchal Ligament */}
                <path d="M 104 53 L 102 67 L 118 67 L 116 53 Z" fill="#1C2420" stroke="#2D3833" strokeWidth="0.8" />
                {/* C7 Vertebra Prominens dot */}
                <circle cx="110" cy="68" r="1.5" fill="#4B6155" />

                {/* --- 2. Trapezius Diamond Kite (Neck to Mid-Spine) --- */}
                <g onClick={() => handleMuscleClick('back')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Trapezius Diamond */}
                  <path
                    d="M 103 54 C 107 51, 113 51, 117 54 L 145 72 C 133 83, 117 104, 110 115 C 103 104, 87 83, 75 72 Z"
                    fill={getMuscleFill('back', selectedMuscle === 'back')}
                    stroke={getMuscleStroke('back', selectedMuscle === 'back')}
                    strokeWidth="1.3"
                  />
                  {/* Infraspinatus & Teres Major Scapular Muscle Pads */}
                  <path d="M 77 77 C 88 88, 86 102, 79 108 C 73 104, 70 94, 73 82 Z" fill="#202824" stroke="#2D3833" strokeWidth="0.9" />
                  <path d="M 143 77 C 132 88, 134 102, 141 108 C 147 104, 150 94, 147 82 Z" fill="#202824" stroke="#2D3833" strokeWidth="0.9" />
                </g>

                {/* --- 3. Rear Deltoids (Shoulders Posterior) --- */}
                <g onClick={() => handleMuscleClick('shoulders')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Rear Deltoid */}
                  <path
                    d="M 74 72 C 59 76, 43 88, 41 101 C 44 110, 52 116, 57 118 C 62 105, 68 89, 74 76 Z"
                    fill={getMuscleFill('shoulders', selectedMuscle === 'shoulders')}
                    stroke={getMuscleStroke('shoulders', selectedMuscle === 'shoulders')}
                    strokeWidth="1.3"
                  />
                  {/* Right Rear Deltoid */}
                  <path
                    d="M 146 72 C 161 76, 177 88, 179 101 C 176 110, 168 116, 163 118 C 158 105, 152 89, 146 76 Z"
                    fill={getMuscleFill('shoulders', selectedMuscle === 'shoulders')}
                    stroke={getMuscleStroke('shoulders', selectedMuscle === 'shoulders')}
                    strokeWidth="1.3"
                  />
                </g>

                {/* --- 4. Latissimus Dorsi (Broad V-Taper Wings) --- */}
                <g onClick={() => handleMuscleClick('lats')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Lat Wing */}
                  <path
                    d="M 71 85 C 57 108, 61 137, 75 161 C 88 161, 98 153, 106 143 C 104 122, 92 98, 77 85 Z"
                    fill={getMuscleFill('lats', selectedMuscle === 'lats')}
                    stroke={getMuscleStroke('lats', selectedMuscle === 'lats')}
                    strokeWidth="1.4"
                  />
                  {/* Right Lat Wing */}
                  <path
                    d="M 149 85 C 163 108, 159 137, 145 161 C 132 161, 122 153, 114 143 C 116 122, 128 98, 143 85 Z"
                    fill={getMuscleFill('lats', selectedMuscle === 'lats')}
                    stroke={getMuscleStroke('lats', selectedMuscle === 'lats')}
                    strokeWidth="1.4"
                  />
                  {/* Deep Spinal Furrow Groove */}
                  <line x1="110" y1="67" x2="110" y2="183" stroke="#0E1311" strokeWidth="1.8" />
                </g>

                {/* --- 5. Triceps Horseshoe (Lateral & Long Heads) --- */}
                <g onClick={() => handleMuscleClick('triceps')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Tricep Horseshoe */}
                  <path
                    d="M 43 106 C 38 122, 41 144, 47 156 C 53 154, 57 142, 57 122 Z"
                    fill={getMuscleFill('triceps', selectedMuscle === 'triceps')}
                    stroke={getMuscleStroke('triceps', selectedMuscle === 'triceps')}
                    strokeWidth="1.3"
                  />
                  {/* Left Triceps Central Tendon Plate */}
                  <path d="M 46 134 C 47 146, 49 152, 51 155" stroke="#121614" strokeWidth="1.1" fill="none" />

                  {/* Right Tricep Horseshoe */}
                  <path
                    d="M 177 106 C 182 122, 179 144, 173 156 C 167 154, 163 142, 163 122 Z"
                    fill={getMuscleFill('triceps', selectedMuscle === 'triceps')}
                    stroke={getMuscleStroke('triceps', selectedMuscle === 'triceps')}
                    strokeWidth="1.3"
                  />
                  {/* Right Triceps Central Tendon Plate */}
                  <path d="M 174 134 C 173 146, 171 152, 169 155" stroke="#121614" strokeWidth="1.1" fill="none" />
                </g>

                {/* Posterior Forearms (Extensors & Anconeus) */}
                <path d="M 47 158 C 38 176, 38 200, 44 214 C 48 214, 53 196, 54 172 Z" fill="#1C2420" stroke="#33423A" strokeWidth="1.1" />
                <path d="M 173 158 C 182 176, 182 200, 176 214 C 172 214, 167 196, 166 172 Z" fill="#1C2420" stroke="#33423A" strokeWidth="1.1" />

                {/* Lower Back Christmas Tree (Erector Spinae & Thoracolumbar Fascia) */}
                <path d="M 97 161 L 123 161 L 121 185 L 99 185 Z" fill="#202824" stroke="#2D3833" strokeWidth="1" />
                <path d="M 103 166 L 110 174 L 117 166" stroke="#33423A" strokeWidth="1" fill="none" />
                <path d="M 101 174 L 110 182 L 119 174" stroke="#33423A" strokeWidth="1" fill="none" />

                {/* --- 6. Gluteus Maximus & Medius Athletic Shelf --- */}
                <g onClick={() => handleMuscleClick('glutes')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Glute */}
                  <path
                    d="M 76 186 C 68 202, 71 226, 91 233 C 104 235, 108 227, 109 190 Z"
                    fill={getMuscleFill('glutes', selectedMuscle === 'glutes')}
                    stroke={getMuscleStroke('glutes', selectedMuscle === 'glutes')}
                    strokeWidth="1.3"
                  />
                  {/* Right Glute */}
                  <path
                    d="M 144 186 C 152 202, 149 226, 129 233 C 116 235, 112 227, 111 190 Z"
                    fill={getMuscleFill('glutes', selectedMuscle === 'glutes')}
                    stroke={getMuscleStroke('glutes', selectedMuscle === 'glutes')}
                    strokeWidth="1.3"
                  />
                  {/* Gluteal Cleft Line */}
                  <line x1="110" y1="188" x2="110" y2="234" stroke="#0E1311" strokeWidth="1.6" />
                </g>

                {/* --- 7. Hamstrings (Biceps Femoris & Semitendinosus) --- */}
                <g onClick={() => handleMuscleClick('hamstrings')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Hamstring with medial/lateral bifurcation */}
                  <path
                    d="M 82 235 C 73 251, 75 271, 83 283 C 91 285, 97 281, 103 275 C 104 257, 102 243, 98 235 Z"
                    fill={getMuscleFill('hamstrings', selectedMuscle === 'hamstrings')}
                    stroke={getMuscleStroke('hamstrings', selectedMuscle === 'hamstrings')}
                    strokeWidth="1.3"
                  />
                  <path d="M 89 244 L 89 272" stroke="#121614" strokeWidth="0.8" strokeDasharray="2 2" />

                  {/* Right Hamstring with medial/lateral bifurcation */}
                  <path
                    d="M 138 235 C 147 251, 145 271, 137 283 C 129 285, 123 281, 117 275 C 116 257, 118 243, 122 235 Z"
                    fill={getMuscleFill('hamstrings', selectedMuscle === 'hamstrings')}
                    stroke={getMuscleStroke('hamstrings', selectedMuscle === 'hamstrings')}
                    strokeWidth="1.3"
                  />
                  <path d="M 131 244 L 131 272" stroke="#121614" strokeWidth="0.8" strokeDasharray="2 2" />
                </g>

                {/* Popliteal Fossa (Knee Fold Diamond) */}
                <line x1="84" y1="286" x2="102" y2="286" stroke="#121614" strokeWidth="1.5" />
                <line x1="118" y1="286" x2="136" y2="286" stroke="#121614" strokeWidth="1.5" />

                {/* --- 8. Calves (Gastrocnemius Dual Diamond Bellies & Achilles Tendon) --- */}
                <g onClick={() => handleMuscleClick('calves')} className="cursor-pointer transition-transform hover:scale-[1.02]">
                  {/* Left Posterior Calf (Medial & Lateral Bellies) */}
                  <path
                    d="M 82 292 C 72 310, 74 334, 83 356 C 89 356, 96 338, 96 318 C 96 304, 94 294, 92 292 Z"
                    fill={getMuscleFill('calves', selectedMuscle === 'calves')}
                    stroke={getMuscleStroke('calves', selectedMuscle === 'calves')}
                    strokeWidth="1.3"
                  />
                  {/* Left Calf Medial/Lateral Belly Cleft */}
                  <path d="M 89 298 C 89 310, 91 322, 91 328" stroke="#121614" strokeWidth="0.9" fill="none" />

                  {/* Right Posterior Calf (Medial & Lateral Bellies) */}
                  <path
                    d="M 138 292 C 148 310, 146 334, 137 356 C 131 356, 124 338, 124 318 C 124 304, 126 294, 128 292 Z"
                    fill={getMuscleFill('calves', selectedMuscle === 'calves')}
                    stroke={getMuscleStroke('calves', selectedMuscle === 'calves')}
                    strokeWidth="1.3"
                  />
                  {/* Right Calf Medial/Lateral Belly Cleft */}
                  <path d="M 131 298 C 131 310, 129 322, 129 328" stroke="#121614" strokeWidth="0.9" fill="none" />
                </g>

                {/* Achilles Tendon & Calcaneus (Heel) */}
                <path d="M 81 358 L 72 372 L 92 372 L 91 358 Z" fill="#18201C" stroke="#2D3833" />
                <line x1="88" y1="344" x2="88" y2="368" stroke="#33423A" strokeWidth="1.2" />
                <path d="M 139 358 L 148 372 L 128 372 L 129 358 Z" fill="#18201C" stroke="#2D3833" />
                <line x1="132" y1="344" x2="132" y2="368" stroke="#33423A" strokeWidth="1.2" />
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
