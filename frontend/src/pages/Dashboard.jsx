import StatusBadge from '../components/StatusBadge.jsx'

function formatDate(value) {
  if (!value) return 'Not scheduled'
  return new Intl.DateTimeFormat('en', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(value))
}

function formatMoney(amount, currency = 'GHS') {
  if (amount === null || amount === undefined) return 'Price pending'
  return new Intl.NumberFormat('en', {
    style: 'currency',
    currency,
    maximumFractionDigits: 2,
  }).format(amount)
}

export default function Dashboard({ profile, jobs, onNavigate }) {
  const metrics = [
    ['Total jobs', jobs.length, 'bi-briefcase'],
    ['Pending', jobs.filter((job) => job.status === 'PENDING').length, 'bi-hourglass-split'],
    ['Accepted', jobs.filter((job) => job.status === 'CONFIRMED').length, 'bi-check2-circle'],
    ['In progress', jobs.filter((job) => job.status === 'IN_PROGRESS').length, 'bi-play-circle'],
    ['Completed', jobs.filter((job) => job.status === 'COMPLETED').length, 'bi-check-circle'],
    ['Cancelled', jobs.filter((job) => job.status === 'CANCELLED').length, 'bi-x-circle'],
  ]

  const recentJobs = [...jobs]
    .sort((a, b) => new Date(b.createdAt || 0) - new Date(a.createdAt || 0))
    .slice(0, 5)

  return (
    <div className="page-stack">
      <section className="page-heading">
        <div>
          <p className="eyebrow">Provider operations</p>
          <h1>Good day, {profile?.displayName || profile?.businessName || 'Provider'}</h1>
          <p>Here is what needs your attention today.</p>
        </div>
        <button className="btn btn-primary" type="button" onClick={() => onNavigate('jobs')}>
          <i className="bi bi-list-check"></i>
          View jobs
        </button>
      </section>

      <section className="metric-grid" aria-label="Job summary">
        {metrics.map(([label, value, icon]) => (
          <article className="metric-card" key={label}>
            <span className="metric-icon"><i className={`bi ${icon}`}></i></span>
            <div>
              <strong>{value}</strong>
              <span>{label}</span>
            </div>
          </article>
        ))}
      </section>

      <section className="dashboard-grid">
        <article className="panel">
          <div className="panel-heading">
            <div>
              <p className="eyebrow">Recent activity</p>
              <h2>Latest jobs</h2>
            </div>
            <button className="btn btn-link" type="button" onClick={() => onNavigate('jobs')}>
              View all
            </button>
          </div>

          {recentJobs.length === 0 ? (
            <div className="empty-state">
              <i className="bi bi-inbox"></i>
              <h3>No jobs yet</h3>
              <p>New requests assigned to you will appear here.</p>
            </div>
          ) : (
            <div className="table-responsive">
              <table className="table align-middle">
                <thead>
                  <tr>
                    <th>Service</th>
                    <th>Schedule</th>
                    <th>Price</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {recentJobs.map((job) => (
                    <tr key={job.id || job.publicId}>
                      <td>
                        <strong>{job.serviceName || job.service?.name || 'Service request'}</strong>
                        <span className="table-subtext">{job.publicId || `Job ${job.id}`}</span>
                      </td>
                      <td>{formatDate(job.scheduledStart)}</td>
                      <td>{formatMoney(job.quotedAmount, job.currency)}</td>
                      <td><StatusBadge status={job.status} /></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </article>

        <article className="panel availability-summary">
          <div className="panel-heading">
            <div>
              <p className="eyebrow">Availability</p>
              <h2>Your status</h2>
            </div>
            <span className={`availability-dot ${profile?.isAvailable ? 'is-on' : ''}`}></span>
          </div>
          <strong>{profile?.isAvailable ? 'Available for work' : 'Currently unavailable'}</strong>
          <p>Keep your availability current so customers can request the right time.</p>
          <button className="btn btn-outline-primary" type="button" onClick={() => onNavigate('availability')}>
            Manage availability
          </button>
        </article>
      </section>
    </div>
  )
}
