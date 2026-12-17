import { CommonModule } from '@angular/common';
import { TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterModule, convertToParamMap } from '@angular/router';
import { of, throwError } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { ResourcePageComponent } from './resource-page.component';

describe('ResourcePageComponent async rendering and deletion safety', () => {
  async function renderResource(
    resource: string,
    records: any[],
    overrides: Record<string, any> = {},
    relatedRecords: Record<string, any[]> = {},
  ) {
    const apiRecords: Record<string, any[]> = {
      bookings: [],
      passengers: [],
      flights: [],
      seats: [],
      [resource]: records,
      ...relatedRecords,
    };
    apiRecords['bookings/admin'] = apiRecords['bookings'] ?? [];
    const api = {
      list: vi.fn((key: string) => of(apiRecords[key] ?? [])),
      create: vi.fn((_key: string, body: any) => of(body)),
      update: vi.fn((_key: string, _id: number | string, body: any) => of(body)),
      updateComposite: vi.fn((_key: string, _first: number | string, _second: number | string, body: any) => of(body)),
      createBookingDraft: vi.fn((body: any) => of(body)),
      assignBookingOwner: vi.fn((_bookingId: number, ownerUserId: number | null) => of({ ownerUserId })),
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
        completionState: 'Paid',
        ownerUser: { userId: 4, fullName: 'Mira Rao', email: 'mira@example.in' },
      },
    ]);
    expect((bookingFixture.nativeElement as HTMLElement).textContent).toContain('DEMO01');
    expect((bookingFixture.nativeElement as HTMLElement).textContent).not.toContain(
      'Loading records from the API',
    );
    expect((bookingFixture.nativeElement as HTMLElement).textContent).toContain('Booking ID');
    expect((bookingFixture.nativeElement as HTMLElement).textContent).toContain('Mira Rao · mira@example.in');
    expect((bookingFixture.nativeElement as HTMLElement).textContent).toContain('Paid');
  });

  it('opens a booking draft form with only workflow-permitted booking fields editable', async () => {
    const customer = { userId: 14, fullName: 'Neha Shah', email: 'neha@example.in' };
    const { fixture, api } = await renderResource('bookings', [], {}, { 'admin/customers': [customer] });
    const component = fixture.componentInstance;
    component.beginCreate();
    fixture.detectChanges();

    const root = fixture.nativeElement as HTMLElement;
    expect(root.querySelector('#field-bookingDate')).not.toBeNull();
    expect((root.querySelector('#field-bookingDate') as HTMLInputElement).disabled).toBe(false);
    expect((root.querySelector('#field-pnrCode') as HTMLInputElement).disabled).toBe(true);
    expect((root.querySelector('#field-bookingStatus') as HTMLSelectElement).disabled).toBe(true);
    expect((root.querySelector('#field-totalAmount') as HTMLInputElement).disabled).toBe(true);
    expect((root.querySelector('#field-ownerUser') as HTMLSelectElement).disabled).toBe(false);
    expect((root.textContent ?? '')).toContain('Neha Shah · neha@example.in');

    component.form['bookingDate'] = '2026-12-17T10:30';
    component.form['ownerUser'] = '14';
    component.save();
    fixture.detectChanges();
    await fixture.whenStable();
    expect(api.createBookingDraft).toHaveBeenCalledWith({ bookingDate: '2026-12-17T10:30', ownerUserId: 14 });
    expect((root.textContent ?? '')).toContain('saved successfully');
  });

  it('assigns or clears the owner of an eligible Pending draft and refreshes the table', async () => {
    const booking = { bookingId: 22, pnrCode: 'PEND22', bookingStatus: 'Pending' };
    const customer = { userId: 14, fullName: 'Neha Shah', email: 'neha@example.in' };
    const { fixture, api } = await renderResource('bookings', [booking], {}, { 'admin/customers': [customer] });
    const component = fixture.componentInstance;
    expect(component.canAssignOwner(booking)).toBe(true);
    component.beginOwnerAssignment(booking);
    component.ownerSelection = 14;
    component.saveOwnerAssignment();
    fixture.detectChanges();
    await fixture.whenStable();

    expect(api.assignBookingOwner).toHaveBeenCalledWith(22, 14);
    expect(api.list).toHaveBeenCalledWith('bookings/admin');
    expect(component.notice).toContain('Neha Shah (neha@example.in)');
    expect(component.ownerTarget).toBeNull();
  });

  it('shows backend rejection when owner assignment is no longer eligible', async () => {
    const booking = { bookingId: 23, pnrCode: 'CONF23', bookingStatus: 'Confirmed' };
    const forbiddenUpdate = vi.fn(() => throwError(() => ({
      status: 409,
      error: { message: 'Only Pending draft bookings can have an owner assigned or changed.' },
    })));
    const { fixture, api } = await renderResource('bookings', [booking], { assignBookingOwner: forbiddenUpdate }, {
      'admin/customers': [{ userId: 14, fullName: 'Neha Shah', email: 'neha@example.in' }],
    });
    expect(fixture.componentInstance.canAssignOwner(booking)).toBe(false);
    fixture.componentInstance.ownerTarget = { ...booking, bookingStatus: 'Pending' };
    fixture.componentInstance.ownerSelection = 14;
    fixture.componentInstance.saveOwnerAssignment();
    fixture.detectChanges();
    await fixture.whenStable();

    expect(api.assignBookingOwner).toHaveBeenCalled();
    expect(fixture.componentInstance.error).toContain('Only Pending draft bookings');
    expect(fixture.componentInstance.assigningOwner).toBe(false);
  });

  it('creates a booking-passenger link using selected composite keys and supported fields', async () => {
    const { fixture, api } = await renderResource('booking-passengers', [], {}, {
      bookings: [{ bookingId: 12, pnrCode: 'BLR123', bookingStatus: 'Pending' }],
      passengers: [{ passengerId: 7, firstName: 'Asha', lastName: 'Rao', emailAddresses: ['asha@example.in'] }],
    });
    const component = fixture.componentInstance;
    component.beginCreate();
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('#12 · BLR123');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('#7 · Asha Rao');

    component.form = {
      booking: '12',
      passenger: '7',
      passengerSequence: 1,
      passengerType: 'Adult',
      specialRequest: 'Window seat',
    };
    component.save();
    fixture.detectChanges();
    await fixture.whenStable();

    expect(api.create).toHaveBeenCalledWith('booking-passengers', {
      bookingId: 12,
      passengerId: 7,
      passengerSequence: 1,
      passengerType: 'Adult',
      specialRequest: 'Window seat',
    });
    expect(component.notice).toContain('saved successfully');
  });

  it('prevents duplicate booking-passenger associations before sending the request', async () => {
    const existing = {
      booking: { bookingId: 12, pnrCode: 'BLR123' },
      passenger: { passengerId: 7, firstName: 'Asha', lastName: 'Rao' },
      passengerSequence: 1,
      passengerType: 'Adult',
    };
    const { fixture, api } = await renderResource('booking-passengers', [existing], {}, {
      bookings: [{ bookingId: 12, pnrCode: 'BLR123', bookingStatus: 'Pending' }],
      passengers: [{ passengerId: 7, firstName: 'Asha', lastName: 'Rao' }],
    });
    Object.assign(fixture.componentInstance.form, {
      booking: '12', passenger: '7', passengerSequence: 2, passengerType: 'Adult',
    });
    fixture.componentInstance.save();
    fixture.detectChanges();

    expect(fixture.componentInstance.error).toContain('already associated');
    expect(api.create).not.toHaveBeenCalled();
  });

  it('edits only non-key booking-passenger fields through the composite update endpoint', async () => {
    const existing = {
      booking: { bookingId: 12, pnrCode: 'BLR123' },
      passenger: { passengerId: 7, firstName: 'Asha', lastName: 'Rao' },
      passengerSequence: 1,
      passengerType: 'Adult',
      specialRequest: 'Window seat',
    };
    const { fixture, api } = await renderResource('booking-passengers', [existing], {}, {
      bookings: [{ bookingId: 12, pnrCode: 'BLR123', bookingStatus: 'Confirmed' }],
      passengers: [{ passengerId: 7, firstName: 'Asha', lastName: 'Rao' }],
    });
    const component = fixture.componentInstance;
    component.beginEdit(existing);
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).querySelector('#field-booking')?.hasAttribute('disabled')).toBe(true);
    expect((fixture.nativeElement as HTMLElement).querySelector('#field-passenger')?.hasAttribute('disabled')).toBe(true);
    component.form['passengerSequence'] = 2;
    component.form['passengerType'] = 'Child';
    component.form['specialRequest'] = 'Vegetarian meal';
    component.save();
    fixture.detectChanges();
    await fixture.whenStable();

    expect(api.updateComposite).toHaveBeenCalledWith('booking-passengers', 12, 7, {
      bookingId: 12,
      passengerId: 7,
      passengerSequence: 2,
      passengerType: 'Child',
      specialRequest: 'Vegetarian meal',
    });
    expect(component.notice).toContain('updated successfully');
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
