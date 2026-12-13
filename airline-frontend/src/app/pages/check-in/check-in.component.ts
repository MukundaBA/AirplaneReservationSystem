import { ChangeDetectorRef, Component, inject } from '@angular/core';
import { forkJoin } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { updateViewWhenSettled } from '../../shared/async-view';

@Component({
  selector: 'app-check-in',
  standalone: false,
  templateUrl: './check-in.component.html',
  styleUrl: './check-in.component.css',
})
export class CheckInComponent {
  private readonly api = inject(ApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  pnr = '';
  loading = false;
  savingId: number | null = null;
  error = '';
  notice = '';
  booking: any = null;
  tickets: any[] = [];
  checkins: any[] = [];
  boardingPass: any = null;

  lookup(): void {
    this.error = '';
    this.notice = '';
    this.booking = null;
    this.tickets = [];
    this.checkins = [];
    this.boardingPass = null;
    const code = this.pnr.trim().toUpperCase();
    if (!code) {
      this.error = 'Enter your booking reference.';
      return;
    }
    this.loading = true;
    updateViewWhenSettled(
      forkJoin({
        bookings: this.api.list('bookings'),
        tickets: this.api.list('tickets'),
        checkins: this.api.list('checkins'),
      }),
      this.changeDetector,
      () => (this.loading = false),
    ).subscribe({
      next: (data) => {
        this.booking =
          data.bookings.find((item: any) => String(item.pnrCode).toUpperCase() === code) ?? null;
        if (this.booking) {
          this.tickets = data.tickets.filter(
            (ticket: any) => Number(ticket.booking?.bookingId) === Number(this.booking.bookingId),
          );
          this.checkins = data.checkins.filter((item: any) =>
            this.tickets.some(
              (ticket) => Number(ticket.ticketId) === Number(item.ticket?.ticketId),
            ),
          );
          if (!this.tickets.length)
            this.error =
              'This booking has no ticket records yet. Contact the airline project administrator.';
        } else
          this.error = 'No booking was found for that reference. Check the code and try again.';
      },
      error: (err) => {
        this.error =
          (err instanceof Error ? err.message : null) ||
          (err?.status === 0
            ? 'Could not reach the backend at http://localhost:8081.'
            : 'Booking details could not be loaded. Try again.');
      },
    });
  }
  checkIn(ticket: any): void {
    if (this.existingCheckin(ticket)) return;
    this.error = '';
    this.savingId = ticket.ticketId;
    const d = new Date();
    const pad = (n: number) => String(n).padStart(2, '0');
    const datetime = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;
    updateViewWhenSettled(
      this.api.create('checkins', {
        ticket: { ticketId: ticket.ticketId },
        checkinDatetime: datetime,
        checkinMethod: 'Web',
        checkinStatus: 'Completed',
        boardingGroup: 'A',
      }),
      this.changeDetector,
      () => (this.savingId = null),
    ).subscribe({
      next: (record) => {
        this.checkins = [...this.checkins, record];
        this.boardingPass = ticket;
        this.notice = 'Check-in record saved.';
      },
      error: (err) => {
        this.error =
          (err instanceof Error ? err.message : null) ||
          err?.error?.message ||
          (err?.status === 409
            ? 'A check-in record already exists for this ticket.'
            : 'Check-in could not be saved.');
      },
    });
  }
  existingCheckin(ticket: any): any {
    return this.checkins.find((row) => Number(row.ticket?.ticketId) === Number(ticket.ticketId));
  }
  showPass(ticket: any): void {
    this.boardingPass = ticket;
  }
  printPass(): void {
    window.print();
  }
  trackTicket(_: number, ticket: any): number {
    return Number(ticket.ticketId);
  }
}
