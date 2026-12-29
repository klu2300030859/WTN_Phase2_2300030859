import { useCallback, useEffect, useState } from 'react'
import { AlertCircle, Download, FileBarChart2, Users } from 'lucide-react'
import api, { extractErrorMessage } from '../api/client'

const MONTHS = [
  'January', 'February', 'March', 'April', 'May', 'June',
  'July', 'August', 'September', 'October', 'November', 'December',
]

function inr(value) {
  return `₹${Number(value || 0).toLocaleString('en-IN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`
}

export default function ReportsPage() {
  const [tab, setTab] = useState('employees')
  const [employees, setEmployees] = useState([])
  const [payroll, setPayroll] = useState([])
  const [filterYear, setFilterYear] = useState('')
  const [filterMonth, setFilterMonth] = useState('')
  const [loading, setLoading] = useState(true)
  const [exporting, setExporting] = useState(false)
  const [error, setError] = useState('')

  const loadEmployees = useCallback(async () => {
    const { data } = await api.get('/reports/employees')
    setEmployees(data)
  }, [])

  const loadPayroll = useCallback(async () => {
    const params = {}
    if (filterYear && filterMonth) {
      params.year = Number(filterYear)
      params.month = Number(filterMonth)
    }
    const { data } = await api.get('/reports/payroll', { params })
    setPayroll(data)
  }, [filterYear, filterMonth])

  useEffect(() => {
    setLoading(true)
    setError('')
    const fn = tab === 'employees' ? loadEmployees : loadPayroll
    fn()
      .catch((err) => setError(extractErrorMessage(err)))
      .finally(() => setLoading(false))
  }, [tab, loadEmployees, loadPayroll])

  const exportCsv = async () => {
    setExporting(true)
    setError('')
    try {
      const isEmp = tab === 'employees'
      const params = {}
      if (!isEmp && filterYear && filterMonth) {
        params.year = Number(filterYear)
        params.month = Number(filterMonth)
      }
      const response = await api.get(isEmp ? '/reports/employees/csv' : '/reports/payroll/csv', {
        params,
        responseType: 'blob',
      })
      const blob = new Blob([response.data], { type: 'text/csv;charset=utf-8;' })
      const url = window.URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = isEmp
        ? 'employees-report.csv'
        : filterYear && filterMonth
        ? `payroll-summary-${filterYear}-${String(filterMonth).padStart(2, '0')}.csv`
        : 'payroll-summary-all.csv'
      document.body.appendChild(link)
      link.click()
      link.remove()
      window.URL.revokeObjectURL(url)
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to export CSV.'))
    } finally {
      setExporting(false)
    }
  }

  return (
    <div className="space-y-5">
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Reports &amp; CSV Export</h2>
          <p className="text-sm text-slate-500">Preview and export employee directory and finalized payroll summaries.</p>
        </div>
        <button type="button" disabled={exporting || loading} onClick={exportCsv} className="btn-primary">
          <Download className="h-4 w-4" />
          {exporting ? 'Exporting...' : 'Export CSV'}
        </button>
      </div>

      {error && (
        <div className="flex items-center gap-2 rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
          <AlertCircle className="h-4 w-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {/* Tabs */}
      <div className="flex gap-2 border-b border-slate-200">
        <button
          type="button"
          onClick={() => setTab('employees')}
          className={`inline-flex items-center gap-2 border-b-2 px-4 py-2.5 text-sm font-medium transition ${
            tab === 'employees'
              ? 'border-brand-600 text-brand-700'
              : 'border-transparent text-slate-500 hover:text-slate-800'
          }`}
        >
          <Users className="h-4 w-4" />
          Employee List
        </button>
        <button
          type="button"
          onClick={() => setTab('payroll')}
          className={`inline-flex items-center gap-2 border-b-2 px-4 py-2.5 text-sm font-medium transition ${
            tab === 'payroll'
              ? 'border-brand-600 text-brand-700'
              : 'border-transparent text-slate-500 hover:text-slate-800'
          }`}
        >
          <FileBarChart2 className="h-4 w-4" />
          Payroll Summary
        </button>
      </div>

      {tab === 'payroll' && (
        <div className="card flex flex-wrap items-center justify-between gap-3 p-4">
          <span className="text-sm font-medium text-slate-700">Filter by Period (optional)</span>
          <div className="flex items-center gap-2">
            <select
              value={filterMonth}
              onChange={(e) => setFilterMonth(e.target.value)}
              className="input-field w-36"
            >
              <option value="">All Months</option>
              {MONTHS.map((m, idx) => (
                <option key={m} value={idx + 1}>
                  {m}
                </option>
              ))}
            </select>
            <input
              type="number"
              min={2020}
              max={2035}
              placeholder="Year"
              value={filterYear}
              onChange={(e) => setFilterYear(e.target.value)}
              className="input-field w-24"
            />
          </div>
        </div>
      )}

      {tab === 'employees' ? (
        <div className="card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-left text-xs">
              <thead className="bg-slate-50 font-semibold uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Code</th>
                  <th className="px-4 py-3">Name</th>
                  <th className="px-4 py-3">Email</th>
                  <th className="px-4 py-3">Department</th>
                  <th className="px-4 py-3">Designation</th>
                  <th className="px-4 py-3">Joined</th>
                  <th className="px-4 py-3">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 bg-white">
                {loading ? (
                  <tr><td colSpan={7} className="px-5 py-10 text-center text-slate-400">Loading...</td></tr>
                ) : employees.length === 0 ? (
                  <tr><td colSpan={7} className="px-5 py-10 text-center text-slate-400">No employees found.</td></tr>
                ) : (
                  employees.map((e) => (
                    <tr key={e.id}>
                      <td className="whitespace-nowrap px-4 py-2.5 font-mono font-semibold text-brand-700">{e.employeeCode}</td>
                      <td className="whitespace-nowrap px-4 py-2.5 font-medium text-slate-900">{e.fullName}</td>
                      <td className="whitespace-nowrap px-4 py-2.5 text-slate-600">{e.email}</td>
                      <td className="whitespace-nowrap px-4 py-2.5 text-slate-600">{e.departmentName}</td>
                      <td className="whitespace-nowrap px-4 py-2.5 text-slate-600">{e.designationTitle}</td>
                      <td className="whitespace-nowrap px-4 py-2.5 text-slate-500">{e.dateOfJoining}</td>
                      <td className="whitespace-nowrap px-4 py-2.5 font-medium text-slate-700">{e.status}</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      ) : (
        <div className="card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-left text-xs">
              <thead className="bg-slate-50 font-semibold uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Period</th>
                  <th className="px-4 py-3">Employee</th>
                  <th className="px-3 py-3 text-right">Gross</th>
                  <th className="px-3 py-3 text-right">LOP</th>
                  <th className="px-3 py-3 text-right">Deductions</th>
                  <th className="px-3 py-3 text-right">Net Pay</th>
                  <th className="px-4 py-3 text-right">Employer Contrib.</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 bg-white">
                {loading ? (
                  <tr><td colSpan={7} className="px-5 py-10 text-center text-slate-400">Loading...</td></tr>
                ) : payroll.length === 0 ? (
                  <tr><td colSpan={7} className="px-5 py-10 text-center text-slate-400">No finalized payroll records found.</td></tr>
                ) : (
                  payroll.map((p) => (
                    <tr key={p.id}>
                      <td className="whitespace-nowrap px-4 py-2.5 font-medium text-slate-700">
                        {MONTHS[p.payMonth - 1]} {p.payYear}
                      </td>
                      <td className="whitespace-nowrap px-4 py-2.5">
                        <span className="font-medium text-slate-900">{p.empName}</span>{' '}
                        <span className="font-mono text-slate-400">({p.empCode})</span>
                      </td>
                      <td className="whitespace-nowrap px-3 py-2.5 text-right text-slate-700">{inr(p.grossPay)}</td>
                      <td className="whitespace-nowrap px-3 py-2.5 text-right text-amber-700">{inr(p.lopAmount)}</td>
                      <td className="whitespace-nowrap px-3 py-2.5 text-right text-rose-600">{inr(p.totalDeductions)}</td>
                      <td className="whitespace-nowrap px-3 py-2.5 text-right font-bold text-emerald-700">{inr(p.netPay)}</td>
                      <td className="whitespace-nowrap px-4 py-2.5 text-right text-indigo-700">{inr(p.totalEmployerContributions)}</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  )
}
