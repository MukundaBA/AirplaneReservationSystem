import { ChangeDetectorRef } from '@angular/core';
import { Observable, finalize } from 'rxjs';

/**
 * In Angular's zoneless mode, plain fields changed by an HTTP subscription do
 * not schedule a render by themselves. Mark the view after the observer has
 * processed its final value/error, and optionally clear request state there.
 */
export function updateViewWhenSettled<T>(
  request: Observable<T>,
  changeDetector: ChangeDetectorRef,
  onSettled?: () => void,
): Observable<T> {
  return request.pipe(
    finalize(() => {
      onSettled?.();
      changeDetector.markForCheck();
    }),
  );
}
