'use client';
import { useState } from 'react';
import { message, send } from '@/lib/api';
import { ORDER, SHIPMENT, money, sizeText } from '@/lib/text';
import type { Order, ShipmentStatus } from '@/lib/types';
import { useShop } from './Shop';
import { ErrorText, Pic } from './ui';

const PATH: [ShipmentStatus, string][] = [['CREATED', 'Нарачана'], ['PICKED_UP', 'Преземена'], ['IN_TRANSIT', 'Транзит'], ['OUT_FOR_DELIVERY', 'Достава'], ['DELIVERED', 'Доставена']];
export function OrderDetails({ order, onChange }: { order: Order; onChange: (o: Order) => void }) {
  const { reload } = useShop();
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const s = order.shipment;
  const step = s ? PATH.findIndex(([x]) => x === s.status) : -1;
  async function cancel() {
    if (!window.confirm('Сигурно сакаш да ја откажеш нарачката?')) return;
    setBusy(true); setError('');
    try { onChange(await send<Order>('POST', `/orders/${order.id}/cancel`, { email: order.recipientEmail })); void reload(); } catch (e) { setError(message(e)); }
    setBusy(false);
  }
  return (
    <>
      {s && <section className="ship"><div className="line"><h2 className="cond">{SHIPMENT[s.status]}</h2><span className="mut">Обиди: {s.attempts}/2</span></div>
        <p>Број за следење: <b>{s.trackingNumber}</b></p>
        {step >= 0 && <ol>{PATH.map(([x, name], i) => <li key={x} className={i <= step ? 'done' : ''} aria-current={i === step ? 'step' : undefined}>{name}</li>)}</ol>}</section>}
      <div className="rows">{order.items.map((i) => <div key={i.piece.id}><span className="thumb"><Pic piece={i.piece} /></span><span><b>{i.piece.title}</b><span className="mut">{sizeText(i.piece)}</span></span><span className="price">{money(i.price)}</span></div>)}</div>
      <dl>{order.discountAmount > 0 && <div><dt>Попуст</dt><dd>−{money(order.discountAmount)}</dd></div>}<div><dt>Достава</dt><dd>{order.deliveryPrice ? money(order.deliveryPrice) : 'Бесплатно'}</dd></div><div className="total"><dt>Вкупно</dt><dd>{money(order.total)}</dd></div></dl>
      <p className="mut">{ORDER[order.status]}. {order.paymentMethod === 'CARD' ? 'Платено со картичка (симулација).' : order.paymentStatus === 'COLLECTED' ? 'Платено во готово.' : 'Плаќање во готово при достава.'} </p>
      <p>За: <b>{order.recipientName}</b><br />{order.deliveryAddress}</p>
      {order.status === 'CANCELLED' && order.paymentMethod === 'CARD' && <p>Парите ги враќа управителот преку CPay (симулација).</p>}
      <ErrorText>{error}</ErrorText>
      {s?.next.includes('CANCELLED') && <button type="button" className="link" disabled={busy} onClick={cancel}>Откажи нарачка</button>}
    </>
  );
}
