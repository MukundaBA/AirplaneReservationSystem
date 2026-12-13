import { CommonModule } from '@angular/common';
import { TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { Subject } from 'rxjs';
import { Airport } from '../../models/airport.model';
import { Flight } from '../../models/flight.model';
import { AirportService } from '../../services/airport.service';
import { FlightService } from '../../services/flight.service';
import { HomeComponent } from './home.component';

describe('HomeComponent async rendering', () => {
  it('renders airports and flight results when successful requests complete', async () => {
    const airportsResponse = new Subject<Airport[]>();
    const flightsResponse = new Subject<Flight[]>();

    await TestBed.configureTestingModule({
      imports: [CommonModule, FormsModule, RouterModule.forRoot([])],
      declarations: [HomeComponent],
      providers: [
        { provide: AirportService, useValue: { getAll: () => airportsResponse.asObservable() } },
        { provide: FlightService, useValue: { getAll: () => flightsResponse.asObservable() } },
      ],
    }).compileComponents();

    const fixture = TestBed.createComponent(HomeComponent);
    fixture.autoDetectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Loading airports...');

    const airports: Airport[] = [
      {
        airportId: 1,
        airportCode: 'BLR',
        airportName: 'Kempegowda International Airport',
        city: 'Bengaluru',
        state: 'Karnataka',
        country: 'India',
      },
      {
        airportId: 2,
        airportCode: 'BOM',
        airportName: 'Chhatrapati Shivaji Maharaj International Airport',
        city: 'Mumbai',
        state: 'Maharashtra',
        country: 'India',
      },
    ];
    airportsResponse.next(airports);
    airportsResponse.complete();
    await fixture.whenStable();

    const airportSelect = (fixture.nativeElement as HTMLElement).querySelector('#fromAirport');
    expect(airportSelect?.textContent).toContain('Bengaluru, Karnataka (BLR)');
    expect((fixture.nativeElement as HTMLElement).textContent).not.toContain(
      'Connecting to airport directory...',
    );

    const component = fixture.componentInstance;
    component.fromAirportId = 1;
    component.toAirportId = 2;
    component.departureDate = '2026-12-13';
    component.searchFlights();
    expect(component.loadingFlights).toBe(true);

    flightsResponse.next([
      {
        flightId: 21,
        flightNumber: 'AI 501',
        aircraft: { aircraftId: 1, aircraftModel: 'Airbus A320' },
        departureAirport: airports[0],
        arrivalAirport: airports[1],
        departureDatetime: '2026-12-13T08:00:00',
        arrivalDatetime: '2026-12-13T10:30:00',
        flightStatus: 'Scheduled',
      },
    ]);
    flightsResponse.complete();
    await fixture.whenStable();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('AI 501');
    expect((fixture.nativeElement as HTMLElement).textContent).not.toContain('Searching...');
  });
});
