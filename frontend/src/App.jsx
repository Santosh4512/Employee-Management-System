import { lazy, Suspense } from 'react'
import { Navigate, Outlet, Route, Routes } from 'react-router-dom'
import { useAuth } from './auth/useAuth'
import AppLayout from './components/AppLayout'

const LoginPage = lazy(() => import('./pages/AuthPages').then((module) => ({ default: module.LoginPage })))
const RegisterPage = lazy(() => import('./pages/AuthPages').then((module) => ({ default: module.RegisterPage })))
const DashboardPage = lazy(() => import('./pages/DashboardPage'))
const EmployeesPage = lazy(() => import('./pages/ManagementPages').then((module) => ({ default: module.EmployeesPage })))
const EmployeeFormPage = lazy(() => import('./pages/ManagementPages').then((module) => ({ default: module.EmployeeFormPage })))
const DepartmentsPage = lazy(() => import('./pages/ManagementPages').then((module) => ({ default: module.DepartmentsPage })))
const AttendancePage = lazy(() => import('./pages/AttendancePage'))
const ProfilePage = lazy(() => import('./pages/ProfilePage'))

function AuthenticatedRoute() {
  const { user } = useAuth()
  return user ? <Outlet /> : <Navigate to="/login" replace />
}

function AdminRoute() {
  const { user } = useAuth()
  return user?.role === 'ADMIN' ? <Outlet /> : <Navigate to="/attendance" replace />
}

function HomeRedirect() {
  const { user } = useAuth()
  return <Navigate to={user?.role === 'ADMIN' ? '/dashboard' : '/attendance'} replace />
}

export default function App() {
  return (
    <Suspense fallback={<div className="route-loading"><span className="spinner-border spinner-border-sm" /> Loading workspace…</div>}>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route element={<AuthenticatedRoute />}>
          <Route element={<AppLayout />}>
            <Route index element={<HomeRedirect />} />
            <Route element={<AdminRoute />}>
              <Route path="dashboard" element={<DashboardPage />} />
              <Route path="employees" element={<EmployeesPage />} />
              <Route path="employees/new" element={<EmployeeFormPage />} />
              <Route path="employees/:employeeId/edit" element={<EmployeeFormPage />} />
              <Route path="departments" element={<DepartmentsPage />} />
            </Route>
            <Route path="attendance" element={<AttendancePage />} />
            <Route path="profile" element={<ProfilePage />} />
          </Route>
        </Route>
        <Route path="*" element={<HomeRedirect />} />
      </Routes>
    </Suspense>
  )
}
