import { CommonModule } from '@angular/common';
import { NgModule } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { AdminBaggageComponent } from './admin-baggage.component';

@NgModule({
  declarations: [AdminBaggageComponent],
  imports: [CommonModule, FormsModule, RouterModule.forChild([{ path: '', component: AdminBaggageComponent }])],
})
export class AdminBaggageModule {}
