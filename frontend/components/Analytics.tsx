'use client';
import Script from 'next/script';
import { useEffect, useState } from 'react';

const ID = process.env.NEXT_PUBLIC_GA_ID;
export function Analytics() {
  const [choice, setChoice] = useState<string | null>('unknown');
  useEffect(() => { try { setChoice(localStorage.getItem('analytics')); } catch { setChoice('no'); } }, []);
  if (!ID) return null;
  const choose = (c: string) => { try { localStorage.setItem('analytics', c); } catch {} setChoice(c); };
  if (choice === 'yes') return <><Script src={`https://www.googletagmanager.com/gtag/js?id=${ID}`} /><Script id="ga">{`window.dataLayer=window.dataLayer||[];function gtag(){dataLayer.push(arguments)}gtag('js',new Date());gtag('config','${ID}')`}</Script></>;
  if (choice !== null) return null;
  return <div className="consent" role="region" aria-label="Колачиња"><p>Сакаме да знаеме од каде доаѓаат посетителите (Google Analytics). Дозволуваш?</p><div><button type="button" onClick={() => choose('no')}>Не</button><button type="button" onClick={() => choose('yes')}>Дозволувам</button></div></div>;
}
