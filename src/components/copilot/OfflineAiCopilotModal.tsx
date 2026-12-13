import React, { useState, useEffect, useRef } from 'react';
import { useApp } from '../../context/AppContext';
import {
  X,
  Send,
  Cpu,
  ShieldCheck,
  Clock,
  Dumbbell,
  Inbox,
  Shield,
  Layers,
  CheckCircle2,
  Trash2,
  Bot,
  Download,
  ExternalLink,
  Check,
  FileText,
  Share2,
  Database,
  Award,
  User,
  Target,
  Cloud
} from 'lucide-react';
import {
  checkHardwareCapability,
  HardwareCapabilityInfo,
  parseAndDispatchCopilotPrompt,
  getAvailableAiModels,
  getSmartModelRecommendation,
  AI_SUGGESTED_RESOURCES,
  downloadSuggestedResource,
  exportCopilotSession
} from '../../utils/copilotEngine';
import { soundManager } from '../../utils/soundHaptics';
import { AiChatMessage, AiModelOption, AiSuggestedDownloadResource } from '../../types';
import { CloudAiHubPanel } from './CloudAiHubPanel';

interface OfflineAiCopilotModalProps {
  isOpen: boolean;
  onClose: () => void;
}

type HubMode = 'local' | 'cloud';
type ModalTab = 'chat' | 'models' | 'downloads';

export const OfflineAiCopilotModal: React.FC<OfflineAiCopilotModalProps> = ({
  isOpen,
  onClose
}) => {
  const { state, setState, awardXp, awardCoins, showToast, setActiveTab } = useApp();

  const [hubMode, setHubMode] = useState<HubMode>('local');
  const [activeTabMode, setActiveTabMode] = useState<ModalTab>('chat');
  const [inputPrompt, setInputPrompt] = useState<string>('');
  const [hardwareInfo, setHardwareInfo] = useState<HardwareCapabilityInfo | null>(null);
  const [isProcessing, setIsProcessing] = useState<boolean>(false);
  const [confirmClearHistory, setConfirmClearHistory] = useState<boolean>(false);

  const messagesEndRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (isOpen) {
      const hw = checkHardwareCapability();
      setHardwareInfo(hw);
    }
  }, [isOpen]);

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  useEffect(() => {
    if (isOpen && hubMode === 'local' && activeTabMode === 'chat') {
      scrollToBottom();
    }
  }, [state.aiChatHistory, isOpen, hubMode, activeTabMode]);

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

    setState(prev => ({
      ...prev,
      aiChatHistory: [...(prev.aiChatHistory || []), userMessage]
    }));
    setInputPrompt('');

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

  const handleClearHistory = () => {
    if (!confirmClearHistory) {
      setConfirmClearHistory(true);
      return;
    }
    setState(prev => ({ ...prev, aiChatHistory: [] }));
    setConfirmClearHistory(false);
    soundManager.playChime('click');
    showToast('Command transcript cleared');
  };

  const handleSelectModel = (model: AiModelOption) => {
    if (model.id !== 'heuristic-vector') {
      showToast('External neural weights are not bundled in this offline build. View specs on Hugging Face or keep using the Built-in Instant Engine.');
      return;
    }
    if (model.id === selectedModelId) return;
    setState(prev => ({ ...prev, selectedAiModelId: model.id }));
    soundManager.playChime('success');
    showToast(`Active engine set to: ${model.name}`);
  };

  const handleDownloadResource = (res: AiSuggestedDownloadResource) => {
    soundManager.playChime('success');
    downloadSuggestedResource(res.id, state);
    showToast(`Downloaded ${res.fileName}`);
    awardXp(10, `Downloaded ${res.title}`);
  };

  const handleExportChat = (format: 'markdown' | 'json') => {
    soundManager.playChime('success');
    exportCopilotSession(state.aiChatHistory || [], format);
    showToast(`Exported transcript as ${format.toUpperCase()}`);
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="offline-copilot-title"
      className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-black/80"
    >
      <div className="relative w-full max-w-2xl h-[92vh] max-h-[820px] flex flex-col rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] text-[var(--text)] overflow-hidden">
        {/* 1. Header */}
        <div className="p-4 border-b border-[var(--line)] bg-[var(--surface)]">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-3 min-w-0">
              <div className="w-10 h-10 rounded-2xl bg-[var(--surface-sunken)] border border-[var(--primary)] text-[var(--primary)] flex items-center justify-center shrink-0">
                {hubMode === 'cloud' ? <Cloud className="w-5 h-5" /> : <Bot className="w-5 h-5" />}
              </div>
              <div className="min-w-0">
                <div className="flex items-center gap-2 flex-wrap">
                  <h2 id="offline-copilot-title" className="text-base font-semibold tracking-tight text-[var(--text)]">
                    {hubMode === 'cloud' ? 'Cloud AI Hub' : 'Local Command Helper'}
                  </h2>
                  <span className="text-[11px] font-medium text-[var(--text-2)]">
                    {hubMode === 'cloud' ? 'Server Gateway · Approval Gated' : 'Offline · On-Device'}
                  </span>
                </div>
                <div className="flex items-center gap-2 text-[11px] text-[var(--text-2)] mt-0.5">
                  <span className="truncate max-w-[260px] font-medium text-[var(--text)]">
                    {hubMode === 'cloud'
                      ? 'Pre-flight redaction diff & structured proposals'
                      : `${activeModel.family} (${activeModel.quantization}) · Local Execution`}
                  </span>
                </div>
              </div>
            </div>

            <button
              type="button"
              onClick={onClose}
              aria-label="Close modal"
              className="min-w-[44px] min-h-[44px] rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)] flex items-center justify-center transition-colors shrink-0"
            >
              <X className="w-4 h-4" />
            </button>
          </div>

          {/* Primary Mode Switcher: Local Command Helper vs Cloud AI Hub */}
          <div className="grid grid-cols-2 gap-1.5 mt-3 pt-2.5 border-t border-[var(--line)]">
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setHubMode('local');
              }}
              aria-pressed={hubMode === 'local'}
              className={`min-h-[44px] px-3 rounded-xl text-xs font-semibold transition-colors flex items-center justify-center gap-1.5 border ${
                hubMode === 'local'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                  : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <Bot className="w-3.5 h-3.5" />
              <span>Local Command Helper</span>
            </button>
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setHubMode('cloud');
              }}
              aria-pressed={hubMode === 'cloud'}
              className={`min-h-[44px] px-3 rounded-xl text-xs font-semibold transition-colors flex items-center justify-center gap-1.5 border ${
                hubMode === 'cloud'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                  : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <Cloud className="w-3.5 h-3.5" />
              <span>Cloud AI Hub</span>
            </button>
          </div>

          {/* Sub-Navigation Tabs (Local Command Helper) */}
          {hubMode === 'local' && (
          <div className="flex items-center gap-1.5 mt-2 pt-2 border-t border-[var(--line)] overflow-x-auto">
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTabMode('chat');
              }}
              className={`flex-1 min-h-[44px] px-3 rounded-xl text-xs font-semibold transition-colors flex items-center justify-center gap-1.5 whitespace-nowrap border ${
                activeTabMode === 'chat'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                  : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <Bot className="w-3.5 h-3.5" />
              <span>Command Chat</span>
              {(state.aiChatHistory?.length || 0) > 0 && (
                <span className="px-1.5 py-0.5 rounded-md bg-[var(--surface)] text-[var(--text)] text-[10px] tabular-nums">
                  {state.aiChatHistory.length}
                </span>
              )}
            </button>

            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTabMode('models');
              }}
              className={`flex-1 min-h-[44px] px-3 rounded-xl text-xs font-semibold transition-colors flex items-center justify-center gap-1.5 whitespace-nowrap border ${
                activeTabMode === 'models'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                  : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <Cpu className="w-3.5 h-3.5" />
              <span>Engine &amp; Specs</span>
            </button>

            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setActiveTabMode('downloads');
              }}
              className={`flex-1 min-h-[44px] px-3 rounded-xl text-xs font-semibold transition-colors flex items-center justify-center gap-1.5 whitespace-nowrap border ${
                activeTabMode === 'downloads'
                  ? 'bg-[var(--primary)] text-[var(--on-primary)] border-[var(--primary)]'
                  : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-2)] hover:text-[var(--text)]'
              }`}
            >
              <Download className="w-3.5 h-3.5" />
              <span>Exports &amp; Guides</span>
            </button>
          </div>
          )}
        </div>

        {/* Cloud AI Hub View */}
        {hubMode === 'cloud' && (
          <CloudAiHubPanel onSwitchToOfflineHelper={() => setHubMode('local')} />
        )}

        {/* 2. TAB CONTENT: MODELS & SPECS */}
        {hubMode === 'local' && activeTabMode === 'models' && (
          <div className="flex-1 overflow-y-auto p-4 space-y-4">
            {smartRecommendation && (
              <div className="p-3.5 rounded-2xl bg-[var(--surface-sunken)] border border-[var(--primary)]">
                <div className="flex items-start justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Cpu className="w-4 h-4 text-[var(--warn)]" />
                    <span className="text-xs font-semibold uppercase tracking-wider text-[var(--ok)]">
                      Device Hardware Profile
                    </span>
                  </div>
                  <span className="text-[10px] px-2 py-0.5 rounded-lg bg-[var(--surface-raised)] text-[var(--warn)] font-semibold border border-[var(--warn)]">
                    {smartRecommendation.badge}
                  </span>
                </div>

                <p className="text-xs text-[var(--text)] mt-2 leading-relaxed">
                  {smartRecommendation.rationale}
                </p>

                <div className="flex items-center gap-2 mt-3 pt-2.5 border-t border-[var(--line)] text-[11px] text-[var(--text-2)] flex-wrap tabular-nums">
                  <span>RAM: ~{hardwareInfo?.deviceMemoryGb || 4} GB</span>
                  <span>•</span>
                  <span>CPU: {hardwareInfo?.cpuCores || 4} Cores</span>
                  <span>•</span>
                  <span>WebGPU: {hardwareInfo?.hasWebGPU ? 'Supported' : 'CPU Fallback'}</span>
                </div>
              </div>
            )}

            <div className="space-y-3">
              <div className="flex items-center justify-between">
                <h3 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)]">
                  Built-In Engine &amp; External Reference Specs
                </h3>
                <span className="text-[11px] text-[var(--text-2)] tabular-nums">
                  1 Built-In • {modelsList.length - 1} External
                </span>
              </div>

              {modelsList.map(model => {
                const isBuiltIn = model.id === 'heuristic-vector';
                const isCurrentActive = model.id === selectedModelId || isBuiltIn;

                return (
                  <div
                    key={model.id}
                    className={`p-4 rounded-2xl border transition-colors ${
                      isCurrentActive
                        ? 'border-[var(--primary)] bg-[var(--surface-sunken)]'
                        : 'border-[var(--line)] bg-[var(--surface-raised)]'
                    }`}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div className="min-w-0 flex-1">
                        <div className="flex items-center gap-2 flex-wrap">
                          <h4 className="text-sm font-semibold text-[var(--text)]">
                            {model.name}
                          </h4>
                          {isBuiltIn ? (
                            <span className="px-2 py-0.5 rounded-lg text-[10px] font-semibold uppercase bg-[var(--primary)] text-[var(--on-primary)]">
                              Active Built-In
                            </span>
                          ) : (
                            <span className="px-2 py-0.5 rounded-lg text-[10px] font-semibold uppercase bg-[var(--surface)] text-[var(--warn)] border border-[var(--warn)]">
                              External Spec
                            </span>
                          )}
                          <span className="px-2 py-0.5 rounded text-[10px] font-semibold bg-[var(--surface)] text-[var(--text-2)] border border-[var(--line)]">
                            {model.quantization}
                          </span>
                          <span className="px-2 py-0.5 rounded text-[10px] font-semibold bg-[var(--surface)] text-[var(--text-2)] border border-[var(--line)]">
                            {model.sizeLabel}
                          </span>
                        </div>

                        <p className="text-xs text-[var(--text-2)] mt-1.5 leading-relaxed">
                          {model.description}
                        </p>

                        <div className="flex items-center gap-3 mt-2.5 text-[11px] text-[var(--text-2)] flex-wrap tabular-nums">
                          <span className="text-[var(--ok)] font-semibold flex items-center gap-1">
                            <Target className="w-3.5 h-3.5" />
                            <span>{model.recommendedFor}</span>
                          </span>
                          <span>•</span>
                          <span>Context: {model.contextWindow}</span>
                        </div>
                      </div>
                    </div>

                    <div className="flex items-center justify-between gap-2 mt-3.5 pt-2.5 border-t border-[var(--line)] flex-wrap">
                      <div className="flex items-center gap-3">
                        <a
                          href={model.huggingFaceUrl}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="min-h-[44px] px-2 text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)] flex items-center gap-1"
                        >
                          <span>Hugging Face</span>
                          <ExternalLink className="w-3.5 h-3.5" />
                        </a>
                        {model.weightsUrl && (
                          <a
                            href={model.weightsUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="min-h-[44px] px-2 text-xs font-semibold text-[var(--text-2)] hover:text-[var(--text)] flex items-center gap-1"
                          >
                            <span>Safetensors</span>
                            <ExternalLink className="w-3.5 h-3.5" />
                          </a>
                        )}
                      </div>

                      <div className="flex items-center gap-2">
                        {isBuiltIn ? (
                          <button
                            type="button"
                            onClick={() => handleSelectModel(model)}
                            className="min-h-[44px] px-3.5 rounded-xl bg-[var(--surface)] border border-[var(--ok)] text-xs font-semibold text-[var(--ok)] flex items-center gap-1.5"
                          >
                            <Check className="w-3.5 h-3.5" />
                            <span>Running On-Device</span>
                          </button>
                        ) : (
                          <a
                            href={model.huggingFaceUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="min-h-[44px] px-3.5 rounded-xl bg-[var(--surface)] hover:border-[var(--primary)] border border-[var(--line)] text-[var(--text)] text-xs font-semibold flex items-center gap-1.5 transition-colors"
                          >
                            <ExternalLink className="w-3.5 h-3.5 text-[var(--warn)]" />
                            <span>Inspect External Weights</span>
                          </a>
                        )}
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        )}

        {/* 3. TAB CONTENT: EXPORTS & GUIDES */}
        {hubMode === 'local' && activeTabMode === 'downloads' && (
          <div className="flex-1 overflow-y-auto p-4 space-y-4">
            <div className="p-4 rounded-2xl bg-[var(--surface-sunken)] border border-[var(--line)] space-y-3">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <Share2 className="w-4 h-4 text-[var(--ok)]" />
                  <h3 className="text-xs font-semibold uppercase tracking-wider text-[var(--text)]">
                    Export Active Command Session
                  </h3>
                </div>
                <span className="text-[11px] text-[var(--text-2)] tabular-nums">
                  {state.aiChatHistory?.length || 0} messages
                </span>
              </div>

              <p className="text-xs text-[var(--text-2)] leading-relaxed">
                Download your offline command transcript and execution logs formatted as Markdown or structured JSON.
              </p>

              <div className="flex items-center gap-2 pt-1 flex-wrap">
                <button
                  type="button"
                  onClick={() => handleExportChat('markdown')}
                  className="min-h-[44px] px-4 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1.5 transition-opacity"
                >
                  <FileText className="w-3.5 h-3.5" />
                  <span>Download Session (.md)</span>
                </button>
                <button
                  type="button"
                  onClick={() => handleExportChat('json')}
                  className="min-h-[44px] px-4 rounded-xl bg-[var(--surface-raised)] border border-[var(--line)] text-[var(--text)] hover:border-[var(--primary)] text-xs font-semibold flex items-center gap-1.5 transition-colors"
                >
                  <Database className="w-3.5 h-3.5" />
                  <span>Export JSON (.json)</span>
                </button>
              </div>
            </div>

            <div className="space-y-3">
              <div className="flex items-center justify-between">
                <h3 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)]">
                  Offline Templates &amp; Guides
                </h3>
                <span className="text-[11px] text-[var(--text-2)]">
                  Uses your local records
                </span>
              </div>

              {AI_SUGGESTED_RESOURCES.map(res => (
                <div
                  key={res.id}
                  className="p-4 rounded-2xl bg-[var(--surface-sunken)] border border-[var(--line)] space-y-2.5"
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-2 flex-wrap">
                        <h4 className="text-xs font-semibold text-[var(--text)]">
                          {res.title}
                        </h4>
                        <span className="px-2 py-0.5 rounded text-[10px] font-semibold uppercase bg-[var(--surface-raised)] text-[var(--ok)] border border-[var(--ok)]">
                          {res.category}
                        </span>
                        <span className="px-2 py-0.5 rounded text-[10px] font-semibold bg-[var(--surface-raised)] text-[var(--text-2)] border border-[var(--line)]">
                          {res.format.toUpperCase()}
                        </span>
                      </div>

                      <p className="text-xs text-[var(--text-2)] mt-1 leading-relaxed">
                        {res.description}
                      </p>

                      <div className="flex flex-wrap gap-1.5 mt-2">
                        {res.tags.map(t => (
                          <span
                            key={t}
                            className="px-2 py-0.5 rounded-md bg-[var(--surface-raised)] border border-[var(--line)] text-[10px] text-[var(--text-2)] font-medium"
                          >
                            #{t}
                          </span>
                        ))}
                      </div>
                    </div>

                    <button
                      type="button"
                      onClick={() => handleDownloadResource(res)}
                      className="min-h-[44px] px-3.5 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold flex items-center gap-1.5 shrink-0 transition-opacity"
                    >
                      <Download className="w-3.5 h-3.5" />
                      <span>Download</span>
                    </button>
                  </div>

                  {res.externalGuideUrl && (
                    <div className="pt-2 border-t border-[var(--line)] flex items-center justify-between text-[11px] text-[var(--text-2)]">
                      <span>Source documentation &amp; research</span>
                      <a
                        href={res.externalGuideUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="min-h-[44px] px-2 font-semibold hover:text-[var(--ok)] flex items-center gap-1"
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
        {hubMode === 'local' && activeTabMode === 'chat' && (
          <>
            {/* Quick Tool Launchers */}
            <div className="p-2.5 bg-[var(--surface)] border-b border-[var(--line)] overflow-x-auto">
              <div className="flex items-center gap-2 min-w-max">
                <span className="text-[10px] uppercase font-semibold text-[var(--text-2)] px-1">
                  Offline Tools:
                </span>
                <button
                  type="button"
                  onClick={() => handleQuickTool('block')}
                  className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] font-semibold text-[var(--text)] hover:border-[var(--primary)] flex items-center gap-1.5"
                >
                  <Clock className="w-3.5 h-3.5 text-[var(--warn)]" />
                  <span>Schedule 10 AM</span>
                </button>
                <button
                  type="button"
                  onClick={() => handleQuickTool('workout')}
                  className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] font-semibold text-[var(--text)] hover:border-[var(--primary)] flex items-center gap-1.5"
                >
                  <Dumbbell className="w-3.5 h-3.5 text-[var(--ok)]" />
                  <span>Log Pullups</span>
                </button>
                <button
                  type="button"
                  onClick={() => handleQuickTool('dump')}
                  className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] font-semibold text-[var(--text)] hover:border-[var(--primary)] flex items-center gap-1.5"
                >
                  <Inbox className="w-3.5 h-3.5 text-[var(--cat-mind)]" />
                  <span>Brain Dump</span>
                </button>
                <button
                  type="button"
                  onClick={() => handleQuickTool('breakdown')}
                  className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] font-semibold text-[var(--text)] hover:border-[var(--primary)] flex items-center gap-1.5"
                >
                  <Layers className="w-3.5 h-3.5 text-[var(--ember)]" />
                  <span>Planche Goal</span>
                </button>
                <button
                  type="button"
                  onClick={() => handleQuickTool('reset')}
                  className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] font-semibold text-[var(--text)] hover:border-[var(--primary)] flex items-center gap-1.5"
                >
                  <Shield className="w-3.5 h-3.5 text-[var(--warn)]" />
                  <span>Reset Mode</span>
                </button>
                <button
                  type="button"
                  onClick={() => handleQuickTool('skill')}
                  className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[11px] font-semibold text-[var(--text)] hover:border-[var(--primary)] flex items-center gap-1.5"
                >
                  <Award className="w-3.5 h-3.5 text-[var(--warn)]" />
                  <span>Level Up</span>
                </button>
              </div>
            </div>

            {/* Chat Thread */}
            <div className="flex-1 overflow-y-auto p-4 space-y-4">
              <div className="p-3 rounded-2xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-between gap-3 text-xs flex-wrap">
                <div className="flex items-center gap-2 text-[var(--text-2)]">
                  <ShieldCheck className="w-4 h-4 text-[var(--ok)] shrink-0" />
                  <span>
                    Active Engine: <strong className="text-[var(--text)]">{activeModel.name}</strong> ({activeModel.quantization}). 100% on-device.
                  </span>
                </div>
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() => setActiveTabMode('models')}
                    className="min-h-[44px] px-2 text-xs font-semibold text-[var(--ok)] hover:underline"
                  >
                    Engine Info
                  </button>
                  {(state.aiChatHistory?.length || 0) > 0 &&
                    (confirmClearHistory ? (
                      <div className="flex items-center gap-1.5">
                        <button
                          type="button"
                          onClick={handleClearHistory}
                          className="min-h-[44px] px-3 rounded-xl bg-[var(--danger)] text-[var(--on-primary)] text-xs font-semibold"
                        >
                          Confirm Clear
                        </button>
                        <button
                          type="button"
                          onClick={() => setConfirmClearHistory(false)}
                          className="min-h-[44px] px-3 rounded-xl bg-[var(--surface-raised)] border border-[var(--line)] text-xs font-semibold text-[var(--text-2)]"
                        >
                          Cancel
                        </button>
                      </div>
                    ) : (
                      <button
                        type="button"
                        onClick={handleClearHistory}
                        aria-label="Clear chat history"
                        className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-2)] hover:text-[var(--danger)] flex items-center justify-center"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    ))}
                </div>
              </div>

              {(!state.aiChatHistory || state.aiChatHistory.length === 0) && (
                <div className="py-8 px-4 rounded-2xl bg-[var(--surface-sunken)] border border-[var(--line)] text-center space-y-3">
                  <div className="w-12 h-12 mx-auto rounded-2xl bg-[var(--surface-raised)] border border-[var(--primary)] text-[var(--primary)] flex items-center justify-center">
                    <Bot className="w-6 h-6" />
                  </div>
                  <div>
                    <h3 className="text-sm font-semibold text-[var(--text)]">
                      Local Command Helper Ready
                    </h3>
                    <p className="text-xs text-[var(--text-2)] max-w-sm mx-auto mt-1 leading-relaxed">
                      Enter quick commands or choose a tool chip above to schedule time blocks, log exercises, capture notes, or enable Reset Day.
                    </p>
                  </div>
                </div>
              )}

              {state.aiChatHistory?.map(msg => (
                <div
                  key={msg.id}
                  className={`flex gap-3 ${msg.isUser ? 'flex-row-reverse' : 'flex-row'}`}
                >
                  <div
                    className={`w-9 h-9 rounded-xl flex items-center justify-center shrink-0 ${
                      msg.isUser
                        ? 'bg-[var(--warn)] text-black'
                        : 'bg-[var(--surface-sunken)] text-[var(--ok)] border border-[var(--line)]'
                    }`}
                  >
                    {msg.isUser ? <User className="w-4 h-4" /> : <Bot className="w-4 h-4" />}
                  </div>

                  <div
                    className={`max-w-[82%] p-3.5 rounded-2xl text-xs space-y-2 ${
                      msg.isUser
                        ? 'bg-[var(--warn)] text-black font-semibold'
                        : 'bg-[var(--surface-sunken)] text-[var(--text)] border border-[var(--line)]'
                    }`}
                  >
                    <p className="whitespace-pre-wrap leading-relaxed">{msg.text}</p>

                    {msg.toolItems && msg.toolItems.length > 0 && (
                      <div className="pt-2 border-t border-[var(--line)] space-y-1.5">
                        <span className="text-[10px] uppercase font-mono font-semibold text-[var(--ok)] flex items-center gap-1">
                          <CheckCircle2 className="w-3 h-3" />
                          <span>Executed Local Tool:</span>
                        </span>
                        <div className="flex flex-wrap gap-1.5">
                          {msg.toolItems.map(item => (
                            <div
                              key={item.id}
                              className="px-2.5 py-1 rounded-xl bg-[var(--surface-raised)] border border-[var(--line)] text-[11px] font-semibold text-[var(--text)] flex items-center gap-1.5"
                            >
                              {item.emoji && <span>{item.emoji}</span>}
                              <span>{item.label}</span>
                            </div>
                          ))}
                        </div>
                      </div>
                    )}
                  </div>
                </div>
              ))}

              {isProcessing && (
                <div className="flex gap-3 items-center">
                  <div className="w-9 h-9 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--ok)] flex items-center justify-center shrink-0">
                    <Bot className="w-4 h-4" />
                  </div>
                  <div className="px-4 py-3 rounded-2xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text-2)]">
                    Processing command...
                  </div>
                </div>
              )}

              <div ref={messagesEndRef} />
            </div>

            {/* Input Bar */}
            <div className="p-3 bg-[var(--surface)] border-t border-[var(--line)]">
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
                  placeholder="Schedule block, log reps, capture thought, or toggle reset mode..."
                  className="flex-1 min-h-[44px] px-4 rounded-2xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs text-[var(--text)] placeholder:text-[var(--text-2)] focus:border-[var(--primary)] focus:outline-hidden"
                />
                <button
                  type="submit"
                  disabled={!inputPrompt.trim() || isProcessing}
                  aria-label="Send command"
                  className="min-w-[44px] min-h-[44px] rounded-2xl bg-[var(--primary)] hover:opacity-90 disabled:opacity-40 text-[var(--on-primary)] flex items-center justify-center transition-opacity shrink-0"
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
