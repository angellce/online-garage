'use client';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useState } from 'react';
import { useShop } from '@/components/Shop';
import { Bar, ErrorText, Field } from '@/components/ui';
import { message, send } from '@/lib/api';
import { delivery } from '@/lib/checkout';
import type { User } from '@/lib/types';

export default function Login() {
  const router = useRouter();
  const { reload, cart } = useShop();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  async function submit(e: React.FormEvent) {
    e.preventDefault(); setBusy(true); setError('');
    try {
      const u = await send<User>('POST', '/auth/login', { email, password });
      delivery.set(null); await reload();
      router.push(u.role === 'MANAGER' ? '/admin' : cart?.items.length ? '/cart' : '/');
    } catch (x) { setError(message(x)); setBusy(false); }
  }
  return (
    <main className="wrap narrow page"><h1 className="big">Најава</h1>
      <form onSubmit={submit}><Field label="E-mail" type="email" autoComplete="email" required value={email} onChange={(e) => setEmail(e.target.value)} /><Field label="Лозинка" type="password" autoComplete="current-password" required value={password} onChange={(e) => setPassword(e.target.value)} />
        <ErrorText>{error}</ErrorText><button type="submit" className="btn" disabled={busy}><Bar right="→">{busy ? 'Се најавува...' : 'Најави се'}</Bar></button></form>
      <p>Немаш профил? <Link href="/register">Регистрирај се</Link>. Можеш да нарачаш и без профил.</p></main>
  );
}
