'use client';
import { useEffect, useState } from 'react';
import { ErrorText } from '@/components/ui';
import { get, message } from '@/lib/api';
import { SHIPMENT, money } from '@/lib/text';
import type { ShipmentStatus } from '@/lib/types';

interface Report {
  returning: { dm_buyers: number; returned_buyers: number; codes_used: number };
  average: { web: number; orders: number; instagram: number };
  averageByWeek: { week: string; average: number; orders: number }[];
  recommendation: { orders: number; with_recommendation: number; revenue: number; average_with: number; average_without: number };
  delivery: { shipments: number; failed_first: number; returned: number; cash_to_collect: number };
  deliveryByStatus: { status: ShipmentStatus; count: number }[];
}
const GOAL = { returning: 20, average: 600, visits: 30 };
const iso = (d: Date) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
const ago = (days: number) => { const d = new Date(); d.setDate(d.getDate() - days); return iso(d); };
const pct = (a: number, b: number) => (b ? Math.round((a / b) * 100) : 0);
const day = (s: string) => `${Number(s.slice(8))}.${Number(s.slice(5, 7))}`;

function Card({ title, why, children }: { title: string; why: string; children: React.ReactNode }) {
  return <section className="report"><h2 className="cond">{title}</h2><p className="mut">{why}</p>{children}</section>;
}
function Goal({ value, goal, unit }: { value: string; goal: string; unit?: boolean }) {
  return <div className="headline"><strong className="big">{value}</strong><span className={unit ? 'met yes' : 'met'}>{unit ? '✓ Целта е исполнета' : '○ Под целта'}<br />Цел: {goal}</span></div>;
}
function Weeks({ data }: { data: Report['averageByWeek'] }) {
  const max = Math.max(GOAL.average, ...data.map((d) => d.average)) * 1.18;
  const at = (v: number) => `${(v / max) * 100}%`;
  return (
    <figure><figcaption>Просечна вредност по недела (ден.)</figcaption>
      <div className="bars"><div className="goal" style={{ bottom: at(GOAL.average) }}><span>цел 600</span></div>
        {data.map((d) => <div key={d.week} className="col" tabIndex={0}><span className="v" style={{ bottom: at(d.average) }}>{d.average}</span><i style={{ height: at(d.average) }} /><span className="tip" role="tooltip">Недела од {day(d.week)}<br /><b>{money(d.average)}</b><br />нарачки: {d.orders}</span></div>)}</div>
      <div className="labels">{data.map((d) => <span key={d.week}>{day(d.week)}</span>)}</div></figure>
  );
}
export default function Reports() {
  const [from, setFrom] = useState(ago(180));
  const [to, setTo] = useState(ago(0));
  const [r, setR] = useState<Report | null>(null);
  const [error, setError] = useState('');
  useEffect(() => {
    if (!from || !to) return;
    let old = false;
    get<Report>(`/admin/reports?from=${from}&to=${to}`).then((x) => { if (!old) { setR(x); setError(''); } }, (e) => { if (!old) setError(message(e)); });
    return () => { old = true; };
  }, [from, to]);
  const back = r ? pct(r.returning.returned_buyers, r.returning.dm_buyers) : 0;
  const x = r?.recommendation, most = Math.max(1, x?.average_with ?? 0, x?.average_without ?? 0);
  return (
    <><h1 className="big">Извештаи</h1>
      <div className="period">{[[30, '30 дена'], [180, '6 месеци']].map(([n, t]) => <button key={n} type="button" className={from === ago(Number(n)) && to === ago(0) ? 'on' : ''} onClick={() => { setFrom(ago(Number(n))); setTo(ago(0)); }}>{t}</button>)}
        <label>Од <input type="date" value={from} max={to} onChange={(e) => setFrom(e.target.value)} /></label><label>До <input type="date" value={to} min={from} onChange={(e) => setTo(e.target.value)} /></label></div>
      <p className="mut">Бројките се од демо нарачки.</p><ErrorText>{error}</ErrorText>{!r && !error && <div className="skeleton" />}
      {r && x && <div className="reports">
        <Card title="Повторни купувачи" why="Цел 1: најмалку 20% од купувачите од Instagram повторно да нарачаат во првите 6 месеци.">
          <Goal value={`${back}%`} goal="20%" unit={back >= GOAL.returning} />
          <div className="meter"><i style={{ width: `${Math.min(100, back)}%` }} /><em style={{ left: '20%' }} /></div>
          <dl><div><dt>Купувачи од Instagram</dt><dd>{r.returning.dm_buyers}</dd></div><div><dt>Повторно нарачале на сајтот</dt><dd>{r.returning.returned_buyers}</dd></div><div><dt>Искористени кодови „Добредојде назад“</dt><dd>{r.returning.codes_used}</dd></div></dl></Card>
        <Card title="Просечна нарачка" why="Цел 2: од околу 400 на 600 ден. во првите 6 месеци. Без откажани и вратени нарачки.">
          {r.average.orders === 0 ? <p>Нема нарачки во овој период.</p> : <><Goal value={money(r.average.web)} goal={money(GOAL.average)} unit={r.average.web >= GOAL.average} /><Weeks data={r.averageByWeek} />
            <dl><div><dt>Нарачки на сајтот</dt><dd>{r.average.orders}</dd></div><div><dt>Просек порано, преку Instagram</dt><dd>{money(r.average.instagram)}</dd></div></dl></>}</Card>
        <Card title="Ефект од препораката" why="Дали „Заокружи го изгледот“ ја зголемува нарачката (цел 2).">
          {x.orders === 0 ? <p>Нема нарачки во овој период.</p> : <><div className="headline"><strong className="big">{pct(x.with_recommendation, x.orders)}%</strong><span className="met">од нарачките имаат<br />препорачано парче</span></div>
            <figure><figcaption>Просечна нарачка (ден.)</figcaption><div className="hbars"><span>Со препорака</span><div><i style={{ width: `${(x.average_with / most) * 80}%` }} /><b>{x.average_with}</b></div><span>Без препорака</span><div><i className="plain" style={{ width: `${(x.average_without / most) * 80}%` }} /><b>{x.average_without}</b></div></div></figure>
            <dl><div><dt>Приход од препорачани парчиња</dt><dd>{money(x.revenue)}</dd></div></dl></>}</Card>
        <Card title="Извор на посети" why="Цел 3: најмалку 30% од посетите да доаѓаат надвор од Instagram во првата година.">
          <p>Посетите се мерат со Google Analytics и не се чуваат во нашата база, бидејќи се податоци за сите посетители, а не само за купувачите.</p>
          <p>{process.env.NEXT_PUBLIC_GA_ID ? <a href="https://analytics.google.com/" target="_blank" rel="noreferrer">Отвори Google Analytics</a> : 'Google Analytics сè уште не е поврзан, па тука нема бројки.'}</p></Card>
        <Card title="Достава и враќања" why="Оперативен извештај: каде се пратките и колку пари уште треба да се наплатат.">
          <div className="scroll"><table><thead><tr><th>Состојба</th><th>Пратки</th></tr></thead><tbody>{r.deliveryByStatus.map((d) => <tr key={d.status}><td>{SHIPMENT[d.status]}</td><td>{d.count}</td></tr>)}</tbody></table></div>
          <dl><div><dt>Со неуспешен обид</dt><dd>{pct(r.delivery.failed_first, r.delivery.shipments)}%</dd></div><div><dt>Вратени</dt><dd>{pct(r.delivery.returned, r.delivery.shipments)}%</dd></div><div><dt>Готовина за наплата</dt><dd>{money(r.delivery.cash_to_collect)}</dd></div></dl></Card>
      </div>}</>
  );
}
