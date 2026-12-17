import { ChangeDetectorRef, Component, OnDestroy, OnInit, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Subscription } from 'rxjs';
import {
  BookingDetails,
  BookingRequest,
  BookingTravelerInput,
  SeatAvailability,
} from '../../models/entities.model';
import { Flight } from '../../models/flight.model';
import { FlightService } from '../../services/flight.service';
import { BookingService } from '../../services/booking.service';
import { updateViewWhenSettled } from '../../shared/async-view';

interface TravelerForm extends Omit<BookingTravelerInput, 'seatId'> {
  seatId: number | null;
  passengerId?: number;
}

@Component({
  selector: 'app-booking',
  standalone: false,
  templateUrl: './booking.component.html',
  styleUrl: './booking.component.css',
})
export class BookingComponent implements OnInit, OnDestroy {
  private readonly flightsApi = inject(FlightService);
  private readonly bookingApi = inject(BookingService);
  private readonly route = inject(ActivatedRoute);
  private readonly changeDetector = inject(ChangeDetectorRef);
  private seatRequest?: Subscription;

  flights: Flight[] = [];
  seats: SeatAvailability[] = [];
  travelers: TravelerForm[] = [this.createTraveler()];
  flightId: number | null = null;
  selectedFlight?: Flight;
  assigningTravelerIndex = 0;
  loading = true;
  loadingSeats = false;
  loadingDraft = false;
  saving = false;
  error = '';
  seatError = '';
  confirmation: BookingDetails | null = null;
  completed = false;
  completionMode = false;
  completionPnr = '';
  readonly maxDate = this.localDateValue();

  ngOnInit(): void {
    const bookingId = Number(this.route.snapshot.paramMap?.get('bookingId'));
    this.completionMode = Number.isInteger(bookingId) && bookingId > 0;
    if (this.completionMode) {
      this.travelers = [];
      this.loadCompletionDraft(bookingId);
    }
    updateViewWhenSettled(
      this.flightsApi.getAll(),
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
      error: (err) => {
        this.error = this.apiError(
          err,
          'Flights could not be loaded. Start the backend and retry.',
        );
      },
    });
    this.route.queryParamMap.subscribe((params) => {
      const id = Number(params.get('flightId'));
      if (id && id !== this.flightId) this.chooseFlight(id);
    });
  }

  ngOnDestroy(): void {
    this.seatRequest?.unsubscribe();
  }

  chooseFlight(id: number | null): void {
    this.flightId = id;
    this.selectedFlight = this.flights.find((flight) => Number(flight.flightId) === Number(id));
    this.seatRequest?.unsubscribe();
    this.seats = [];
    this.travelers = this.travelers.map((traveler) => ({ ...traveler, seatId: null }));
    this.seatError = '';
    if (!this.selectedFlight) {
      this.loadingSeats = false;
      return;
    }

    this.loadingSeats = true;
    this.seatRequest = updateViewWhenSettled(
      this.flightsApi.getSeatAvailability(this.selectedFlight.flightId),
      this.changeDetector,
      () => (this.loadingSeats = false),
    ).subscribe({
      next: (seats) => {
        this.seats = seats ?? [];
        this.assigningTravelerIndex = this.firstUnassignedTraveler();
      },
      error: (err) => {
        this.seatError = this.apiError(
          err,
          'Seat inventory could not be loaded. Booking is paused to avoid assigning a seat blindly.',
        );
      },
    });
  }

  addTraveler(): void {
    if (this.completionMode || this.travelers.length >= 9) return;
    this.travelers = [...this.travelers, this.createTraveler()];
    this.assigningTravelerIndex = this.travelers.length - 1;
  }

  removeTraveler(index: number): void {
    if (this.completionMode || this.travelers.length <= 1) return;
    this.travelers = this.travelers.filter((_, itemIndex) => itemIndex !== index);
    this.assigningTravelerIndex = Math.min(this.assigningTravelerIndex, this.travelers.length - 1);
  }

  assignSeatToTraveler(index: number): void {
    this.assigningTravelerIndex = index;
  }

  toggleSeat(seatId: number): void {
    const seat = this.seats.find((item) => item.seatId === seatId);
    if (!seat || !seat.available || !this.travelers.length) return;
    const alreadyAssigned = this.travelers.findIndex((traveler) => traveler.seatId === seatId);
    if (alreadyAssigned === this.assigningTravelerIndex) {
      this.setTravelerSeat(alreadyAssigned, null);
      return;
    }
    if (alreadyAssigned >= 0) return;

    let targetIndex = this.assigningTravelerIndex;
    if (this.travelers[targetIndex]?.seatId !== null) targetIndex = this.firstUnassignedTraveler();
    if (targetIndex < 0) {
      this.error = 'Each traveler already has a seat. Choose a traveler to change their seat.';
      return;
    }
    this.setTravelerSeat(targetIndex, seatId);
    const next = this.firstUnassignedTraveler();
    if (next >= 0) this.assigningTravelerIndex = next;
  }

  isSelected(seatId: number): boolean {
    return this.travelers.some((traveler) => traveler.seatId === seatId);
  }

  isSeatOccupied(seat: SeatAvailability): boolean {
    return !seat.available;
  }

  assignedSeat(traveler: TravelerForm): string {
    return (
      this.seats.find((seat) => seat.seatId === traveler.seatId)?.seatNumber ?? 'Choose a seat'
    );
  }

  passengerName(passenger: {
    firstName: string;
    middleName?: string | null;
    lastName: string;
  }): string {
    return [passenger.firstName, passenger.middleName, passenger.lastName]
      .filter(Boolean)
      .join(' ');
  }

  get totalAmount(): number {
    return Number(this.selectedFlight?.baseFare ?? 0) * this.travelers.length;
  }

  get assignedSeatCount(): number {
    return this.travelers.filter((traveler) => traveler.seatId !== null).length;
  }

  get canConfirm(): boolean {
    if (
      !this.selectedFlight ||
      this.loading ||
      this.loadingDraft ||
      this.loadingSeats ||
      this.seatError ||
      this.saving
    ) {
      return false;
    }
    if (!this.selectedFlight.baseFare || this.selectedFlight.baseFare <= 0) return false;
    if (this.travelers.some((traveler) => traveler.seatId === null)) return false;
    if (this.completionMode) return this.travelers.length > 0 && this.travelers.every((traveler) => !!traveler.passengerId);
    return this.travelers.every((traveler) => this.isValidTraveler(traveler));
  }

  airportName(airport?: Flight['departureAirport']): string {
    return airport ? `${airport.city || airport.airportName} (${airport.airportCode})` : '—';
  }

  formatDuration(minutes?: number | null): string {
    if (minutes == null || minutes < 0) return '—';
    const hrs = Math.floor(minutes / 60);
    const mins = minutes % 60;
    return hrs ? `${hrs}h ${mins}m` : `${mins}m`;
  }

  submitBooking(): void {
    this.error = '';
    if (!this.selectedFlight) {
      this.error = 'Select a flight to continue.';
      return;
    }
    if (!this.selectedFlight.baseFare || this.selectedFlight.baseFare <= 0) {
      this.error = 'This flight does not have a valid stored fare yet.';
      return;
    }
    if (!this.completionMode && !this.travelers.every((traveler) => this.isValidTraveler(traveler))) {
      this.error = 'Complete each traveler’s name, date of birth, email and phone number.';
      return;
    }
    if (!this.travelers.length || (this.completionMode && this.travelers.some((traveler) => !traveler.passengerId))) {
      this.error = 'This draft has no valid associated passengers. Ask an administrator to review it.';
      return;
    }
    if (this.travelers.some((traveler) => traveler.seatId === null)) {
      this.error = 'Assign a different available seat to every traveler.';
      return;
    }
    if (this.loadingSeats || this.seatError) {
      this.error = this.seatError || 'Wait for seat availability to finish loading.';
      return;
    }

    const request: BookingRequest = {
      flightId: this.selectedFlight.flightId,
      passengers: this.travelers.map((traveler) => ({
        seatId: traveler.seatId!,
        firstName: traveler.firstName.trim(),
        middleName: traveler.middleName?.trim() || undefined,
        lastName: traveler.lastName.trim(),
        dateOfBirth: traveler.dateOfBirth,
        gender: traveler.gender || undefined,
        email: traveler.email.trim(),
        phoneNumber: traveler.phoneNumber.trim(),
        passportNumber: traveler.passportNumber?.trim() || undefined,
        passengerType: traveler.passengerType,
      })),
    };
    const request$ = this.completionMode
      ? this.bookingApi.completeDraft(this.completionBookingId!, {
          flightId: this.selectedFlight.flightId,
          passengers: this.travelers.map((traveler) => ({ passengerId: traveler.passengerId!, seatId: traveler.seatId! })),
        })
      : this.bookingApi.confirm(request);

    this.saving = true;
    updateViewWhenSettled(
      request$,
      this.changeDetector,
      () => (this.saving = false),
    ).subscribe({
      next: (confirmation) => {
        this.confirmation = confirmation;
        this.completed = true;
      },
      error: (err) => {
        this.error = this.apiError(
          err,
          'Booking could not be completed. Your request was rolled back.',
        );
      },
    });
  }

  printConfirmation(): void {
    window.print();
  }

  trackById(_: number, item: any): number {
    return Number(item.flightId ?? item.seatId);
  }

  private createTraveler(): TravelerForm {
    return {
      seatId: null,
      firstName: '',
      middleName: '',
      lastName: '',
      dateOfBirth: '',
      gender: '',
      email: '',
      phoneNumber: '',
      passportNumber: '',
      passengerType: 'Adult',
    };
  }

  private completionBookingId: number | null = null;

  private loadCompletionDraft(bookingId: number): void {
    this.completionBookingId = bookingId;
    this.loadingDraft = true;
    updateViewWhenSettled(
      this.bookingApi.mine(),
      this.changeDetector,
      () => (this.loadingDraft = false),
    ).subscribe({
      next: (bookings) => {
        const draft = bookings.find((item) => Number(item.bookingId) === bookingId);
        if (!draft) {
          this.error = 'This booking is not available in your account.';
          return;
        }
        if (draft.bookingStatus.toLowerCase() !== 'pending' || draft.flight || draft.passengers.some((passenger) => passenger.ticketId)) {
          this.error = 'This booking is no longer an incomplete draft. Refresh My Bookings to see its current status.';
          return;
        }
        if (!draft.passengers.length) {
          this.error = 'This draft has no passengers yet. Ask an administrator to add its passengers before completing it.';
          return;
        }
        this.completionPnr = draft.pnrCode;
        this.travelers = draft.passengers.map((passenger) => ({
          passengerId: passenger.passengerId,
          seatId: null,
          firstName: passenger.firstName,
          middleName: passenger.middleName ?? '',
          lastName: passenger.lastName,
          dateOfBirth: '',
          gender: '',
          email: '',
          phoneNumber: '',
          passportNumber: '',
          passengerType: passenger.passengerType as BookingTravelerInput['passengerType'],
        }));
      },
      error: (err) => {
        this.error = this.apiError(err, 'The draft booking could not be loaded.');
      },
    });
  }

  get completionBookingReference(): string {
    return this.completionPnr || 'Loading draft…';
  }

  private localDateValue(): string {
    const date = new Date();
    date.setDate(date.getDate() - 1);
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return `${date.getFullYear()}-${month}-${day}`;
  }

  private setTravelerSeat(index: number, seatId: number | null): void {
    this.travelers = this.travelers.map((traveler, itemIndex) =>
      itemIndex === index ? { ...traveler, seatId } : traveler,
    );
  }

  private firstUnassignedTraveler(): number {
    return this.travelers.findIndex((traveler) => traveler.seatId === null);
  }

  private isValidTraveler(traveler: TravelerForm): boolean {
    const emailValid = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(traveler.email.trim());
    const phoneValid = /^\+?[0-9][0-9 ()-]{6,19}$/.test(traveler.phoneNumber.trim());
    return !!(
      traveler.firstName.trim() &&
      traveler.lastName.trim() &&
      traveler.dateOfBirth &&
      traveler.dateOfBirth <= this.maxDate &&
      emailValid &&
      phoneValid
    );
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
