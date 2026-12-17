import { CommonModule } from '@angular/common';
import { TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { of, throwError } from 'rxjs';
import { AdminAnalyticsService, AdminAnalyticsSnapshot } from '../../services/admin-analytics.service';
import { AdminSqlService } from '../../services/admin-sql.service';
import { AdminComponent } from './admin.component';
import { SqlWorkspaceComponent } from './sql-workspace/sql-workspace.component';

describe('AdminComponent analytics dashboard', () => {
  const snapshot: AdminAnalyticsSnapshot = {
    overview: {
      totalFlights: 2, totalPassengers: 15, totalBookings: 10, confirmedBookings: 8,
      cancelledBookings: 2, totalTickets: 12, successfulPayments: 8, failedPayments: 1,
      pendingPayments: 1, grossRevenue: 42000, totalRefunds: 5000, netRevenue: 37000,
      totalBaggageRegistrations: 6, totalCheckedInPassengers: 4,
    },
    bookings: {
      daily: [{ label: '2026-12-12', count: 3 }], monthly: [{ label: '2026-12', count: 3 }],
      statuses: [{ label: 'CONFIRMED', count: 8 }],
      mostBookedFlights: [{ flightNumber: 'AI 501', route: 'BLR-BOM', bookings: 3, passengers: 4 }],
      passengersByFlight: [{ flightNumber: 'AI 501', route: 'BLR-BOM', bookings: 3, passengers: 4 }],
    },
    revenue: {
      grossSuccessfulPayments: 42000, totalRefunds: 5000, netRevenue: 37000,
      monthly: [{ month: '2026-12', gross: 42000, refunds: 5000, net: 37000 }],
      paymentMethods: [{ label: 'UPI', count: 5 }], paymentStatuses: [{ label: 'SUCCESS', count: 8 }],
    },
    flights: {
      totalFlights: 2, statuses: [{ label: 'SCHEDULED', count: 2 }],
      popularRoutes: [{ route: 'BLR-BOM', bookings: 3, passengers: 4 }],
      occupancy: [{ flightId: 1, flightNumber: 'AI 501', route: 'BLR-BOM', status: 'SCHEDULED', departure: '2026-12-20T09:00:00', passengers: 4, occupiedSeats: 4, availableSeats: 56, occupancyPercent: 6.7 }],
      aircraftUtilization: [{ registration: 'VT-ABC', model: 'A320', flightCount: 2, physicalSeats: 60 }],
      upcomingFlights: [{ flightId: 1, flightNumber: 'AI 501', route: 'BLR-BOM', departure: '2026-12-20T09:00:00', status: 'SCHEDULED' }],
    },
    passengers: { totalPassengers: 15, bookingTrends: [{ label: '2026-12-12', count: 4 }], passengersByFlight: [] },
    baggage: {
      totalRegistrations: 6, byType: [{ label: 'CABIN', count: 2 }, { label: 'CHECKED', count: 4 }],
      byStatus: [{ label: 'LOADED', count: 5 }, { label: 'LOST', count: 1 }], excessFees: 2500, lostBags: 1,
    },
  };

  let service: Record<string, ReturnType<typeof vi.fn>>;
  async function createDashboard() {
    await TestBed.configureTestingModule({
      imports: [CommonModule, FormsModule, RouterModule.forRoot([])],
      declarations: [AdminComponent, SqlWorkspaceComponent],
      providers: [
        { provide: AdminAnalyticsService, useValue: service },
        { provide: AdminSqlService, useValue: {
          options: vi.fn(() => of({ airports: [], passengers: [], flights: [], aircraftModels: [] })),
          execute: vi.fn(() => of({ columns: [], rows: [], rowCount: 0, durationMs: 0, truncated: false })),
        } },
      ],
    }).compileComponents();
    const fixture = TestBed.createComponent(AdminComponent);
    fixture.autoDetectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture;
  }

  beforeEach(() => {
    service = {
      overview: vi.fn(() => of(snapshot.overview)),
      bookings: vi.fn(() => of(snapshot.bookings)),
      revenue: vi.fn(() => of(snapshot.revenue)),
      flights: vi.fn(() => of(snapshot.flights)),
      passengers: vi.fn(() => of(snapshot.passengers)),
      baggage: vi.fn(() => of(snapshot.baggage)),
      downloadReport: vi.fn(() => of(new Blob(['booking_id,pnr\r\n']))),
    };
  });

  it('loads database statistics and renders the dashboard charts', async () => {
    const fixture = await createDashboard();
    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('15');
    expect(text).toContain('₹42,000');
    expect(text).toContain('₹37,000');
    expect(text).toContain('Daily bookings');
    expect(text).toContain('Popular routes');
    expect(text).toContain('CABIN');
    expect(service['overview']).toHaveBeenCalledWith({ period: 'last30days' });
    expect(fixture.componentInstance.loading).toBe(false);
  });

  it('sends date filter choices to all analytics requests', async () => {
    const fixture = await createDashboard();
    fixture.componentInstance.selectedPeriod = 'custom';
    fixture.componentInstance.customFrom = '2026-12-01';
    fixture.componentInstance.customTo = '2026-12-13';
    fixture.componentInstance.loadOverview();
    expect(service['overview']).toHaveBeenLastCalledWith({ period: 'custom', from: '2026-12-01', to: '2026-12-13' });
    expect(service['flights']).toHaveBeenLastCalledWith({ period: 'custom', from: '2026-12-01', to: '2026-12-13' });
  });

  it('stops loading and displays a useful error when analytics fail', async () => {
    service['overview'].mockReturnValue(throwError(() => ({ error: { message: 'Analytics unavailable.' } })));
    const fixture = await createDashboard();
    expect(fixture.componentInstance.loading).toBe(false);
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Analytics unavailable.');
  });

  it('starts downloading a CSV report with the selected filters', async () => {
    const createObjectURL = vi.fn(() => 'blob:admin-report');
    const revokeObjectURL = vi.fn();
    const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => undefined);
    const fixture = await createDashboard();
    const oldCreate = Object.getOwnPropertyDescriptor(URL, 'createObjectURL');
    const oldRevoke = Object.getOwnPropertyDescriptor(URL, 'revokeObjectURL');
    Object.defineProperty(URL, 'createObjectURL', { configurable: true, value: createObjectURL });
    Object.defineProperty(URL, 'revokeObjectURL', { configurable: true, value: revokeObjectURL });
    fixture.componentInstance.downloadReport('payments');
    expect(service['downloadReport']).toHaveBeenCalledWith('payments', { period: 'last30days' });
    expect(createObjectURL).toHaveBeenCalledOnce();
    expect(fixture.componentInstance.reportBusy).toBe('');
    click.mockRestore();
    if (oldCreate) Object.defineProperty(URL, 'createObjectURL', oldCreate);
    else Reflect.deleteProperty(URL, 'createObjectURL');
    if (oldRevoke) Object.defineProperty(URL, 'revokeObjectURL', oldRevoke);
    else Reflect.deleteProperty(URL, 'revokeObjectURL');
  });
});
