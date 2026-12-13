import { ChangeDetectorRef, Component, inject, OnInit } from '@angular/core';
import { CheckInService, AdminCheckInRecord, AdminManifestRow } from '../../services/check-in.service';
import { updateViewWhenSettled } from '../../shared/async-view';

@Component({
  selector: 'app-admin-check-in',
  standalone: false,
  templateUrl: './admin-check-in.component.html',
  styleUrl: './admin-check-in.component.css',
})
export class AdminCheckInComponent implements OnInit {
  private readonly service = inject(CheckInService);
  private readonly cdr = inject(ChangeDetectorRef);

  pnr = '';
  flightNumber = '';
  flightId: number | null = null;
  passes: AdminCheckInRecord[] = [];
  manifestRows: AdminManifestRow[] = [];
  gateDrafts: Record<number, string> = {};
  loading = true;
  manifestLoading = false;
  error = '';
  manifestError = '';
  notice = '';
  savingPassId: number | null = null;

  ngOnInit(): void { this.search(); }

  search(): void {
    this.loading = true;
    this.error = '';
    updateViewWhenSettled(this.service.adminRecords(this.pnr, this.flightNumber), this.cdr,
      () => this.loading = false).subscribe({
      next: rows => {
        this.passes = rows;
        this.gateDrafts = Object.fromEntries(rows.filter(pass => pass.boardingPassId !== null)
          .map(pass => [pass.boardingPassId!, pass.boardingGate ?? '']));
      },
      error: err => this.error = this.message(err, 'Check-in records could not be loaded.'),
    });
  }

  loadManifest(): void {
    if (!this.flightId || !Number.isInteger(this.flightId) || this.flightId < 1) {
      this.manifestError = 'Enter a valid flight ID.';
      return;
    }
    this.manifestLoading = true;
    this.manifestError = '';
    updateViewWhenSettled(this.service.manifest(this.flightId), this.cdr,
      () => this.manifestLoading = false).subscribe({
      next: rows => this.manifestRows = rows,
      error: err => this.manifestError = this.message(err, 'Flight manifest could not be loaded.'),
    });
  }

  updateGate(pass: AdminCheckInRecord): void {
    if (pass.boardingPassId === null) return;
    const passId = pass.boardingPassId;
    const gate = (this.gateDrafts[pass.boardingPassId] ?? '').trim();
    if (!gate || this.savingPassId !== null) return;
    this.savingPassId = passId;
    this.notice = '';
    this.error = '';
    updateViewWhenSettled(this.service.updateGate(passId, gate), this.cdr,
      () => this.savingPassId = null).subscribe({
      next: updated => {
        this.passes = this.passes.map(row => row.boardingPassId === updated.boardingPassId
          ? { ...row, boardingGate: updated.boardingGate, boardingPassNumber: updated.boardingPassNumber,
              flightNumber: updated.flightNumber, departureAirport: updated.departureAirport,
              departureCity: updated.departureCity, arrivalAirport: updated.arrivalAirport,
              arrivalCity: updated.arrivalCity, departureDatetime: updated.departureDatetime,
              seatNumber: updated.seatNumber, terminal: updated.terminal,
              checkInStatus: updated.checkInStatus, issuedAt: updated.issuedAt }
          : row);
        this.gateDrafts[updated.boardingPassId] = updated.boardingGate;
        this.manifestRows = this.manifestRows.map(row => row.boardingPassNumber === updated.boardingPassNumber
          ? { ...row, boardingGate: updated.boardingGate } : row);
        this.notice = `Gate updated for boarding pass ${updated.boardingPassNumber}.`;
      },
      error: err => this.error = this.message(err, 'Boarding gate could not be updated.'),
    });
  }

  private message(error: any, fallback: string): string {
    return error?.error?.message || (error?.status === 0
      ? 'Cannot reach the check-in service at http://localhost:8081.'
      : `${fallback}${error?.status ? ` (HTTP ${error.status})` : ''}`);
  }
}
