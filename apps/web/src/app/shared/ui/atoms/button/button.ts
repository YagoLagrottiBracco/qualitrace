import { ChangeDetectionStrategy, Component, input } from '@angular/core';

/** The visual weight of a button: primary for the main action of a view. */
export type ButtonVariant = 'primary' | 'secondary';

/** The native types of a button. */
export type ButtonType = 'button' | 'submit' | 'reset';

/**
 * Atom: styles a native button. The element keeps its own semantics,
 * keyboard support and disabled state, and it does not submit a form
 * unless its type says so.
 */
@Component({
  selector: 'button[qtButton]',
  template: '',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Button {
  readonly variant = input<ButtonVariant>('primary');
  readonly type = input<ButtonType>('button');
}
