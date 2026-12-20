import { useMemo, useState } from 'react'
import StatusBadge from '../components/StatusBadge.jsx'

const FILTERS = [
  ['ALL', 'All jobs'],
  ['PENDING', 'Requests'],
  ['CONFIRMED', 'Accepted'],
  ['IN_PROGRESS', 'In progress'],
  ['COMPLETED', 'Completed'],
  ['CANCELLED', 'Cancelled'],
  ['REJECTED', 'Rejected'],
]

const EXECUTION_STEPS = [
  ['PENDING', 'Request'],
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

function jobTitle(job) {
  return job.serviceTitle || job.serviceName || job.service?.name || 'Service request'
}

function executionStep(status) {
  if (status === 'CANCELLED' || status === 'REJECTED') return -1
  return EXECUTION_STEPS.findIndex(([value]) => value === status)
}

export default function Jobs({ jobs, onTransition, transitioning }) {
  const [filter, setFilter] = useState('ALL')
  const [selectedJobId, setSelectedJobId] = useState(null)
  const [rejectionReason, setRejectionReason] = useState('')
  const [validationError, setValidationError] = useState('')

  const visibleJobs = useMemo(
    () => jobs.filter((job) => filter === 'ALL' || job.status === filter),
    [filter, jobs],
  )

  const selectedJob =
    visibleJobs.find((job) => job.id === selectedJobId) || visibleJobs[0] || null

  function transition(job, action) {
    setValidationError('')
    if (action === 'reject' && !rejectionReason.trim()) {
      setValidationError('Add a rejection reason before rejecting this job.')
      return
    }
    onTransition(job.id, action, action === 'reject' ? rejectionReason.trim() : undefined)
  }

  function selectJob(job) {
    setSelectedJobId(job.id)
    setRejectionReason('')
    setValidationError('')
  }

  return (
    <div className="page-stack">
      <section className="page-heading">
        <div>
          <p className="eyebrow">Job execution</p>
          <h1>Requests and active jobs</h1>
          <p>Review, accept, execute, and complete your assigned work.</p>
        </div>
        <div className="job-count-summary">
          <strong>{jobs.length}</strong>
          <span>assigned jobs</span>
        </div>
      </section>

      <div className="filter-tabs" role="tablist" aria-label="Filter jobs">
        {FILTERS.map(([value, label]) => {
          const count =
            value === 'ALL' ? jobs.length : jobs.filter((job) => job.status === value).length
          return (
            <button
              type="button"
              className={filter === value ? 'active' : ''}
              onClick={() => setFilter(value)}
              key={value}
            >
              {label}
              <span>{count}</span>
            </button>
          )
        })}
      </div>

      {visibleJobs.length === 0 ? (
        <div className="panel empty-state">
          <i className="bi bi-inbox"></i>
          <h2>No jobs in this view</h2>
          <p>Jobs assigned to you will appear here.</p>
        </div>
      ) : (
        <div className="execution-layout">
          <section className="job-list" aria-label="Assigned jobs">
            {visibleJobs.map((job) => (
              <button
                type="button"
                className={`panel job-list-card ${selectedJob?.id === job.id ? 'selected' : ''}`}
                onClick={() => selectJob(job)}
                key={job.id || job.publicId}
              >
                <span className="job-list-card-top">
                  <span>
                    <span className="eyebrow">{job.publicId || `Job ${job.id}`}</span>
                    <strong>{jobTitle(job)}</strong>
                  </span>
                  <StatusBadge status={job.status} />
                </span>
                <span className="job-list-card-meta">
                  <span><i className="bi bi-calendar3"></i>{formatDate(job.scheduledStart)}</span>
                  <span><i className="bi bi-geo-alt"></i>{job.serviceArea || job.serviceCity || 'Location pending'}</span>
                </span>
              </button>
            ))}
          </section>

          {selectedJob && (
            <article className="panel job-detail-panel">
              <div className="job-detail-heading">
                <div>
                  <p className="eyebrow">{selectedJob.publicId || `Job ${selectedJob.id}`}</p>
                  <h2>{jobTitle(selectedJob)}</h2>
                  <span>{selectedJob.customerName || selectedJob.customer?.name || 'Customer'}</span>
                </div>
                <StatusBadge status={selectedJob.status} />
              </div>

              {selectedJob.status !== 'CANCELLED' && selectedJob.status !== 'REJECTED' && (
                <div className="execution-timeline" aria-label="Job execution progress">
                  {EXECUTION_STEPS.map(([status, label], index) => {
                    const currentStep = executionStep(selectedJob.status)
                    const state =
                      index < currentStep ? 'complete' : index === currentStep ? 'current' : ''
                    return (
                      <div className={`timeline-step ${state}`} key={status}>
                        <span>
                          {state === 'complete' ? (
                            <i className="bi bi-check-lg"></i>
                          ) : (
                            index + 1
                          )}
                        </span>
                        <small>{label}</small>
                      </div>
                    )
                  })}
                </div>
              )}

              <dl className="job-detail-grid">
                <div>
                  <dt><i className="bi bi-calendar-event"></i>Scheduled</dt>
                  <dd>{formatDate(selectedJob.scheduledStart)}</dd>
                </div>
                <div>
                  <dt><i className="bi bi-geo-alt"></i>Location</dt>
                  <dd>{selectedJob.serviceArea || selectedJob.serviceCity || 'Location pending'}</dd>
                </div>
                <div>
                  <dt><i className="bi bi-cash-stack"></i>Agreed price</dt>
                  <dd>{formatMoney(selectedJob.quotedAmount, selectedJob.currency)}</dd>
                </div>
                <div>
                  <dt><i className="bi bi-person"></i>Customer</dt>
                  <dd>{selectedJob.customerName || selectedJob.customer?.name || 'Customer'}</dd>
                </div>
              </dl>

              {selectedJob.customerNotes && (
                <div className="job-note">
                  <strong>Customer note</strong>
                  <p>{selectedJob.customerNotes}</p>
                </div>
              )}

              {selectedJob.status === 'PENDING' && (
                <div className="execution-actions">
                  <div className="rejection-field">
                    <label htmlFor="rejection-reason">Rejection reason</label>
                    <input
                      id="rejection-reason"
                      value={rejectionReason}
                      onChange={(event) => {
                        setRejectionReason(event.target.value)
                        setValidationError('')
                      }}
                      placeholder="Required only when rejecting"
                    />
                    {validationError && <small>{validationError}</small>}
                  </div>
                  <div className="execution-buttons">
                    <button
                      className="btn btn-outline-danger"
                      type="button"
                      disabled={transitioning === selectedJob.id}
                      onClick={() => transition(selectedJob, 'reject')}
                    >
                      Reject request
                    </button>
                    <button
                      className="btn btn-primary"
                      type="button"
                      disabled={transitioning === selectedJob.id}
                      onClick={() => transition(selectedJob, 'accept')}
                    >
                      Accept request
                    </button>
                  </div>
                </div>
              )}

              {selectedJob.status === 'CONFIRMED' && (
                <div className="execution-actions compact">
                  <p>Confirm that you are ready to begin this job.</p>
                  <button
                    className="btn btn-primary"
                    type="button"
                    disabled={transitioning === selectedJob.id}
                    onClick={() => transition(selectedJob, 'start')}
                  >
                    <i className="bi bi-play-fill"></i>
                    Start job
                  </button>
                </div>
              )}

              {selectedJob.status === 'IN_PROGRESS' && (
                <div className="execution-actions compact">
                  <p>Mark the job complete only when the work has finished.</p>
                  <button
                    className="btn btn-primary"
                    type="button"
                    disabled={transitioning === selectedJob.id}
                    onClick={() => transition(selectedJob, 'complete')}
                  >
                    <i className="bi bi-check-circle"></i>
                    Mark complete
                  </button>
                </div>
              )}

              {(selectedJob.status === 'COMPLETED' ||
                selectedJob.status === 'CANCELLED' ||
                selectedJob.status === 'REJECTED') && (
                <div className="execution-actions compact closed">
                  <i className="bi bi-lock"></i>
                  <p>This job is closed and no further actions are available.</p>
                </div>
              )}
            </article>
          )}
        </div>
      )}
    </div>
  )
}
