import { useCallback, useEffect, useState } from 'react'
import {
  AlertCircle,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  KeyRound,
  Pencil,
  Plus,
  Search,
  UserCheck,
  UserX,
} from 'lucide-react'
import api, { extractErrorMessage } from '../api/client'
import { RoleBadge, StatusBadge } from '../components/Badges'
import Modal from '../components/Modal'
import { useAuth } from '../context/AuthContext'

const EMPTY_CREATE = { username: '', email: '', password: '', role: 'EMPLOYEE' }

export default function UsersPage() {
  const { user: currentUser } = useAuth()
  const [users, setUsers] = useState([])
  const [pageInfo, setPageInfo] = useState({ page: 0, size: 10, totalElements: 0, totalPages: 0 })
  const [search, setSearch] = useState('')
  const [roleFilter, setRoleFilter] = useState('')
  const [activeFilter, setActiveFilter] = useState('')
  const [loading, setLoading] = useState(true)
  const [feedback, setFeedback] = useState({ type: '', message: '' })

  const [createOpen, setCreateOpen] = useState(false)
  const [createForm, setCreateForm] = useState(EMPTY_CREATE)
  const [createError, setCreateError] = useState('')

  const [editUser, setEditUser] = useState(null)
  const [editForm, setEditForm] = useState({ email: '', role: 'EMPLOYEE', active: true })
  const [editError, setEditError] = useState('')

  const [resetUser, setResetUser] = useState(null)
  const [newPassword, setNewPassword] = useState('')
  const [resetError, setResetError] = useState('')

  const [saving, setSaving] = useState(false)

  const loadUsers = useCallback(async (page = 0) => {
    setLoading(true)
    try {
      const params = { page, size: 10 }
      if (search.trim()) params.search = search.trim()
      if (roleFilter) params.role = roleFilter
      if (activeFilter !== '') params.active = activeFilter
      const { data } = await api.get('/users', { params })
      setUsers(data.content)
      setPageInfo({
        page: data.page,
        size: data.size,
        totalElements: data.totalElements,
        totalPages: data.totalPages,
      })
    } catch (err) {
      setFeedback({ type: 'error', message: extractErrorMessage(err) })
    } finally {
      setLoading(false)
    }
  }, [search, roleFilter, activeFilter])

  useEffect(() => {
    const timer = setTimeout(() => loadUsers(0), 250)
    return () => clearTimeout(timer)
  }, [loadUsers])

  const showToast = (type, message) => {
    setFeedback({ type, message })
    setTimeout(() => setFeedback({ type: '', message: '' }), 4000)
  }

  const handleCreate = async (e) => {
    e.preventDefault()
    setCreateError('')
    setSaving(true)
    try {
      await api.post('/users', createForm)
      setCreateOpen(false)
      setCreateForm(EMPTY_CREATE)
      showToast('success', 'User account created successfully.')
      loadUsers(0)
    } catch (err) {
      setCreateError(extractErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const openEdit = (u) => {
    setEditUser(u)
    setEditForm({ email: u.email, role: u.role, active: u.active })
    setEditError('')
  }

  const handleEdit = async (e) => {
    e.preventDefault()
    setEditError('')
    setSaving(true)
    try {
      await api.put(`/users/${editUser.id}`, editForm)
      setEditUser(null)
      showToast('success', 'User account updated.')
      loadUsers(pageInfo.page)
    } catch (err) {
      setEditError(extractErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const handleToggleStatus = async (u) => {
    try {
      await api.patch(`/users/${u.id}/status`, null, { params: { active: !u.active } })
      showToast('success', `User '${u.username}' ${!u.active ? 'activated' : 'deactivated'}.`)
      loadUsers(pageInfo.page)
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    }
  }

  const handleResetPassword = async (e) => {
    e.preventDefault()
    setResetError('')
    setSaving(true)
    try {
      await api.post(`/users/${resetUser.id}/reset-password`, { newPassword })
      setResetUser(null)
      setNewPassword('')
      showToast('success', `Password reset for '${resetUser.username}'.`)
    } catch (err) {
      setResetError(extractErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="space-y-5">
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Users &amp; Roles</h2>
          <p className="text-sm text-slate-500">Manage login accounts, roles, and account access.</p>
        </div>
        <button
          type="button"
          onClick={() => {
            setCreateForm(EMPTY_CREATE)
            setCreateError('')
            setCreateOpen(true)
          }}
          className="btn-primary"
        >
          <Plus className="h-4 w-4" />
          Add User
        </button>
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

      {/* Filters */}
      <div className="card p-4">
        <div className="grid gap-3 sm:grid-cols-3">
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
            <input
              type="text"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search username or email..."
              className="input-field pl-9"
            />
          </div>
          <select
            value={roleFilter}
            onChange={(e) => setRoleFilter(e.target.value)}
            className="input-field"
          >
            <option value="">All Roles</option>
            <option value="ADMIN">ADMIN</option>
            <option value="HR">HR</option>
            <option value="EMPLOYEE">EMPLOYEE</option>
          </select>
          <select
            value={activeFilter}
            onChange={(e) => setActiveFilter(e.target.value)}
            className="input-field"
          >
            <option value="">All Statuses</option>
            <option value="true">Active</option>
            <option value="false">Inactive</option>
          </select>
        </div>
      </div>

      {/* Table */}
      <div className="card overflow-hidden">
        <div className="overflow-x-auto">
          <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
            <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-5 py-3.5">Username</th>
                <th className="px-5 py-3.5">Email</th>
                <th className="px-5 py-3.5">Role</th>
                <th className="px-5 py-3.5">Status</th>
                <th className="px-5 py-3.5 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 bg-white">
              {loading ? (
                <tr>
                  <td colSpan={5} className="px-5 py-10 text-center text-slate-400">
                    Loading users...
                  </td>
                </tr>
              ) : users.length === 0 ? (
                <tr>
                  <td colSpan={5} className="px-5 py-10 text-center text-slate-400">
                    No user accounts matched your filters.
                  </td>
                </tr>
              ) : (
                users.map((u) => {
                  const isSelf = u.id === currentUser?.id
                  return (
                    <tr key={u.id} className="hover:bg-slate-50/70">
                      <td className="whitespace-nowrap px-5 py-3.5 font-medium text-slate-900">
                        {u.username}{' '}
                        {isSelf && (
                          <span className="ml-1.5 rounded bg-slate-100 px-1.5 py-0.5 text-[10px] font-semibold uppercase text-slate-500">
                            You
                          </span>
                        )}
                      </td>
                      <td className="whitespace-nowrap px-5 py-3.5 text-slate-600">{u.email}</td>
                      <td className="whitespace-nowrap px-5 py-3.5">
                        <RoleBadge role={u.role} />
                      </td>
                      <td className="whitespace-nowrap px-5 py-3.5">
                        <StatusBadge active={u.active} />
                      </td>
                      <td className="whitespace-nowrap px-5 py-3.5 text-right">
                        <div className="inline-flex items-center gap-1">
                          <button
                            type="button"
                            onClick={() => openEdit(u)}
                            className="rounded-lg p-1.5 text-slate-500 transition hover:bg-slate-100 hover:text-slate-800"
                            title="Edit user"
                          >
                            <Pencil className="h-4 w-4" />
                          </button>
                          <button
                            type="button"
                            onClick={() => {
                              setResetUser(u)
                              setNewPassword('')
                              setResetError('')
                            }}
                            className="rounded-lg p-1.5 text-slate-500 transition hover:bg-slate-100 hover:text-brand-700"
                            title="Reset password"
                          >
                            <KeyRound className="h-4 w-4" />
                          </button>
                          <button
                            type="button"
                            disabled={isSelf && u.active}
                            onClick={() => handleToggleStatus(u)}
                            className="rounded-lg p-1.5 text-slate-500 transition hover:bg-slate-100 hover:text-rose-700 disabled:cursor-not-allowed disabled:opacity-30"
                            title={u.active ? 'Deactivate user' : 'Activate user'}
                          >
                            {u.active ? <UserX className="h-4 w-4" /> : <UserCheck className="h-4 w-4" />}
                          </button>
                        </div>
                      </td>
                    </tr>
                  )
                })
              )}
            </tbody>
          </table>
        </div>

        {/* Pagination */}
        <div className="flex items-center justify-between border-t border-slate-200 bg-slate-50/50 px-5 py-3 text-xs text-slate-600">
          <span>
            Total: <strong>{pageInfo.totalElements}</strong> user(s)
          </span>
          <div className="flex items-center gap-2">
            <button
              type="button"
              disabled={pageInfo.page <= 0}
              onClick={() => loadUsers(pageInfo.page - 1)}
              className="btn-secondary px-2.5 py-1 text-xs"
            >
              <ChevronLeft className="h-3.5 w-3.5" /> Prev
            </button>
            <span>
              Page {pageInfo.totalPages === 0 ? 0 : pageInfo.page + 1} of {pageInfo.totalPages}
            </span>
            <button
              type="button"
              disabled={pageInfo.page + 1 >= pageInfo.totalPages}
              onClick={() => loadUsers(pageInfo.page + 1)}
              className="btn-secondary px-2.5 py-1 text-xs"
            >
              Next <ChevronRight className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>
      </div>

      {/* Create User Modal */}
      <Modal open={createOpen} title="Create User Account" onClose={() => setCreateOpen(false)}>
        <form onSubmit={handleCreate} className="space-y-4">
          {createError && (
            <div className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
              {createError}
            </div>
          )}
          <div>
            <label className="label">Username</label>
            <input
              type="text"
              required
              minLength={3}
              value={createForm.username}
              onChange={(e) => setCreateForm({ ...createForm, username: e.target.value })}
              className="input-field"
              placeholder="e.g. rohit.verma"
            />
          </div>
          <div>
            <label className="label">Email</label>
            <input
              type="email"
              required
              value={createForm.email}
              onChange={(e) => setCreateForm({ ...createForm, email: e.target.value })}
              className="input-field"
              placeholder="rohit.verma@payroll-demo.local"
            />
          </div>
          <div>
            <label className="label">Temporary Password</label>
            <input
              type="password"
              required
              minLength={8}
              value={createForm.password}
              onChange={(e) => setCreateForm({ ...createForm, password: e.target.value })}
              className="input-field"
              placeholder="Minimum 8 characters"
            />
          </div>
          <div>
            <label className="label">Role</label>
            <select
              value={createForm.role}
              onChange={(e) => setCreateForm({ ...createForm, role: e.target.value })}
              className="input-field"
            >
              <option value="ADMIN">ADMIN</option>
              <option value="HR">HR</option>
              <option value="EMPLOYEE">EMPLOYEE</option>
            </select>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setCreateOpen(false)} className="btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={saving} className="btn-primary">
              {saving ? 'Creating...' : 'Create User'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Edit User Modal */}
      <Modal open={!!editUser} title={`Edit User: ${editUser?.username || ''}`} onClose={() => setEditUser(null)}>
        <form onSubmit={handleEdit} className="space-y-4">
          {editError && (
            <div className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
              {editError}
            </div>
          )}
          <div>
            <label className="label">Email</label>
            <input
              type="email"
              required
              value={editForm.email}
              onChange={(e) => setEditForm({ ...editForm, email: e.target.value })}
              className="input-field"
            />
          </div>
          <div>
            <label className="label">Role</label>
            <select
              value={editForm.role}
              onChange={(e) => setEditForm({ ...editForm, role: e.target.value })}
              className="input-field"
            >
              <option value="ADMIN">ADMIN</option>
              <option value="HR">HR</option>
              <option value="EMPLOYEE">EMPLOYEE</option>
            </select>
          </div>
          <label className="flex items-center gap-2 text-sm text-slate-700">
            <input
              type="checkbox"
              checked={editForm.active}
              onChange={(e) => setEditForm({ ...editForm, active: e.target.checked })}
              className="h-4 w-4 rounded border-slate-300 text-brand-600 focus:ring-brand-500"
            />
            Account active
          </label>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setEditUser(null)} className="btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={saving} className="btn-primary">
              {saving ? 'Saving...' : 'Save Changes'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Reset Password Modal */}
      <Modal
        open={!!resetUser}
        title={`Reset Password: ${resetUser?.username || ''}`}
        onClose={() => setResetUser(null)}
      >
        <form onSubmit={handleResetPassword} className="space-y-4">
          {resetError && (
            <div className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
              {resetError}
            </div>
          )}
          <div>
            <label className="label">New Password</label>
            <input
              type="password"
              required
              minLength={8}
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              className="input-field"
              placeholder="Minimum 8 characters"
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setResetUser(null)} className="btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={saving} className="btn-primary">
              {saving ? 'Updating...' : 'Reset Password'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  )
}
