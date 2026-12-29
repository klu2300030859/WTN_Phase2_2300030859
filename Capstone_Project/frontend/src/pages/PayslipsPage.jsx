import { useCallback, useEffect, useState } from 'react'
import { AlertCircle, Download, Eye, FileText, Lock } from 'lucide-react'
import api, { extractErrorMessage } from '../api/client'
import { useAuth } from '../context/AuthContext'
import Modal from '../components/Modal'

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

export default function PayslipsPage() {
  const { user } = useAuth()
  const isEmployee = user?.role === 'EMPLOYEE'

  const [payslips, setPayslips] = useState([])
  const [filterYear, setFilterYear] = useState('')
  const [filterMonth, setFilterMonth] = useState('')
  const [selected, setSelected] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [downloadingId, setDownloadingId] = useState(null)

  const loadPayslips = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      if (isEmployee) {
        const { data } = await api.get('/payslips/me')
        setPayslips(data)
      } else {
        const params = {}
        if (filterYear && filterMonth) {
          params.year = Number(filterYear)
          params.month = Number(filterMonth)
        }
        const { data } = await api.get('/payslips', { params })
        setPayslips(data)
      }
    } catch (err) {
      setError(extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [isEmployee, filterYear, filterMonth])

  useEffect(() => {
    loadPayslips()
  }, [loadPayslips])

  const downloadPdf = async (slip) => {
    setDownloadingId(slip.id)
    setError('')
    try {
      const response = await api.get(`/payslips/${slip.id}/pdf`, { responseType: 'blob' })
      const blob = new Blob([response.data], { type: 'application/pdf' })
      const url = window.URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = `payslip-${slip.empCode}-${slip.payYear}-${String(slip.payMonth).padStart(2, '0')}.pdf`
      document.body.appendChild(link)
      link.click()
      link.remove()
      window.URL.revokeObjectURL(url)
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to download PDF payslip.'))
    } finally {
      setDownloadingId(null)
    }
  }

  return (
    <div className="space-y-5">
      <div>
        <h2 className="text-xl font-bold text-slate-900">Payslips</h2>
        <p className="text-sm text-slate-500">
          {isEmployee
            ? 'View and download your finalized monthly payslips as PDF.'
            : 'Browse finalized employee payslips and export PDFs.'}
        </p>
      </div>

      {error && (
        <div className="flex items-center gap-2 rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
          <AlertCircle className="h-4 w-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {!isEmployee && (
        <div className="card flex flex-wrap items-center justify-between gap-3 p-4">
          <span className="text-sm font-medium text-slate-700">Filter by Period (optional)</span>
          <div className="flex flex-wrap items-center gap-2">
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

      <div className="card overflow-hidden">
        <div className="overflow-x-auto">
          <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
            <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-5 py-3">Period</th>
                {!isEmployee && <th className="px-4 py-3">Employee</th>}
                <th className="px-4 py-3 text-right">Gross</th>
                <th className="px-4 py-3 text-right">LOP + Deductions</th>
                <th className="px-4 py-3 text-right">Net Pay</th>
                <th className="px-4 py-3 text-right">Employer Contrib.</th>
                <th className="px-5 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 bg-white">
              {loading ? (
                <tr>
                  <td colSpan={isEmployee ? 6 : 7} className="px-5 py-10 text-center text-slate-400">
                    Loading payslips...
                  </td>
                </tr>
              ) : payslips.length === 0 ? (
                <tr>
                  <td colSpan={isEmployee ? 6 : 7} className="px-5 py-10 text-center text-slate-400">
                    No finalized payslips available yet.
                  </td>
                </tr>
              ) : (
                payslips.map((p) => (
                  <tr key={p.id} className="hover:bg-slate-50/70">
                    <td className="whitespace-nowrap px-5 py-3.5">
                      <span className="inline-flex items-center gap-1.5 font-semibold text-slate-900">
                        <FileText className="h-4 w-4 text-brand-600" />
                        {MONTHS[p.payMonth - 1]} {p.payYear}
                      </span>
                    </td>
                    {!isEmployee && (
                      <td className="whitespace-nowrap px-4 py-3.5">
                        <p className="font-medium text-slate-900">{p.empName}</p>
                        <p className="text-xs text-slate-500">
                          <span className="font-mono">{p.empCode}</span> • {p.departmentName}
                        </p>
                      </td>
                    )}
                    <td className="whitespace-nowrap px-4 py-3.5 text-right text-slate-700">
                      {inr(p.grossPay)}
                    </td>
                    <td className="whitespace-nowrap px-4 py-3.5 text-right text-rose-600">
                      {inr(Number(p.lopAmount) + Number(p.totalDeductions))}
                    </td>
                    <td className="whitespace-nowrap px-4 py-3.5 text-right font-bold text-emerald-700">
                      {inr(p.netPay)}
                    </td>
                    <td className="whitespace-nowrap px-4 py-3.5 text-right text-indigo-700">
                      {inr(p.totalEmployerContributions)}
                    </td>
                    <td className="whitespace-nowrap px-5 py-3.5 text-right">
                      <div className="inline-flex items-center gap-1.5">
                        <button
                          type="button"
                          onClick={() => setSelected(p)}
                          className="btn-secondary px-2.5 py-1 text-xs"
                        >
                          <Eye className="h-3.5 w-3.5" /> View
                        </button>
                        <button
                          type="button"
                          disabled={downloadingId === p.id}
                          onClick={() => downloadPdf(p)}
                          className="btn-primary px-2.5 py-1 text-xs"
                        >
                          <Download className="h-3.5 w-3.5" />
                          {downloadingId === p.id ? 'Generating...' : 'PDF'}
                        </button>
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Payslip Detail Modal */}
      <Modal
        open={!!selected}
        title={selected ? `Payslip — ${MONTHS[selected.payMonth - 1]} ${selected.payYear}` : ''}
        onClose={() => setSelected(null)}
        maxWidth="max-w-2xl"
      >
        {selected && (
          <div className="space-y-5">
            <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl bg-slate-900 p-4 text-white">
              <div>
                <p className="text-base font-bold">{selected.empName}</p>
                <p className="text-xs text-slate-300">
                  {selected.empCode} • {selected.designationTitle} • {selected.departmentName}
                </p>
              </div>
              <span className="inline-flex items-center gap-1 rounded-full bg-emerald-500/20 px-2.5 py-1 text-xs font-semibold text-emerald-300">
                <Lock className="h-3 w-3" /> Finalized Snapshot
              </span>
            </div>

            <div className="grid grid-cols-2 gap-3 text-xs sm:grid-cols-4">
              <Meta label="Working Days" value={selected.workingDays} />
              <Meta label="Present Days" value={selected.presentDays} />
              <Meta label="Unpaid Leave" value={`${selected.unpaidLeaveDays} day(s)`} />
              <Meta label="PF Wage Used" value={inr(selected.pfWageUsed)} />
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div className="rounded-xl border border-slate-200 p-4">
                <h4 className="mb-2 text-xs font-semibold uppercase tracking-wide text-slate-500">Earnings</h4>
                <Line label="Basic Pay" value={inr(selected.basicPay)} />
                <Line label="HRA" value={inr(selected.hra)} />
                <Line label="DA" value={inr(selected.da)} />
                <Line label="Allowances" value={inr(selected.allowances)} />
                <Line label="Gross Earnings" value={inr(selected.grossPay)} bold />
              </div>
              <div className="rounded-xl border border-slate-200 p-4">
                <h4 className="mb-2 text-xs font-semibold uppercase tracking-wide text-slate-500">Deductions</h4>
                <Line label="Loss of Pay (LOP)" value={inr(selected.lopAmount)} />
                <Line label="PF (Employee)" value={inr(selected.employeePf)} />
                <Line label="ESI (Employee)" value={inr(selected.employeeEsi)} />
                <Line label="Professional Tax" value={inr(selected.professionalTax)} />
                <Line label="TDS" value={inr(selected.tds)} />
                <Line
                  label="Total Deductions + LOP"
                  value={inr(Number(selected.lopAmount) + Number(selected.totalDeductions))}
                  bold
                />
              </div>
            </div>

            <div className="flex items-center justify-between rounded-xl border border-emerald-200 bg-emerald-50 px-5 py-4">
              <span className="text-sm font-semibold text-emerald-800">Net Payable</span>
              <span className="text-2xl font-bold text-emerald-700">{inr(selected.netPay)}</span>
            </div>

            <div className="rounded-xl border border-indigo-100 bg-indigo-50/50 p-4">
              <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-indigo-700">
                Employer Contributions (Not deducted from Net Pay)
              </p>
              <div className="grid grid-cols-3 gap-2 text-center text-sm">
                <div>
                  <p className="text-xs text-slate-500">Employer PF</p>
                  <p className="font-semibold text-slate-900">{inr(selected.employerPf)}</p>
                </div>
                <div>
                  <p className="text-xs text-slate-500">Employer ESI</p>
                  <p className="font-semibold text-slate-900">{inr(selected.employerEsi)}</p>
                </div>
                <div>
                  <p className="text-xs text-slate-500">Total</p>
                  <p className="font-bold text-indigo-700">{inr(selected.totalEmployerContributions)}</p>
                </div>
              </div>
            </div>

            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setSelected(null)} className="btn-secondary">
                Close
              </button>
              <button
                type="button"
                disabled={downloadingId === selected.id}
                onClick={() => downloadPdf(selected)}
                className="btn-primary"
              >
                <Download className="h-4 w-4" />
                {downloadingId === selected.id ? 'Generating...' : 'Download PDF'}
              </button>
            </div>
          </div>
        )}
      </Modal>
    </div>
  )
}

function Meta({ label, value }) {
  return (
    <div className="rounded-lg bg-slate-50 px-3 py-2">
      <p className="text-[11px] text-slate-500">{label}</p>
      <p className="font-semibold text-slate-900">{value}</p>
    </div>
  )
}

function Line({ label, value, bold }) {
  return (
    <div className={`flex justify-between py-1 text-sm ${bold ? 'mt-1 border-t border-slate-200 pt-2 font-bold text-slate-900' : 'text-slate-600'}`}>
      <span>{label}</span>
      <span>{value}</span>
    </div>
  )
}
