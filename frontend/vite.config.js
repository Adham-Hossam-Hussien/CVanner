import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  // Two separate pages: the landing page and the CV matching screen
  appType: 'mpa',
  build: {
    rollupOptions: {
      input: ['index.html', 'check.html'],
    },
  },
  server: {
    // Send API calls to the Spring Boot backend during development
    proxy: {
      '/api': 'http://localhost:8081',
    },
  },
})
