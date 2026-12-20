import { useEffect, useMemo, useState } from 'react'
import { ApiError, providerApi } from './api/client.js'
import LoadingState from './components/LoadingState.jsx'
import Dashboard from './pages/Dashboard.jsx'
import Profile from './pages/Profile.jsx'
import Availability from './pages/Availability.jsx'
import Jobs from './pages/Jobs.jsx'
import { previewJobs, previewProfile } from './data/previewJobs.js'
import './App.css'

const NAV_ITEMS = [
  ['dashboard', 'bi-grid', 'Overview'],
  ['profile', 'bi-person', 'Profile'],
  ['availability', 'bi-calendar-check', 'Availability'],
  ['jobs', 'bi-list-check', 'Jobs'],
]

const PREVIEW_MODE = new URLSearchParams(window.location.search).get('preview') === 'jobs'

function errorMessage(error) {
  if (error instanceof ApiError && error.errors?.length) {
    return `${error.message}: ${error.errors.join(', ')}`
  }
  return error instanceof Error ? error.message : 'The request could not be completed.'
}

export default function App() {
  const [activePage, setActivePage] = useState(PREVIEW_MODE ? 'jobs' : 'dashboard')
  const [profile, setProfile] = useState(null)
  const [jobs, setJobs] = useState([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [transitioning, setTransitioning] = useState(null)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const providerName = useMemo(
    () => profile?.displayName || profile?.businessName || 'Provider',
    [profile],
  )

  async function loadProviderData() {
    if (PREVIEW_MODE) {
      setProfile(previewProfile)
      setJobs(previewJobs)
      setLoading(false)
      return
    }

    setLoading(true)
    setError('')
    const [profileResult, jobsResult] = await Promise.allSettled([
      providerApi.getProfile(),
      providerApi.getJobs(),
    ])

    if (profileResult.status === 'fulfilled') {
      setProfile(profileResult.value)
    }
    if (jobsResult.status === 'fulfilled') {
      setJobs(Array.isArray(jobsResult.value) ? jobsResult.value : [])
    }

    const failures = [profileResult, jobsResult]
      .filter((result) => result.status === 'rejected')
      .map((result) => errorMessage(result.reason))
    if (failures.length) {
      setError(failures.join(' '))
    }
    setLoading(false)
  }

  useEffect(() => {
    const load = async () => {
      await loadProviderData()
    }
    load()
  }, [])

  async function saveProfile(values) {
    setSaving(true)
    setError('')
    setNotice('')
    try {
      const updated = await providerApi.updateProfile(values)
      setProfile(updated)
      setNotice('Profile updated successfully.')
    } catch (requestError) {
      setError(errorMessage(requestError))
    } finally {
      setSaving(false)
    }
  }

  async function saveAvailability(values) {
    setSaving(true)
    setError('')
    setNotice('')
    try {
      const updated = await providerApi.updateAvailability(values)
      setProfile((current) => ({ ...current, ...updated }))
      setNotice('Availability updated successfully.')
    } catch (requestError) {
      setError(errorMessage(requestError))
    } finally {
      setSaving(false)
    }
  }

  async function transitionJob(id, action, reason) {
    setTransitioning(id)
    setError('')
    setNotice('')
    try {
      if (PREVIEW_MODE) {
        const statusByAction = {
          accept: 'CONFIRMED',
          reject: 'REJECTED',
          start: 'IN_PROGRESS',
          complete: 'COMPLETED',
        }
        setJobs((current) =>
          current.map((job) =>
            job.id === id
              ? {
                  ...job,
                  status: statusByAction[action],
                  cancellationReason: action === 'reject' ? reason : job.cancellationReason,
                }
              : job,
          ),
        )
        setNotice(`Job ${action === 'complete' ? 'completed' : `${action}ed`} successfully.`)
        return
      }

      await providerApi.transitionJob(id, action, reason)
      const updatedJobs = await providerApi.getJobs()
      setJobs(Array.isArray(updatedJobs) ? updatedJobs : [])
      setNotice(`Job ${action === 'complete' ? 'completed' : `${action}ed`} successfully.`)
    } catch (requestError) {
      setError(errorMessage(requestError))
    } finally {
      setTransitioning(null)
    }
  }

  function renderPage() {
    if (loading) return <LoadingState label="Loading provider operations..." />
    if (activePage === 'profile') {
      return (
        <Profile
          key={profile?.updatedAt || profile?.displayName || 'profile'}
          profile={profile}
          onSave={saveProfile}
          saving={saving}
        />
      )
    }
    if (activePage === 'availability') {
      return (
        <Availability
          key={profile?.updatedAt || profile?.displayName || 'availability'}
          profile={profile}
          onSave={saveAvailability}
          saving={saving}
        />
      )
    }
    if (activePage === 'jobs') {
      return <Jobs jobs={jobs} onTransition={transitionJob} transitioning={transitioning} />
    }
    return <Dashboard profile={profile} jobs={jobs} onNavigate={setActivePage} />
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <span className="brand-mark"><i className="bi bi-grid-3x3-gap-fill"></i></span>
          <span>HandyGrid</span>
        </div>
        <nav aria-label="Provider navigation">
          {NAV_ITEMS.map(([page, icon, label]) => (
            <button
              type="button"
              className={activePage === page ? 'active' : ''}
              onClick={() => setActivePage(page)}
              key={page}
            >
              <i className={`bi ${icon}`}></i>
              <span>{label}</span>
            </button>
          ))}
        </nav>
        <div className="sidebar-profile">
          <span className="avatar">{providerName.slice(0, 1).toUpperCase()}</span>
          <div>
            <strong>{providerName}</strong>
            <span>Service provider</span>
          </div>
        </div>
      </aside>

      <main>
        <header className="topbar">
          <button
            className="mobile-nav-button"
            type="button"
            data-bs-toggle="offcanvas"
            data-bs-target="#mobile-navigation"
            aria-label="Open navigation"
          >
            <i className="bi bi-list"></i>
          </button>
          <div className="topbar-context">
            <span>Provider portal</span>
            <strong>{NAV_ITEMS.find(([page]) => page === activePage)?.[2]}</strong>
          </div>
          <div className="topbar-actions">
            <span className={`availability-pill ${profile?.isAvailable ? 'is-on' : ''}`}>
              {profile?.isAvailable ? 'Available' : 'Unavailable'}
            </span>
            <span className="avatar">{providerName.slice(0, 1).toUpperCase()}</span>
          </div>
        </header>

        <div className="content">
          {error && (
            <div className="alert alert-danger alert-dismissible" role="alert">
              {error}
              <button type="button" className="btn-close" onClick={() => setError('')} aria-label="Dismiss"></button>
            </div>
          )}
          {notice && (
            <div className="alert alert-success alert-dismissible" role="status">
              {notice}
              <button type="button" className="btn-close" onClick={() => setNotice('')} aria-label="Dismiss"></button>
            </div>
          )}
          {renderPage()}
        </div>
      </main>

      <div className="offcanvas offcanvas-start" tabIndex="-1" id="mobile-navigation">
        <div className="offcanvas-header">
          <h5 className="offcanvas-title">HandyGrid</h5>
          <button type="button" className="btn-close" data-bs-dismiss="offcanvas" aria-label="Close"></button>
        </div>
        <div className="offcanvas-body">
          <nav className="mobile-nav" aria-label="Mobile provider navigation">
            {NAV_ITEMS.map(([page, icon, label]) => (
              <button
                type="button"
                className={activePage === page ? 'active' : ''}
                onClick={() => {
                  setActivePage(page)
                  document.querySelector('[data-bs-dismiss="offcanvas"]')?.click()
                }}
                key={page}
              >
                <i className={`bi ${icon}`}></i>
                {label}
              </button>
            ))}
          </nav>
        </div>
      </div>
    </div>
  )
}
