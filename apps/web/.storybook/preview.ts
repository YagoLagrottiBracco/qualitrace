import type { Preview } from '@storybook/angular-vite';

const preview: Preview = {
  parameters: {
    // An accessibility violation fails the story's test, not only a panel warning.
    a11y: { test: 'error' },
  },
};

export default preview;
