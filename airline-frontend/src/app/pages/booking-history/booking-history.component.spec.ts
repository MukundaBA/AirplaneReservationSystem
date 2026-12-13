import { CommonModule } from '@angular/common';
import { TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { of } from 'rxjs';
import { BookingService } from '../../services/booking.service';
import { CheckInService, BoardingPass } from '../../services/check-in.service';
import { BookingHistoryComponent } from './booking-history.component';

describe('BookingHistoryComponent boarding passes', () => {
  const pass: BoardingPass = {
    boardingPassId: 3, boardingPassNumber: 'AVBP-DEMO-3001', pnr: 'AVDEMO12345',
    ticketNumber: 'AV-TKT-1001', passengerName: 'Asha Rao', flightNumber: 'AI 501',
    departureAirport: 'BLR', departureCity: 'Bengaluru', arrivalAirport: 'BOM', arrivalCity: 'Mumbai',
    departureDatetime: '2027-01-15T08:00:00', seatNumber: '1A', terminal: 'Terminal 2',
    boardingGate: 'Gate 1', checkInStatus: 'Completed', issuedAt: '2027-01-14T09:00:00',
  };
  const booking = {
    bookingId: 7, pnrCode: 'AVDEMO12345', bookingDate: '2026-12-13T12:00:00',
    bookingStatus: 'Confirmed', totalAmount: 4250,
    flight: { flightId: 21, flightNumber: 'AI 501', departureAirportCode: 'BLR', departureCity: 'Bengaluru',
      arrivalAirportCode: 'BOM', arrivalCity: 'Mumbai', departureDatetime: pass.departureDatetime,
      arrivalDatetime: '2027-01-15T10:30:00', baseFare: 4250 },
    passengers: [],
  };

  it('shows the account boarding pass and starts print for that pass', async () => {
    await TestBed.configureTestingModule({
      imports: [CommonModule, FormsModule, RouterModule.forRoot([])],
      declarations: [BookingHistoryComponent],
      providers: [
        { provide: BookingService, useValue: { mine: () => of([booking]), lookup: () => of(null), cancel: () => of(null) } },
        { provide: CheckInService, useValue: { boardingPasses: () => of([pass]) } },
      ],
    }).compileComponents();

    const print = vi.spyOn(window, 'print').mockImplementation(() => undefined);
    const fixture = TestBed.createComponent(BookingHistoryComponent);
    fixture.autoDetectChanges();
    await fixture.whenStable();
    const html = fixture.nativeElement as HTMLElement;
    expect(html.textContent).toContain('AVBP-DEMO-3001');
    expect(html.textContent).toContain('Gate 1');
    (html.querySelector('.pass-print') as HTMLButtonElement).click();
    await fixture.whenStable();
    expect(print).toHaveBeenCalledOnce();
    print.mockRestore();
  });
});
