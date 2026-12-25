import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue()],
  build: {
    rolldownOptions: {
      output: {
        codeSplitting: {
          groups: [
            {
              name: 'element-plus',
              test: /node_modules[\\/]element-plus/,
              priority: 3,
              maxSize: 400 * 1024,
            },
            {
              name: 'vue-vendor',
              test: /node_modules[\\/](vue|vue-router|pinia|@vue)/,
              priority: 2,
              maxSize: 400 * 1024,
            },
            {
              name: 'http-vendor',
              test: /node_modules[\\/]axios/,
              priority: 2,
              maxSize: 400 * 1024,
            },
          ],
        },
      },
    },
  },
  server: {
    host: '127.0.0.1',
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
      },
    },
  },
})
