import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { AlertCircle, ShieldCheck, Wallet } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { extractErrorMessage } from '../api/client'

export default function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError('')
    setSubmitting(true)
    try {
      await login(username.trim(), password)
      navigate('/')
    } catch (err) {
      setError(extractErrorMessage(err, 'Invalid username or password.'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="flex min-h-screen flex-col justify-center bg-gradient-to-br from-slate-900 via-slate-800 to-brand-900 px-4 py-12">
      <div className="mx-auto w-full max-w-md">
        <div className="mb-8 text-center">
          <div className="mx-auto mb-4 flex h-14 w-14 items-center justify-center rounded-2xl bg-brand-600 text-white shadow-lg shadow-brand-900/40">
            <Wallet className="h-7 w-7" />
          </div>
          <h1 className="text-2xl font-bold tracking-tight text-white">PayFlow</h1>
          <p className="mt-1 text-sm text-slate-300">Employee Management &amp; Payroll System</p>
        </div>

        <div className="rounded-2xl border border-slate-200/10 bg-white p-8 shadow-2xl">
          <div className="mb-6">
            <h2 className="text-lg font-semibold text-slate-900">Sign in to your account</h2>
            <p className="mt-1 text-sm text-slate-500">
              Use your assigned credentials to access your role workspace.
            </p>
          </div>

          {error && (
            <div className="mb-5 flex items-start gap-2.5 rounded-lg border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-sm text-rose-700">
              <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
              <span>{error}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <label htmlFor="username" className="label">
                Username
              </label>
              <input
                id="username"
                type="text"
                autoComplete="username"
                required
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                placeholder="e.g. admin"
                className="input-field"
              />
            </div>

            <div>
              <label htmlFor="password" className="label">
                Password
              </label>
              <input
                id="password"
                type="password"
                autoComplete="current-password"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Enter your password"
                className="input-field"
              />
            </div>

            <button type="submit" disabled={submitting} className="btn-primary mt-2 w-full py-2.5">
              {submitting ? 'Signing in...' : 'Sign in'}
            </button>
          </form>

          <div className="mt-6 rounded-xl border border-slate-200 bg-slate-50 p-4">
            <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wide text-slate-600">
              <ShieldCheck className="h-4 w-4 text-brand-600" />
              Demo Accounts (configured in .env)
            </div>
            <div className="mt-2 grid grid-cols-3 gap-2 text-xs text-slate-600">
              <div className="rounded-md bg-white px-2.5 py-1.5 text-center shadow-sm">
                <p className="font-semibold text-slate-800">ADMIN</p>
                <p className="font-mono text-[11px] text-slate-500">admin</p>
              </div>
              <div className="rounded-md bg-white px-2.5 py-1.5 text-center shadow-sm">
                <p className="font-semibold text-slate-800">HR</p>
                <p className="font-mono text-[11px] text-slate-500">hr.manager</p>
              </div>
              <div className="rounded-md bg-white px-2.5 py-1.5 text-center shadow-sm">
                <p className="font-semibold text-slate-800">EMPLOYEE</p>
                <p className="font-mono text-[11px] text-slate-500">employee</p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}
