import type { Measurement } from '../api/types';

export const CHART_WIDTH = 600;
export const CHART_HEIGHT = 160;

export const toY = (value: number) => CHART_HEIGHT - (value / 100) * CHART_HEIGHT;

export function toPoints(measurements: Measurement[], from: number, to: number): string {
  return measurements
    .map((measurement) => {
      const x = ((new Date(measurement.recordedAt).getTime() - from) / (to - from)) * CHART_WIDTH;
      return `${x.toFixed(1)},${toY(measurement.value).toFixed(1)}`;
    })
    .join(' ');
}
