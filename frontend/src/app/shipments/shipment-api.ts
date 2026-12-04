import { Injectable, Signal, inject } from '@angular/core';
import { HttpClient, httpResource } from '@angular/common/http';
import { environment } from '../../environments/environment';
import { CreateShipmentRequest, Page, Shipment, ShipmentStatus } from './shipment.model';

@Injectable({ providedIn: 'root' })
export class ShipmentApi {
  private http = inject(HttpClient);
  private baseUrl = `${environment.apiUrl}/shipments`;

  list(status: Signal<ShipmentStatus | null>, page: Signal<number>) {
    return httpResource<Page<Shipment>>(() => {
      const params: Record<string, string | number> = {
        page: page(),
        size: 10,
        sort: 'createdAt,desc',
      };
      const selected = status();
      if (selected) {
        params['status'] = selected;
      }
      return { url: this.baseUrl, params };
    });
  }

  create(request: CreateShipmentRequest) {
    return this.http.post<Shipment>(this.baseUrl, request);
  }

  get(trackingNumber: Signal<string>) {
    return httpResource<Shipment>(() => `${this.baseUrl}/${trackingNumber()}`);
  }
  changeStatus(trackingNumber: string, status: ShipmentStatus, expectedVersion: number) {
    return this.http.post<Shipment>(`${this.baseUrl}/${trackingNumber}/status`, {
      status,
      expectedVersion,
    });
  }
}
