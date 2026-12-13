import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { forkJoin } from 'rxjs';
import { updateViewWhenSettled } from '../../shared/async-view';
import { RESOURCES, ResourceConfig } from '../../models/resource.model';
import {
  AdminAnalyticsService,
  AdminAnalyticsSnapshot,
  AdminReport,
  AnalyticsFilter,
  AnalyticsPeriod,
  CountPoint,
  OverviewStats,
} from '../../services/admin-analytics.service';

@Component({
  selector: 'app-admin',
  standalone: false,
  templateUrl: './admin.component.html',
  styleUrl: './admin.component.css',
})
export class AdminComponent implements OnInit {
  private readonly analytics = inject(AdminAnalyticsService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  readonly resources = RESOURCES;

  selectedPeriod: AnalyticsPeriod = 'last30days';
  customFrom = '';
  customTo = '';
  loading = true;
  loadError = '';
  reportError = '';
  reportBusy: AdminReport | '' = '';
  overview: OverviewStats | null = null;
  snapshot: AdminAnalyticsSnapshot | null = null;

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
      ['payments', 'baggage', 'baggage-items', 'checkins', 'cancellations', 'notifications'].includes(item.key),
    );
  }

  ngOnInit(): void { this.loadOverview(); }

  loadOverview(): void {
    this.loading = true;
    this.loadError = '';
    const filter = this.filter;
    updateViewWhenSettled(
      forkJoin({
        overview: this.analytics.overview(filter),
        bookings: this.analytics.bookings(filter),
        revenue: this.analytics.revenue(filter),
        flights: this.analytics.flights(filter),
        passengers: this.analytics.passengers(filter),
        baggage: this.analytics.baggage(filter),
      }),
      this.changeDetector,
      () => (this.loading = false),
    ).subscribe({
      next: (snapshot) => {
        this.snapshot = snapshot;
        this.overview = snapshot.overview;
      },
      error: (error) => {
        this.loadError = error?.error?.message || error?.message || 'Dashboard analytics could not be loaded.';
      },
    });
  }

  get filter(): AnalyticsFilter {
    return {
      period: this.selectedPeriod,
      ...(this.selectedPeriod === 'custom' ? { from: this.customFrom, to: this.customTo } : {}),
    };
  }

  get bookingTrend(): CountPoint[] {
    if (!this.snapshot) return [];
    return this.useMonthlyTrend ? this.snapshot.bookings.monthly : this.snapshot.bookings.daily;
  }
  get passengerDistribution(): CountPoint[] {
    return (this.snapshot?.bookings.passengersByFlight ?? []).map((row) => ({ label: row.flightNumber, count: row.passengers }));
  }
  get useMonthlyTrend(): boolean {
    if (this.selectedPeriod === 'last12months') return true;
    if (this.selectedPeriod !== 'custom' || !this.customFrom || !this.customTo) return false;
    const days = (Date.parse(this.customTo) - Date.parse(this.customFrom)) / 86_400_000;
    return days > 60;
  }

  barPercent(value: number, points: CountPoint[]): number {
    const max = Math.max(0, ...points.map((point) => point.count));
    return max === 0 || value <= 0 ? 0 : Math.max(4, (value / max) * 100);
  }
  moneyBarPercent(value: number): number {
    const max = Math.max(0, ...((this.snapshot?.revenue.monthly ?? []).map((item) => Math.max(item.gross, item.refunds, item.net))));
    return max === 0 || value <= 0 ? 0 : Math.max(3, (value / max) * 100);
  }
  chartLabel(value: string): string {
    if (value.length === 10) return value.slice(5);
    return value;
  }
  occupancyLabel(value: number | null): string { return value == null ? 'Seat data unavailable' : `${value.toFixed(1)}%`; }
  localDate(value: string): string {
    return new Intl.DateTimeFormat('en-IN', { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(value));
  }

  downloadReport(report: AdminReport): void {
    if (this.reportBusy) return;
    this.reportBusy = report;
    this.reportError = '';
    updateViewWhenSettled(this.analytics.downloadReport(report, this.filter), this.changeDetector, () => {
      this.reportBusy = '';
    }).subscribe({
      next: (file) => {
        const filename = this.reportFilename(report);
        const url = URL.createObjectURL(file);
        const link = document.createElement('a');
        link.href = url;
        link.download = filename;
        link.click();
        URL.revokeObjectURL(url);
      },
      error: (error) => {
        this.reportError = error?.error?.message || error?.message || 'The CSV report could not be downloaded.';
      },
    });
  }

  private reportFilename(report: AdminReport): string {
    const names: Record<AdminReport, string> = {
      bookings: 'booking-summary.csv',
      payments: 'payment-refund-summary.csv',
      'flights/manifest': 'flight-passenger-manifest.csv',
      baggage: 'baggage-summary.csv',
      'check-ins': 'check-in-summary.csv',
    };
    return names[report];
  }

  trackResource(_: number, item: ResourceConfig): string { return item.key; }
  trackLabel(_: number, item: CountPoint): string { return item.label; }
}
