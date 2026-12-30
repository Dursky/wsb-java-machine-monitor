import { useSyncExternalStore } from 'react';

export type Route = { page: 'machines' } | { page: 'machine'; id: number } | { page: 'rules' } | { page: 'alerts' };

const subscribe = (notify: () => void) => {
  window.addEventListener('hashchange', notify);
  return () => window.removeEventListener('hashchange', notify);
};

export function parseRoute(hash: string): Route {
  const [page, id] = hash.replace(/^#\/?/, '').split('/');
  if (page === 'rules' || page === 'alerts') {
    return { page };
  }
  if (page === 'machines' && Number(id) > 0) {
    return { page: 'machine', id: Number(id) };
  }
  return { page: 'machines' };
}

export const useRoute = () => parseRoute(useSyncExternalStore(subscribe, () => window.location.hash));
