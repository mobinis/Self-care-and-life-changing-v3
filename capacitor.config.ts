import type { CapacitorConfig } from '@capacitor/cli';
import { APP_CONFIG } from './src/config';

const config: CapacitorConfig = {
  appId: APP_CONFIG.appId,
  appName: APP_CONFIG.appName,
  webDir: 'dist',
  bundledWebRuntime: false,
  server: {
    androidScheme: 'https'
  },
  plugins: {
    Preferences: {
      group: APP_CONFIG.variantId
    }
  }
};

export default config;
