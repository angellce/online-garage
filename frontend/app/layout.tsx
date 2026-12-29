import '@fontsource/fira-sans-extra-condensed/700.css';
import '@fontsource/fira-sans-extra-condensed/800.css';
import '@fontsource/onest/400.css';
import '@fontsource/onest/600.css';
import '@fontsource/caveat/700.css';
import '@fontsource-variable/archivo/wdth.css';
import './globals.css';
import type { Metadata, Viewport } from 'next';
import { Analytics } from '@/components/Analytics';
import { ShopProvider } from '@/components/Shop';
import { Footer, Header } from '@/components/ui';

export const metadata: Metadata = { title: 'Online Garage', description: 'Second-hand парчиња, секое само едно.' };
export const viewport: Viewport = { width: 'device-width', initialScale: 1, themeColor: '#ffffff' };

export default function Layout({ children }: { children: React.ReactNode }) {
  return <html lang="mk"><body><ShopProvider><Header />{children}<Footer /></ShopProvider><Analytics /></body></html>;
}
