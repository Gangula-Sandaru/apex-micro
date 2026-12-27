import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');

  const authTarget = env.VITE_AUTH_TARGET || 'http://localhost:8081';
  const notificationTarget = env.VITE_NOTIFICATION_TARGET || 'http://localhost:8082';
  const ledgerTarget = env.VITE_LEDGER_TARGET || 'http://localhost:8083';
  const loanTarget = env.VITE_LOAN_TARGET || 'http://localhost:8084';

  return {
    plugins: [react()],
    server: {
      port: 3000,
      proxy: {
        '/auth-api': {
          target: authTarget,
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/auth-api/, ''),
        },
        '/notification-api': {
          target: notificationTarget,
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/notification-api/, ''),
        },
        '/ledger-api': {
          target: ledgerTarget,
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/ledger-api/, ''),
        },
        '/loan-api': {
          target: loanTarget,
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/loan-api/, ''),
        },
      },
    },
  };
});
