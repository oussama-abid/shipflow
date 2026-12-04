import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { ShipmentDetail } from './shipment-detail';
import { Shipment } from '../shipment.model';
import { Tracking } from '../../tracking/tracking.model';

describe('ShipmentDetail', () => {
  let fixture: ComponentFixture<ShipmentDetail>;
  let http: HttpTestingController;

  const shipment: Shipment = {
    trackingNumber: 'SF-TEST0001',
    sender: 'Alice',
    recipient: 'Bob',
    destinationAddress: 'Hauptstr. 1, Bremen',
    status: 'CREATED',
    createdAt: '2026-12-01T10:00:00Z',
    updatedAt: '2026-12-01T10:00:00Z',
    version: 0,
    nextStatuses: ['PICKED_UP', 'CANCELLED'],
  };

  const tracking: Tracking = {
    trackingNumber: 'SF-TEST0001',
    timeline: [
      { oldStatus: 'CREATED', newStatus: 'PICKED_UP', occurredAt: '2026-12-01T11:00:00Z' },
    ],
  };

  const isShipment = (url: string) => url.endsWith('/shipments/SF-TEST0001');
  const isTracking = (url: string) => url.endsWith('/tracking/SF-TEST0001');
  const isNotifications = (url: string) => url.endsWith('/notifications');

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ShipmentDetail],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(ShipmentDetail);
    http = TestBed.inject(HttpTestingController);
    fixture.componentRef.setInput('trackingNumber', 'SF-TEST0001');
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  async function load(options: { tracking?: Tracking | null; notifications?: unknown[] } = {}) {
    http.expectOne((r) => isShipment(r.url)).flush(shipment);
    const trackingRequest = http.expectOne((r) => isTracking(r.url));
    if (options.tracking === null) {
      trackingRequest.flush(null, { status: 404, statusText: 'Not Found' });
    } else {
      trackingRequest.flush(options.tracking ?? tracking);
    }
    http
      .expectOne((r) => isNotifications(r.url) && r.params.get('trackingNumber') === 'SF-TEST0001')
      .flush(options.notifications ?? []);
    await fixture.whenStable();
  }

  function text(): string {
    return fixture.nativeElement.textContent as string;
  }

  function buttons(): string[] {
    return Array.from(fixture.nativeElement.querySelectorAll('.actions button')).map((b) =>
      (b as HTMLElement).textContent!.trim(),
    );
  }

  it('shows the shipment and buttons for the allowed next statuses', async () => {
    await load();

    expect(text()).toContain('SF-TEST0001');
    expect(text()).toContain('Hauptstr. 1, Bremen');
    expect(buttons()).toEqual(['Picked up', 'Cancelled']);
  });

  it('shows a not found message for an unknown shipment', async () => {
    http.expectOne((r) => isShipment(r.url)).flush(null, { status: 404, statusText: 'Not Found' });
    http.expectOne((r) => isTracking(r.url)).flush(null, { status: 404, statusText: 'Not Found' });
    http.expectOne((r) => isNotifications(r.url)).flush([]);
    await fixture.whenStable();

    expect(text()).toContain('Shipment SF-TEST0001 was not found.');
  });

  it('shows the created entry and the timeline from the tracking service', async () => {
    await load();

    const entries = fixture.nativeElement.querySelectorAll('.timeline li');
    expect(entries.length).toBe(2);
    expect(entries[0].textContent).toContain('Created');
    expect(entries[1].textContent).toContain('Picked up');
  });

  it('shows only the created entry when there is no timeline yet', async () => {
    await load({ tracking: null });

    expect(fixture.nativeElement.querySelectorAll('.timeline li').length).toBe(1);
    expect(text()).not.toContain('The timeline could not be loaded.');
  });

  it('changes the status with the current version and shows the result', async () => {
    await load();

    fixture.componentInstance.changeStatus(shipment, 'PICKED_UP');
    const request = http.expectOne(
      (r) => r.method === 'POST' && r.url.endsWith('/shipments/SF-TEST0001/status'),
    );
    expect(request.request.body).toEqual({ status: 'PICKED_UP', expectedVersion: 0 });
    request.flush({
      ...shipment,
      status: 'PICKED_UP',
      version: 1,
      nextStatuses: ['IN_TRANSIT'],
    });
    await fixture.whenStable();

    expect(buttons()).toEqual(['In transit']);
  });

  it('explains a conflict and reloads the shipment', async () => {
    await load();

    fixture.componentInstance.changeStatus(shipment, 'PICKED_UP');
    http.expectOne((r) => r.method === 'POST').flush(null, { status: 409, statusText: 'Conflict' });
    TestBed.tick();
    http
      .expectOne((r) => isShipment(r.url))
      .flush({ ...shipment, status: 'CANCELLED', version: 1, nextStatuses: [] });
    await fixture.whenStable();

    expect(text()).toContain('This shipment was changed in the meantime.');
    expect(buttons()).toEqual([]);
  });

  it('shows the notifications sent for the shipment', async () => {
    await load({
      notifications: [
        {
          trackingNumber: 'SF-TEST0001',
          status: 'PICKED_UP',
          message: 'Your shipment was picked up',
          sentAt: '2026-12-01T11:00:01Z',
        },
      ],
    });

    expect(text()).toContain('Your shipment was picked up');
  });

  it('says when no notifications were sent yet', async () => {
    await load();

    expect(text()).toContain('No notifications sent yet.');
  });
});
