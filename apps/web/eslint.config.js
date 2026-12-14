// @ts-check
const eslint = require('@eslint/js');
const { defineConfig } = require('eslint/config');
const tseslint = require('typescript-eslint');
const angular = require('angular-eslint');
const boundaries = require('./eslint.boundaries');

module.exports = defineConfig([
  { ignores: ['.angular/', 'coverage/', 'dist/', 'storybook-static/'] },
  {
    files: ['**/*.ts'],
    extends: [
      eslint.configs.recommended,
      tseslint.configs.strictTypeChecked,
      tseslint.configs.stylisticTypeChecked,
      angular.configs.tsRecommended,
    ],
    languageOptions: { parserOptions: { projectService: true } },
    processor: angular.processInlineTemplates,
    rules: {
      '@angular-eslint/directive-selector': [
        'error',
        { type: 'attribute', prefix: 'qt', style: 'camelCase' },
      ],
      '@angular-eslint/component-selector': [
        'error',
        // An atom that styles a native element, such as button[qtButton],
        // selects it by attribute, so the element keeps its native semantics.
        [
          { type: 'element', prefix: 'qt', style: 'kebab-case' },
          { type: 'attribute', prefix: 'qt', style: 'camelCase' },
        ],
      ],
      // Master prompt §8.4: OnPush by default, and signals for state.
      '@angular-eslint/prefer-on-push-component-change-detection': 'error',
      '@angular-eslint/prefer-signals': 'error',
      // Angular components, directives and services are classes with a
      // decorator, even when their body is empty.
      '@typescript-eslint/no-extraneous-class': ['error', { allowWithDecorator: true }],
    },
  },
  {
    files: ['**/*.html'],
    extends: [angular.configs.templateRecommended, angular.configs.templateAccessibility],
  },
  ...boundaries,
]);
