import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ApiResponseShapeError, ApiService } from './api.service';
import { environment } from '../../environments/environment';

describe('ApiService', () => {
  let service: ApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('uses the configured API base for list, create, update and delete requests', () => {
    service.list('passengers').subscribe();
    http.expectOne(`${environment.apiUrl}/passengers`).flush([]);

    service.create('passengers', { firstName: 'Asha' }).subscribe();
    const create = http.expectOne(`${environment.apiUrl}/passengers`);
    expect(create.request.method).toBe('POST');
    expect(create.request.body).toEqual({ firstName: 'Asha' });
    create.flush({ passengerId: 4, firstName: 'Asha' });

    service.update('passengers', 4, { firstName: 'Asha' }).subscribe();
    const update = http.expectOne(`${environment.apiUrl}/passengers/4`);
    expect(update.request.method).toBe('PUT');
    update.flush({ passengerId: 4, firstName: 'Asha' });

    service.remove('passengers', 4).subscribe();
    const remove = http.expectOne(`${environment.apiUrl}/passengers/4`);
    expect(remove.request.method).toBe('DELETE');
    remove.flush('Record deleted');
  });

  it('uses both composite-key values for the supported delete endpoint', () => {
    service.removeComposite('booking-passengers', 12, 7).subscribe();
    const request = http.expectOne(`${environment.apiUrl}/booking-passengers/12/7`);
    expect(request.request.method).toBe('DELETE');
    request.flush('Booking passenger deleted');
  });

  it('returns list response arrays and rejects a non-array list response clearly', () => {
    let records: any[] | undefined;
    service.list('flights').subscribe((rows) => (records = rows));
    http.expectOne(`${environment.apiUrl}/flights`).flush([{ flightId: 21 }]);
    expect(records).toEqual([{ flightId: 21 }]);

    let failure: unknown;
    service.list('passengers').subscribe({ error: (err) => (failure = err) });
    http.expectOne(`${environment.apiUrl}/passengers`).flush({ content: [{ passengerId: 4 }] });
    expect(failure).toBeInstanceOf(ApiResponseShapeError);
  });
});
