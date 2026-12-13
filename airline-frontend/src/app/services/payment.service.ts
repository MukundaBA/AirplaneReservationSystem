import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';

export interface PaymentDetails {
  paymentId: number;
  bookingId: number;
  pnrCode: string;
  amount: number;
  method: string;
  status: 'PENDING' | 'SUCCESS' | 'FAILED' | 'REFUNDED' | string;
  reference: string;
  paymentDate: string;
  refundAmount: number | null;
  refundStatus: string | null;
  refundReference: string | null;
}
@Injectable({ providedIn: 'root' })
export class PaymentService {
  private readonly api = inject(ApiService);
  initiate(body: {
    bookingId: number;
    paymentMethod: string;
    simulatedOutcome: 'SUCCESS' | 'FAILED';
  }): Observable<PaymentDetails> {
    return this.api.postPath<PaymentDetails>('payments/initiate', body);
  }
  byBooking(id: number): Observable<PaymentDetails[]> {
    return this.api.getPath<PaymentDetails[]>(`payments/booking/${id}`);
  }
  byPnr(pnr: string): Observable<PaymentDetails[]> {
    return this.api.getPath<PaymentDetails[]>(`payments/pnr?value=${encodeURIComponent(pnr)}`);
  }
  mine(): Observable<PaymentDetails[]> {
    return this.api.getPath<PaymentDetails[]>('payments/mine');
  }
  history(): Observable<PaymentDetails[]> {
    return this.api.getPath<PaymentDetails[]>('payments/history');
  }
}
