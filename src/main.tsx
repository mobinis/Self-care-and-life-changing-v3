import React from 'react';
import ReactDOM from 'react-dom/client';
import App from './App';
import './index.css';

// Clear stale development service workers and caches if any were previously registered
if ('serviceWorker' in navigator && (import.meta.env.DEV || window.location.hostname.includes('run.app') || window.location.hostname === 'localhost')) {
  navigator.serviceWorker.getRegistrations().then(registrations => {
    for (const registration of registrations) {
      registration.unregister();
    }
  });
}

ReactDOM.createRoot(document.getElementById('root') as HTMLElement).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>
);
