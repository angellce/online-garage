'use client';
import { useCallback, useEffect, useState } from 'react';
import { Bar, ErrorText, Field, Pic } from '@/components/ui';
import { get, message, send } from '@/lib/api';
import { CATEGORY, SIZES, money, sizeText } from '@/lib/text';
import type { Category, Piece } from '@/lib/types';

const LABELS = ['UNI', ...new Set(Object.values(SIZES).flat())];
const STATUS = { AVAILABLE: 'Достапно', RESERVED: 'Резервирано', SOLD: 'Продадено' };
const EMPTY = { title: '', description: '', category: '', size: '', price: '', condition: 'Многу добра состојба', imageUrl: '' };
export default function AdminPieces() {
  const [pieces, setPieces] = useState<Piece[] | null>(null);
  const [f, setF] = useState(EMPTY);
  const [error, setError] = useState('');
  const [formError, setFormError] = useState('');
  const [sold, setSold] = useState(false);
  const load = useCallback(() => get<Piece[]>('/admin/pieces').then(setPieces, (e) => setError(message(e))), []);
  useEffect(() => { void load(); }, [load]);
  const set = (k: keyof typeof f) => (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>) => setF({ ...f, [k]: e.target.value });
  async function add(e: React.FormEvent) {
    e.preventDefault(); setFormError('');
    if (!f.category) { setFormError('Избери категорија.'); return; }
    try { await send('POST', '/admin/pieces', { ...f, price: Number(f.price) }); setF(EMPTY); await load(); } catch (x) { setFormError(message(x)); }
  }
  async function price(p: Piece) {
    const v = window.prompt(`Нова цена за „${p.title}“ (ден.)`, String(p.price));
    if (v === null) return;
    setError('');
    if (!/^\d+$/.test(v.trim())) { setError('Цената треба да биде цел број.'); return; }
    try { await send('PUT', `/admin/pieces/${p.id}/price`, { price: Number(v) }); await load(); } catch (x) { setError(message(x)); }
  }
  return (
    <><h1 className="big">Парчиња</h1>
      <details className="add"><summary className="cond">Додај парче</summary><form onSubmit={add} className="narrow">
        <Field label="Наслов" value={f.title} onChange={set('title')} maxLength={120} /><Field label="Опис" value={f.description} onChange={set('description')} maxLength={1000} />
        <div className="pair"><label className="field"><span>Категорија</span><select value={f.category} onChange={set('category')}><option value="">Избери</option>{(Object.keys(CATEGORY) as Category[]).map((c) => <option key={c} value={c}>{CATEGORY[c]}</option>)}</select></label>
          <label className="field"><span>Големина</span><select value={f.size} onChange={set('size')}><option value="">Избери</option>{LABELS.map((s) => <option key={s} value={s}>{s === 'UNI' ? 'Универзална' : s}</option>)}</select></label></div>
        <div className="pair"><Field label="Состојба" value={f.condition} onChange={set('condition')} maxLength={60} /><Field label="Цена (ден.)" inputMode="numeric" value={f.price} onChange={set('price')} /></div>
        <Field label="Линк до слика (Cloudinary, https://...)" value={f.imageUrl} onChange={set('imageUrl')} maxLength={400} />
        <ErrorText>{formError}</ErrorText><button type="submit" className="btn"><Bar right="+">Објави</Bar></button></form></details>
      <label className="check"><input type="checkbox" checked={sold} onChange={(e) => setSold(e.target.checked)} /><span>Прикажи и продадени</span></label><ErrorText>{error}</ErrorText>
      {!pieces && !error && <div className="skeleton" />}
      <div className="rows">{pieces?.filter((p) => sold || p.status !== 'SOLD').map((p) => <div key={p.id}><span className="thumb"><Pic piece={p} /></span><span><b>{p.title}</b><span className="mut">{sizeText(p)}, {CATEGORY[p.category].toLowerCase()}</span><span className={`tag ${p.status}`}>{STATUS[p.status]}</span></span>
        <span className="right"><span className="price">{money(p.price)}</span>{p.status === 'AVAILABLE' && <button type="button" className="link" onClick={() => price(p)} aria-label={`Смени цена за ${p.title}`}>Смени</button>}</span></div>)}</div></>
  );
}
