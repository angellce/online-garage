'use client';
import Link from 'next/link';
import { useEffect, useState } from 'react';
import { useShop } from '@/components/Shop';
import { Bar, Countdown, Hurry, Steps, EmptyCart, ErrorText, Pic } from '@/components/ui';
import { message, send } from '@/lib/api';
import { savedCode, type Code } from '@/lib/checkout';
import { money, note, sizeText } from '@/lib/text';
import type { Cart, Piece } from '@/lib/types';

export default function CartPage() {
  const { ready, cart, setCart } = useShop();
  const [error, setError] = useState('');
  const [codeError, setCodeError] = useState('');
  const [input, setInput] = useState('');
  const [code, setCode] = useState<Code | null>(null);
  const [busy, setBusy] = useState(false);
  const [said, setSaid] = useState('');

  const total = cart?.itemsTotal ?? 0;
  useEffect(() => {
    const old = savedCode.get();
    if (!old || total === 0) return;
    let stale = false;
    send<Code>('POST', '/cart/discount', { code: old.code }).then((c) => { if (!stale) { setCode(c); savedCode.set(c); } }, (e) => { if (!stale) { setCode(null); savedCode.set(null); setCodeError(message(e)); } });
    return () => { stale = true; };
  }, [total]);

  if (!ready || !cart) return <main className="wrap page"><div className="skeleton" aria-label="Се вчитува" /></main>;
  if (cart.items.length === 0) return <EmptyCart />;

  async function change(action: () => Promise<Cart>, text: string) {
    setBusy(true); setError('');
    try { setCart(await action()); setSaid(text); } catch (e) { setError(message(e)); }
    setBusy(false);
  }
  const add = (p: Piece) => change(() => send<Cart>('POST', '/cart/items', { pieceId: p.id }), `${p.title}: додадено во кошничката.`);
  const remove = (p: Piece) => change(() => send<Cart>('DELETE', `/cart/items/${p.id}`), `${p.title}: отстрането.`);
  async function apply(e: React.FormEvent) {
    e.preventDefault(); setCodeError('');
    try { const c = await send<Code>('POST', '/cart/discount', { code: input.trim() }); setCode(c); savedCode.set(c); setInput(''); } catch (x) { setCodeError(message(x)); }
  }
  const n = cart.items.length, one = n === 1 ? cart.items[0] : null, recs = cart.recommendations;
  return (
    <main>
      <div className="cherry"><div className="wrap line"><span>{one ? 'Твое е' : 'Твои се'} уште <Countdown /> минути<Hurry /></span><span>{n} {n === 1 ? 'парче' : 'парчиња'}</span></div></div>
      <Steps at={0} />
      <div className="cartgrid">
        <section>
          <div className={`stage grey hero n${Math.min(n, 4)}`}>
            <h1 className="big">Кошничка</h1>
            <div className="heroes">{cart.items.slice(0, 4).map((p) => <Pic key={p.id} piece={p} />)}</div>
            {one && <span className="hand arrow">{note(one)}<svg width="46" height="44" viewBox="0 0 46 44" aria-hidden><path d="M38 3 C40 20 28 32 8 35 M19 26 L8 35 L20 42" fill="none" stroke="currentColor" strokeWidth="2.6" strokeLinecap="round" /></svg></span>}
          </div>
          <div className="wrap">
            {cart.items.map((p) => (
              <div key={p.id} className="cartitem"><div className="line"><h2 className="cond">{p.title}</h2><span className="price l">{money(p.price)}</span></div>
                <div className="line"><span className="mut">{sizeText(p)}</span><button type="button" className="link" disabled={busy} onClick={() => remove(p)} aria-label={`Отстрани ${p.title}`}>Отстрани</button></div></div>
            ))}
            {recs.length > 0 && <a className="jump" href="#look"><span className="hand">Заокружи го изгледот</span><span className="minis">{recs.map((p) => <Pic key={p.id} piece={p} />)}</span><b aria-hidden>↓</b></a>}
            <ErrorText>{error}</ErrorText><p className="sr" role="status">{said}</p>
          </div>
        </section>
        <section className="wrap sums">
          <p>{cart.missingForFreeDelivery > 0 ? <><b>Уште {money(cart.missingForFreeDelivery)}</b> до бесплатна достава</> : <b>Имаш бесплатна достава!</b>}</p>
          <div className="progress"><i style={{ width: `${Math.min(100, cart.itemsTotal / (cart.itemsTotal + cart.missingForFreeDelivery) * 100)}%` }} /></div>
          {code ? <div className="code"><span>Код <b>{code.code}</b></span><button type="button" className="link" onClick={() => { setCode(null); savedCode.set(null); }}>Отстрани код</button></div>
            : <form className="code" onSubmit={apply}><input aria-label="Код за попуст" placeholder="Код за попуст" value={input} onChange={(e) => setInput(e.target.value)} maxLength={30} autoComplete="off" autoCapitalize="characters" /><button type="submit" disabled={!input.trim()}>Примени</button></form>}
          <ErrorText>{codeError}</ErrorText>
          <dl><div><dt>Парчиња</dt><dd>{money(cart.itemsTotal)}</dd></div>{code && <div><dt>Попуст</dt><dd>−{money(code.amount)}</dd></div>}<div><dt>Достава</dt><dd>{cart.deliveryPrice ? money(cart.deliveryPrice) : 'Бесплатно'}</dd></div>
            <div className="total"><dt>Вкупно</dt><dd>{money(cart.total - (code?.amount ?? 0))}</dd></div></dl>
          <Link href="/checkout/delivery" className="btn wide"><Bar right="→">Кон достава</Bar></Link>
        </section>
      </div>
      {recs.length > 0 && (
        <section className="look" aria-labelledby="look"><div className="wrap">
          <div className="lookhead"><h2 id="look" className="big two">Заокружи<br />го изгледот</h2>
          <div className="with"><Pic piece={cart.items[0]} /><p><b>{n === 1 ? `Одат со: ${cart.items[0].title}` : 'Одат со твоите парчиња'}</b><br />{cart.missingForFreeDelivery > 0 ? `Уште ${money(cart.missingForFreeDelivery)} до бесплатна достава` : 'Доставата веќе ти е бесплатна'}</p></div></div>
          <div className={`recs r${recs.length}`}>{recs.map((p) => (
            <article key={p.id}><Link href={`/piece/${p.id}`}><Pic piece={p} /></Link><div><b>{p.title}</b><span className="mut">{sizeText(p)}</span><div className="line"><span className="price">{money(p.price)}</span><button type="button" disabled={busy} onClick={() => add(p)} aria-label={`Додај ${p.title}`}>Додај</button></div></div></article>
          ))}</div>
        </div></section>
      )}
      <Link href="/checkout/delivery" className="btn sticky"><Bar right={money(cart.total - (code?.amount ?? 0))}>Кон достава</Bar></Link>
    </main>
  );
}
