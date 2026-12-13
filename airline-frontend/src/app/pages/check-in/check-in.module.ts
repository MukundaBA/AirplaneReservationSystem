import { CommonModule } from '@angular/common';
import { NgModule } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { CheckInComponent } from './check-in.component';

@NgModule({
  declarations: [CheckInComponent],
  imports: [CommonModule, FormsModule, RouterModule.forChild([{ path: '', component: CheckInComponent }])],
})
export class CheckInModule {}
