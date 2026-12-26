import { Injectable, signal } from '@angular/core';
import { environment } from '../../environments/environment';
import { LiveEvent } from './live-event.model';

@Injectable({ providedIn: 'root' })
export class LiveEvents {
  private source?: EventSource;

  events = signal<LiveEvent[]>([]);

  state = signal<'connecting' | 'connected' | 'reconnecting'>('connecting');

  connect() {
    if (this.source) {
      return;
    }
    this.source = new EventSource(`${environment.apiUrl}/events/stream`);
    this.source.onopen = () => this.state.set('connected');
    this.source.onerror = () => this.state.set('reconnecting');
    this.source.addEventListener('timeline', (message) => {
      const event: LiveEvent = JSON.parse(message.data);
      this.events.update((list) => [event, ...list].slice(0, 50));
    });
  }
}
