'use client';
import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { get } from '@/lib/api';
import type { Cart, User } from '@/lib/types';

interface Shop { ready: boolean; user: User | null; cart: Cart | null; deadline: number | null; setCart: (c: Cart) => void; reload: () => Promise<void> }
const Ctx = createContext<Shop | null>(null);
export function useShop() { const s = useContext(Ctx); if (!s) throw new Error('ShopProvider is missing'); return s; }

export function ShopProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [cart, setCartState] = useState<Cart | null>(null);
  const [deadline, setDeadline] = useState<number | null>(null);
  const [ready, setReady] = useState(false);
  const [state, setState] = useState<'ok' | 'waking' | 'down'>('ok');

  const setCart = useCallback((c: Cart) => { setCartState(c); setDeadline(c.secondsLeft === null ? null : Date.now() + c.secondsLeft * 1000); }, []);
  const reload = useCallback(async () => {
    const me = await get<{ user: User | null }>('/auth/me');
    setUser(me.user);
    setCart(await get<Cart>('/cart'));
    setReady(true);
  }, [setCart]);

  useEffect(() => {
    const slow = setTimeout(() => setState('waking'), 2500);
    reload().then(() => setState('ok'), () => setState('down')).finally(() => clearTimeout(slow));
    return () => clearTimeout(slow);
  }, [reload]);

  useEffect(() => {
    if (!deadline) return;
    const t = setTimeout(() => void reload(), Math.max(0, deadline - Date.now()) + 800);
    return () => clearTimeout(t);
  }, [deadline, reload]);

  return (
    <Ctx.Provider value={{ ready, user, cart, deadline, setCart, reload }}>
      {state !== 'ok' && (
        <div className="waking" role="status">
          {state === 'waking' ? 'Продавницата се отвора. Првото вчитување може да трае една до три минути.' : 'Продавницата моментално не одговара. Освежи ја страницата за малку.'}
        </div>
      )}
      {children}
    </Ctx.Provider>
  );
}
