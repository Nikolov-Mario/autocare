import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { createBrowserRouter } from 'react-router'
import { RouterProvider } from 'react-router/dom'
import { AuthProvider } from '@/auth/AuthContext'
import App from '@/components/App/App'
import '@/index.css'

// The routes themselves are in App. Only a router made this way can hold back leaving a page with unsaved changes.
const router = createBrowserRouter([
  {
    path: '*',
    element: <App />,
    errorElement: <p className="p-6">Страницата не може да се прикаже. Освежете ја и обидете се повторно.</p>,
  },
])

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <AuthProvider>
      <RouterProvider router={router} />
    </AuthProvider>
  </StrictMode>,
)
