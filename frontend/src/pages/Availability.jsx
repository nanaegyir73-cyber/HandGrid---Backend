import { useState } from 'react'

const WORKING_DAYS = ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday']

export default function Availability({ profile, onSave, saving }) {
  const [isAvailable, setIsAvailable] = useState(Boolean(profile?.isAvailable))
  const [workingDays, setWorkingDays] = useState(profile?.workingDays || [])
  const [startTime, setStartTime] = useState(profile?.workingHours?.start || '08:00')
  const [endTime, setEndTime] = useState(profile?.workingHours?.end || '17:00')

  function toggleDay(day) {
    setWorkingDays((current) =>
      current.includes(day) ? current.filter((item) => item !== day) : [...current, day],
    )
  }

  function submit(event) {
    event.preventDefault()
    onSave({
      isAvailable,
      workingDays,
      workingHours: { start: startTime, end: endTime },
    })
  }

  return (
    <div className="page-stack">
      <section className="page-heading">
        <div>
          <p className="eyebrow">Availability</p>
          <h1>Working schedule</h1>
          <p>Choose when customers can request your services.</p>
        </div>
      </section>

      <form className="panel form-panel" onSubmit={submit}>
        <div className="availability-toggle">
          <div>
            <h2>Available for work</h2>
            <p>Turn this off when you cannot accept new jobs.</p>
          </div>
          <div className="form-check form-switch">
            <input
              className="form-check-input"
              type="checkbox"
              role="switch"
              checked={isAvailable}
              onChange={(event) => setIsAvailable(event.target.checked)}
              aria-label="Available for work"
            />
          </div>
        </div>

        <div className="form-section">
          <h2>Working days</h2>
          <p>Select the days you normally accept jobs.</p>
          <div className="day-grid">
            {WORKING_DAYS.map((day) => (
              <label className={workingDays.includes(day) ? 'day-chip selected' : 'day-chip'} key={day}>
                <input
                  type="checkbox"
                  checked={workingDays.includes(day)}
                  onChange={() => toggleDay(day)}
                />
                {day.slice(0, 3)}
              </label>
            ))}
          </div>
        </div>

        <div className="form-section">
          <h2>Working hours</h2>
          <div className="form-grid">
            <label>
              <span>Starts at</span>
              <input type="time" value={startTime} onChange={(event) => setStartTime(event.target.value)} />
            </label>
            <label>
              <span>Ends at</span>
              <input type="time" value={endTime} onChange={(event) => setEndTime(event.target.value)} />
            </label>
          </div>
        </div>

        <div className="form-actions">
          <button className="btn btn-primary" type="submit" disabled={saving}>
            {saving ? 'Saving...' : 'Save availability'}
          </button>
        </div>
      </form>
    </div>
  )
}
