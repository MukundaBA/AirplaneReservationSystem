import { CommonModule } from '@angular/common';
import { NgModule } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { BaggageComponent } from './baggage.component';

@NgModule({
  declarations: [BaggageComponent],
  imports: [CommonModule, FormsModule, RouterModule.forChild([{ path: '', component: BaggageComponent }])],
})
export class BaggageModule {}
