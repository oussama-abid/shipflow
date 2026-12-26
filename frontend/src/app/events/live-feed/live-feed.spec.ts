import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { LiveFeed } from './live-feed';
import { LiveEvents } from '../live-events';

describe('LiveFeed', () => {
  let fixture: ComponentFixture<LiveFeed>;
  let live: LiveEvents;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [LiveFeed],
      providers: [provideRouter([])],
    }).compileComponents();

    live = TestBed.inject(LiveEvents);
    fixture = TestBed.createComponent(LiveFeed);
    await fixture.whenStable();
  });

  it('says it is waiting when no events arrived yet', () => {
    expect(fixture.nativeElement.textContent).toContain('Waiting for events');
  });

  it('shows each event with a link to the shipment and both statuses', async () => {
    live.events.set([
      {
        sequence: 7,
        trackingNumber: 'SF-TEST0001',
        oldStatus: 'IN_TRANSIT',
        newStatus: 'OUT_FOR_DELIVERY',
        occurredAt: '2026-12-01T10:00:00Z',
      },
    ]);
    await fixture.whenStable();

    const item = fixture.nativeElement.querySelector('.feed li') as HTMLElement;
    expect(item.textContent).toContain('SF-TEST0001');
    expect(item.textContent).toContain('In transit');
    expect(item.textContent).toContain('Out for delivery');
    expect(item.querySelector('a')?.getAttribute('href')).toBe('/shipments/SF-TEST0001');
  });
});
