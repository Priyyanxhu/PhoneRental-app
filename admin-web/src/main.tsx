import { StrictMode, useEffect } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.tsx'
import { initRealtime } from './lib/realtime'

// Open the real-time socket once, at app bootstrap, so every page can
// subscribe to backend-broadcast events without each one having to
// manage a connection. Falls back to polling automatically if the
// WebSocket fails to establish.
function RealtimeBootstrap() {
  useEffect(() => {
    initRealtime();
    return () => {};
  }, []);
  return null;
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <RealtimeBootstrap />
    <App />
  </StrictMode>,
)