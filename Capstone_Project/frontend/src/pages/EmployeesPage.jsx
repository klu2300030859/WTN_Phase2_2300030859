import { useCallback, useEffect, useState } from 'react'
import {
  AlertCircle,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Eye,
  Pencil,
  Plus,
  Search,
  UserCheck,
  UserX,
} from 'lucide-react'
import api, { extractErrorMessage } from '../api/client'
import { useAuth } from '../context/AuthContext'
import Modal from '../components/Modal'

const STATUS_STYLES = {
  ACTIVE: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  INACTIVE: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  TERMINATED: 'bg-rose-50 text-rose-700 ring-rose-600/20',
}

const EMPTY_FORM = {
  employeeCode: '',
  firstName: '',
  lastName: '',
  email: '',
  phone: '',
  dateOfBirth: '',
  dateOfJoining: '',
  gender: 'MALE',
  address: '',
  departmentId: '',
  designationId: '',
  status: 'ACTIVE',
  bankName: '',
  bankAccountLast4: '',
  panMasked: '',
}

export default function EmployeesPage() {
  const { user } = useAuth()
  const isHr = user?.role === 'HR'

  const [employees, setEmployees] = useState([])
  const [departments, setDepartments] = useState([])
  const [designations, setDesignations] = useState([])
  const [pageInfo, setPageInfo] = useState({ page: 0, size: 10, totalElements: 0, totalPages: 0 })

  const [search, setSearch] = useState('')
  const [deptFilter, setDeptFilter] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [loading, setLoading] = useState(true)
  const [feedback, setFeedback] = useState({ type: '', message: '' })

  const [formOpen, setFormOpen] = useState(false)
  const [editingEmp, setEditingEmp] = useState(null)
  const [form, setForm] = useState(EMPTY_FORM)
  const [formError, setFormError] = useState('')
  const [saving, setSaving] = useState(false)

  const [viewEmp, setViewEmp] = useState(null)

  const showToast = (type, message) => {
    setFeedback({ type, message })
    setTimeout(() => setFeedback({ type: '', message: '' }), 4000)
  }

  const loadMeta = useCallback(async () => {
    try {
      const [deptRes, desigRes] = await Promise.all([
        api.get('/departments', { params: { active: true } }),
        api.get('/designations', { params: { active: true } }),
      ])
      setDepartments(deptRes.data)
      setDesignations(desigRes.data)
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    }
  }, [])

  const loadEmployees = useCallback(async (page = 0) => {
    setLoading(true)
    try {
      const params = { page, size: 10 }
      if (search.trim()) params.search = search.trim()
      if (deptFilter) params.departmentId = deptFilter
      if (statusFilter) params.status = statusFilter
      const { data } = await api.get('/employees', { params })
      setEmployees(data.content)
      setPageInfo({
        page: data.page,
        size: data.size,
        totalElements: data.totalElements,
        totalPages: data.totalPages,
      })
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [search, deptFilter, statusFilter])

  useEffect(() => {
    loadMeta()
  }, [loadMeta])

  useEffect(() => {
    const timer = setTimeout(() => loadEmployees(0), 250)
    return () => clearTimeout(timer)
  }, [loadEmployees])

  const filteredDesignations = designations.filter(
    (d) => String(d.departmentId) === String(form.departmentId)
  )

  const openCreate = () => {
    setEditingEmp(null)
    const firstDept = departments[0]?.id ? String(departments[0].id) : ''
    const firstDesig = designations.find((d) => String(d.departmentId) === firstDept)?.id || ''
    setForm({
      ...EMPTY_FORM,
      departmentId: firstDept,
      designationId: firstDesig ? String(firstDesig) : '',
      dateOfJoining: new Date().toISOString().slice(0, 10),
    })
    setFormError('')
    setFormOpen(true)
  }

  const openEdit = (emp) => {
    setEditingEmp(emp)
    setForm({
      employeeCode: emp.employeeCode,
      firstName: emp.firstName,
      lastName: emp.lastName,
      email: emp.email,
      phone: emp.phone || '',
      dateOfBirth: emp.dateOfBirth || '',
      dateOfJoining: emp.dateOfJoining || '',
      gender: emp.gender || 'MALE',
      address: emp.address || '',
      departmentId: String(emp.departmentId),
      designationId: String(emp.designationId),
      status: emp.status,
      bankName: emp.bankName || '',
      bankAccountLast4: emp.bankAccountLast4 || '',
      panMasked: emp.panMasked || '',
    })
    setFormError('')
    setFormOpen(true)
  }

  const handleDeptChange = (deptId) => {
    const firstDesig = designations.find((d) => String(d.departmentId) === String(deptId))
    setForm({
      ...form,
      departmentId: deptId,
      designationId: firstDesig ? String(firstDesig.id) : '',
    })
  }

  const submitForm = async (e) => {
    e.preventDefault()
    setFormError('')
    setSaving(true)
    try {
      const payload = {
        ...form,
        departmentId: Number(form.departmentId),
        designationId: Number(form.designationId),
        dateOfBirth: form.dateOfBirth || null,
        gender: form.gender || null,
        userId: editingEmp?.userId || null,
      }
      if (editingEmp) {
        await api.put(`/employees/${editingEmp.id}`, payload)
        showToast('success', `Updated ${form.firstName} ${form.lastName}.`)
      } else {
        await api.post('/employees', payload)
        showToast('success', `Added ${form.firstName} ${form.lastName}.`)
      }
      setFormOpen(false)
      loadEmployees(editingEmp ? pageInfo.page : 0)
    } catch (err) {
      setFormError(extractErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const toggleStatus = async (emp) => {
    const nextStatus = emp.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'
    try {
      await api.patch(`/employees/${emp.id}/status`, null, { params: { status: nextStatus } })
      showToast('success', `${emp.fullName} marked as ${nextStatus}.`)
      loadEmployees(pageInfo.page)
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    }
  }

  return (
    <div className="space-y-5">
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Employees</h2>
          <p className="text-sm text-slate-500">
            Search, filter, and manage employee profiles. {!isHr && '(Read-only access for Admin)'}
          </p>
        </div>
        {isHr && (
          <button type="button" onClick={openCreate} className="btn-primary">
            <Plus className="h-4 w-4" />
            Add Employee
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

      {/* Filters */}
      <div className="card p-4">
        <div className="grid gap-3 sm:grid-cols-3">
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
            <input
              type="text"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search code, name, or email..."
              className="input-field pl-9"
            />
          </div>
          <select value={deptFilter} onChange={(e) => setDeptFilter(e.target.value)} className="input-field">
            <option value="">All Departments</option>
            {departments.map((d) => (
              <option key={d.id} value={d.id}>
                {d.name}
              </option>
            ))}
          </select>
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} className="input-field">
            <option value="">All Statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
            <option value="TERMINATED">Terminated</option>
          </select>
        </div>
      </div>

      {/* Table */}
      <div className="card overflow-hidden">
        <div className="overflow-x-auto">
          <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
            <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-5 py-3.5">Code</th>
                <th className="px-5 py-3.5">Employee</th>
                <th className="px-5 py-3.5">Department</th>
                <th className="px-5 py-3.5">Designation</th>
                <th className="px-5 py-3.5">Joined</th>
                <th className="px-5 py-3.5">Status</th>
                <th className="px-5 py-3.5 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 bg-white">
              {loading ? (
                <tr>
                  <td colSpan={7} className="px-5 py-10 text-center text-slate-400">
                    Loading employees...
                  </td>
                </tr>
              ) : employees.length === 0 ? (
                <tr>
                  <td colSpan={7} className="px-5 py-10 text-center text-slate-400">
                    No employees matched your search.
                  </td>
                </tr>
              ) : (
                employees.map((e) => (
                  <tr key={e.id} className="hover:bg-slate-50/70">
                    <td className="whitespace-nowrap px-5 py-3.5 font-mono text-xs font-semibold text-brand-700">
                      {e.employeeCode}
                    </td>
                    <td className="whitespace-nowrap px-5 py-3.5">
                      <p className="font-medium text-slate-900">{e.fullName}</p>
                      <p className="text-xs text-slate-500">{e.email}</p>
                    </td>
                    <td className="whitespace-nowrap px-5 py-3.5 text-slate-600">{e.departmentName}</td>
                    <td className="whitespace-nowrap px-5 py-3.5 text-slate-600">{e.designationTitle}</td>
                    <td className="whitespace-nowrap px-5 py-3.5 text-slate-500">{e.dateOfJoining}</td>
                    <td className="whitespace-nowrap px-5 py-3.5">
                      <span
                        className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium ring-1 ring-inset ${
                          STATUS_STYLES[e.status] || 'bg-slate-100 text-slate-700'
                        }`}
                      >
                        {e.status}
                      </span>
                    </td>
                    <td className="whitespace-nowrap px-5 py-3.5 text-right">
                      <div className="inline-flex items-center gap-1">
                        <button
                          type="button"
                          onClick={() => setViewEmp(e)}
                          className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-brand-700"
                          title="View details"
                        >
                          <Eye className="h-4 w-4" />
                        </button>
                        {isHr && (
                          <>
                            <button
                              type="button"
                              onClick={() => openEdit(e)}
                              className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-slate-800"
                              title="Edit employee"
                            >
                              <Pencil className="h-4 w-4" />
                            </button>
                            <button
                              type="button"
                              onClick={() => toggleStatus(e)}
                              className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-rose-700"
                              title={e.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            >
                              {e.status === 'ACTIVE' ? (
                                <UserX className="h-4 w-4" />
                              ) : (
                                <UserCheck className="h-4 w-4" />
                              )}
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

        {/* Pagination */}
        <div className="flex items-center justify-between border-t border-slate-200 bg-slate-50/50 px-5 py-3 text-xs text-slate-600">
          <span>
            Total: <strong>{pageInfo.totalElements}</strong> employee(s)
          </span>
          <div className="flex items-center gap-2">
            <button
              type="button"
              disabled={pageInfo.page <= 0}
              onClick={() => loadEmployees(pageInfo.page - 1)}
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
              onClick={() => loadEmployees(pageInfo.page + 1)}
              className="btn-secondary px-2.5 py-1 text-xs"
            >
              Next <ChevronRight className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>
      </div>

      {/* Add/Edit Employee Modal */}
      <Modal
        open={formOpen}
        title={editingEmp ? `Edit Employee: ${editingEmp.employeeCode}` : 'Add New Employee'}
        onClose={() => setFormOpen(false)}
        maxWidth="max-w-2xl"
      >
        <form onSubmit={submitForm} className="max-h-[75vh] space-y-4 overflow-y-auto pr-1">
          {formError && (
            <div className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
              {formError}
            </div>
          )}

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="label">Employee Code *</label>
              <input
                type="text"
                required
                value={form.employeeCode}
                onChange={(e) => setForm({ ...form, employeeCode: e.target.value })}
                className="input-field uppercase"
                placeholder="e.g. EMP013"
              />
            </div>
            <div>
              <label className="label">Date of Joining *</label>
              <input
                type="date"
                required
                value={form.dateOfJoining}
                onChange={(e) => setForm({ ...form, dateOfJoining: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label">First Name *</label>
              <input
                type="text"
                required
                value={form.firstName}
                onChange={(e) => setForm({ ...form, firstName: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label">Last Name *</label>
              <input
                type="text"
                required
                value={form.lastName}
                onChange={(e) => setForm({ ...form, lastName: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label">Email *</label>
              <input
                type="email"
                required
                value={form.email}
                onChange={(e) => setForm({ ...form, email: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label">Phone</label>
              <input
                type="text"
                value={form.phone}
                onChange={(e) => setForm({ ...form, phone: e.target.value })}
                className="input-field"
                placeholder="10-digit mobile"
              />
            </div>
            <div>
              <label className="label">Department *</label>
              <select
                required
                value={form.departmentId}
                onChange={(e) => handleDeptChange(e.target.value)}
                className="input-field"
              >
                <option value="">Select department</option>
                {departments.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.name}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="label">Designation *</label>
              <select
                required
                value={form.designationId}
                onChange={(e) => setForm({ ...form, designationId: e.target.value })}
                className="input-field"
              >
                <option value="">Select designation</option>
                {filteredDesignations.map((g) => (
                  <option key={g.id} value={g.id}>
                    {g.title}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="label">Gender</label>
              <select
                value={form.gender}
                onChange={(e) => setForm({ ...form, gender: e.target.value })}
                className="input-field"
              >
                <option value="MALE">Male</option>
                <option value="FEMALE">Female</option>
                <option value="OTHER">Other</option>
              </select>
            </div>
            <div>
              <label className="label">Date of Birth</label>
              <input
                type="date"
                value={form.dateOfBirth}
                onChange={(e) => setForm({ ...form, dateOfBirth: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="label">Bank Name</label>
              <input
                type="text"
                value={form.bankName}
                onChange={(e) => setForm({ ...form, bankName: e.target.value })}
                className="input-field"
                placeholder="e.g. HDFC Bank"
              />
            </div>
            <div>
              <label className="label">Bank Account Last 4</label>
              <input
                type="text"
                maxLength={4}
                pattern="^$|^\d{4}$"
                value={form.bankAccountLast4}
                onChange={(e) => setForm({ ...form, bankAccountLast4: e.target.value })}
                className="input-field"
                placeholder="4821"
              />
            </div>
            <div>
              <label className="label">Masked PAN</label>
              <input
                type="text"
                maxLength={10}
                value={form.panMasked}
                onChange={(e) => setForm({ ...form, panMasked: e.target.value })}
                className="input-field uppercase"
                placeholder="ABCDE****A"
              />
            </div>
            {editingEmp && (
              <div>
                <label className="label">Status</label>
                <select
                  value={form.status}
                  onChange={(e) => setForm({ ...form, status: e.target.value })}
                  className="input-field"
                >
                  <option value="ACTIVE">ACTIVE</option>
                  <option value="INACTIVE">INACTIVE</option>
                  <option value="TERMINATED">TERMINATED</option>
                </select>
              </div>
            )}
          </div>
          <div>
            <label className="label">Address</label>
            <input
              type="text"
              value={form.address}
              onChange={(e) => setForm({ ...form, address: e.target.value })}
              className="input-field"
              placeholder="City, State"
            />
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setFormOpen(false)} className="btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={saving} className="btn-primary">
              {saving ? 'Saving...' : editingEmp ? 'Save Changes' : 'Add Employee'}
            </button>
          </div>
        </form>
      </Modal>

      {/* View Employee Modal */}
      <Modal
        open={!!viewEmp}
        title={viewEmp ? `${viewEmp.fullName} (${viewEmp.employeeCode})` : ''}
        onClose={() => setViewEmp(null)}
        maxWidth="max-w-lg"
      >
        {viewEmp && (
          <dl className="grid grid-cols-2 gap-4 text-sm">
            <div>
              <dt className="text-xs font-semibold uppercase text-slate-500">Department</dt>
              <dd className="mt-0.5 font-medium text-slate-900">{viewEmp.departmentName}</dd>
            </div>
            <div>
              <dt className="text-xs font-semibold uppercase text-slate-500">Designation</dt>
              <dd className="mt-0.5 font-medium text-slate-900">{viewEmp.designationTitle}</dd>
            </div>
            <div>
              <dt className="text-xs font-semibold uppercase text-slate-500">Email</dt>
              <dd className="mt-0.5 text-slate-800">{viewEmp.email}</dd>
            </div>
            <div>
              <dt className="text-xs font-semibold uppercase text-slate-500">Phone</dt>
              <dd className="mt-0.5 text-slate-800">{viewEmp.phone || '—'}</dd>
            </div>
            <div>
              <dt className="text-xs font-semibold uppercase text-slate-500">Date of Joining</dt>
              <dd className="mt-0.5 text-slate-800">{viewEmp.dateOfJoining}</dd>
            </div>
            <div>
              <dt className="text-xs font-semibold uppercase text-slate-500">Status</dt>
              <dd className="mt-0.5 font-medium text-slate-800">{viewEmp.status}</dd>
            </div>
            <div>
              <dt className="text-xs font-semibold uppercase text-slate-500">Bank</dt>
              <dd className="mt-0.5 text-slate-800">
                {viewEmp.bankName ? `${viewEmp.bankName} (•••• ${viewEmp.bankAccountLast4 || '----'})` : '—'}
              </dd>
            </div>
            <div>
              <dt className="text-xs font-semibold uppercase text-slate-500">Masked PAN</dt>
              <dd className="mt-0.5 font-mono text-xs text-slate-800">{viewEmp.panMasked || '—'}</dd>
            </div>
            <div className="col-span-2">
              <dt className="text-xs font-semibold uppercase text-slate-500">Address</dt>
              <dd className="mt-0.5 text-slate-800">{viewEmp.address || '—'}</dd>
            </div>
            <div className="col-span-2">
              <dt className="text-xs font-semibold uppercase text-slate-500">Linked Login</dt>
              <dd className="mt-0.5 font-mono text-xs text-slate-800">{viewEmp.username || 'Not linked'}</dd>
            </div>
          </dl>
        )}
      </Modal>
    </div>
  )
}
