import { CommonModule } from '@angular/common';
import { TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { of } from 'rxjs';
import { BaggageRecord, BaggageService } from '../../services/baggage.service';
import { AdminBaggageComponent } from './admin-baggage.component';

describe('AdminBaggageComponent', () => {
  const row: BaggageRecord = {
    baggageId: 12, baggageTag: 'AVBG-OPS-12', bookingId: 7, pnr: 'AVBG12345', bookingStatus: 'Confirmed',
    ticketId: 42, ticketNumber: 'AV-TKT-1001', passengerId: 15, passengerName: 'Asha Rao', flightNumber: 'AI 501',
    departureAirport: 'BLR', arrivalAirport: 'BOM', departureDatetime: '2027-01-15T08:00:00', baggageType: 'Checked',
    totalWeight: 18, allowedWeight: 15, registeredWeight: 18, excessWeight: 3, feePerKg: 500, excessFeeAmount: 1500,
    baggageStatus: 'REGISTERED', registeredAt: '2027-01-14T09:00:00',
    history: [{ historyId: 1, status: 'REGISTERED', updatedAt: '2027-01-14T09:00:00', note: 'Bag created', updatedByName: 'Asha', updatedByRole: 'CUSTOMER' }],
  };
  let api: Record<string, ReturnType<typeof vi.fn>>;

  it('shows baggage summary and history, then saves an allowed status transition', async () => {
    api = {
      adminSearch: vi.fn(() => of([row])),
      summary: vi.fn(() => of({ totalBaggage: 1, lostBaggage: 0, deliveredBaggage: 0, registeredWeightKg: 18, excessFeeTotal: 1500 })),
      updateStatus: vi.fn(() => of({ ...row, baggageStatus: 'CHECKED_IN', history: [...row.history, { ...row.history[0], historyId: 2, status: 'CHECKED_IN', note: 'Accepted' }] })),
    };
    await TestBed.configureTestingModule({
      imports: [CommonModule, FormsModule, RouterModule.forRoot([])],
      declarations: [AdminBaggageComponent],
      providers: [{ provide: BaggageService, useValue: api }],
    }).compileComponents();
    const fixture = TestBed.createComponent(AdminBaggageComponent);
    fixture.autoDetectChanges();
    await fixture.whenStable();
    const html = fixture.nativeElement as HTMLElement;
    expect(html.textContent).toContain('AVBG-OPS-12');
    expect(html.textContent).toContain('₹1,500.00');
    (html.querySelector('.history-button') as HTMLButtonElement).click();
    fixture.detectChanges();
    expect(html.textContent).toContain('Bag created');
    fixture.componentInstance.saveStatus(row);
    await fixture.whenStable();
    expect(api['updateStatus']).toHaveBeenCalledWith(12, 'CHECKED_IN', '');
    expect(fixture.componentInstance.records[0].baggageStatus).toBe('CHECKED_IN');
  });
});
