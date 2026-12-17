import { CommonModule } from '@angular/common';
import { TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterModule } from '@angular/router';
import { Observable, Subject, of, throwError } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { PaymentService } from '../../services/payment.service';
import { PaymentComponent } from './payment.component';

describe('PaymentComponent', () => {
  const booking = {
    bookingId: 16,
    pnrCode: 'AVGVLJHAYLF',
    bookingStatus: 'Confirmed',
    totalAmount: 4250,
    flight: { flightNumber: 'AI 501', departureAirportCode: 'BLR', arrivalAirportCode: 'BOM' },
    passengers: [{ ticketId: 42 }],
  };
  let getPath: ReturnType<typeof vi.fn>;
  let initiate: ReturnType<typeof vi.fn>;
  let byBooking: ReturnType<typeof vi.fn>;
  let routePnr: string | null;

  async function createPage() {
    await TestBed.configureTestingModule({
      imports: [CommonModule, FormsModule, RouterModule.forRoot([])],
      declarations: [PaymentComponent],
      providers: [
        {
          provide: ActivatedRoute,
          useFactory: () => ({ snapshot: { queryParamMap: { get: () => routePnr } } }),
        },
        { provide: ApiService, useValue: { getPath } },
        {
          provide: PaymentService,
          useValue: {
            initiate,
            byBooking,
            byPnr: vi.fn(),
            history: vi.fn(),
            mine: vi.fn(() => of([])),
          },
        },
      ],
    }).compileComponents();
    const fixture = TestBed.createComponent(PaymentComponent);
    fixture.autoDetectChanges();
    await fixture.whenStable();
    return fixture;
  }

  beforeEach(() => {
    routePnr = null;
    getPath = vi.fn(() => of(booking));
    initiate = vi.fn(() => of({ status: 'SUCCESS' }));
    byBooking = vi.fn(() => of([]));
  });

  it('renders an empty PNR lookup form immediately without a query parameter', async () => {
    const fixture = await createPage();
    const element = fixture.nativeElement as HTMLElement;
    expect(element.querySelector('#booking-pnr')).not.toBeNull();
    expect(element.textContent).toContain('Find booking');
    expect((element.querySelector('#booking-pnr') as HTMLInputElement).value).toBe('');
    expect(getPath).not.toHaveBeenCalled();
  });

  it('fills the URL PNR, looks up the booking, and loads its payment attempts', async () => {
    routePnr = 'AVGVLJHAYLF';
    const fixture = await createPage();
    expect(
      (fixture.nativeElement as HTMLElement).querySelector('#booking-pnr') &&
        (fixture.nativeElement as HTMLElement).querySelector<HTMLInputElement>('#booking-pnr')!
          .value,
    ).toBe(routePnr);
    expect(getPath).toHaveBeenCalledWith('bookings/lookup?pnr=AVGVLJHAYLF');
    expect(byBooking).toHaveBeenCalledWith(16);
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('₹4,250.00');
  });

  it('does not show payment controls for an incomplete Pending draft', async () => {
    routePnr = 'AVDRAFT123';
    getPath.mockReturnValue(of({
      ...booking,
      pnrCode: 'AVDRAFT123',
      bookingStatus: 'Pending',
      totalAmount: 0,
      flight: null,
      passengers: [{ ticketId: null }],
    }));
    const fixture = await createPage();
    const html = fixture.nativeElement as HTMLElement;
    expect(fixture.componentInstance.bookingCanBePaid).toBe(false);
    expect(html.textContent).toContain('Complete this booking and receive its tickets before making a payment.');
    expect(html.querySelector('.payment-controls')).toBeNull();
    fixture.componentInstance.confirmed = true;
    fixture.componentInstance.pay('SUCCESS');
    expect(initiate).not.toHaveBeenCalled();
  });

  it('keeps the lookup form visible and reports a missing PNR booking', async () => {
    routePnr = 'INVALID';
    getPath.mockReturnValue(
      throwError(() => ({
        status: 404,
        error: { message: 'No booking was found for that reference.' },
      })),
    );
    const fixture = await createPage();
    const element = fixture.nativeElement as HTMLElement;
    expect(element.querySelector('#booking-pnr')).not.toBeNull();
    expect(element.textContent).toContain('No booking was found for that reference.');
    expect(fixture.componentInstance.lookupLoading).toBe(false);
  });

  it('transitions a successful payment response to the receipt and clears processing', async () => {
    const response = new Subject<any>();
    getPath.mockReturnValue(of(booking));
    initiate.mockReturnValue(response as Observable<any>);
    routePnr = booking.pnrCode;
    const fixture = await createPage();
    const component = fixture.componentInstance;
    component.confirmed = true;
    component.pay('SUCCESS');
    expect(component.paying).toBe(true);
    response.next({
      status: 'SUCCESS',
      reference: 'AVPAY-1',
      pnrCode: booking.pnrCode,
      amount: 4250,
      method: 'UPI',
      paymentDate: '2026-12-13T10:00:00',
    });
    response.complete();
    await fixture.whenStable();
    expect(component.paying).toBe(false);
    expect(component.receipt?.reference).toBe('AVPAY-1');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Payment successful');
  });

  it('shows a failed simulated payment and permits another confirmed attempt', async () => {
    initiate.mockReturnValue(of({ status: 'FAILED', reference: 'AVPAY-FAIL' }));
    routePnr = booking.pnrCode;
    const fixture = await createPage();
    const component = fixture.componentInstance;
    component.confirmed = true;
    component.pay('FAILED');
    await fixture.whenStable();
    expect(component.paying).toBe(false);
    expect(component.paymentError).toContain('demo payment failed');
    expect(component.receipt?.reference).toBe('AVPAY-FAIL');
    expect(component.confirmed).toBe(false);
  });

  it('resets processing and shows a useful message after an HTTP error', async () => {
    initiate.mockReturnValue(throwError(() => ({ status: 0 })));
    routePnr = booking.pnrCode;
    const fixture = await createPage();
    const component = fixture.componentInstance;
    component.confirmed = true;
    component.pay('SUCCESS');
    await fixture.whenStable();
    expect(component.paying).toBe(false);
    expect(component.paymentError).toContain('Cannot reach the payment service');
    expect(component.receipt).toBeNull();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain(
      'Cannot reach the payment service',
    );
  });
});
