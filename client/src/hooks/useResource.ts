import { useCallback, useEffect, useState, type DependencyList, type Dispatch, type SetStateAction } from 'react';
import { errorMessage } from '../logic/format';

export interface Resource<T> {
  data: T | undefined;
  setData: Dispatch<SetStateAction<T | undefined>>;
  error: string | null;
  reload: () => void;
}

export function useResource<T>(load: () => Promise<T>, dependencies: DependencyList): Resource<T> {
  const [data, setData] = useState<T>();
  const [error, setError] = useState<string | null>(null);
  const [version, setVersion] = useState(0);
  const reload = useCallback(() => setVersion((current) => current + 1), []);

  useEffect(() => {
    let active = true;
    load().then(
      (result) => {
        if (active) {
          setData(result);
          setError(null);
        }
      },
      (failure) => active && setError(errorMessage(failure)),
    );
    return () => {
      active = false;
    };
  }, [...dependencies, version]);

  return { data, setData, error, reload };
}

export function useAction() {
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const run = useCallback(async (action: () => Promise<unknown>) => {
    setBusy(true);
    setError(null);
    try {
      await action();
      return true;
    } catch (failure) {
      setError(errorMessage(failure));
      return false;
    } finally {
      setBusy(false);
    }
  }, []);

  return { run, error, busy };
}
