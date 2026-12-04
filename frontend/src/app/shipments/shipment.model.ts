export const SHIPMENT_STATUSES = [
  'CREATED',
  'PICKED_UP',
  'IN_TRANSIT',
  'OUT_FOR_DELIVERY',
  'DELIVERED',
  'DELIVERY_FAILED',
  'RETURNED',
  'CANCELLED',
] as const;

export type ShipmentStatus = (typeof SHIPMENT_STATUSES)[number];

export interface Shipment {
  trackingNumber: string;
  sender: string;
  recipient: string;
  destinationAddress: string;
  status: ShipmentStatus;
  createdAt: string;
  updatedAt: string;
  nextStatuses: ShipmentStatus[];
  version: number;
}

export interface CreateShipmentRequest {
  sender: string;
  recipient: string;
  destinationAddress: string;
}

export interface Page<T> {
  content: T[];
  page: { size: number; number: number; totalElements: number; totalPages: number };
}

export function statusLabel(status: ShipmentStatus): string {
  const text = status.replaceAll('_', ' ').toLowerCase();
  return text.charAt(0).toUpperCase() + text.slice(1);
}
