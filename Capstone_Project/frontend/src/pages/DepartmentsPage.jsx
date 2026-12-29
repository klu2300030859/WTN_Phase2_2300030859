import { useCallback, useEffect, useState } from 'react'
import {
  AlertCircle,
  Briefcase,
  Building2,
  CheckCircle2,
  Pencil,
  Plus,
  Power,
  Search,
} from 'lucide-react'
import api, { extractErrorMessage } from '../api/client'
import { useAuth } from '../context/AuthContext'
import { StatusBadge } from '../components/Badges'
import Modal from '../components/Modal'

export default function DepartmentsPage() {
  const { user } = useAuth()
  const isAdmin = user?.role === 'ADMIN'

  const [tab, setTab] = useState('departments')
  const [departments, setDepartments] = useState([])
  const [designations, setDesignations] = useState([])
  const [search, setSearch] = useState('')
  const [deptFilter, setDeptFilter] = useState('')
  const [activeFilter, setActiveFilter] = useState('')
  const [loading, setLoading] = useState(true)
  const [feedback, setFeedback] = useState({ type: '', message: '' })

  const [deptModalOpen, setDeptModalOpen] = useState(false)
  const [editingDept, setEditingDept] = useState(null)
  const [deptForm, setDeptForm] = useState({ code: '', name: '', description: '' })
  const [deptError, setDeptError] = useState('')

  const [desigModalOpen, setDesigModalOpen] = useState(false)
  const [editingDesig, setEditingDesig] = useState(null)
  const [desigForm, setDesigForm] = useState({ departmentId: '', title: '', level: '' })
  const [desigError, setDesigError] = useState('')

  const [saving, setSaving] = useState(false)

  const showToast = (type, message) => {
    setFeedback({ type, message })
    setTimeout(() => setFeedback({ type: '', message: '' }), 4000)
  }

  const loadDepartments = useCallback(async () => {
    const params = {}
    if (tab === 'departments' && search.trim()) params.search = search.trim()
    if (tab === 'departments' && activeFilter !== '') params.active = activeFilter
    const { data } = await api.get('/departments', { params })
    setDepartments(data)
    return data
  }, [tab, search, activeFilter])

  const loadDesignations = useCallback(async () => {
    const params = {}
    if (deptFilter) params.departmentId = deptFilter
    if (activeFilter !== '') params.active = activeFilter
    if (search.trim()) params.search = search.trim()
    const { data } = await api.get('/designations', { params })
    setDesignations(data)
  }, [deptFilter, activeFilter, search])

  const loadAll = useCallback(async () => {
    setLoading(true)
    try {
      await Promise.all([loadDepartments(), tab === 'designations' ? loadDesignations() : Promise.resolve()])
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [loadDepartments, loadDesignations, tab])

  useEffect(() => {
    const timer = setTimeout(loadAll, 200)
    return () => clearTimeout(timer)
  }, [loadAll])

  // Department CRUD handlers
  const openCreateDept = () => {
    setEditingDept(null)
    setDeptForm({ code: '', name: '', description: '' })
    setDeptError('')
    setDeptModalOpen(true)
  }

  const openEditDept = (dept) => {
    setEditingDept(dept)
    setDeptForm({ code: dept.code, name: dept.name, description: dept.description || '' })
    setDeptError('')
    setDeptModalOpen(true)
  }

  const submitDept = async (e) => {
    e.preventDefault()
    setDeptError('')
    setSaving(true)
    try {
      if (editingDept) {
        await api.put(`/departments/${editingDept.id}`, deptForm)
        showToast('success', 'Department updated successfully.')
      } else {
        await api.post('/departments', deptForm)
        showToast('success', 'Department created successfully.')
      }
      setDeptModalOpen(false)
      loadAll()
    } catch (err) {
      setDeptError(extractErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const toggleDept = async (dept) => {
    try {
      await api.patch(`/departments/${dept.id}/status`, null, { params: { active: !dept.active } })
      showToast('success', `${dept.name} ${!dept.active ? 'activated' : 'deactivated'}.`)
      loadAll()
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    }
  }

  // Designation CRUD handlers
  const openCreateDesig = () => {
    setEditingDesig(null)
    setDesigForm({
      departmentId: departments[0]?.id ? String(departments[0].id) : '',
      title: '',
      level: '',
    })
    setDesigError('')
    setDesigModalOpen(true)
  }

  const openEditDesig = (desig) => {
    setEditingDesig(desig)
    setDesigForm({
      departmentId: String(desig.departmentId),
      title: desig.title,
      level: desig.level || '',
    })
    setDesigError('')
    setDesigModalOpen(true)
  }

  const submitDesig = async (e) => {
    e.preventDefault()
    setDesigError('')
    setSaving(true)
    try {
      const payload = {
        departmentId: Number(desigForm.departmentId),
        title: desigForm.title,
        level: desigForm.level,
      }
      if (editingDesig) {
        await api.put(`/designations/${editingDesig.id}`, payload)
        showToast('success', 'Designation updated successfully.')
      } else {
        await api.post('/designations', payload)
        showToast('success', 'Designation created successfully.')
      }
      setDesigModalOpen(false)
      loadAll()
    } catch (err) {
      setDesigError(extractErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const toggleDesig = async (desig) => {
    try {
      await api.patch(`/designations/${desig.id}/status`, null, { params: { active: !desig.active } })
      showToast('success', `${desig.title} ${!desig.active ? 'activated' : 'deactivated'}.`)
      loadAll()
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    }
  }

  return (
    <div className="space-y-5">
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Departments &amp; Designations</h2>
          <p className="text-sm text-slate-500">
            Organize teams and job titles. {!isAdmin && '(Read-only access for HR)'}
          </p>
        </div>
        {isAdmin && (
          <button
            type="button"
            onClick={tab === 'departments' ? openCreateDept : openCreateDesig}
            className="btn-primary"
          >
            <Plus className="h-4 w-4" />
            {tab === 'departments' ? 'Add Department' : 'Add Designation'}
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
          onClick={() => {
            setTab('departments')
            setSearch('')
            setActiveFilter('')
          }}
          className={`inline-flex items-center gap-2 border-b-2 px-4 py-2.5 text-sm font-medium transition ${
            tab === 'departments'
              ? 'border-brand-600 text-brand-700'
              : 'border-transparent text-slate-500 hover:text-slate-800'
          }`}
        >
          <Building2 className="h-4 w-4" />
          Departments
        </button>
        <button
          type="button"
          onClick={() => {
            setTab('designations')
            setSearch('')
            setActiveFilter('')
          }}
          className={`inline-flex items-center gap-2 border-b-2 px-4 py-2.5 text-sm font-medium transition ${
            tab === 'designations'
              ? 'border-brand-600 text-brand-700'
              : 'border-transparent text-slate-500 hover:text-slate-800'
          }`}
        >
          <Briefcase className="h-4 w-4" />
          Designations
        </button>
      </div>

      {/* Filters */}
      <div className="card p-4">
        <div className={`grid gap-3 ${tab === 'designations' ? 'sm:grid-cols-3' : 'sm:grid-cols-2'}`}>
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
            <input
              type="text"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder={tab === 'departments' ? 'Search code or name...' : 'Search designation title...'}
              className="input-field pl-9"
            />
          </div>
          {tab === 'designations' && (
            <select
              value={deptFilter}
              onChange={(e) => setDeptFilter(e.target.value)}
              className="input-field"
            >
              <option value="">All Departments</option>
              {departments.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.name} ({d.code})
                </option>
              ))}
            </select>
          )}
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

      {/* Content table */}
      {tab === 'departments' ? (
        <div className="card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
              <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-5 py-3.5">Code</th>
                  <th className="px-5 py-3.5">Department</th>
                  <th className="px-5 py-3.5">Description</th>
                  <th className="px-5 py-3.5">Designations</th>
                  <th className="px-5 py-3.5">Status</th>
                  {isAdmin && <th className="px-5 py-3.5 text-right">Actions</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 bg-white">
                {loading ? (
                  <tr>
                    <td colSpan={isAdmin ? 6 : 5} className="px-5 py-10 text-center text-slate-400">
                      Loading departments...
                    </td>
                  </tr>
                ) : departments.length === 0 ? (
                  <tr>
                    <td colSpan={isAdmin ? 6 : 5} className="px-5 py-10 text-center text-slate-400">
                      No departments found.
                    </td>
                  </tr>
                ) : (
                  departments.map((d) => (
                    <tr key={d.id} className="hover:bg-slate-50/70">
                      <td className="whitespace-nowrap px-5 py-3.5 font-mono text-xs font-semibold text-brand-700">
                        {d.code}
                      </td>
                      <td className="whitespace-nowrap px-5 py-3.5 font-medium text-slate-900">{d.name}</td>
                      <td className="max-w-xs truncate px-5 py-3.5 text-slate-500">{d.description || '—'}</td>
                      <td className="whitespace-nowrap px-5 py-3.5 text-slate-700">{d.designationCount}</td>
                      <td className="whitespace-nowrap px-5 py-3.5">
                        <StatusBadge active={d.active} />
                      </td>
                      {isAdmin && (
                        <td className="whitespace-nowrap px-5 py-3.5 text-right">
                          <div className="inline-flex items-center gap-1">
                            <button
                              type="button"
                              onClick={() => openEditDept(d)}
                              className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-slate-800"
                              title="Edit department"
                            >
                              <Pencil className="h-4 w-4" />
                            </button>
                            <button
                              type="button"
                              onClick={() => toggleDept(d)}
                              className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-rose-700"
                              title={d.active ? 'Deactivate' : 'Activate'}
                            >
                              <Power className="h-4 w-4" />
                            </button>
                          </div>
                        </td>
                      )}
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
            <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
              <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-5 py-3.5">Title</th>
                  <th className="px-5 py-3.5">Department</th>
                  <th className="px-5 py-3.5">Level</th>
                  <th className="px-5 py-3.5">Status</th>
                  {isAdmin && <th className="px-5 py-3.5 text-right">Actions</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 bg-white">
                {loading ? (
                  <tr>
                    <td colSpan={isAdmin ? 5 : 4} className="px-5 py-10 text-center text-slate-400">
                      Loading designations...
                    </td>
                  </tr>
                ) : designations.length === 0 ? (
                  <tr>
                    <td colSpan={isAdmin ? 5 : 4} className="px-5 py-10 text-center text-slate-400">
                      No designations found.
                    </td>
                  </tr>
                ) : (
                  designations.map((g) => (
                    <tr key={g.id} className="hover:bg-slate-50/70">
                      <td className="whitespace-nowrap px-5 py-3.5 font-medium text-slate-900">{g.title}</td>
                      <td className="whitespace-nowrap px-5 py-3.5 text-slate-600">
                        {g.departmentName}{' '}
                        <span className="font-mono text-xs text-slate-400">({g.departmentCode})</span>
                      </td>
                      <td className="whitespace-nowrap px-5 py-3.5 text-slate-600">{g.level || '—'}</td>
                      <td className="whitespace-nowrap px-5 py-3.5">
                        <StatusBadge active={g.active} />
                      </td>
                      {isAdmin && (
                        <td className="whitespace-nowrap px-5 py-3.5 text-right">
                          <div className="inline-flex items-center gap-1">
                            <button
                              type="button"
                              onClick={() => openEditDesig(g)}
                              className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-slate-800"
                              title="Edit designation"
                            >
                              <Pencil className="h-4 w-4" />
                            </button>
                            <button
                              type="button"
                              onClick={() => toggleDesig(g)}
                              className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-rose-700"
                              title={g.active ? 'Deactivate' : 'Activate'}
                            >
                              <Power className="h-4 w-4" />
                            </button>
                          </div>
                        </td>
                      )}
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Department Modal */}
      <Modal
        open={deptModalOpen}
        title={editingDept ? 'Edit Department' : 'Add Department'}
        onClose={() => setDeptModalOpen(false)}
      >
        <form onSubmit={submitDept} className="space-y-4">
          {deptError && (
            <div className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
              {deptError}
            </div>
          )}
          <div>
            <label className="label">Code</label>
            <input
              type="text"
              required
              minLength={2}
              maxLength={20}
              value={deptForm.code}
              onChange={(e) => setDeptForm({ ...deptForm, code: e.target.value })}
              className="input-field uppercase"
              placeholder="e.g. ENG"
            />
          </div>
          <div>
            <label className="label">Name</label>
            <input
              type="text"
              required
              minLength={2}
              maxLength={100}
              value={deptForm.name}
              onChange={(e) => setDeptForm({ ...deptForm, name: e.target.value })}
              className="input-field"
              placeholder="e.g. Engineering"
            />
          </div>
          <div>
            <label className="label">Description</label>
            <textarea
              rows={3}
              maxLength={255}
              value={deptForm.description}
              onChange={(e) => setDeptForm({ ...deptForm, description: e.target.value })}
              className="input-field"
              placeholder="Optional short description"
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setDeptModalOpen(false)} className="btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={saving} className="btn-primary">
              {saving ? 'Saving...' : editingDept ? 'Save Changes' : 'Create Department'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Designation Modal */}
      <Modal
        open={desigModalOpen}
        title={editingDesig ? 'Edit Designation' : 'Add Designation'}
        onClose={() => setDesigModalOpen(false)}
      >
        <form onSubmit={submitDesig} className="space-y-4">
          {desigError && (
            <div className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
              {desigError}
            </div>
          )}
          <div>
            <label className="label">Department</label>
            <select
              required
              value={desigForm.departmentId}
              onChange={(e) => setDesigForm({ ...desigForm, departmentId: e.target.value })}
              className="input-field"
            >
              <option value="">Select department</option>
              {departments.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.name} ({d.code})
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="label">Title</label>
            <input
              type="text"
              required
              minLength={2}
              maxLength={100}
              value={desigForm.title}
              onChange={(e) => setDesigForm({ ...desigForm, title: e.target.value })}
              className="input-field"
              placeholder="e.g. Software Engineer"
            />
          </div>
          <div>
            <label className="label">Level (optional)</label>
            <input
              type="text"
              maxLength={40}
              value={desigForm.level}
              onChange={(e) => setDesigForm({ ...desigForm, level: e.target.value })}
              className="input-field"
              placeholder="e.g. L1, L2, Manager"
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setDesigModalOpen(false)} className="btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={saving} className="btn-primary">
              {saving ? 'Saving...' : editingDesig ? 'Save Changes' : 'Create Designation'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  )
}
