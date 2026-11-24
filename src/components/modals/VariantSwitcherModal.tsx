import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { APP_VARIANTS, AppVariantId } from '../../config';
import { X, Layers, Database, ShieldCheck, Download, Upload, CheckCircle2, Sparkles, RefreshCw } from 'lucide-react';
import { storagePersistence } from '../../services/storagePersistence';
import { DateUtils } from '../../utils/dateUtils';

interface VariantSwitcherModalProps {
  isOpen: boolean;
  onClose: () => void;
}

export const VariantSwitcherModal: React.FC<VariantSwitcherModalProps> = ({ isOpen, onClose }) => {
  const { currentVariant, switchVariant, state, showToast, setState } = useApp();
  const [selectedVariant, setSelectedVariant] = useState<AppVariantId>(currentVariant);
  const [isExporting, setIsExporting] = useState(false);
  const [importError, setImportError] = useState<string | null>(null);

  if (!isOpen) return null;

  const handleApplyVariant = async () => {
    if (selectedVariant !== currentVariant) {
      await switchVariant(selectedVariant);
      showToast(`Switched to ${APP_VARIANTS[selectedVariant].appName}`);
    }
    onClose();
  };

  const handleExportBackup = async () => {
    try {
      setIsExporting(true);
      const json = await storagePersistence.exportBackupWithMedia(currentVariant, state);
      const blob = new Blob([json], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `selfcare-hero-${currentVariant}-backup-${DateUtils.todayStr()}.json`;
      a.click();
      URL.revokeObjectURL(url);
      showToast('Hardware backup snapshot exported (with custom media)!');
    } catch (err) {
      showToast('Export failed: ' + String(err));
    } finally {
      setIsExporting(false);
    }
  };

  const handleImportFile = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    const reader = new FileReader();
    reader.onload = async (event) => {
      try {
        const content = event.target?.result as string;
        const restoredState = await storagePersistence.importBackup(currentVariant, content);
        setState(restoredState);
        showToast('Backup restored successfully into both hardware layers!');
        setImportError(null);
        onClose();
      } catch (err: unknown) {
        setImportError(err instanceof Error ? err.message : 'Invalid backup JSON file');
      }
    };
    reader.readAsText(file);
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/75">
      <div className="w-full max-w-lg rounded-2xl bg-[var(--surface-raised)] border border-[var(--line)] p-6 text-[var(--text)] max-h-[90vh] overflow-y-auto">
        {/* Header */}
        <div className="flex items-center justify-between pb-4 border-b border-[var(--line)]">
          <div className="flex items-center gap-2.5">
            <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--ok)]">
              <Layers className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-base font-medium text-[var(--text)]">Multi-Variant &amp; Hardware Storage</h2>
              <p className="text-xs text-[var(--text-2)]">Unified codebase with sandboxed Android package IDs</p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close variant switcher"
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl text-[var(--text-2)] hover:text-[var(--text)] hover:bg-[var(--surface-sunken)]"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Dual-Layer Storage Indicator */}
        <div className="mt-4 p-4 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]">
          <div className="flex items-center justify-between mb-2">
            <span className="text-xs font-medium text-[var(--ok)] flex items-center gap-1.5">
              <Database className="w-4 h-4" />
              <span>Dual-Layer Hardware Persistence</span>
            </span>
            <span className="text-xs font-mono px-2 py-0.5 rounded-lg bg-[var(--surface)] text-[var(--ok)] border border-[var(--line)]">
              Mirrored Active
            </span>
          </div>

          <div className="grid grid-cols-2 gap-2 text-xs">
            <div className="p-2.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-1">
              <div className="flex items-center justify-between">
                <span className="font-medium text-[var(--text)]">Layer 1: IndexedDB</span>
                <CheckCircle2 className="w-3.5 h-3.5 text-[var(--ok)]" />
              </div>
              <span className="text-xs text-[var(--text-2)]">Hardware quota object store</span>
            </div>
            <div className="p-2.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-1">
              <div className="flex items-center justify-between">
                <span className="font-medium text-[var(--text)]">Layer 2: Native Preferences</span>
                <CheckCircle2 className="w-3.5 h-3.5 text-[var(--ok)]" />
              </div>
              <span className="text-xs text-[var(--text-2)]">Auto-healing fallback mirror</span>
            </div>
          </div>
        </div>

        {/* Application Variations */}
        <div className="mt-4">
          <label className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider">
            Select Application Direction
          </label>
          <div className="mt-2 space-y-2.5">
            {(Object.keys(APP_VARIANTS) as AppVariantId[]).map(key => {
              const v = APP_VARIANTS[key];
              const isCurrent = currentVariant === key;
              const isSelected = selectedVariant === key;

              return (
                <button
                  key={key}
                  type="button"
                  onClick={() => setSelectedVariant(key)}
                  aria-pressed={isSelected}
                  className={`w-full text-left p-3.5 rounded-xl border transition-colors ${
                    isSelected
                      ? 'bg-[var(--surface-sunken)] border-[var(--primary)] ring-1 ring-[var(--primary)]'
                      : 'bg-[var(--surface)] border-[var(--line)] hover:border-[var(--line-strong)]'
                  }`}
                >
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="text-sm font-medium text-[var(--text)]">{v.appName}</span>
                        {isCurrent && (
                          <span className="text-xs px-2 py-0.5 rounded-lg bg-[var(--ok)]/15 text-[var(--ok)] font-medium border border-[var(--ok)]/30">
                            Active
                          </span>
                        )}
                      </div>
                      <p className="text-xs text-[var(--ok)] font-medium mt-0.5">{v.tagline}</p>
                      <p className="text-xs text-[var(--text-2)] mt-1">{v.description}</p>
                    </div>
                    <div className="text-right shrink-0">
                      <span className="text-[11px] font-mono px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] text-[var(--text-2)] border border-[var(--line)] block">
                        {v.appId}
                      </span>
                    </div>
                  </div>

                  <div className="mt-2.5 pt-2 border-t border-[var(--line)] flex flex-wrap gap-1.5 text-[11px] text-[var(--text-2)]">
                    {v.enableSomaticBreathing && <span className="px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">Somatic Pacer</span>}
                    {v.enableAntiGoals && <span className="px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">Anti-Goals</span>}
                    {v.enableRoadmap && <span className="px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">Future Roadmap</span>}
                    {v.enableFeynman && <span className="px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">SM-2 Spaced Recall</span>}
                    {v.enableUrgeSurfing && <span className="px-2 py-0.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">Urge Surfing</span>}
                  </div>
                </button>
              );
            })}
          </div>
        </div>

        {/* Backup & Restore Controls */}
        <div className="mt-4 pt-4 border-t border-[var(--line)]">
          <span className="text-xs font-medium text-[var(--text-2)] uppercase tracking-wider block mb-2">
            Hardware Disaster Recovery
          </span>
          <div className="grid grid-cols-2 gap-2">
            <button
              type="button"
              onClick={handleExportBackup}
              disabled={isExporting}
              className="min-h-[44px] flex items-center justify-center gap-1.5 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] transition-colors"
            >
              <Download className="w-3.5 h-3.5 text-[var(--ok)]" />
              <span>Export JSON Backup</span>
            </button>
            <label className="min-h-[44px] flex items-center justify-center gap-1.5 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text)] hover:border-[var(--line-strong)] cursor-pointer transition-colors">
              <Upload className="w-3.5 h-3.5 text-[var(--warn)]" />
              <span>Import Snapshot</span>
              <input type="file" accept=".json" onChange={handleImportFile} className="hidden" />
            </label>
          </div>
          {importError && (
            <p className="text-xs text-[var(--danger)] mt-2">{importError}</p>
          )}
        </div>

        {/* Footer Actions */}
        <div className="mt-5 pt-3 border-t border-[var(--line)] flex justify-end gap-2">
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] px-4 py-2 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)]"
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={handleApplyVariant}
            className="min-h-[44px] px-5 py-2 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium hover:opacity-90"
          >
            Apply Variant
          </button>
        </div>
      </div>
    </div>
  );
};
