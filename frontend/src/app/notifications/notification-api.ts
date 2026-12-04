import { Injectable, Signal } from '@angular/core';
import { httpResource } from '@angular/common/http';
import { environment } from '../../environments/environment';
import { Notification } from './notification.model';

@Injectable({ providedIn: 'root' })
export class NotificationApi {
  private baseUrl = `${environment.apiUrl}/notifications`;

  forShipment(trackingNumber: Signal<string>) {
    return httpResource<Notification[]>(() => ({
      url: this.baseUrl,
      params: { trackingNumber: trackingNumber() },
    }));
  }
}
