export class ApiError extends Error {
  readonly status: number;
  readonly fields: string[];

  constructor(status: number, fields: string[] = []) {
    super(`HTTP ${status}`);
    this.status = status;
    this.fields = fields;
  }
}

let token: string | null = null;
let unauthorizedHandler: () => void = () => {};

export function setToken(value: string | null) {
  token = value;
}

export function onUnauthorized(handler: () => void) {
  unauthorizedHandler = handler;
}

export function authHeaders(): Record<string, string> {
  return token ? { Authorization: `Bearer ${token}` } : {};
}

export async function request<T>(path: string, method = 'GET', body?: unknown): Promise<T> {
  const response = await fetch(`/api/v1${path}`, {
    method,
    headers: { ...authHeaders(), ...(body === undefined ? {} : { 'Content-Type': 'application/json' }) },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (!response.ok) {
    if (response.status === 401 && token) {
      unauthorizedHandler();
    }
    const problem = await response.json().catch(() => null);
    throw new ApiError(response.status, Object.keys(problem?.errors ?? {}));
  }
  return response.status === 204 ? (undefined as T) : ((await response.json()) as T);
}
