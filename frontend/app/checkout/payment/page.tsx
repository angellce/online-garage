'use client';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useEffect, useState } from 'react';
import { useShop } from '@/components/Shop';
import { Bar, Countdown, Hurry, Steps, EmptyCart, ErrorText, Pic } from '@/components/ui';
import { message, send } from '@/lib/api';
import { delivery, savedCode, seenOrder, type Code, type Delivery } from '@/lib/checkout';
import { money, sizeText } from '@/lib/text';
import type { Order } from '@/lib/types';

export default function PaymentPage() {
  const router = useRouter();
  const { ready, cart, reload } = useShop();
  const [to, setTo] = useState<Delivery | null>(null);
  const [code, setCode] = useState<Code | null>(null);
  const [method, setMethod] = useState<'CARD' | 'CASH'>('CARD');
  const [cpay, setCpay] = useState(false);
  const [busy, setBusy] = useState(false);
  const [done, setDone] = useState(false);
  const [error, setError] = useState('');
  useEffect(() => { const d = delivery.get(); if (!d) router.replace('/checkout/delivery'); setTo(d); setCode(savedCode.get()); }, [router]);

  if (!ready || !cart || !to || done) return <main className="wrap page"><div className="skeleton" aria-label="Се вчитува" /></main>;
  if (!cart.items.length) return <EmptyCart />;
  const total = cart.total - (code?.amount ?? 0);

  async function place(cardToken?: string) {
    setBusy(true); setError('');
    try {
      const o = await send<Order>('POST', '/orders', { ...to, method, cardToken, code: code?.code });
      seenOrder.set(o.id, o.recipientEmail); savedCode.set(null); delivery.set(null); setDone(true);
      router.replace(`/order/${o.id}?new=1`); void reload();
    } catch (e) { setError(message(e)); setCpay(false); setBusy(false); void reload(); }
  }
  const pay = () => (method === 'CARD' ? setCpay(true) : void place());
  const payText = method === 'CARD' ? 'Плати' : busy ? 'Се испраќа...' : 'Нарачај';
  if (cpay) return (
    <main className="cpay wrap narrow"><p className="sim">Симулација. Нема вистинска наплата и не се внесуваат податоци од картичка.</p>
      <h1 className="cond xl">CPay (демо)</h1><p>Продавач: Online Garage</p><p className="cond xl">{money(total)}</p>
      <button type="button" className="btn" disabled={busy} onClick={() => place('DEMO_APPROVE')}><Bar>{busy ? 'Се плаќа...' : 'Одобри плаќање'}</Bar></button>
      <button type="button" className="btn ghost" disabled={busy} onClick={() => place('DEMO_DECLINE')}><Bar>Одбиј плаќање</Bar></button>
      <button type="button" className="link" disabled={busy} onClick={() => setCpay(false)}>Назад кон продавницата</button></main>
  );
  const option = (m: 'CARD' | 'CASH', title: string, text: string) => (
    <label className={method === m ? 'option on' : 'option'}><input type="radio" name="method" checked={method === m} onChange={() => setMethod(m)} />
      <span className="wrap narrow line"><span><span className="cond">{title}</span><span>{text}</span></span>{method === m && <svg width="30" viewBox="0 0 30 30" aria-hidden><path d="M4 16 L12 24 L27 6" fill="none" stroke="currentColor" strokeWidth="3.5" /></svg>}</span></label>
  );
  return (
    <main>
      <div className="cherry"><div className="wrap line"><span>Парчињата се твои уште <Countdown /> минути<Hurry /></span></div></div>
      <Steps at={2} />
      <div className="checkout pay"><div><div className="wrap narrow"><h1 className="big">Плаќање</h1><ErrorText>{error}</ErrorText></div>
      <fieldset><legend className="sr">Начин на плаќање</legend>{option('CARD', 'Со картичка', 'Се отвора страницата на CPay (симулација).')}{option('CASH', 'Во готово', 'Му плаќаш на курирот при достава.')}</fieldset></div>
      <div className="wrap narrow summary"><h2 className="cond wide">Твојата нарачка</h2>
        <div className="rows">{cart.items.map((p) => <div key={p.id}><span className="thumb"><Pic piece={p} /></span><span><b>{p.title}</b><span className="mut">{sizeText(p)}</span></span><span className="price">{money(p.price)}</span></div>)}</div>
        <dl>{code && <div><dt>Попуст ({code.code})</dt><dd>−{money(code.amount)}</dd></div>}<div><dt>Достава</dt><dd>{cart.deliveryPrice ? money(cart.deliveryPrice) : 'Бесплатно'}</dd></div><div className="total"><dt>Вкупно</dt><dd>{money(total)}</dd></div></dl>
        <p className="mut">Се доставува на: {to.name}, {to.address}, {to.city}. <Link href="/checkout/delivery">Измени</Link></p>
        <button type="button" className="btn wide" disabled={busy} onClick={pay}><Bar right={money(total)}>{payText}</Bar></button>
      </div></div>
      <button type="button" className="btn sticky" disabled={busy} onClick={pay}><Bar right={money(total)}>{payText}</Bar></button>
    </main>
  );
}
