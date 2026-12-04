import { ShipmentStatus } from '../shipments/shipment.model';

export interface TimelineEntry {
  oldStatus: ShipmentStatus;
  newStatus: ShipmentStatus;
  occurredAt: string;
}

export interface Tracking {
  trackingNumber: string;
  timeline: TimelineEntry[];
}
