import { defineConfig, loadEnv } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')

  return {
    plugins: [react()],
    server: {
      port: 5173,
      proxy: {
        '/ride-service': {
          target: env.RIDE_PROXY_TARGET || 'http://localhost:8081',
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/ride-service/, ''),
        },
        '/driver-service': {
          target: env.DRIVER_PROXY_TARGET || 'http://localhost:8082',
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/driver-service/, ''),
        },
        '/dispatch-service': {
          target: env.DISPATCH_PROXY_TARGET || 'http://localhost:8083',
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/dispatch-service/, ''),
        },
        '/driver-ws': {
          target: env.DRIVER_PROXY_TARGET || 'http://localhost:8082',
          changeOrigin: true,
          ws: true,
          rewrite: (path) => path.replace(/^\/driver-ws/, ''),
        },
        '/dispatch-ws': {
          target: env.DISPATCH_PROXY_TARGET || 'http://localhost:8083',
          changeOrigin: true,
          ws: true,
          rewrite: (path) => path.replace(/^\/dispatch-ws/, ''),
        },
      },
    },
  }
})
