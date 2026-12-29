export type Category = 'TSHIRT' | 'SWEATER' | 'BODYSUIT' | 'VEST' | 'JACKET' | 'COAT' | 'TROUSERS' | 'SKIRT' | 'BAG';
export type ShipmentStatus = 'CREATED' | 'PICKED_UP' | 'IN_TRANSIT' | 'OUT_FOR_DELIVERY' | 'FAILED_ATTEMPT' | 'DELIVERED' | 'RETURNING' | 'RETURNED' | 'CANCELLED';
export type OrderStatus = 'CONFIRMED' | 'PAID' | 'SHIPPED' | 'DELIVERED' | 'RETURNED' | 'CANCELLED';
export interface Piece { id: number; title: string; description: string; category: Category; size: string; price: number; condition: string; status: 'AVAILABLE' | 'RESERVED' | 'SOLD'; imageUrl: string }
export interface Cart { items: Piece[]; secondsLeft: number | null; itemsTotal: number; deliveryPrice: number; total: number; missingForFreeDelivery: number; recommendations: Piece[] }
export interface User { name: string; email: string; role: 'BUYER' | 'MANAGER'; phone: string | null; size: string | null; address: string | null; city: string | null }
export interface Order {
  id: number; createdAt: string; status: OrderStatus; items: { piece: Piece; price: number; fromRecommendation: boolean }[];
  itemsTotal: number; discountAmount: number; deliveryPrice: number; total: number; paymentMethod: 'CARD' | 'CASH'; paymentStatus: 'PENDING' | 'APPROVED' | 'DECLINED' | 'COLLECTED';
  recipientName: string; recipientEmail: string; phone: string; deliveryAddress: string;
  shipment: { courier: string; trackingNumber: string; status: ShipmentStatus; attempts: number; cashToCollect: number; next: ShipmentStatus[] } | null;
}
export interface Discount { id: number; code: string; type: 'PERCENT' | 'AMOUNT' | 'LOYALTY'; value: number; minAmount: number; validFrom: string; validTo: string; active: boolean; personal: boolean }
