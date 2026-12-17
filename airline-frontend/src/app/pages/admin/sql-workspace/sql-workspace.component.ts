import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { updateViewWhenSettled } from '../../../shared/async-view';
import {
  AdminSqlService,
  SQL_SAMPLE_QUERIES,
  SqlExecutionResult,
  SqlParameterDefinition,
  SqlSampleQuery,
  SqlWorkspaceOptions,
} from '../../../services/admin-sql.service';

@Component({
  selector: 'app-sql-workspace',
  standalone: false,
  templateUrl: './sql-workspace.component.html',
  styleUrl: './sql-workspace.component.css',
})
export class SqlWorkspaceComponent implements OnInit {
  private readonly service = inject(AdminSqlService);
  private readonly changeDetector = inject(ChangeDetectorRef);

  readonly samples = SQL_SAMPLE_QUERIES;
  showLibrary = true;
  selectedSample: SqlSampleQuery | null = null;
  options: SqlWorkspaceOptions = { airports: [], passengers: [], flights: [], aircraftModels: [] };
  optionsLoading = true;
  optionsError = '';
  sql = '';
  parameterValues: Record<string, string> = {};
  executing = false;
  executionError = '';
  result: SqlExecutionResult | null = null;

  ngOnInit(): void {
    updateViewWhenSettled(this.service.options(), this.changeDetector, () => (this.optionsLoading = false)).subscribe({
      next: (options) => {
        this.options = options;
        if (this.selectedSample) this.setDefaults(this.selectedSample, true);
      },
      error: (error) => {
        this.optionsError = this.errorMessage(error, 'Database options could not be loaded.');
      },
    });
  }

  get parameters(): SqlParameterDefinition[] { return this.selectedSample?.parameters ?? []; }

  get canExecute(): boolean {
    if (this.executing || !this.sql.trim()) return false;
    return this.parameters.every((parameter) => {
      const value = (this.parameterValues[parameter.key] ?? '').trim();
      if (!value) return false;
      return parameter.kind !== 'passenger' && parameter.kind !== 'threshold' || Number.isFinite(Number(value));
    });
  }

  selectSample(sample: SqlSampleQuery): void {
    this.selectedSample = sample;
    this.sql = sample.sql;
    this.parameterValues = {};
    this.setDefaults(sample, false);
    this.result = null;
    this.executionError = '';
    this.changeDetector.markForCheck();
  }

  private setDefaults(sample: SqlSampleQuery, refreshOptions: boolean): void {
    for (const parameter of sample.parameters) {
      const current = this.parameterValues[parameter.key] ?? parameter.defaultValue;
      let value = current;
      if (parameter.kind === 'airport') {
        const available = this.options.airports.map((item) => item.airportCode);
        if (available.length && (!available.includes(value) || refreshOptions)) {
          value = available.includes('BLR') ? 'BLR' : available[0];
        }
      } else if (parameter.kind === 'passenger') {
        const ids = this.options.passengers.map((item) => String(item.passengerId));
        if (ids.length && (!ids.includes(value) || refreshOptions)) {
          value = ids.includes('1') ? '1' : ids[0];
        }
      } else if (parameter.kind === 'flight') {
        const numbers = this.options.flights.map((item) => item.flightNumber);
        if (numbers.length && (!numbers.includes(value) || refreshOptions || !value)) value = numbers[0];
      } else if (parameter.kind === 'aircraftModel') {
        const models = this.options.aircraftModels;
        if (models.length && (!models.includes(value) || refreshOptions)) {
          value = models.includes('A320neo') ? 'A320neo' : models[0];
        }
      }
      this.parameterValues[parameter.key] = value;
    }
  }

  execute(): void {
    if (!this.canExecute) return;
    const parameters = this.parameters.map((parameter) => {
      const value = this.parameterValues[parameter.key];
      return parameter.kind === 'passenger' || parameter.kind === 'threshold' ? Number(value) : value;
    });
    this.executing = true;
    this.executionError = '';
    this.result = null;
    updateViewWhenSettled(this.service.execute(this.sql.trim(), parameters), this.changeDetector, () => {
      this.executing = false;
    }).subscribe({
      next: (result) => { this.result = result; },
      error: (error) => { this.executionError = this.errorMessage(error, 'The query could not be executed.'); },
    });
  }

  onEditorKeydown(event: KeyboardEvent): void {
    if ((event.metaKey || event.ctrlKey) && event.key === 'Enter') {
      event.preventDefault();
      this.execute();
    }
  }

  clearEditor(): void {
    this.sql = '';
    this.selectedSample = null;
    this.parameterValues = {};
    this.result = null;
    this.executionError = '';
    this.changeDetector.markForCheck();
  }

  clearResults(): void {
    this.result = null;
    this.executionError = '';
    this.changeDetector.markForCheck();
  }

  exportCsv(): void {
    if (!this.result) return;
    const lines = [
      this.result.columns.map((column) => this.csvCell(column)).join(','),
      ...this.result.rows.map((row) => row.map((value) => this.csvCell(value)).join(',')),
    ];
    const blob = new Blob([lines.join('\r\n')], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = 'airline-query-results.csv';
    anchor.click();
    URL.revokeObjectURL(url);
  }

  displayValue(value: unknown): string {
    if (value === null || value === undefined) return '—';
    if (typeof value === 'object') return JSON.stringify(value);
    return String(value);
  }

  trackSample(_: number, sample: SqlSampleQuery): number { return sample.id; }
  trackColumn(_: number, column: string): string { return column; }

  private csvCell(value: unknown): string {
    if (value === null || value === undefined) return '';
    let text = typeof value === 'object' ? JSON.stringify(value) : String(value);
    if (typeof value === 'string' && /^[=+\-@\t\r]/.test(text)) text = `'${text}`;
    return `"${text.replace(/"/g, '""')}"`;
  }

  private errorMessage(error: unknown, fallback: string): string {
    if (error instanceof HttpErrorResponse) {
      const serverMessage = error.error?.message;
      if (typeof serverMessage === 'string' && serverMessage.trim()) return serverMessage;
      if (error.status === 0) return 'Cannot reach the backend. Check that the API is running.';
      if (error.status === 403) return 'This SQL Workspace is restricted to administrators.';
    }
    return fallback;
  }
}
