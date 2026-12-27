import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// Lets the built pages run only their own scripts and talk only to their own site, so a script
// smuggled into a page can't run. The dev server needs inline scripts, so it goes without.
const contentSecurityPolicy = {
  name: 'content-security-policy',
  apply: 'build',
  transformIndexHtml: () => [
    {
      tag: 'meta',
      attrs: {
        'http-equiv': 'Content-Security-Policy',
        content:
          "default-src 'none'; script-src 'self'; style-src 'self'; font-src 'self' data:; img-src 'self'; connect-src 'self'; base-uri 'none'; form-action 'self'",
      },
      injectTo: 'head-prepend',
    },
  ],
}

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), contentSecurityPolicy],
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
