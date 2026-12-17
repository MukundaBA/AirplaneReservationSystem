import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { AdminComponent } from './admin.component';
import { SqlWorkspaceComponent } from './sql-workspace/sql-workspace.component';

@NgModule({
  declarations: [AdminComponent, SqlWorkspaceComponent],
  imports: [CommonModule, FormsModule, RouterModule.forChild([{ path: '', component: AdminComponent }])],
})
export class AdminModule {}
