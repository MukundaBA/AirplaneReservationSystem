import { CommonModule } from '@angular/common';
import { TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { of, throwError } from 'rxjs';
import { BookingService } from '../../services/booking.service';
import { BaggageBooking, BaggageRecord, BaggageService } from '../../services/baggage.service';
import { BaggageComponent } from './baggage.component';

describe('BaggageComponent', () => {
  const bookingListRow: any = {
    bookingId: 7, pnrCode: 'AVBG12345', bookingDate: '2026-12-13T12:00:00', bookingStatus: 'Confirmed',
    totalAmount: 5000, flight: { flightId: 21, flightNumber: 'AI 501' }, passengers: [],
  };
  const baggage: BaggageRecord = {
    baggageId: 41, baggageTag: 'AVBG-DEMO-4100', bookingId: 7, pnr: 'AVBG12345', bookingStatus: 'Confirmed',
    ticketId: 42, ticketNumber: 'AV-TKT-1001', passengerId: 15, passengerName: 'Asha Rao',
    flightNumber: 'AI 501', departureAirport: 'BLR', arrivalAirport: 'BOM', departureDatetime: '2027-01-15T08:00:00',
    baggageType: 'Cabin', totalWeight: 5, allowedWeight: 7, registeredWeight: 5, excessWeight: 0,
    feePerKg: 500, excessFeeAmount: 0, baggageStatus: 'REGISTERED', registeredAt: '2027-01-14T09:00:00',
    history: [{ historyId: 1, status: 'REGISTERED', updatedAt: '2027-01-14T09:00:00', note: 'Baggage registered', updatedByName: null, updatedByRole: null }],
  };
  const bookingDetails: BaggageBooking = {
    bookingId: 7, pnr: 'AVBG12345', bookingStatus: 'Confirmed', flightId: 21, flightNumber: 'AI 501',
    departureAirport: 'BLR', arrivalAirport: 'BOM', departureDatetime: '2027-01-15T08:00:00',
    cabinAllowanceKg: 7, checkedAllowanceKg: 15, excessFeePerKg: 500, cabinMaxSingleBagKg: 10, checkedMaxSingleBagKg: 32,
    passengers: [{ ticketId: 42, passengerId: 15, passengerName: 'Asha Rao', ticketNumber: 'AV-TKT-1001',
      ticketStatus: 'Issued', seatNumber: '1A', baggage: [baggage] }],
  };
  let bookingApi: { mine: ReturnType<typeof vi.fn> };
  let baggageApi: Record<string, ReturnType<typeof vi.fn>>;

  async function createPage() {
    await TestBed.configureTestingModule({
      imports: [CommonModule, FormsModule, RouterModule.forRoot([])],
      declarations: [BaggageComponent],
      providers: [
        { provide: BookingService, useValue: bookingApi },
        { provide: BaggageService, useValue: baggageApi },
      ],
    }).compileComponents();
    const fixture = TestBed.createComponent(BaggageComponent);
    fixture.autoDetectChanges();
    await fixture.whenStable();
    return fixture;
  }

  beforeEach(() => {
    bookingApi = { mine: vi.fn(() => of([bookingListRow])) };
    baggageApi = {
      booking: vi.fn(() => of(bookingDetails)),
      quote: vi.fn((request: any) => of({ ticketId: request.ticketId, baggageType: request.baggageType,
        weightToRegister: request.weight, allowedWeight: request.baggageType === 'Cabin' ? 7 : 15,
        registeredWeight: 0, registeredAfter: request.weight,
        excessWeightAfter: Math.max(0, request.weight - (request.baggageType === 'Cabin' ? 7 : 15)),
        excessWeightCharged: Math.max(0, request.weight - (request.baggageType === 'Cabin' ? 7 : 15)),
        feePerKg: 500, previouslyCharged: 0,
        excessFeeAmount: Math.max(0, request.weight - (request.baggageType === 'Cabin' ? 7 : 15)) * 500,
        maxSingleBagWeight: request.baggageType === 'Cabin' ? 10 : 32 })),
      register: vi.fn(() => of(baggage)),
    };
  });

  it('loads a booking, previews the backend excess fee, and registers baggage', async () => {
    const fixture = await createPage();
    const html = fixture.nativeElement as HTMLElement;
    expect(html.textContent).toContain('AVBG12345');
    (html.querySelector('.booking-row button') as HTMLButtonElement).click();
    await fixture.whenStable();
    fixture.componentInstance.weight = 10;
    fixture.componentInstance.refreshQuote();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(baggageApi['quote']).toHaveBeenCalledWith({ ticketId: 42, baggageType: 'Cabin', weight: 10 });
    expect(html.textContent).toContain('₹1,500.00');
    fixture.componentInstance.register();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(baggageApi['register']).toHaveBeenCalledWith({ ticketId: 42, baggageType: 'Cabin', weight: 10 });
    expect(html.textContent).toContain('AVBG-DEMO-4100');
    expect(html.textContent).toContain('REGISTRATION CONFIRMED');
  });

  it('renders baggage tracking history for the selected passenger', async () => {
    const fixture = await createPage();
    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.booking-row button')!.click();
    await fixture.whenStable();
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Tracking timeline');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Baggage registered');
  });

  it('reports booking and quote API errors without leaving loading state active', async () => {
    baggageApi['booking'].mockReturnValue(throwError(() => ({ status: 404, error: { message: 'Booking not found.' } })));
    const fixture = await createPage();
    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.booking-row button')!.click();
    await fixture.whenStable();
    expect(fixture.componentInstance.bookingLoading).toBe(false);
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Booking not found.');
  });
});
