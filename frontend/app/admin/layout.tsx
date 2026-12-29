'use client';
import Link from 'next/link';
import { usePathname, useRouter } from 'next/navigation';
import { useEffect } from 'react';
import { useShop } from '@/components/Shop';

const TABS = [['/admin', 'Нарачки'], ['/admin/pieces', 'Парчиња'], ['/admin/discounts', 'Попусти'], ['/admin/reports', 'Извештаи']] as const;
export default function AdminLayout({ children }: { children: React.ReactNode }) {
  const { ready, user } = useShop();
  const path = usePathname(), router = useRouter();
  const allowed = user?.role === 'MANAGER';
  useEffect(() => { if (ready && !allowed) router.replace('/login'); }, [ready, allowed, router]);
  if (!allowed) return <main className="wrap page"><div className="skeleton" aria-label="Се вчитува" /></main>;
  return <main className="admin"><nav className="tabs wrap" aria-label="Админ">{TABS.map(([to, name]) => <Link key={to} href={to} aria-current={path === to ? 'page' : undefined}>{name}</Link>)}</nav><div className="wrap">{children}</div></main>;
}
