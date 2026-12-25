import { TestBed } from '@angular/core/testing';
import { LiveEvents } from './live-events';

describe('LiveEvents', () => {
  let service: LiveEvents;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(LiveEvents);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
