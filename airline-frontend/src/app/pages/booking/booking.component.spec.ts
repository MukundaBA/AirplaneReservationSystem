import { CommonModule } from '@angular/common';
import { TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterModule } from '@angular/router';
import { of } from 'rxjs';
import { BookingDetails, BookingRequest } from '../../models/entities.model';
import { Flight } from '../../models/flight.model';
import { BookingService } from '../../services/booking.service';
import { FlightService } from '../../services/flight.service';
import { BookingComponent } from './booking.component';

describe('BookingComponent', () => {
  it('loads flight seat status and submits traveler details in one request', async () => {
    const flight: Flight = {
      flightId: 21,
      flightNumber: 'AI 501',
      aircraft: { aircraftId: 1, aircraftModel: 'Airbus A320' },
      departureAirport: {
        airportId: 1,
        airportCode: 'BLR',
        airportName: 'Kempegowda International Airport',
        city: 'Bengaluru',
        country: 'India',
      },
      arrivalAirport: {
        airportId: 2,
        airportCode: 'BOM',
        airportName: 'Chhatrapati Shivaji Maharaj International Airport',
        city: 'Mumbai',
        country: 'India',
      },
      departureDatetime: '2027-01-15T08:00:00',
      arrivalDatetime: '2027-01-15T10:30:00',
      flightStatus: 'Scheduled',
      baseFare: 4250,
      flightDurationMinutes: 150,
    };
    const response: BookingDetails = {
      bookingId: 7,
      pnrCode: 'AVDEMO12345',
      bookingDate: '2026-12-13T12:00:00',
      bookingStatus: 'Confirmed',
      totalAmount: 4250,
      flight: {
        flightId: 21,
        flightNumber: 'AI 501',
        departureAirportCode: 'BLR',
        departureCity: 'Bengaluru',
        arrivalAirportCode: 'BOM',
        arrivalCity: 'Mumbai',
        departureDatetime: flight.departureDatetime,
        arrivalDatetime: flight.arrivalDatetime,
        baseFare: 4250,
      },
      passengers: [
        {
          passengerId: 15,
          firstName: 'Asha',
          lastName: 'Rao',
          passengerType: 'Adult',
          ticketId: 42,
          ticketNumber: 'AV-AVDEMO12345-Q2X9',
          ticketStatus: 'Issued',
          seatNumber: '1A',
          fareAmount: 4250,
        },
      ],
    };
    const confirm = vi.fn((_: BookingRequest) => of(response));
    const getSeatAvailability = vi.fn(() =>
      of([
        {
          seatId: 31,
          aircraftId: 1,
          aircraft: { aircraftId: 1 },
          seatNumber: '1A',
          seatClass: 'Economy',
          seatType: 'Window',
          available: true,
        },
        {
          seatId: 32,
          aircraftId: 1,
          aircraft: { aircraftId: 1 },
          seatNumber: '1B',
          seatClass: 'Economy',
          seatType: 'Aisle',
          available: false,
        },
      ]),
    );

    await TestBed.configureTestingModule({
      imports: [CommonModule, FormsModule, RouterModule.forRoot([])],
      declarations: [BookingComponent],
      providers: [
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: { queryParamMap: { get: () => null } },
            queryParamMap: of({ get: () => null }),
          },
        },
        { provide: FlightService, useValue: { getAll: () => of([flight]), getSeatAvailability } },
        { provide: BookingService, useValue: { confirm } },
      ],
    }).compileComponents();

    const fixture = TestBed.createComponent(BookingComponent);
    fixture.autoDetectChanges();
    await fixture.whenStable();
    const component = fixture.componentInstance;
    component.chooseFlight(flight.flightId);
    expect(component.seats).toHaveLength(2);
    expect(component.isSeatOccupied(component.seats[1])).toBe(true);

    component.travelers[0] = {
      seatId: null,
      firstName: 'Asha',
      middleName: '',
      lastName: 'Rao',
      dateOfBirth: '1994-05-20',
      gender: 'Female',
      email: 'asha.rao@example.in',
      phoneNumber: '+91 98765 43210',
      passportNumber: '',
      passengerType: 'Adult',
    };
    component.toggleSeat(32);
    expect(component.travelers[0].seatId).toBeNull();
    component.toggleSeat(31);
    expect(component.canConfirm).toBe(true);

    component.submitBooking();
    await fixture.whenStable();

    expect(confirm).toHaveBeenCalledOnce();
    const payload = confirm.mock.calls[0][0];
    expect(payload).toEqual({
      flightId: 21,
      passengers: [
        expect.objectContaining({
          seatId: 31,
          firstName: 'Asha',
          email: 'asha.rao@example.in',
          passengerType: 'Adult',
        }),
      ],
    });
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('AVDEMO12345');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('₹4,250.00');
  });
});
