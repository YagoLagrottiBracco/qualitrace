import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

/** The visual weight of a button: primary for the main action of a view. */
export type ButtonVariant = 'primary' | 'secondary';

/** The native types of a button. */
export type ButtonType = 'button' | 'submit' | 'reset';

// A typed map, so a variant cannot exist without its classes (master prompt §8.4).
const variantClasses: Readonly<Record<ButtonVariant, readonly string[]>> = {
  primary: [
    'border-transparent',
    'bg-primary',
    'text-on-primary',
    'enabled:hover:bg-primary-hover',
  ],
  secondary: ['border-ink-muted', 'bg-surface', 'text-ink', 'enabled:hover:bg-surface-muted'],
};

/**
 * Atom: styles a native button. The element keeps its own semantics,
 * keyboard support and disabled state, and it does not submit a form
 * unless its type says so.
 */
@Component({
  selector: 'button[qtButton]',
  template: '<ng-content />',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    // The transparent border of the primary variant keeps both variants the
    // same size, and it shows as an outline in forced colors mode.
    class:
      'inline-flex items-center justify-center gap-2 rounded-md border px-4 py-2 text-sm font-medium transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-focus disabled:cursor-not-allowed disabled:opacity-50',
    '[class]': 'variantClasses()',
    '[attr.type]': 'type()',
  },
})
export class Button {
  readonly variant = input<ButtonVariant>('primary');
  readonly type = input<ButtonType>('button');

  protected readonly variantClasses = computed(() => variantClasses[this.variant()]);
}
