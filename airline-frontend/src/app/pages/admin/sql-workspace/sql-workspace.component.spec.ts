import { CommonModule } from '@angular/common';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { of, throwError } from 'rxjs';
import {
  AdminSqlService,
  SQL_SAMPLE_QUERIES,
  SqlExecutionResult,
  SqlWorkspaceOptions,
} from '../../../services/admin-sql.service';
import { SqlWorkspaceComponent } from './sql-workspace.component';

describe('SqlWorkspaceComponent', () => {
  const options: SqlWorkspaceOptions = {
    airports: [
      { airportId: 1, airportCode: 'BLR', city: 'Bengaluru' },
      { airportId: 2, airportCode: 'BOM', city: 'Mumbai' },
    ],
    passengers: [
      { passengerId: 1, displayName: 'Asha Rao' },
      { passengerId: 7, displayName: 'Rohan Shah' },
    ],
    flights: [
      { flightId: 1, flightNumber: 'AI501', route: 'BLR → BOM', departureDatetime: '2026-12-20T09:00:00' },
      { flightId: 2, flightNumber: 'AI502', route: 'BOM → DEL', departureDatetime: '2026-12-21T09:00:00' },
    ],
    aircraftModels: ['A320neo', '737-8'],
  };
  const result: SqlExecutionResult = {
    columns: ['flight_number', 'flight_status'],
    rows: [['AI501', 'SCHEDULED']],
    rowCount: 1,
    durationMs: 12,
    truncated: false,
  };

  let service: any;
  let fixture: ComponentFixture<SqlWorkspaceComponent>;

  beforeEach(async () => {
    service = {
      options: vi.fn(() => of(options)),
      execute: vi.fn(() => of(result)),
    };
    await TestBed.configureTestingModule({
      imports: [CommonModule, FormsModule],
      declarations: [SqlWorkspaceComponent],
      providers: [{ provide: AdminSqlService, useValue: service }],
    }).compileComponents();
    fixture = TestBed.createComponent(SqlWorkspaceComponent);
    fixture.autoDetectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  });

  it('renders the read-only workspace and ten samples without executing one', () => {
    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('SQL Workspace');
    expect(text).toContain('LIVE DATABASE RESPONSE');
    expect(fixture.nativeElement.querySelectorAll('.sample-card').length).toBe(10);
    expect(service.options).toHaveBeenCalledOnce();
    expect(service.execute).not.toHaveBeenCalled();
  });

  it('loads a selected query into the editor and defaults its airport from live options', () => {
    const component = fixture.componentInstance;
    component.selectSample(SQL_SAMPLE_QUERIES[0]);
    fixture.detectChanges();
    expect(component.sql).toContain('WHERE da.airport_code = ?');
    expect(component.parameterValues['airportCode']).toBe('BLR');
    expect(service.execute).not.toHaveBeenCalled();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Flight Schedule Lookup');
  });

  it('renders database-backed passenger and flight selectors for the corresponding samples', async () => {
    const component = fixture.componentInstance;
    (fixture.nativeElement.querySelectorAll('.sample-card')[1] as HTMLButtonElement).click();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(component.parameterValues['passengerId']).toBe('1');
    expect(component.selectedSample?.title).toBe('Passenger Booking History');
    expect(fixture.nativeElement.querySelector('.parameter-grid select')).not.toBeNull();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Asha Rao');

    (fixture.nativeElement.querySelectorAll('.sample-card')[2] as HTMLButtonElement).click();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(component.parameterValues['flightNumber']).toBe('AI501');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('AI501');
  });

  it('binds the selected sample parameter and renders actual returned rows', () => {
    const component = fixture.componentInstance;
    component.selectSample(SQL_SAMPLE_QUERIES[0]);
    component.parameterValues['airportCode'] = 'BOM';
    component.execute();
    fixture.detectChanges();
    expect(service.execute).toHaveBeenCalledWith(component.sql.trim(), ['BOM']);
    expect(component.result).toEqual(result);
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('AI501');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('12 ms');
  });

  it('shows successful empty results as distinct from query failures', () => {
    service.execute.mockReturnValueOnce(of({ ...result, rows: [], rowCount: 0 }));
    const component = fixture.componentInstance;
    component.selectSample(SQL_SAMPLE_QUERIES[6]);
    component.execute();
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('The query ran successfully and returned no rows.');
    expect(component.executionError).toBe('');
  });

  it('stops processing and displays a safe API error message', () => {
    service.execute.mockReturnValueOnce(throwError(() => new HttpErrorResponse({
      status: 400,
      error: { message: 'Only one SELECT statement is allowed.' },
    })));
    const component = fixture.componentInstance;
    component.selectSample(SQL_SAMPLE_QUERIES[6]);
    component.execute();
    fixture.detectChanges();
    expect(component.executing).toBe(false);
    expect(component.executionError).toBe('Only one SELECT statement is allowed.');
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Only one SELECT statement is allowed.');
  });

  it('keeps the threshold configurable and binds it as a number', () => {
    const component = fixture.componentInstance;
    component.selectSample(SQL_SAMPLE_QUERIES[5]);
    component.parameterValues['threshold'] = '42000';
    component.execute();
    expect(service.execute).toHaveBeenCalledWith(component.sql.trim(), [42000]);
  });
});
