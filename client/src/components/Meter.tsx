import { formatPercent } from '../logic/format';

const SEGMENTS = 20;

export function Meter({ label, value, alarm }: { label: string; value: number | undefined; alarm: boolean }) {
  const lit = value === undefined ? 0 : Math.round((value / 100) * SEGMENTS);
  return (
    <div className={alarm ? 'meter alarm' : 'meter'}>
      <span className="meter-label">{label}</span>
      <span className="segments" aria-hidden="true">
        {Array.from({ length: SEGMENTS }, (_, index) => (
          <i key={index} className={index < lit ? 'lit' : undefined} />
        ))}
      </span>
      <span className="meter-value">{formatPercent(value)}</span>
    </div>
  );
}
