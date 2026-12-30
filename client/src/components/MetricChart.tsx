import type { AlertRule, MetricType } from '../api/types';
import { useHistory, useNow } from '../hooks/useMonitoring';
import { CHART_HEIGHT, CHART_WIDTH, toPoints, toY } from '../logic/chart';
import { formatPercent, METRIC_LABELS, OPERATOR_LABELS } from '../logic/format';
import { ErrorMessage } from './ErrorMessage';

interface Props {
  machineId: number;
  metric: MetricType;
  minutes: number;
  rules: AlertRule[];
}

export function MetricChart({ machineId, metric, minutes, rules }: Props) {
  const history = useHistory(machineId, metric, minutes);
  const latest = history.data?.at(-1);
  const to = Math.max(useNow(), latest ? new Date(latest.recordedAt).getTime() : 0);

  return (
    <figure className="panel chart">
      <figcaption>
        <h2>{METRIC_LABELS[metric]}</h2>
        <span className="reading">{formatPercent(latest?.value)}</span>
      </figcaption>
      <ErrorMessage message={history.error} />
      <div className="plot">
        <div className="scale" aria-hidden="true">
          <span>100%</span>
          <span>50%</span>
          <span>0%</span>
        </div>
        <svg
          viewBox={`0 0 ${CHART_WIDTH} ${CHART_HEIGHT}`}
          preserveAspectRatio="none"
          role="img"
          aria-label={`${METRIC_LABELS[metric]}, ostatnia wartość ${formatPercent(latest?.value)}`}
        >
          {[0, 50, 100].map((level) => (
            <line key={level} className="grid" x1="0" x2={CHART_WIDTH} y1={toY(level)} y2={toY(level)} />
          ))}
          {rules.map((rule) => (
            <line key={rule.id} className="limit" x1="0" x2={CHART_WIDTH} y1={toY(rule.threshold)} y2={toY(rule.threshold)} />
          ))}
          <polyline className="series" points={toPoints(history.data ?? [], to - minutes * 60_000, to)} />
        </svg>
      </div>
      {history.data?.length === 0 && <p className="muted">Brak pomiarów w tym okresie. Sprawdź, czy agent działa.</p>}
      {rules.map((rule) => (
        <p key={rule.id} className="muted">
          Alert {OPERATOR_LABELS[rule.operator]} {rule.threshold}%
        </p>
      ))}
    </figure>
  );
}
