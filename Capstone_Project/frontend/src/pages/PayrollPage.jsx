import { useCallback, useEffect, useState } from 'react'
import {
  AlertCircle,
  CheckCircle2,
  Eye,
  Lock,
  Pencil,
  Play,
  Trash2,
  Wallet,
} from 'lucide-react'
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

export default function PayrollPage() {
  const { user } = useAuth()
  const isHr = user?.role === 'HR'

  const now = new Date()
  const [tab, setTab] = useState('runs')
  const [runs, setRuns] = useState([])
  const [salaries, setSalaries] = useState([])
  const [selectedRun, setSelectedRun] = useState(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [feedback, setFeedback] = useState({ type: '', message: '' })

  const [runOpen, setRunOpen] = useState(false)
  const [runMonth, setRunMonth] = useState(now.getMonth() + 1)
  const [runYear, setRunYear] = useState(now.getFullYear())
  const [runError, setRunError] = useState('')

  const [salaryTarget, setSalaryTarget] = useState(null)
  const [salaryForm, setSalaryForm] = useState({
    basicPay: '',
    hra: '',
    da: '',
    allowances: '',
    effectiveFrom: now.toISOString().slice(0, 10),
  })
  const [salaryError, setSalaryError] = useState('')

  const [finalizeTarget, setFinalizeTarget] = useState(null)

  const showToast = (type, message) => {
    setFeedback({ type, message })
    setTimeout(() => setFeedback({ type: '', message: '' }), 4500)
  }

  const loadRuns = useCallback(async () => {
    const { data } = await api.get('/payroll/runs')
    setRuns(data)
  }, [])

  const loadSalaries = useCallback(async () => {
    const { data } = await api.get('/payroll/salaries')
    setSalaries(data)
  }, [])

  const refresh = useCallback(async () => {
    setLoading(true)
    try {
      await Promise.all([loadRuns(), loadSalaries()])
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [loadRuns, loadSalaries])

  useEffect(() => {
    refresh()
  }, [refresh])

  const openRunDetails = async (runId) => {
    try {
      const { data } = await api.get(`/payroll/runs/${runId}`)
      setSelectedRun(data)
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    }
  }

  const handleGenerate = async (e) => {
    e.preventDefault()
    setRunError('')
    setSaving(true)
    try {
      const { data } = await api.post('/payroll/runs', {
        month: Number(runMonth),
        year: Number(runYear),
      })
      setRunOpen(false)
      setSelectedRun(data)
      showToast('success', `Draft payroll generated for ${MONTHS[runMonth - 1]} ${runYear}.`)
      loadRuns()
    } catch (err) {
      setRunError(extractErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const handleFinalize = async () => {
    if (!finalizeTarget) return
    setSaving(true)
    try {
      const { data } = await api.post(`/payroll/runs/${finalizeTarget.id}/finalize`)
      setFinalizeTarget(null)
      setSelectedRun(data)
      showToast('success', `Payroll for ${MONTHS[data.payMonth - 1]} ${data.payYear} finalized and locked.`)
      loadRuns()
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const handleDeleteDraft = async (run) => {
    try {
      await api.delete(`/payroll/runs/${run.id}`)
      if (selectedRun?.id === run.id) setSelectedRun(null)
      showToast('success', `Draft payroll for ${MONTHS[run.payMonth - 1]} ${run.payYear} deleted.`)
      loadRuns()
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    }
  }

  const openEditSalary = (s) => {
    setSalaryTarget(s)
    setSalaryForm({
      basicPay: s.basicPay || '',
      hra: s.hra ?? '0',
      da: s.da ?? '0',
      allowances: s.allowances ?? '0',
      effectiveFrom: s.effectiveFrom || now.toISOString().slice(0, 10),
    })
    setSalaryError('')
  }

  const submitSalary = async (e) => {
    e.preventDefault()
    setSalaryError('')
    setSaving(true)
    try {
      await api.put(`/payroll/salaries/${salaryTarget.employeeId}`, {
        basicPay: Number(salaryForm.basicPay),
        hra: Number(salaryForm.hra || 0),
        da: Number(salaryForm.da || 0),
        allowances: Number(salaryForm.allowances || 0),
        effectiveFrom: salaryForm.effectiveFrom,
      })
      setSalaryTarget(null)
      showToast('success', `Updated salary structure for ${salaryTarget.employeeName}.`)
      loadSalaries()
    } catch (err) {
      setSalaryError(extractErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="space-y-5">
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Payroll</h2>
          <p className="text-sm text-slate-500">
            Manage salary structures and run monthly payroll.{!isHr && ' (Read-only for Admin)'}
          </p>
        </div>
        {isHr && tab === 'runs' && (
          <button
            type="button"
            onClick={() => {
              setRunError('')
              setRunOpen(true)
            }}
            className="btn-primary"
          >
            <Play className="h-4 w-4" />
            Run Monthly Payroll
          </button>
        )}
      </div>

      {feedback.message && (
        <div
          className={`flex items-center gap-2 rounded-lg border px-4 py-3 text-sm ${
            feedback.type === 'success'
              ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
              : 'border-rose-200 bg-rose-50 text-rose-700'
          }`}
        >
          {feedback.type === 'success' ? (
            <CheckCircle2 className="h-4 w-4 shrink-0" />
          ) : (
            <AlertCircle className="h-4 w-4 shrink-0" />
          )}
          <span>{feedback.message}</span>
        </div>
      )}

      {/* Tabs */}
      <div className="flex gap-2 border-b border-slate-200">
        <button
          type="button"
          onClick={() => setTab('runs')}
          className={`border-b-2 px-4 py-2.5 text-sm font-medium transition ${
            tab === 'runs' ? 'border-brand-600 text-brand-700' : 'border-transparent text-slate-500 hover:text-slate-800'
          }`}
        >
          Monthly Payroll Runs
        </button>
        <button
          type="button"
          onClick={() => setTab('salaries')}
          className={`border-b-2 px-4 py-2.5 text-sm font-medium transition ${
            tab === 'salaries' ? 'border-brand-600 text-brand-700' : 'border-transparent text-slate-500 hover:text-slate-800'
          }`}
        >
          Salary Structures
        </button>
      </div>

      {/* Runs Tab */}
      {tab === 'runs' && (
        <div className="space-y-5">
          <div className="card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
                <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className="px-5 py-3">Period</th>
                    <th className="px-4 py-3">Status</th>
                    <th className="px-4 py-3 text-center">Employees</th>
                    <th className="px-4 py-3 text-right">Total Gross</th>
                    <th className="px-4 py-3 text-right">Deductions</th>
                    <th className="px-4 py-3 text-right">Net Pay</th>
                    <th className="px-4 py-3 text-right">Employer Contrib.</th>
                    <th className="px-5 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 bg-white">
                  {loading ? (
                    <tr><td colSpan={8} className="px-5 py-10 text-center text-slate-400">Loading payroll runs...</td></tr>
                  ) : runs.length === 0 ? (
                    <tr><td colSpan={8} className="px-5 py-10 text-center text-slate-400">No payroll runs yet.</td></tr>
                  ) : (
                    runs.map((r) => (
                      <tr key={r.id} className="hover:bg-slate-50/70">
                        <td className="whitespace-nowrap px-5 py-3.5 font-semibold text-slate-900">
                          {MONTHS[r.payMonth - 1]} {r.payYear}
                        </td>
                        <td className="whitespace-nowrap px-4 py-3.5">
                          <span
                            className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1 ring-inset ${
                              r.status === 'FINALIZED'
                                ? 'bg-emerald-50 text-emerald-700 ring-emerald-600/20'
                                : 'bg-amber-50 text-amber-700 ring-amber-600/20'
                            }`}
                          >
                            {r.status === 'FINALIZED' && <Lock className="h-3 w-3" />}
                            {r.status}
                          </span>
                        </td>
                        <td className="px-4 py-3.5 text-center text-slate-700">{r.totalEmployees}</td>
                        <td className="whitespace-nowrap px-4 py-3.5 text-right text-slate-700">{inr(r.totalGross)}</td>
                        <td className="whitespace-nowrap px-4 py-3.5 text-right text-rose-600">{inr(r.totalDeductions)}</td>
                        <td className="whitespace-nowrap px-4 py-3.5 text-right font-semibold text-emerald-700">{inr(r.totalNet)}</td>
                        <td className="whitespace-nowrap px-4 py-3.5 text-right text-indigo-700">{inr(r.totalEmployerContrib)}</td>
                        <td className="whitespace-nowrap px-5 py-3.5 text-right">
                          <div className="inline-flex items-center gap-1">
                            <button
                              type="button"
                              onClick={() => openRunDetails(r.id)}
                              className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-brand-700"
                              title="Inspect payslips"
                            >
                              <Eye className="h-4 w-4" />
                            </button>
                            {isHr && r.status === 'DRAFT' && (
                              <>
                                <button
                                  type="button"
                                  onClick={() => setFinalizeTarget(r)}
                                  className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-2.5 py-1 text-xs font-medium text-white hover:bg-emerald-700"
                                >
                                  <Lock className="h-3 w-3" /> Finalize
                                </button>
                                <button
                                  type="button"
                                  onClick={() => handleDeleteDraft(r)}
                                  className="rounded-lg p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600"
                                  title="Delete draft"
                                >
                                  <Trash2 className="h-4 w-4" />
                                </button>
                              </>
                            )}
                          </div>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>

          {selectedRun && (
            <div className="card overflow-hidden">
              <div className="flex flex-col justify-between gap-2 border-b border-slate-100 px-5 py-4 sm:flex-row sm:items-center">
                <div>
                  <h3 className="flex items-center gap-2 text-base font-semibold text-slate-900">
                    <Wallet className="h-4 w-4 text-brand-600" />
                    Breakdown: {MONTHS[selectedRun.payMonth - 1]} {selectedRun.payYear} ({selectedRun.status})
                  </h3>
                  <p className="text-xs text-slate-500">
                    Employer contributions (PF + ESI) are shown separately and are NOT deducted from Net Pay.
                  </p>
                </div>
                <button type="button" onClick={() => setSelectedRun(null)} className="btn-secondary text-xs">
                  Close Breakdown
                </button>
              </div>
              <div className="overflow-x-auto">
                <table className="min-w-full divide-y divide-slate-200 text-left text-xs">
                  <thead className="bg-slate-50 font-semibold uppercase text-slate-500">
                    <tr>
                      <th className="px-4 py-2.5">Employee</th>
                      <th className="px-3 py-2.5 text-right">Gross</th>
                      <th className="px-3 py-2.5 text-right">LOP</th>
                      <th className="px-3 py-2.5 text-right">PF (Emp)</th>
                      <th className="px-3 py-2.5 text-right">ESI (Emp)</th>
                      <th className="px-3 py-2.5 text-right">PT</th>
                      <th className="px-3 py-2.5 text-right">TDS</th>
                      <th className="px-3 py-2.5 text-right">Net Pay</th>
                      <th className="px-4 py-2.5 text-right">Employer PF+ESI</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 bg-white">
                    {selectedRun.payslips?.map((p) => (
                      <tr key={p.id}>
                        <td className="whitespace-nowrap px-4 py-2.5">
                          <p className="font-medium text-slate-900">{p.empName}</p>
                          <p className="font-mono text-[11px] text-slate-500">{p.empCode}</p>
                        </td>
                        <td className="whitespace-nowrap px-3 py-2.5 text-right text-slate-700">{inr(p.grossPay)}</td>
                        <td className="whitespace-nowrap px-3 py-2.5 text-right text-amber-700">
                          {Number(p.lopAmount) > 0 ? `${inr(p.lopAmount)} (${p.unpaidLeaveDays}d)` : '—'}
                        </td>
                        <td className="whitespace-nowrap px-3 py-2.5 text-right text-slate-600">{inr(p.employeePf)}</td>
                        <td className="whitespace-nowrap px-3 py-2.5 text-right text-slate-600">{inr(p.employeeEsi)}</td>
                        <td className="whitespace-nowrap px-3 py-2.5 text-right text-slate-600">{inr(p.professionalTax)}</td>
                        <td className="whitespace-nowrap px-3 py-2.5 text-right text-slate-600">{inr(p.tds)}</td>
                        <td className="whitespace-nowrap px-3 py-2.5 text-right font-bold text-emerald-700">{inr(p.netPay)}</td>
                        <td className="whitespace-nowrap px-4 py-2.5 text-right font-medium text-indigo-700">
                          {inr(p.totalEmployerContributions)}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </div>
      )}

      {/* Salary Structures Tab */}
      {tab === 'salaries' && (
        <div className="card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
              <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-5 py-3">Employee</th>
                  <th className="px-4 py-3 text-right">Basic</th>
                  <th className="px-4 py-3 text-right">HRA</th>
                  <th className="px-4 py-3 text-right">DA</th>
                  <th className="px-4 py-3 text-right">Allowances</th>
                  <th className="px-4 py-3 text-right">Gross Pay</th>
                  {isHr && <th className="px-5 py-3 text-right">Edit</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 bg-white">
                {salaries.map((s) => (
                  <tr key={s.employeeId} className="hover:bg-slate-50/70">
                    <td className="whitespace-nowrap px-5 py-3">
                      <p className="font-medium text-slate-900">{s.employeeName}</p>
                      <p className="text-xs text-slate-500">
                        <span className="font-mono">{s.employeeCode}</span> • {s.departmentName}
                      </p>
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-right text-slate-700">
                      {s.configured ? inr(s.basicPay) : '—'}
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-right text-slate-600">
                      {s.configured ? inr(s.hra) : '—'}
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-right text-slate-600">
                      {s.configured ? inr(s.da) : '—'}
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-right text-slate-600">
                      {s.configured ? inr(s.allowances) : '—'}
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-right font-semibold text-slate-900">
                      {s.configured ? inr(s.grossPay) : <span className="text-xs text-amber-600">Not set</span>}
                    </td>
                    {isHr && (
                      <td className="whitespace-nowrap px-5 py-3 text-right">
                        <button
                          type="button"
                          onClick={() => openEditSalary(s)}
                          className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-brand-700"
                          title="Edit salary structure"
                        >
                          <Pencil className="h-4 w-4" />
                        </button>
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Generate Payroll Modal */}
      <Modal open={runOpen} title="Generate Monthly Payroll (Draft)" onClose={() => setRunOpen(false)}>
        <form onSubmit={handleGenerate} className="space-y-4">
          {runError && (
            <div className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
              {runError}
            </div>
          )}
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="label">Month</label>
              <select
                value={runMonth}
                onChange={(e) => setRunMonth(Number(e.target.value))}
                className="input-field"
              >
                {MONTHS.map((m, i) => (
                  <option key={m} value={i + 1}>
                    {m}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="label">Year</label>
              <input
                type="number"
                required
                min={2020}
                max={2035}
                value={runYear}
                onChange={(e) => setRunYear(Number(e.target.value))}
                className="input-field"
              />
            </div>
          </div>
          <p className="text-xs text-slate-500">
            Calculates Gross, approved unpaid leave LOP, PF, ESI, PT, TDS, and Employer Contributions for all active employees with configured salaries. Duplicate runs for the same month are blocked.
          </p>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setRunOpen(false)} className="btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={saving} className="btn-primary">
              {saving ? 'Calculating...' : 'Generate Draft'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Finalize Confirmation Modal */}
      <Modal
        open={!!finalizeTarget}
        title="Finalize & Lock Payroll"
        onClose={() => setFinalizeTarget(null)}
      >
        {finalizeTarget && (
          <div className="space-y-4">
            <p className="text-sm text-slate-700">
              Are you sure you want to finalize payroll for{' '}
              <strong>
                {MONTHS[finalizeTarget.payMonth - 1]} {finalizeTarget.payYear}
              </strong>
              ?
            </p>
            <div className="rounded-lg border border-amber-200 bg-amber-50 p-3 text-xs text-amber-800">
              Once finalized, payslips become <strong>locked snapshots</strong> and visible to employees. Later edits to salaries or tax settings will not alter them, and this run cannot be deleted.
            </div>
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setFinalizeTarget(null)} className="btn-secondary">
                Cancel
              </button>
              <button type="button" disabled={saving} onClick={handleFinalize} className="btn-primary">
                <Lock className="h-4 w-4" />
                {saving ? 'Finalizing...' : 'Confirm Finalize'}
              </button>
            </div>
          </div>
        )}
      </Modal>

      {/* Edit Salary Structure Modal */}
      <Modal
        open={!!salaryTarget}
        title={salaryTarget ? `Salary: ${salaryTarget.employeeName}` : ''}
        onClose={() => setSalaryTarget(null)}
      >
        <form onSubmit={submitSalary} className="space-y-4">
          {salaryError && (
            <div className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
              {salaryError}
            </div>
          )}
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="label">Basic Pay (₹)</label>
              <input
                type="number"
                required
                min="0.01"
                step="0.01"
                value={salaryForm.basicPay}
                onChange={(e) => setSalaryForm({ ...salaryForm, basicPay: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label">HRA (₹)</label>
              <input
                type="number"
                required
                min="0"
                step="0.01"
                value={salaryForm.hra}
                onChange={(e) => setSalaryForm({ ...salaryForm, hra: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label">DA (₹)</label>
              <input
                type="number"
                required
                min="0"
                step="0.01"
                value={salaryForm.da}
                onChange={(e) => setSalaryForm({ ...salaryForm, da: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label">Allowances (₹)</label>
              <input
                type="number"
                required
                min="0"
                step="0.01"
                value={salaryForm.allowances}
                onChange={(e) => setSalaryForm({ ...salaryForm, allowances: e.target.value })}
                className="input-field"
              />
            </div>
          </div>
          <div>
            <label className="label">Effective From</label>
            <input
              type="date"
              required
              value={salaryForm.effectiveFrom}
              onChange={(e) => setSalaryForm({ ...salaryForm, effectiveFrom: e.target.value })}
              className="input-field"
            />
          </div>
          <div className="rounded-lg bg-slate-50 px-3 py-2 text-xs text-slate-600">
            Estimated Monthly Gross:{' '}
            <strong className="text-slate-900">
              {inr(
                Number(salaryForm.basicPay || 0) +
                  Number(salaryForm.hra || 0) +
                  Number(salaryForm.da || 0) +
                  Number(salaryForm.allowances || 0)
              )}
            </strong>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setSalaryTarget(null)} className="btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={saving} className="btn-primary">
              {saving ? 'Saving...' : 'Save Salary'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  )
}
