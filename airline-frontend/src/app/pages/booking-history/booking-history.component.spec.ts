import { CommonModule } from '@angular/common';
import { TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { of } from 'rxjs';
import { BookingService } from '../../services/booking.service';
import { CheckInService, BoardingPass } from '../../services/check-in.service';
import { PaymentService } from '../../services/payment.service';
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

  it('marks owned incomplete drafts as action required and links to completion', async () => {
    const draft = {
      bookingId: 44, pnrCode: 'AVDRAFT44', bookingDate: '2026-12-17T10:00:00',
      bookingStatus: 'Pending', totalAmount: 0, flight: null,
      passengers: [{ passengerId: 19, firstName: 'Mira', middleName: null, lastName: 'Shah', passengerType: 'Adult',
        ticketId: null, ticketNumber: null, ticketStatus: null, seatNumber: null, fareAmount: null }],
    };
    await TestBed.configureTestingModule({
      imports: [CommonModule, FormsModule, RouterModule.forRoot([])],
      declarations: [BookingHistoryComponent],
      providers: [
        { provide: BookingService, useValue: { mine: () => of([draft]), lookup: () => of(draft), cancel: () => of(draft) } },
        { provide: CheckInService, useValue: { boardingPasses: () => of([]), booking: () => of(null) } },
        { provide: PaymentService, useValue: { byBooking: () => of([]) } },
      ],
    }).compileComponents();
    const fixture = TestBed.createComponent(BookingHistoryComponent);
    fixture.autoDetectChanges();
    await fixture.whenStable();
    const html = fixture.nativeElement as HTMLElement;
    expect(html.textContent).toContain('Action Required');
    expect(html.querySelector('.complete-booking-button')?.textContent).toContain('Complete Booking');
    expect(html.textContent).not.toContain('Continue to demo payment');
  });

  it('shows the account boarding pass and starts print for that pass', async () => {
    await TestBed.configureTestingModule({
      imports: [CommonModule, FormsModule, RouterModule.forRoot([])],
      declarations: [BookingHistoryComponent],
      providers: [
        { provide: BookingService, useValue: { mine: () => of([booking]), lookup: () => of(null), cancel: () => of(null) } },
        { provide: CheckInService, useValue: { boardingPasses: () => of([pass]), booking: () => of(null) } },
        { provide: PaymentService, useValue: { byBooking: () => of([]) } },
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

  it('renders the booking summary, flight, passenger, payment and check-in panels', async () => {
    const detailedBooking = {
      ...booking,
      passengers: [{ passengerId: 11, firstName: 'Asha', middleName: null, lastName: 'Rao', passengerType: 'Adult',
        ticketId: 42, ticketNumber: 'AV-TKT-1001', ticketStatus: 'Issued', seatNumber: '1A', fareAmount: 4250 }],
    };
    const payment = {
      paymentId: 4, bookingId: 7, pnrCode: 'AVDEMO12345', amount: 4250, method: 'UPI', status: 'SUCCESS',
      reference: 'AVPAY-DEMO-001', paymentDate: '2026-12-13T10:00:00', refundAmount: null,
      refundStatus: null, refundReference: null,
    };
    const checkInDetails = {
      bookingId: 7, pnr: 'AVDEMO12345', bookingStatus: 'Confirmed', flightId: 21, flightNumber: 'AI 501',
      departureAirport: 'BLR', departureCity: 'Bengaluru', arrivalAirport: 'BOM', arrivalCity: 'Mumbai',
      departureDatetime: pass.departureDatetime, paid: true, eligible: true, eligibilityMessage: 'Check-in is available.',
      passengers: [{ ticketId: 42, passengerName: 'Asha Rao', ticketNumber: pass.ticketNumber, seatNumber: '1A',
        eligible: true, checkedIn: true, boardingPass: pass }],
    };
    await TestBed.configureTestingModule({
      imports: [CommonModule, FormsModule, RouterModule.forRoot([])],
      declarations: [BookingHistoryComponent],
      providers: [
        { provide: BookingService, useValue: { mine: () => of([detailedBooking]), lookup: () => of(detailedBooking), cancel: () => of(detailedBooking) } },
        { provide: CheckInService, useValue: { boardingPasses: () => of([pass]), booking: () => of(checkInDetails) } },
        { provide: PaymentService, useValue: { byBooking: () => of([payment]) } },
      ],
    }).compileComponents();

    const fixture = TestBed.createComponent(BookingHistoryComponent);
    fixture.componentInstance.pnr = 'AVDEMO12345';
    fixture.autoDetectChanges();
    fixture.componentInstance.lookup();
    await fixture.whenStable();
    fixture.detectChanges();
    const html = fixture.nativeElement as HTMLElement;
    expect(html.textContent).toContain('Booking Summary');
    expect(html.textContent).toContain('Flight Details');
    expect(html.textContent).toContain('Passenger Details');
    expect(html.textContent).toContain('Payment Details');
    expect(html.textContent).toContain('AVPAY-DEMO-001');
    expect(html.textContent).toContain('Check-in Details');
    expect(html.textContent).toContain('Checked In');
    expect(html.textContent).toContain('View boarding pass');
  });
});
