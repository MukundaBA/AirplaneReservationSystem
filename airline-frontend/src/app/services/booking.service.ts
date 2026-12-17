import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { BookingDetails, BookingRequest, DraftBookingCompletionRequest } from '../models/entities.model';
import { ApiService } from './api.service';

@Injectable({ providedIn: 'root' })
export class BookingService {
  private readonly api = inject(ApiService);

  confirm(request: BookingRequest): Observable<BookingDetails> {
    return this.api.postPath<BookingDetails>('bookings/confirm', request);
  }

  completeDraft(bookingId: number, request: DraftBookingCompletionRequest): Observable<BookingDetails> {
    return this.api.postPath<BookingDetails>(`bookings/${bookingId}/complete`, request);
  }

  lookup(pnr: string): Observable<BookingDetails> {
    return this.api.getPath<BookingDetails>(`bookings/lookup?pnr=${encodeURIComponent(pnr)}`);
  }

  mine(): Observable<BookingDetails[]> {
    return this.api.getPath<BookingDetails[]>('bookings/mine');
  }

  cancel(bookingId: number, reason: string): Observable<BookingDetails> {
    return this.api.postPath<BookingDetails>(`bookings/${bookingId}/cancel`, { reason });
  }
}
