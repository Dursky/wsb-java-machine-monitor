import { useState } from 'react';
import { machineApi, ruleApi } from '../api/endpoints';
import type { AlertRule, AlertRuleInput } from '../api/types';
import { useAuth } from '../hooks/useAuth';
import { useAction, useResource } from '../hooks/useResource';
import { METRIC_LABELS, OPERATOR_LABELS } from '../logic/format';
import { ErrorMessage } from './ErrorMessage';
import { RuleForm } from './RuleForm';

export function RulesPage() {
  const { isAdmin } = useAuth();
  const machines = useResource(machineApi.list, []);
  const rules = useResource(ruleApi.list, []);
  const { run, error, busy } = useAction();
  const [edited, setEdited] = useState<AlertRule | null>(null);
  const [added, setAdded] = useState(0);
  const machineName = (id: number) => machines.data?.find((machine) => machine.id === id)?.name ?? `#${id}`;

  const save = (input: AlertRuleInput) =>
    run(async () => {
      if (edited) {
        await ruleApi.update(edited.id, input);
        setEdited(null);
      } else {
        await ruleApi.create(input);
        setAdded((count) => count + 1);
      }
      rules.reload();
    });

  const remove = (rule: AlertRule) => {
    if (window.confirm('Usunąć regułę razem z jej alertami?')) {
      void run(async () => {
        await ruleApi.remove(rule.id);
        setEdited(null);
        rules.reload();
      });
    }
  };

  return (
    <>
      <h1>Reguły alertów</h1>
      <ErrorMessage message={machines.error ?? rules.error ?? error} />
      {rules.data?.length === 0 && <p className="empty">Nie ma jeszcze reguł, więc alerty się nie pojawią.</p>}
      {!!rules.data?.length && (
        <div className="table panel">
          <table>
            <thead>
              <tr>
                <th>Maszyna</th>
                <th>Warunek</th>
                <th>Stan</th>
                {isAdmin && <th />}
              </tr>
            </thead>
            <tbody>
              {rules.data.map((rule) => (
                <tr key={rule.id}>
                  <td>{machineName(rule.machineId)}</td>
                  <td>
                    {METRIC_LABELS[rule.metricType]} {OPERATOR_LABELS[rule.operator]} {rule.threshold}%
                  </td>
                  <td>{rule.enabled ? 'Włączona' : 'Wyłączona'}</td>
                  {isAdmin && (
                    <td className="actions">
                      <button type="button" onClick={() => setEdited(rule)}>
                        Edytuj
                      </button>
                      <button type="button" className="danger" disabled={busy} onClick={() => remove(rule)}>
                        Usuń
                      </button>
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {isAdmin && !!machines.data?.length && (
        <>
          <h2>{edited ? 'Edytuj regułę' : 'Nowa reguła'}</h2>
          <RuleForm
            key={edited?.id ?? `new-${added}`}
            machines={machines.data}
            initial={edited ?? undefined}
            busy={busy}
            onSubmit={save}
            onCancel={() => setEdited(null)}
          />
        </>
      )}
      {isAdmin && machines.data?.length === 0 && <p className="empty">Najpierw dodaj maszynę.</p>}
    </>
  );
}
