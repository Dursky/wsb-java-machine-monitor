import { useAuth } from '../hooks/useAuth';
import { LiveProvider, useLive } from '../hooks/useLive';
import { useAlerts } from '../hooks/useMonitoring';
import { useRoute, type Route } from '../hooks/useRoute';
import { AlertsPage } from './AlertsPage';
import { LoginPage } from './LoginPage';
import { MachinePage } from './MachinePage';
import { MachinesPage } from './MachinesPage';
import { RulesPage } from './RulesPage';

export function App() {
  const { session } = useAuth();
  if (!session) {
    return <LoginPage />;
  }
  return (
    <LiveProvider key={session.token}>
      <Console />
    </LiveProvider>
  );
}

function Console() {
  const route = useRoute();
  return (
    <>
      <Header route={route} />
      <main>
        {route.page === 'machines' && <MachinesPage />}
        {route.page === 'machine' && <MachinePage key={route.id} id={route.id} />}
        {route.page === 'rules' && <RulesPage />}
        {route.page === 'alerts' && <AlertsPage />}
      </main>
    </>
  );
}

function Header({ route }: { route: Route }) {
  const { session, logout } = useAuth();
  const { connected } = useLive();
  const alerts = useAlerts();
  const open = alerts.data?.filter((alert) => alert.status === 'OPEN').length ?? 0;
  const current = (active: boolean) => (active ? 'page' : undefined);

  return (
    <header className="topbar">
      <strong className="brand">Monitor maszyn</strong>
      <nav>
        <a href="#/machines" aria-current={current(route.page === 'machines' || route.page === 'machine')}>
          Maszyny
        </a>
        <a href="#/rules" aria-current={current(route.page === 'rules')}>
          Reguły
        </a>
        <a href="#/alerts" aria-current={current(route.page === 'alerts')}>
          Alerty
          {open > 0 && <span className="count">{open}</span>}
        </a>
      </nav>
      <span className={connected ? 'link-state online' : 'link-state'} role="status">
        {connected ? 'Na żywo' : 'Łączenie…'}
      </span>
      <span className="user">
        {session?.email} ({session?.role})
      </span>
      <button type="button" onClick={logout}>
        Wyloguj
      </button>
    </header>
  );
}
