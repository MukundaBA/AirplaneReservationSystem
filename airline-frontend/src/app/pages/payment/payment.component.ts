import { ChangeDetectorRef, Component, inject, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { ApiService } from '../../services/api.service';
import { PaymentDetails, PaymentService } from '../../services/payment.service';
import { updateViewWhenSettled } from '../../shared/async-view';

interface BookingSummary {
  bookingId: number;
  pnrCode: string;
  bookingStatus: string;
  totalAmount: number;
  flight?: {
    flightNumber: string;
    departureAirportCode: string;
    arrivalAirportCode: string;
  } | null;
  passengers?: { ticketId?: number | null }[];
}

@Component({
  selector: 'app-payment',
  standalone: false,
  templateUrl: './payment.component.html',
  styleUrl: './payment.component.css',
})
export class PaymentComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(ApiService);
  private readonly service = inject(PaymentService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  pnr = '';
  method = 'UPI';
  booking: BookingSummary | null = null;
  payments: PaymentDetails[] = [];
  myPayments: PaymentDetails[] = [];
  historyLoading = true;
  receipt: PaymentDetails | null = null;
  lookupLoading = false;
  paying = false;
  lookupError = '';
  paymentError = '';
  confirmed = false;

  get bookingCanBePaid(): boolean {
    const booking = this.booking;
    return !!booking && booking.bookingStatus.toLowerCase() === 'confirmed' && !!booking.flight &&
      !!booking.passengers?.length && booking.passengers.every((passenger) => !!passenger.ticketId);
  }

  ngOnInit(): void {
    const reference = this.route.snapshot.queryParamMap.get('pnr')?.trim() ?? '';
    this.pnr = reference;
    this.loadMyPayments();
    if (reference) this.lookup();
  }

  loadMyPayments(): void {
    updateViewWhenSettled(
      this.service.mine(),
      this.changeDetector,
      () => (this.historyLoading = false),
    ).subscribe({
      next: (rows) => (this.myPayments = rows),
      error: () => (this.myPayments = []),
    });
  }

  lookup(): void {
    const reference = this.pnr.trim();
    this.lookupError = '';
    this.booking = null;
    this.payments = [];
    this.receipt = null;
    if (!reference) {
      this.lookupError = 'Enter a booking PNR to find your booking.';
      this.changeDetector.markForCheck();
      return;
    }
    if (this.lookupLoading) return;
    this.lookupLoading = true;
    updateViewWhenSettled(
      this.api.getPath<BookingSummary>(`bookings/lookup?pnr=${encodeURIComponent(reference)}`),
      this.changeDetector,
      () => (this.lookupLoading = false),
    ).subscribe({
      next: (booking) => {
        this.booking = booking;
        this.loadHistory(booking.bookingId);
      },
      error: (error) => (this.lookupError = this.apiError(error, 'Booking could not be found.')),
    });
  }

  loadHistory(bookingId: number): void {
    updateViewWhenSettled(this.service.byBooking(bookingId), this.changeDetector).subscribe({
      next: (payments) => (this.payments = payments),
      error: () => (this.payments = []),
    });
  }

  pay(outcome: 'SUCCESS' | 'FAILED'): void {
    if (!this.booking || !this.bookingCanBePaid || this.paying || !this.confirmed) return;
    this.paying = true;
    this.paymentError = '';
    this.receipt = null;
    updateViewWhenSettled(
      this.service.initiate({
        bookingId: this.booking.bookingId,
        paymentMethod: this.method,
        simulatedOutcome: outcome,
      }),
      this.changeDetector,
      () => (this.paying = false),
    ).subscribe({
      next: (payment: PaymentDetails) => {
        this.receipt = payment;
        this.confirmed = false;
        if (payment.status === 'FAILED') {
          this.paymentError = 'The demo payment failed. You can confirm and try another attempt.';
        }
        this.loadHistory(this.booking!.bookingId);
      },
      error: (error) => {
        this.paymentError = this.apiError(
          error,
          'Payment could not be completed. Please try again.',
        );
      },
    });
  }

  private apiError(error: any, fallback: string): string {
    if (error?.error?.message) return error.error.message;
    if (error?.status === 0) return 'Cannot reach the payment service at http://localhost:8081.';
    return `${fallback}${error?.status ? ` (HTTP ${error.status})` : ''}`;
  }
}
