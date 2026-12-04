import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ShipmentList } from './shipment-list';
import { Page, Shipment } from '../shipment.model';

describe('ShipmentList', () => {
  let fixture: ComponentFixture<ShipmentList>;
  let http: HttpTestingController;

  const page: Page<Shipment> = {
    content: [
      {
        trackingNumber: 'SF-TEST0001',
        sender: 'Alice',
        recipient: 'Bob',
        destinationAddress: 'Bremen',
        status: 'IN_TRANSIT',
        createdAt: '2026-12-01T10:00:00Z',
        updatedAt: '2026-12-01T10:00:00Z',
        version: 1,
        nextStatuses: ['OUT_FOR_DELIVERY'],
      },
    ],
    page: { size: 10, number: 0, totalElements: 1, totalPages: 1 },
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ShipmentList],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(ShipmentList);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  it('loads the first page and shows the shipments', async () => {
    const request = http.expectOne((r) => r.url.endsWith('/shipments'));
    expect(request.request.params.get('page')).toBe('0');
    expect(request.request.params.has('status')).toBe(false);
    request.flush(page);
    await fixture.whenStable();

    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('SF-TEST0001');
    expect(text).toContain('In transit');
  });

  it('shows an empty message when there are no shipments', async () => {
    http
      .expectOne((r) => r.url.endsWith('/shipments'))
      .flush({ ...page, content: [], page: { ...page.page, totalElements: 0 } });
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('No shipments found.');
  });

  it('shows an error message when loading fails', async () => {
    http
      .expectOne((r) => r.url.endsWith('/shipments'))
      .flush(null, { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Shipments could not be loaded.');
  });

  it('sends the status filter and goes back to the first page', async () => {
    http.expectOne((r) => r.url.endsWith('/shipments')).flush(page);
    await fixture.whenStable();

    fixture.componentInstance.page.set(2);
    fixture.componentInstance.changeStatus('DELIVERED');
    fixture.detectChanges();

    const request = http.expectOne((r) => r.url.endsWith('/shipments'));
    expect(request.request.params.get('status')).toBe('DELIVERED');
    expect(request.request.params.get('page')).toBe('0');
    request.flush(page);
    await fixture.whenStable();
  });
});
