import { render, screen } from '@testing-library/angular';

import { Button } from './button';

describe('Button', () => {
  it('takes its accessible name from its content', async () => {
    await render('<button qtButton>Save</button>', { imports: [Button] });

    expect(screen.getByRole('button', { name: 'Save' })).toBeTruthy();
  });

  it('does not submit a form unless its type says so', async () => {
    await render('<button qtButton>Save</button>', { imports: [Button] });

    expect(screen.getByRole<HTMLButtonElement>('button').type).toBe('button');
  });

  it('submits a form when its type is submit', async () => {
    await render('<button qtButton type="submit">Save</button>', { imports: [Button] });

    expect(screen.getByRole<HTMLButtonElement>('button').type).toBe('submit');
  });

  it('uses the primary style by default', async () => {
    await render('<button qtButton>Save</button>', { imports: [Button] });

    expect(screen.getByRole('button').classList).toContain('bg-primary');
  });

  it('uses the secondary style when its variant is secondary', async () => {
    await render('<button qtButton variant="secondary">Cancel</button>', { imports: [Button] });

    const button = screen.getByRole('button');
    expect(button.classList).toContain('bg-surface');
    expect(button.classList).not.toContain('bg-primary');
  });
});
