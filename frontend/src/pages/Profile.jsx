import { useState } from 'react'

const EMPTY_PROFILE = {
  displayName: '',
  businessName: '',
  headline: '',
  biography: '',
  yearsExperience: '',
  coverageArea: '',
  serviceCity: '',
  serviceCountry: '',
}

export default function Profile({ profile, onSave, saving }) {
  const [form, setForm] = useState({
    ...EMPTY_PROFILE,
    ...(profile || {}),
    yearsExperience: profile?.yearsExperience ?? '',
  })

  function updateField(event) {
    const { name, value } = event.target
    setForm((current) => ({ ...current, [name]: value }))
  }

  function submit(event) {
    event.preventDefault()
    onSave({
      ...form,
      yearsExperience:
        form.yearsExperience === '' ? null : Number(form.yearsExperience),
    })
  }

  return (
    <div className="page-stack">
      <section className="page-heading">
        <div>
          <p className="eyebrow">Provider profile</p>
          <h1>Business information</h1>
          <p>Keep your professional details accurate and easy to understand.</p>
        </div>
      </section>

      <form className="panel form-panel" onSubmit={submit}>
        <div className="form-section">
          <h2>Professional identity</h2>
          <p>Information customers see when choosing a provider.</p>
          <div className="form-grid">
            <label>
              <span>Display name *</span>
              <input name="displayName" value={form.displayName} onChange={updateField} required />
            </label>
            <label>
              <span>Business name</span>
              <input name="businessName" value={form.businessName} onChange={updateField} />
            </label>
            <label className="full-width">
              <span>Headline</span>
              <input name="headline" value={form.headline} onChange={updateField} maxLength={160} />
            </label>
            <label className="full-width">
              <span>Biography</span>
              <textarea name="biography" value={form.biography} onChange={updateField} rows={5} />
            </label>
            <label>
              <span>Years of experience</span>
              <input
                name="yearsExperience"
                type="number"
                min="0"
                value={form.yearsExperience}
                onChange={updateField}
              />
            </label>
          </div>
        </div>

        <div className="form-section">
          <h2>Service location</h2>
          <p>Tell customers where you can provide your services.</p>
          <div className="form-grid">
            <label>
              <span>Coverage area</span>
              <input name="coverageArea" value={form.coverageArea} onChange={updateField} />
            </label>
            <label>
              <span>City</span>
              <input name="serviceCity" value={form.serviceCity} onChange={updateField} />
            </label>
            <label>
              <span>Country</span>
              <input name="serviceCountry" value={form.serviceCountry} onChange={updateField} />
            </label>
          </div>
        </div>

        <div className="form-actions">
          <button className="btn btn-primary" type="submit" disabled={saving}>
            {saving ? 'Saving...' : 'Save profile'}
          </button>
        </div>
      </form>
    </div>
  )
}
