import { CommonModule } from '@angular/common';
import { TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterModule, convertToParamMap } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { ResourcePageComponent } from './resource-page.component';

describe('ResourcePageComponent async rendering and deletion safety', () => {
  async function renderResource(
    resource: string,
    records: any[],
    overrides: Partial<{ remove: (key: string, id: number | string) => Observable<string> }> = {},
  ) {
    const apiRecords: Record<string, any[]> = {
      bookings: [],
      passengers: [],
      flights: [],
      seats: [],
      [resource]: records,
    };
    const api = {
      list: vi.fn((key: string) => of(apiRecords[key] ?? [])),
      remove: vi.fn(() => of('Record deleted successfully')),
      removeComposite: vi.fn(() => of('Record deleted successfully')),
      ...overrides,
    };
    await TestBed.configureTestingModule({
      imports: [CommonModule, FormsModule, RouterModule.forRoot([])],
      declarations: [ResourcePageComponent],
      providers: [
        { provide: ActivatedRoute, useValue: { paramMap: of(convertToParamMap({ resource })) } },
        {
          provide: ApiService,
          useValue: api,
        },
      ],
    }).compileComponents();

    const fixture = TestBed.createComponent(ResourcePageComponent);
    fixture.autoDetectChanges();
    await fixture.whenStable();
    return { fixture, api };
  }

  it('renders passenger list rows from the API response', async () => {
    const { fixture } = await renderResource('passengers', [
      {
        passengerId: 9,
        firstName: 'Asha',
        lastName: 'Rao',
        dateOfBirth: '1995-04-12',
        gender: 'Female',
        phoneNumbers: ['+91 98765 43210'],
        emailAddresses: ['asha.rao@example.in'],
      },
    ]);

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('Asha');
    expect(text).toContain('asha.rao@example.in');
    expect(text).not.toContain('Loading records from the API');
  });

  it('renders airport list rows from the API response', async () => {
    const { fixture } = await renderResource('airports', [
      {
        airportId: 1,
        airportCode: 'BLR',
        airportName: 'Kempegowda International Airport',
        city: 'Bengaluru',
        state: 'Karnataka',
        country: 'India',
      },
    ]);

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('BLR');
    expect(text).toContain('Bengaluru');
    expect(text).not.toContain('Loading records from the API');
  });

  it('renders booking list rows from the API response', async () => {
    const { fixture: bookingFixture } = await renderResource('bookings', [
      {
        bookingId: 2,
        pnrCode: 'DEMO01',
        bookingDate: '2026-12-01T10:00:00',
        bookingStatus: 'Confirmed',
        totalAmount: 8900,
      },
    ]);
    expect((bookingFixture.nativeElement as HTMLElement).textContent).toContain('DEMO01');
    expect((bookingFixture.nativeElement as HTMLElement).textContent).not.toContain(
      'Loading records from the API',
    );
  });

  it('renders ticket list rows from the API response', async () => {
    const { fixture: ticketFixture } = await renderResource('tickets', [
      {
        ticketId: 3,
        booking: { bookingId: 2, pnrCode: 'DEMO01' },
        passenger: { passengerId: 9, firstName: 'Asha', lastName: 'Rao' },
        flight: { flightId: 21, flightNumber: 'AI 501' },
        seat: { seatId: 12, seatNumber: '12A' },
        ticketNumber: 'AV-DEMO01-1',
        issueDate: '2026-12-01T10:01:00',
        ticketStatus: 'Issued',
        fareAmount: 8900,
      },
    ]);
    const text = (ticketFixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('AV-DEMO01-1');
    expect(text).toContain('AI 501');
    expect(text).not.toContain('Loading records from the API');
  });

  it('asks for confirmation with the selected record label before deleting', async () => {
    const { fixture, api } = await renderResource('airports', [
      { airportId: 7, airportCode: 'BLR', airportName: 'Kempegowda International Airport' },
    ]);
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(true);

    fixture.componentInstance.remove({ airportId: 7, airportCode: 'BLR' });
    fixture.detectChanges();
    await fixture.whenStable();

    expect(confirm).toHaveBeenCalledWith(expect.stringContaining('airport BLR'));
    expect(api.remove).toHaveBeenCalledWith('airports', 7);
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('airport deleted');
    confirm.mockRestore();
  });

  it('shows the backend dependency explanation for a 409 response', async () => {
    const dependencyMessage = 'Cannot delete this airport because 4 flights and 2 terminals reference it.';
    const remove = vi.fn(() =>
      throwError(() => ({
        status: 409,
        error: {
          message: dependencyMessage,
          dependencies: [
            { entityType: 'flights', count: 4 },
            { entityType: 'terminals', count: 2 },
          ],
        },
      })),
    );
    const { fixture } = await renderResource('airports', [{ airportId: 8, airportCode: 'BOM' }], { remove });
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(true);

    fixture.componentInstance.remove({ airportId: 8, airportCode: 'BOM' });
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain(dependencyMessage);
    expect(fixture.componentInstance.error).toBe(dependencyMessage);
    expect(fixture.componentInstance.deletingId).toBeNull();
    confirm.mockRestore();
  });

  it('hides deletion for immutable ticket and payment history and routes bookings through cancellation', async () => {
    const protectedRows = [
      { key: 'tickets', records: [{ ticketId: 2, ticketNumber: 'AV-TICKET-2' }] },
      { key: 'payments', records: [{ paymentId: 3, transactionReference: 'AVPAY-3' }] },
      { key: 'cancellations', records: [{ cancellationId: 4 }] },
      { key: 'checkins', records: [{ checkinId: 5 }] },
      { key: 'bookings', records: [{ bookingId: 6, pnrCode: 'AVPNR6', bookingStatus: 'Confirmed' }] },
    ];
    const { fixture, api } = await renderResource('bookings', protectedRows[4].records);
    const buttons = Array.from((fixture.nativeElement as HTMLElement).querySelectorAll('button'));
    expect(buttons.some((button) => button.textContent?.trim() === 'Delete')).toBe(false);
    expect(buttons.some((button) => button.textContent?.trim() === 'Cancel')).toBe(true);
    for (const resource of protectedRows) {
      fixture.componentInstance.config = fixture.componentInstance.allResources.find(
        (item) => item.key === resource.key,
      );
      expect(fixture.componentInstance.canDeleteRow(resource.records[0])).toBe(false);
    }
    expect(api.remove).not.toHaveBeenCalled();
  });
});
