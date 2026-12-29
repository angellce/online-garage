'use client';
import Link from 'next/link';
import { useParams, useRouter } from 'next/navigation';
import { useEffect, useState } from 'react';
import { OrderDetails } from '@/components/OrderDetails';
import { ErrorText } from '@/components/ui';
import { message, send } from '@/lib/api';
import { seenOrder } from '@/lib/checkout';
import type { Order } from '@/lib/types';

export default function OrderPage() {
  const { id } = useParams<{ id: string }>();
  const router = useRouter();
  const [order, setOrder] = useState<Order | null>(null);
  const [fresh, setFresh] = useState(false);
  const [error, setError] = useState('');
  useEffect(() => {
    const email = seenOrder.get(id);
    if (!email) { router.replace('/track'); return; }
    setFresh(new URLSearchParams(window.location.search).has('new'));
    send<Order>('POST', '/track', { orderId: Number(id), email }).then(setOrder, (e) => setError(message(e)));
  }, [id, router]);
  return (
    <main className="wrap narrow page">
      {fresh ? <h1 className="big two">Фала{order && <>,<br />{order.recipientName.split(' ')[0]}</>}!</h1> : <h1 className="big">Нарачка</h1>}
      <p>{fresh ? <>Нарачката <b>#{id}</b> е примена. Запиши го бројот, со него и со твојот e-mail можеш да ја следиш пратката.</> : <b>#{id}</b>}</p>
      <ErrorText>{error}</ErrorText>
      {order ? <OrderDetails order={order} onChange={setOrder} /> : !error && <div className="skeleton" aria-label="Се вчитува" />}
      <p><Link href="/">Кон каталогот</Link></p>
    </main>
  );
}
