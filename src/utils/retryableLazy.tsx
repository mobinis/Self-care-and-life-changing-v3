import React from 'react';

// eslint-disable-next-line @typescript-eslint/no-explicit-any
export interface RetryableLazyHandle<T extends React.ComponentType<any> = React.ComponentType<any>> {
  readonly Component: React.LazyExoticComponent<T>;
  readonly attempt: number;
  readonly failed: boolean;
  /** Clears the cached rejected lazy wrapper and forces a fresh dynamic import on next render. */
  retry: () => void;
  /** Returns a fresh component reference if the last import failed or was reset. */
  getComponent: () => React.LazyExoticComponent<T>;
}

const failedRegistry = new Set<RetryableLazyHandle>();

/**
 * Wraps a dynamic import factory so that if loading fails (e.g., transient network drop
 * or stale chunk), calling retry() creates a brand-new React.lazy wrapper instead of
 * re-rendering React's cached rejected promise.
 */
// eslint-disable-next-line @typescript-eslint/no-explicit-any
export function createRetryableLazy<T extends React.ComponentType<any>>(
  importer: () => Promise<{ default: T }>
): RetryableLazyHandle<T> {
  let attempt = 0;
  let failed = false;
  let current: React.LazyExoticComponent<T> | null = null;

  const build = (): React.LazyExoticComponent<T> => {
    const wrappedImporter = () =>
      importer().then(
        (mod) => {
          failed = false;
          failedRegistry.delete(handle as RetryableLazyHandle);
          return mod;
        },
        (err) => {
          failed = true;
          failedRegistry.add(handle as RetryableLazyHandle);
          throw err;
        }
      );
    return React.lazy(wrappedImporter);
  };

  const handle: RetryableLazyHandle<T> = {
    get Component() {
      if (!current) current = build();
      return current;
    },
    get attempt() {
      return attempt;
    },
    get failed() {
      return failed;
    },
    retry() {
      attempt += 1;
      failed = false;
      failedRegistry.delete(handle as RetryableLazyHandle);
      current = build();
    },
    getComponent() {
      if (!current) current = build();
      return current;
    },
  };

  return handle;
}

/** Resets every lazy module whose last dynamic import rejected. Returns how many were reset. */
export function resetFailedLazyModules(): number {
  const toReset = Array.from(failedRegistry);
  failedRegistry.clear();
  for (const mod of toReset) {
    mod.retry();
  }
  return toReset.length;
}

export interface LazyBoundaryProps {
  children: React.ReactNode;
  resetKey?: string;
  label?: string;
  onRetry?: () => void;
}

interface LazyBoundaryState {
  hasError: boolean;
  retryEpoch: number;
  retryAttempts: number;
  errorMessage: string | null;
}

export class LazyBoundary extends React.Component<LazyBoundaryProps, LazyBoundaryState> {
  state: LazyBoundaryState = { hasError: false, retryEpoch: 0, retryAttempts: 0, errorMessage: null };

  static getDerivedStateFromError(error: unknown): Partial<LazyBoundaryState> {
    const message = error instanceof Error ? error.message : 'Chunk load error';
    return { hasError: true, errorMessage: message };
  }

  componentDidUpdate(prevProps: LazyBoundaryProps) {
    if (this.state.hasError && prevProps.resetKey !== this.props.resetKey) {
      resetFailedLazyModules();
      this.setState((prev) => ({
        hasError: false,
        retryEpoch: prev.retryEpoch + 1,
        errorMessage: null,
      }));
    }
  }

  private handleRetry = () => {
    // Clear rejected React.lazy promises before remounting children so a genuine new import() executes.
    resetFailedLazyModules();
    this.props.onRetry?.();
    this.setState((prev) => ({
      hasError: false,
      retryEpoch: prev.retryEpoch + 1,
      retryAttempts: prev.retryAttempts + 1,
      errorMessage: null,
    }));
  };

  private handleReload = () => {
    if (typeof window !== 'undefined' && typeof window.location?.reload === 'function') {
      window.location.reload();
    }
  };

  render() {
    if (this.state.hasError) {
      const target = this.props.label ? `Unable to load ${this.props.label}` : 'Unable to load this view';
      return (
        <div
          role="alert"
          className="cairn-card mx-auto my-8 max-w-md space-y-3 text-center"
        >
          <p className="text-sm font-semibold text-[var(--text)]">{target}</p>
          <p className="text-xs text-[var(--text-2)]">
            {this.state.retryAttempts > 0
              ? 'This browser cached the failed module request. Reload the app to fetch the latest bundle cleanly.'
              : 'A view module failed to load. Check your connection and retry to fetch it again.'}
          </p>
          {this.state.errorMessage && (
            <p className="font-mono-num text-[10px] text-[var(--text-3)] break-words">
              {this.state.errorMessage}
            </p>
          )}
          <div className="flex items-center justify-center gap-2">
            <button
              type="button"
              onClick={this.handleRetry}
              className="min-h-[40px] rounded-[var(--radius-ctrl)] bg-[var(--ember)] px-4 text-xs font-semibold text-[var(--on-ember)]"
            >
              Retry
            </button>
            {this.state.retryAttempts > 0 && (
              <button
                type="button"
                onClick={this.handleReload}
                className="min-h-[40px] rounded-[var(--radius-ctrl)] border border-[var(--line-strong)] bg-[var(--surface-sunken)] px-4 text-xs font-semibold text-[var(--text)]"
              >
                Reload App
              </button>
            )}
          </div>
        </div>
      );
    }
    return <React.Fragment key={this.state.retryEpoch}>{this.props.children}</React.Fragment>;
  }
}
