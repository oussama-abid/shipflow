import { DatePipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { StatusBadge } from '../../shared/status-badge/status-badge';
import { LiveEvents } from '../live-events';

@Component({
  selector: 'app-live-feed',
  imports: [DatePipe, RouterLink, StatusBadge],
  templateUrl: './live-feed.html',
  styleUrl: './live-feed.scss',
})
export class LiveFeed {
  live = inject(LiveEvents);
}
