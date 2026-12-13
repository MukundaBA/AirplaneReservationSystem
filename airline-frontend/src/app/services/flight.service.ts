import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Flight } from '../models/flight.model';

@Injectable({ providedIn: 'root' })
export class FlightService {
  private readonly http = inject(HttpClient);
  private readonly endpoint = `${environment.apiUrl}/flights`;

  getAll(): Observable<Flight[]> {
    return this.http.get<Flight[]>(this.endpoint);
  }

  create(flight: Partial<Flight>): Observable<Flight> {
    return this.http.post<Flight>(this.endpoint, flight);
  }

  update(id: number, flight: Partial<Flight>): Observable<Flight> {
    return this.http.put<Flight>(`${this.endpoint}/${id}`, flight);
  }

  delete(id: number): Observable<string> {
    return this.http.delete(`${this.endpoint}/${id}`, { responseType: 'text' });
  }
}
