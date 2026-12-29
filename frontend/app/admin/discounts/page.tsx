'use client';
import { useCallback, useEffect, useState } from 'react';
import { Bar, ErrorText, Field } from '@/components/ui';
import { get, message, send } from '@/lib/api';
import { date, money } from '@/lib/text';
import type { Discount } from '@/lib/types';

const EMPTY = { code: '', type: 'PERCENT', value: '10', minAmount: '0', validFrom: '', validTo: '' };
export default function AdminDiscounts() {
  const [all, setAll] = useState<Discount[] | null>(null);
  const [f, setF] = useState(EMPTY);
  const [error, setError] = useState('');
  const load = useCallback(() => get<Discount[]>('/admin/discounts').then(setAll, (e) => setError(message(e))), []);
  useEffect(() => { void load(); }, [load]);
  const set = (k: keyof typeof f) => (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>) => setF({ ...f, [k]: e.target.value });
  async function add(e: React.FormEvent) {
    e.preventDefault(); setError('');
    if (!f.validFrom || !f.validTo) { setError('Избери од кога до кога важи кодот.'); return; }
    try { await send('POST', '/admin/discounts', { ...f, value: Number(f.value), minAmount: Number(f.minAmount) }); setF(EMPTY); await load(); } catch (x) { setError(message(x)); }
  }
  return (
    <><h1 className="big">Попусти</h1>
      <details className="add"><summary className="cond">Нов код</summary><form onSubmit={add} className="narrow">
        <Field label="Код (на пр. BLACKFRIDAY)" value={f.code} onChange={set('code')} maxLength={30} />
        <div className="pair"><label className="field"><span>Тип</span><select value={f.type} onChange={set('type')}><option value="PERCENT">Процент</option><option value="AMOUNT">Износ во денари</option></select></label><Field label={f.type === 'PERCENT' ? 'Процент' : 'Износ'} inputMode="numeric" value={f.value} onChange={set('value')} /></div>
        <Field label="Минимален износ на нарачка (ден.)" inputMode="numeric" value={f.minAmount} onChange={set('minAmount')} />
        <div className="pair"><Field label="Важи од" type="date" value={f.validFrom} onChange={set('validFrom')} /><Field label="Важи до" type="date" value={f.validTo} onChange={set('validTo')} /></div>
        <button type="submit" className="btn"><Bar right="+">Креирај код</Bar></button></form></details>
      <ErrorText>{error}</ErrorText>
      <div className="scroll"><table><thead><tr><th>Код</th><th>Тип</th><th>Попуст</th><th>Минимум</th><th>Важи до</th></tr></thead>
        <tbody>{all?.map((d) => <tr key={d.id}><td><b>{d.code}</b></td><td>{d.type === 'LOYALTY' ? 'Лојалност (личен)' : 'За сите'}</td><td>{d.type === 'AMOUNT' ? money(d.value) : `${d.value}%`}</td><td>{money(d.minAmount)}</td><td>{date(d.validTo)}</td></tr>)}</tbody></table></div></>
  );
}
