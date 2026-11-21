import { useEffect, useRef } from 'react';

/**
 * Shared polling helper for the admin panel.
 *
 * Why this exists
 * ----------------
 * The admin panel previously reloaded each page exactly once (on mount)
 * and relied on a handful of hand-rolled `setInterval` calls scattered
 * across Dashboard, Sidebar and LenderRents. That meant:
 *   - most pages never refreshed at all, so an admin's own moderation
 *     never appeared in the list until a manual "Refresh" click;
 *   - the intervals kept ticking while the tab was hidden, wasting
 *     requests and risking throttling;
 *   - every page had to re-implement the same "pause when hidden" logic.
 *
 * This module centralises that so every page gets a consistent, cheap,
 * visibility-aware refresh for free.
 */

export interface UsePollOptions {
  /** Milliseconds between ticks. Default 30000. */
  interval?: number;
  /** Run the first tick immediately on mount instead of waiting one interval. */
  immediate?: boolean;
  /** Pause while the browser tab is hidden. Default true. */
  pauseWhenHidden?: boolean;
}

export type PollFn = () => Promise<void> | void;

/**
 * Sets up an interval that calls `fn` every `interval` ms.
 *
 * Returns a cleanup function. The first tick runs immediately unless
 * `immediate` is false, so the caller does not need a separate
 * `useEffect` for the initial load.
 */
export function usePoll(
  fn: PollFn,
  deps: readonly unknown[] = [],
  options: UsePollOptions = {}
): void {
  const { interval = 30000, immediate = true, pauseWhenHidden = true } = options;

  // We intentionally do NOT depend on `fn` directly: capturing it in a ref
  // lets callers pass an inline callback without restarting the interval
  // every render, which would defeat the purpose of polling.
  const savedFn = useRef(fn);
  savedFn.current = fn;

  useEffect(() => {
    let dead = false;
    let timer: ReturnType<typeof setInterval> | null = null;

    const tick = (): void => {
      if (dead) return;
      // Fire-and-forget: the caller owns its own error handling.
      try {
        const result = savedFn.current();
        if (result && typeof (result as Promise<void>).catch === 'function') {
          (result as Promise<void>).catch(() => {});
        }
      } catch (_) {
        // Ignored
      }
    };

    if (immediate) tick();

    if (pauseWhenHidden && typeof document !== 'undefined') {
      const onVisibility = (): void => {
        if (document.hidden) {
          if (timer) { clearInterval(timer); timer = null; }
        } else if (timer === null) {
          // Tab became visible again: refresh immediately, then resume.
          tick();
          timer = setInterval(tick, interval);
        }
      };
      document.addEventListener('visibilitychange', onVisibility);
      if (document.hidden && timer) { clearInterval(timer); timer = null; }

      timer = setInterval(tick, interval);

      return () => {
        dead = true;
        if (timer) clearInterval(timer);
        document.removeEventListener('visibilitychange', onVisibility);
      };
    }

    timer = setInterval(tick, interval);
    return () => {
      dead = true;
      if (timer) clearInterval(timer);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [interval, immediate, pauseWhenHidden, ...deps]);
}