'use client';
import Link from 'next/link';
import { useParams, useRouter } from 'next/navigation';
import { useCallback, useEffect, useState } from 'react';
import { useShop } from '@/components/Shop';
import { Bar, ErrorText, Pic } from '@/components/ui';
import { get, message, send } from '@/lib/api';
import { money, note, sizeText } from '@/lib/text';
import type { Cart, Piece } from '@/lib/types';

export default function PiecePage() {
  const { id } = useParams<{ id: string }>();
  const router = useRouter();
  const { cart, setCart } = useShop();
  const [piece, setPiece] = useState<Piece | null>(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const load = useCallback(() => get<Piece>(`/pieces/${encodeURIComponent(id)}`).then(setPiece), [id]);
  useEffect(() => { load().catch((e) => setError(message(e))); }, [load]);

  async function add() {
    setBusy(true); setError('');
    try { setCart(await send<Cart>('POST', '/cart/items', { pieceId: Number(id) })); router.push('/cart'); }
    catch (e) { setError(message(e)); setBusy(false); void load().catch(() => {}); }
  }
  if (!piece) return <main className="wrap page">{error ? <><ErrorText>{error}</ErrorText><Link href="/" className="btn inline">Кон каталогот</Link></> : <div className="skeleton" aria-label="Се вчитува" />}</main>;
  const mine = cart?.items.some((p) => p.id === piece.id);
  return (
    <main className="split">
      <div className="stage grey"><span className="hand">{note(piece)}</span><Pic piece={piece} /></div>
      <div className="wrap side">
        <div className="line"><h1 className="cond xl">{piece.title}</h1><span className="price xl">{money(piece.price)}</span></div>
        <p className="mut">{sizeText(piece)}, {piece.condition.toLowerCase()}</p>
        <p>{piece.description}</p>
        <p className="mut">Секое парче е само едно. Кога ќе го додадеш, го чуваме 15 минути за тебе.</p>
        <ErrorText>{error}</ErrorText>
        {mine ? <Link href="/cart" className="btn"><Bar right="→">Во кошничка</Bar></Link>
          : piece.status === 'AVAILABLE' ? <button type="button" className="btn" disabled={busy} onClick={add}><Bar right={money(piece.price)}>{busy ? 'Се додава...' : 'Додај во кошничка'}</Bar></button>
          : <button type="button" className="btn" disabled><Bar>{piece.status === 'SOLD' ? 'Продадено' : 'Резервирано'}</Bar></button>}
      </div>
    </main>
  );
}
