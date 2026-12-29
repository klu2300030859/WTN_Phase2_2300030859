import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider } from './context/AuthContext'
import ProtectedRoute from './components/ProtectedRoute'
import Layout from './components/Layout'
import LoginPage from './pages/LoginPage'
import OverviewPage from './pages/OverviewPage'
import UsersPage from './pages/UsersPage'
import AccountPage from './pages/AccountPage'
import DepartmentsPage from './pages/DepartmentsPage'
import EmployeesPage from './pages/EmployeesPage'
import MyProfilePage from './pages/MyProfilePage'
import AttendancePage from './pages/AttendancePage'
import LeavesPage from './pages/LeavesPage'
import PayrollPage from './pages/PayrollPage'
import PayrollSettingsPage from './pages/PayrollSettingsPage'
import PayslipsPage from './pages/PayslipsPage'
import ReportsPage from './pages/ReportsPage'

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />

          <Route element={<ProtectedRoute />}>
            <Route element={<Layout />}>
              <Route path="/" element={<OverviewPage />} />
              <Route path="/account" element={<AccountPage />} />
              <Route path="/profile" element={<MyProfilePage />} />

              <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
                <Route path="/users" element={<UsersPage />} />
                <Route path="/settings" element={<PayrollSettingsPage />} />
              </Route>

              <Route element={<ProtectedRoute allowedRoles={['ADMIN', 'HR']} />}>
                <Route path="/departments" element={<DepartmentsPage />} />
                <Route path="/employees" element={<EmployeesPage />} />
                <Route path="/payroll" element={<PayrollPage />} />
                <Route path="/reports" element={<ReportsPage />} />
              </Route>

              <Route path="/attendance" element={<AttendancePage />} />
              <Route path="/leaves" element={<LeavesPage />} />
              <Route path="/payslips" element={<PayslipsPage />} />
            </Route>
          </Route>

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}
