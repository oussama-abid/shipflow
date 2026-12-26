import { TestBed } from '@angular/core/testing';
import { vi } from 'vitest';
import { FakeEventSource } from '../../testing/fake-event-source';
import { LiveEvents } from './live-events';
import { LiveEvent } from './live-event.model';

describe('LiveEvents', () => {
  let service: LiveEvents;

  const event = (sequence: number, trackingNumber = 'SF-TEST0001'): LiveEvent => ({
    sequence,
    trackingNumber,
    oldStatus: 'CREATED',
    newStatus: 'PICKED_UP',
    occurredAt: '2026-12-01T10:00:00Z',
  });

  beforeEach(() => {
    FakeEventSource.reset();
    vi.stubGlobal('EventSource', FakeEventSource);
    TestBed.configureTestingModule({});
    service = TestBed.inject(LiveEvents);
  });

  afterEach(() => vi.unstubAllGlobals());

  it('opens one connection to the event stream, even when connect is called twice', () => {
    service.connect();
    service.connect();

    expect(FakeEventSource.instances.length).toBe(1);
    expect(FakeEventSource.latest().url).toMatch(/\/events\/stream$/);
  });

  it('reports the connection state', () => {
    service.connect();
    expect(service.state()).toBe('connecting');

    FakeEventSource.latest().open();
    expect(service.state()).toBe('connected');

    FakeEventSource.latest().fail();
    expect(service.state()).toBe('reconnecting');

    FakeEventSource.latest().open();
    expect(service.state()).toBe('connected');
  });

  it('adds timeline events with the newest first', () => {
    service.connect();
    FakeEventSource.latest().emit('timeline', event(1));
    FakeEventSource.latest().emit('timeline', event(2));

    expect(service.events().map((e) => e.sequence)).toEqual([2, 1]);
    expect(service.events()[0].trackingNumber).toBe('SF-TEST0001');
  });

  it('keeps only the latest 50 events', () => {
    service.connect();
    for (let i = 1; i <= 60; i++) {
      FakeEventSource.latest().emit('timeline', event(i));
    }

    expect(service.events().length).toBe(50);
    expect(service.events()[0].sequence).toBe(60);
    expect(service.events()[49].sequence).toBe(11);
  });
});
