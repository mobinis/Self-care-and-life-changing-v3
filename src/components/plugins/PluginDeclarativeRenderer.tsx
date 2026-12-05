import React, { useEffect, useState } from 'react';
import { ArrowRight, Check, Info, List, Send, X } from 'lucide-react';
import type { PluginNodeDef, PluginRenderResult } from '../../plugins/pluginSchema';

interface PluginDeclarativeRendererProps {
  pluginId: string;
  renderResult: PluginRenderResult;
  onExecuteAction: (nodeId: string, inputs: Record<string, string>, cancelled?: boolean) => void;
  compact?: boolean;
}

export const PluginDeclarativeRenderer: React.FC<PluginDeclarativeRendererProps> = ({
  pluginId,
  renderResult,
  onExecuteAction,
  compact = false,
}) => {
  const [formValues, setFormValues] = useState<Record<string, string>>(() => ({
    ...renderResult.resolvedVariables,
  }));

  useEffect(() => {
    setFormValues((prev) => ({
      ...renderResult.resolvedVariables,
      ...prev,
    }));
  }, [pluginId, renderResult.resolvedVariables]);

  if (!renderResult.ok) {
    return (
      <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--danger)]/50 text-xs text-[var(--danger)]">
        {renderResult.errorMessage || 'Plugin render failed validation bounds.'}
      </div>
    );
  }

  return (
    <div className="flex flex-col gap-2.5">
      {renderResult.visibleNodes.map(({ node, resolvedTitle, resolvedBody }) => (
        <PluginNodeCard
          key={node.nodeId}
          node={node}
          resolvedTitle={resolvedTitle}
          resolvedBody={resolvedBody}
          formValues={formValues}
          listItems={node.listVariable ? renderResult.listItems[node.listVariable] || [] : []}
          onFieldChange={(key, val) => setFormValues((prev) => ({ ...prev, [key]: val }))}
          onExecute={(cancelled) => onExecuteAction(node.nodeId, formValues, cancelled)}
          compact={compact}
        />
      ))}
    </div>
  );
};

interface PluginNodeCardProps {
  node: PluginNodeDef;
  resolvedTitle: string;
  resolvedBody: string;
  formValues: Record<string, string>;
  listItems: string[];
  onFieldChange: (key: string, val: string) => void;
  onExecute: (cancelled?: boolean) => void;
  compact: boolean;
}

const PluginNodeCard: React.FC<PluginNodeCardProps> = ({
  node,
  resolvedTitle,
  resolvedBody,
  formValues,
  listItems,
  onFieldChange,
  onExecute,
  compact,
}) => {
  const type = node.type;

  return (
    <div className="p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] flex flex-col gap-2">
      <div className="flex items-start justify-between gap-2">
        <div className="min-w-0 flex-1">
          <div className="text-xs sm:text-sm font-medium text-[var(--text)]">{resolvedTitle}</div>
          {resolvedBody && (
            <p className="text-xs text-[var(--text-2)] mt-0.5 leading-snug">{resolvedBody}</p>
          )}
        </div>
        {type === 'card' && <Info className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0 mt-0.5" />}
        {type === 'list' && <List className="w-4 h-4 stroke-[1.75] text-[var(--text-2)] shrink-0 mt-0.5" />}
      </div>

      {type === 'form' && Array.isArray(node.fields) && node.fields.length > 0 && (
        <div className="flex flex-col gap-2 pt-1">
          {node.fields.map((field) => {
            const val = formValues[field.targetVariable] ?? '';
            if (field.valueType === 'boolean') {
              const checked = val === 'true';
              return (
                <label
                  key={field.fieldId}
                  className="min-h-[44px] flex items-center justify-between gap-2 px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] cursor-pointer"
                >
                  <span className="text-xs text-[var(--text)]">{field.label}</span>
                  <input
                    type="checkbox"
                    checked={checked}
                    aria-label={field.label}
                    onChange={(e) => onFieldChange(field.targetVariable, e.target.checked ? 'true' : 'false')}
                    className="w-4 h-4 accent-[var(--primary)]"
                  />
                </label>
              );
            }
            return (
              <label key={field.fieldId} className="flex flex-col gap-1 text-left">
                <span className="text-[11px] font-medium text-[var(--text-2)]">{field.label}</span>
                <input
                  type={field.valueType === 'number' || field.valueType === 'duration_minutes' ? 'number' : 'text'}
                  value={val}
                  placeholder={field.placeholder || ''}
                  aria-label={field.label}
                  onChange={(e) => onFieldChange(field.targetVariable, e.target.value)}
                  className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs text-[var(--text)] tabular-nums focus:outline-hidden focus:border-[var(--primary)]"
                />
              </label>
            );
          })}
        </div>
      )}

      {type === 'list' && (
        <div className="flex flex-col gap-1.5 pt-1">
          {listItems.length === 0 ? (
            <div className="text-[11px] text-[var(--text-2)] px-2.5 py-2 rounded-lg bg-[var(--surface)] border border-dashed border-[var(--line)]">
              No saved plugin entries yet.
            </div>
          ) : (
            (compact ? listItems.slice(0, 3) : listItems).map((item, idx) => (
              <div
                key={`${idx}_${item}`}
                className="text-xs text-[var(--text)] px-2.5 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] tabular-nums"
              >
                {item}
              </div>
            ))
          )}
        </div>
      )}

      {(type === 'form' ||
        type === 'state_write' ||
        type === 'variable_set' ||
        type === 'host_action' ||
        type === 'navigate' ||
        type === 'confirmation') && (
        <div className="flex items-center gap-2 pt-1 flex-wrap">
          <button
            type="button"
            onClick={() => onExecute(false)}
            className="min-h-[44px] px-3.5 py-2 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-medium inline-flex items-center gap-1.5 hover:opacity-95 transition-opacity"
          >
            {type === 'navigate' ? (
              <ArrowRight className="w-3.5 h-3.5 stroke-[1.75]" />
            ) : type === 'host_action' ? (
              <Send className="w-3.5 h-3.5 stroke-[1.75]" />
            ) : (
              <Check className="w-3.5 h-3.5 stroke-[1.75]" />
            )}
            <span>{node.actionLabel || 'Run Action'}</span>
          </button>

          {type === 'confirmation' && (
            <button
              type="button"
              onClick={() => onExecute(true)}
              className="min-h-[44px] px-3 py-2 rounded-lg bg-[var(--surface)] border border-[var(--line)] text-xs font-medium text-[var(--text-2)] hover:text-[var(--text)] inline-flex items-center gap-1"
            >
              <X className="w-3.5 h-3.5 stroke-[1.75]" />
              <span>Cancel</span>
            </button>
          )}
        </div>
      )}
    </div>
  );
};
