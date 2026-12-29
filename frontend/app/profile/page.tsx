'use client';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useEffect, useState } from 'react';
import { useShop } from '@/components/Shop';
import { Bar, ErrorText, Field } from '@/components/ui';
import { ApiError, get, message, send } from '@/lib/api';
import { delivery, savedCode, seenOrder } from '@/lib/checkout';
import { ORDER, SIZES, date, money } from '@/lib/text';
import type { Discount, Order, User } from '@/lib/types';

export default function Profile() {
  const router = useRouter();
  const { reload } = useShop();
  const [data, setData] = useState<{ user: User; orders: Order[]; codes: Discount[] } | null>(null);
  const [error, setError] = useState('');
  const [saved, setSaved] = useState(false);
  useEffect(() => { get<NonNullable<typeof data>>('/profile').then(setData, (e) => (e instanceof ApiError && e.status === 401 ? router.replace('/login') : setError(message(e)))); }, [router]);
  if (!data) return <main className="wrap page"><ErrorText>{error}</ErrorText>{!error && <div className="skeleton" aria-label="Се вчитува" />}</main>;
  const u = data.user;
  const set = (k: keyof User) => (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>) => { setSaved(false); setData({ ...data, user: { ...u, [k]: e.target.value } }); };
  async function save(e: React.FormEvent) { e.preventDefault(); setError(''); try { await send('PUT', '/profile', { name: u.name, phone: u.phone, size: u.size, address: u.address, city: u.city }); delivery.set(null); setSaved(true); void reload(); } catch (x) { setError(message(x)); } }
  async function logout() { await send('POST', '/auth/logout'); delivery.set(null); savedCode.set(null); await reload(); router.push('/'); }
  return (
    <main className="wrap narrow page"><h1 className="big">Профил</h1>
      {data.codes.filter((c) => c.active).map((c) => <div key={c.id} className="welcome"><span className="hand">Добредојде назад!</span><p>Твој личен код: <b className="cond">{c.code}</b><br />{c.value}% попуст за нарачка од најмалку {money(c.minAmount)}</p></div>)}
      <form onSubmit={save}><Field label="Име и презиме" required value={u.name} onChange={set('name')} /><label className="field"><span>Големина</span><select value={u.size ?? ''} onChange={set('size')}><option value="">Не е избрана</option>{Object.keys(SIZES).map((s) => <option key={s}>{s}</option>)}</select></label>
        <Field label="Телефон" type="tel" value={u.phone ?? ''} onChange={set('phone')} /><div className="pair"><Field label="Адреса" value={u.address ?? ''} onChange={set('address')} /><Field label="Град" value={u.city ?? ''} onChange={set('city')} /></div>
        <ErrorText>{error}</ErrorText><button type="submit" className="btn"><Bar right={saved ? '✓' : ''}>{saved ? 'Зачувано' : 'Зачувај'}</Bar></button></form>
      <h2 className="cond">Мои нарачки</h2>
      {data.orders.length === 0 && <p className="mut">Сè уште немаш нарачки.</p>}
      <div className="orders">{data.orders.map((o) => { const row = <><b>#{o.id}</b><span>{date(o.createdAt)}<span className="mut">{ORDER[o.status]}{!o.shipment && ', од Instagram'}</span></span><span className="price">{money(o.total)}</span></>;
        return o.shipment ? <Link key={o.id} href={`/order/${o.id}`} onClick={() => seenOrder.set(o.id, o.recipientEmail)}>{row}</Link> : <div key={o.id}>{row}</div>; })}</div>
      <button type="button" className="link" onClick={logout}>Одјави се</button></main>
  );
}
