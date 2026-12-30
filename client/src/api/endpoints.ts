import { request } from './http';
import type {
  Alert,
  AlertRule,
  AlertRuleInput,
  AlertStatus,
  CreatedMachine,
  Machine,
  MachineInput,
  Measurement,
  MetricType,
} from './types';

export const authApi = {
  login: (email: string, password: string) =>
    request<{ accessToken: string }>('/auth/login', 'POST', { email, password }),
  register: (email: string, password: string) => request('/auth/register', 'POST', { email, password }),
};

export const machineApi = {
  list: () => request<Machine[]>('/machines'),
  create: (input: MachineInput) => request<CreatedMachine>('/machines', 'POST', input),
  update: (id: number, input: MachineInput) => request<Machine>(`/machines/${id}`, 'PUT', input),
  remove: (id: number) => request<void>(`/machines/${id}`, 'DELETE'),
  measurements: (id: number, metric: MetricType, from: Date) =>
    request<Measurement[]>(`/machines/${id}/measurements?metric=${metric}&from=${from.toISOString()}`),
};

export const ruleApi = {
  list: () => request<AlertRule[]>('/alert-rules'),
  create: (input: AlertRuleInput) => request<AlertRule>('/alert-rules', 'POST', input),
  update: (id: number, input: AlertRuleInput) => request<AlertRule>(`/alert-rules/${id}`, 'PUT', input),
  remove: (id: number) => request<void>(`/alert-rules/${id}`, 'DELETE'),
};

export const alertApi = {
  list: (status?: AlertStatus) => request<Alert[]>(status ? `/alerts?status=${status}` : '/alerts'),
  acknowledge: (id: number) => request<Alert>(`/alerts/${id}`, 'PATCH', { status: 'ACKNOWLEDGED' }),
};
