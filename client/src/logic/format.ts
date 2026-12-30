import { ApiError } from '../api/http';
import type { AlertStatus, MetricType, Operator } from '../api/types';

export const METRICS: MetricType[] = ['CPU', 'MEMORY', 'DISK'];

export const METRIC_LABELS: Record<MetricType, string> = { CPU: 'Procesor', MEMORY: 'Pamięć', DISK: 'Dysk' };

export const OPERATOR_LABELS: Record<Operator, string> = { GREATER_THAN: 'powyżej', LESS_THAN: 'poniżej' };

export const STATUS_LABELS: Record<AlertStatus, string> = {
  OPEN: 'Otwarty',
  ACKNOWLEDGED: 'Potwierdzony',
  RESOLVED: 'Zamknięty',
};

const ONLINE_MS = 30_000;

export const formatPercent = (value: number | undefined) =>
  value === undefined ? 'brak' : `${value.toFixed(0)}%`;

export const formatTime = (value: string | null) =>
  value ? new Date(value).toLocaleString('pl-PL', { dateStyle: 'short', timeStyle: 'medium' }) : 'nigdy';

export const isOnline = (lastSeenAt: string | null, now: number) =>
  lastSeenAt !== null && now - new Date(lastSeenAt).getTime() < ONLINE_MS;

export function errorMessage(error: unknown): string {
  if (!(error instanceof ApiError)) {
    return 'Brak połączenia z serwerem. Sprawdź, czy działa, i spróbuj ponownie.';
  }
  if (error.fields.length > 0) {
    return `Popraw pola: ${error.fields.join(', ')}.`;
  }
  const messages: Record<number, string> = {
    400: 'Serwer odrzucił dane. Sprawdź formularz.',
    401: 'Błędny e-mail lub hasło.',
    403: 'To konto nie ma uprawnień do tej operacji.',
    404: 'Ten element już nie istnieje. Odśwież widok.',
    409: 'Taka wartość już istnieje albo stan zdążył się zmienić.',
  };
  return messages[error.status] ?? `Błąd serwera (${error.status}). Spróbuj ponownie.`;
}
