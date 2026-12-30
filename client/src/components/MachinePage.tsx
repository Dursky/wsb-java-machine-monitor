import { useState } from 'react';
import { machineApi, ruleApi } from '../api/endpoints';
import { useAuth } from '../hooks/useAuth';
import { useAction, useResource } from '../hooks/useResource';
import { METRICS } from '../logic/format';
import { ErrorMessage } from './ErrorMessage';
import { MachineForm } from './MachineForm';
import { MetricChart } from './MetricChart';

const RANGES = [5, 15, 60];

export function MachinePage({ id }: { id: number }) {
  const { isAdmin } = useAuth();
  const machines = useResource(machineApi.list, []);
  const rules = useResource(ruleApi.list, []);
  const { run, error, busy } = useAction();
  const [minutes, setMinutes] = useState(5);
  const machine = machines.data?.find((item) => item.id === id);

  if (!machine) {
    const message = machines.data ? 'Ta maszyna nie istnieje.' : machines.error;
    return <p className="empty">{message ?? 'Wczytywanie…'}</p>;
  }

  const remove = () => {
    if (window.confirm(`Usunąć maszynę „${machine.name}” wraz z pomiarami, regułami i alertami?`)) {
      void run(async () => {
        await machineApi.remove(id);
        window.location.hash = '#/machines';
      });
    }
  };

  return (
    <>
      <div className="title">
        <h1>{machine.name}</h1>
        <span className="muted">{machine.hostname}</span>
        <div className="choices" role="group" aria-label="Zakres czasu">
          {RANGES.map((range) => (
            <button key={range} type="button" aria-pressed={range === minutes} onClick={() => setMinutes(range)}>
              {range} min
            </button>
          ))}
        </div>
      </div>
      <ErrorMessage message={rules.error ?? error} />
      {METRICS.map((metric) => (
        <MetricChart
          key={metric}
          machineId={id}
          metric={metric}
          minutes={minutes}
          rules={rules.data?.filter((rule) => rule.machineId === id && rule.metricType === metric && rule.enabled) ?? []}
        />
      ))}
      {isAdmin && (
        <>
          <h2>Ustawienia maszyny</h2>
          <MachineForm
            initial={machine}
            submitLabel="Zapisz zmiany"
            busy={busy}
            onSubmit={(input) =>
              run(async () => {
                await machineApi.update(id, input);
                machines.reload();
              })
            }
          />
          <button type="button" className="danger" disabled={busy} onClick={remove}>
            Usuń maszynę
          </button>
        </>
      )}
    </>
  );
}
