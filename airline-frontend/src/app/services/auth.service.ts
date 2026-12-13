import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';

export interface AuthUser {
  userId: number;
  fullName: string;
  email: string;
  role: 'CUSTOMER' | 'ADMIN';
}
export interface AuthResult {
  accessToken: string;
  tokenType: 'Bearer';
  expiresIn: number;
  user: AuthUser;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly api = environment.apiUrl;
  private readonly tokenKey = 'airline_access_token';
  readonly user = signal<AuthUser | null>(this.readUser());
  token(): string | null {
    return typeof localStorage === 'undefined' ? null : localStorage.getItem(this.tokenKey);
  }
  login(email: string, password: string): Observable<AuthResult> {
    return this.http
      .post<AuthResult>(`${this.api}/auth/login`, { email, password })
      .pipe(tap((result) => this.save(result)));
  }
  register(data: {
    fullName: string;
    email: string;
    phoneNumber: string;
    password: string;
    passwordConfirmation: string;
  }): Observable<AuthResult> {
    return this.http
      .post<AuthResult>(`${this.api}/auth/register`, data)
      .pipe(tap((result) => this.save(result)));
  }
  logout(): void {
    if (typeof localStorage !== 'undefined') {
      localStorage.removeItem(this.tokenKey);
      localStorage.removeItem('airline_user');
    }
    this.user.set(null);
    void this.router.navigate(['/login']);
  }
  hasRole(role: string): boolean {
    return this.user()?.role === role;
  }
  private save(result: AuthResult): void {
    localStorage.setItem(this.tokenKey, result.accessToken);
    localStorage.setItem('airline_user', JSON.stringify(result.user));
    this.user.set(result.user);
  }
  private readUser(): AuthUser | null {
    if (typeof localStorage === 'undefined') return null;
    try {
      const raw = localStorage.getItem('airline_user');
      return raw ? (JSON.parse(raw) as AuthUser) : null;
    } catch {
      return null;
    }
  }
}
