import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.jsx'
import { MutationCache, QueryCache, QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { AppToaster } from './components/ui/AppToaster.jsx'
import { SettingsProvider } from './context/SettingContext.jsx'

try {
  if (localStorage.getItem('theme') === 'dark') {
    document.documentElement.classList.add('dark')
  }
} catch {
  // storage blocked (private mode): stay on the light theme
}

// Any 401 means the session is gone (expired, revoked, logged out elsewhere).
// Clearing "me" makes ProtectedRoute send the user to /login instead of leaving
// the page half-broken. /me itself already resolves to null on 401.
const onAuthError = (err) => {
  if (err?.status === 401) queryClient.setQueryData(['me'], null)
}

const queryClient = new QueryClient({
  queryCache: new QueryCache({ onError: onAuthError }),
  mutationCache: new MutationCache({ onError: onAuthError }),
});

async function enableMocking() {
  if (!import.meta.env.DEV) return;
  if (import.meta.env.VITE_USE_MOCKS !== "true") return;
  const { worker } = await import('./mocks/browser.js');
  return worker.start({ onUnhandledRequest: 'bypass' });
}

try {
  await enableMocking()
} catch (err) {
  console.error('Failed to start MSW:', err)
}

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <SettingsProvider>
        <App />
        <AppToaster />
      </SettingsProvider>
    </QueryClientProvider>
  </StrictMode>
)