import { ChangeDetectorRef, Component, Injector, OnInit, afterNextRender, inject, runInInjectionContext } from '@angular/core';
import { BookingDetails } from '../../models/entities.model';
import { BookingService } from '../../services/booking.service';
import { BaggageBooking, BaggageCategory, BaggageQuote, BaggageRecord, BaggageRequest, BaggageService } from '../../services/baggage.service';
import { updateViewWhenSettled } from '../../shared/async-view';

@Component({
  selector: 'app-baggage',
  standalone: false,
  templateUrl: './baggage.component.html',
  styleUrl: './baggage.component.css',
})
export class BaggageComponent implements OnInit {
  private readonly bookingsApi = inject(BookingService);
  private readonly baggageApi = inject(BaggageService);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly injector = inject(Injector);

  bookings: BookingDetails[] = [];
  selected: BaggageBooking | null = null;
  selectedBookingId: number | null = null;
  selectedTicketId: number | null = null;
  category: BaggageCategory = 'Cabin';
  weight: number | null = null;
  quote: BaggageQuote | null = null;
  registered: BaggageRecord | null = null;
  loading = true;
  bookingLoading = false;
  quoteLoading = false;
  saving = false;
  error = '';
  quoteError = '';
  notice = '';
  selectedPrintTagId: number | null = null;
  private quoteSequence = 0;

  ngOnInit(): void { this.loadBookings(); }

  loadBookings(): void {
    this.loading = true;
    this.error = '';
    updateViewWhenSettled(this.bookingsApi.mine(), this.cdr, () => this.loading = false).subscribe({
      next: rows => this.bookings = rows,
      error: err => this.error = this.message(err, 'Your bookings could not be loaded.'),
    });
  }

  selectBooking(booking: BookingDetails): void {
    this.selectedBookingId = booking.bookingId;
    this.selected = null;
    this.selectedTicketId = null;
    this.category = 'Cabin';
    this.weight = null;
    this.registered = null;
    this.notice = '';
    this.error = '';
    this.loadSelectedBooking(booking.bookingId);
  }

  loadSelectedBooking(bookingId: number): void {
    this.bookingLoading = true;
    updateViewWhenSettled(this.baggageApi.booking(bookingId), this.cdr, () => this.bookingLoading = false).subscribe({
      next: result => {
        this.selected = result;
        if (this.selectedTicketId === null && result.passengers.length) this.selectedTicketId = result.passengers[0].ticketId;
        this.refreshQuote();
      },
      error: err => this.error = this.message(err, 'Booking baggage details could not be loaded.'),
    });
  }

  refreshQuote(): void {
    const requestId = ++this.quoteSequence;
    this.quote = null;
    this.quoteError = '';
    if (this.selectedTicketId === null || this.weight === null || !Number.isFinite(this.weight) || this.weight <= 0) {
      this.quoteLoading = false;
      return;
    }
    const request: BaggageRequest = { ticketId: this.selectedTicketId, baggageType: this.category, weight: this.weight };
    this.quoteLoading = true;
    updateViewWhenSettled(this.baggageApi.quote(request), this.cdr, () => {
      if (requestId === this.quoteSequence) this.quoteLoading = false;
    }).subscribe({
      next: quote => { if (requestId === this.quoteSequence) this.quote = quote; },
      error: err => { if (requestId === this.quoteSequence) this.quoteError = this.message(err, 'The baggage fee could not be calculated.'); },
    });
  }

  get canRegister(): boolean {
    return !!this.selected?.bookingStatus && this.selected.bookingStatus.toLowerCase() === 'confirmed'
      && this.quote !== null && !this.quoteLoading && !this.saving
      && this.quote.ticketId === this.selectedTicketId && this.quote.baggageType === this.category
      && this.weight !== null && this.quote.weightToRegister === this.weight;
  }

  register(): void {
    if (!this.canRegister || this.selectedTicketId === null || this.weight === null || this.saving) return;
    const request: BaggageRequest = { ticketId: this.selectedTicketId, baggageType: this.category, weight: this.weight };
    this.saving = true;
    this.error = '';
    this.notice = '';
    updateViewWhenSettled(this.baggageApi.register(request), this.cdr, () => this.saving = false).subscribe({
      next: record => {
        this.registered = record;
        this.notice = `Baggage registered. Tag ${record.baggageTag} is ready.`;
        this.loadSelectedBooking(record.bookingId);
      },
      error: err => this.error = this.message(err, 'Baggage could not be registered.'),
    });
  }

  allowance(category: BaggageCategory): number {
    return category === 'Cabin' ? this.selected?.cabinAllowanceKg ?? 7 : this.selected?.checkedAllowanceKg ?? 15;
  }

  maxWeight(category: BaggageCategory): number {
    return category === 'Cabin' ? this.selected?.cabinMaxSingleBagKg ?? 10 : this.selected?.checkedMaxSingleBagKg ?? 32;
  }

  printTag(record: BaggageRecord): void {
    this.selectedPrintTagId = record.baggageId;
    this.cdr.markForCheck();
    runInInjectionContext(this.injector, () => afterNextRender(() => window.print()));
  }

  private message(error: any, fallback: string): string {
    return error?.error?.message || (error?.status === 0
      ? 'Cannot reach the baggage service at http://localhost:8081.'
      : `${fallback}${error?.status ? ` (HTTP ${error.status})` : ''}`);
  }
}
