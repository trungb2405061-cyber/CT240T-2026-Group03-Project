import { defineConfig, loadEnv } from 'vite'
import react from '@vitejs/plugin-react'
import { cwd } from 'node:process'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, cwd(), '')

  const backendUrl =
    env.BACKEND_URL || 'http://localhost:8080'

  const proxy = {
    '/api': {
      target: backendUrl,
      changeOrigin: true,
    },
  }

  return {
    plugins: [react()],

    server: {
      port: 5173,
      strictPort: true,
      proxy,
    },

    preview: {
      port: 4173,
      strictPort: true,
      proxy,
    },
  }
})
