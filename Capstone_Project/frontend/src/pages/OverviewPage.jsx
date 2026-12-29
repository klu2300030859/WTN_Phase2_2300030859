import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  AlertCircle,
  ArrowRight,
  Building2,
  CalendarCheck,
  CalendarDays,
  FileText,
  Users,
  Wallet,
} from 'lucide-react'
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import api, { extractErrorMessage } from '../api/client'
import { useAuth } from '../context/AuthContext'

const PIE_COLORS = ['#4f46e5', '#0ea5e9', '#10b981', '#f59e0b', '#ec4899', '#8b5cf6']

function inr(value) {
  return `₹${Number(value || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 })}`
}

export default function OverviewPage() {
  const { user } = useAuth()
  const isEmployee = user?.role === 'EMPLOYEE'

  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    setLoading(true)
    setError('')
    const endpoint = isEmployee ? '/dashboard/me' : '/dashboard/org'
    api.get(endpoint)
      .then((res) => setData(res.data))
      .catch((err) => setError(extractErrorMessage(err)))
      .finally(() => setLoading(false))
  }, [isEmployee])

  if (loading) {
    return <div className="card p-10 text-center text-sm text-slate-400">Loading dashboard...</div>
  }

  if (error) {
    return (
      <div className="card flex items-center gap-2 p-6 text-sm text-rose-700">
        <AlertCircle className="h-5 w-5 shrink-0" />
        <span>{error}</span>
      </div>
    )
  }

  if (isEmployee) {
    const leaveChartData = (data.leaveBalances || [])
      .filter((b) => b.paid)
      .map((b) => ({
        name: b.leaveTypeCode,
        Available: Number(b.availableDays || 0),
        Used: Number(b.usedDays || 0),
      }))

    return (
      <div className="space-y-6">
        <div className="card p-6">
          <p className="text-xs font-semibold uppercase tracking-wide text-brand-600">Employee Dashboard</p>
          <h2 className="mt-1 text-2xl font-bold text-slate-900">Welcome, {data.employeeName}</h2>
          <p className="mt-1 text-sm text-slate-500">
            {data.employeeCode} • {data.designationTitle} • {data.departmentName}
          </p>
        </div>

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <StatCard
            icon={Wallet}
            label={`Latest Net Pay (${data.latestPayPeriod})`}
            value={inr(data.latestNetPay)}
            accent="bg-emerald-50 text-emerald-600"
          />
          <StatCard
            icon={CalendarDays}
            label="Available Paid Leaves"
            value={`${data.availablePaidLeaves} days`}
            accent="bg-brand-50 text-brand-600"
          />
          <StatCard
            icon={CalendarCheck}
            label="Present This Month"
            value={`${data.effectivePresentThisMonth} days`}
            accent="bg-sky-50 text-sky-600"
          />
          <StatCard
            icon={FileText}
            label="Pending Leave Requests"
            value={data.pendingLeaves}
            accent="bg-amber-50 text-amber-600"
          />
        </div>

        <div className="grid gap-6 lg:grid-cols-3">
          <div className="card p-6 lg:col-span-2">
            <h3 className="mb-4 text-base font-semibold text-slate-900">Paid Leave Balances</h3>
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={leaveChartData}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                  <XAxis dataKey="name" tick={{ fontSize: 12 }} />
                  <YAxis tick={{ fontSize: 12 }} />
                  <Tooltip />
                  <Legend />
                  <Bar dataKey="Available" fill="#4f46e5" radius={[6, 6, 0, 0]} />
                  <Bar dataKey="Used" fill="#cbd5e1" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>

          <div className="card flex flex-col justify-between p-6">
            <h3 className="mb-3 text-base font-semibold text-slate-900">Quick Actions</h3>
            <div className="space-y-2.5">
              <QuickLink to="/leaves" label="Apply for Leave" />
              <QuickLink to="/payslips" label="View & Download Payslips" />
              <QuickLink to="/attendance" label="My Attendance Log" />
              <QuickLink to="/profile" label="My Profile" />
            </div>
          </div>
        </div>
      </div>
    )
  }

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-xl font-bold text-slate-900">Organization Dashboard</h2>
        <p className="text-sm text-slate-500">Live snapshot of workforce, leaves, and finalized payroll cost.</p>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          icon={Users}
          label="Active Headcount"
          value={data.activeHeadcount}
          accent="bg-brand-50 text-brand-600"
        />
        <StatCard
          icon={Wallet}
          label={`Payroll Cost (${data.latestPayrollPeriod})`}
          value={inr(data.latestTotalPayrollCost)}
          sub={`Net ${inr(data.latestNet)} • Emp. ${inr(data.latestEmployerContrib)}`}
          accent="bg-emerald-50 text-emerald-600"
        />
        <StatCard
          icon={CalendarDays}
          label="Pending Leave Requests"
          value={data.pendingLeaves}
          accent="bg-amber-50 text-amber-600"
        />
        <StatCard
          icon={Building2}
          label="Active Departments"
          value={data.activeDepartments}
          accent="bg-sky-50 text-sky-600"
        />
      </div>

      <div className="grid gap-6 lg:grid-cols-5">
        <div className="card p-6 lg:col-span-3">
          <h3 className="mb-1 text-base font-semibold text-slate-900">Monthly Payroll Cost Trend</h3>
          <p className="mb-4 text-xs text-slate-500">Finalized runs — Gross, Net Pay, and Employer Contributions</p>
          {data.payrollTrend?.length === 0 ? (
            <div className="flex h-64 items-center justify-center text-sm text-slate-400">
              No finalized payroll runs yet.
            </div>
          ) : (
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={data.payrollTrend}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                  <XAxis dataKey="label" tick={{ fontSize: 12 }} />
                  <YAxis tick={{ fontSize: 11 }} tickFormatter={(v) => `₹${Math.round(v / 1000)}k`} />
                  <Tooltip formatter={(val) => inr(val)} />
                  <Legend />
                  <Bar dataKey="gross" name="Gross" fill="#4f46e5" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="net" name="Net Pay" fill="#10b981" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="employerContrib" name="Employer Contrib." fill="#0ea5e9" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>

        <div className="card p-6 lg:col-span-2">
          <h3 className="mb-1 text-base font-semibold text-slate-900">Department Split</h3>
          <p className="mb-4 text-xs text-slate-500">Active employees by department</p>
          {data.departmentSplit?.length === 0 ? (
            <div className="flex h-64 items-center justify-center text-sm text-slate-400">
              No active employees yet.
            </div>
          ) : (
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie
                    data={data.departmentSplit}
                    dataKey="count"
                    nameKey="department"
                    cx="50%"
                    cy="50%"
                    innerRadius={52}
                    outerRadius={82}
                    paddingAngle={3}
                  >
                    {data.departmentSplit.map((_, idx) => (
                      <Cell key={idx} fill={PIE_COLORS[idx % PIE_COLORS.length]} />
                    ))}
                  </Pie>
                  <Tooltip />
                  <Legend />
                </PieChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>
      </div>

      <div className="grid gap-3 sm:grid-cols-3">
        <QuickLink to="/leaves" label={`Review Pending Leaves (${data.pendingLeaves})`} />
        <QuickLink to="/payroll" label="Manage Payroll Runs" />
        <QuickLink to="/reports" label="Export CSV Reports" />
      </div>
    </div>
  )
}

function StatCard({ icon: Icon, label, value, sub, accent }) {
  return (
    <div className="card p-5">
      <div className="flex items-start justify-between gap-2">
        <div className="min-w-0">
          <p className="truncate text-xs font-semibold uppercase tracking-wide text-slate-500">{label}</p>
          <p className="mt-1.5 text-2xl font-bold text-slate-900">{value}</p>
          {sub && <p className="mt-1 truncate text-[11px] text-slate-500">{sub}</p>}
        </div>
        <div className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-lg ${accent}`}>
          <Icon className="h-5 w-5" />
        </div>
      </div>
    </div>
  )
}

function QuickLink({ to, label }) {
  return (
    <Link
      to={to}
      className="flex items-center justify-between rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm font-medium text-slate-700 shadow-sm transition hover:border-brand-300 hover:text-brand-700"
    >
      <span>{label}</span>
      <ArrowRight className="h-4 w-4 text-slate-400" />
    </Link>
  )
}
