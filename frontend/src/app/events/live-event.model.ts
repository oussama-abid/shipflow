import { ShipmentStatus } from '../shipments/shipment.model';

export interface LiveEvent {
  sequence: number;
  trackingNumber: string;
  oldStatus: ShipmentStatus;
  newStatus: ShipmentStatus;
  occurredAt: string;
}
