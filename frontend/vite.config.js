import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// El frontend llama a /api/... y Vite lo reenvía al backend de Spring Boot (puerto 8080).
export default defineConfig({
  plugins: [react()],
  build: { target: "chrome109" },
  server: {
    port: 5173,
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true },
    },
  },
});
