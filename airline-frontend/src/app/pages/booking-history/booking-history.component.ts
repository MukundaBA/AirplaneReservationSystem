import { ChangeDetectorRef, Component, afterNextRender, inject, Injector, OnInit, runInInjectionContext } from '@angular/core';
import { BookingDetails } from '../../models/entities.model';
import { BookingService } from '../../services/booking.service';
import { BoardingPass, BookingCheckIn, CheckInService } from '../../services/check-in.service';
import { PaymentDetails, PaymentService } from '../../services/payment.service';
import { updateViewWhenSettled } from '../../shared/async-view';
import { catchError, forkJoin, of } from 'rxjs';

@Component({
  selector: 'app-booking-history',
  standalone: false,
  templateUrl: './booking-history.component.html',
  styleUrl: './booking-history.component.css',
})
export class BookingHistoryComponent implements OnInit {
  private readonly bookingsApi = inject(BookingService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  private readonly checkInApi = inject(CheckInService);
  private readonly paymentsApi = inject(PaymentService);
  private readonly injector = inject(Injector);

  pnr = '';
  cancellationReason = '';
  booking: BookingDetails | null = null;
  loading = false;
  cancelling = false;
  error = '';
  notice = '';
  myBookings: BookingDetails[] = [];
  historyLoading = true;
  boardingPasses: BoardingPass[] = [];
  boardingPassError = '';
  detailPayments: PaymentDetails[] = [];
  checkInDetails: BookingCheckIn | null = null;
  detailsLoading = false;
  paymentError = '';
  checkInError = '';
  qrImages: Record<string, string> = {};
  selectedPrintPassId: number | null = null;

  ngOnInit(): void {
    updateViewWhenSettled(
      this.bookingsApi.mine(),
      this.changeDetector,
      () => (this.historyLoading = false),
    ).subscribe({
      next: (rows) => (this.myBookings = rows),
      error: (err) => (this.error = this.apiError(err, 'Your bookings could not be loaded.')),
    });
    updateViewWhenSettled(this.checkInApi.boardingPasses(), this.changeDetector).subscribe({
      next: passes => {
        this.boardingPasses = passes;
        this.createQrImages(passes);
      },
      error: err => this.boardingPassError = this.apiError(err, 'Boarding passes could not be loaded.'),
    });
  }

  passesFor(pnr: string): BoardingPass[] {
    return this.boardingPasses.filter(pass => pass.pnr === pnr);
  }

  isIncompleteDraft(item: BookingDetails): boolean {
    return item.bookingStatus.toLowerCase() === 'pending' && !item.flight &&
      item.passengers.every((person) => !person.ticketId);
  }

  canCompleteDraft(item: BookingDetails): boolean {
    return this.isIncompleteDraft(item) && item.passengers.length > 0;
  }

  bookingDisplayStatus(item: BookingDetails): string {
    return this.canCompleteDraft(item) ? 'Action Required' : item.bookingStatus;
  }

  hasSuccessfulPayment(): boolean {
    return this.detailPayments.some((payment) =>
      ['SUCCESS', 'SUCCESSFUL', 'REFUNDED'].includes(payment.status.toUpperCase()),
    );
  }

  printPass(pass: BoardingPass): void {
    this.selectedPrintPassId = pass.boardingPassId;
    this.changeDetector.markForCheck();
    runInInjectionContext(this.injector, () => afterNextRender(() => window.print()));
  }

  private createQrImages(passes: BoardingPass[]): void {
    for (const pass of passes) {
      import('qrcode').then(({ default: QRCode }) => QRCode.toDataURL(pass.boardingPassNumber, { errorCorrectionLevel: 'M', margin: 1, width: 150 }))
        .then(url => {
          this.qrImages[pass.boardingPassNumber] = url;
          this.changeDetector.markForCheck();
        })
        .catch(() => {
          this.boardingPassError = 'A demonstration QR image could not be generated.';
          this.changeDetector.markForCheck();
        });
    }
  }

  lookup(): void {
    const reference = this.pnr.trim().toUpperCase();
    this.error = '';
    this.notice = '';
    this.booking = null;
    this.detailsLoading = false;
    this.detailPayments = [];
    this.checkInDetails = null;
    this.paymentError = '';
    this.checkInError = '';
    if (!reference) {
      this.error = 'Enter your booking reference.';
      return;
    }
    this.loading = true;
    updateViewWhenSettled(
      this.bookingsApi.lookup(reference),
      this.changeDetector,
      () => (this.loading = false),
    ).subscribe({
      next: (booking) => {
        this.booking = booking;
        this.loadBookingDetails(booking);
      },
      error: (err) => {
        this.error = this.apiError(err, 'Booking details could not be loaded.');
      },
    });
  }

  private loadBookingDetails(booking: BookingDetails): void {
    this.detailsLoading = true;
    this.paymentError = '';
    this.checkInError = '';
    updateViewWhenSettled(
      forkJoin({
        payments: this.paymentsApi.byBooking(booking.bookingId).pipe(catchError(err => {
          this.paymentError = this.apiError(err, 'Payment details could not be loaded.');
          return of([] as PaymentDetails[]);
        })),
        checkIn: this.checkInApi.booking(booking.bookingId).pipe(catchError(err => {
          this.checkInError = this.apiError(err, 'Check-in details could not be loaded.');
          return of(null as BookingCheckIn | null);
        })),
      }),
      this.changeDetector,
      () => (this.detailsLoading = false),
    ).subscribe({
      next: details => {
        this.detailPayments = details.payments;
        this.checkInDetails = details.checkIn;
        if (details.checkIn) {
          const refreshedPasses = details.checkIn.passengers.flatMap(person => person.boardingPass ? [person.boardingPass] : []);
          this.boardingPasses = [
            ...this.boardingPasses.filter(pass => pass.pnr !== booking.pnrCode),
            ...refreshedPasses,
          ];
          this.createQrImages(refreshedPasses);
        }
      },
      error: err => {
        this.error = this.apiError(err, 'Booking details could not be completed.');
      },
    });
  }

  checkInStatus(): string {
    if (this.booking?.bookingStatus.toLowerCase() === 'cancelled') return 'Cancelled';
    if (!this.checkInDetails) return this.checkInError ? 'Unavailable' : 'Pending';
    const eligible = this.checkInDetails.passengers.filter(passenger => passenger.eligible);
    if (!eligible.length) return 'Not available';
    const completed = eligible.filter(passenger => passenger.checkedIn).length;
    if (completed === eligible.length) return 'Checked In';
    if (completed > 0) return 'Partially Checked In';
    return this.checkInDetails.eligible ? 'Check-in Available' : this.checkInDetails.eligibilityMessage;
  }

  statusClass(status: string | null | undefined): string {
    return (status ?? 'pending').toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
  }

  viewBoardingPass(pass: BoardingPass): void {
    this.selectedPrintPassId = pass.boardingPassId;
    this.changeDetector.markForCheck();
    runInInjectionContext(this.injector, () => afterNextRender(() => {
      document.getElementById(`boarding-pass-${pass.boardingPassId}`)?.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }));
  }

  cancelBooking(): void {
    if (!this.booking || !this.cancellationReason.trim() || this.cancelling) return;
    if (
      !window.confirm(
        `Cancel booking ${this.booking.pnrCode}? Its tickets will be retained as cancelled history.`,
      )
    ) {
      return;
    }
    this.cancelling = true;
    this.error = '';
    this.notice = '';
    updateViewWhenSettled(
      this.bookingsApi.cancel(this.booking.bookingId, this.cancellationReason.trim()),
      this.changeDetector,
      () => (this.cancelling = false),
    ).subscribe({
      next: (booking) => {
        this.booking = booking;
        this.cancellationReason = '';
        this.notice = 'Booking cancelled. Its assigned seats are available again.';
        this.loadBookingDetails(booking);
      },
      error: (err) => {
        this.error = this.apiError(err, 'Booking could not be cancelled.');
      },
    });
  }

  passengerName(person: BookingDetails['passengers'][number]): string {
    return [person.firstName, person.middleName, person.lastName].filter(Boolean).join(' ');
  }

  private apiError(err: any, fallback: string): string {
    return (
      err?.error?.message ||
      (err instanceof Error ? err.message : '') ||
      (err?.status === 0
        ? 'Backend is unreachable at http://localhost:8081.'
        : `${fallback}${err?.status ? ` (HTTP ${err.status})` : ''}`)
    );
  }
}
