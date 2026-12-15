import { useCallback, useEffect, useState } from 'react';
import { useAuth } from '../auth/AuthContext.jsx';

/** Loads data from a GET endpoint and exposes loading, error and reload. */
export function useApiData(path, query) {
  const { api } = useAuth();
  const [state, setState] = useState({ data: null, loading: true, error: null });
  const queryKey = JSON.stringify(query ?? null);

  const load = useCallback(async () => {
    setState((s) => ({ ...s, loading: true, error: null }));
    try {
      const data = await api.get(path, JSON.parse(queryKey));
      setState({ data, loading: false, error: null });
    } catch (error) {
      setState({ data: null, loading: false, error });
    }
  }, [api, path, queryKey]);

  useEffect(() => {
    load();
  }, [load]);

  return { ...state, reload: load };
}
