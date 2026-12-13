import { ChangeDetectorRef, Component, afterNextRender, inject, Injector, OnInit, runInInjectionContext } from '@angular/core';
import { EMPTY, catchError, map, switchMap } from 'rxjs';
import { BookingCheckIn, BoardingPass, CheckInService } from '../../services/check-in.service';
import { updateViewWhenSettled } from '../../shared/async-view';

@Component({
  selector: 'app-check-in',
  standalone: false,
  templateUrl: './check-in.component.html',
  styleUrl: './check-in.component.css',
})
export class CheckInComponent implements OnInit {
  private readonly api = inject(CheckInService);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly injector = inject(Injector);

  bookings: BookingCheckIn[] = [];
  selected: BookingCheckIn | null = null;
  selectedTicketIds = new Set<number>();
  passes: BoardingPass[] = [];
  qrImages: Record<string, string> = {};
  loading = true;
  saving = false;
  error = '';
  notice = '';
  selectedPrintPass: BoardingPass | null = null;

  ngOnInit(): void {
    this.loadMine();
  }

  loadMine(): void {
    this.loading = true;
    this.error = '';
    updateViewWhenSettled(this.api.mine(), this.cdr, () => (this.loading = false)).subscribe({
      next: rows => {
        this.bookings = rows;
        if (this.selected) {
          this.selected = rows.find(booking => booking.bookingId === this.selected?.bookingId) ?? null;
          this.reconcileSelectedTickets();
          this.syncPasses();
        }
      },
      error: error => (this.error = this.message(error, 'Your bookings could not be loaded.')),
    });
  }

  selectBooking(booking: BookingCheckIn): void {
    this.selected = booking;
    this.error = '';
    this.notice = '';
    this.selectedTicketIds = new Set(
      booking.passengers.filter(passenger => passenger.eligible && !passenger.checkedIn).map(passenger => passenger.ticketId),
    );
    this.syncPasses();
  }

  togglePassenger(ticketId: number): void {
    if (this.selectedTicketIds.has(ticketId)) this.selectedTicketIds.delete(ticketId);
    else this.selectedTicketIds.add(ticketId);
  }

  checkInSelected(): void {
    const booking = this.selected;
    if (!booking || this.saving || !booking.eligible || !this.selectedTicketIds.size) return;

    const ticketIds = [...this.selectedTicketIds].filter(ticketId => {
      const passenger = booking.passengers.find(person => person.ticketId === ticketId);
      return passenger?.eligible && !passenger.checkedIn;
    });
    if (!ticketIds.length) return;

    this.saving = true;
    this.error = '';
    this.notice = '';
    updateViewWhenSettled(
      this.api.checkIn(booking.bookingId, ticketIds).pipe(
        switchMap(createdPasses =>
          this.api.booking(booking.bookingId).pipe(
            map(refreshedBooking => ({ createdPasses, refreshedBooking })),
            catchError(refreshError => {
              const createdByTicket = new Map(createdPasses.map(pass => [pass.ticketNumber, pass]));
              const acceptedBooking = {
                ...booking,
                passengers: booking.passengers.map(passenger => {
                  const pass = createdByTicket.get(passenger.ticketNumber);
                  return pass ? { ...passenger, checkedIn: true, boardingPass: pass } : passenger;
                }),
              };
              this.selected = acceptedBooking;
              this.bookings = this.bookings.map(row => row.bookingId === acceptedBooking.bookingId ? acceptedBooking : row);
              this.selectedTicketIds.clear();
              this.error = `The check-in was accepted, but the booking refresh failed. ${this.message(refreshError, 'Refresh your bookings to confirm the final status.')}`;
              this.passes = this.mergePasses(booking, createdPasses);
              this.createQrImages(this.passes);
              return EMPTY;
            }),
          ),
        ),
      ),
      this.cdr,
      () => (this.saving = false),
    ).subscribe({
      next: ({ refreshedBooking }) => {
        this.selected = refreshedBooking;
        this.bookings = this.bookings.map(row => row.bookingId === refreshedBooking.bookingId ? refreshedBooking : row);
        this.selectedTicketIds.clear();
        this.syncPasses();
        const checkedCount = refreshedBooking.passengers.filter(passenger => passenger.checkedIn).length;
        this.notice = `Check-in complete for ${ticketIds.length} passenger(s). ${checkedCount} passenger(s) are now checked in.`;
      },
      error: error => (this.error = this.message(error, 'Check-in could not be completed.')),
    });
  }

  bookingStatus(booking: BookingCheckIn): string {
    if (this.isCancelled(booking)) return 'Cancelled';
    const eligible = booking.passengers.filter(passenger => passenger.eligible);
    if (!eligible.length) return 'No eligible passengers';
    const checkedInCount = eligible.filter(passenger => passenger.checkedIn).length;
    if (checkedInCount === eligible.length) return 'Checked In';
    if (checkedInCount > 0) return 'Partially Checked In';
    return booking.eligible ? 'Check-in Available' : booking.eligibilityMessage;
  }

  bookingStatusMessage(booking: BookingCheckIn): string {
    if (this.isCancelled(booking)) return 'This booking has been cancelled.';
    const eligible = booking.passengers.filter(passenger => passenger.eligible);
    if (!eligible.length) return 'There are no passengers eligible for online check-in.';
    const checkedInCount = eligible.filter(passenger => passenger.checkedIn).length;
    if (checkedInCount === eligible.length) return `All ${eligible.length} eligible passenger(s) are checked in.`;
    if (checkedInCount > 0) {
      const progress = `${checkedInCount} of ${eligible.length} eligible passenger(s) are checked in.`;
      return booking.eligible ? `${progress} Check-in is available for the remaining passengers.` : `${progress} ${booking.eligibilityMessage}`;
    }
    return booking.eligible
      ? `${eligible.length} eligible passenger(s) are ready for check-in.`
      : booking.eligibilityMessage;
  }

  bookingStatusClass(booking: BookingCheckIn): string {
    return this.bookingStatus(booking).toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
  }

  hasBoardingPass(booking: BookingCheckIn): boolean {
    return booking.passengers.some(passenger => passenger.boardingPass !== null);
  }

  canCheckIn(booking: BookingCheckIn): boolean {
    return booking.eligible && !this.isCancelled(booking)
      && booking.passengers.some(passenger => passenger.eligible && !passenger.checkedIn);
  }

  passengerStatus(booking: BookingCheckIn, ticketId: number): string {
    const passenger = booking.passengers.find(person => person.ticketId === ticketId);
    if (!passenger) return 'Unavailable';
    if (passenger.checkedIn) return passenger.boardingPass ? 'Checked In' : 'Pass pending';
    if (!passenger.eligible) return 'Not eligible';
    return booking.eligible ? 'Ready for check-in' : 'Unavailable';
  }

  viewExistingPasses(): void {
    this.syncPasses();
  }

  printPass(pass: BoardingPass): void {
    this.selectedPrintPass = pass;
    this.cdr.markForCheck();
    runInInjectionContext(this.injector, () => afterNextRender(() => window.print()));
  }

  private reconcileSelectedTickets(): void {
    if (!this.selected) return;
    const available = this.selected.passengers
      .filter(passenger => passenger.eligible && !passenger.checkedIn)
      .map(passenger => passenger.ticketId);
    this.selectedTicketIds = new Set(available.filter(ticketId => this.selectedTicketIds.has(ticketId)));
  }

  private syncPasses(): void {
    this.passes = this.selected?.passengers.flatMap(passenger => passenger.boardingPass ? [passenger.boardingPass] : []) ?? [];
    this.createQrImages(this.passes);
  }

  private mergePasses(booking: BookingCheckIn, createdPasses: BoardingPass[]): BoardingPass[] {
    const all = [
      ...booking.passengers.flatMap(passenger => passenger.boardingPass ? [passenger.boardingPass] : []),
      ...createdPasses,
    ];
    return [...new Map(all.map(pass => [pass.boardingPassId, pass])).values()];
  }

  private isCancelled(booking: BookingCheckIn): boolean {
    return booking.bookingStatus?.toLowerCase() === 'cancelled';
  }

  private createQrImages(passes: BoardingPass[]): void {
    for (const pass of passes) {
      if (this.qrImages[pass.boardingPassNumber]) continue;
      import('qrcode').then(({ default: QRCode }) => QRCode.toDataURL(pass.boardingPassNumber, {
        errorCorrectionLevel: 'M', margin: 1, width: 180,
      }))
        .then(url => {
          this.qrImages[pass.boardingPassNumber] = url;
          this.cdr.markForCheck();
        })
        .catch(() => {
          this.error = 'A demonstration QR image could not be generated.';
          this.cdr.markForCheck();
        });
    }
  }

  private message(error: any, fallback: string): string {
    return error?.error?.message
      || (error?.status === 0
        ? 'Cannot reach the check-in service at http://localhost:8081.'
        : `${fallback}${error?.status ? ` (HTTP ${error.status})` : ''}`);
  }
}
