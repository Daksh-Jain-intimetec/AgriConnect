import { useEffect } from 'react';

/** Calls refresh every `seconds` while `active` is true and the tab is visible. */
export function usePolling(refresh, seconds, active = true) {
  useEffect(() => {
    if (!active) return undefined;
    const id = setInterval(() => {
      if (document.visibilityState !== 'hidden') refresh();
    }, seconds * 1000);
    return () => clearInterval(id);
  }, [refresh, seconds, active]);
}
