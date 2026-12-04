import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MatTableModule } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatButtonModule } from '@angular/material/button';
import { ShipmentApi } from '../shipment-api';
import { SHIPMENT_STATUSES, ShipmentStatus } from '../shipment.model';
import { StatusBadge } from '../../shared/status-badge/status-badge';

import { MatDialog } from '@angular/material/dialog';
import { ShipmentForm } from '../shipment-form/shipment-form';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-shipment-list',
  imports: [
    DatePipe,
    MatTableModule,
    MatPaginatorModule,
    MatFormFieldModule,
    MatSelectModule,
    MatProgressSpinnerModule,
    MatButtonModule,
    StatusBadge,
    RouterLink,
  ],
  templateUrl: './shipment-list.html',
  styleUrl: './shipment-list.scss',
})
export class ShipmentList {
  private api = inject(ShipmentApi);

  readonly statuses = SHIPMENT_STATUSES;
  readonly columns = ['trackingNumber', 'sender', 'recipient', 'status', 'createdAt'];

  private dialog = inject(MatDialog);

  openCreate() {
    this.dialog
      .open(ShipmentForm, { width: '480px' })
      .afterClosed()
      .subscribe((created) => {
        if (created) {
          this.shipments.reload();
        }
      });
  }

  status = signal<ShipmentStatus | null>(null);
  page = signal(0);
  shipments = this.api.list(this.status, this.page);

  changeStatus(value: ShipmentStatus | null) {
    this.status.set(value);
    this.page.set(0);
  }

  changePage(event: PageEvent) {
    this.page.set(event.pageIndex);
  }
}
