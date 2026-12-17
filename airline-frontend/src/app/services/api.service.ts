import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { environment } from '../../environments/environment';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiUrl;

  list<T = Record<string, any>>(resource: string): Observable<T[]> {
    return this.http.get<unknown>(`${this.base}/${resource}`).pipe(
      map((response) => {
        if (!Array.isArray(response)) {
          throw new ApiResponseShapeError(resource);
        }
        return response as T[];
      }),
    );
  }
  get<T = Record<string, any>>(resource: string, id: number | string): Observable<T> {
    return this.http.get<T>(`${this.base}/${resource}/${id}`);
  }
  getPath<T = Record<string, any>>(path: string): Observable<T> {
    return this.http.get<T>(`${this.base}/${path.replace(/^\/+/, '')}`);
  }
  create<T = Record<string, any>>(resource: string, body: unknown): Observable<T> {
    return this.http.post<T>(`${this.base}/${resource}`, body);
  }
  postPath<T = Record<string, any>>(path: string, body: unknown): Observable<T> {
    return this.http.post<T>(`${this.base}/${path.replace(/^\/+/, '')}`, body);
  }
  update<T = Record<string, any>>(
    resource: string,
    id: number | string,
    body: unknown,
  ): Observable<T> {
    return this.http.put<T>(`${this.base}/${resource}/${id}`, body);
  }
  updateComposite<T = Record<string, any>>(
    resource: string,
    first: number | string,
    second: number | string,
    body: unknown,
  ): Observable<T> {
    return this.http.put<T>(`${this.base}/${resource}/${first}/${second}`, body);
  }
  assignBookingOwner<T = Record<string, any>>(
    bookingId: number,
    ownerUserId: number | null,
  ): Observable<T> {
    return this.http.put<T>(`${this.base}/bookings/${bookingId}/owner`, { ownerUserId });
  }
  createBookingDraft<T = Record<string, any>>(body: unknown): Observable<T> {
    return this.http.post<T>(`${this.base}/bookings/drafts`, body);
  }
  remove(resource: string, id: number | string): Observable<string> {
    return this.http.delete(`${this.base}/${resource}/${id}`, { responseType: 'text' });
  }
  removeComposite(
    resource: string,
    first: number | string,
    second: number | string,
  ): Observable<string> {
    return this.http.delete(`${this.base}/${resource}/${first}/${second}`, {
      responseType: 'text',
    });
  }
  createBookingPassenger(body: unknown): Observable<Record<string, any>> {
    return this.create('booking-passengers', body);
  }
}

export class ApiResponseShapeError extends Error {
  constructor(resource: string) {
    super(
      `The /${resource} endpoint returned a non-array response; this API returns record arrays.`,
    );
    this.name = 'ApiResponseShapeError';
  }
}
