import React from 'react';
import { AlertTriangle, CheckCircle2, Info, Loader2, Search, X } from 'lucide-react';

export type CairnButtonVariant = 'primary' | 'secondary' | 'tertiary' | 'destructive';

export interface CairnButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: CairnButtonVariant;
  loading?: boolean;
  fullWidth?: boolean;
}

export function CairnButton({
  variant = 'primary',
  loading = false,
  fullWidth = false,
  disabled,
  className = '',
  children,
  ...props
}: CairnButtonProps) {
  const variantClasses: Record<CairnButtonVariant, string> = {
    primary: 'bg-[var(--primary)] text-[var(--on-primary)] hover:opacity-90',
    secondary:
      'border border-[var(--line-strong)] bg-[var(--surface-sunken)] text-[var(--text)] hover:border-[var(--focus)]',
    tertiary: 'bg-transparent text-[var(--ember-text)] hover:bg-[var(--ember-soft)]',
    destructive:
      'border border-[var(--danger)]/45 bg-[var(--danger-soft)] text-[var(--danger)] hover:bg-[var(--danger)] hover:text-[var(--on-primary)]',
  };

  return (
    <button
      type={props.type ?? 'button'}
      disabled={disabled || loading}
      aria-busy={loading || undefined}
      className={`inline-flex min-h-[48px] items-center justify-center gap-2 rounded-[var(--radius-ctrl)] px-3.5 text-sm font-semibold transition-colors disabled:cursor-not-allowed disabled:opacity-60 ${
        fullWidth ? 'w-full' : ''
      } ${variantClasses[variant]} ${className}`}
      {...props}
    >
      {loading && <Loader2 className="h-4 w-4 animate-spin" aria-hidden="true" />}
      {children}
    </button>
  );
}

export interface CairnFieldBaseProps {
  id?: string;
  label: string;
  helperText?: string;
  errorText?: string;
  className?: string;
}

export interface CairnTextFieldProps
  extends CairnFieldBaseProps,
    Omit<React.InputHTMLAttributes<HTMLInputElement>, 'id' | 'className'> {}

export function CairnTextField({
  id,
  label,
  helperText,
  errorText,
  className = '',
  ...props
}: CairnTextFieldProps) {
  const autoId = React.useId();
  const inputId = id ?? autoId;
  const noteId = `${inputId}-note`;
  const hasError = Boolean(errorText);

  return (
    <div className={`space-y-1 ${className}`}>
      <label
        htmlFor={inputId}
        className={`block text-[11px] font-medium ${
          hasError ? 'text-[var(--danger)]' : 'text-[var(--text-2)]'
        }`}
      >
        {label}
      </label>
      <input
        id={inputId}
        aria-invalid={hasError || undefined}
        aria-describedby={errorText || helperText ? noteId : undefined}
        className={`min-h-[48px] w-full rounded-[var(--radius-ctrl)] border px-3 text-sm text-[var(--text)] transition-colors ${
          hasError
            ? 'border-[var(--danger)] bg-[var(--danger-soft)]/35'
            : 'border-[var(--line-strong)] bg-[var(--surface-sunken)] focus:border-[var(--focus)] focus:bg-[var(--surface)]'
        }`}
        {...props}
      />
      {(errorText || helperText) && (
        <p
          id={noteId}
          className={`text-xs ${hasError ? 'text-[var(--danger)]' : 'text-[var(--text-2)]'}`}
        >
          {errorText ?? helperText}
        </p>
      )}
    </div>
  );
}

export interface CairnTextAreaProps
  extends CairnFieldBaseProps,
    Omit<React.TextareaHTMLAttributes<HTMLTextAreaElement>, 'id' | 'className'> {}

export function CairnTextArea({
  id,
  label,
  helperText,
  errorText,
  rows = 3,
  className = '',
  ...props
}: CairnTextAreaProps) {
  const autoId = React.useId();
  const inputId = id ?? autoId;
  const noteId = `${inputId}-note`;
  const hasError = Boolean(errorText);

  return (
    <div className={`space-y-1 ${className}`}>
      <label
        htmlFor={inputId}
        className={`block text-[11px] font-medium ${
          hasError ? 'text-[var(--danger)]' : 'text-[var(--text-2)]'
        }`}
      >
        {label}
      </label>
      <textarea
        id={inputId}
        rows={rows}
        aria-invalid={hasError || undefined}
        aria-describedby={errorText || helperText ? noteId : undefined}
        className={`min-h-[72px] w-full resize-y rounded-[var(--radius-ctrl)] border px-3 py-2 text-sm leading-relaxed text-[var(--text)] transition-colors ${
          hasError
            ? 'border-[var(--danger)] bg-[var(--danger-soft)]/35'
            : 'border-[var(--line-strong)] bg-[var(--surface-sunken)] focus:border-[var(--focus)] focus:bg-[var(--surface)]'
        }`}
        {...props}
      />
      {(errorText || helperText) && (
        <p
          id={noteId}
          className={`text-xs ${hasError ? 'text-[var(--danger)]' : 'text-[var(--text-2)]'}`}
        >
          {errorText ?? helperText}
        </p>
      )}
    </div>
  );
}

export interface CairnSearchFieldProps {
  value: string;
  onChange: (value: string) => void;
  placeholder?: string;
  ariaLabel?: string;
  className?: string;
}

export function CairnSearchField({
  value,
  onChange,
  placeholder = 'Search…',
  ariaLabel = 'Search',
  className = '',
}: CairnSearchFieldProps) {
  return (
    <div className={`relative flex items-center ${className}`}>
      <Search className="pointer-events-none absolute left-3 h-4 w-4 text-[var(--text-2)]" aria-hidden="true" />
      <input
        type="search"
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder={placeholder}
        aria-label={ariaLabel}
        className="min-h-[48px] w-full rounded-[var(--radius-ctrl)] border border-[var(--line)] bg-[var(--surface-sunken)] pl-9 pr-11 text-sm text-[var(--text)] placeholder:text-[var(--text-3)] focus:border-[var(--focus)] focus:bg-[var(--surface)]"
      />
      {value && (
        <button
          type="button"
          onClick={() => onChange('')}
          aria-label="Clear search"
          className="absolute right-0 flex h-12 w-12 items-center justify-center rounded-[var(--radius-ctrl)] text-[var(--text-2)] hover:text-[var(--text)]"
        >
          <X className="h-4 w-4" aria-hidden="true" />
        </button>
      )}
    </div>
  );
}

export function CairnSectionHeading({
  title,
  subtitle,
  action,
}: {
  title: string;
  subtitle?: string;
  action?: React.ReactNode;
}) {
  return (
    <div className="flex items-start justify-between gap-3">
      <div className="min-w-0">
        <h2 className="font-display text-base font-semibold tracking-tight text-[var(--text)]">
          {title}
        </h2>
        {subtitle && <p className="mt-0.5 text-xs text-[var(--text-2)]">{subtitle}</p>}
      </div>
      {action && <div className="shrink-0">{action}</div>}
    </div>
  );
}

export function CairnMetadataRow({
  label,
  value,
  valueTone = 'default',
  divider = false,
}: {
  label: string;
  value: string;
  valueTone?: 'default' | 'ok' | 'warn' | 'danger' | 'info' | 'ember';
  divider?: boolean;
}) {
  const toneClass: Record<typeof valueTone, string> = {
    default: 'text-[var(--text)]',
    ok: 'text-[var(--ok)]',
    warn: 'text-[var(--warn)]',
    danger: 'text-[var(--danger)]',
    info: 'text-[var(--info)]',
    ember: 'text-[var(--ember-text)]',
  };

  return (
    <div className={divider ? 'border-b border-[var(--line)] pb-2' : ''}>
      <div className="flex items-center justify-between gap-3 py-1">
        <span className="min-w-0 text-xs text-[var(--text-2)]">{label}</span>
        <span className={`font-mono-num shrink-0 text-xs font-medium ${toneClass[valueTone]}`}>
          {value}
        </span>
      </div>
    </div>
  );
}

export type CairnBannerTone = 'info' | 'ok' | 'warn' | 'danger' | 'loading';

export function CairnStatusBanner({
  title,
  message,
  tone,
  action,
}: {
  title: string;
  message: string;
  tone: CairnBannerTone;
  action?: React.ReactNode;
}) {
  const styles: Record<CairnBannerTone, { wrap: string; heading: string; icon: React.ReactNode }> = {
    info: {
      wrap: 'border-[var(--info)]/45 bg-[var(--info-soft)]',
      heading: 'text-[var(--info)]',
      icon: <Info className="mt-0.5 h-4 w-4 shrink-0 text-[var(--info)]" aria-hidden="true" />,
    },
    ok: {
      wrap: 'border-[var(--ok)]/45 bg-[var(--ok-soft)]',
      heading: 'text-[var(--ok)]',
      icon: <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-[var(--ok)]" aria-hidden="true" />,
    },
    warn: {
      wrap: 'border-[var(--warn)]/45 bg-[var(--warn-soft)]',
      heading: 'text-[var(--warn)]',
      icon: <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-[var(--warn)]" aria-hidden="true" />,
    },
    danger: {
      wrap: 'border-[var(--danger)]/50 bg-[var(--danger-soft)]',
      heading: 'text-[var(--danger)]',
      icon: <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-[var(--danger)]" aria-hidden="true" />,
    },
    loading: {
      wrap: 'border-[var(--line-strong)] bg-[var(--surface-sunken)]',
      heading: 'text-[var(--text-2)]',
      icon: <Loader2 className="mt-0.5 h-4 w-4 shrink-0 animate-spin text-[var(--ember)]" aria-hidden="true" />,
    },
  };

  const s = styles[tone];
  return (
    <div
      role={tone === 'danger' ? 'alert' : 'status'}
      className={`rounded-[var(--radius-ctrl)] border px-3 py-2.5 ${s.wrap}`}
    >
      <div className="flex items-start gap-2.5">
        {s.icon}
        <div className="min-w-0 flex-1 space-y-0.5">
          <div className={`text-xs font-semibold ${s.heading}`}>{title}</div>
          <p className="text-xs text-[var(--text)]">{message}</p>
          {action && <div className="pt-2">{action}</div>}
        </div>
      </div>
    </div>
  );
}

export function CairnEmptyState({
  title,
  message,
  action,
}: {
  title: string;
  message: string;
  action?: React.ReactNode;
}) {
  return (
    <div className="rounded-[var(--radius-card)] border border-[var(--line)] bg-[var(--surface-sunken)]/70 px-5 py-6 text-center">
      <h3 className="font-display text-sm font-semibold text-[var(--text)]">{title}</h3>
      <p className="mx-auto mt-1 max-w-sm text-xs text-[var(--text-2)]">{message}</p>
      {action && <div className="mt-3 flex justify-center">{action}</div>}
    </div>
  );
}

export function CairnActionPanel({
  contextText,
  primaryLabel,
  onPrimaryClick,
  secondaryLabel,
  onSecondaryClick,
  primaryLoading = false,
}: {
  contextText?: string;
  primaryLabel: string;
  onPrimaryClick: () => void;
  secondaryLabel?: string;
  onSecondaryClick?: () => void;
  primaryLoading?: boolean;
}) {
  return (
    <div className="space-y-2 rounded-[var(--radius-card)] border border-[var(--line-strong)] bg-[var(--surface-raised)] p-3.5">
      {contextText && <p className="text-xs text-[var(--text-2)]">{contextText}</p>}
      <div className="flex items-center gap-2">
        {secondaryLabel && onSecondaryClick && (
          <CairnButton variant="secondary" fullWidth onClick={onSecondaryClick}>
            {secondaryLabel}
          </CairnButton>
        )}
        <CairnButton variant="primary" fullWidth loading={primaryLoading} onClick={onPrimaryClick}>
          {primaryLabel}
        </CairnButton>
      </div>
    </div>
  );
}
