import { useCallback, useEffect, useState } from 'react'
import { AlertCircle, CalendarDays, Check, CheckCircle2, Plus, X, XCircle } from 'lucide-react'
import api, { extractErrorMessage } from '../api/client'
import { useAuth } from '../context/AuthContext'
import Modal from '../components/Modal'

const STATUS_STYLE = {
  PENDING: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  APPROVED: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  REJECTED: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  CANCELLED: 'bg-slate-100 text-slate-600 ring-slate-500/20',
}

export default function LeavesPage() {
  const { user } = useAuth()
  const isEmployee = user?.role === 'EMPLOYEE'
  const isHr = user?.role === 'HR'
  const isAdmin = user?.role === 'ADMIN'

  const [tab, setTab] = useState(isEmployee ? 'my' : 'all')
  const [statusFilter, setStatusFilter] = useState('')
  const [leaveTypes, setLeaveTypes] = useState([])
  const [balances, setBalances] = useState([])
  const [myRequests, setMyRequests] = useState([])
  const [allRequests, setAllRequests] = useState([])
  const [loading, setLoading] = useState(true)
  const [feedback, setFeedback] = useState({ type: '', message: '' })

  const [applyOpen, setApplyOpen] = useState(false)
  const [applyForm, setApplyForm] = useState({ leaveTypeId: '', startDate: '', endDate: '', reason: '' })
  const [applyError, setApplyError] = useState('')

  const [reviewTarget, setReviewTarget] = useState(null)
  const [reviewApprove, setReviewApprove] = useState(true)
  const [reviewComment, setReviewComment] = useState('')
  const [reviewError, setReviewError] = useState('')
  const [saving, setSaving] = useState(false)

  const currentYear = new Date().getFullYear()

  const showToast = (type, message) => {
    setFeedback({ type, message })
    setTimeout(() => setFeedback({ type: '', message: '' }), 4000)
  }

  const loadTypes = useCallback(async () => {
    const { data } = await api.get('/leaves/types')
    setLeaveTypes(data)
    return data
  }, [])

  const loadMyData = useCallback(async () => {
    const [balRes, reqRes] = await Promise.all([
      api.get('/leaves/balances/me', { params: { year: currentYear } }),
      api.get('/leaves/me'),
    ])
    setBalances(balRes.data)
    setMyRequests(reqRes.data)
  }, [currentYear])

  const loadAllData = useCallback(async () => {
    const params = {}
    if (statusFilter) params.status = statusFilter
    const { data } = await api.get('/leaves', { params })
    setAllRequests(data)
  }, [statusFilter])

  const refresh = useCallback(async () => {
    setLoading(true)
    try {
      await loadTypes()
      if (tab === 'my' && !isAdmin) {
        await loadMyData()
      } else {
        await loadAllData()
      }
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [tab, isAdmin, loadTypes, loadMyData, loadAllData])

  useEffect(() => {
    refresh()
  }, [refresh])

  const openApply = () => {
    const today = new Date().toISOString().slice(0, 10)
    setApplyForm({
      leaveTypeId: leaveTypes[0]?.id ? String(leaveTypes[0].id) : '',
      startDate: today,
      endDate: today,
      reason: '',
    })
    setApplyError('')
    setApplyOpen(true)
  }

  const submitApply = async (e) => {
    e.preventDefault()
    setApplyError('')
    setSaving(true)
    try {
      await api.post('/leaves', {
        leaveTypeId: Number(applyForm.leaveTypeId),
        startDate: applyForm.startDate,
        endDate: applyForm.endDate,
        reason: applyForm.reason,
      })
      setApplyOpen(false)
      showToast('success', 'Leave request submitted for HR approval.')
      refresh()
    } catch (err) {
      setApplyError(extractErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const cancelRequest = async (id) => {
    try {
      await api.post(`/leaves/${id}/cancel`)
      showToast('success', 'Leave request cancelled.')
      refresh()
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    }
  }

  const openReview = (lr, approve) => {
    setReviewTarget(lr)
    setReviewApprove(approve)
    setReviewComment('')
    setReviewError('')
  }

  const submitReview = async (e) => {
    e.preventDefault()
    setReviewError('')
    setSaving(true)
    try {
      await api.post(`/leaves/${reviewTarget.id}/review`, {
        approve: reviewApprove,
        comment: reviewComment,
      })
      setReviewTarget(null)
      showToast('success', `Leave request ${reviewApprove ? 'approved' : 'rejected'}.`)
      refresh()
    } catch (err) {
      setReviewError(extractErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="space-y-5">
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Leave Requests</h2>
          <p className="text-sm text-slate-500">
            {isEmployee
              ? 'Check your leave balances and apply for time off.'
              : isHr
              ? 'Review team leave requests and manage your own leaves.'
              : 'Read-only overview of employee leave requests.'}
          </p>
        </div>
        {!isAdmin && (
          <button type="button" onClick={openApply} className="btn-primary">
            <Plus className="h-4 w-4" />
            Apply Leave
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

      {/* Tabs for HR */}
      {isHr && (
        <div className="flex gap-2 border-b border-slate-200">
          <button
            type="button"
            onClick={() => setTab('all')}
            className={`border-b-2 px-4 py-2.5 text-sm font-medium transition ${
              tab === 'all' ? 'border-brand-600 text-brand-700' : 'border-transparent text-slate-500 hover:text-slate-800'
            }`}
          >
            Team Approvals
          </button>
          <button
            type="button"
            onClick={() => setTab('my')}
            className={`border-b-2 px-4 py-2.5 text-sm font-medium transition ${
              tab === 'my' ? 'border-brand-600 text-brand-700' : 'border-transparent text-slate-500 hover:text-slate-800'
            }`}
          >
            My Leaves
          </button>
        </div>
      )}

      {/* Balances & My Requests */}
      {tab === 'my' && !isAdmin && (
        <div className="space-y-5">
          <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
            {balances.map((b) => (
              <div key={b.id} className="card p-4">
                <div className="flex items-center justify-between">
                  <span className="font-mono text-xs font-bold text-brand-700">{b.leaveTypeCode}</span>
                  <span className={`rounded-full px-2 py-0.5 text-[10px] font-semibold ${b.paid ? 'bg-emerald-50 text-emerald-700' : 'bg-amber-50 text-amber-700'}`}>
                    {b.paid ? 'PAID' : 'UNPAID'}
                  </span>
                </div>
                <p className="mt-1 text-sm font-semibold text-slate-800">{b.leaveTypeName}</p>
                {b.paid ? (
                  <p className="mt-2 text-2xl font-bold text-slate-900">
                    {b.availableDays} <span className="text-xs font-normal text-slate-500">/ {b.allocatedDays} left</span>
                  </p>
                ) : (
                  <p className="mt-2 text-2xl font-bold text-amber-700">
                    {b.usedDays} <span className="text-xs font-normal text-slate-500">used in {currentYear}</span>
                  </p>
                )}
              </div>
            ))}
          </div>

          <div className="card overflow-hidden">
            <div className="border-b border-slate-100 px-5 py-3.5">
              <h3 className="flex items-center gap-2 text-sm font-semibold text-slate-900">
                <CalendarDays className="h-4 w-4 text-brand-600" />
                My Leave History
              </h3>
            </div>
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
                <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className="px-5 py-3">Type</th>
                    <th className="px-5 py-3">Dates</th>
                    <th className="px-5 py-3">Days</th>
                    <th className="px-5 py-3">Reason</th>
                    <th className="px-5 py-3">Status</th>
                    <th className="px-5 py-3">Comment</th>
                    <th className="px-5 py-3 text-right">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 bg-white">
                  {loading ? (
                    <tr><td colSpan={7} className="px-5 py-8 text-center text-slate-400">Loading...</td></tr>
                  ) : myRequests.length === 0 ? (
                    <tr><td colSpan={7} className="px-5 py-8 text-center text-slate-400">No leave requests yet.</td></tr>
                  ) : (
                    myRequests.map((lr) => (
                      <tr key={lr.id}>
                        <td className="whitespace-nowrap px-5 py-3 font-medium text-slate-900">
                          {lr.leaveTypeName}{' '}
                          {!lr.paid && <span className="text-xs text-amber-600">(LOP)</span>}
                        </td>
                        <td className="whitespace-nowrap px-5 py-3 text-slate-600">
                          {lr.startDate} → {lr.endDate}
                        </td>
                        <td className="whitespace-nowrap px-5 py-3 font-semibold text-slate-800">{lr.totalDays}</td>
                        <td className="max-w-xs truncate px-5 py-3 text-slate-600">{lr.reason}</td>
                        <td className="whitespace-nowrap px-5 py-3">
                          <span className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium ring-1 ring-inset ${STATUS_STYLE[lr.status]}`}>
                            {lr.status}
                          </span>
                        </td>
                        <td className="max-w-xs truncate px-5 py-3 text-xs text-slate-500">
                          {lr.reviewerComment || '—'}
                        </td>
                        <td className="whitespace-nowrap px-5 py-3 text-right">
                          {lr.status === 'PENDING' && (
                            <button
                              type="button"
                              onClick={() => cancelRequest(lr.id)}
                              className="inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-xs font-medium text-rose-600 hover:bg-rose-50"
                            >
                              <XCircle className="h-3.5 w-3.5" /> Cancel
                            </button>
                          )}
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

      {/* Team Approvals / Admin Overview */}
      {tab === 'all' && !isEmployee && (
        <div className="space-y-4">
          <div className="card flex items-center justify-between p-4">
            <span className="text-sm font-medium text-slate-700">Filter by Status</span>
            <select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              className="input-field w-44"
            >
              <option value="">All Statuses</option>
              <option value="PENDING">Pending</option>
              <option value="APPROVED">Approved</option>
              <option value="REJECTED">Rejected</option>
              <option value="CANCELLED">Cancelled</option>
            </select>
          </div>

          <div className="card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
                <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className="px-5 py-3">Employee</th>
                    <th className="px-4 py-3">Type</th>
                    <th className="px-4 py-3">Dates</th>
                    <th className="px-4 py-3">Days</th>
                    <th className="px-4 py-3">Reason</th>
                    <th className="px-4 py-3">Status</th>
                    {isHr && <th className="px-5 py-3 text-right">Review</th>}
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 bg-white">
                  {loading ? (
                    <tr><td colSpan={isHr ? 7 : 6} className="px-5 py-10 text-center text-slate-400">Loading...</td></tr>
                  ) : allRequests.length === 0 ? (
                    <tr><td colSpan={isHr ? 7 : 6} className="px-5 py-10 text-center text-slate-400">No leave requests found.</td></tr>
                  ) : (
                    allRequests.map((lr) => (
                      <tr key={lr.id} className="hover:bg-slate-50/70">
                        <td className="whitespace-nowrap px-5 py-3">
                          <p className="font-medium text-slate-900">{lr.employeeName}</p>
                          <p className="text-xs text-slate-500">
                            <span className="font-mono">{lr.employeeCode}</span> • {lr.departmentName}
                          </p>
                        </td>
                        <td className="whitespace-nowrap px-4 py-3 text-slate-700">
                          {lr.leaveTypeCode}{' '}
                          {!lr.paid && (
                            <span className="rounded bg-amber-50 px-1.5 py-0.5 text-[10px] font-semibold text-amber-700">
                              UNPAID
                            </span>
                          )}
                        </td>
                        <td className="whitespace-nowrap px-4 py-3 text-xs text-slate-600">
                          {lr.startDate} → {lr.endDate}
                        </td>
                        <td className="whitespace-nowrap px-4 py-3 font-semibold text-slate-800">{lr.totalDays}</td>
                        <td className="max-w-xs truncate px-4 py-3 text-slate-600">{lr.reason}</td>
                        <td className="whitespace-nowrap px-4 py-3">
                          <span className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium ring-1 ring-inset ${STATUS_STYLE[lr.status]}`}>
                            {lr.status}
                          </span>
                        </td>
                        {isHr && (
                          <td className="whitespace-nowrap px-5 py-3 text-right">
                            {lr.status === 'PENDING' ? (
                              <div className="inline-flex items-center gap-1.5">
                                <button
                                  type="button"
                                  onClick={() => openReview(lr, true)}
                                  className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-2.5 py-1 text-xs font-medium text-white hover:bg-emerald-700"
                                >
                                  <Check className="h-3.5 w-3.5" /> Approve
                                </button>
                                <button
                                  type="button"
                                  onClick={() => openReview(lr, false)}
                                  className="inline-flex items-center gap-1 rounded-lg bg-rose-600 px-2.5 py-1 text-xs font-medium text-white hover:bg-rose-700"
                                >
                                  <X className="h-3.5 w-3.5" /> Reject
                                </button>
                              </div>
                            ) : (
                              <span className="text-xs text-slate-400">{lr.reviewedByUsername || '—'}</span>
                            )}
                          </td>
                        )}
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {/* Apply Leave Modal */}
      <Modal open={applyOpen} title="Apply for Leave" onClose={() => setApplyOpen(false)}>
        <form onSubmit={submitApply} className="space-y-4">
          {applyError && (
            <div className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
              {applyError}
            </div>
          )}
          <div>
            <label className="label">Leave Type</label>
            <select
              required
              value={applyForm.leaveTypeId}
              onChange={(e) => setApplyForm({ ...applyForm, leaveTypeId: e.target.value })}
              className="input-field"
            >
              {leaveTypes.map((lt) => (
                <option key={lt.id} value={lt.id}>
                  {lt.name} ({lt.code}){lt.paid ? '' : ' — Unpaid / LOP'}
                </option>
              ))}
            </select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="label">Start Date</label>
              <input
                type="date"
                required
                value={applyForm.startDate}
                onChange={(e) => setApplyForm({ ...applyForm, startDate: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label">End Date</label>
              <input
                type="date"
                required
                value={applyForm.endDate}
                onChange={(e) => setApplyForm({ ...applyForm, endDate: e.target.value })}
                className="input-field"
              />
            </div>
          </div>
          <div>
            <label className="label">Reason</label>
            <textarea
              rows={3}
              required
              maxLength={255}
              value={applyForm.reason}
              onChange={(e) => setApplyForm({ ...applyForm, reason: e.target.value })}
              className="input-field"
              placeholder="Briefly describe the reason for leave"
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setApplyOpen(false)} className="btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={saving} className="btn-primary">
              {saving ? 'Submitting...' : 'Submit Request'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Review Leave Modal */}
      <Modal
        open={!!reviewTarget}
        title={reviewApprove ? 'Approve Leave Request' : 'Reject Leave Request'}
        onClose={() => setReviewTarget(null)}
      >
        {reviewTarget && (
          <form onSubmit={submitReview} className="space-y-4">
            {reviewError && (
              <div className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
                {reviewError}
              </div>
            )}
            <div className="rounded-lg bg-slate-50 p-3 text-sm text-slate-700">
              <p className="font-semibold text-slate-900">{reviewTarget.employeeName}</p>
              <p className="text-xs text-slate-500">
                {reviewTarget.leaveTypeName} • {reviewTarget.startDate} → {reviewTarget.endDate} ({reviewTarget.totalDays} days)
              </p>
            </div>
            <div>
              <label className="label">Reviewer Comment (optional)</label>
              <textarea
                rows={3}
                maxLength={255}
                value={reviewComment}
                onChange={(e) => setReviewComment(e.target.value)}
                className="input-field"
                placeholder="Add a short note..."
              />
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setReviewTarget(null)} className="btn-secondary">
                Cancel
              </button>
              <button
                type="submit"
                disabled={saving}
                className={reviewApprove ? 'btn-primary' : 'btn-danger'}
              >
                {saving ? 'Saving...' : reviewApprove ? 'Confirm Approve' : 'Confirm Reject'}
              </button>
            </div>
          </form>
        )}
      </Modal>
    </div>
  )
}
