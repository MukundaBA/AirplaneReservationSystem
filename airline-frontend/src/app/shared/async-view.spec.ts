import { ChangeDetectorRef } from '@angular/core';
import { of, throwError } from 'rxjs';
import { updateViewWhenSettled } from './async-view';

describe('updateViewWhenSettled', () => {
  it('runs settled work and schedules a view check after a response', () => {
    const markForCheck = vi.fn();
    const changeDetector = { markForCheck } as unknown as ChangeDetectorRef;
    let settled = false;
    let value = '';

    updateViewWhenSettled(of('records'), changeDetector, () => (settled = true)).subscribe(
      (result) => (value = result),
    );

    expect(value).toBe('records');
    expect(settled).toBe(true);
    expect(markForCheck).toHaveBeenCalledOnce();
  });

  it('runs settled work and schedules a view check after an error', () => {
    const markForCheck = vi.fn();
    const changeDetector = { markForCheck } as unknown as ChangeDetectorRef;
    const failure = new Error('request failed');
    let settled = false;
    let receivedError: unknown;

    updateViewWhenSettled(
      throwError(() => failure),
      changeDetector,
      () => (settled = true),
    ).subscribe({ error: (err) => (receivedError = err) });

    expect(receivedError).toBe(failure);
    expect(settled).toBe(true);
    expect(markForCheck).toHaveBeenCalledOnce();
  });
});
