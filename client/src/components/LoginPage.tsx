import { useState, type FormEvent } from 'react';
import { useAuth } from '../hooks/useAuth';
import { useAction } from '../hooks/useResource';
import { ErrorMessage } from './ErrorMessage';

export function LoginPage() {
  const { login, register } = useAuth();
  const { run, error, busy } = useAction();
  const [creating, setCreating] = useState(false);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');

  const submit = (event: FormEvent) => {
    event.preventDefault();
    void run(() => (creating ? register : login)(email, password));
  };

  return (
    <main className="login">
      <form className="panel" onSubmit={submit}>
        <h1>Monitor maszyn</h1>
        <p>{creating ? 'Nowe konto ma dostęp tylko do podglądu.' : 'Zaloguj się, aby zobaczyć maszyny.'}</p>
        <label>
          E-mail
          <input type="email" required value={email} onChange={(event) => setEmail(event.target.value)} />
        </label>
        <label>
          Hasło
          <input
            type="password"
            required
            minLength={creating ? 8 : undefined}
            maxLength={72}
            value={password}
            onChange={(event) => setPassword(event.target.value)}
          />
        </label>
        <ErrorMessage message={error} />
        <button className="primary" disabled={busy}>
          {creating ? 'Utwórz konto' : 'Zaloguj się'}
        </button>
        <button type="button" className="plain" onClick={() => setCreating(!creating)}>
          {creating ? 'Mam już konto' : 'Nie mam konta'}
        </button>
      </form>
    </main>
  );
}
