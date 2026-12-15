/// <reference types="vitest/config" />
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// The Java API runs separately (default http://127.0.0.1:8080). In development
// Vite forwards /api to it, so the browser talks to one origin and no CORS is needed.
const api = process.env.VECTOR_API_URL ?? 'http://127.0.0.1:8080';

export default defineConfig({
  plugins: [react()],
  server: { port: 5173, strictPort: true, proxy: { '/api': { target: api, changeOrigin: false } } },
  preview: { port: 4173, strictPort: true, proxy: { '/api': { target: api, changeOrigin: false } } },
  test: { environment: 'jsdom', globals: true, setupFiles: ['src/test/setup.ts'] },
});
