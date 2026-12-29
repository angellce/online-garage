export class ApiError extends Error {
  constructor(public status: number, message: string) { super(message); }
}
const wait = (ms: number) => new Promise((r) => setTimeout(r, ms));
const asleep = (status: number) => status === 500 || status === 502 || status === 503 || status === 504;

async function once<T>(path: string, method: string, body?: unknown): Promise<T> {
  const res = await fetch(`/api${path}`, { method, cache: 'no-store', headers: body === undefined ? undefined : { 'Content-Type': 'application/json' }, body: body === undefined ? undefined : JSON.stringify(body) });
  const text = await res.text();
  let data: unknown = null;
  try { data = text ? JSON.parse(text) : null; } catch {
    throw new ApiError(503, 'Продавницата се отвора. Пробај повторно за една минута.');
  }
  if (!res.ok) throw new ApiError(res.status, (data as { message?: string } | null)?.message ?? 'Нешто тргна наопаку. Пробај повторно.');
  return data as T;
}

export async function get<T>(path: string): Promise<T> {
  const until = Date.now() + 300_000;
  for (;;) {
    try { return await once<T>(path, 'GET'); } catch (e) {
      const sleeping = !(e instanceof ApiError) || asleep(e.status);
      if (!sleeping || Date.now() > until) throw e;
      await wait(3000);
    }
  }
}
export async function send<T>(method: 'POST' | 'PUT' | 'DELETE', path: string, body?: unknown): Promise<T> {
  try { return await once<T>(path, method, body); } catch (e) {
    if (e instanceof ApiError) throw e;
    throw new ApiError(0, 'Нема врска со продавницата. Провери го интернетот и пробај повторно.');
  }
}
export const message = (e: unknown) => (e instanceof Error ? e.message : 'Нешто тргна наопаку.');
