import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Component } from '@angular/core';
import { Router, provideRouter } from '@angular/router';
import { authGuard, roleGuard } from '../guards/auth.guards';
import { AuthService } from './auth.service';
import { authInterceptor } from './auth.interceptor';
import { environment } from '../../environments/environment';

@Component({ standalone: true, template: '' })
class LoginRouteStub {}

describe('Authentication', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: 'login', component: LoginRouteStub }]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => {
    http.verify();
    localStorage.clear();
  });

  it('logs in, stores the JWT and user, and clears them on logout', () => {
    const auth = TestBed.inject(AuthService);
    let result: any;
    auth.login('a@example.in', 'password-123').subscribe((value) => (result = value));
    const request = http.expectOne(`${environment.apiUrl}/auth/login`);
    expect(request.request.body).toEqual({ email: 'a@example.in', password: 'password-123' });
    request.flush({
      accessToken: 'signed-token',
      tokenType: 'Bearer',
      expiresIn: 3600,
      user: { userId: 3, fullName: 'Asha Rao', email: 'a@example.in', role: 'CUSTOMER' },
    });
    expect(result.user.fullName).toBe('Asha Rao');
    expect(localStorage.getItem('airline_access_token')).toBe('signed-token');
    expect(auth.hasRole('CUSTOMER')).toBe(true);
    auth.logout();
    expect(auth.user()).toBeNull();
    expect(localStorage.getItem('airline_access_token')).toBeNull();
  });

  it('registers by sending profile details without selecting an account role', () => {
    const auth = TestBed.inject(AuthService);
    auth
      .register({
        fullName: 'Asha Rao',
        email: 'a@example.in',
        phoneNumber: '+919876543210',
        password: 'password-123',
        passwordConfirmation: 'password-123',
      })
      .subscribe();
    const request = http.expectOne(`${environment.apiUrl}/auth/register`);
    expect(request.request.body.role).toBeUndefined();
    request.flush({
      accessToken: 'customer-token',
      tokenType: 'Bearer',
      expiresIn: 3600,
      user: { userId: 3, fullName: 'Asha Rao', email: 'a@example.in', role: 'CUSTOMER' },
    });
  });

  it('attaches bearer authorization and logs out after an expired-token response', () => {
    localStorage.setItem('airline_access_token', 'expired-token');
    localStorage.setItem(
      'airline_user',
      JSON.stringify({ userId: 3, fullName: 'Asha', email: 'a@example.in', role: 'CUSTOMER' }),
    );
    TestBed.inject(HttpClient)
      .get(`${environment.apiUrl}/bookings/lookup?pnr=ABC`)
      .subscribe({ error: () => undefined });
    const request = http.expectOne(`${environment.apiUrl}/bookings/lookup?pnr=ABC`);
    expect(request.request.headers.get('Authorization')).toBe('Bearer expired-token');
    request.flush({}, { status: 401, statusText: 'Unauthorized' });
    expect(localStorage.getItem('airline_access_token')).toBeNull();
  });

  it('redirects anonymous users to login and customers away from admin routes', () => {
    const auth = TestBed.inject(AuthService);
    const router = TestBed.inject(Router);
    const anonymous = TestBed.runInInjectionContext(() =>
      authGuard({} as any, { url: '/book' } as any),
    );
    expect(router.serializeUrl(anonymous as any)).toContain('/login');
    auth.user.set({ userId: 4, fullName: 'Customer', email: 'c@example.in', role: 'CUSTOMER' });
    const customerDenied = TestBed.runInInjectionContext(() =>
      roleGuard({ data: { role: 'ADMIN' } } as any, {} as any),
    );
    expect(router.serializeUrl(customerDenied as any)).toBe('/');
    auth.user.set({ userId: 1, fullName: 'Admin', email: 'a@example.in', role: 'ADMIN' });
    const adminAllowed = TestBed.runInInjectionContext(() =>
      roleGuard({ data: { role: 'ADMIN' } } as any, {} as any),
    );
    expect(adminAllowed).toBe(true);
  });
});
