import React from 'react';
import { useApp } from '../context/AppContext';
import { CheckCircle2, Heart, Waves, Wind, Timer, X } from 'lucide-react';
import { soundManager } from '../utils/soundHaptics';

interface ActionSheetProps {
  onOpenBreathPacer: () => void;
  onOpenFocusTimer: () => void;
}

export const ActionSheet: React.FC<ActionSheetProps> = ({ onOpenBreathPacer, onOpenFocusTimer }) => {
  const { isActionSheetOpen, setIsActionSheetOpen, setActiveTab, setIsCopilotOpen, setIsExportModalOpen, openQuickAdd } = useApp();

  if (!isActionSheetOpen) return null;

  const handleAction = (action: () => void) => {
    soundManager.playChime('click');
    setIsActionSheetOpen(false);
    action();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/60 backdrop-blur-xs transition-opacity animate-fade-in">
      {/* Backdrop tap to close */}
      <div className="absolute inset-0" onClick={() => setIsActionSheetOpen(false)} />

      {/* Bottom Sheet */}
      <div className="relative z-10 w-full max-w-lg bg-[#1B211E] border-t border-[#384A41] rounded-t-3xl p-5 shadow-2xl light:bg-white light:border-[#E5E3DA] animate-slide-up">
        <div className="flex items-center justify-between pb-3 border-b border-[#384A41]/60 light:border-[#E5E3DA]">
          <div className="flex items-center gap-2">
            <span className="w-2.5 h-2.5 rounded-full bg-[#E5A93C] animate-pulse" />
            <h3 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E] uppercase tracking-wider">
              Quick Action Sheet
            </h3>
          </div>
          <button
            onClick={() => setIsActionSheetOpen(false)}
            className="w-8 h-8 rounded-full bg-[#242D29] border border-[#384A41] text-[#859A90] hover:text-[#F4F7F4] flex items-center justify-center light:bg-[#F7F6F2] light:border-[#E5E3DA] light:text-[#5C655E]"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="grid grid-cols-1 gap-2.5 mt-4">
          {/* Action 00: Universal Quick Add */}
          <button
            onClick={() => handleAction(() => openQuickAdd())}
            className="flex items-center gap-3.5 p-3 rounded-2xl bg-gradient-to-r from-[#2A5643] to-[#1E3A2F] border border-[#34D399] text-left transition-all active:scale-98 shadow-md"
          >
            <div className="w-10 h-10 rounded-xl bg-[#34D399]/20 text-[#34D399] flex items-center justify-center shrink-0">
              <span className="text-xl">⚡</span>
            </div>
            <div>
              <div className="text-xs font-bold text-white flex items-center gap-1.5">
                <span>Universal Quick Add</span>
                <span className="text-[9px] px-1.5 py-0.2 rounded-md bg-[#34D399] text-[#121413] font-bold">New</span>
              </div>
              <div className="text-[11px] text-[#A7F3D0]">Instant capture: Task, Time Block, Goal, Habit or Skill</div>
            </div>
          </button>

          {/* Action 0: On-Device AI Copilot */}
          <button
            onClick={() => handleAction(() => setIsCopilotOpen(true))}
            className="flex items-center gap-3.5 p-3 rounded-2xl bg-gradient-to-r from-[#242D29] to-[#1E2922] border border-[#3D7D62]/60 hover:border-[#34D399] text-left transition-all active:scale-98 light:from-[#E8F3ED] light:to-white light:border-[#3D7D62]/40"
          >
            <div className="w-10 h-10 rounded-xl bg-[#3D7D62]/20 text-[#34D399] flex items-center justify-center shrink-0">
              <span className="text-xl">🤖</span>
            </div>
            <div>
              <div className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-1.5">
                <span>On-Device AI Copilot</span>
                <span className="text-[9px] px-1.5 py-0.2 rounded-md bg-[#3D7D62]/30 text-[#34D399] font-mono">100% Offline</span>
              </div>
              <div className="text-[11px] text-[#859A90] light:text-[#5C655E]">Autonomous offline tool calling (WASM / WebGPU)</div>
            </div>
          </button>

          {/* Action 0b: Downloads & Cloud Hub */}
          <button
            onClick={() => handleAction(() => setIsExportModalOpen(true))}
            className="flex items-center gap-3.5 p-3 rounded-2xl bg-[#242D29] border border-[#384A41] hover:border-[#E5A93C] text-left transition-all active:scale-98 light:bg-[#F7F6F2] light:border-[#E5E3DA]"
          >
            <div className="w-10 h-10 rounded-xl bg-[#E5A93C]/20 text-[#E5A93C] flex items-center justify-center shrink-0">
              <span className="text-xl">📥</span>
            </div>
            <div>
              <div className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-1.5">
                <span>Downloads, AI Models & Blueprints</span>
                <span className="text-[9px] px-1.5 py-0.2 rounded-md bg-[#E5A93C]/20 text-[#E5A93C] font-mono">Export</span>
              </div>
              <div className="text-[11px] text-[#859A90] light:text-[#5C655E]">Download APK, change AI models & export AI suggestions</div>
            </div>
          </button>

          {/* Action 1: Log Workout */}
          <button
            onClick={() => handleAction(() => setActiveTab('body'))}
            className="flex items-center gap-3.5 p-3 rounded-2xl bg-[#242D29] border border-[#384A41] hover:border-[#38BDF8] text-left transition-all active:scale-98 light:bg-[#F7F6F2] light:border-[#E5E3DA]"
          >
            <div className="w-10 h-10 rounded-xl bg-sky-500/20 text-[#38BDF8] flex items-center justify-center shrink-0">
              <span className="text-xl">🏋️</span>
            </div>
            <div>
              <div className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">Log Calisthenics Workout</div>
              <div className="text-[11px] text-[#859A90] light:text-[#5C655E]">Rep/set logger, muscle heatmap & rest timers</div>
            </div>
          </button>

          {/* Action 2: Add Time Block */}
          <button
            onClick={() => handleAction(() => setActiveTab('today'))}
            className="flex items-center gap-3.5 p-3 rounded-2xl bg-[#242D29] border border-[#384A41] hover:border-[#3D7D62] text-left transition-all active:scale-98 light:bg-[#F7F6F2] light:border-[#E5E3DA]"
          >
            <div className="w-10 h-10 rounded-xl bg-[#2D6A4F]/20 text-[#3D7D62] flex items-center justify-center shrink-0">
              <span className="text-xl">⏱️</span>
            </div>
            <div>
              <div className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">Add Energy Time Block</div>
              <div className="text-[11px] text-[#859A90] light:text-[#5C655E]">Hourly blocks, proportional timeline & task engine</div>
            </div>
          </button>

          {/* Action 3: Quick Journal Entry */}
          <button
            onClick={() => handleAction(() => setActiveTab('reflect'))}
            className="flex items-center gap-3.5 p-3 rounded-2xl bg-[#242D29] border border-[#384A41] hover:border-[#E5A93C] text-left transition-all active:scale-98 light:bg-[#F7F6F2] light:border-[#E5E3DA]"
          >
            <div className="w-10 h-10 rounded-xl bg-[#E5A93C]/20 text-[#E5A93C] flex items-center justify-center shrink-0">
              <span className="text-xl">✍️</span>
            </div>
            <div>
              <div className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">Quick Journal & Reflection</div>
              <div className="text-[11px] text-[#859A90] light:text-[#5C655E]">Daily mood check-in & line-height 1.6 journal</div>
            </div>
          </button>

          {/* Action 4: Log Distraction / Friction Gate */}
          <button
            onClick={() => handleAction(() => setActiveTab('urge'))}
            className="flex items-center gap-3.5 p-3 rounded-2xl bg-[#242D29] border border-[#384A41] hover:border-rose-400 text-left transition-all active:scale-98 light:bg-[#F7F6F2] light:border-[#E5E3DA]"
          >
            <div className="w-10 h-10 rounded-xl bg-rose-500/20 text-rose-400 flex items-center justify-center shrink-0">
              <span className="text-xl">🛑</span>
            </div>
            <div>
              <div className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">Log Distraction / Friction Gate</div>
              <div className="text-[11px] text-[#859A90] light:text-[#5C655E]">30-second pause gate & steady urge surfer wave</div>
            </div>
          </button>

          {/* Action 5: Set Multi-Day Alarm */}
          <button
            onClick={() => handleAction(() => setActiveTab('insights'))}
            className="flex items-center gap-3.5 p-3 rounded-2xl bg-[#242D29] border border-[#384A41] hover:border-purple-400 text-left transition-all active:scale-98 light:bg-[#F7F6F2] light:border-[#E5E3DA]"
          >
            <div className="w-10 h-10 rounded-xl bg-purple-500/20 text-purple-400 flex items-center justify-center shrink-0">
              <span className="text-xl">⏰</span>
            </div>
            <div>
              <div className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">Set Multi-Day Alarm Schedule</div>
              <div className="text-[11px] text-[#859A90] light:text-[#5C655E]">Multi-alert times, interval gaps & target deadlines</div>
            </div>
          </button>

          {/* Somatic Box Breathing Option */}
          <button
            onClick={() => handleAction(() => onOpenBreathPacer())}
            className="flex items-center gap-3.5 p-3 rounded-2xl bg-[#242D29] border border-[#384A41] hover:border-teal-400 text-left transition-all active:scale-98 light:bg-[#F7F6F2] light:border-[#E5E3DA]"
          >
            <div className="w-10 h-10 rounded-xl bg-teal-500/20 text-teal-400 flex items-center justify-center shrink-0">
              <Wind className="w-5 h-5" />
            </div>
            <div>
              <div className="text-xs font-bold text-[#F4F7F4] light:text-[#1C221E]">Somatic Box Breathing</div>
              <div className="text-[11px] text-[#859A90] light:text-[#5C655E]">Visual 4-4-4-4 autonomic vagal calming</div>
            </div>
          </button>
        </div>
      </div>
    </div>
  );
};
