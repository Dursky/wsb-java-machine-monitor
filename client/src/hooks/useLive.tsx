import { createContext, useContext, useEffect, useRef, useState, type ReactNode } from 'react';
import { openStream, type LiveEvent } from '../api/stream';

type Listener = (event: LiveEvent) => void;

interface Live {
  connected: boolean;
  generation: number;
  subscribe: (listener: Listener) => () => void;
}

const LiveContext = createContext<Live | null>(null);

export function LiveProvider({ children }: { children: ReactNode }) {
  const listeners = useRef(new Set<Listener>());
  const [connected, setConnected] = useState(false);
  const [generation, setGeneration] = useState(0);
  const [subscribe] = useState(() => (listener: Listener) => {
    listeners.current.add(listener);
    return () => {
      listeners.current.delete(listener);
    };
  });

  useEffect(
    () =>
      openStream(
        (event) => listeners.current.forEach((listener) => listener(event)),
        (value) => {
          setConnected(value);
          if (value) {
            setGeneration((current) => current + 1);
          }
        },
      ),
    [],
  );

  return <LiveContext.Provider value={{ connected, generation, subscribe }}>{children}</LiveContext.Provider>;
}

export function useLive(): Live {
  const live = useContext(LiveContext);
  if (!live) {
    throw new Error('LiveProvider is missing');
  }
  return live;
}

export function useLiveEvents(listener: Listener) {
  const { subscribe } = useLive();
  const latest = useRef(listener);
  latest.current = listener;
  useEffect(() => subscribe((event) => latest.current(event)), [subscribe]);
}
