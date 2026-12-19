import { useMemo, useState } from 'react'
import StatusBadge from '../components/StatusBadge.jsx'

const FILTERS = [
  ['ALL', 'All jobs'],
  ['PENDING', 'Pending'],
  ['CONFIRMED', 'Accepted'],
  ['IN_PROGRESS', 'In progress'],
  ['COMPLETED', 'Completed'],
]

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

export default function Jobs({ jobs, onTransition, transitioning }) {
  const [filter, setFilter] = useState('ALL')
  const [reason, setReason] = useState({})

  const visibleJobs = useMemo(
    () => jobs.filter((job) => filter === 'ALL' || job.status === filter),
    [filter, jobs],
  )

  function action(job, action) {
    onTransition(job.id, action, action === 'reject' ? reason[job.id] : undefined)
  }

  return (
    <div className="page-stack">
      <section className="page-heading">
        <div>
          <p className="eyebrow">Job management</p>
          <h1>Requests and active jobs</h1>
          <p>Review requests and keep every job moving.</p>
        </div>
      </section>

      <div className="filter-tabs" role="tablist" aria-label="Filter jobs">
        {FILTERS.map(([value, label]) => (
          <button
            type="button"
            className={filter === value ? 'active' : ''}
            onClick={() => setFilter(value)}
            key={value}
          >
            {label}
          </button>
        ))}
      </div>

      {visibleJobs.length === 0 ? (
        <div className="panel empty-state">
          <i className="bi bi-inbox"></i>
          <h2>No jobs in this view</h2>
          <p>Jobs assigned to you will appear here.</p>
        </div>
      ) : (
        <section className="job-list">
          {visibleJobs.map((job) => (
            <article className="panel job-card" key={job.id || job.publicId}>
              <div className="job-card-heading">
                <div>
                  <p className="eyebrow">{job.publicId || `Job ${job.id}`}</p>
                  <h2>{job.serviceName || job.service?.name || 'Service request'}</h2>
                </div>
                <StatusBadge status={job.status} />
              </div>

              <dl className="job-details">
                <div>
                  <dt>Customer</dt>
                  <dd>{job.customerName || job.customer?.name || 'Customer'}</dd>
                </div>
                <div>
                  <dt>Scheduled</dt>
                  <dd>{formatDate(job.scheduledStart)}</dd>
                </div>
                <div>
                  <dt>Price</dt>
                  <dd>{formatMoney(job.quotedAmount, job.currency)}</dd>
                </div>
                <div>
                  <dt>Location</dt>
                  <dd>{job.serviceArea || job.serviceCity || 'Location pending'}</dd>
                </div>
              </dl>

              {job.customerNotes && (
                <div className="job-note">
                  <strong>Customer note</strong>
                  <p>{job.customerNotes}</p>
                </div>
              )}

              {job.status === 'PENDING' && (
                <div className="job-actions">
                  <button
                    className="btn btn-primary"
                    type="button"
                    disabled={transitioning === job.id}
                    onClick={() => action(job, 'accept')}
                  >
                    Accept
                  </button>
                  <input
                    value={reason[job.id] || ''}
                    onChange={(event) =>
                      setReason((current) => ({ ...current, [job.id]: event.target.value }))
                    }
                    placeholder="Rejection reason"
                    aria-label="Rejection reason"
                  />
                  <button
                    className="btn btn-outline-danger"
                    type="button"
                    disabled={transitioning === job.id}
                    onClick={() => action(job, 'reject')}
                  >
                    Reject
                  </button>
                </div>
              )}

              {job.status === 'CONFIRMED' && (
                <div className="job-actions">
                  <button
                    className="btn btn-primary"
                    type="button"
                    disabled={transitioning === job.id}
                    onClick={() => action(job, 'start')}
                  >
                    Start job
                  </button>
                </div>
              )}

              {job.status === 'IN_PROGRESS' && (
                <div className="job-actions">
                  <button
                    className="btn btn-primary"
                    type="button"
                    disabled={transitioning === job.id}
                    onClick={() => action(job, 'complete')}
                  >
                    Mark complete
                  </button>
                </div>
              )}
            </article>
          ))}
        </section>
      )}
    </div>
  )
}
