import { ChangeDetectorRef, Component, afterNextRender, inject, Injector, OnInit, runInInjectionContext } from '@angular/core';
import { BookingDetails } from '../../models/entities.model';
import { BookingService } from '../../services/booking.service';
import { BoardingPass, CheckInService } from '../../services/check-in.service';
import { updateViewWhenSettled } from '../../shared/async-view';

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
      next: (booking) => (this.booking = booking),
      error: (err) => {
        this.error = this.apiError(err, 'Booking details could not be loaded.');
      },
    });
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
    if (err instanceof Error) return err.message;
    return (
      err?.error?.message ||
      (err?.status === 0
        ? 'Backend is unreachable at http://localhost:8081.'
        : `${fallback}${err?.status ? ` (HTTP ${err.status})` : ''}`)
    );
  }
}
