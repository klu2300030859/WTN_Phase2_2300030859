import { Construction } from 'lucide-react'

export default function ComingSoonPage({ title, step }) {
  return (
    <div className="card mx-auto max-w-xl p-10 text-center">
      <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-xl bg-amber-50 text-amber-600">
        <Construction className="h-6 w-6" />
      </div>
      <h2 className="text-lg font-semibold text-slate-900">{title}</h2>
      <p className="mt-2 text-sm text-slate-500">
        This module is queued for <strong>{step}</strong> in the module-by-module build plan.
      </p>
    </div>
  )
}
