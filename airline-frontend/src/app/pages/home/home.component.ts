import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { updateViewWhenSettled } from '../../shared/async-view';
import { Airport } from '../../models/airport.model';
import { Flight } from '../../models/flight.model';
import { AirportService } from '../../services/airport.service';
import { FlightService } from '../../services/flight.service';

@Component({
  selector: 'app-home',
  standalone: false,
  templateUrl: './home.component.html',
  styleUrl: './home.component.css',
})
export class HomeComponent implements OnInit {
  private readonly airportService = inject(AirportService);
  private readonly flightService = inject(FlightService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  airports: Airport[] = [];
  fromAirportId: number | null = null;
  toAirportId: number | null = null;
  departureDate = this.getLocalDateValue();

  loadingAirports = false;
  loadingFlights = false;
  airportError = '';
  searchError = '';
  results: Flight[] | null = null;
  searchSubmitted = false;

  ngOnInit(): void {
    this.loadAirports();
  }

  loadAirports(): void {
    this.loadingAirports = true;
    this.airportError = '';

    updateViewWhenSettled(
      this.airportService.getAll(),
      this.changeDetector,
      () => (this.loadingAirports = false),
    ).subscribe({
      next: (airports) => {
        this.airports = [...(airports ?? [])].sort((a, b) =>
          (a.city ?? '').localeCompare(b.city ?? ''),
        );
      },
      error: (err) => {
        this.airportError =
          err instanceof Error
            ? err.message
            : 'Airports could not be loaded. Check that the backend is running on port 8081.';
      },
    });
  }

  swapAirports(): void {
    const previousFrom = this.fromAirportId;
    this.fromAirportId = this.toAirportId;
    this.toAirportId = previousFrom;
  }

  searchFlights(): void {
    this.searchSubmitted = true;
    this.searchError = '';
    this.results = null;

    if (this.fromAirportId === null || this.toAirportId === null || !this.departureDate) {
      this.searchError = 'Choose a departure airport, destination and travel date.';
      return;
    }

    if (this.fromAirportId === this.toAirportId) {
      this.searchError = 'Departure and destination airports must be different.';
      return;
    }

    this.loadingFlights = true;
    updateViewWhenSettled(
      this.flightService.getAll(),
      this.changeDetector,
      () => (this.loadingFlights = false),
    ).subscribe({
      next: (flights) => {
        this.results = (flights ?? []).filter((flight) => {
          const correctRoute =
            Number(flight.departureAirport?.airportId) === this.fromAirportId &&
            Number(flight.arrivalAirport?.airportId) === this.toAirportId;
          const correctDate = (flight.departureDatetime ?? '').slice(0, 10) === this.departureDate;
          const notCancelled = !(flight.flightStatus ?? '').toLowerCase().includes('cancel');
          return correctRoute && correctDate && notCancelled;
        });
      },
      error: (err) => {
        this.searchError =
          err instanceof Error
            ? err.message
            : 'Flights could not be loaded. Check the backend connection and try again.';
        this.results = null;
      },
    });
  }

  airportLabel(airport: Airport): string {
    const location = [airport.city, airport.state].filter(Boolean).join(', ');
    return `${location || airport.airportName} (${airport.airportCode})`;
  }

  formatDuration(minutes?: number | null): string {
    if (minutes === null || minutes === undefined || minutes < 0) return 'Duration unavailable';
    const hours = Math.floor(minutes / 60);
    const remainingMinutes = minutes % 60;
    return hours > 0 ? `${hours}h ${remainingMinutes}m` : `${remainingMinutes}m`;
  }

  trackFlight(_: number, flight: Flight): number {
    return flight.flightId;
  }

  private getLocalDateValue(): string {
    const now = new Date();
    const year = now.getFullYear();
    const month = String(now.getMonth() + 1).padStart(2, '0');
    const day = String(now.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }
}
