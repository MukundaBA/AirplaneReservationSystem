import { CommonModule } from '@angular/common';
import { TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterModule, convertToParamMap } from '@angular/router';
import { of } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { ResourcePageComponent } from './resource-page.component';

describe('ResourcePageComponent async rendering', () => {
  async function renderResource(resource: string, records: any[]) {
    const apiRecords: Record<string, any[]> = {
      bookings: [],
      passengers: [],
      flights: [],
      seats: [],
      [resource]: records,
    };
    await TestBed.configureTestingModule({
      imports: [CommonModule, FormsModule, RouterModule.forRoot([])],
      declarations: [ResourcePageComponent],
      providers: [
        { provide: ActivatedRoute, useValue: { paramMap: of(convertToParamMap({ resource })) } },
        {
          provide: ApiService,
          useValue: { list: (key: string) => of(apiRecords[key] ?? []) },
        },
      ],
    }).compileComponents();

    const fixture = TestBed.createComponent(ResourcePageComponent);
    fixture.autoDetectChanges();
    await fixture.whenStable();
    return fixture;
  }

  it('renders passenger list rows from the API response', async () => {
    const fixture = await renderResource('passengers', [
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
    const fixture = await renderResource('airports', [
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
    const bookingFixture = await renderResource('bookings', [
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
    const ticketFixture = await renderResource('tickets', [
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
});
