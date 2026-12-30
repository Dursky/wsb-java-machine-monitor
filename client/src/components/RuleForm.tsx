import { useState, type FormEvent } from 'react';
import type { AlertRuleInput, Machine, MetricType, Operator } from '../api/types';
import { METRIC_LABELS, METRICS, OPERATOR_LABELS } from '../logic/format';

interface Props {
  machines: Machine[];
  initial?: AlertRuleInput;
  busy: boolean;
  onSubmit: (input: AlertRuleInput) => Promise<boolean>;
  onCancel: () => void;
}

export function RuleForm({ machines, initial, busy, onSubmit, onCancel }: Props) {
  const [machineId, setMachineId] = useState(initial?.machineId ?? machines[0].id);
  const [metricType, setMetricType] = useState<MetricType>(initial?.metricType ?? 'CPU');
  const [operator, setOperator] = useState<Operator>(initial?.operator ?? 'GREATER_THAN');
  const [threshold, setThreshold] = useState(String(initial?.threshold ?? 80));
  const [enabled, setEnabled] = useState(initial?.enabled ?? true);

  const submit = (event: FormEvent) => {
    event.preventDefault();
    void onSubmit({ machineId, metricType, operator, threshold: Number(threshold), enabled });
  };

  return (
    <form className="row-form panel" onSubmit={submit}>
      <label>
        Maszyna
        <select value={machineId} onChange={(event) => setMachineId(Number(event.target.value))}>
          {machines.map((machine) => (
            <option key={machine.id} value={machine.id}>
              {machine.name}
            </option>
          ))}
        </select>
      </label>
      <label>
        Parametr
        <select value={metricType} onChange={(event) => setMetricType(event.target.value as MetricType)}>
          {METRICS.map((metric) => (
            <option key={metric} value={metric}>
              {METRIC_LABELS[metric]}
            </option>
          ))}
        </select>
      </label>
      <label>
        Warunek
        <select value={operator} onChange={(event) => setOperator(event.target.value as Operator)}>
          {Object.entries(OPERATOR_LABELS).map(([value, label]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </select>
      </label>
      <label>
        Próg (%)
        <input
          type="number"
          required
          min="0"
          max="100"
          step="any"
          value={threshold}
          onChange={(event) => setThreshold(event.target.value)}
        />
      </label>
      <label className="check">
        <input type="checkbox" checked={enabled} onChange={(event) => setEnabled(event.target.checked)} />
        Włączona
      </label>
      <button className="primary" disabled={busy}>
        {initial ? 'Zapisz regułę' : 'Dodaj regułę'}
      </button>
      {initial && (
        <button type="button" onClick={onCancel}>
          Anuluj
        </button>
      )}
    </form>
  );
}
