import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  // En desarrollo, las rutas de reportes van al mcp-server local (en Docker lo hace nginx).
  server: {
    proxy: {
      '/reportes-api': { target: 'http://localhost:5000', rewrite: ruta => ruta.replace(/^\/reportes-api/, '') },
      '/datos-api': { target: 'http://localhost:5000', rewrite: ruta => ruta.replace(/^\/datos-api/, '') },
    },
  },
})
