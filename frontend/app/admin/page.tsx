'use client';
import { useCallback, useEffect, useState } from 'react';
import { ErrorText } from '@/components/ui';
import { get, message, send } from '@/lib/api';
import { ORDER, SHIPMENT, date, money } from '@/lib/text';
import type { Order, ShipmentStatus } from '@/lib/types';

const ACTION: Partial<Record<ShipmentStatus, string>> = { PICKED_UP: 'Предадена на курир', IN_TRANSIT: 'Во транзит', OUT_FOR_DELIVERY: 'Тргна на достава', DELIVERED: 'Доставена', FAILED_ATTEMPT: 'Неуспешен обид', RETURNING: 'Врати ја', RETURNED: 'Пристигна назад', CANCELLED: 'Откажи' };
export default function AdminOrders() {
  const [orders, setOrders] = useState<Order[] | null>(null);
  const [open, setOpen] = useState(false);
  const [busy, setBusy] = useState<number | null>(null);
  const [error, setError] = useState('');
  const load = useCallback(() => get<Order[]>('/admin/orders').then(setOrders, (e) => setError(message(e))), []);
  useEffect(() => { void load(); }, [load]);
  async function move(o: Order, status: ShipmentStatus) {
    if (status === 'CANCELLED' && !window.confirm(`Да се откаже нарачката #${o.id}?`)) return;
    setBusy(o.id); setError('');
    try { const next = await send<Order>('PUT', `/admin/orders/${o.id}/shipment`, { status }); setOrders((all) => all?.map((x) => (x.id === o.id ? next : x)) ?? null); } catch (e) { setError(message(e)); void load(); }
    setBusy(null);
  }
  async function reset() {
    if (!window.confirm('Ова ги брише сите нарачки, профили и парчиња и ги враќа почетните демо податоци. Да продолжам?')) return;
    try { await send('POST', '/admin/reset', {}); window.location.assign('/admin'); } catch (e) { setError(message(e)); }
  }
  const shown = orders?.filter((o) => !open || (o.shipment?.next.length ?? 0) > 0);
  return (
    <><h1 className="big">Нарачки</h1>
      <label className="check"><input type="checkbox" checked={open} onChange={(e) => setOpen(e.target.checked)} /><span>Само отворени</span></label><ErrorText>{error}</ErrorText>
      {!orders && !error && <div className="skeleton" />}
      <div className="cards">{shown?.map((o) => (
        <article key={o.id}><div className="line"><h2 className="cond">#{o.id}</h2><span className="price">{money(o.total)}</span></div>
          <p><b>{o.recipientName}</b><br /><span className="mut">{o.deliveryAddress}, {o.phone}</span></p>
          <p>{o.items.map((i) => i.piece.title + (i.fromRecommendation ? ' (од препорака)' : '')).join(', ')}</p>
          <p className="mut">{date(o.createdAt)}. {ORDER[o.status]}. {o.paymentMethod === 'CARD' ? 'Картичка' : o.paymentStatus === 'COLLECTED' ? 'Готово, наплатено' : 'Готово, не е наплатено'}.</p>
          {o.shipment && <div className="state"><b>{SHIPMENT[o.shipment.status]}</b>{o.shipment.attempts > 0 && <span className="mut"> (неуспешни обиди: {o.shipment.attempts})</span>}
            {o.shipment.next.length > 0 && <div className="actions">{[...o.shipment.next].sort((a) => (a === 'CANCELLED' || a === 'FAILED_ATTEMPT' ? 1 : -1)).map((s) => <button key={s} type="button" disabled={busy === o.id} className={s === 'CANCELLED' || s === 'FAILED_ATTEMPT' ? 'second' : ''} onClick={() => move(o, s)}>{ACTION[s]}</button>)}</div>}</div>}
        </article>))}</div>
      {shown?.length === 0 && <p>Нема отворени нарачки.</p>}
      <p className="danger"><button type="button" className="link" onClick={reset}>Врати ги демо податоците</button></p></>
  );
}
