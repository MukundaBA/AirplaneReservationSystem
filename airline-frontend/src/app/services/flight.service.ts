import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Flight } from '../models/flight.model';
import { SeatAvailability } from '../models/entities.model';
import { ApiService } from './api.service';

@Injectable({ providedIn: 'root' })
export class FlightService {
  private readonly api = inject(ApiService);

  getAll(): Observable<Flight[]> {
    return this.api.list<Flight>('flights');
  }

  getSeatAvailability(flightId: number): Observable<SeatAvailability[]> {
    return this.api.getPath<SeatAvailability[]>(`flights/${flightId}/seats`);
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
