'use client';
import Link from 'next/link';
import { useEffect, useState } from 'react';
import { ErrorText, Pic } from '@/components/ui';
import { useShop } from '@/components/Shop';
import { get, message } from '@/lib/api';
import { CATEGORY, SIZES, fits, money, note, sizeShort } from '@/lib/text';
import type { Category, Piece } from '@/lib/types';

export default function Catalog() {
  const { cart, user } = useShop();
  const [pieces, setPieces] = useState<Piece[] | null>(null);
  const [error, setError] = useState('');
  const [category, setCategory] = useState('');
  const [size, setSize] = useState('');
  const [price, setPrice] = useState('');
  useEffect(() => { get<Piece[]>('/pieces').then(setPieces, (e) => setError(message(e))); }, []);

  const mine = new Set(cart?.items.map((p) => p.id));
  const filtered = category !== '' || size !== '' || price !== '';
  const shown = (pieces ?? []).filter((p) => (!category || p.category === category) && (!size || fits(p.size, size)) && (!price || p.price <= Number(price)));
  const featured = filtered ? undefined : shown.find((p) => p.status === 'AVAILABLE');
  const label = (p: Piece) => (mine.has(p.id) ? 'Во твојата кошничка' : p.status === 'RESERVED' ? 'Резервирано' : null);
  const have = (Object.keys(CATEGORY) as Category[]).filter((c) => pieces?.some((p) => p.category === c));

  return (
    <main>
      <div className="wrap"><h1 className="big">Каталог</h1>
        <div className="filters">
          <button type="button" className={filtered ? '' : 'on'} onClick={() => { setCategory(''); setSize(''); setPrice(''); }}>Сите</button>
          {user?.size && <button type="button" aria-pressed={size === user.size} className={size === user.size ? 'on' : ''} onClick={() => setSize(size === user.size ? '' : user.size!)}>Мојата големина ({user.size})</button>}
          <select aria-label="Категорија" className={category && 'on'} value={category} onChange={(e) => setCategory(e.target.value)}><option value="">Категорија</option>{have.map((c) => <option key={c} value={c}>{CATEGORY[c]}</option>)}</select>
          <select aria-label="Големина" className={size && 'on'} value={size} onChange={(e) => setSize(e.target.value)}><option value="">Големина</option>{Object.keys(SIZES).map((s) => <option key={s}>{s}</option>)}</select>
          <select aria-label="Цена" className={price && 'on'} value={price} onChange={(e) => setPrice(e.target.value)}><option value="">Цена</option>{[300, 400, 500].map((n) => <option key={n} value={n}>до {money(n)}</option>)}</select>
        </div>
        <ErrorText>{error}</ErrorText>
      </div>
      {!pieces && !error && <div className="skeleton" aria-label="Се вчитува" />}
      {featured && (
        <Link href={`/piece/${featured.id}`} className="featured">
          <div className="stage"><span className="hand">{note(featured)}</span><Pic piece={featured} /></div>
          <div className="wrap line"><span className="cond">{featured.title}</span><span className="price">{money(featured.price)}</span></div>
        </Link>
      )}
      <div className="grid">
        {shown.filter((p) => p !== featured).map((p) => (
          <Link key={p.id} href={`/piece/${p.id}`} className={p.status === 'RESERVED' && !mine.has(p.id) ? 'tile off' : 'tile'}>
            <Pic piece={p} />{label(p) && <span className="flag">{label(p)}</span>}
            <b>{p.title}</b><span className="line"><span className="mut">{sizeShort(p.size)}</span><span className="price">{money(p.price)}</span></span>
          </Link>
        ))}
      </div>
      {pieces && shown.length === 0 && <p className="wrap page">Нема парче со овие филтри. Пробај друга големина или цена.</p>}
    </main>
  );
}
