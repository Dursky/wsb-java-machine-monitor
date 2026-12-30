import { useState } from 'react';
import { alertApi } from '../api/endpoints';
import type { AlertStatus } from '../api/types';
import { useAuth } from '../hooks/useAuth';
import { useAlerts } from '../hooks/useMonitoring';
import { useAction } from '../hooks/useResource';
import { formatTime, METRIC_LABELS, OPERATOR_LABELS, STATUS_LABELS } from '../logic/format';
import { ErrorMessage } from './ErrorMessage';

const FILTERS: (AlertStatus | 'ALL')[] = ['ALL', 'OPEN', 'ACKNOWLEDGED', 'RESOLVED'];

export function AlertsPage() {
  const { isAdmin } = useAuth();
  const alerts = useAlerts();
  const { run, error, busy } = useAction();
  const [filter, setFilter] = useState<AlertStatus | 'ALL'>('ALL');
  const visible = alerts.data?.filter((alert) => filter === 'ALL' || alert.status === filter);

  return (
    <>
      <div className="title">
        <h1>Alerty</h1>
        <div className="choices" role="group" aria-label="Stan alertu">
          {FILTERS.map((value) => (
            <button key={value} type="button" aria-pressed={value === filter} onClick={() => setFilter(value)}>
              {value === 'ALL' ? 'Wszystkie' : STATUS_LABELS[value]}
            </button>
          ))}
        </div>
      </div>
      <ErrorMessage message={alerts.error ?? error} />
      {visible?.length === 0 && <p className="empty">Brak alertów w tym widoku.</p>}
      {!!visible?.length && (
        <div className="table panel">
          <table>
            <thead>
              <tr>
                <th>Stan</th>
                <th>Maszyna</th>
                <th>Powód</th>
                <th>Otwarty</th>
                <th>Zamknięty</th>
                {isAdmin && <th />}
              </tr>
            </thead>
            <tbody>
              {visible.map((alert) => (
                <tr key={alert.id}>
                  <td>
                    <span className={`status ${alert.status.toLowerCase()}`}>{STATUS_LABELS[alert.status]}</span>
                  </td>
                  <td>
                    <a href={`#/machines/${alert.machineId}`}>{alert.machineName}</a>
                  </td>
                  <td>
                    {METRIC_LABELS[alert.metricType]} {alert.value.toFixed(0)}% (próg: {OPERATOR_LABELS[alert.operator]}{' '}
                    {alert.threshold}%)
                  </td>
                  <td>{formatTime(alert.openedAt)}</td>
                  <td>{alert.resolvedAt ? formatTime(alert.resolvedAt) : '—'}</td>
                  {isAdmin && (
                    <td className="actions">
                      {alert.status === 'OPEN' && (
                        <button
                          type="button"
                          disabled={busy}
                          onClick={() =>
                            void run(async () => {
                              await alertApi.acknowledge(alert.id);
                              alerts.reload();
                            })
                          }
                        >
                          Potwierdź
                        </button>
                      )}
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}
