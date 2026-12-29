import { useCallback, useEffect, useState } from 'react'
import { AlertCircle, CalendarCheck, CheckCircle2, Eye, Save, Users } from 'lucide-react'
import api, { extractErrorMessage } from '../api/client'
import { useAuth } from '../context/AuthContext'
import Modal from '../components/Modal'

const STATUS_OPTIONS = ['PRESENT', 'ABSENT', 'HALF_DAY', 'LEAVE', 'HOLIDAY']

const STATUS_BADGE = {
  PRESENT: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  ABSENT: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  HALF_DAY: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  LEAVE: 'bg-sky-50 text-sky-700 ring-sky-600/20',
  HOLIDAY: 'bg-purple-50 text-purple-700 ring-purple-600/20',
}

const MONTHS = [
  'January', 'February', 'March', 'April', 'May', 'June',
  'July', 'August', 'September', 'October', 'November', 'December',
]

export default function AttendancePage() {
  const { user } = useAuth()
  const isEmployee = user?.role === 'EMPLOYEE'
  const isHr = user?.role === 'HR'

  const now = new Date()
  const [tab, setTab] = useState(isEmployee ? 'my' : 'daily')
  const [selectedDate, setSelectedDate] = useState(now.toISOString().slice(0, 10))
  const [year, setYear] = useState(now.getFullYear())
  const [month, setMonth] = useState(now.getMonth() + 1)

  const [dailyRows, setDailyRows] = useState([])
  const [summaryRows, setSummaryRows] = useState([])
  const [mySummary, setMySummary] = useState(null)
  const [myRecords, setMyRecords] = useState([])

  const [detailTarget, setDetailTarget] = useState(null)
  const [detailRecords, setDetailRecords] = useState([])

  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [feedback, setFeedback] = useState({ type: '', message: '' })

  const showToast = (type, message) => {
    setFeedback({ type, message })
    setTimeout(() => setFeedback({ type: '', message: '' }), 4000)
  }

  const loadDaily = useCallback(async () => {
    setLoading(true)
    try {
      const { data } = await api.get('/attendance/daily', { params: { date: selectedDate } })
      setDailyRows(
        data.map((r) => ({
          ...r,
          status: r.status || 'PRESENT',
          checkIn: r.checkIn ? r.checkIn.slice(0, 5) : '',
          checkOut: r.checkOut ? r.checkOut.slice(0, 5) : '',
          remarks: r.remarks || '',
          marked: !!r.id,
        }))
      )
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [selectedDate])

  const loadSummary = useCallback(async () => {
    setLoading(true)
    try {
      const { data } = await api.get('/attendance/summary', { params: { year, month } })
      setSummaryRows(data)
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [year, month])

  const loadMy = useCallback(async () => {
    setLoading(true)
    try {
      const [sumRes, recRes] = await Promise.all([
        api.get('/attendance/summary/me', { params: { year, month } }),
        api.get('/attendance/me', { params: { year, month } }),
      ])
      setMySummary(sumRes.data)
      setMyRecords(recRes.data)
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [year, month])

  useEffect(() => {
    if (isEmployee || tab === 'my') {
      loadMy()
    } else if (tab === 'daily') {
      loadDaily()
    } else {
      loadSummary()
    }
  }, [isEmployee, tab, loadMy, loadDaily, loadSummary])

  const updateRow = (empId, field, value) => {
    setDailyRows((prev) => prev.map((r) => (r.employeeId === empId ? { ...r, [field]: value } : r)))
  }

  const markAllPresent = () => {
    setDailyRows((prev) =>
      prev.map((r) => ({ ...r, status: 'PRESENT', checkIn: r.checkIn || '09:30', checkOut: r.checkOut || '18:30' }))
    )
  }

  const saveBulk = async () => {
    if (dailyRows.length === 0) return
    setSaving(true)
    try {
      const payload = {
        attendanceDate: selectedDate,
        entries: dailyRows.map((r) => ({
          employeeId: r.employeeId,
          status: r.status,
          checkIn: r.checkIn || null,
          checkOut: r.checkOut || null,
          remarks: r.remarks || null,
        })),
      }
      await api.post('/attendance/bulk', payload)
      showToast('success', `Saved attendance for ${selectedDate}.`)
      loadDaily()
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const openDetails = async (row) => {
    setDetailTarget(row)
    try {
      const { data } = await api.get(`/attendance/employee/${row.employeeId}`, { params: { year, month } })
      setDetailRecords(data)
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    }
  }

  const monthYearControls = (
    <div className="flex flex-wrap items-center gap-2">
      <select value={month} onChange={(e) => setMonth(Number(e.target.value))} className="input-field w-36">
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
        value={year}
        onChange={(e) => setYear(Number(e.target.value))}
        className="input-field w-24"
      />
    </div>
  )

  return (
    <div className="space-y-5">
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Attendance</h2>
          <p className="text-sm text-slate-500">
            {isEmployee
              ? 'View your daily attendance log and monthly summary.'
              : `Daily attendance sheet and monthly summaries.${!isHr ? ' (Read-only for Admin)' : ''}`}
          </p>
        </div>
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

      {!isEmployee && (
        <div className="flex gap-2 border-b border-slate-200">
          <button
            type="button"
            onClick={() => setTab('daily')}
            className={`inline-flex items-center gap-2 border-b-2 px-4 py-2.5 text-sm font-medium transition ${
              tab === 'daily'
                ? 'border-brand-600 text-brand-700'
                : 'border-transparent text-slate-500 hover:text-slate-800'
            }`}
          >
            <CalendarCheck className="h-4 w-4" />
            Daily Sheet
          </button>
          <button
            type="button"
            onClick={() => setTab('summary')}
            className={`inline-flex items-center gap-2 border-b-2 px-4 py-2.5 text-sm font-medium transition ${
              tab === 'summary'
                ? 'border-brand-600 text-brand-700'
                : 'border-transparent text-slate-500 hover:text-slate-800'
            }`}
          >
            <Users className="h-4 w-4" />
            Monthly Summary
          </button>
        </div>
      )}

      {/* Employee View */}
      {(isEmployee || tab === 'my') && (
        <div className="space-y-4">
          <div className="card flex items-center justify-between p-4">
            <span className="text-sm font-medium text-slate-700">Select Month</span>
            {monthYearControls}
          </div>

          {mySummary && (
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-5">
              <KpiCard label="Present" value={mySummary.presentDays} color="text-emerald-700" />
              <KpiCard label="Half Day" value={mySummary.halfDays} color="text-amber-700" />
              <KpiCard label="Absent" value={mySummary.absentDays} color="text-rose-700" />
              <KpiCard label="Leave" value={mySummary.leaveDays} color="text-sky-700" />
              <KpiCard label="Effective Days" value={mySummary.effectivePresentDays} color="text-brand-700" />
            </div>
          )}

          <div className="card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
                <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className="px-5 py-3">Date</th>
                    <th className="px-5 py-3">Status</th>
                    <th className="px-5 py-3">Check In</th>
                    <th className="px-5 py-3">Check Out</th>
                    <th className="px-5 py-3">Remarks</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 bg-white">
                  {loading ? (
                    <tr><td colSpan={5} className="px-5 py-8 text-center text-slate-400">Loading...</td></tr>
                  ) : myRecords.length === 0 ? (
                    <tr><td colSpan={5} className="px-5 py-8 text-center text-slate-400">No attendance records for this month.</td></tr>
                  ) : (
                    myRecords.map((r) => (
                      <tr key={r.id}>
                        <td className="whitespace-nowrap px-5 py-3 font-medium text-slate-800">{r.attendanceDate}</td>
                        <td className="whitespace-nowrap px-5 py-3">
                          <span className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium ring-1 ring-inset ${STATUS_BADGE[r.status]}`}>
                            {r.status}
                          </span>
                        </td>
                        <td className="whitespace-nowrap px-5 py-3 text-slate-600">{r.checkIn?.slice(0, 5) || '—'}</td>
                        <td className="whitespace-nowrap px-5 py-3 text-slate-600">{r.checkOut?.slice(0, 5) || '—'}</td>
                        <td className="px-5 py-3 text-slate-500">{r.remarks || '—'}</td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {/* Daily Sheet (Admin/HR) */}
      {!isEmployee && tab === 'daily' && (
        <div className="space-y-4">
          <div className="card flex flex-col justify-between gap-3 p-4 sm:flex-row sm:items-center">
            <div className="flex items-center gap-3">
              <label className="text-sm font-medium text-slate-700">Date:</label>
              <input
                type="date"
                value={selectedDate}
                onChange={(e) => setSelectedDate(e.target.value)}
                className="input-field w-44"
              />
            </div>
            {isHr && (
              <div className="flex flex-wrap gap-2">
                <button type="button" onClick={markAllPresent} className="btn-secondary text-xs">
                  Mark All Present
                </button>
                <button type="button" disabled={saving || dailyRows.length === 0} onClick={saveBulk} className="btn-primary text-xs">
                  <Save className="h-4 w-4" />
                  {saving ? 'Saving...' : 'Save Attendance'}
                </button>
              </div>
            )}
          </div>

          <div className="card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
                <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className="px-4 py-3">Employee</th>
                    <th className="px-4 py-3">Status</th>
                    <th className="px-4 py-3">Check In</th>
                    <th className="px-4 py-3">Check Out</th>
                    <th className="px-4 py-3">Remarks</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 bg-white">
                  {loading ? (
                    <tr><td colSpan={5} className="px-5 py-10 text-center text-slate-400">Loading daily sheet...</td></tr>
                  ) : dailyRows.length === 0 ? (
                    <tr><td colSpan={5} className="px-5 py-10 text-center text-slate-400">No active employees found.</td></tr>
                  ) : (
                    dailyRows.map((r) => (
                      <tr key={r.employeeId}>
                        <td className="whitespace-nowrap px-4 py-3">
                          <p className="font-medium text-slate-900">{r.employeeName}</p>
                          <p className="text-xs text-slate-500">
                            <span className="font-mono">{r.employeeCode}</span> • {r.departmentName}
                          </p>
                        </td>
                        <td className="whitespace-nowrap px-4 py-3">
                          {isHr ? (
                            <select
                              value={r.status}
                              onChange={(e) => updateRow(r.employeeId, 'status', e.target.value)}
                              className="input-field w-32 py-1.5 text-xs"
                            >
                              {STATUS_OPTIONS.map((opt) => (
                                <option key={opt} value={opt}>
                                  {opt}
                                </option>
                              ))}
                            </select>
                          ) : (
                            <span className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium ring-1 ring-inset ${r.marked ? STATUS_BADGE[r.status] : 'bg-slate-100 text-slate-500 ring-slate-300'}`}>
                              {r.marked ? r.status : 'UNMARKED'}
                            </span>
                          )}
                        </td>
                        <td className="whitespace-nowrap px-4 py-3">
                          <input
                            type="time"
                            disabled={!isHr}
                            value={r.checkIn}
                            onChange={(e) => updateRow(r.employeeId, 'checkIn', e.target.value)}
                            className="input-field w-28 py-1.5 text-xs"
                          />
                        </td>
                        <td className="whitespace-nowrap px-4 py-3">
                          <input
                            type="time"
                            disabled={!isHr}
                            value={r.checkOut}
                            onChange={(e) => updateRow(r.employeeId, 'checkOut', e.target.value)}
                            className="input-field w-28 py-1.5 text-xs"
                          />
                        </td>
                        <td className="px-4 py-3">
                          <input
                            type="text"
                            disabled={!isHr}
                            value={r.remarks}
                            onChange={(e) => updateRow(r.employeeId, 'remarks', e.target.value)}
                            placeholder="Optional note"
                            className="input-field min-w-[140px] py-1.5 text-xs"
                          />
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {/* Monthly Summary (Admin/HR) */}
      {!isEmployee && tab === 'summary' && (
        <div className="space-y-4">
          <div className="card flex items-center justify-between p-4">
            <span className="text-sm font-medium text-slate-700">Period</span>
            {monthYearControls}
          </div>

          <div className="card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
                <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className="px-5 py-3">Employee</th>
                    <th className="px-4 py-3">Department</th>
                    <th className="px-4 py-3 text-center">Present</th>
                    <th className="px-4 py-3 text-center">Half Day</th>
                    <th className="px-4 py-3 text-center">Absent</th>
                    <th className="px-4 py-3 text-center">Leave</th>
                    <th className="px-4 py-3 text-center">Effective</th>
                    <th className="px-4 py-3 text-right">Log</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 bg-white">
                  {loading ? (
                    <tr><td colSpan={8} className="px-5 py-10 text-center text-slate-400">Loading summary...</td></tr>
                  ) : summaryRows.length === 0 ? (
                    <tr><td colSpan={8} className="px-5 py-10 text-center text-slate-400">No employees found.</td></tr>
                  ) : (
                    summaryRows.map((s) => (
                      <tr key={s.employeeId} className="hover:bg-slate-50/70">
                        <td className="whitespace-nowrap px-5 py-3">
                          <p className="font-medium text-slate-900">{s.employeeName}</p>
                          <p className="font-mono text-xs text-slate-500">{s.employeeCode}</p>
                        </td>
                        <td className="whitespace-nowrap px-4 py-3 text-slate-600">{s.departmentName}</td>
                        <td className="px-4 py-3 text-center font-medium text-emerald-700">{s.presentDays}</td>
                        <td className="px-4 py-3 text-center text-amber-700">{s.halfDays}</td>
                        <td className="px-4 py-3 text-center text-rose-700">{s.absentDays}</td>
                        <td className="px-4 py-3 text-center text-sky-700">{s.leaveDays}</td>
                        <td className="px-4 py-3 text-center font-bold text-brand-700">{s.effectivePresentDays}</td>
                        <td className="px-4 py-3 text-right">
                          <button
                            type="button"
                            onClick={() => openDetails(s)}
                            className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-brand-700"
                            title="View daily records"
                          >
                            <Eye className="h-4 w-4" />
                          </button>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {/* Employee daily log modal */}
      <Modal
        open={!!detailTarget}
        title={detailTarget ? `${detailTarget.employeeName} — ${MONTHS[month - 1]} ${year}` : ''}
        onClose={() => setDetailTarget(null)}
        maxWidth="max-w-lg"
      >
        <div className="max-h-96 overflow-y-auto">
          {detailRecords.length === 0 ? (
            <p className="py-6 text-center text-sm text-slate-400">No attendance marked for this period.</p>
          ) : (
            <table className="min-w-full divide-y divide-slate-100 text-left text-xs">
              <thead className="text-slate-500">
                <tr>
                  <th className="py-2">Date</th>
                  <th className="py-2">Status</th>
                  <th className="py-2">In / Out</th>
                  <th className="py-2">Remarks</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {detailRecords.map((r) => (
                  <tr key={r.id}>
                    <td className="py-2 font-medium text-slate-800">{r.attendanceDate}</td>
                    <td className="py-2">
                      <span className={`inline-flex rounded-full px-2 py-0.5 font-medium ring-1 ring-inset ${STATUS_BADGE[r.status]}`}>
                        {r.status}
                      </span>
                    </td>
                    <td className="py-2 text-slate-600">
                      {r.checkIn ? `${r.checkIn.slice(0, 5)}–${r.checkOut?.slice(0, 5) || ''}` : '—'}
                    </td>
                    <td className="py-2 text-slate-500">{r.remarks || '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </Modal>
    </div>
  )
}

function KpiCard({ label, value, color }) {
  return (
    <div className="card p-4 text-center">
      <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">{label}</p>
      <p className={`mt-1 text-2xl font-bold ${color}`}>{value}</p>
    </div>
  )
}
