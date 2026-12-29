import type { Category, OrderStatus, Piece, ShipmentStatus } from './types';

export const money = (n: number) => `${String(n).replace(/\B(?=(\d{3})+(?!\d))/g, '.')} ден.`;
export const date = (iso: string) => { const d = new Date(iso); return `${d.getDate()}.${d.getMonth() + 1}.${d.getFullYear()}`; };
export const CATEGORY: Record<Category, string> = { JACKET: 'Јакни и блејзери', COAT: 'Палта', VEST: 'Елеци', SWEATER: 'Џемпери', TSHIRT: 'Маици', BODYSUIT: 'Боди', TROUSERS: 'Панталони', SKIRT: 'Здолништа', BAG: 'Чанти' };
export const SHIPMENT: Record<ShipmentStatus, string> = { CREATED: 'Се подготвува', PICKED_UP: 'Преземена од курирот', IN_TRANSIT: 'Во транзит', OUT_FOR_DELIVERY: 'Денес на достава', FAILED_ATTEMPT: 'Неуспешен обид за достава', DELIVERED: 'Доставена', RETURNING: 'Се враќа', RETURNED: 'Вратена', CANCELLED: 'Откажана' };
export const ORDER: Record<OrderStatus, string> = { CONFIRMED: 'Потврдена', PAID: 'Платена', SHIPPED: 'Испратена', DELIVERED: 'Доставена', RETURNED: 'Вратена', CANCELLED: 'Откажана' };

export const sizeText = (p: Pick<Piece, 'size' | 'category'>) => p.size !== 'UNI' ? `Големина ${p.size}` : p.category === 'BAG' ? 'Без големина' : 'Универзална големина';
export const sizeShort = (size: string) => (size === 'UNI' ? 'Уни' : size);

export const SIZES: Record<string, string[]> = {
  XS: ['XS', 'XS-S', '34'], S: ['S', 'XS-S', 'S-M', '36'], M: ['M', 'S-M', 'M-L', '38'], L: ['L', 'M-L', 'L-XL', '40'], XL: ['XL', 'L-XL', '42'],
};
export const fits = (label: string, size: string) => label === 'UNI' || SIZES[size].includes(label);

const NOTES: Record<string, string> = { blazer: 'рачно шиен детал', pants: 'удобни и растегливи', sweater: 'винтиџ!', bag: 'винтиџ изглед', 'leather-vest': 'кожен!', 'metallic-blazer': 'само едно!', skort: 'со џебови', coat: 'винтиџ палто', bodysuit: 'тенки прерамки' };
export const note = (p: Piece) => NOTES[p.imageUrl.match(/\/pieces\/(.+)\.webp$/)?.[1] ?? ''] ?? 'само едно!';
