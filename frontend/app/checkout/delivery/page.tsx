'use client';
import { useRouter } from 'next/navigation';
import { useEffect, useState } from 'react';
import { useShop } from '@/components/Shop';
import { Bar, Countdown, Hurry, Steps, EmptyCart, Field, Pic } from '@/components/ui';
import { delivery, savedCode, type Delivery } from '@/lib/checkout';
import { money, sizeShort } from '@/lib/text';

const EMPTY: Delivery = { name: '', phone: '', email: '', address: '', city: '' };
function check(d: Delivery) {
  const e: Partial<Delivery> = {};
  if (!d.name.trim()) e.name = 'Внеси име и презиме.';
  if (!/^[+0-9 /-]{6,30}$/.test(d.phone.trim())) e.phone = 'Внеси телефон, на пр. 070 123 456.';
  if (!/^\S+@\S+\.\S+$/.test(d.email.trim())) e.email = 'Внеси исправна e-mail адреса.';
  if (!d.address.trim()) e.address = 'Внеси улица и број.';
  if (!d.city.trim()) e.city = 'Внеси град.';
  return e;
}
export default function DeliveryPage() {
  const router = useRouter();
  const { ready, cart, user } = useShop();
  const [d, setD] = useState<Delivery>(EMPTY);
  const [errors, setErrors] = useState<Partial<Delivery>>({});
  const [discount, setDiscount] = useState(0);
  useEffect(() => {
    if (!ready) return;
    setDiscount(savedCode.get()?.amount ?? 0);
    setD(delivery.get() ?? (user ? { name: user.name, phone: user.phone ?? '', email: user.email, address: user.address ?? '', city: user.city ?? '' } : EMPTY));
  }, [ready, user]);
  if (!ready || !cart) return <main className="wrap page"><div className="skeleton" aria-label="Се вчитува" /></main>;
  if (!cart.items.length) return <EmptyCart />;
  const input = (k: keyof Delivery, label: string, more: React.InputHTMLAttributes<HTMLInputElement>) =>
    <Field label={label} name={k} value={d[k]} error={errors[k]} onChange={(e) => { setD({ ...d, [k]: e.target.value }); setErrors({ ...errors, [k]: undefined }); }} {...more} />;
  function submit(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const found = check(d);
    setErrors(found);
    const first = Object.keys(found)[0];
    if (first) { (e.currentTarget.elements.namedItem(first) as HTMLInputElement | null)?.focus(); return; }
    delivery.set(d); router.push('/checkout/payment');
  }
  return (
    <main><form onSubmit={submit} noValidate>
      <div className="cherry"><div className="wrap line"><span>Парчињата се твои уште <Countdown /> минути<Hurry /></span></div></div>
      <Steps at={1} />
      <div className="checkout"><div className="wrap narrow"><h1 className="big">Достава</h1>
        <p className="mut">{user ? 'Податоците се од твојот профил. Провери ги.' : 'Можеш да нарачаш и без профил.'}</p>
        {input('name', 'Име и презиме', { autoComplete: 'name', maxLength: 120 })}{input('phone', 'Телефон', { type: 'tel', autoComplete: 'tel' })}{input('email', 'E-mail за потврда', { type: 'email', autoComplete: 'email', maxLength: 160 })}
        <div className="pair">{input('address', 'Адреса', { autoComplete: 'street-address', maxLength: 200 })}{input('city', 'Град', { autoComplete: 'address-level2', maxLength: 80 })}</div>
      </div>
      <div className="blue"><div className="wrap narrow"><div className="line"><h2 className="cond">Курир</h2><span className="cond">{cart.deliveryPrice ? money(cart.deliveryPrice) : 'Бесплатно'}</span></div>
        <p>Доставата е бесплатна за нарачки од 1.000 ден. нагоре. Бројот за следење го добиваш веднаш по нарачката.</p>
        <div className="thumbs">{cart.items.map((p) => <Pic key={p.id} piece={p} />)}</div>
        <div className="wide"><dl>{cart.items.map((p) => <div key={p.id}><dt>{p.title}<span className="mut"> {sizeShort(p.size)}</span></dt><dd>{money(p.price)}</dd></div>)}{discount > 0 && <div><dt>Попуст</dt><dd>−{money(discount)}</dd></div>}<div className="total"><dt>Вкупно</dt><dd>{money(cart.total - discount)}</dd></div></dl>
          <button type="submit" className="btn"><Bar right="→">Кон плаќање</Bar></button></div></div></div></div>
      <button type="submit" className="btn sticky"><Bar right={money(cart.total - discount)}>Кон плаќање</Bar></button>
    </form></main>
  );
}
