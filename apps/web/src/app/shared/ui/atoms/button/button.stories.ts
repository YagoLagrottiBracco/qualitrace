import { moduleMetadata, type Meta, type StoryObj } from '@storybook/angular-vite';

import { Button, type ButtonVariant } from './button';

interface ButtonStoryArgs {
  readonly label: string;
  readonly variant: ButtonVariant;
  readonly disabled: boolean;
}

/**
 * Styles a native button, which keeps its semantics, keyboard support and
 * disabled state. Use one primary button for the main action of a view.
 */
const meta: Meta<ButtonStoryArgs> = {
  title: 'Atoms/Button',
  component: Button,
  tags: ['autodocs'],
  decorators: [moduleMetadata({ imports: [Button] })],
  argTypes: {
    label: { control: 'text' },
    variant: { control: 'inline-radio', options: ['primary', 'secondary'] },
    disabled: { control: 'boolean' },
  },
  args: { label: 'Save', variant: 'primary', disabled: false },
  render: (args) => ({
    props: args,
    template: '<button qtButton [variant]="variant" [disabled]="disabled">{{ label }}</button>',
  }),
};

export default meta;

type Story = StoryObj<ButtonStoryArgs>;

/** The main action of a view. */
export const Primary: Story = {};

/** An action with less weight, such as cancel. */
export const Secondary: Story = { args: { label: 'Cancel', variant: 'secondary' } };

/** An action that is not available yet. */
export const Disabled: Story = { args: { disabled: true } };
