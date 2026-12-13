import { Component, OnInit, inject } from '@angular/core';
import { forkJoin } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { RESOURCES, ResourceConfig } from '../../models/resource.model';

@Component({
  selector: 'app-admin',
  standalone: false,
  templateUrl: './admin.component.html',
  styleUrl: './admin.component.css',
})
export class AdminComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly resources = RESOURCES;
  counts: Record<string, number> = {};
  loading = true;
  countError = false;

  get operations(): ResourceConfig[] {
    return RESOURCES.filter((item) =>
      ['flights', 'airports', 'terminals', 'aircraft', 'seats'].includes(item.key),
    );
  }
  get journeys(): ResourceConfig[] {
    return RESOURCES.filter((item) =>
      ['passengers', 'bookings', 'booking-passengers', 'tickets'].includes(item.key),
    );
  }
  get services(): ResourceConfig[] {
    return RESOURCES.filter((item) =>
      [
        'payments',
        'baggage',
        'baggage-items',
        'checkins',
        'cancellations',
        'notifications',
      ].includes(item.key),
    );
  }
  ngOnInit(): void {
    this.loadOverview();
  }
  loadOverview(): void {
    const resources = ['flights', 'passengers', 'bookings', 'tickets'];
    forkJoin(resources.map((key) => this.api.list(key))).subscribe({
      next: (data) => {
        resources.forEach((key, index) => (this.counts[key] = (data[index] as any[]).length));
        this.loading = false;
        this.countError = false;
      },
      error: () => {
        this.loading = false;
        this.countError = true;
      },
    });
  }
  count(resource: string): string {
    return this.counts[resource] === undefined ? '—' : String(this.counts[resource]);
  }
  trackResource(_: number, item: ResourceConfig): string {
    return item.key;
  }
}
