import React, { useState, useEffect, useRef } from 'react';
import { useApp } from '../../context/AppContext';
import {
  X,
  Send,
  Sparkles,
  Cpu,
  ShieldCheck,
  RotateCcw,
  Clock,
  Dumbbell,
  Inbox,
  Zap,
  Shield,
  Layers,
  ChevronRight,
  CheckCircle2,
  Trash2,
  Bot,
  Download,
  ExternalLink,
  HardDrive,
  Check,
  FileText,
  Share2,
  Database
} from 'lucide-react';
import {
  checkHardwareCapability,
  HardwareCapabilityInfo,
  parseAndDispatchCopilotPrompt,
  COPILOT_TOOLS,
  getAvailableAiModels,
  getSmartModelRecommendation,
  downloadOrCacheAiModel,
  AI_SUGGESTED_RESOURCES,
  downloadSuggestedResource,
  exportCopilotSession
} from '../../utils/copilotEngine';
import { soundManager } from '../../utils/soundHaptics';
import { AiChatMessage, AiModelOption, AiSuggestedDownloadResource } from '../../types';

interface OfflineAiCopilotModalProps {
  isOpen: boolean;
  onClose: () => void;
}

type ModalTab = 'chat' | 'models' | 'downloads';

export const OfflineAiCopilotModal: React.FC<OfflineAiCopilotModalProps> = ({
  isOpen,
  onClose
}) => {
  const { state, setState, awardXp, awardCoins, showToast, setActiveTab } = useApp();

  const [activeTabMode, setActiveTabMode] = useState<ModalTab>('chat');
  const [inputPrompt, setInputPrompt] = useState<string>('');
  const [hardwareInfo, setHardwareInfo] = useState<HardwareCapabilityInfo | null>(null);
  const [isProcessing, setIsProcessing] = useState<boolean>(false);

  // Model download progress state
  const [downloadingModelId, setDownloadingModelId] = useState<string | null>(null);
  const [downloadProgress, setDownloadProgress] = useState<number>(0);

  const messagesEndRef = useRef<HTMLDivElement>(null);

  // Check hardware capabilities on mount
  useEffect(() => {
    if (isOpen) {
      const hw = checkHardwareCapability();
      setHardwareInfo(hw);
    }
  }, [isOpen]);

  // Auto-scroll chat to bottom
  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  useEffect(() => {
    if (isOpen && activeTabMode === 'chat') {
      scrollToBottom();
    }
  }, [state.aiChatHistory, isOpen, activeTabMode]);

  if (!isOpen) return null;

  const executionContext = {
    state,
    setState,
    awardXp,
    awardCoins,
    showToast,
    setActiveTab
  };

  const selectedModelId = state.selectedAiModelId || 'heuristic-vector';
  const downloadedIds = state.downloadedAiModelIds || ['heuristic-vector'];
  const modelsList = getAvailableAiModels(downloadedIds, selectedModelId);
  const activeModel = modelsList.find(m => m.id === selectedModelId) || modelsList[0];
  const smartRecommendation = hardwareInfo ? getSmartModelRecommendation(hardwareInfo) : null;

  // Dispatch Natural Language Prompt or Tool Request
  const handleSendMessage = (customText?: string) => {
    const textToSend = (customText || inputPrompt).trim();
    if (!textToSend || isProcessing) return;

    soundManager.playChime('click');
    setIsProcessing(true);

    const userMessage: AiChatMessage = {
      id: `msg_user_${Date.now()}`,
      isUser: true,
      text: textToSend,
      timestamp: Date.now()
    };

    // Append user message immediately
    setState(prev => ({
      ...prev,
      aiChatHistory: [...(prev.aiChatHistory || []), userMessage]
    }));
    setInputPrompt('');

    // Process locally with slight artificial typing cadence (150ms) for realism
    setTimeout(() => {
      const { replyText, toolResults } = parseAndDispatchCopilotPrompt(textToSend, executionContext);

      const assistantMessage: AiChatMessage = {
        id: `msg_ai_${Date.now()}`,
        isUser: false,
        text: replyText,
        timestamp: Date.now(),
        toolItems: toolResults.map(r => r.badge)
      };

      setState(prev => ({
        ...prev,
        aiChatHistory: [...(prev.aiChatHistory || []), assistantMessage]
      }));

      setIsProcessing(false);
      soundManager.playChime('click');
    }, 150);
  };

  // Quick Action Tool Dispatchers
  const handleQuickTool = (toolName: string) => {
    soundManager.playChime('click');
    if (toolName === 'block') {
      handleSendMessage('Schedule deep work at 10:00 for 45m');
    } else if (toolName === 'workout') {
      handleSendMessage('Logged 12 pullups at RPE 8');
    } else if (toolName === 'dump') {
      handleSendMessage('Brain dump: Review weekly calisthenics routine');
    } else if (toolName === 'breakdown') {
      handleSendMessage('Break down mastering full planche progression');
    } else if (toolName === 'reset') {
      handleSendMessage('Activate reset day mode');
    } else if (toolName === 'skill') {
      handleSendMessage('Level up learn to level 7');
    }
  };

  // Clear Chat History
  const handleClearHistory = () => {
    if (window.confirm('Clear AI Copilot dialogue history?')) {
      setState(prev => ({ ...prev, aiChatHistory: [] }));
      soundManager.playChime('click');
      showToast('Copilot dialogue cleared');
    }
  };

  // Switch Active Model
  const handleSelectModel = (model: AiModelOption) => {
    if (model.id === selectedModelId) return;
    if (!model.downloaded) {
      handleDownloadModel(model);
      return;
    }
    setState(prev => ({ ...prev, selectedAiModelId: model.id }));
    soundManager.playChime('success');
    showToast(`⚡ Active model switched to: ${model.name}`);
  };

  // Download / Cache Model Weights
  const handleDownloadModel = async (model: AiModelOption) => {
    if (downloadingModelId) return;
    setDownloadingModelId(model.id);
    setDownloadProgress(5);
    soundManager.playChime('click');

    try {
      await downloadOrCacheAiModel(model.id, pct => {
        setDownloadProgress(pct);
      });

      setState(prev => {
        const existing = prev.downloadedAiModelIds || ['heuristic-vector'];
        const nextDownloaded = existing.includes(model.id) ? existing : [...existing, model.id];
        return {
          ...prev,
          downloadedAiModelIds: nextDownloaded,
          selectedAiModelId: model.id
        };
      });

      soundManager.playChime('levelUp');
      showToast(`📦 Downloaded & Cached: ${model.name}!`);
      awardXp(25, `Downloaded ${model.name}`);
    } catch {
      showToast(`⚠️ Could not complete download for ${model.name}`);
    } finally {
      setDownloadingModelId(null);
      setDownloadProgress(0);
    }
  };

  // Download AI Suggested Resource
  const handleDownloadResource = (res: AiSuggestedDownloadResource) => {
    soundManager.playChime('success');
    downloadSuggestedResource(res.id, state);
    showToast(`📥 Downloaded ${res.fileName}`);
    awardXp(10, `Downloaded ${res.title}`);
  };

  // Export Chat
  const handleExportChat = (format: 'markdown' | 'json') => {
    soundManager.playChime('success');
    exportCopilotSession(state.aiChatHistory || [], format);
    showToast(`📥 Exported copilot transcript as ${format.toUpperCase()}`);
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-black/80 backdrop-blur-sm animate-fade-in">
      <div className="relative w-full max-w-2xl h-[92vh] max-h-[820px] flex flex-col rounded-3xl bg-[#161C19] border border-[#384A41] shadow-2xl text-[#F4F7F4] overflow-hidden light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]">
        
        {/* 1. Header with Title & Top Controls */}
        <div className="p-4 border-b border-[#384A41]/70 bg-[#121614] light:bg-white light:border-[#E5E3DA]">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-3">
              <div className="w-10 h-10 rounded-2xl bg-[#3D7D62]/20 border border-[#3D7D62] text-[#3D7D62] flex items-center justify-center text-lg font-black shadow-inner">
                🤖
              </div>
              <div>
                <div className="flex items-center gap-2">
                  <h2 className="text-base font-black tracking-tight text-[#F4F7F4] light:text-[#1C221E]">
                    SelfCare AI Copilot
                  </h2>
                  <span className="px-2 py-0.5 rounded-full text-[10px] font-extrabold uppercase bg-[#3D7D62]/20 text-[#34D399] border border-[#3D7D62]/40">
                    Offline
                  </span>
                </div>
                <div className="flex items-center gap-2 text-[11px] text-[#859A90] light:text-[#5C655E] mt-0.5">
                  <span className="truncate max-w-[220px] font-medium text-[#F4F7F4] light:text-[#1C221E]">
                    {activeModel.family} ({activeModel.quantization})
                  </span>
                  <span>•</span>
                  <span>{hardwareInfo?.engineBadge || '⚡ Local Inference'}</span>
                </div>
              </div>
            </div>

            <div className="flex items-center gap-1.5">
              <button
                onClick={onClose}
                className="p-2 rounded-xl bg-[#242D29] border border-[#384A41] text-[#859A90] hover:text-[#F4F7F4] transition-all light:bg-[#FAF9F5] light:border-[#E5E3DA]"
                title="Close Copilot"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
          </div>

          {/* Sub-Navigation Tabs */}
          <div className="flex items-center gap-1.5 mt-3 pt-2 border-t border-[#384A41]/40">
            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTabMode('chat');
              }}
              className={`flex-1 py-1.5 px-2.5 rounded-xl text-xs font-bold transition-all flex items-center justify-center gap-1.5 ${
                activeTabMode === 'chat'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'bg-[#1B211E] text-[#859A90] hover:text-[#F4F7F4] light:bg-[#FAF9F5] light:border light:border-[#E5E3DA]'
              }`}
            >
              <Bot className="w-3.5 h-3.5" />
              <span>Copilot Chat</span>
              {(state.aiChatHistory?.length || 0) > 0 && (
                <span className="px-1.5 py-0.2 rounded-md bg-black/30 text-[10px]">
                  {state.aiChatHistory.length}
                </span>
              )}
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTabMode('models');
              }}
              className={`flex-1 py-1.5 px-2.5 rounded-xl text-xs font-bold transition-all flex items-center justify-center gap-1.5 ${
                activeTabMode === 'models'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'bg-[#1B211E] text-[#859A90] hover:text-[#F4F7F4] light:bg-[#FAF9F5] light:border light:border-[#E5E3DA]'
              }`}
            >
              <Cpu className="w-3.5 h-3.5" />
              <span>Change & Download AI</span>
            </button>

            <button
              onClick={() => {
                soundManager.playChime('click');
                setActiveTabMode('downloads');
              }}
              className={`flex-1 py-1.5 px-2.5 rounded-xl text-xs font-bold transition-all flex items-center justify-center gap-1.5 ${
                activeTabMode === 'downloads'
                  ? 'bg-[#3D7D62] text-white shadow-xs'
                  : 'bg-[#1B211E] text-[#859A90] hover:text-[#F4F7F4] light:bg-[#FAF9F5] light:border light:border-[#E5E3DA]'
              }`}
            >
              <Download className="w-3.5 h-3.5" />
              <span>AI Downloads & Suggestions</span>
            </button>
          </div>
        </div>

        {/* 2. TAB CONTENT: MODELS & SWITCHER */}
        {activeTabMode === 'models' && (
          <div className="flex-1 overflow-y-auto p-4 space-y-4">
            {/* Hardware Profile & Smart Recommendation */}
            {smartRecommendation && (
              <div className="p-3.5 rounded-2xl bg-gradient-to-br from-[#1E2923] to-[#121614] border border-[#3D7D62]/60 light:from-[#EBF4EE] light:to-[#FAF9F5] light:border-[#3D7D62]/40 shadow-sm">
                <div className="flex items-start justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Sparkles className="w-4 h-4 text-[#E5A93C]" />
                    <span className="text-xs font-black uppercase tracking-wider text-[#34D399]">
                      Smart Device Recommendation
                    </span>
                  </div>
                  <span className="text-[10px] px-2 py-0.5 rounded-full bg-[#E5A93C]/20 text-[#E5A93C] font-extrabold border border-[#E5A93C]/30">
                    {smartRecommendation.badge}
                  </span>
                </div>

                <p className="text-xs text-[#F4F7F4] light:text-[#1C221E] mt-2 leading-relaxed">
                  {smartRecommendation.rationale}
                </p>

                <div className="flex items-center gap-2 mt-3 pt-2.5 border-t border-white/10 text-[11px] text-[#859A90] light:text-[#5C655E] flex-wrap">
                  <span>RAM: ~{hardwareInfo?.deviceMemoryGb || 4} GB</span>
                  <span>•</span>
                  <span>CPU: {hardwareInfo?.cpuCores || 4} Cores</span>
                  <span>•</span>
                  <span>WebGPU: {hardwareInfo?.hasWebGPU ? 'Supported ⚡' : 'Not Detected (CPU SIMD)'}</span>
                </div>
              </div>
            )}

            {/* Model Catalog List */}
            <div className="space-y-3">
              <div className="flex items-center justify-between">
                <h3 className="text-xs font-black uppercase tracking-wider text-[#859A90]">
                  Available On-Device Models
                </h3>
                <span className="text-[11px] text-[#859A90]">
                  {modelsList.filter(m => m.downloaded).length} of {modelsList.length} Ready
                </span>
              </div>

              {modelsList.map(model => {
                const isDownloadingThis = downloadingModelId === model.id;
                const isCurrentActive = model.id === selectedModelId;

                return (
                  <div
                    key={model.id}
                    className={`p-4 rounded-2xl border transition-all ${
                      isCurrentActive
                        ? 'border-[#3D7D62] bg-[#1E2923]/60 shadow-md light:bg-[#EBF4EE] light:border-[#3D7D62]'
                        : 'border-[#384A41] bg-[#1B211E]/50 light:bg-white light:border-[#E5E3DA]'
                    }`}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div className="min-w-0 flex-1">
                        <div className="flex items-center gap-2 flex-wrap">
                          <h4 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E]">
                            {model.name}
                          </h4>
                          {isCurrentActive && (
                            <span className="px-2 py-0.5 rounded-full text-[9px] font-black uppercase bg-[#3D7D62] text-white">
                              Active AI
                            </span>
                          )}
                          <span className="px-1.5 py-0.5 rounded text-[9px] font-bold bg-[#242D29] text-[#859A90] border border-[#384A41] light:bg-[#FAF9F5]">
                            {model.quantization}
                          </span>
                          <span className="px-1.5 py-0.5 rounded text-[9px] font-bold bg-[#242D29] text-[#859A90] border border-[#384A41] light:bg-[#FAF9F5]">
                            {model.sizeLabel}
                          </span>
                        </div>

                        <p className="text-xs text-[#859A90] light:text-[#5C655E] mt-1.5 leading-relaxed">
                          {model.description}
                        </p>

                        <div className="flex items-center gap-3 mt-2.5 text-[11px] text-[#859A90] light:text-[#5C655E] flex-wrap">
                          <span className="text-[#34D399] font-medium">🎯 {model.recommendedFor}</span>
                          <span>•</span>
                          <span>Context: {model.contextWindow}</span>
                        </div>
                      </div>
                    </div>

                    {/* Download Progress Bar if downloading */}
                    {isDownloadingThis && (
                      <div className="mt-3 p-2.5 rounded-xl bg-black/30 border border-[#3D7D62]/40 space-y-1.5">
                        <div className="flex items-center justify-between text-xs font-bold">
                          <span className="text-[#34D399] flex items-center gap-1.5">
                            <span className="w-2 h-2 rounded-full bg-[#34D399] animate-ping" />
                            <span>Downloading & Caching Model Weights...</span>
                          </span>
                          <span className="font-mono text-[#F4F7F4]">{downloadProgress}%</span>
                        </div>
                        <div className="w-full h-2 rounded-full bg-[#242D29] overflow-hidden">
                          <div
                            className="h-full bg-gradient-to-r from-[#3D7D62] to-[#34D399] transition-all duration-200"
                            style={{ width: `${downloadProgress}%` }}
                          />
                        </div>
                      </div>
                    )}

                    {/* Bottom Action Bar */}
                    <div className="flex items-center justify-between gap-2 mt-3.5 pt-2.5 border-t border-[#384A41]/40 flex-wrap">
                      <div className="flex items-center gap-3">
                        <a
                          href={model.huggingFaceUrl}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="text-[11px] font-bold text-[#859A90] hover:text-[#F4F7F4] flex items-center gap-1 light:hover:text-[#1C221E]"
                        >
                          <span>Hugging Face</span>
                          <ExternalLink className="w-3 h-3" />
                        </a>
                        {model.weightsUrl && (
                          <a
                            href={model.weightsUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="text-[11px] font-bold text-[#859A90] hover:text-[#F4F7F4] flex items-center gap-1 light:hover:text-[#1C221E]"
                          >
                            <span>Safetensors</span>
                            <ExternalLink className="w-3 h-3" />
                          </a>
                        )}
                      </div>

                      <div className="flex items-center gap-2">
                        {isCurrentActive ? (
                          <div className="px-3 py-1.5 rounded-xl bg-[#3D7D62]/20 border border-[#3D7D62]/50 text-xs font-black text-[#34D399] flex items-center gap-1.5">
                            <Check className="w-3.5 h-3.5" />
                            <span>Running On-Device</span>
                          </div>
                        ) : model.downloaded ? (
                          <button
                            onClick={() => handleSelectModel(model)}
                            className="px-3.5 py-1.5 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white text-xs font-extrabold flex items-center gap-1.5 shadow-xs active:scale-95 transition-all"
                          >
                            <Zap className="w-3.5 h-3.5" />
                            <span>Switch to Model</span>
                          </button>
                        ) : (
                          <button
                            onClick={() => handleDownloadModel(model)}
                            disabled={downloadingModelId !== null}
                            className="px-3.5 py-1.5 rounded-xl bg-[#E5A93C] hover:bg-[#D4982B] disabled:opacity-50 text-[#121413] text-xs font-black flex items-center gap-1.5 shadow-xs active:scale-95 transition-all"
                          >
                            <Download className="w-3.5 h-3.5" />
                            <span>Download ({model.sizeLabel})</span>
                          </button>
                        )}
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        )}

        {/* 3. TAB CONTENT: AI DOWNLOADS & SUGGESTIONS */}
        {activeTabMode === 'downloads' && (
          <div className="flex-1 overflow-y-auto p-4 space-y-4">
            {/* Dialogue Export Card */}
            <div className="p-4 rounded-2xl bg-[#1B211E] border border-[#384A41] light:bg-white light:border-[#E5E3DA] space-y-3">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <Share2 className="w-4 h-4 text-[#34D399]" />
                  <h3 className="text-xs font-black uppercase tracking-wider text-[#F4F7F4] light:text-[#1C221E]">
                    Export Active Copilot Session
                  </h3>
                </div>
                <span className="text-[11px] text-[#859A90]">
                  {state.aiChatHistory?.length || 0} messages
                </span>
              </div>

              <p className="text-xs text-[#859A90] light:text-[#5C655E] leading-relaxed">
                Download your full offline conversation, tool execution receipts, and action logs formatted into pristine Markdown or structured JSON.
              </p>

              <div className="flex items-center gap-2 pt-1 flex-wrap">
                <button
                  onClick={() => handleExportChat('markdown')}
                  className="px-3.5 py-1.5 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white text-xs font-bold flex items-center gap-1.5 shadow-xs active:scale-95 transition-all"
                >
                  <FileText className="w-3.5 h-3.5" />
                  <span>Download Session (.md)</span>
                </button>
                <button
                  onClick={() => handleExportChat('json')}
                  className="px-3.5 py-1.5 rounded-xl bg-[#242D29] border border-[#384A41] text-[#F4F7F4] hover:border-[#3D7D62] text-xs font-bold flex items-center gap-1.5 active:scale-95 transition-all light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                >
                  <Database className="w-3.5 h-3.5" />
                  <span>Export JSON (.json)</span>
                </button>
              </div>
            </div>

            {/* AI Curated Action Guides List */}
            <div className="space-y-3">
              <div className="flex items-center justify-between">
                <h3 className="text-xs font-black uppercase tracking-wider text-[#859A90]">
                  AI Curated Offline Blueprints & Guides
                </h3>
                <span className="text-[11px] text-[#859A90]">
                  Injected with your live data
                </span>
              </div>

              {AI_SUGGESTED_RESOURCES.map(res => (
                <div
                  key={res.id}
                  className="p-4 rounded-2xl bg-[#1B211E]/60 border border-[#384A41] light:bg-white light:border-[#E5E3DA] space-y-2.5 transition-all"
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-2 flex-wrap">
                        <h4 className="text-xs font-black text-[#F4F7F4] light:text-[#1C221E]">
                          {res.title}
                        </h4>
                        <span className="px-1.5 py-0.5 rounded text-[9px] font-bold uppercase bg-[#3D7D62]/20 text-[#34D399] border border-[#3D7D62]/30">
                          {res.category}
                        </span>
                        <span className="px-1.5 py-0.5 rounded text-[9px] font-bold bg-[#242D29] text-[#859A90] border border-[#384A41] light:bg-[#FAF9F5]">
                          {res.format.toUpperCase()}
                        </span>
                      </div>

                      <p className="text-xs text-[#859A90] light:text-[#5C655E] mt-1 leading-relaxed">
                        {res.description}
                      </p>

                      <div className="flex flex-wrap gap-1.5 mt-2">
                        {res.tags.map(t => (
                          <span
                            key={t}
                            className="px-2 py-0.5 rounded-md bg-[#242D29] text-[10px] text-[#859A90] font-medium light:bg-[#FAF9F5] light:border light:border-[#E5E3DA]"
                          >
                            #{t}
                          </span>
                        ))}
                      </div>
                    </div>

                    <button
                      onClick={() => handleDownloadResource(res)}
                      className="px-3 py-1.5 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white text-xs font-extrabold flex items-center gap-1.5 shadow-xs shrink-0 active:scale-95 transition-all"
                    >
                      <Download className="w-3.5 h-3.5" />
                      <span>Download</span>
                    </button>
                  </div>

                  {res.externalGuideUrl && (
                    <div className="pt-2 border-t border-[#384A41]/40 flex items-center justify-between text-[11px] text-[#859A90]">
                      <span>Source documentation & research</span>
                      <a
                        href={res.externalGuideUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="font-bold hover:text-[#34D399] flex items-center gap-1"
                      >
                        <span>Learn More</span>
                        <ExternalLink className="w-3 h-3" />
                      </a>
                    </div>
                  )}
                </div>
              ))}
            </div>
          </div>
        )}

        {/* 4. TAB CONTENT: CHAT & TOOLS */}
        {activeTabMode === 'chat' && (
          <>
            {/* Quick Tool Launchers Bar */}
            <div className="p-2.5 bg-[#121614] border-b border-[#384A41]/50 overflow-x-auto scrollbar-none light:bg-[#F2EFE9] light:border-[#E5E3DA]">
              <div className="flex items-center gap-2 min-w-max">
                <span className="text-[10px] uppercase font-bold text-[#859A90] px-1">
                  Offline Tools:
                </span>
                <button
                  onClick={() => handleQuickTool('block')}
                  className="px-2.5 py-1 rounded-xl bg-[#242D29] border border-[#384A41] text-[11px] font-bold text-[#F4F7F4] hover:border-[#3D7D62] flex items-center gap-1 light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                >
                  <span>⏱️ Schedule 10 AM</span>
                </button>
                <button
                  onClick={() => handleQuickTool('workout')}
                  className="px-2.5 py-1 rounded-xl bg-[#242D29] border border-[#384A41] text-[11px] font-bold text-[#F4F7F4] hover:border-[#3D7D62] flex items-center gap-1 light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                >
                  <span>💪 Log Pullups</span>
                </button>
                <button
                  onClick={() => handleQuickTool('dump')}
                  className="px-2.5 py-1 rounded-xl bg-[#242D29] border border-[#384A41] text-[11px] font-bold text-[#F4F7F4] hover:border-[#3D7D62] flex items-center gap-1 light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                >
                  <span>📥 Brain Dump</span>
                </button>
                <button
                  onClick={() => handleQuickTool('breakdown')}
                  className="px-2.5 py-1 rounded-xl bg-[#242D29] border border-[#384A41] text-[11px] font-bold text-[#F4F7F4] hover:border-[#3D7D62] flex items-center gap-1 light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                >
                  <span>🧩 Planche Goal</span>
                </button>
                <button
                  onClick={() => handleQuickTool('reset')}
                  className="px-2.5 py-1 rounded-xl bg-[#242D29] border border-[#384A41] text-[11px] font-bold text-[#F4F7F4] hover:border-[#3D7D62] flex items-center gap-1 light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                >
                  <span>🛡️ Reset Mode</span>
                </button>
                <button
                  onClick={() => handleQuickTool('skill')}
                  className="px-2.5 py-1 rounded-xl bg-[#242D29] border border-[#384A41] text-[11px] font-bold text-[#F4F7F4] hover:border-[#3D7D62] flex items-center gap-1 light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                >
                  <span>⭐ Level Up</span>
                </button>
              </div>
            </div>

            {/* Chat Thread Messages */}
            <div className="flex-1 overflow-y-auto p-4 space-y-4">
              {/* Privacy Notice Banner */}
              <div className="p-3 rounded-2xl bg-[#1B211E]/70 border border-[#384A41]/60 flex items-center justify-between gap-3 text-xs light:bg-white light:border-[#E5E3DA]">
                <div className="flex items-center gap-2 text-[#859A90] light:text-[#5C655E]">
                  <ShieldCheck className="w-4 h-4 text-[#34D399] shrink-0" />
                  <span>
                    Current Model: <strong className="text-[#F4F7F4] light:text-[#1C221E]">{activeModel.name}</strong> ({activeModel.quantization}). 100% on-device.
                  </span>
                </div>
                <div className="flex items-center gap-2">
                  <button
                    onClick={() => setActiveTabMode('models')}
                    className="text-[11px] font-bold text-[#34D399] hover:underline"
                  >
                    Change AI
                  </button>
                  {(state.aiChatHistory?.length || 0) > 0 && (
                    <button
                      onClick={handleClearHistory}
                      className="text-[11px] text-[#859A90] hover:text-red-400 flex items-center gap-1"
                      title="Clear chat history"
                    >
                      <Trash2 className="w-3 h-3" />
                    </button>
                  )}
                </div>
              </div>

              {/* Empty State Welcome */}
              {(!state.aiChatHistory || state.aiChatHistory.length === 0) && (
                <div className="py-8 px-4 rounded-3xl bg-[#1B211E]/40 border border-[#384A41]/60 text-center space-y-3 light:bg-white light:border-[#E5E3DA]">
                  <div className="w-12 h-12 mx-auto rounded-2xl bg-[#3D7D62]/20 border border-[#3D7D62] text-[#3D7D62] flex items-center justify-center text-2xl">
                    🤖
                  </div>
                  <div>
                    <h3 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E]">
                      On-Device Copilot Ready
                    </h3>
                    <p className="text-xs text-[#859A90] light:text-[#5C655E] max-w-sm mx-auto mt-1 leading-relaxed">
                      Type instructions naturally or tap the tool chips above. All tools execute immediately on your daily timeline, workout logs, habits, and reset mode.
                    </p>
                  </div>
                </div>
              )}

              {/* Chat Messages */}
              {state.aiChatHistory?.map(msg => (
                <div
                  key={msg.id}
                  className={`flex gap-3 ${msg.isUser ? 'flex-row-reverse' : 'flex-row'}`}
                >
                  {/* Avatar */}
                  <div
                    className={`w-8 h-8 rounded-xl flex items-center justify-center shrink-0 text-sm font-bold ${
                      msg.isUser
                        ? 'bg-[#E5A93C] text-[#121413]'
                        : 'bg-[#3D7D62]/20 text-[#34D399] border border-[#3D7D62]/40'
                    }`}
                  >
                    {msg.isUser ? '👤' : '🤖'}
                  </div>

                  {/* Message Bubble */}
                  <div
                    className={`max-w-[82%] p-3.5 rounded-3xl text-xs space-y-2 shadow-sm ${
                      msg.isUser
                        ? 'bg-[#E5A93C] text-[#121413] rounded-tr-xs font-bold'
                        : 'bg-[#242D29] text-[#F4F7F4] border border-[#384A41]/60 rounded-tl-xs light:bg-[#F7F6F2] light:text-[#1C221E] light:border-[#E5E3DA]'
                    }`}
                  >
                    <p className="whitespace-pre-wrap leading-relaxed">{msg.text}</p>

                    {/* Tool Outcome Badges */}
                    {msg.toolItems && msg.toolItems.length > 0 && (
                      <div className="pt-2 border-t border-white/10 space-y-1.5">
                        <span className="text-[10px] uppercase font-mono font-bold text-[#34D399] flex items-center gap-1">
                          <CheckCircle2 className="w-3 h-3" />
                          <span>Executed Offline Tool:</span>
                        </span>
                        <div className="flex flex-wrap gap-1.5">
                          {msg.toolItems.map(item => (
                            <div
                              key={item.id}
                              className="px-2.5 py-1 rounded-xl bg-black/40 border border-[#3D7D62]/50 text-[11px] font-bold text-[#F4F7F4] flex items-center gap-1.5 shadow-xs"
                            >
                              <span>{item.emoji}</span>
                              <span>{item.label}</span>
                            </div>
                          ))}
                        </div>
                      </div>
                    )}
                  </div>
                </div>
              ))}

              {/* Typing Indicator */}
              {isProcessing && (
                <div className="flex gap-3">
                  <div className="w-8 h-8 rounded-xl bg-[#3D7D62]/20 text-[#34D399] flex items-center justify-center shrink-0 text-sm">
                    🤖
                  </div>
                  <div className="p-3.5 rounded-3xl bg-[#242D29] border border-[#384A41]/60 flex items-center gap-1.5">
                    <span className="w-2 h-2 rounded-full bg-[#34D399] animate-bounce" />
                    <span className="w-2 h-2 rounded-full bg-[#34D399] animate-bounce delay-100" />
                    <span className="w-2 h-2 rounded-full bg-[#34D399] animate-bounce delay-200" />
                  </div>
                </div>
              )}

              <div ref={messagesEndRef} />
            </div>

            {/* Input Bar */}
            <div className="p-3 bg-[#121614] border-t border-[#384A41]/60 light:bg-[#F7F6F2] light:border-[#E5E3DA]">
              <form
                onSubmit={e => {
                  e.preventDefault();
                  handleSendMessage();
                }}
                className="flex items-center gap-2"
              >
                <input
                  type="text"
                  value={inputPrompt}
                  onChange={e => setInputPrompt(e.target.value)}
                  placeholder="Tell copilot to schedule, log sets, dump thoughts, or break down goals..."
                  className="flex-1 px-4 py-2.5 rounded-2xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] placeholder-[#859A90] focus:border-[#3D7D62] focus:outline-hidden light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]"
                />
                <button
                  type="submit"
                  disabled={!inputPrompt.trim() || isProcessing}
                  className="w-10 h-10 rounded-2xl bg-[#3D7D62] hover:bg-[#2D6A4F] disabled:opacity-40 text-white flex items-center justify-center transition-all shadow-md active:scale-95 shrink-0"
                  title="Send to Copilot"
                >
                  <Send className="w-4 h-4" />
                </button>
              </form>
            </div>
          </>
        )}
      </div>
    </div>
  );
};
