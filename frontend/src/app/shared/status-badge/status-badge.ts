import { Component, computed, input } from '@angular/core';
import { ShipmentStatus } from '../../shipments/shipment.model';

@Component({
  selector: 'app-status-badge',
  templateUrl: './status-badge.html',
  styleUrl: './status-badge.scss',
})
export class StatusBadge {
  status = input.required<ShipmentStatus>();

  label = computed(() => {
    const text = this.status().replaceAll('_', ' ').toLowerCase();
    return text.charAt(0).toUpperCase() + text.slice(1);
  });

  cssClass = computed(() => this.status().toLowerCase());
}
