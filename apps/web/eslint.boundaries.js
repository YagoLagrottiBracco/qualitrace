// @ts-check
// The dependency rules of the web app (ADR-0009), on their own so that
// `task arch` can run them alone. eslint.config.js includes them too.
const { defineConfig } = require('eslint/config');
const tseslint = require('typescript-eslint');
const boundaries = require('eslint-plugin-boundaries');

const ATOMIC_LEVELS = ['atom', 'molecule', 'organism', 'template'];

module.exports = defineConfig([
  {
    files: ['src/**/*.ts'],
    languageOptions: { parser: tseslint.parser },
    plugins: { boundaries },
    settings: {
      'import/resolver': { node: { extensions: ['.ts', '.js'] } },
      'boundaries/elements': [
        { type: 'atom', pattern: 'src/app/shared/ui/atoms/*' },
        { type: 'molecule', pattern: 'src/app/shared/ui/molecules/*' },
        { type: 'organism', pattern: 'src/app/shared/ui/organisms/*' },
        { type: 'template', pattern: 'src/app/shared/ui/templates/*' },
        { type: 'feature', pattern: 'src/app/features/*' },
        { type: 'core', pattern: 'src/app/core' },
      ],
    },
    rules: {
      // Each Atomic Design level imports only its own level and the levels
      // below it; shared/ui imports nothing from features or core.
      'boundaries/dependencies': [
        'error',
        {
          default: 'disallow',
          policies: [
            {
              from: { element: { type: 'atom' } },
              allow: { to: { element: { types: ['atom'] } } },
            },
            {
              from: { element: { type: 'molecule' } },
              allow: { to: { element: { types: ['atom', 'molecule'] } } },
            },
            {
              from: { element: { type: 'organism' } },
              allow: { to: { element: { types: ['atom', 'molecule', 'organism'] } } },
            },
            {
              from: { element: { type: 'template' } },
              allow: { to: { element: { types: ['atom', 'molecule', 'organism'] } } },
            },
            {
              from: { element: { type: 'feature' } },
              allow: { to: { element: { types: [...ATOMIC_LEVELS, 'core'] } } },
            },
            {
              from: { element: { type: 'core' } },
              allow: { to: { element: { types: ATOMIC_LEVELS } } },
            },
          ],
        },
      ],
    },
  },
]);
