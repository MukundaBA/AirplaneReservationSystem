import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Airport } from '../models/airport.model';
import { ApiService } from './api.service';

@Injectable({ providedIn: 'root' })
export class AirportService {
  private readonly api = inject(ApiService);

  getAll(): Observable<Airport[]> {
    return this.api.list<Airport>('airports');
  }
}
