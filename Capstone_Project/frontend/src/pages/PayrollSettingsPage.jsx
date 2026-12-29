import { useCallback, useEffect, useState } from 'react'
import { AlertCircle, CheckCircle2, Plus, Save, Trash2 } from 'lucide-react'
import api, { extractErrorMessage } from '../api/client'

export default function PayrollSettingsPage() {
  const [settings, setSettings] = useState(null)
  const [ptSlabs, setPtSlabs] = useState([])
  const [tdsSlabs, setTdsSlabs] = useState([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [feedback, setFeedback] = useState({ type: '', message: '' })

  const showToast = (type, message) => {
    setFeedback({ type, message })
    setTimeout(() => setFeedback({ type: '', message: '' }), 4000)
  }

  const loadAll = useCallback(async () => {
    setLoading(true)
    try {
      const [sRes, slabRes] = await Promise.all([
        api.get('/payroll/settings'),
        api.get('/payroll/settings/slabs'),
      ])
      setSettings(sRes.data)
      setPtSlabs(slabRes.data.filter((s) => s.taxType === 'PT'))
      setTdsSlabs(slabRes.data.filter((s) => s.taxType === 'TDS'))
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    loadAll()
  }, [loadAll])

  const saveSettings = async (e) => {
    e.preventDefault()
    setSaving(true)
    try {
      const { data } = await api.put('/payroll/settings', {
        ...settings,
        pfEmployeePercent: Number(settings.pfEmployeePercent),
        pfEmployerPercent: Number(settings.pfEmployerPercent),
        pfWageCeiling: Number(settings.pfWageCeiling),
        esiEmployeePercent: Number(settings.esiEmployeePercent),
        esiEmployerPercent: Number(settings.esiEmployerPercent),
        esiGrossCeiling: Number(settings.esiGrossCeiling),
        standardDeductionAnnual: Number(settings.standardDeductionAnnual),
        workingDaysBasis: Number(settings.workingDaysBasis),
      })
      setSettings(data)
      showToast('success', 'Payroll settings saved. Existing finalized payslips remain unchanged.')
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const saveSlabs = async (taxType, list) => {
    setSaving(true)
    try {
      const payload = list.map((s, idx) => ({
        taxType,
        minAmount: Number(s.minAmount),
        maxAmount: s.maxAmount === '' || s.maxAmount === null ? null : Number(s.maxAmount),
        rateType: s.rateType,
        rateValue: Number(s.rateValue),
        sortOrder: idx + 1,
        active: true,
      }))
      const { data } = await api.put(`/payroll/settings/slabs/${taxType}`, payload)
      if (taxType === 'PT') setPtSlabs(data)
      else setTdsSlabs(data)
      showToast('success', `${taxType} slabs updated successfully.`)
    } catch (err) {
      showToast('error', extractErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  if (loading || !settings) {
    return <div className="card p-10 text-center text-sm text-slate-400">Loading payroll settings...</div>
  }

  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-xl font-bold text-slate-900">Payroll Settings &amp; Tax Slabs</h2>
        <p className="text-sm text-slate-500">
          Changes apply only to future payroll runs. Finalized payslips are locked snapshots and never change.
        </p>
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

      {/* PF / ESI / General Rules */}
      <form onSubmit={saveSettings} className="card space-y-5 p-6">
        <h3 className="text-base font-semibold text-slate-900">Statutory Rules (PF, ESI &amp; TDS)</h3>

        <div className="grid gap-4 sm:grid-cols-3">
          <NumField
            label="PF Employee (%)"
            step="0.01"
            value={settings.pfEmployeePercent}
            onChange={(v) => setSettings({ ...settings, pfEmployeePercent: v })}
          />
          <NumField
            label="PF Employer (%)"
            step="0.01"
            value={settings.pfEmployerPercent}
            onChange={(v) => setSettings({ ...settings, pfEmployerPercent: v })}
          />
          <NumField
            label="PF Wage Ceiling (₹)"
            step="1"
            value={settings.pfWageCeiling}
            onChange={(v) => setSettings({ ...settings, pfWageCeiling: v })}
          />
          <NumField
            label="ESI Employee (%)"
            step="0.01"
            value={settings.esiEmployeePercent}
            onChange={(v) => setSettings({ ...settings, esiEmployeePercent: v })}
          />
          <NumField
            label="ESI Employer (%)"
            step="0.01"
            value={settings.esiEmployerPercent}
            onChange={(v) => setSettings({ ...settings, esiEmployerPercent: v })}
          />
          <NumField
            label="ESI Gross Threshold (₹)"
            step="1"
            value={settings.esiGrossCeiling}
            onChange={(v) => setSettings({ ...settings, esiGrossCeiling: v })}
          />
          <NumField
            label="Annual Std. Deduction (₹)"
            step="100"
            value={settings.standardDeductionAnnual}
            onChange={(v) => setSettings({ ...settings, standardDeductionAnnual: v })}
          />
          <div>
            <label className="label">Working Days Basis</label>
            <input
              type="number"
              min={0}
              max={31}
              value={settings.workingDaysBasis}
              onChange={(e) => setSettings({ ...settings, workingDaysBasis: e.target.value })}
              className="input-field"
            />
            <p className="mt-1 text-[11px] text-slate-400">0 = calendar days in month (e.g. 30/31)</p>
          </div>
          <div className="flex items-center pt-5">
            <label className="flex items-center gap-2 text-sm font-medium text-slate-700">
              <input
                type="checkbox"
                checked={settings.tdsEnabled}
                onChange={(e) => setSettings({ ...settings, tdsEnabled: e.target.checked })}
                className="h-4 w-4 rounded border-slate-300 text-brand-600 focus:ring-brand-500"
              />
              Enable Simplified TDS
            </label>
          </div>
        </div>

        <div className="flex justify-end border-t border-slate-100 pt-4">
          <button type="submit" disabled={saving} className="btn-primary">
            <Save className="h-4 w-4" />
            {saving ? 'Saving...' : 'Save Settings'}
          </button>
        </div>
      </form>

      {/* PT Slabs */}
      <SlabEditor
        title="Professional Tax (PT) — Monthly Slabs"
        subtitle="Matched against monthly Gross Pay."
        taxType="PT"
        slabs={ptSlabs}
        setSlabs={setPtSlabs}
        defaultRateType="FLAT"
        saving={saving}
        onSave={() => saveSlabs('PT', ptSlabs)}
      />

      {/* TDS Slabs */}
      <SlabEditor
        title="Income Tax (TDS) — Annual Progressive Slabs"
        subtitle="Applied to projected annual taxable income (Gross × 12 − Std. Deduction), then divided by 12."
        taxType="TDS"
        slabs={tdsSlabs}
        setSlabs={setTdsSlabs}
        defaultRateType="PERCENT"
        saving={saving}
        onSave={() => saveSlabs('TDS', tdsSlabs)}
      />
    </div>
  )
}

function NumField({ label, value, onChange, step = '1' }) {
  return (
    <div>
      <label className="label">{label}</label>
      <input
        type="number"
        required
        min={0}
        step={step}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        className="input-field"
      />
    </div>
  )
}

function SlabEditor({ title, subtitle, slabs, setSlabs, defaultRateType, saving, onSave }) {
  const update = (idx, field, value) => {
    setSlabs((prev) => prev.map((row, i) => (i === idx ? { ...row, [field]: value } : row)))
  }

  const addRow = () => {
    setSlabs((prev) => [
      ...prev,
      { minAmount: 0, maxAmount: '', rateType: defaultRateType, rateValue: 0 },
    ])
  }

  const removeRow = (idx) => {
    setSlabs((prev) => prev.filter((_, i) => i !== idx))
  }

  return (
    <div className="card space-y-4 p-6">
      <div className="flex flex-col justify-between gap-2 sm:flex-row sm:items-center">
        <div>
          <h3 className="text-base font-semibold text-slate-900">{title}</h3>
          <p className="text-xs text-slate-500">{subtitle}</p>
        </div>
        <button type="button" onClick={addRow} className="btn-secondary text-xs">
          <Plus className="h-3.5 w-3.5" /> Add Slab
        </button>
      </div>

      <div className="overflow-x-auto">
        <table className="min-w-full divide-y divide-slate-200 text-left text-xs">
          <thead className="bg-slate-50 font-semibold uppercase text-slate-500">
            <tr>
              <th className="px-3 py-2">Min (₹)</th>
              <th className="px-3 py-2">Max (₹, blank = no cap)</th>
              <th className="px-3 py-2">Type</th>
              <th className="px-3 py-2">Value</th>
              <th className="px-3 py-2 text-right">Remove</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {slabs.map((s, idx) => (
              <tr key={idx}>
                <td className="px-3 py-2">
                  <input
                    type="number"
                    min={0}
                    step="0.01"
                    value={s.minAmount}
                    onChange={(e) => update(idx, 'minAmount', e.target.value)}
                    className="input-field py-1 text-xs"
                  />
                </td>
                <td className="px-3 py-2">
                  <input
                    type="number"
                    min={0}
                    step="0.01"
                    placeholder="No limit"
                    value={s.maxAmount ?? ''}
                    onChange={(e) => update(idx, 'maxAmount', e.target.value)}
                    className="input-field py-1 text-xs"
                  />
                </td>
                <td className="px-3 py-2">
                  <select
                    value={s.rateType}
                    onChange={(e) => update(idx, 'rateType', e.target.value)}
                    className="input-field py-1 text-xs"
                  >
                    <option value="FLAT">FLAT (₹)</option>
                    <option value="PERCENT">PERCENT (%)</option>
                  </select>
                </td>
                <td className="px-3 py-2">
                  <input
                    type="number"
                    min={0}
                    step="0.01"
                    value={s.rateValue}
                    onChange={(e) => update(idx, 'rateValue', e.target.value)}
                    className="input-field py-1 text-xs"
                  />
                </td>
                <td className="px-3 py-2 text-right">
                  <button
                    type="button"
                    onClick={() => removeRow(idx)}
                    className="rounded p-1 text-slate-400 hover:bg-rose-50 hover:text-rose-600"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="flex justify-end">
        <button type="button" disabled={saving || slabs.length === 0} onClick={onSave} className="btn-primary text-xs">
          <Save className="h-3.5 w-3.5" /> Save Slabs
        </button>
      </div>
    </div>
  )
}
