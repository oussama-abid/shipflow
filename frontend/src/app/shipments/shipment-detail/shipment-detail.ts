import { Component, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { ShipmentApi } from '../shipment-api';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { StatusBadge } from '../../shared/status-badge/status-badge';
import { MatButtonModule } from '@angular/material/button';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { Shipment, ShipmentStatus, statusLabel } from '../shipment.model';
import { isNotFound } from '../../core/http-errors';
import { TrackingApi } from '../../tracking/tracking-api';
import { NotificationApi } from '../../notifications/notification-api';
import { LiveEvents } from '../../events/live-events';

@Component({
  imports: [MatProgressSpinnerModule, StatusBadge, DatePipe, RouterLink, MatButtonModule],
  selector: 'app-shipment-detail',
  styleUrl: './shipment-detail.scss',
  templateUrl: './shipment-detail.html',
})
export class ShipmentDetail {
  private api = inject(ShipmentApi);
  private trackingApi = inject(TrackingApi);
  private notificationApi = inject(NotificationApi);

  private live = inject(LiveEvents);
  private lastSeen = this.live.events()[0]?.sequence ?? 0;

  trackingNumber = input.required<string>();
  shipment = this.api.get(this.trackingNumber);

  timeline = this.trackingApi.timeline(this.trackingNumber);
  noTimeline = computed(() => isNotFound(this.timeline.error()));
  timelineEntries = computed(() =>
    this.timeline.hasValue() ? [...this.timeline.value().timeline].reverse() : [],
  );

  notifications = this.notificationApi.forShipment(this.trackingNumber);

  latestNotifications = computed(() =>
    this.notifications.hasValue() ? [...this.notifications.value()].reverse() : [],
  );

  notFound = computed(() => isNotFound(this.shipment.error()));

  readonly statusLabel = statusLabel;
  changing = signal(false);
  message = signal<string | null>(null);

  changeStatus(shipment: Shipment, target: ShipmentStatus) {
    this.changing.set(true);
    this.message.set(null);
    this.api.changeStatus(shipment.trackingNumber, target, shipment.version).subscribe({
      next: (updated) => {
        this.shipment.set(updated);
        this.changing.set(false);
      },
      error: (response: HttpErrorResponse) => {
        this.changing.set(false);
        if (response.status === 409) {
          this.message.set(
            'This shipment was changed in the meantime. The current state is shown now.',
          );
          this.shipment.reload();
        } else {
          this.message.set('The status could not be changed. Try again.');
        }
      },
    });
  }

  constructor() {
    effect(() => {
      const latest = this.live.events()[0];
      if (!latest || latest.sequence <= this.lastSeen) {
        return;
      }
      this.lastSeen = latest.sequence;
      untracked(() => {
        if (latest.trackingNumber === this.trackingNumber()) {
          this.shipment.reload();
          this.timeline.reload();
          setTimeout(() => this.notifications.reload(), 1000);
        }
      });
    });
  }
}
