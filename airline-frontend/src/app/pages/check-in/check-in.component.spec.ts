import { CommonModule } from '@angular/common';
import { TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { of, throwError } from 'rxjs';
import { CheckInService, BookingCheckIn, BoardingPass } from '../../services/check-in.service';
import { CheckInComponent } from './check-in.component';

describe('CheckInComponent', () => {
  const pass: BoardingPass = {
    boardingPassId: 3, boardingPassNumber: 'AVBP-DEMO-3001', pnr: 'AVDEMO12345',
    ticketNumber: 'AV-TKT-1001', passengerName: 'Asha Rao', flightNumber: 'AI 501',
    departureAirport: 'BLR', departureCity: 'Bengaluru', arrivalAirport: 'BOM', arrivalCity: 'Mumbai',
    departureDatetime: '2027-01-15T08:00:00', seatNumber: '1A', terminal: 'Terminal 2',
    boardingGate: 'Gate 1', checkInStatus: 'Completed', issuedAt: '2027-01-14T09:00:00',
  };
  const booking: BookingCheckIn = {
    bookingId: 7, pnr: 'AVDEMO12345', bookingStatus: 'Confirmed', flightId: 21,
    flightNumber: 'AI 501', departureAirport: 'BLR', departureCity: 'Bengaluru',
    arrivalAirport: 'BOM', arrivalCity: 'Mumbai', departureDatetime: '2027-01-15T08:00:00',
    paid: true, eligible: true, eligibilityMessage: 'Check-in is available.',
    passengers: [{ ticketId: 42, passengerName: 'Asha Rao', ticketNumber: 'AV-TKT-1001', seatNumber: '1A', checkedIn: false, boardingPass: null }],
  };
  let mine: ReturnType<typeof vi.fn>;
  let checkIn: ReturnType<typeof vi.fn>;

  async function createPage() {
    await TestBed.configureTestingModule({
      imports: [CommonModule, FormsModule, RouterModule.forRoot([])],
      declarations: [CheckInComponent],
      providers: [{ provide: CheckInService, useValue: {
        mine, checkIn, boardingPasses: vi.fn(() => of([])),
      } }],
    }).compileComponents();
    const fixture = TestBed.createComponent(CheckInComponent);
    fixture.autoDetectChanges();
    await fixture.whenStable();
    return fixture;
  }

  beforeEach(() => {
    mine = vi.fn(() => of([booking]));
    checkIn = vi.fn(() => of([pass]));
  });

  it('loads the authenticated customer booking list and shows eligibility', async () => {
    const fixture = await createPage();
    const html = fixture.nativeElement as HTMLElement;
    expect(mine).toHaveBeenCalledOnce();
    expect(html.textContent).toContain('AVDEMO12345');
    expect(html.textContent).toContain('Check-in is available.');
    expect(html.textContent).toContain('Select booking');
  });

  it('submits selected passenger and renders the returned boarding pass', async () => {
    const updated = { ...booking, passengers: [{ ...booking.passengers[0], checkedIn: true, boardingPass: pass }] };
    mine.mockReturnValueOnce(of([booking])).mockReturnValue(of([updated]));
    const fixture = await createPage();
    const html = fixture.nativeElement as HTMLElement;
    (html.querySelector('.booking-choice button') as HTMLButtonElement).click();
    fixture.detectChanges();
    (html.querySelector('.checkin-button') as HTMLButtonElement).click();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(checkIn).toHaveBeenCalledWith(7, [42]);
    expect(fixture.componentInstance.saving).toBe(false);
    expect(html.textContent).toContain('Check-in complete');
    expect(html.textContent).toContain('AVBP-DEMO-3001');
  });

  it('shows the saved boarding pass and invokes the print workflow', async () => {
    const checkedIn = { ...booking, passengers: [{ ...booking.passengers[0], checkedIn: true, boardingPass: pass }] };
    mine.mockReturnValue(of([checkedIn]));
    const print = vi.spyOn(window, 'print').mockImplementation(() => undefined);
    const fixture = await createPage();
    const html = fixture.nativeElement as HTMLElement;
    (html.querySelector('.booking-choice button') as HTMLButtonElement).click();
    fixture.detectChanges();
    expect(html.textContent).toContain('AVBP-DEMO-3001');
    fixture.componentInstance.printPass(pass);
    await fixture.whenStable();
    expect(print).toHaveBeenCalledOnce();
    print.mockRestore();
  });

  it('stops loading and reports an API failure', async () => {
    mine.mockReturnValue(throwError(() => ({ status: 503, error: { message: 'Check-in service offline.' } })));
    const fixture = await createPage();
    expect(fixture.componentInstance.loading).toBe(false);
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Check-in service offline.');
  });

  it('resets the submission state and reports a failed check-in attempt', async () => {
    checkIn.mockReturnValue(throwError(() => ({ status: 409, error: { message: 'Already checked in.' } })));
    const fixture = await createPage();
    const html = fixture.nativeElement as HTMLElement;
    (html.querySelector('.booking-choice button') as HTMLButtonElement).click();
    fixture.detectChanges();
    (html.querySelector('.checkin-button') as HTMLButtonElement).click();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.componentInstance.saving).toBe(false);
    expect(html.textContent).toContain('Already checked in.');
  });
});
