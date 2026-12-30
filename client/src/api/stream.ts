import { authHeaders } from './http';
import type { Alert, MachineMeasurements } from './types';

export type LiveEvent =
  | { type: 'measurement'; data: MachineMeasurements }
  | { type: 'alert'; data: Alert };

const RETRY_MS = 3000;

export function parseEvent(block: string): LiveEvent | null {
  let type = '';
  const data: string[] = [];
  for (const line of block.split('\n')) {
    if (line.startsWith('event:')) {
      type = line.slice(6).trim();
    } else if (line.startsWith('data:')) {
      data.push(line.slice(5));
    }
  }
  if ((type !== 'measurement' && type !== 'alert') || data.length === 0) {
    return null;
  }
  return { type, data: JSON.parse(data.join('\n')) } as LiveEvent;
}

export function openStream(
  onEvent: (event: LiveEvent) => void,
  onStatus: (connected: boolean) => void,
): () => void {
  const controller = new AbortController();

  const run = async () => {
    while (!controller.signal.aborted) {
      try {
        const response = await fetch('/api/v1/stream', { headers: authHeaders(), signal: controller.signal });
        if (!response.ok || !response.body) {
          throw new Error(`HTTP ${response.status}`);
        }
        onStatus(true);
        const reader = response.body.pipeThrough(new TextDecoderStream()).getReader();
        let buffer = '';
        for (let chunk = await reader.read(); !chunk.done; chunk = await reader.read()) {
          const blocks = (buffer + chunk.value).split('\n\n');
          buffer = blocks.pop() ?? '';
          for (const block of blocks) {
            const event = parseEvent(block);
            if (event) {
              onEvent(event);
            }
          }
        }
      } catch {
        if (controller.signal.aborted) {
          return;
        }
      }
      onStatus(false);
      await new Promise((resolve) => setTimeout(resolve, RETRY_MS));
    }
  };

  void run();
  return () => controller.abort();
}
