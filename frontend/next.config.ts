import type { NextConfig } from 'next';

const backend = (process.env.BACKEND_URL ?? 'http://localhost:8080').replace(/\/$/, '');

const config: NextConfig = {
  poweredByHeader: false,
  rewrites: async () => [{ source: '/api/:path*', destination: `${backend}/api/:path*` }],
  headers: async () => [{ source: '/:path*', headers: [
    { key: 'X-Content-Type-Options', value: 'nosniff' },
    { key: 'X-Frame-Options', value: 'DENY' },
    { key: 'Referrer-Policy', value: 'strict-origin-when-cross-origin' },
  ] }],
};
export default config;
