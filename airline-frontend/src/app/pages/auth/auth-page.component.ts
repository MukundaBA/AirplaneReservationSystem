import { ChangeDetectorRef, Component, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { updateViewWhenSettled } from '../../shared/async-view';

@Component({
  selector: 'app-auth-page',
  standalone: false,
  templateUrl: './auth-page.component.html',
  styleUrl: './auth-page.component.css',
})
export class AuthPageComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly cdr = inject(ChangeDetectorRef);
  readonly registering: boolean;
  fullName = '';
  email = '';
  phoneNumber = '';
  password = '';
  passwordConfirmation = '';
  error = '';
  loading = false;
  constructor() {
    this.registering =
      (this.route.parent?.snapshot.routeConfig?.path ?? this.route.snapshot.routeConfig?.path) ===
      'register';
  }
  submit(): void {
    if (this.loading) return;
    this.error = '';
    this.loading = true;
    const request = this.registering
      ? this.auth.register({
          fullName: this.fullName,
          email: this.email,
          phoneNumber: this.phoneNumber,
          password: this.password,
          passwordConfirmation: this.passwordConfirmation,
        })
      : this.auth.login(this.email, this.password);
    updateViewWhenSettled(request, this.cdr, () => (this.loading = false)).subscribe({
      next: (result) => {
        const returnUrl = this.route.snapshot.queryParamMap.get('returnUrl');
        void this.router.navigateByUrl(
          returnUrl || (result.user.role === 'ADMIN' ? '/admin' : '/'),
        );
      },
      error: (error) => {
        this.error =
          error?.error?.message ||
          (error.status === 0
            ? 'Authentication service is unavailable.'
            : 'Authentication failed. Check your details and try again.');
      },
    });
  }
}
