export interface Delivery { name: string; phone: string; email: string; address: string; city: string }
export interface Code { code: string; amount: number }
function read<T>(key: string): T | null { try { return JSON.parse(sessionStorage.getItem(key) ?? 'null') as T | null; } catch { return null; } }
function write(key: string, value: unknown) { try { if (value === null) sessionStorage.removeItem(key); else sessionStorage.setItem(key, JSON.stringify(value)); } catch {} }
export const delivery = { get: () => read<Delivery>('delivery'), set: (d: Delivery | null) => write('delivery', d) };
export const savedCode = { get: () => read<Code>('code'), set: (c: Code | null) => write('code', c) };
export const seenOrder = { get: (id: string) => read<string>(`order-${id}`), set: (id: number, email: string) => write(`order-${id}`, email) };
