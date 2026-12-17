import { ChangeDetectorRef, Component, OnDestroy, OnInit, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { NgForm } from '@angular/forms';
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
  referencesLoading = false;
  referencesError = false;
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
  cancelling = false;
  ownerTarget: any = null;
  ownerSelection: number | null = null;
  assigningOwner = false;
  readonly allResources = RESOURCES;

  ngOnInit(): void {
    this.routeSub = this.route.paramMap.subscribe((params) => {
      const key = params.get('resource') ?? '';
      this.config = RESOURCES.find((item) => item.key === key);
      this.editing = null;
      this.showForm = false;
      this.ownerTarget = null;
      this.ownerSelection = null;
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
      this.api.list(this.config.key === 'bookings' ? 'bookings/admin' : this.config.key),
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
      this.referencesLoading = false;
      this.referencesError = false;
      return;
    }
    this.referencesLoading = true;
    this.referencesError = false;
    const requests: Record<string, any> = {};
    for (const key of resources) requests[key] = this.api.list(key);
    updateViewWhenSettled(forkJoin(requests), this.changeDetector, () => (this.referencesLoading = false)).subscribe({
      next: (values) => {
        this.references = values as Record<string, any[]>;
      },
      error: (err) => {
        this.references = {};
        this.referencesError = true;
        this.error = this.errorMessage(err);
      },
    });
  }
  beginCreate(): void {
    this.editing = null;
    this.error = '';
    this.notice = '';
    this.form = {};
    for (const field of this.config?.fields ?? []) this.form[field.key] = '';
    if (this.config?.key === 'bookings') {
      this.form['bookingStatus'] = 'Pending';
      this.form['totalAmount'] = 0;
    }
    if (this.config?.key === 'booking-passengers') {
      this.form['passengerSequence'] = 1;
      this.form['passengerType'] = 'Adult';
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
  beginEdit(row: any): void {
    if (!this.config || (this.config.composite && this.config.key !== 'booking-passengers')) return;
    this.editing = row;
    this.error = '';
    this.notice = '';
    this.form = {};
    for (const field of this.config.fields) {
      const value = row[field.key];
      if (field.kind === 'relation') this.form[field.key] = value?.[field.idKey!] ?? '';
      else if (this.config.key === 'bookings' && field.key === 'ownerUser')
        this.form[field.key] = this.ownerLabel(row);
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

  save(recordForm?: NgForm): void {
    if (!this.config || this.saving) return;
    this.error = '';
    this.notice = '';
    if (recordForm?.invalid) {
      recordForm.control.markAllAsTouched();
      this.error = 'Complete the required fields and correct any invalid values before saving.';
      return;
    }
    if (this.config.key === 'booking-passengers' && !this.validateBookingPassengerForm()) return;
    const body: Record<string, any> = {};
    for (const field of this.config.fields) {
      const raw = this.form[field.key];
      if (this.config.key === 'bookings' && !this.editing && field.readonly) continue;
      if (this.config.key === 'bookings' && this.editing && field.key === 'ownerUser') continue;
      if (this.config.key === 'bookings' && field.key === 'completionState') continue;
      if (this.config.key === 'bookings' && field.key === 'bookingDate' && (raw === '' || raw == null)) {
        body[field.key] = null;
        continue;
      }
      if (field.kind === 'relation') {
        const value = raw === '' || raw === null || raw === undefined ? null : Number(raw);
        if (this.config.key === 'bookings' && field.key === 'ownerUser') body['ownerUserId'] = value;
        else if (this.config.key === 'booking-passengers') body[field.idKey!] = value;
        else body[field.key] = value === null ? null : { [field.idKey!]: value };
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
    let request;
    if (!this.editing && this.config.key === 'bookings') {
      request = this.api.createBookingDraft(body);
    } else if (this.editing && this.config.key === 'booking-passengers' && this.config.compositeKeys) {
      const [first, second] = this.config.compositeKeys;
      request = this.api.updateComposite(
        this.config.key,
        this.compositeValue(this.editing, first),
        this.compositeValue(this.editing, second),
        body,
      );
    } else if (this.editing && !this.config.composite) {
      request = this.api.update(this.config.key, this.rowId(this.editing), body);
    } else {
      request = this.api.create(this.config.key, body);
    }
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
    if (!this.config || !this.canDeleteRow(row)) return;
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
    if (field.key === 'ownerUser') return this.ownerLabel(row);
    if (value === null || value === undefined || value === '') return '—';
    if (field.kind === 'relation') {
      if (field.resource === 'passengers')
        return (
          `#${value[field.idKey!]} · ${[value.firstName, value.lastName].filter(Boolean).join(' ') || 'Passenger'}`
        );
      if (field.resource === 'bookings')
        return `#${value[field.idKey!]} · ${value.pnrCode ?? 'PNR pending'}`;
      if (field.resource === 'admin/customers')
        return `${value.fullName ?? `Customer #${value.userId}`} · ${value.email ?? ''}`.trim();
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
  canEditRow(): boolean {
    return !this.config?.composite || this.config.key === 'booking-passengers';
  }
  isCompositeKey(field: ResourceField): boolean {
    const key = field.kind === 'relation' ? field.idKey : field.key;
    return !!key && !!this.config?.compositeKeys?.includes(key as any);
  }
  isFieldDisabled(field: ResourceField): boolean {
    return !!field.readonly ||
      (!!this.editing && this.config?.key === 'bookings' && field.key === 'ownerUser') ||
      (!!this.editing && this.config?.key === 'booking-passengers' && this.isCompositeKey(field));
  }
  canDeleteRow(row: any): boolean {
    if (!this.config || this.config.deletionPolicy === 'protected') return false;
    if (this.config.deletionPolicy === 'workflow') return row?.bookingStatus === 'Pending';
    return true;
  }
  private ownerLabel(booking: any): string {
    const owner = booking?.ownerUser;
    if (!owner) return booking?.bookingStatus === 'Pending' ? 'Not assigned · admin draft' : 'No account owner';
    return [owner.fullName, owner.email].filter(Boolean).join(' · ') || `Account #${owner.userId}`;
  }
  canAssignOwner(booking: any): boolean {
    return String(booking?.bookingStatus ?? '').toLowerCase() === 'pending';
  }
  beginOwnerAssignment(booking: any): void {
    if (!this.canAssignOwner(booking)) return;
    this.ownerTarget = booking;
    this.showForm = false;
    this.editing = null;
    this.ownerSelection = booking.ownerUser?.userId ?? null;
    this.error = '';
    this.notice = '';
    window.setTimeout(
      () => document.querySelector('#booking-owner-form')?.scrollIntoView({ behavior: 'smooth', block: 'start' }),
      20,
    );
  }
  cancelOwnerAssignment(): void {
    this.ownerTarget = null;
    this.ownerSelection = null;
    this.error = '';
  }
  saveOwnerAssignment(): void {
    const booking = this.ownerTarget;
    if (!booking || this.assigningOwner || !this.canAssignOwner(booking)) return;
    if (this.ownerSelection !== null && !this.references['admin/customers']?.some(
      (customer) => Number(customer.userId) === Number(this.ownerSelection),
    )) {
      this.error = 'Select a registered customer account from the list.';
      return;
    }
    this.assigningOwner = true;
    this.error = '';
    this.notice = '';
    updateViewWhenSettled(
      this.api.assignBookingOwner(Number(booking.bookingId), this.ownerSelection),
      this.changeDetector,
      () => (this.assigningOwner = false),
    ).subscribe({
      next: () => {
        const owner = this.references['admin/customers']?.find(
          (customer) => Number(customer.userId) === Number(this.ownerSelection),
        );
        this.notice = owner
          ? `Booking ${booking.pnrCode} assigned to ${owner.fullName} (${owner.email}).`
          : `Booking ${booking.pnrCode} is now unassigned.`;
        this.ownerTarget = null;
        this.ownerSelection = null;
        this.loadRows();
      },
      error: (err) => {
        this.error = this.errorMessage(err);
      },
    });
  }
  emptyReferenceMessage(field: ResourceField): string {
    if (field.resource === 'admin/customers') {
      return 'No registered CUSTOMER accounts are available. Register a customer account, then refresh this page.';
    }
    return 'No related records exist yet. Add the required record first, then refresh this page.';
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
    updateViewWhenSettled(
      this.api.postPath(`bookings/${booking.bookingId}/cancel`, {
        reason: this.cancellationReason.trim(),
      }),
      this.changeDetector,
      () => (this.cancelling = false),
    ).subscribe({
      next: () => {
        this.cancellationTarget = null;
        this.notice = `Booking ${booking.pnrCode} cancelled. Ticket history was retained and its seats released.`;
        this.loadRows();
      },
      error: (err) => {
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
        `#${item?.passengerId} · ${[item?.firstName, item?.lastName].filter(Boolean).join(' ')}` +
        (item?.emailAddresses?.[0] ? ` · ${item.emailAddresses[0]}` : '')
      );
    if (field.resource === 'admin/customers')
      return `${item?.fullName ?? `Customer #${item?.userId}`} · ${item?.email ?? ''}`.trim();
    if (field.resource === 'airports')
      return `${item?.airportCode ?? ''} · ${item?.city ?? item?.airportName ?? ''}`;
    if (field.resource === 'aircraft')
      return `${item?.registrationNumber ?? ''} · ${item?.aircraftModel ?? ''}`;
    if (field.resource === 'flights')
      return `${item?.flightNumber ?? ''} · ${item?.departureDatetime?.slice(0, 10) ?? ''}`;
    if (field.resource === 'tickets')
      return `${item?.ticketNumber ?? ''} · ${item?.passenger?.lastName ?? ''}`;
    if (field.resource === 'bookings')
      return `#${item?.bookingId} · ${item?.pnrCode ?? 'PNR pending'} · ${item?.bookingStatus ?? ''}`;
    return name ?? `${field.label} #${this.referenceId(field, item)}`;
  }
  fieldStep(field: ResourceField): string | null {
    if (field.key === 'passengerSequence') return '1';
    return field.kind === 'number' ? 'any' : null;
  }
  fieldMin(field: ResourceField): number | null {
    if (field.key === 'passengerSequence') return 1;
    if (field.kind === 'number') return 0;
    return null;
  }
  private validateBookingPassengerForm(): boolean {
    const bookingId = Number(this.form['booking']);
    const passengerId = Number(this.form['passenger']);
    const sequence = Number(this.form['passengerSequence']);
    if (!bookingId || !passengerId) {
      this.error = 'Choose an existing booking and passenger before saving.';
      return false;
    }
    if (!Number.isInteger(sequence) || sequence < 1 || sequence > 9) {
      this.error = 'Passenger sequence must be a whole number from 1 to 9.';
      return false;
    }
    const currentPassengerId = this.editing ? Number(this.compositeValue(this.editing, 'passengerId')) : null;
    const duplicateLink = this.rows.some((row) =>
      Number(this.compositeValue(row, 'bookingId')) === bookingId &&
      Number(this.compositeValue(row, 'passengerId')) === passengerId &&
      (!this.editing || Number(this.compositeValue(row, 'passengerId')) !== currentPassengerId),
    );
    if (duplicateLink) {
      this.error = 'This passenger is already associated with the selected booking.';
      return false;
    }
    const duplicateSequence = this.rows.some((row) =>
      Number(this.compositeValue(row, 'bookingId')) === bookingId &&
      Number(row.passengerSequence) === sequence &&
      (!this.editing || Number(this.compositeValue(row, 'passengerId')) !== currentPassengerId),
    );
    if (duplicateSequence) {
      this.error = `Passenger sequence ${sequence} is already used in this booking.`;
      return false;
    }
    if (!this.editing && !this.references['bookings']?.some((booking) => Number(booking.bookingId) === bookingId)) {
      this.error = 'The selected booking could not be found. Refresh the page and try again.';
      return false;
    }
    if (!this.references['passengers']?.some((passenger) => Number(passenger.passengerId) === passengerId)) {
      this.error = 'The selected passenger could not be found. Refresh the page and try again.';
      return false;
    }
    return true;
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
    if (typeof err.error === 'string' && err.error) return err.error;
    if (err.error?.message) return err.error.message;
    if (err.status === 0)
      return 'Could not connect to the API. Start the Spring Boot backend at http://localhost:8081 and try again.';
    if (err.status === 409)
      return 'The API rejected this change because existing data still depends on the record. Refresh and review the dependency details.';
    if (err instanceof Error && err.message) return err.message;
    return `Request failed${err.status ? ` (${err.status})` : ''}. Check the record details and try again.`;
  }
}
