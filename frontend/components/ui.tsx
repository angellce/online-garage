'use client';
import Link from 'next/link';
import { useEffect, useState } from 'react';
import type { Piece } from '@/lib/types';
import { useShop } from './Shop';

export function Header() {
  const { user, cart } = useShop();
  const count = cart?.items.length ?? 0;
  return (
    <header className="top wrap">
      <Link href="/" className="logo" aria-label="Online Garage, почетна">ONLINE<br />GARAGE</Link>
      <nav>
        <Link href="/" className="wide">Каталог</Link><Link href="/track" className="wide">Следи пратка</Link>
        {user?.role === 'MANAGER' && <Link href="/admin">Админ</Link>}
        <Link href={user ? '/profile' : '/login'}>{user ? user.name.split(' ')[0] : 'Најава'}</Link>
        <Link href="/cart" className={count ? 'bag full' : 'bag'}>Кошничка {count > 0 && <b>{count}</b>}</Link>
      </nav>
    </header>
  );
}
export function Footer() {
  return (
    <footer className="wrap foot"><Link href="/track">Следи пратка</Link><span>Студентски проект - демо податоци. Плаќањето, курирот и e-mail пораките се симулација.</span></footer>
  );
}
export function Pic({ piece, className }: { piece: Pick<Piece, 'imageUrl' | 'title'>; className?: string }) {
  return <img src={piece.imageUrl} alt={piece.title} className={className ?? 'pic'} />;
}
export function Countdown() {
  const { deadline } = useShop();
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => { const t = setInterval(() => setNow(Date.now()), 1000); return () => clearInterval(t); }, []);
  if (!deadline) return null;
  const s = Math.max(0, Math.round((deadline - now) / 1000));
  return <span className="num">{Math.floor(s / 60)}:{String(s % 60).padStart(2, '0')}</span>;
}
export function Hurry() {
  const { deadline } = useShop();
  const [soon, setSoon] = useState(false);
  useEffect(() => {
    if (!deadline) return;
    const left = deadline - Date.now() - 120_000;
    setSoon(left <= 0);
    const t = setTimeout(() => setSoon(true), Math.max(0, left));
    return () => clearTimeout(t);
  }, [deadline]);
  return soon ? <b role="status">. Побрзај, потоа парчињата се ослободуваат!</b> : null;
}
export function Steps({ at }: { at: 0 | 1 | 2 }) {
  return <ol className="steps wrap wide" aria-label="Чекори">{([['Кошничка', '/cart'], ['Достава', '/checkout/delivery'], ['Плаќање', '']] as const).map(([name, to], i) => <li key={name} aria-current={i === at ? 'step' : undefined}>{i < at ? <Link href={to}>{name}</Link> : name}</li>)}</ol>;
}
export function Bar({ children, right }: { children: React.ReactNode; right?: React.ReactNode }) {
  return <><span>{children}</span><span>{right}</span></>;
}
export function ErrorText({ children }: { children?: string | null }) { return children ? <p className="error" role="alert">{children}</p> : null; }
export function Field({ label, error, ...input }: { label: string; error?: string } & React.InputHTMLAttributes<HTMLInputElement>) {
  return <label className="field"><span>{label}</span><input {...input} aria-invalid={error ? true : undefined} />{error && <em>{error}</em>}</label>;
}
export function EmptyCart() {
  return <main className="wrap page"><h1 className="big">Празна</h1><p>Кошничката е празна. Ако времето истекло, парчињата се вратени во каталогот.</p><Link href="/" className="btn inline">Кон каталогот</Link></main>;
}
