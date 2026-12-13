import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';

export type BaggageCategory = 'Cabin' | 'Checked';
export type BaggageStatus = 'REGISTERED' | 'CHECKED_IN' | 'SECURITY_CLEARED' | 'LOADED' | 'IN_TRANSIT' | 'ARRIVED' | 'DELIVERED' | 'LOST';

export interface BaggageRequest { ticketId: number; baggageType: BaggageCategory; weight: number; }
export interface BaggageQuote {
  ticketId: number; baggageType: BaggageCategory; weightToRegister: number; allowedWeight: number;
  registeredWeight: number; registeredAfter: number; excessWeightAfter: number;
  excessWeightCharged: number; feePerKg: number; previouslyCharged: number;
  excessFeeAmount: number; maxSingleBagWeight: number;
}
export interface BaggageHistory {
  historyId: number|null; status: BaggageStatus; updatedAt: string|null; note: string|null;
  updatedByName: string|null; updatedByRole: string|null;
}
export interface BaggageRecord {
  baggageId: number; baggageTag: string|null; bookingId: number; pnr: string; bookingStatus: string;
  ticketId: number; ticketNumber: string; passengerId: number; passengerName: string;
  flightNumber: string; departureAirport: string|null; arrivalAirport: string|null;
  departureDatetime: string|null; baggageType: string; totalWeight: number; allowedWeight: number;
  registeredWeight: number; excessWeight: number; feePerKg: number; excessFeeAmount: number;
  baggageStatus: BaggageStatus; registeredAt: string|null; history: BaggageHistory[];
}
export interface BaggagePassenger {
  ticketId: number; passengerId: number; passengerName: string; ticketNumber: string;
  ticketStatus: string|null; seatNumber: string|null; baggage: BaggageRecord[];
}
export interface BaggageBooking {
  bookingId: number; pnr: string; bookingStatus: string; flightId: number|null;
  flightNumber: string|null; departureAirport: string|null; arrivalAirport: string|null;
  departureDatetime: string|null; cabinAllowanceKg: number; checkedAllowanceKg: number;
  excessFeePerKg: number; cabinMaxSingleBagKg: number; checkedMaxSingleBagKg: number;
  passengers: BaggagePassenger[];
}
export interface BaggageSummary {
  totalBaggage: number; lostBaggage: number; deliveredBaggage: number;
  registeredWeightKg: number; excessFeeTotal: number;
}

@Injectable({ providedIn: 'root' })
export class BaggageService {
  private readonly api = inject(ApiService);

  mine(): Observable<BaggageRecord[]> { return this.api.getPath('baggage/mine'); }
  booking(bookingId: number): Observable<BaggageBooking> { return this.api.getPath(`baggage/booking/${bookingId}`); }
  quote(request: BaggageRequest): Observable<BaggageQuote> { return this.api.postPath('baggage/quote', request); }
  register(request: BaggageRequest): Observable<BaggageRecord> { return this.api.postPath('baggage/register', request); }
  tracking(baggageId: number): Observable<BaggageHistory[]> { return this.api.getPath(`baggage/${baggageId}/tracking`); }

  adminSearch(filters: { pnr?: string; baggageTag?: string; flightNumber?: string; status?: string }): Observable<BaggageRecord[]> {
    const query = new URLSearchParams();
    for (const key of ['pnr', 'baggageTag', 'flightNumber', 'status'] as const) {
      const value = filters[key]?.trim();
      if (value) query.set(key, value);
    }
    const suffix = query.toString();
    return this.api.getPath(`admin/baggage${suffix ? `?${suffix}` : ''}`);
  }
  summary(): Observable<BaggageSummary> { return this.api.getPath('admin/baggage/summary'); }
  adminTracking(baggageId: number): Observable<BaggageHistory[]> { return this.api.getPath(`admin/baggage/${baggageId}/tracking`); }
  updateStatus(baggageId: number, status: BaggageStatus, note: string): Observable<BaggageRecord> {
    return this.api.update('admin/baggage', `${baggageId}/status`, { status, note });
  }
}
