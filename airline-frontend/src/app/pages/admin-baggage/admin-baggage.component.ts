import { ChangeDetectorRef, Component, inject, OnInit } from '@angular/core';
import { forkJoin } from 'rxjs';
import { updateViewWhenSettled } from '../../shared/async-view';
import { BaggageRecord, BaggageService, BaggageStatus, BaggageSummary } from '../../services/baggage.service';

@Component({
  selector: 'app-admin-baggage',
  standalone: false,
  templateUrl: './admin-baggage.component.html',
  styleUrl: './admin-baggage.component.css',
})
export class AdminBaggageComponent implements OnInit {
  private readonly service = inject(BaggageService);
  private readonly cdr = inject(ChangeDetectorRef);

  readonly statuses: BaggageStatus[] = ['REGISTERED','CHECKED_IN','SECURITY_CLEARED','LOADED','IN_TRANSIT','ARRIVED','DELIVERED','LOST'];
  pnr = '';
  baggageTag = '';
  flightNumber = '';
  statusFilter = '';
  records: BaggageRecord[] = [];
  summary: BaggageSummary | null = null;
  statusDrafts: Record<number, BaggageStatus> = {};
  noteDrafts: Record<number, string> = {};
  expanded = new Set<number>();
  loading = true;
  summaryLoading = true;
  savingId: number | null = null;
  error = '';
  notice = '';

  ngOnInit(): void { this.loadAll(); }

  loadAll(): void {
    this.loading = true;
    this.summaryLoading = true;
    this.error = '';
    updateViewWhenSettled(forkJoin({
      records: this.service.adminSearch({ pnr: this.pnr, baggageTag: this.baggageTag, flightNumber: this.flightNumber, status: this.statusFilter }),
      summary: this.service.summary(),
    }), this.cdr, () => { this.loading = false; this.summaryLoading = false; }).subscribe({
      next: result => {
        this.records = result.records;
        this.summary = result.summary;
        this.statusDrafts = Object.fromEntries(result.records.map(row => [row.baggageId, this.nextStatuses(row.baggageStatus)[0] ?? row.baggageStatus]));
      },
      error: err => this.error = this.message(err, 'Baggage records could not be loaded.'),
    });
  }

  search(): void { this.loadAll(); }
  clearFilters(): void { this.pnr=''; this.baggageTag=''; this.flightNumber=''; this.statusFilter=''; this.loadAll(); }

  nextStatuses(status: BaggageStatus): BaggageStatus[] {
    const map: Record<BaggageStatus, BaggageStatus[]> = {
      REGISTERED: ['CHECKED_IN','LOST'], CHECKED_IN: ['SECURITY_CLEARED','LOST'],
      SECURITY_CLEARED: ['LOADED','LOST'], LOADED: ['IN_TRANSIT','LOST'],
      IN_TRANSIT: ['ARRIVED','LOST'], ARRIVED: ['DELIVERED','LOST'], DELIVERED: [], LOST: [],
    };
    return map[status] ?? [];
  }

  toggleHistory(id: number): void {
    if (this.expanded.has(id)) this.expanded.delete(id); else this.expanded.add(id);
  }

  saveStatus(record: BaggageRecord): void {
    const next = this.statusDrafts[record.baggageId];
    if (!next || !this.nextStatuses(record.baggageStatus).includes(next) || this.savingId !== null) return;
    this.savingId = record.baggageId;
    this.error = '';
    this.notice = '';
    updateViewWhenSettled(this.service.updateStatus(record.baggageId, next, this.noteDrafts[record.baggageId] ?? ''),
      this.cdr, () => this.savingId = null).subscribe({
      next: updated => {
        this.records = this.records.map(row => row.baggageId === updated.baggageId ? updated : row);
        this.statusDrafts[updated.baggageId] = this.nextStatuses(updated.baggageStatus)[0] ?? updated.baggageStatus;
        this.notice = `Baggage ${updated.baggageTag} moved to ${updated.baggageStatus}.`;
        this.service.summary().subscribe({
          next: summary => { this.summary = summary; this.cdr.markForCheck(); },
          error: err => { this.error = this.message(err, 'Baggage summary could not be refreshed.'); this.cdr.markForCheck(); },
        });
      },
      error: err => this.error = this.message(err, 'Baggage status could not be updated.'),
    });
  }

  private message(error: any, fallback: string): string {
    return error?.error?.message || (error?.status === 0
      ? 'Cannot reach the baggage service at http://localhost:8081.'
      : `${fallback}${error?.status ? ` (HTTP ${error.status})` : ''}`);
  }
}
