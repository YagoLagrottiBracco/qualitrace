import { provideRouter } from '@angular/router';
import { render, screen } from '@testing-library/angular';

import { App } from './app';

describe('App', () => {
  it('shows the product name as the main heading', async () => {
    await render(App, { providers: [provideRouter([])] });

    expect(screen.getByRole('heading', { level: 1, name: 'QualiTrace' })).toBeTruthy();
  });
});
