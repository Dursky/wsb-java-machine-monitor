import { useState } from 'react';
import { machineApi } from '../api/endpoints';
import type { CreatedMachine } from '../api/types';
import { useAuth } from '../hooks/useAuth';
import { useAlerts, useMachines, useNow } from '../hooks/useMonitoring';
import { useAction } from '../hooks/useResource';
import { formatTime, isOnline, METRIC_LABELS, METRICS } from '../logic/format';
import { ErrorMessage } from './ErrorMessage';
import { MachineForm } from './MachineForm';
import { Meter } from './Meter';

export function MachinesPage() {
  const { isAdmin } = useAuth();
  const machines = useMachines();
  const alerts = useAlerts();
  const { run, error, busy } = useAction();
  const [created, setCreated] = useState<CreatedMachine | null>(null);
  const now = useNow();

  return (
    <>
      <h1>Maszyny</h1>
      <ErrorMessage message={machines.error ?? error} />
      {created && (
        <section className="panel notice">
          <h2>Klucz API dla „{created.machine.name}”</h2>
          <p>Skopiuj go teraz. Po zamknięciu tego okna nie będzie można go odczytać.</p>
          <code>{created.apiKey}</code>
          <button type="button" onClick={() => setCreated(null)}>
            Klucz skopiowany
          </button>
        </section>
      )}
      {machines.data?.length === 0 && (
        <p className="empty">
          Nie ma jeszcze maszyn. {isAdmin ? 'Dodaj pierwszą w formularzu poniżej.' : 'Maszynę może dodać administrator.'}
        </p>
      )}
      <ul className="machines">
        {machines.data?.map((machine) => {
          const online = isOnline(machine.lastSeenAt, now);
          return (
            <li key={machine.id} className="panel machine">
              <div>
                <a href={`#/machines/${machine.id}`}>{machine.name}</a>
                <span className="muted">{machine.hostname}</span>
                <span className={online ? 'link-state online' : 'link-state'}>
                  {online ? 'Aktywna' : `Ostatnio: ${formatTime(machine.lastSeenAt)}`}
                </span>
              </div>
              <div>
                {METRICS.map((metric) => (
                  <Meter
                    key={metric}
                    label={METRIC_LABELS[metric]}
                    value={machines.readings[machine.id]?.[metric]}
                    alarm={
                      alerts.data?.some(
                        (alert) =>
                          alert.machineId === machine.id && alert.metricType === metric && alert.status !== 'RESOLVED',
                      ) ?? false
                    }
                  />
                ))}
              </div>
            </li>
          );
        })}
      </ul>
      {isAdmin && (
        <>
          <h2>Dodaj maszynę</h2>
          <MachineForm
            submitLabel="Dodaj maszynę"
            busy={busy}
            onSubmit={(input) =>
              run(async () => {
                setCreated(await machineApi.create(input));
                machines.reload();
              })
            }
          />
        </>
      )}
    </>
  );
}
