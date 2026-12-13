import { CommonModule } from '@angular/common';
import { NgModule } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { AdminCheckInComponent } from './admin-check-in.component';

@NgModule({
  declarations: [AdminCheckInComponent],
  imports: [CommonModule, FormsModule, RouterModule.forChild([{ path: '', component: AdminCheckInComponent }])],
})
export class AdminCheckInModule {}
