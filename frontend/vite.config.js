import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'
import { KNOWN_SKILLS, SKILL_GROUPS } from './src/skills.js'

// Writes the skill list into the landing page, so it stays in step with skills.js
const landingSkills = {
  name: 'landing-skills',
  transformIndexHtml: (html) =>
    html
      .replaceAll('%SKILL_COUNT%', KNOWN_SKILLS.length)
      .replace(
        '<!-- skills -->',
Object.entries(SKILL_GROUPS)
          .map(([group, skills]) => {
            const items = skills.map((skill) => `<li data-skill="${skill}">${skill}</li>`).join('')
            return `<div><h3>${group}</h3><ul>${items}</ul></div>`
          })
          .join('\n          '),
      ),
}

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), landingSkills],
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
