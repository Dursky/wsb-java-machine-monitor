import { useState, type FormEvent } from 'react';
import type { MachineInput } from '../api/types';

interface Props {
  initial?: MachineInput;
  submitLabel: string;
  busy: boolean;
  onSubmit: (input: MachineInput) => Promise<boolean>;
}

export function MachineForm({ initial, submitLabel, busy, onSubmit }: Props) {
  const [name, setName] = useState(initial?.name ?? '');
  const [hostname, setHostname] = useState(initial?.hostname ?? '');

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    if ((await onSubmit({ name, hostname })) && !initial) {
      setName('');
      setHostname('');
    }
  };

  return (
    <form className="row-form panel" onSubmit={submit}>
      <label>
        Nazwa
        <input required maxLength={100} value={name} onChange={(event) => setName(event.target.value)} />
      </label>
      <label>
        Adres hosta
        <input required maxLength={255} value={hostname} onChange={(event) => setHostname(event.target.value)} />
      </label>
      <button className="primary" disabled={busy}>
        {submitLabel}
      </button>
    </form>
  );
}
