'use client';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useState } from 'react';
import { useShop } from '@/components/Shop';
import { Bar, ErrorText, Field } from '@/components/ui';
import { message, send } from '@/lib/api';
import { delivery } from '@/lib/checkout';
import { SIZES } from '@/lib/text';

export default function Register() {
  const router = useRouter();
  const { reload, cart } = useShop();
  const [f, setF] = useState({ name: '', email: '', password: '', size: '', consent: false });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  async function submit(e: React.FormEvent) {
    e.preventDefault(); setBusy(true); setError('');
    try { await send('POST', '/auth/register', f); delivery.set(null); await reload(); router.push(cart?.items.length ? '/cart' : '/'); } catch (x) { setError(message(x)); setBusy(false); }
  }
  return (
    <main className="wrap narrow page"><h1 className="big">Профил</h1>
      <form onSubmit={submit}><Field label="Име и презиме" autoComplete="name" required maxLength={120} value={f.name} onChange={(e) => setF({ ...f, name: e.target.value })} /><Field label="E-mail" type="email" autoComplete="email" required value={f.email} onChange={(e) => setF({ ...f, email: e.target.value })} />
        <Field label="Лозинка (најмалку 8 знаци)" type="password" autoComplete="new-password" required minLength={8} maxLength={36} value={f.password} onChange={(e) => setF({ ...f, password: e.target.value })} />
        <label className="field"><span>Твоја големина (за препораките)</span><select value={f.size} onChange={(e) => setF({ ...f, size: e.target.value })}><option value="">Ќе изберам подоцна</option>{Object.keys(SIZES).map((s) => <option key={s}>{s}</option>)}</select></label>
        <label className="check"><input type="checkbox" required checked={f.consent} onChange={(e) => setF({ ...f, consent: e.target.checked })} /><span>Се согласувам Online Garage да ги чува моите податоци за нарачките и препораките.</span></label>
        <ErrorText>{error}</ErrorText><button type="submit" className="btn" disabled={busy}><Bar right="→">{busy ? 'Се креира...' : 'Регистрирај се'}</Bar></button></form>
      <p>Веќе имаш профил? <Link href="/login">Најави се</Link></p></main>
  );
}
