import { Navigate, Route, Routes } from 'react-router'
import { useAuth } from '@/auth/AuthContext'
import RequireRole from '@/auth/RequireRole'
import { landingPath } from '@/auth/roles'
import AppointmentsPage from '@/components/Appointments/AppointmentsPage/AppointmentsPage'
import LoginPage from '@/components/Auth/LoginPage/LoginPage'
import LogoutPage from '@/components/Auth/LogoutPage/LogoutPage'
import PasswordRecoveryPage from '@/components/Auth/PasswordRecoveryPage/PasswordRecoveryPage'
import SecurityQuestionsSetupPage from '@/components/Auth/SecurityQuestionsSetupPage/SecurityQuestionsSetupPage'
import CustomerList from '@/components/Customers/CustomerList/CustomerList'
import DashboardPage from '@/components/Dashboard/DashboardPage/DashboardPage'
import HistoryList from '@/components/History/HistoryList/HistoryList'
import AppLayout from '@/components/Layout/AppLayout/AppLayout'
import { PAGES } from '@/components/Layout/menu'
import MakeList from '@/components/Makes/MakeList/MakeList'
import ProfilePage from '@/components/Profile/ProfilePage/ProfilePage'
import UsersPage from '@/components/Users/UsersPage/UsersPage'
import VehiclesPage from '@/components/Vehicles/VehiclesPage/VehiclesPage'
import MyWorkBoard from '@/components/WorkOrders/MyWorkBoard/MyWorkBoard'
import WorkOrderBoard from '@/components/WorkOrders/WorkOrderBoard/WorkOrderBoard'
import WorkOrderPage from '@/components/WorkOrders/WorkOrderPage/WorkOrderPage'

// What each page of the menu shows.
const SCREENS = {
  [PAGES.dashboard.path]: DashboardPage,
  [PAGES.appointments.path]: AppointmentsPage,
  [PAGES.workOrders.path]: WorkOrderBoard,
  [PAGES.customers.path]: CustomerList,
  [PAGES.vehicles.path]: VehiclesPage,
  [PAGES.serviceHistory.path]: HistoryList,
  [PAGES.users.path]: UsersPage,
  [PAGES.makes.path]: MakeList,
  [PAGES.profile.path]: ProfilePage,
  [PAGES.myWork.path]: MyWorkBoard,
}

export default function App() {
  const { user, loading } = useAuth()

  if (loading) {
    return <div className="grid min-h-svh place-items-center text-sm text-muted-foreground">Се вчитува…</div>
  }

  // The admin picks the security questions before anything else opens.
  if (user?.securityQuestionsRequired) {
    return (
      <Routes>
        <Route path="*" element={<SecurityQuestionsSetupPage />} />
      </Routes>
    )
  }

  return (
    <Routes>
      <Route path="/login" element={user ? <Navigate to={landingPath(user)} replace /> : <LoginPage />} />
      <Route
        path="/forgot-password"
        element={user ? <Navigate to={landingPath(user)} replace /> : <PasswordRecoveryPage />}
      />

      <Route
        element={
          <RequireRole>
            <AppLayout />
          </RequireRole>
        }
      >
        {Object.values(PAGES).map((page) => {
          const Screen = SCREENS[page.path]
          return (
            <Route
              key={page.path}
              path={page.path}
              element={
                <RequireRole roles={page.roles}>
                  <Screen />
                </RequireRole>
              }
            />
          )
        })}
        {/* The server answers a mechanic only for the work orders assigned to them. */}
        <Route path="/work-orders/:id" element={<WorkOrderPage />} />
      </Route>

      <Route
        path="/logout"
        element={
          <RequireRole>
            <LogoutPage />
          </RequireRole>
        }
      />

      <Route path="*" element={<Navigate to={user ? landingPath(user) : '/login'} replace />} />
    </Routes>
  )
}
