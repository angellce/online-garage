'use client';
import { useState } from 'react';
import { OrderDetails } from '@/components/OrderDetails';
import { Bar, ErrorText, Field } from '@/components/ui';
import { message, send } from '@/lib/api';
import type { Order } from '@/lib/types';

export default function Track() {
  const [id, setId] = useState('');
  const [email, setEmail] = useState('');
  const [order, setOrder] = useState<Order | null>(null);
  const [error, setError] = useState('');
  async function submit(e: React.FormEvent) {
    e.preventDefault(); setError(''); setOrder(null);
    const number = id.trim().replace(/^#/, '');
    if (!/^\d+$/.test(number)) { setError('Внеси го бројот на нарачката, на пр. #1042.'); return; }
    try { setOrder(await send<Order>('POST', '/track', { orderId: Number(number), email })); } catch (x) { setError(message(x)); }
  }
  return (
    <main className="wrap narrow page"><h1 className="big">Следи</h1>
      <form onSubmit={submit}><Field label="Број на нарачка, на пр. #1042" value={id} onChange={(e) => setId(e.target.value)} /><Field label="E-mail од нарачката" type="email" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} />
        <ErrorText>{error}</ErrorText><button type="submit" className="btn"><Bar right="→">Најди пратка</Bar></button></form>
      {order && <h2 className="cond xl">Нарачка #{order.id}</h2>}
      {order && <OrderDetails order={order} onChange={setOrder} />}
    </main>
  );
}
