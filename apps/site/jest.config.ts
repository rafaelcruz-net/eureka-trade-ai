import type { Config } from 'jest';

const config: Config = {
  testEnvironment: 'jsdom',
  setupFilesAfterEnv: ['<rootDir>/jest.setup.ts'],
  transform: {
    '^.+\\.tsx?$': [
      '@swc/jest',
      {
        jsc: {
          parser: { syntax: 'typescript', tsx: true },
          transform: { react: { runtime: 'automatic' } },
          target: 'es2022',
        },
      },
    ],
  },
  moduleNameMapper: {
    '^@/(.*)$': '<rootDir>/src/$1',
  },
  testPathIgnorePatterns: ['/node_modules/', '/out/', '/captures/'],
  modulePathIgnorePatterns: ['<rootDir>/out/'],
  collectCoverageFrom: [
    'src/**/*.{ts,tsx}',
    'scripts/**/*.ts',
    // Fixed exclusions; never decided ad hoc.
    '!src/**/*.d.ts',
    '!**/*.test.{ts,tsx}',
  ],
  coverageReporters: ['text', 'text-summary', 'lcov', 'json-summary'],
  // 80% line floor measured for the site alone (team.md). Never lowered to pass a step.
  coverageThreshold: {
    global: {
      lines: 80,
    },
  },
};

export default config;
