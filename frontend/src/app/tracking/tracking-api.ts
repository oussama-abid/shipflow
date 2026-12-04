import { Injectable, Signal } from '@angular/core';
import { httpResource } from '@angular/common/http';
import { environment } from '../../environments/environment';
import { Tracking } from './tracking.model';

@Injectable({ providedIn: 'root' })
export class TrackingApi {
  private baseUrl = `${environment.apiUrl}/tracking`;

  timeline(trackingNumber: Signal<string>) {
    return httpResource<Tracking>(() => `${this.baseUrl}/${trackingNumber()}`);
  }
}
