import { useEffect, useState } from 'react';
import { alertApi, machineApi } from '../api/endpoints';
import type { Alert, Measurement, MetricType } from '../api/types';
import { METRICS } from '../logic/format';
import { useLive, useLiveEvents } from './useLive';
import { useResource } from './useResource';

const RECENT_MS = 5 * 60_000;

export type Readings = Partial<Record<MetricType, number>>;

export function useNow(intervalMs = 5000) {
  const [now, setNow] = useState(Date.now);
  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), intervalMs);
    return () => clearInterval(timer);
  }, [intervalMs]);
  return now;
}

export function useMachines() {
  const { generation } = useLive();
  const machines = useResource(machineApi.list, [generation]);
  const [readings, setReadings] = useState<Record<number, Readings>>({});
  const ids = machines.data?.map((machine) => machine.id).join(',') ?? '';

  useEffect(() => {
    const from = new Date(Date.now() - RECENT_MS);
    ids
      .split(',')
      .filter(Boolean)
      .map(Number)
      .forEach((id) =>
        METRICS.forEach((metric) =>
          machineApi.measurements(id, metric, from).then(
            (history) => {
              const last = history.at(-1);
              if (last) {
                setReadings((current) => ({ ...current, [id]: { ...current[id], [metric]: last.value } }));
              }
            },
            () => {},
          ),
        ),
      );
  }, [ids, generation]);

  useLiveEvents((event) => {
    if (event.type !== 'measurement') {
      return;
    }
    const { machineId, measurements } = event.data;
    setReadings((current) => ({
      ...current,
      [machineId]: {
        ...current[machineId],
        ...Object.fromEntries(measurements.map((item) => [item.metricType, item.value])),
      },
    }));
    machines.setData((current) =>
      current?.map((machine) =>
        machine.id === machineId ? { ...machine, lastSeenAt: measurements[0].recordedAt } : machine,
      ),
    );
  });

  return { ...machines, readings };
}

export function useHistory(machineId: number, metric: MetricType, minutes: number) {
  const { generation } = useLive();
  const history = useResource<Measurement[]>(
    () => machineApi.measurements(machineId, metric, new Date(Date.now() - minutes * 60_000)),
    [machineId, metric, minutes, generation],
  );

  useLiveEvents((event) => {
    if (event.type !== 'measurement' || event.data.machineId !== machineId) {
      return;
    }
    const added = event.data.measurements.filter((item) => item.metricType === metric);
    const from = Date.now() - minutes * 60_000;
    history.setData((current) =>
      [...(current ?? []), ...added].filter((item) => new Date(item.recordedAt).getTime() >= from),
    );
  });

  return history;
}

export function useAlerts() {
  const { generation } = useLive();
  const alerts = useResource<Alert[]>(() => alertApi.list(), [generation]);
  useLiveEvents((event) => {
    if (event.type === 'alert') {
      alerts.reload();
    }
  });
  return alerts;
}
