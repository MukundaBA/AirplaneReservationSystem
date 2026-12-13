import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { ApiService } from '../../services/api.service';
import { Flight } from '../../models/flight.model';
import { Airport } from '../../models/airport.model';
import { updateViewWhenSettled } from '../../shared/async-view';

@Component({
  selector: 'app-booking',
  standalone: false,
  templateUrl: './booking.component.html',
  styleUrl: './booking.component.css',
})
export class BookingComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly changeDetector = inject(ChangeDetectorRef);
  flights: Flight[] = [];
  passengers: any[] = [];
  seats: any[] = [];
  tickets: any[] = [];
  flightId: number | null = null;
  selectedPassengerIds: number[] = [];
  selectedSeatIds: number[] = [];
  selectedFlight?: Flight;
  loading = true;
  loadingSeats = false;
  saving = false;
  paymentDemo = false;
  paymentMethod = 'UPI';
  fareAmount: number | null = null;
  error = '';
  seatError = '';
  confirmation: any = null;
  completed = false;

  ngOnInit(): void {
    updateViewWhenSettled(
      this.api.list<Flight>('flights'),
      this.changeDetector,
      () => (this.loading = false),
    ).subscribe({
      next: (rows) => {
        this.flights = (rows ?? [])
          .slice()
          .sort((a, b) => (a.departureDatetime ?? '').localeCompare(b.departureDatetime ?? ''));
        const id = Number(this.route.snapshot.queryParamMap.get('flightId'));
        if (id) this.chooseFlight(id);
      },
      error: () => {
        this.error = 'Flights could not be loaded. Start the backend and retry.';
      },
    });
    updateViewWhenSettled(this.api.list('passengers'), this.changeDetector).subscribe({
      next: (rows) => (this.passengers = rows ?? []),
      error: () => (this.error = 'Passenger records could not be loaded.'),
    });
    this.route.queryParamMap.subscribe((params) => {
      const id = Number(params.get('flightId'));
      if (id && id !== this.flightId) this.chooseFlight(id);
    });
  }

  chooseFlight(id: number | null): void {
    this.flightId = id;
    this.selectedFlight = this.flights.find((flight) => Number(flight.flightId) === Number(id));
    this.selectedSeatIds = [];
    this.seats = [];
    this.tickets = [];
    this.seatError = '';
    if (!this.selectedFlight) return;
    this.loadingSeats = true;
    const aircraftId = Number(this.selectedFlight.aircraft?.aircraftId);
    let loadedSeats = false;
    let loadedTickets = false;
    updateViewWhenSettled(this.api.list('seats'), this.changeDetector).subscribe({
      next: (rows) => {
        this.seats = (rows ?? [])
          .filter((seat: any) => Number(seat.aircraft?.aircraftId) === aircraftId)
          .sort((a: any, b: any) =>
            String(a.seatNumber).localeCompare(String(b.seatNumber), undefined, { numeric: true }),
          );
        loadedSeats = true;
        this.seatDataReady(loadedSeats, loadedTickets);
      },
      error: () => {
        this.seatError =
          'Seat inventory could not be loaded. Booking is paused to avoid assigning a seat blindly.';
        this.loadingSeats = false;
      },
    });
    updateViewWhenSettled(this.api.list('tickets'), this.changeDetector).subscribe({
      next: (rows) => {
        this.tickets = (rows ?? []).filter(
          (ticket: any) => Number(ticket.flight?.flightId) === Number(id),
        );
        loadedTickets = true;
        this.seatDataReady(loadedSeats, loadedTickets);
      },
      error: () => {
        this.seatError =
          'Occupied seats could not be verified from ticket records. Booking is paused for safety.';
        this.loadingSeats = false;
      },
    });
  }
  private seatDataReady(seatsReady: boolean, ticketsReady: boolean): void {
    if (seatsReady && ticketsReady) this.loadingSeats = false;
  }
  togglePassenger(id: number): void {
    this.selectedPassengerIds = this.selectedPassengerIds.includes(id)
      ? this.selectedPassengerIds.filter((item) => item !== id)
      : [...this.selectedPassengerIds, id];
  }
  toggleSeat(id: number): void {
    if (this.isOccupied(id)) return;
    this.selectedSeatIds = this.selectedSeatIds.includes(id)
      ? this.selectedSeatIds.filter((item) => item !== id)
      : [...this.selectedSeatIds, id];
  }
  isOccupied(seatId: number): boolean {
    return this.tickets.some((ticket) => Number(ticket.seat?.seatId) === Number(seatId));
  }
  isSelected(seatId: number): boolean {
    return this.selectedSeatIds.includes(Number(seatId));
  }
  airportName(airport?: Airport): string {
    return airport ? `${airport.city || airport.airportName} (${airport.airportCode})` : '—';
  }
  formatDuration(minutes?: number | null): string {
    if (minutes == null || minutes < 0) return '—';
    const hrs = Math.floor(minutes / 60);
    const mins = minutes % 60;
    return hrs ? `${hrs}h ${mins}m` : `${mins}m`;
  }
  passengerName(passenger: any): string {
    return [passenger?.firstName, passenger?.middleName, passenger?.lastName]
      .filter(Boolean)
      .join(' ');
  }
  passengerById(id: number): any {
    return this.passengers.find((person) => Number(person.passengerId) === Number(id));
  }
  get selectedSeats(): any[] {
    return this.seats.filter((seat) => this.selectedSeatIds.includes(Number(seat.seatId)));
  }

  submitBooking(): void {
    this.error = '';
    if (!this.selectedFlight) {
      this.error = 'Select a flight to continue.';
      return;
    }
    if (!this.selectedPassengerIds.length) {
      this.error = 'Select at least one passenger.';
      return;
    }
    if (this.selectedSeatIds.length !== this.selectedPassengerIds.length) {
      this.error = `Choose one available seat for each passenger (${this.selectedPassengerIds.length} needed).`;
      return;
    }
    if (this.fareAmount === null || this.fareAmount < 0) {
      this.error = 'Enter the fare amount for this booking.';
      return;
    }
    if (this.loadingSeats || this.seatError) {
      this.error = this.seatError || 'Wait for seat availability to finish loading.';
      return;
    }
    const pnr = this.makeCode(6);
    const bookingPayload = {
      pnrCode: pnr,
      bookingDate: this.localDateTime(),
      bookingStatus: 'Confirmed',
      totalAmount: Number(this.fareAmount) * this.selectedPassengerIds.length,
    };
    this.saving = true;
    this.completed = false;
    updateViewWhenSettled(
      this.api.create('bookings', bookingPayload),
      this.changeDetector,
    ).subscribe({
      next: (booking) => {
        this.confirmation = {
          booking,
          passengers: this.selectedPassengerIds.map((id) => this.passengerById(id)),
          flight: this.selectedFlight,
          tickets: [],
          stage: 'Booking created',
        };
        this.createPassengerLinks(booking, pnr, 0);
      },
      error: (err) => {
        this.error = this.apiError(err, 'Booking could not be created.');
        this.saving = false;
      },
    });
  }
  private createPassengerLinks(booking: any, pnr: string, index: number): void {
    if (index >= this.selectedPassengerIds.length) {
      this.createTickets(booking, pnr, 0);
      return;
    }
    const passengerId = this.selectedPassengerIds[index];
    updateViewWhenSettled(
      this.api.createBookingPassenger({
        booking: { bookingId: booking.bookingId },
        passenger: { passengerId },
        passengerSequence: index + 1,
        passengerType: 'Adult',
        specialRequest: null,
      }),
      this.changeDetector,
    ).subscribe({
      next: () => {
        this.createPassengerLinks(booking, pnr, index + 1);
      },
      error: (err) => {
        this.partialFailure(
          'Booking saved but passenger information could not be fully linked',
          err,
          index,
        );
      },
    });
  }
  private createTickets(booking: any, pnr: string, index: number): void {
    if (index >= this.selectedPassengerIds.length) {
      if (this.paymentDemo) {
        this.createDemoPayment(booking, pnr);
        return;
      }
      this.finishBooking();
      return;
    }
    const passengerId = this.selectedPassengerIds[index];
    const seatId = this.selectedSeatIds[index];
    const payload = {
      booking: { bookingId: booking.bookingId },
      passenger: { passengerId },
      flight: { flightId: this.selectedFlight!.flightId },
      seat: { seatId },
      ticketNumber: `AV-${pnr}-${index + 1}`,
      issueDate: this.localDateTime(),
      ticketStatus: 'Issued',
      fareAmount: Number(this.fareAmount),
    };
    updateViewWhenSettled(this.api.create('tickets', payload), this.changeDetector).subscribe({
      next: (ticket) => {
        this.confirmation.tickets.push(ticket);
        this.createTickets(booking, pnr, index + 1);
      },
      error: (err) => {
        this.partialFailure(
          'Booking and passenger links were saved, but ticket creation stopped',
          err,
          index,
        );
      },
    });
  }
  private createDemoPayment(booking: any, pnr: string): void {
    updateViewWhenSettled(
      this.api.create('payments', {
        booking: { bookingId: booking.bookingId },
        paymentDate: this.localDateTime(),
        paymentAmount: Number(this.fareAmount) * this.selectedPassengerIds.length,
        paymentMethod: this.paymentMethod,
        paymentStatus: 'Demo only',
        transactionReference: `DEMO-${pnr}`,
      }),
      this.changeDetector,
    ).subscribe({
      next: () => {
        this.confirmation.demoPayment = true;
        this.finishBooking();
      },
      error: (err) => {
        this.error = `Booking and tickets are saved. The demo payment record could not be saved: ${this.apiError(err, 'request failed')}`;
        this.finishBooking(false);
      },
    });
  }
  private finishBooking(showSuccess = true): void {
    this.saving = false;
    this.completed = true;
    this.confirmation.stage =
      this.confirmation.tickets.length === this.selectedPassengerIds.length
        ? 'Booking and tickets saved'
        : 'Booking saved';
    if (showSuccess) this.error = '';
  }
  private partialFailure(message: string, err: any, index: number): void {
    this.saving = false;
    this.completed = true;
    this.confirmation.stage = message;
    this.error = `${message}. ${index ? `${index} passenger record(s) completed before the error. ` : ''}${this.apiError(err, 'Check the backend response')}`;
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
  private localDateTime(): string {
    const d = new Date();
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;
  }
  private makeCode(length: number): string {
    const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
    const bytes = new Uint8Array(length);
    crypto.getRandomValues(bytes);
    return Array.from(bytes, (byte) => chars[byte % chars.length]).join('');
  }
  trackById(_: number, item: any): number {
    return Number(item.flightId ?? item.passengerId ?? item.seatId);
  }
}
