import path from 'node:path'
import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: {
    // "@/..." means "src/...", as shadcn/ui expects.
    alias: {
      '@': path.resolve(import.meta.dirname, './src'),
    },
  },
  server: {
    port: 3000,
    strictPort: true,
    // The backend runs on 9091. Forwarding /api keeps one origin in the browser,
    // so the session and CSRF cookies work without CORS.
    proxy: {
      '/api': 'http://localhost:9091',
    },
  },
})
