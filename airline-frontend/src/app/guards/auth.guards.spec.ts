import { TestBed } from '@angular/core/testing';
import { provideRouter, UrlTree } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { roleGuard } from './auth.guards';

describe('roleGuard for baggage routes', () => {
  it('allows CUSTOMER access and redirects a CUSTOMER away from ADMIN pages', () => {
    const auth = { user: () => ({ role: 'CUSTOMER' }), hasRole: (role: string) => role === 'CUSTOMER' };
    TestBed.configureTestingModule({ providers: [provideRouter([]), { provide: AuthService, useValue: auth }] });
    const customer = TestBed.runInInjectionContext(() => roleGuard({ data: { role: 'CUSTOMER' } } as any, {} as any));
    const admin = TestBed.runInInjectionContext(() => roleGuard({ data: { role: 'ADMIN' } } as any, {} as any));
    expect(customer).toBe(true);
    expect(admin).toBeInstanceOf(UrlTree);
  });

  it('allows ADMIN access to admin pages', () => {
    const auth = { user: () => ({ role: 'ADMIN' }), hasRole: (role: string) => role === 'ADMIN' };
    TestBed.configureTestingModule({ providers: [provideRouter([]), { provide: AuthService, useValue: auth }] });
    const result = TestBed.runInInjectionContext(() => roleGuard({ data: { role: 'ADMIN' } } as any, {} as any));
    expect(result).toBe(true);
  });
});
