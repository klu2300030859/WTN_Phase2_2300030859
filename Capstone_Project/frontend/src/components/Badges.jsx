const ROLE_STYLES = {
  ADMIN: 'bg-purple-50 text-purple-700 ring-purple-600/20',
  HR: 'bg-sky-50 text-sky-700 ring-sky-600/20',
  EMPLOYEE: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
}

export function RoleBadge({ role }) {
  const style = ROLE_STYLES[role] || 'bg-slate-100 text-slate-700 ring-slate-500/20'
  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1 ring-inset ${style}`}>
      {role}
    </span>
  )
}

export function StatusBadge({ active }) {
  return active ? (
    <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-50 px-2.5 py-0.5 text-xs font-medium text-emerald-700 ring-1 ring-inset ring-emerald-600/20">
      <span className="h-1.5 w-1.5 rounded-full bg-emerald-500" />
      Active
    </span>
  ) : (
    <span className="inline-flex items-center gap-1.5 rounded-full bg-rose-50 px-2.5 py-0.5 text-xs font-medium text-rose-700 ring-1 ring-inset ring-rose-600/20">
      <span className="h-1.5 w-1.5 rounded-full bg-rose-500" />
      Inactive
    </span>
  )
}
