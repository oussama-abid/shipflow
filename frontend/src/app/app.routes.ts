import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', redirectTo: 'shipments', pathMatch: 'full' },
  {
    path: 'shipments',
    loadComponent: () =>
      import('./shipments/shipment-list/shipment-list').then((m) => m.ShipmentList),
  },
  {
    path: 'shipments/:trackingNumber',
    loadComponent: () =>
      import('./shipments/shipment-detail/shipment-detail').then((m) => m.ShipmentDetail),
  },
  {
    path: 'events',
    loadComponent: () => import('./events/live-feed/live-feed').then((m) => m.LiveFeed),
  },
];
