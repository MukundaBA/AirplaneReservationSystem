import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '../../environments/environment';
import { AdminSqlService, SQL_SAMPLE_QUERIES } from './admin-sql.service';

describe('AdminSqlService', () => {
  let service: AdminSqlService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(AdminSqlService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads selector options from the Admin SQL endpoint', () => {
    service.options().subscribe((options) => expect(options.airports[0].airportCode).toBe('BLR'));
    const request = http.expectOne(`${environment.apiUrl}/admin/sql/options`);
    expect(request.request.method).toBe('GET');
    request.flush({ airports: [{ airportId: 1, airportCode: 'BLR', city: 'Bengaluru' }], passengers: [], flights: [], aircraftModels: [] });
  });

  it('submits SQL and parameter values in the POST body without interpolation', () => {
    service.execute('SELECT flight_number FROM flight WHERE flight_number = ?', ['AI501']).subscribe();
    const request = http.expectOne(`${environment.apiUrl}/admin/sql/execute`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      sql: 'SELECT flight_number FROM flight WHERE flight_number = ?',
      parameters: ['AI501'],
    });
    request.flush({ columns: ['flight_number'], rows: [['AI501']], rowCount: 1, durationMs: 3, truncated: false });
  });

  it('keeps exactly ten verified samples with database-compatible parameterized filters', () => {
    expect(SQL_SAMPLE_QUERIES).toHaveLength(10);
    expect(SQL_SAMPLE_QUERIES[0].parameters[0].defaultValue).toBe('BLR');
    expect(SQL_SAMPLE_QUERIES[1].sql).toContain('t.booking_id = b.booking_id AND t.passenger_id = p.passenger_id');
    expect(SQL_SAMPLE_QUERIES[2].sql).toContain("UPPER(t.ticket_status) <> 'CANCELLED'");
    expect(SQL_SAMPLE_QUERIES[3].sql).toContain('t.ticket_id IS NULL');
    expect(SQL_SAMPLE_QUERIES[4].description).toContain('Non-cancelled Ticket Fare Value');
    expect(SQL_SAMPLE_QUERIES[5].parameters[0].defaultValue).toBe('25000');
    expect(SQL_SAMPLE_QUERIES[6].sql).not.toContain('SUCCESS');
    expect(SQL_SAMPLE_QUERIES[7].sql).not.toContain('email_address');
    expect(SQL_SAMPLE_QUERIES[8].parameters[0].defaultValue).toBe('A320neo');
    expect(SQL_SAMPLE_QUERIES[9].parameters[0].key).toBe('pnr');
    expect(SQL_SAMPLE_QUERIES[9].sql).toContain('WHERE b.pnr_code = ?');
  });
});
