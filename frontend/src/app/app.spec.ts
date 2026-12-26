import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';
import { FakeEventSource } from '../testing/fake-event-source';
import { App } from './app';

describe('App', () => {
  beforeEach(async () => {
    FakeEventSource.reset();
    vi.stubGlobal('EventSource', FakeEventSource);
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([])],
    }).compileComponents();
  });

  afterEach(() => vi.unstubAllGlobals());

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });

  it('connects on start and shows the connection state in the app bar', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const live = () => (fixture.nativeElement.querySelector('.live') as HTMLElement).textContent;

    expect(FakeEventSource.instances.length).toBe(1);
    expect(live()).toContain('Connecting');

    FakeEventSource.latest().open();
    await fixture.whenStable();
    expect(live()).toContain('Live');

    FakeEventSource.latest().fail();
    await fixture.whenStable();
    expect(live()).toContain('Reconnecting');
  });
});
