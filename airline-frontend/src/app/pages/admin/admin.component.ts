import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { forkJoin } from 'rxjs';
import { updateViewWhenSettled } from '../../shared/async-view';
import { ApiService } from '../../services/api.service';
import { RESOURCES, ResourceConfig } from '../../models/resource.model';
import { PaymentService } from '../../services/payment.service';

@Component({
  selector: 'app-admin',
  standalone: false,
  templateUrl: './admin.component.html',
  styleUrl: './admin.component.css',
})
export class AdminComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  private readonly paymentService = inject(PaymentService);
  readonly resources = RESOURCES;
  counts: Record<string, number> = {};
  loading = true;
  countError = false;
  payments: any[] = [];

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
    updateViewWhenSettled(
      forkJoin(resources.map((key) => this.api.list(key))),
      this.changeDetector,
      () => (this.loading = false),
    ).subscribe({
      next: (data) => {
        resources.forEach((key, index) => (this.counts[key] = (data[index] as any[]).length));
        this.countError = false;
      },
      error: () => {
        this.countError = true;
      },
    });
    this.paymentService.history().subscribe({ next: rows => this.payments = rows, error: () => this.payments = [] });
  }
  get successfulPayments(): number { return this.payments.filter(p => p.status === 'SUCCESS' || p.paymentStatus === 'Successful').length; }
  get failedPayments(): number { return this.payments.filter(p => p.status === 'FAILED' || p.paymentStatus === 'FAILED').length; }
  get pendingPayments(): number { return this.payments.filter(p => p.status === 'PENDING' || p.paymentStatus === 'PENDING').length; }
  get refundedTotal(): number { return this.payments.filter(p => p.status === 'REFUNDED' || p.paymentStatus === 'REFUNDED' || p.paymentStatus === 'Refunded').reduce((sum,p) => sum + Number(p.refundAmount || 0), 0); }
  count(resource: string): string {
    return this.counts[resource] === undefined ? '—' : String(this.counts[resource]);
  }
  trackResource(_: number, item: ResourceConfig): string {
    return item.key;
  }
}
