import { useEffect, useState } from 'react'
import { AlertCircle, Briefcase, Building2, Calendar, CreditCard, Mail, MapPin, Phone, User } from 'lucide-react'
import api, { extractErrorMessage } from '../api/client'

export default function MyProfilePage() {
  const [profile, setProfile] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    api.get('/employees/me')
      .then(({ data }) => setProfile(data))
      .catch((err) => setError(extractErrorMessage(err, 'Could not load your employee profile.')))
      .finally(() => setLoading(false))
  }, [])

  if (loading) {
    return <div className="card p-10 text-center text-sm text-slate-400">Loading your profile...</div>
  }

  if (error) {
    return (
      <div className="card mx-auto max-w-lg p-8 text-center">
        <AlertCircle className="mx-auto mb-3 h-8 w-8 text-amber-500" />
        <h2 className="text-base font-semibold text-slate-900">Profile Not Available</h2>
        <p className="mt-1 text-sm text-slate-500">{error}</p>
      </div>
    )
  }

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <div>
        <h2 className="text-xl font-bold text-slate-900">My Profile</h2>
        <p className="text-sm text-slate-500">Your personal and employment details (read-only).</p>
      </div>

      <div className="card p-6">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-center">
          <div className="flex h-16 w-16 shrink-0 items-center justify-center rounded-2xl bg-brand-600 text-xl font-bold text-white">
            {profile.firstName[0]}
            {profile.lastName[0]}
          </div>
          <div>
            <h3 className="text-xl font-bold text-slate-900">{profile.fullName}</h3>
            <p className="text-sm text-slate-600">
              {profile.designationTitle} • {profile.departmentName}
            </p>
            <span className="mt-1 inline-block rounded-full bg-brand-50 px-2.5 py-0.5 font-mono text-xs font-semibold text-brand-700">
              {profile.employeeCode}
            </span>
          </div>
        </div>
      </div>

      <div className="grid gap-4 sm:grid-cols-2">
        <div className="card space-y-3 p-5">
          <h4 className="text-xs font-semibold uppercase tracking-wide text-slate-500">Employment</h4>
          <InfoRow icon={Building2} label="Department" value={profile.departmentName} />
          <InfoRow icon={Briefcase} label="Designation" value={profile.designationTitle} />
          <InfoRow icon={Calendar} label="Date of Joining" value={profile.dateOfJoining} />
          <InfoRow icon={User} label="Status" value={profile.status} />
        </div>

        <div className="card space-y-3 p-5">
          <h4 className="text-xs font-semibold uppercase tracking-wide text-slate-500">Contact &amp; Banking</h4>
          <InfoRow icon={Mail} label="Email" value={profile.email} />
          <InfoRow icon={Phone} label="Phone" value={profile.phone || '—'} />
          <InfoRow icon={MapPin} label="Address" value={profile.address || '—'} />
          <InfoRow
            icon={CreditCard}
            label="Salary Bank"
            value={
              profile.bankName
                ? `${profile.bankName} (•••• ${profile.bankAccountLast4 || '----'})`
                : '—'
            }
          />
        </div>
      </div>
    </div>
  )
}

function InfoRow({ icon: Icon, label, value }) {
  return (
    <div className="flex items-start gap-3 text-sm">
      <Icon className="mt-0.5 h-4 w-4 shrink-0 text-slate-400" />
      <div>
        <p className="text-xs text-slate-500">{label}</p>
        <p className="font-medium text-slate-800">{value}</p>
      </div>
    </div>
  )
}
