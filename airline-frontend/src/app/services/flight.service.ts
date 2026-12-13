import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Flight } from '../models/flight.model';
import { ApiService } from './api.service';

@Injectable({ providedIn: 'root' })
export class FlightService {
  private readonly api = inject(ApiService);

  getAll(): Observable<Flight[]> {
    return this.api.list<Flight>('flights');
  }

  create(flight: Partial<Flight>): Observable<Flight> {
    return this.api.create<Flight>('flights', flight);
  }

  update(id: number, flight: Partial<Flight>): Observable<Flight> {
    return this.api.update<Flight>('flights', id, flight);
  }

  delete(id: number): Observable<string> {
    return this.api.remove('flights', id);
  }
}
