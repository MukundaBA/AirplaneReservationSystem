import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export type AnalyticsPeriod = 'today' | 'last7days' | 'last30days' | 'last12months' | 'custom';

export interface AnalyticsFilter {
  period: AnalyticsPeriod;
  from?: string;
  to?: string;
}

export interface CountPoint { label: string; count: number; }
export interface OverviewStats {
  totalFlights: number;
  totalPassengers: number;
  totalBookings: number;
  confirmedBookings: number;
  cancelledBookings: number;
  totalTickets: number;
  successfulPayments: number;
  failedPayments: number;
  pendingPayments: number;
  grossRevenue: number;
  totalRefunds: number;
  netRevenue: number;
  totalBaggageRegistrations: number;
  totalCheckedInPassengers: number;
}
export interface BookingFlight { flightNumber: string; route: string; bookings: number; passengers: number; }
export interface BookingAnalytics {
  daily: CountPoint[];
  monthly: CountPoint[];
  statuses: CountPoint[];
  mostBookedFlights: BookingFlight[];
  passengersByFlight: BookingFlight[];
}
export interface RevenueMonth { month: string; gross: number; refunds: number; net: number; }
export interface RevenueAnalytics {
  grossSuccessfulPayments: number;
  totalRefunds: number;
  netRevenue: number;
  monthly: RevenueMonth[];
  paymentMethods: CountPoint[];
  paymentStatuses: CountPoint[];
}
export interface FlightOccupancy {
  flightId: number;
  flightNumber: string;
  route: string;
  status: string;
  departure: string;
  passengers: number;
  occupiedSeats: number;
  availableSeats: number;
  occupancyPercent: number | null;
}
export interface RouteMetric { route: string; bookings: number; passengers: number; }
export interface AircraftUtilization { registration: string; model: string; flightCount: number; physicalSeats: number; }
export interface UpcomingFlight { flightId: number; flightNumber: string; route: string; departure: string; status: string; }
export interface FlightAnalytics {
  totalFlights: number;
  statuses: CountPoint[];
  popularRoutes: RouteMetric[];
  occupancy: FlightOccupancy[];
  aircraftUtilization: AircraftUtilization[];
  upcomingFlights: UpcomingFlight[];
}
export interface PassengerAnalytics {
  totalPassengers: number;
  bookingTrends: CountPoint[];
  passengersByFlight: BookingFlight[];
}
export interface BaggageAnalytics {
  totalRegistrations: number;
  byType: CountPoint[];
  byStatus: CountPoint[];
  excessFees: number;
  lostBags: number;
}
export interface AdminAnalyticsSnapshot {
  overview: OverviewStats;
  bookings: BookingAnalytics;
  revenue: RevenueAnalytics;
  flights: FlightAnalytics;
  passengers: PassengerAnalytics;
  baggage: BaggageAnalytics;
}
export type AdminReport = 'bookings' | 'payments' | 'flights/manifest' | 'baggage' | 'check-ins';

@Injectable({ providedIn: 'root' })
export class AdminAnalyticsService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiUrl;

  overview(filter: AnalyticsFilter): Observable<OverviewStats> {
    return this.get('admin/analytics/overview', filter);
  }
  bookings(filter: AnalyticsFilter): Observable<BookingAnalytics> {
    return this.get('admin/analytics/bookings', filter);
  }
  revenue(filter: AnalyticsFilter): Observable<RevenueAnalytics> {
    return this.get('admin/analytics/revenue', filter);
  }
  flights(filter: AnalyticsFilter): Observable<FlightAnalytics> {
    return this.get('admin/analytics/flights', filter);
  }
  passengers(filter: AnalyticsFilter): Observable<PassengerAnalytics> {
    return this.get('admin/analytics/passengers', filter);
  }
  baggage(filter: AnalyticsFilter): Observable<BaggageAnalytics> {
    return this.get('admin/analytics/baggage', filter);
  }
  downloadReport(report: AdminReport, filter: AnalyticsFilter): Observable<Blob> {
    let params = this.params(filter);
    return this.http.get(`${this.base}/admin/reports/${report}`, { params, responseType: 'blob' });
  }

  private get<T>(path: string, filter: AnalyticsFilter): Observable<T> {
    return this.http.get<T>(`${this.base}/${path}`, { params: this.params(filter) });
  }
  private params(filter: AnalyticsFilter): HttpParams {
    let params = new HttpParams().set('period', filter.period);
    if (filter.period === 'custom') {
      if (filter.from) params = params.set('from', filter.from);
      if (filter.to) params = params.set('to', filter.to);
    }
    return params;
  }
}
