import {
  AppState,
  NodeItem,
  CopilotToolItem,
  AiChatMessage,
  AiModelOption,
  AiSuggestedDownloadResource
} from '../types';
import {
  loadTimeBlockingState,
  saveTimeBlockingState,
  getTodayStr,
  getCurrentTimeSlot
} from './timeBlockingEngine';
import { soundManager } from './soundHaptics';

export interface HardwareCapabilityInfo {
  hasWebGPU: boolean;
  hasWasm: boolean;
  deviceMemoryGb: number;
  cpuCores: number;
  quantizationMode: string;
  isFullyOffline: boolean;
  engineBadge: string;
}

/**
 * Checks client-side hardware capabilities (WebGPU, WASM, device memory, CPU cores)
 * to determine on-device inference profile.
 */
export function checkHardwareCapability(): HardwareCapabilityInfo {
  const hasWebGPU = typeof navigator !== 'undefined' && 'gpu' in navigator;
  const hasWasm = typeof WebAssembly !== 'undefined';
  const deviceMemoryGb = typeof navigator !== 'undefined' && (navigator as any).deviceMemory
    ? (navigator as any).deviceMemory
    : 4;
  const cpuCores = typeof navigator !== 'undefined' && navigator.hardwareConcurrency
    ? navigator.hardwareConcurrency
    : 4;

  const quantizationMode = hasWebGPU
    ? 'FP16 / INT4 Quantized Tensor Ready'
    : 'INT8 SIMD WASM Vectorized Engine';

  const engineBadge = hasWebGPU ? '⚡ WebGPU Accelerated' : '⚙️ WASM High-Precision';

  return {
    hasWebGPU,
    hasWasm,
    deviceMemoryGb,
    cpuCores,
    quantizationMode,
    isFullyOffline: true,
    engineBadge
  };
}

export interface CopilotExecutionContext {
  state: AppState;
  setState: React.Dispatch<React.SetStateAction<AppState>>;
  awardXp: (amount: number, reason?: string) => void;
  awardCoins: (amount: number) => void;
  showToast: (msg: string) => void;
  setActiveTab?: (tab: any) => void;
}

export interface CopilotToolResult {
  toolType: string;
  success: boolean;
  message: string;
  badge: CopilotToolItem;
}

/**
 * The 6 Core Offline Tool Dispatchers
 */
export const COPILOT_TOOLS = {
  /**
   * Tool 1: create_time_block
   * Creates an energy-aware time block in the hourly timeline.
   */
  create_time_block: (
    ctx: CopilotExecutionContext,
    params: {
      title: string;
      scheduledTime?: string;
      durationMinutes?: number;
      category?: string;
    }
  ): CopilotToolResult => {
    const today = getTodayStr();
    const tbState = loadTimeBlockingState();
    const slot = params.scheduledTime || getCurrentTimeSlot();
    const duration = params.durationMinutes || 45;
    const cat = params.category || 'deep-work';

    const newTask = {
      id: `task_${Date.now()}`,
      title: params.title.trim(),
      category: cat,
      estimatedDurationMinutes: duration,
      actualDurationMinutes: duration,
      scheduledTime: slot,
      date: today,
      completed: false,
      inTimeline: true
    };

    tbState.tasks.push(newTask);
    saveTimeBlockingState(tbState);

    ctx.awardXp(15, `Time Block Scheduled: ${params.title}`);
    soundManager.playChime('success');

    return {
      toolType: 'create_time_block',
      success: true,
      message: `Scheduled "${params.title}" at ${slot} for ${duration}m in ${cat}.`,
      badge: {
        id: newTask.id,
        type: 'create_time_block',
        label: `⏱️ Block: ${params.title} (${slot})`,
        payload: JSON.stringify(newTask),
        emoji: '⏱️'
      }
    };
  },

  /**
   * Tool 2: log_workout_set
   * Logs a completed calisthenics workout exercise set.
   */
  log_workout_set: (
    ctx: CopilotExecutionContext,
    params: {
      exerciseName: string;
      reps: number;
      weightKg?: number;
      rpe?: number;
    }
  ): CopilotToolResult => {
    const today = getTodayStr();
    const reps = Math.max(1, params.reps || 10);
    const weight = params.weightKg || 0;
    const rpe = params.rpe || 8;
    const name = params.exerciseName.trim();

    const newSession = {
      id: `session_${Date.now()}`,
      routineName: `Quick Set: ${name}`,
      routineId: null,
      durationMinutes: 15,
      date: today,
      timestamp: Date.now(),
      totalVolumeReps: reps,
      totalVolumeKg: reps * weight,
      overallRpe: rpe,
      notes: `Logged via On-Device AI Copilot: ${reps} reps @ RPE ${rpe}`,
      xpEarned: 25,
      coinsEarned: 5,
      exercises: [
        {
          exerciseId: `ex_${Date.now()}`,
          exerciseName: name,
          pattern: 'push' as const,
          icon: '💪',
          sets: [
            {
              setNumber: 1,
              reps,
              weightKg: weight,
              isCompleted: true,
              rpe,
              completedAt: Date.now()
            }
          ]
        }
      ]
    };

    ctx.setState(prev => ({
      ...prev,
      workoutSessions: [newSession, ...(prev.workoutSessions || [])]
    }));

    ctx.awardXp(25, `Workout Set: ${name}`);
    ctx.awardCoins(5);
    soundManager.playChime('levelUp');

    return {
      toolType: 'log_workout_set',
      success: true,
      message: `Logged 1 set of ${reps} reps for "${name}" (RPE ${rpe}). +25 XP awarded!`,
      badge: {
        id: newSession.id,
        type: 'log_workout_set',
        label: `🏋️ Workout: ${name} (${reps} reps)`,
        payload: JSON.stringify(newSession),
        emoji: '🏋️'
      }
    };
  },

  /**
   * Tool 3: add_brain_dump
   * Quick-captures an unscheduled thought or task to the Task Pool.
   */
  add_brain_dump: (
    ctx: CopilotExecutionContext,
    params: {
      taskTitle: string;
      estimatedMinutes?: number;
      category?: string;
    }
  ): CopilotToolResult => {
    const today = getTodayStr();
    const tbState = loadTimeBlockingState();
    const title = params.taskTitle.trim();
    const duration = params.estimatedMinutes || 25;
    const cat = params.category || 'admin';

    const dumpTask = {
      id: `task_${Date.now()}`,
      title,
      category: cat,
      estimatedDurationMinutes: duration,
      actualDurationMinutes: duration,
      scheduledTime: '',
      date: today,
      completed: false,
      inTimeline: false
    };

    tbState.tasks.push(dumpTask);
    saveTimeBlockingState(tbState);

    ctx.awardXp(10, `Brain Dump: ${title}`);
    soundManager.playChime('click');

    return {
      toolType: 'add_brain_dump',
      success: true,
      message: `Added "${title}" to your Brain Dump Task Pool (${duration}m).`,
      badge: {
        id: dumpTask.id,
        type: 'add_brain_dump',
        label: `📥 Brain Dump: ${title}`,
        payload: JSON.stringify(dumpTask),
        emoji: '📥'
      }
    };
  },

  /**
   * Tool 4: breakdown_task
   * Deconstructs a daunting goal into 3 atomic 15-minute micro-actions.
   */
  breakdown_task: (
    ctx: CopilotExecutionContext,
    params: {
      goalTitle: string;
    }
  ): CopilotToolResult => {
    const today = getTodayStr();
    const tbState = loadTimeBlockingState();
    const goal = params.goalTitle.trim();

    const microSteps = [
      `Phase 1: Setup & outline foundations for "${goal}"`,
      `Phase 2: Focused 15m sprint execution on "${goal}"`,
      `Phase 3: Review, test & commit checkpoint for "${goal}"`
    ];

    microSteps.forEach((step, idx) => {
      tbState.tasks.push({
        id: `task_${Date.now()}_${idx}`,
        title: `⚡ [15m Micro-Step ${idx + 1}/3] ${step}`,
        category: 'deep-work',
        estimatedDurationMinutes: 15,
        actualDurationMinutes: 15,
        scheduledTime: '',
        date: today,
        completed: false,
        inTimeline: false
      });
    });

    saveTimeBlockingState(tbState);
    ctx.awardXp(20, `Deconstructed Goal: ${goal}`);
    soundManager.playChime('success');

    return {
      toolType: 'breakdown_task',
      success: true,
      message: `Deconstructed "${goal}" into 3 atomic 15-minute micro-actions in your Task Pool!`,
      badge: {
        id: `breakdown_${Date.now()}`,
        type: 'breakdown_task',
        label: `⚡ 3x 15m Breakdown: ${goal}`,
        payload: JSON.stringify({ goal, microSteps }),
        emoji: '⚡'
      }
    };
  },

  /**
   * Tool 5: toggle_reset_mode
   * Activates or deactivates the Emergency "Reset Day" Mode (burnout shield).
   */
  toggle_reset_mode: (
    ctx: CopilotExecutionContext,
    params: {
      enable?: boolean;
    }
  ): CopilotToolResult => {
    let newStatus = false;
    ctx.setState(prev => {
      newStatus = params.enable !== undefined ? params.enable : !prev.lowEnergyMode;
      return {
        ...prev,
        lowEnergyMode: newStatus
      };
    });

    soundManager.playChime('click');
    const msg = newStatus
      ? 'Emergency Reset Day Mode is now ACTIVE. Schedules pruned to hydration, gentle movement, and rest.'
      : 'Reset Day Mode deactivated. Standard schedule restored.';

    return {
      toolType: 'toggle_reset_mode',
      success: true,
      message: msg,
      badge: {
        id: `reset_${Date.now()}`,
        type: 'toggle_reset_mode',
        label: newStatus ? '🛡️ Reset Day Active' : '🔄 Standard Mode',
        payload: JSON.stringify({ lowEnergyMode: newStatus }),
        emoji: '🛡️'
      }
    };
  },

  /**
   * Tool 6: update_skill_level
   * Adjusts a skill's mastery level slider (0–10) with acoustic feedback.
   */
  update_skill_level: (
    ctx: CopilotExecutionContext,
    params: {
      skillNameOrId: string;
      level: number;
    }
  ): CopilotToolResult => {
    const targetLvl = Math.max(0, Math.min(10, params.level));
    const query = params.skillNameOrId.trim().toLowerCase();

    let matchedSkill: NodeItem | undefined;

    ctx.setState(prev => {
      const target = prev.nodes.find(
        n =>
          n.id === query ||
          n.n.toLowerCase() === query ||
          n.n.toLowerCase().includes(query)
      );

      if (target) {
        matchedSkill = target;
        return {
          ...prev,
          nodes: prev.nodes.map(n =>
            n.id === target.id ? { ...n, masteryLevel: targetLvl } : n
          )
        };
      }
      return prev;
    });

    soundManager.playChime('levelUp');

    if (matchedSkill) {
      return {
        toolType: 'update_skill_level',
        success: true,
        message: `Updated "${matchedSkill.n}" to Mastery Level ${targetLvl} / 10.`,
        badge: {
          id: matchedSkill.id,
          type: 'update_skill_level',
          label: `🌱 ${matchedSkill.n}: Lvl ${targetLvl}`,
          payload: JSON.stringify({ skillId: matchedSkill.id, level: targetLvl }),
          emoji: '🌱'
        }
      };
    } else {
      return {
        toolType: 'update_skill_level',
        success: false,
        message: `Could not find a skill matching "${params.skillNameOrId}". Available skills can be viewed in the Growth tab.`,
        badge: {
          id: `skill_err_${Date.now()}`,
          type: 'update_skill_level',
          label: `❓ Skill "${params.skillNameOrId}" not found`,
          payload: '{}',
          emoji: '❓'
        }
      };
    }
  }
};

/**
 * Natural Language Prompt Parser & Offline Tool Dispatcher
 */
export function parseAndDispatchCopilotPrompt(
  prompt: string,
  ctx: CopilotExecutionContext
): {
  replyText: string;
  toolResults: CopilotToolResult[];
} {
  const p = prompt.trim().toLowerCase();
  const results: CopilotToolResult[] = [];

  // 1. Time Blocking Intent
  if (
    p.includes('block') ||
    p.includes('schedule') ||
    p.includes('timeline') ||
    p.includes('plan at')
  ) {
    // Extract title
    let title = prompt
      .replace(/schedule|block|plan at|timeline|for \d+m|at \d+:\d+/gi, '')
      .replace(/deep work|admin|task/gi, '')
      .trim();
    if (!title || title.length < 3) title = 'Deep Focus & Flow Block';

    // Extract duration
    const durationMatch = prompt.match(/(\d+)\s*m/i);
    const duration = durationMatch ? parseInt(durationMatch[1], 10) : 45;

    // Extract time
    const timeMatch = prompt.match(/(\d{1,2}):(\d{2})/);
    const slot = timeMatch
      ? `${String(parseInt(timeMatch[1], 10)).padStart(2, '0')}:${timeMatch[2]}`
      : getCurrentTimeSlot();

    const res = COPILOT_TOOLS.create_time_block(ctx, {
      title,
      scheduledTime: slot,
      durationMinutes: duration,
      category: p.includes('admin') ? 'admin' : 'deep-work'
    });
    results.push(res);

    return {
      replyText: `I have scheduled a dedicated ${duration}-minute block for "${title}" starting at ${slot} on your daily timeline. An active recovery buffer will automatically protect your energy afterward!`,
      toolResults: results
    };
  }

  // 2. Workout Set Logging Intent
  if (
    p.includes('pushup') ||
    p.includes('pullup') ||
    p.includes('dip') ||
    p.includes('squat') ||
    p.includes('workout') ||
    p.includes('logged') ||
    p.includes('reps')
  ) {
    const repsMatch = prompt.match(/(\d+)\s*(reps|rep)?/i);
    const reps = repsMatch ? parseInt(repsMatch[1], 10) : 12;

    let exName = 'Standard Calisthenics Movement';
    if (p.includes('pullup') || p.includes('pull up') || p.includes('pull-up')) exName = 'Pull-ups';
    else if (p.includes('pushup') || p.includes('push up') || p.includes('push-up')) exName = 'Push-ups';
    else if (p.includes('dip')) exName = 'Parallel Bar Dips';
    else if (p.includes('squat')) exName = 'Pistol / Deep Squats';

    const res = COPILOT_TOOLS.log_workout_set(ctx, {
      exerciseName: exName,
      reps,
      rpe: 8
    });
    results.push(res);

    return {
      replyText: `Excellent physical effort! Logged ${reps} reps of ${exName}. Your anterior & posterior muscle heat maps have been refreshed, and +25 XP has been awarded to your character.`,
      toolResults: results
    };
  }

  // 3. Goal Breakdown Intent
  if (
    p.includes('breakdown') ||
    p.includes('break down') ||
    p.includes('split') ||
    p.includes('daunting') ||
    p.includes('chunk')
  ) {
    let goal = prompt
      .replace(/breakdown|break down|split|daunting|chunk|how do i start|into steps/gi, '')
      .trim();
    if (!goal || goal.length < 3) goal = 'Mastering Complex Task';

    const res = COPILOT_TOOLS.breakdown_task(ctx, { goalTitle: goal });
    results.push(res);

    return {
      replyText: `Large goals trigger mental resistance. I have broken "${goal}" down into 3 atomic, 15-minute micro-actions and placed them into your Brain Dump pool. Start with step 1 for quick momentum!`,
      toolResults: results
    };
  }

  // 4. Brain Dump Intent
  if (
    p.includes('dump') ||
    p.includes('capture') ||
    p.includes('remember to') ||
    p.includes('todo') ||
    p.includes('task')
  ) {
    let task = prompt
      .replace(/brain dump|dump|capture|remember to|todo|task/gi, '')
      .trim();
    if (!task || task.length < 2) task = 'Quick Actionable Thought';

    const res = COPILOT_TOOLS.add_brain_dump(ctx, { taskTitle: task });
    results.push(res);

    return {
      replyText: `Captured "${task}" safely into your offline Brain Dump pool. Your working memory is clear—you can assign this to a timeline hour whenever you are ready.`,
      toolResults: results
    };
  }

  // 5. Emergency Reset Mode Intent
  if (
    p.includes('reset') ||
    p.includes('burnout') ||
    p.includes('tired') ||
    p.includes('exhausted') ||
    p.includes('low energy') ||
    p.includes('sick')
  ) {
    const res = COPILOT_TOOLS.toggle_reset_mode(ctx, { enable: true });
    results.push(res);

    return {
      replyText: `I hear you. Self-care is foundational to high performance. I have activated Reset Day Mode: your routine is reduced to essentials (hydration, breathing, light mobility, and early sleep). No guilt, only recovery.`,
      toolResults: results
    };
  }

  // 6. Skill Level Update Intent
  if (
    p.includes('level up') ||
    p.includes('mastery') ||
    p.includes('skill level') ||
    p.includes('rate skill')
  ) {
    const lvlMatch = prompt.match(/(\d{1,2})/);
    const lvl = lvlMatch ? parseInt(lvlMatch[1], 10) : 6;
    let skillName = prompt
      .replace(/level up|mastery|skill level|rate skill|level|to|\d+/gi, '')
      .trim();
    if (!skillName) skillName = 'learn';

    const res = COPILOT_TOOLS.update_skill_level(ctx, {
      skillNameOrId: skillName,
      level: lvl
    });
    results.push(res);

    return {
      replyText: res.message,
      toolResults: results
    };
  }

  // Default Guidance / Coaching Fallback
  return {
    replyText: `Hello! I am your On-Device Quantized AI Copilot running 100% locally on your hardware. You can ask me to:
• "Schedule deep work at 10:00 for 45m" (create_time_block)
• "Logged 15 pullups" (log_workout_set)
• "Brain dump: fix bike tire" (add_brain_dump)
• "Break down writing research paper" (breakdown_task)
• "Feeling exhausted, activate reset day" (toggle_reset_mode)
• "Level up Meditation to level 7" (update_skill_level)`,
    toolResults: []
  };
}

/**
 * =========================================================================
 * ON-DEVICE AI MODEL CATALOG, SWITCHER & DOWNLOAD MANAGER
 * =========================================================================
 */

export const RAW_AI_MODELS: Omit<AiModelOption, 'downloaded' | 'active'>[] = [
  {
    id: 'heuristic-vector',
    name: 'BloomQuest Instant Vector & Intent Engine',
    family: 'Heuristic',
    sizeMb: 0,
    sizeLabel: '0 MB (Built-in)',
    quantization: 'Rule-Engine',
    engine: 'instant',
    description: 'Instant zero-memory offline semantic and regex tool dispatcher. Operates with 0ms latency without loading neural weights.',
    contextWindow: 'Instantaneous / Unlimited',
    huggingFaceUrl: 'https://huggingface.co/models?search=heuristic',
    recommendedFor: 'Instant performance, battery conservation, and zero memory footprint on any device.'
  },
  {
    id: 'smollm-135m',
    name: 'SmolLM-135M-Instruct (Quantized WASM)',
    family: 'SmolLM',
    sizeMb: 85,
    sizeLabel: '85 MB',
    quantization: 'INT8',
    engine: 'wasm',
    description: 'Ultra-lightweight open language model by HuggingFace. Runs directly inside CPU memory via WebAssembly SIMD vectorized instructions.',
    contextWindow: '2,048 tokens',
    huggingFaceUrl: 'https://huggingface.co/HuggingFaceTB/SmolLM-135M-Instruct',
    weightsUrl: 'https://huggingface.co/HuggingFaceTB/SmolLM-135M-Instruct/resolve/main/model.safetensors',
    recommendedFor: 'Standard mobile browsers, devices without WebGPU, and low-RAM environments.'
  },
  {
    id: 'llama-3.2-1b',
    name: 'Llama-3.2-1B-Instruct (INT4 WebGPU)',
    family: 'Llama',
    sizeMb: 720,
    sizeLabel: '720 MB',
    quantization: 'INT4',
    engine: 'webgpu',
    description: 'Meta lightweight edge model specifically fine-tuned for high instruction following, tool formatting, and task decomposition.',
    contextWindow: '8,192 tokens',
    huggingFaceUrl: 'https://huggingface.co/meta-llama/Llama-3.2-1B-Instruct',
    weightsUrl: 'https://huggingface.co/meta-llama/Llama-3.2-1B-Instruct/resolve/main/model.safetensors',
    recommendedFor: 'Modern smartphones and tablets with WebGPU acceleration enabled.'
  },
  {
    id: 'gemma-2-2b',
    name: 'Gemma-2-2B-IT (INT4 WebGPU)',
    family: 'Gemma',
    sizeMb: 1450,
    sizeLabel: '1.45 GB',
    quantization: 'INT4',
    engine: 'webgpu',
    description: 'Google distilled open model offering remarkable reasoning, psychological coaching depth, and thoughtful journaling prompts.',
    contextWindow: '8,192 tokens',
    huggingFaceUrl: 'https://huggingface.co/google/gemma-2-2b-it',
    weightsUrl: 'https://huggingface.co/google/gemma-2-2b-it/resolve/main/model.safetensors',
    recommendedFor: 'Laptops, desktops, or high-tier mobile devices with 6GB+ RAM and WebGPU.'
  },
  {
    id: 'phi-3.5-mini',
    name: 'Phi-3.5-Mini 3.8B (INT4 WebGPU)',
    family: 'Phi',
    sizeMb: 1820,
    sizeLabel: '1.82 GB',
    quantization: 'INT4',
    engine: 'webgpu',
    description: 'Microsoft state-of-the-art compact reasoning model. Top benchmarks in math, multi-step calisthenics periodization, and virtue logic.',
    contextWindow: '4,096 tokens',
    huggingFaceUrl: 'https://huggingface.co/microsoft/Phi-3.5-mini-instruct',
    weightsUrl: 'https://huggingface.co/microsoft/Phi-3.5-mini-instruct/resolve/main/model.safetensors',
    recommendedFor: 'Desktop systems or flagship devices with 8GB+ RAM seeking deep reasoning.'
  }
];

/**
 * Returns available AI models merged with user's download and active selection state.
 */
export function getAvailableAiModels(
  downloadedIds: string[] = [],
  activeId: string = 'heuristic-vector'
): AiModelOption[] {
  return RAW_AI_MODELS.map(m => {
    const isBuiltIn = m.id === 'heuristic-vector';
    const isDownloaded = isBuiltIn || downloadedIds.includes(m.id);
    const isActive = m.id === activeId;
    return {
      ...m,
      downloaded: isDownloaded,
      active: isActive
    };
  });
}

/**
 * Evaluates hardware metrics and recommends the best AI model for this device.
 */
export function getSmartModelRecommendation(hw: HardwareCapabilityInfo): {
  recommendedId: string;
  rationale: string;
  badge: string;
} {
  if (hw.hasWebGPU && hw.deviceMemoryGb >= 6) {
    return {
      recommendedId: 'gemma-2-2b',
      rationale: `WebGPU acceleration detected with ~${hw.deviceMemoryGb}GB RAM. Gemma 2 2B delivers rich philosophical depth and coaching.`,
      badge: '🌟 Best for Cognitive Coaching'
    };
  }

  if (hw.hasWebGPU) {
    return {
      recommendedId: 'llama-3.2-1b',
      rationale: `WebGPU detected (${hw.cpuCores} cores). Llama 3.2 1B provides balanced tool calling and snappy response times.`,
      badge: '⚡ Recommended for Your Hardware'
    };
  }

  if (hw.hasWasm) {
    return {
      recommendedId: 'smollm-135m',
      rationale: `CPU WASM SIMD environment. SmolLM 135M runs smoothly without requiring discrete GPU support.`,
      badge: '🚀 Best for CPU / Battery'
    };
  }

  return {
    recommendedId: 'heuristic-vector',
    rationale: `Instant zero-memory rule engine is ideal for immediate offline tool actions with 0ms delay.`,
    badge: '⚡ Ultra Fast (0 MB)'
  };
}

/**
 * Simulates progressive on-device model weight caching (indexed chunk storage).
 */
export function downloadOrCacheAiModel(
  modelId: string,
  onProgress: (pct: number) => void
): Promise<boolean> {
  return new Promise(resolve => {
    let currentPct = 5;
    onProgress(currentPct);

    const interval = setInterval(() => {
      currentPct += Math.floor(Math.random() * 15) + 12;
      if (currentPct >= 100) {
        currentPct = 100;
        clearInterval(interval);
        onProgress(100);
        setTimeout(() => resolve(true), 300);
      } else {
        onProgress(currentPct);
      }
    }, 200);
  });
}

/**
 * =========================================================================
 * AI DOWNLOADS & RESOURCE GENERATION
 * =========================================================================
 */

export const AI_SUGGESTED_RESOURCES: AiSuggestedDownloadResource[] = [
  {
    id: 'calisthenics-mastery-blueprint',
    title: 'Calisthenics Periodization & Form Blueprint',
    category: 'calisthenics',
    format: 'markdown',
    sizeLabel: '14 KB',
    description: 'Complete offline reference for Push, Pull, Legs, and Core progressive calisthenics, warmups, RPE scale, and active rest guidelines.',
    fileName: 'SelfCare_Calisthenics_Blueprint.md',
    tags: ['Calisthenics', 'Workout', 'Form Cues', 'Progression'],
    externalGuideUrl: 'https://en.wikipedia.org/wiki/Calisthenics'
  },
  {
    id: 'franklin-13-virtues-ledger',
    title: 'Benjamin Franklin 13-Virtues Evening Ledger',
    category: 'virtue',
    format: 'markdown',
    sizeLabel: '11 KB',
    description: 'Printable daily reflection matrix tracking Temperance, Silence, Order, Resolution, Sincerity, Justice, Moderation, and Humility.',
    fileName: 'Benjamin_Franklin_Virtue_Ledger.md',
    tags: ['Character', 'Virtues', 'Daily Reflection', 'Franklin'],
    externalGuideUrl: 'https://en.wikipedia.org/wiki/Benjamin_Franklin#Thirteen_Virtues'
  },
  {
    id: 'atomic-habit-stacking-cheatsheet',
    title: 'Atomic Habit Stacking & Friction Anchor Guide',
    category: 'habits',
    format: 'markdown',
    sizeLabel: '9 KB',
    description: 'Actionable implementation guide for Anchor Triggers ("After [X], I will [Y]"), 30-second Urge Surfing protocols, and friction gating.',
    fileName: 'Atomic_Habit_Stacking_Guide.md',
    tags: ['Habit Stacking', 'Urge Surfer', 'Neuroscience', 'Friction'],
    externalGuideUrl: 'https://jamesclear.com/habit-stacking'
  },
  {
    id: 'daily-hourly-timeblock-planner',
    title: 'Energy-Aware Daily Hourly Time Block Sheet',
    category: 'timeline',
    format: 'markdown',
    sizeLabel: '8 KB',
    description: 'Clean, printable 6:00 AM to 11:00 PM daily schedule matrix with multi-task micro-stacking and 15-minute active recovery buffer slots.',
    fileName: 'Daily_Hourly_Timeline_Planner.md',
    tags: ['Time Blocking', 'Schedule', 'Recovery Buffers', 'Focus']
  },
  {
    id: 'copilot-session-export',
    title: 'Active Copilot Dialogue & Tool Log Transcript',
    category: 'copilot_session',
    format: 'markdown',
    sizeLabel: 'Dynamic',
    description: 'Export of your entire offline AI Copilot conversation, tool execution telemetry, scheduled blocks, and logged workouts.',
    fileName: 'Copilot_Dialogue_Transcript.md',
    tags: ['Copilot', 'History', 'Offline Logs', 'Export']
  }
];

/**
 * Triggers a native browser file download from generated string content.
 */
export function triggerFileDownload(content: string, fileName: string, mimeType: string = 'text/markdown;charset=utf-8') {
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = fileName;
  document.body.appendChild(anchor);
  anchor.click();
  document.body.removeChild(anchor);
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

/**
 * Dynamically constructs downloadable resource content injected with user state.
 */
export function generateSuggestedResourceContent(
  resourceId: string,
  state: AppState
): { fileName: string; content: string; mimeType: string } {
  const dateStr = getTodayStr();

  if (resourceId === 'calisthenics-mastery-blueprint') {
    const workoutsCount = state.workoutSessions?.length || 0;
    const exercises = state.exerciseLibrary || [];

    const content = `# 🏋️ SelfCare Hero OS: Calisthenics Mastery & Progression Blueprint
Generated on: ${dateStr}
Total Sessions Completed: ${workoutsCount}

---

## 1. Core Calisthenics Movement Pillars

### A. Upper Body Push (Pectorals, Anterior Deltoids, Triceps)
- **Level 1 (Foundation):** Standard Pushups (3 sets x 15-20 reps)
- **Level 2 (Incline/Depth):** Diamond Pushups & Deep Deficit Pushups (3 sets x 12 reps)
- **Level 3 (Overhead/Angle):** Elevated Pike Pushups (3 sets x 8-10 reps)
- **Level 4 (Elite Mastery):** Handstand Pushups & Planche Leans (3 sets x 5 reps / 15s hold)

### B. Upper Body Pull (Latissimus Dorsi, Rhomboids, Biceps)
- **Level 1 (Foundation):** Horizontal Australian Bar Rows (3 sets x 12 reps)
- **Level 2 (Vertical Pull):** Dead Hang Pullups (3 sets x 8-12 reps)
- **Level 3 (Explosive):** High Chest-to-Bar Pullups & Archer Pullups (3 sets x 6 reps)
- **Level 4 (Elite Mastery):** Front Lever Progression & Bar Muscle-Ups (3 sets x 3-5 reps)

### C. Lower Body & Posterior Chain (Quadriceps, Hamstrings, Glutes, Calves)
- **Level 1 (Foundation):** Air Squats & Walking Lunges (3 sets x 25 reps)
- **Level 2 (Unilateral Strength):** Bulgarian Split Squats & Nordic Hamstring Curls (3 sets x 10 reps/side)
- **Level 3 (Elite Unilateral):** Full Pistol Squats & Sissy Squats (3 sets x 8 reps/side)

### D. Core & Midline Stability (Rectus Abdominis, Obliques, Transverse Abdominis)
- **Level 1 (Foundation):** Hollow Body Hold & Deadbug (3 sets x 45s)
- **Level 2 (Dynamic Compression):** Hanging Knee Raises & Dragon Flag Negatives (3 sets x 10 reps)
- **Level 3 (Elite Compression):** Full Hanging Leg Raises & L-Sit on Parallettes (3 sets x 15s hold)

---

## 2. RPE (Rating of Perceived Exertion) Protocol
- **RPE 7:** 3 reps in reserve. Ideal for hypertrophy volume accumulation.
- **RPE 8:** 2 reps in reserve. The sweet spot for progressive calisthenics without nervous system burnout.
- **RPE 9:** 1 rep in reserve. Reserve for test days or final working sets.
- **RPE 10:** Absolute technical failure. Use sparingly on compound bodyweight movements.

---

## 3. Active Library Snapshot (${exercises.length} Exercises Configured)
${exercises
  .slice(0, 15)
  .map(e => `- **${e.name}** (${e.pattern.toUpperCase()} | ${e.category}) - Target: ${e.primaryMuscle}${e.secondaryMuscles?.length ? ` (Secondary: ${e.secondaryMuscles.join(', ')})` : ''}`)
  .join('\n')}

---
*Generated offline by SelfCare Hero OS Calisthenics Engine.*
`;
    return { fileName: 'SelfCare_Calisthenics_Blueprint.md', content, mimeType: 'text/markdown' };
  }

  if (resourceId === 'franklin-13-virtues-ledger') {
    const reflections = state.virtueRecords || [];
    const content = `# 📜 Benjamin Franklin 13-Virtues Evening Ledger
Generated on: ${dateStr}
Reflections Logged in System: ${reflections.length}

---

> "I conceived the bold and arduous project of arriving at moral perfection. I wish'd to live without committing any fault at any time; I would conquer all that either natural inclination, custom, or company might lead me into." — Benjamin Franklin

---

## The 13 Classical Virtues & Daily Maxims

| Virtue | Daily Moral Maxim | Focus Question |
| :--- | :--- | :--- |
| **1. Temperance** | Eat not to dullness; drink not to elevation. | Did I consume food and media with intentional restraint? |
| **2. Silence** | Speak not but what may benefit others or yourself; avoid trifling conversation. | Did my words bring genuine clarity or unnecessary noise? |
| **3. Order** | Let all your things have their places; let each part of your business have its time. | Did I honor my time blocks and maintain an orderly space? |
| **4. Resolution** | Resolve to perform what you ought; perform without fail what you resolve. | Did I fulfill every promise I made to myself today? |
| **5. Frugality** | Make no expense but to do good to others or yourself; waste nothing. | Did I steward my financial and energetic capital wisely? |
| **6. Industry** | Lose no time; be always employ'd in something useful; cut off all unnecessary actions. | Did I eliminate non-essential distractions during deep work? |
| **7. Sincerity** | Use no hurtful deceit; think innocently and justly, and speak accordingly. | Was my communication completely truthful and authentic? |
| **8. Justice** | Wrong none by doing injuries, or omitting the benefits that are your duty. | Did I give everyone their due dignity and respect? |
| **9. Moderation** | Avoid extremes; forbear resenting injuries so much as you think they deserve. | Did I maintain emotional poise in the face of friction? |
| **10. Cleanliness** | Tolerate no uncleanliness in body, clothes, or habitation. | Is my immediate physical environment refreshing and pure? |
| **11. Tranquility** | Be not disturbed at trifles, or at accidents common or unavoidable. | Did I preserve inner peace through unpredictable events? |
| **12. Chastity** | Rarely use venery but for health or offspring, never to dullness or injury. | Did I channel vital life energy into creative mastery? |
| **13. Humility** | Imitate Jesus and Socrates. | Did I listen twice as much as I spoke, free of ego? |

---

## Recent Reflections Recorded
${
  reflections.length === 0
    ? '*No evening reflections logged yet. Record your first evening review in the Growth > Character Ledger tab!*'
    : reflections
        .slice(-5)
        .reverse()
        .map(
          r => `### Date: ${r.date}
- **Active Virtues Honored:** ${Object.keys(r.virtues || {}).filter(k => r.virtues[k]).join(', ') || 'General review'}
- **Evening Reflection:** "${r.eveningReflection || 'Daily check-in completed.'}"`
        )
        .join('\n\n')
}

---
*Generated offline by SelfCare Hero OS Character Ledger.*
`;
    return { fileName: 'Benjamin_Franklin_Virtue_Ledger.md', content, mimeType: 'text/markdown' };
  }

  if (resourceId === 'atomic-habit-stacking-cheatsheet') {
    const habits = state.nodes.filter(n => n.nature === 'habit' && !n.isArchived);

    const content = `# ⚡ Atomic Habit Stacking & Friction Anchor Guide
Generated on: ${dateStr}
Active Tracked Habits: ${habits.length}

---

## 1. The Neurobiology of Habit Stacking
Habit stacking leverages established synaptic connections in your basal ganglia. By anchoring a new behavior directly to an existing automatic behavior, you bypass willpower depletion.

### The Universal Formula:
> **"After [CURRENT ANCHOR / TIME BLOCK], I will [NEW HABIT] for [DURATION / REPS]."**

---

## 2. Your Active Habit Stack Roster
${
  habits.length === 0
    ? '*No habits found. Create your first habit in the Mind Map / Growth hub!*'
    : habits
        .map(
          h => `### ${h.e} ${h.n} (Importance: ${h.importance.toUpperCase()})
- **Anchor Formula:** ${h.ifThenAnchor || `After my morning anchor, I will complete ${h.n}.`}
- **Mastery Level:** ${h.masteryLevel || 0}/10
- **Why It Matters:** ${h.whyLearn || 'Personal flourishing and character development.'}
- **Life Benefits:** ${h.lifeBenefits || 'Enhanced cognitive clarity and daily consistency.'}`
        )
        .join('\n\n')
}

---

## 3. The 30-Second Distraction Friction Protocol (Urge Surfer)
When you feel the impulse to break focus or engage in a low-value habit:
1. **Notice the Somatic Cue:** Locate where tension lives (chest, throat, jaw, stomach).
2. **Step Off the Hamster Wheel:** Do not suppress the urge. Acknowledge it: *"I notice a desire for dopamine."*
3. **Surf the Wave (4-4-4-4 Box Breathing):** Inhale 4s, Hold 4s, Exhale 4s, Hold 4s.
4. **Choose Consciously:** After 30 seconds of physiological grounding, make an intentional choice.

---
*Generated offline by SelfCare Hero OS Distraction Friction Engine.*
`;
    return { fileName: 'Atomic_Habit_Stacking_Guide.md', content, mimeType: 'text/markdown' };
  }

  if (resourceId === 'daily-hourly-timeblock-planner') {
    const content = `# ⏱️ SelfCare Hero OS: Daily Hourly Time Block Sheet
Date: ${dateStr}

---

## Daily Rhythm & Hourly Slots (6:00 AM – 11:00 PM)

| Time Slot | Energy Level | Intended Focus Block | Auto-Buffer (15m) | Completed |
| :--- | :--- | :--- | :--- | :---: |
| **06:00 AM** | 🌅 Morning Rise | Morning Routine, Hydration, Sunlight | [ ] Break | [ ] |
| **07:00 AM** | ⚡ High Energy | Movement / Calisthenics / Cold Shower | [ ] Active Rest | [ ] |
| **08:00 AM** | ⚡ High Energy | Nutritious Fuel & Strategic Daily Planning | [ ] Buffer | [ ] |
| **09:00 AM** | 🔥 Peak Focus | **Deep Work Block 1** (Core Objective) | [ ] Walk / Stretch | [ ] |
| **10:00 AM** | 🔥 Peak Focus | **Deep Work Block 2** (Creation / Coding) | [ ] Eye Rest | [ ] |
| **11:00 AM** | 💡 Steady Focus | Active Learning & Problem Solving | [ ] Hydration | [ ] |
| **12:00 PM** | 🌿 Midday Reset | Balanced Lunch & Mindful Walk | [ ] Digestion | [ ] |
| **01:00 PM** | 🧘 Low Energy | Light Admin, Communications, Micro-Tasks | [ ] Breathing | [ ] |
| **02:00 PM** | ⚡ Second Wind | Secondary Focus Sprint | [ ] Mobility | [ ] |
| **03:00 PM** | 💡 Steady Focus | Collaborative Sync / Review / Research | [ ] Buffer | [ ] |
| **04:00 PM** | 🌿 Wind Down | Wrap Up Working Objectives & Brain Dump | [ ] Tidy Space | [ ] |
| **05:00 PM** | 🏃 Physical | Evening Calisthenics / Movement / Outdoor | [ ] Cool Down | [ ] |
| **06:00 PM** | 🍽️ Nourishment | Dinner with Family / Friends | [ ] Relax | [ ] |
| **07:00 PM** | 📚 Enrichment | Reading / Masterclass / Skill Exploration | [ ] Tea | [ ] |
| **08:00 PM** | 🌙 Diminishing | Screen Curfew & Evening Walk | [ ] Candlelight | [ ] |
| **09:00 PM** | 📜 Reflection | Benjamin Franklin 13-Virtues Evening Review | [ ] Journal | [ ] |
| **10:00 PM** | 🛌 Sleep Prep | Bedroom Cool & Dark, Complete Digital Silence | [ ] Breathing | [ ] |
| **11:00 PM** | 💤 Deep Recovery | Rapid Eye Movement & Slow Wave Sleep | [ ] Sleep | [ ] |

---
*Generated offline by SelfCare Hero OS Time Blocking Engine.*
`;
    return { fileName: 'Daily_Hourly_Timeline_Planner.md', content, mimeType: 'text/markdown' };
  }

  // Fallback: Export Copilot Session
  const chat = state.aiChatHistory || [];
  const content = `# 🤖 SelfCare Hero OS: On-Device Copilot Session Transcript
Exported on: ${new Date().toLocaleString()}
Total Messages: ${chat.length}

---

${
  chat.length === 0
    ? '*No copilot messages in current session.*'
    : chat
        .map(m => {
          const sender = m.isUser ? '👤 User' : '🤖 On-Device Copilot';
          const time = new Date(m.timestamp).toLocaleTimeString();
          const tools =
            m.toolItems && m.toolItems.length > 0
              ? `\n> **Offline Tools Executed:** ${m.toolItems.map(t => `${t.emoji} ${t.label}`).join(', ')}`
              : '';
          return `### ${sender} (${time})
${m.text}${tools}
`;
        })
        .join('\n---\n\n')
}

---
*Exported offline from SelfCare Hero OS.*
`;
  return { fileName: `Copilot_Session_${dateStr}.md`, content, mimeType: 'text/markdown' };
}

/**
 * Downloads a suggested resource by ID.
 */
export function downloadSuggestedResource(resourceId: string, state: AppState) {
  const { fileName, content, mimeType } = generateSuggestedResourceContent(resourceId, state);
  triggerFileDownload(content, fileName, mimeType);
}

/**
 * Exports copilot conversation history in Markdown or JSON.
 */
export function exportCopilotSession(
  chatHistory: AiChatMessage[] = [],
  format: 'markdown' | 'json' = 'markdown'
) {
  const dateStr = getTodayStr();

  if (format === 'json') {
    const jsonStr = JSON.stringify(
      {
        exportedAt: new Date().toISOString(),
        messageCount: chatHistory.length,
        messages: chatHistory
      },
      null,
      2
    );
    triggerFileDownload(jsonStr, `copilot_session_${dateStr}.json`, 'application/json');
    return;
  }

  const mdLines = [
    `# 🤖 SelfCare Hero OS: AI Copilot Session Transcript`,
    `Generated: ${new Date().toLocaleString()}`,
    `Total Messages: ${chatHistory.length}`,
    `---`,
    ``
  ];

  chatHistory.forEach(m => {
    const sender = m.isUser ? '👤 User' : '🤖 Copilot (Offline)';
    const time = new Date(m.timestamp).toLocaleTimeString();
    mdLines.push(`### ${sender} [${time}]`);
    mdLines.push(m.text);
    if (m.toolItems && m.toolItems.length > 0) {
      mdLines.push(`\n**Executed Tools:** ${m.toolItems.map(t => `${t.emoji} ${t.label}`).join(', ')}`);
    }
    mdLines.push(``);
    mdLines.push(`---`);
    mdLines.push(``);
  });

  triggerFileDownload(mdLines.join('\n'), `copilot_session_${dateStr}.md`, 'text/markdown');
}

