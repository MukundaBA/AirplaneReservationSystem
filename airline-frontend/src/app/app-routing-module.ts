import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { HomeComponent } from './pages/home/home.component';
import { ResourcePageComponent } from './pages/resource-page/resource-page.component';
import { BookingComponent } from './pages/booking/booking.component';
import { authGuard, roleGuard } from './guards/auth.guards';

const routes: Routes = [
  { path: '', component: HomeComponent, pathMatch: 'full' },
  {
    path: 'login',
    loadChildren: () => import('./pages/auth/auth.module').then((module) => module.AuthModule),
  },
  {
    path: 'register',
    loadChildren: () => import('./pages/auth/auth.module').then((module) => module.AuthModule),
  },
  {
    path: 'book/complete/:bookingId',
    component: BookingComponent,
    canActivate: [authGuard, roleGuard],
    data: { role: 'CUSTOMER' },
  },
  {
    path: 'book',
    component: BookingComponent,
    canActivate: [authGuard, roleGuard],
    data: { role: 'CUSTOMER' },
  },
  {
    path: 'my-bookings',
    loadChildren: () => import('./pages/booking-history/booking-history.module').then((module) => module.BookingHistoryModule),
    canActivate: [authGuard, roleGuard],
    data: { role: 'CUSTOMER' },
  },
  {
    path: 'check-in',
    loadChildren: () => import('./pages/check-in/check-in.module').then((module) => module.CheckInModule),
    canActivate: [authGuard, roleGuard],
    data: { role: 'CUSTOMER' },
  },
  {
    path: 'payment',
    loadChildren: () =>
      import('./pages/payment/payment.module').then((module) => module.PaymentModule),
    canActivate: [authGuard, roleGuard],
    data: { role: 'CUSTOMER' },
  },
  {
    path: 'baggage',
    loadChildren: () => import('./pages/baggage/baggage.module').then((module) => module.BaggageModule),
    canActivate: [authGuard, roleGuard],
    data: { role: 'CUSTOMER' },
  },
  {
    path: 'admin/baggage-management',
    loadChildren: () => import('./pages/admin-baggage/admin-baggage.module').then((module) => module.AdminBaggageModule),
    canActivate: [authGuard, roleGuard],
    data: { role: 'ADMIN' },
  },
  {
    path: 'admin/check-ins',
    loadChildren: () => import('./pages/admin-check-in/admin-check-in.module').then((module) => module.AdminCheckInModule),
    canActivate: [authGuard, roleGuard],
    data: { role: 'ADMIN' },
  },
  {
    path: 'admin',
    pathMatch: 'full',
    loadChildren: () => import('./pages/admin/admin.module').then((module) => module.AdminModule),
    canActivate: [authGuard, roleGuard],
    data: { role: 'ADMIN' },
  },
  {
    path: 'admin/:resource',
    component: ResourcePageComponent,
    canActivate: [authGuard, roleGuard],
    data: { role: 'ADMIN' },
  },
  {
    path: 'manage/:resource',
    component: ResourcePageComponent,
    canActivate: [authGuard, roleGuard],
    data: { role: 'ADMIN' },
  },
  { path: '**', redirectTo: '' },
];

@NgModule({
  imports: [RouterModule.forRoot(routes, { scrollPositionRestoration: 'enabled' })],
  exports: [RouterModule],
})
export class AppRoutingModule {}
