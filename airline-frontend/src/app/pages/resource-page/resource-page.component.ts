import { ChangeDetectorRef, Component, OnDestroy, OnInit, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Subscription, forkJoin } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { RESOURCES, ResourceConfig, ResourceField } from '../../models/resource.model';
import { updateViewWhenSettled } from '../../shared/async-view';

@Component({
  selector: 'app-resource-page',
  standalone: false,
  templateUrl: './resource-page.component.html',
  styleUrl: './resource-page.component.css',
})
export class ResourcePageComponent implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(ApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  private routeSub?: Subscription;
  config?: ResourceConfig;
  rows: any[] = [];
  references: Record<string, any[]> = {};
  form: Record<string, any> = {};
  editing: any = null;
  search = '';
  loading = false;
  saving = false;
  deletingId: string | number | null = null;
  error = '';
  notice = '';
  showForm = false;
  printedTicket: any = null;
  cancellationTarget: any = null;
  cancellationReason = '';
  refundAmount: number | null = null;
  cancelling = false;
  readonly allResources = RESOURCES;

  ngOnInit(): void {
    this.routeSub = this.route.paramMap.subscribe((params) => {
      const key = params.get('resource') ?? '';
      this.config = RESOURCES.find((item) => item.key === key);
      this.editing = null;
      this.showForm = false;
      this.cancellationTarget = null;
      this.search = '';
      this.error = '';
      if (this.config) {
        this.loadReferences();
        this.loadRows();
      }
    });
  }
  ngOnDestroy(): void {
    this.routeSub?.unsubscribe();
  }

  get filteredRows(): any[] {
    const q = this.search.trim().toLowerCase();
    if (!q || !this.config) return this.rows;
    return this.rows.filter(
      (row) =>
        this.config!.fields.some((field) => this.valueText(row, field).toLowerCase().includes(q)) ||
        this.rowId(row).toString().toLowerCase().includes(q),
    );
  }
  get adminMode(): boolean {
    return this.router.url.startsWith('/admin/');
  }

  loadRows(): void {
    if (!this.config) return;
    this.loading = true;
    this.error = '';
    updateViewWhenSettled(
      this.api.list(this.config.key),
      this.changeDetector,
      () => (this.loading = false),
    ).subscribe({
      next: (rows) => {
        this.rows = rows ?? [];
      },
      error: (err) => {
        this.error = this.errorMessage(err);
      },
    });
  }
  private loadReferences(): void {
    if (!this.config) return;
    const resources = [
      ...new Set(
        this.config.fields
          .filter((f) => f.kind === 'relation' && f.resource)
          .map((f) => f.resource!),
      ),
    ];
    if (!resources.length) {
      this.references = {};
      return;
    }
    const requests: Record<string, any> = {};
    for (const key of resources) requests[key] = this.api.list(key);
    updateViewWhenSettled(forkJoin(requests), this.changeDetector).subscribe({
      next: (values) => {
        this.references = values as Record<string, any[]>;
      },
      error: () => {
        this.references = {};
      },
    });
  }
  beginCreate(): void {
    this.editing = null;
    this.error = '';
    this.notice = '';
    this.form = {};
    for (const field of this.config?.fields ?? []) this.form[field.key] = '';
    this.showForm = true;
    window.setTimeout(
      () =>
        document
          .querySelector('#resource-form')
          ?.scrollIntoView({ behavior: 'smooth', block: 'start' }),
      20,
    );
  }
  beginEdit(row: any): void {
    if (!this.config || this.config.composite) return;
    this.editing = row;
    this.error = '';
    this.notice = '';
    this.form = {};
    for (const field of this.config.fields) {
      const value = row[field.key];
      if (field.kind === 'relation') this.form[field.key] = value?.[field.idKey!] ?? '';
      else if (field.kind === 'list')
        this.form[field.key] = Array.isArray(value) ? value.join(', ') : '';
      else if (field.kind === 'datetime-local' && value)
        this.form[field.key] = String(value).slice(0, 16);
      else this.form[field.key] = value ?? '';
    }
    this.showForm = true;
    window.setTimeout(
      () =>
        document
          .querySelector('#resource-form')
          ?.scrollIntoView({ behavior: 'smooth', block: 'start' }),
      20,
    );
  }
  cancelForm(): void {
    this.showForm = false;
    this.editing = null;
    this.error = '';
  }

  save(): void {
    if (!this.config || this.saving) return;
    this.error = '';
    this.notice = '';
    const body: Record<string, any> = {};
    for (const field of this.config.fields) {
      const raw = this.form[field.key];
      if (field.kind === 'relation') {
        body[field.key] =
          raw === '' || raw === null || raw === undefined ? null : { [field.idKey!]: Number(raw) };
      } else if (field.kind === 'list') {
        body[field.key] = String(raw ?? '')
          .split(',')
          .map((value) => value.trim())
          .filter(Boolean);
      } else if (field.kind === 'number') {
        body[field.key] = raw === '' || raw === null ? null : Number(raw);
      } else body[field.key] = raw === '' && field.optional ? null : raw;
    }
    const wasEditing = !!this.editing;
    this.saving = true;
    const request =
      this.editing && !this.config.composite
        ? this.api.update(this.config.key, this.rowId(this.editing), body)
        : this.api.create(this.config.key, body);
    updateViewWhenSettled(request, this.changeDetector, () => (this.saving = false)).subscribe({
      next: () => {
        this.showForm = false;
        this.editing = null;
        this.notice = `${this.config!.singular} ${wasEditing ? 'updated' : 'saved'} successfully.`;
        this.loadRows();
      },
      error: (err) => {
        this.error = this.errorMessage(err);
      },
    });
  }

  remove(row: any): void {
    if (!this.config) return;
    const label = this.rowTitle(row);
    if (!window.confirm(`Delete ${label}? This cannot be undone.`)) return;
    this.error = '';
    this.notice = '';
    this.deletingId = this.rowId(row);
    let request;
    if (this.config.composite && this.config.compositeKeys) {
      const [first, second] = this.config.compositeKeys;
      request = this.api.removeComposite(
        this.config.key,
        this.compositeValue(row, first),
        this.compositeValue(row, second),
      );
    } else request = this.api.remove(this.config.key, this.rowId(row));
    updateViewWhenSettled(request, this.changeDetector, () => (this.deletingId = null)).subscribe({
      next: () => {
        this.notice = `${this.config!.singular} deleted.`;
        this.loadRows();
      },
      error: (err) => {
        this.error = this.errorMessage(err);
      },
    });
  }

  valueText(row: any, field: ResourceField): string {
    const value = row?.[field.key];
    if (value === null || value === undefined || value === '') return '—';
    if (field.kind === 'relation') {
      if (field.resource === 'passengers')
        return (
          [value.firstName, value.lastName].filter(Boolean).join(' ') || `#${value[field.idKey!]}`
        );
      return value[field.labelKey!] ?? value[field.idKey!] ?? '—';
    }
    if (Array.isArray(value)) return value.join(', ');
    return String(value)
      .replace('T', ' ')
      .slice(0, field.kind === 'datetime-local' ? 16 : undefined);
  }
  rowId(row: any): string | number {
    if (!this.config) return '';
    if (this.config.composite && this.config.compositeKeys)
      return this.config.compositeKeys.map((key) => this.compositeValue(row, key)).join('-');
    return row?.[this.config.idKey] ?? '';
  }
  rowTitle(row: any): string {
    if (!this.config) return 'record';
    const primary = this.config.fields.find((field) =>
      [
        'pnrCode',
        'flightNumber',
        'ticketNumber',
        'airportCode',
        'registrationNumber',
        'firstName',
        'notificationMessage',
        'seatNumber',
      ].includes(field.key),
    );
    const text = primary ? this.valueText(row, primary) : '';
    return `${this.config.singular}${text && text !== '—' ? ` ${text}` : ` #${this.rowId(row)}`}`;
  }
  isComposite(row: any): boolean {
    return !!this.config?.composite;
  }
  fieldInputId(field: ResourceField): string {
    return `field-${field.key}`;
  }
  trackField(_: number, field: ResourceField): string {
    return field.key;
  }
  trackRow = (_: number, row: any): string | number => this.rowId(row);
  printTicket(row: any): void {
    this.printedTicket = row;
    window.setTimeout(() => window.print(), 100);
  }
  beginCancellation(row: any): void {
    this.cancellationTarget = row;
    this.cancellationReason = '';
    this.refundAmount = null;
    this.error = '';
    window.setTimeout(
      () =>
        document
          .querySelector('#cancellation-form')
          ?.scrollIntoView({ behavior: 'smooth', block: 'start' }),
      20,
    );
  }
  submitCancellation(): void {
    const booking = this.cancellationTarget;
    if (!booking || !this.cancellationReason.trim() || this.cancelling) return;
    if (
      !window.confirm(
        `Create a cancellation request for booking ${booking.pnrCode} and mark it cancelled?`,
      )
    )
      return;
    this.cancelling = true;
    this.error = '';
    const date = new Date();
    const pad = (n: number) => String(n).padStart(2, '0');
    const cancellationDate = `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
    updateViewWhenSettled(
      this.api.create('cancellations', {
        booking: { bookingId: booking.bookingId },
        cancellationDate,
        cancellationReason: this.cancellationReason.trim(),
        refundAmount: this.refundAmount === null ? null : Number(this.refundAmount),
        refundStatus: 'Requested',
      }),
      this.changeDetector,
    ).subscribe({
      next: () =>
        updateViewWhenSettled(
          this.api.update('bookings', booking.bookingId, {
            pnrCode: booking.pnrCode,
            bookingDate: booking.bookingDate,
            bookingStatus: 'Cancelled',
            totalAmount: booking.totalAmount,
          }),
          this.changeDetector,
        ).subscribe({
          next: () => {
            this.cancelling = false;
            this.cancellationTarget = null;
            this.notice = `Booking ${booking.pnrCode} cancelled and refund request saved.`;
            this.loadRows();
          },
          error: (err) => {
            this.cancelling = false;
            this.cancellationTarget = null;
            this.error = `Cancellation request saved, but booking status could not be updated: ${this.errorMessage(err)}`;
            this.loadRows();
          },
        }),
      error: (err) => {
        this.cancelling = false;
        this.error = this.errorMessage(err);
      },
    });
  }
  inputType(field: ResourceField): string {
    return field.kind === 'number'
      ? 'number'
      : field.kind === 'date' || field.kind === 'datetime-local'
        ? field.kind
        : field.kind === 'email'
          ? 'email'
          : 'text';
  }
  referenceId(field: ResourceField, item: any): any {
    return item?.[field.idKey ?? 'id'];
  }
  referenceLabel(field: ResourceField, item: any): string {
    const name = item?.[field.labelKey ?? 'name'];
    if (field.resource === 'passengers')
      return (
        [item?.firstName, item?.lastName].filter(Boolean).join(' ') +
        (item?.emailAddresses?.[0] ? ` · ${item.emailAddresses[0]}` : '')
      );
    if (field.resource === 'airports')
      return `${item?.airportCode ?? ''} · ${item?.city ?? item?.airportName ?? ''}`;
    if (field.resource === 'aircraft')
      return `${item?.registrationNumber ?? ''} · ${item?.aircraftModel ?? ''}`;
    if (field.resource === 'flights')
      return `${item?.flightNumber ?? ''} · ${item?.departureDatetime?.slice(0, 10) ?? ''}`;
    if (field.resource === 'tickets')
      return `${item?.ticketNumber ?? ''} · ${item?.passenger?.lastName ?? ''}`;
    if (field.resource === 'bookings')
      return `${item?.pnrCode ?? ''} · ${item?.bookingStatus ?? ''}`;
    return name ?? `${field.label} #${this.referenceId(field, item)}`;
  }
  compositeValue(row: any, key: string): number | string {
    if (key.endsWith('Id')) {
      const property = key.slice(0, -2);
      return row?.[property]?.[key] ?? row?.[key] ?? '';
    }
    return row?.[key] ?? '';
  }
  private errorMessage(err: any): string {
    if (!err) return 'The request could not be completed.';
    if (err instanceof Error && err.message) return err.message;
    if (typeof err.error === 'string' && err.error) return err.error;
    if (err.error?.message) return err.error.message;
    if (err.status === 0)
      return 'Could not connect to the API. Start the Spring Boot backend at http://localhost:8081 and try again.';
    if (err.status === 409)
      return 'This record conflicts with existing data or is still referenced by another record.';
    return `Request failed${err.status ? ` (${err.status})` : ''}. Check the record details and try again.`;
  }
}
