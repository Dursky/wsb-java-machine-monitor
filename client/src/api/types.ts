export type Role = 'ADMIN' | 'VIEWER';
export type MetricType = 'CPU' | 'MEMORY' | 'DISK';
export type Operator = 'GREATER_THAN' | 'LESS_THAN';
export type AlertStatus = 'OPEN' | 'ACKNOWLEDGED' | 'RESOLVED';

export interface Machine {
  id: number;
  name: string;
  hostname: string;
  lastSeenAt: string | null;
}

export interface MachineInput {
  name: string;
  hostname: string;
}

export interface CreatedMachine {
  machine: Machine;
  apiKey: string;
}

export interface Measurement {
  id: number;
  metricType: MetricType;
  value: number;
  recordedAt: string;
}

export interface MachineMeasurements {
  machineId: number;
  measurements: Measurement[];
}

export interface AlertRuleInput {
  machineId: number;
  metricType: MetricType;
  operator: Operator;
  threshold: number;
  enabled: boolean;
}

export interface AlertRule extends AlertRuleInput {
  id: number;
}

export interface Alert {
  id: number;
  ruleId: number;
  machineId: number;
  machineName: string;
  metricType: MetricType;
  operator: Operator;
  threshold: number;
  status: AlertStatus;
  value: number;
  openedAt: string;
  acknowledgedAt: string | null;
  resolvedAt: string | null;
}
