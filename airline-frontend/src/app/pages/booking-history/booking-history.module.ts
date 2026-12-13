import { CommonModule } from '@angular/common';
import { NgModule } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { BookingHistoryComponent } from './booking-history.component';

@NgModule({
  declarations: [BookingHistoryComponent],
  imports: [CommonModule, FormsModule, RouterModule.forChild([{ path: '', component: BookingHistoryComponent }])],
})
export class BookingHistoryModule {}
