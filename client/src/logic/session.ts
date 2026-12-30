import type { Role } from '../api/types';

export interface Session {
  token: string;
  email: string;
  role: Role;
  expiresAt: number;
}

const KEY = 'monitor-token';

export function readSession(token: string): Session | null {
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const bytes = Uint8Array.from(atob(payload), (char) => char.charCodeAt(0));
    const claims = JSON.parse(new TextDecoder().decode(bytes));
    const expiresAt = claims.exp * 1000;
    return expiresAt > Date.now() ? { token, email: claims.email, role: claims.role, expiresAt } : null;
  } catch {
    return null;
  }
}

export function loadSession(): Session | null {
  try {
    const token = sessionStorage.getItem(KEY);
    return token ? readSession(token) : null;
  } catch {
    return null;
  }
}

export function storeSession(token: string | null) {
  try {
    if (token) {
      sessionStorage.setItem(KEY, token);
    } else {
      sessionStorage.removeItem(KEY);
    }
  } catch {
    return;
  }
}
