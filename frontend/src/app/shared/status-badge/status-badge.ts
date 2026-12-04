import { Component, computed, input } from '@angular/core';
import { ShipmentStatus, statusLabel } from '../../shipments/shipment.model';

@Component({
  selector: 'app-status-badge',
  templateUrl: './status-badge.html',
  styleUrl: './status-badge.scss',
})
export class StatusBadge {
  status = input.required<ShipmentStatus>();

  label = computed(() => statusLabel(this.status()));

  cssClass = computed(() => this.status().toLowerCase());
}
