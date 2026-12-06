import React from 'react'
import './App.css'

function App() {
  const [scans, setScans] = React.useState([])
  const [latest, setLatest] = React.useState(null)
  const [loading, setLoading] = React.useState(false)
  const [error, setError] = React.useState(null)

  // Schedule state
  const [schedule, setSchedule] = React.useState(null)
  const [scheduleLoading, setScheduleLoading] = React.useState(false)
  const [scheduleSaved, setScheduleSaved] = React.useState(false)
  const [scheduleError, setScheduleError] = React.useState(null)

  const API_BASE = 'http://localhost:8080'

  async function fetchScans() {
    try {
      setError(null)
      const res = await fetch(`${API_BASE}/api/scans`)
      if (!res.ok) throw new Error(`Failed to fetch scans (${res.status})`)
      const data = await res.json()
      setScans(data)
      setLatest(data?.[0] ?? null)
    } catch (e) {
      setError(e.message)
    }
  }

  async function fetchSchedule() {
    try {
      const res = await fetch(`${API_BASE}/api/schedule`)
      if (!res.ok) throw new Error(`Failed to fetch schedule (${res.status})`)
      const data = await res.json()
      setSchedule(data)
    } catch (e) {
      console.error('Schedule fetch error:', e)
    }
  }

  async function saveSchedule(updated) {
    setScheduleLoading(true)
    setScheduleError(null)
    setScheduleSaved(false)
    try {
      const res = await fetch(`${API_BASE}/api/schedule`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(updated),
      })
      if (!res.ok) throw new Error(`Failed to save schedule (${res.status})`)
      const data = await res.json()
      setSchedule(data)
      setScheduleSaved(true)
      setTimeout(() => setScheduleSaved(false), 3000)
    } catch (e) {
      setScheduleError(e.message)
    } finally {
      setScheduleLoading(false)
    }
  }

  React.useEffect(() => {
    fetchScans()
    fetchSchedule()
  }, [])

  async function runScanNow() {
    setLoading(true)
    setError(null)
    try {
      const res = await fetch(`${API_BASE}/api/scans/run`, { method: 'POST' })
      if (!res.ok) throw new Error(`Scan failed (${res.status})`)
      const scan = await res.json()
      setLatest(scan)
      await fetchScans()
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }

  const status = latest?.status ?? 'UNKNOWN'

  return (
    <div className="page">
      <header className="topbar">
        <div>
          <div className="kicker">Web-Based Security Dashboard</div>
          <h1>Rootkit Hunter (rkhunter)</h1>
        </div>
        <button className="primary" onClick={runScanNow} disabled={loading}>
          {loading ? 'Scanning…' : 'Scan Now'}
        </button>
      </header>

      {error ? (
        <div className="alert">
          <div className="alertTitle">Request error</div>
          <div className="alertBody">{error}</div>
        </div>
      ) : null}

      <section className="grid">
        <StatusCard status={status} />
        <MetricCard
          label="Last scan duration"
          value={latest?.durationMs != null ? `${latest.durationMs} ms` : '—'}
          hint={latest?.startedAt ? new Date(latest.startedAt).toLocaleString() : 'No scans yet'}
        />
        <MetricCard
          label="Total files checked"
          value={latest?.totalFilesChecked != null ? `${latest.totalFilesChecked}` : '—'}
          hint="Parsed from rkhunter output (best-effort)"
        />
      </section>

      <SchedulePanel
        schedule={schedule}
        onSave={saveSchedule}
        loading={scheduleLoading}
        saved={scheduleSaved}
        error={scheduleError}
      />

      <section className="panel">
        <div className="panelHeader">
          <h2>Scan History</h2>
          <button className="secondary" onClick={() => fetchScans()}>
            Refresh
          </button>
        </div>
        <ScanTable scans={scans} apiBase={API_BASE} />
      </section>
    </div>
  )
}

export default App

// ─── Schedule Panel ──────────────────────────────────────────────────────────

function SchedulePanel({ schedule, onSave, loading, saved, error }) {
  const [enabled, setEnabled] = React.useState(false)
  const [time, setTime] = React.useState('11:59')
  const [emailEnabled, setEmailEnabled] = React.useState(false)
  const [emailTo, setEmailTo] = React.useState('')

  React.useEffect(() => {
    if (schedule) {
      setEnabled(schedule.enabled)
      setTime(cronToTime(schedule.cronExpr))
      setEmailEnabled(schedule.emailEnabled)
      setEmailTo(schedule.emailTo ?? '')
    }
  }, [schedule])

  function handleSave() {
    const [hh, mm] = time.split(':').map(Number)
    const cronExpr = `0 ${mm} ${hh} * * *`
    onSave({
      enabled,
      cronExpr,
      timezone: schedule?.timezone ?? 'Asia/Kolkata',
      emailEnabled,
      emailTo: emailTo.trim() || null,
    })
  }

  return (
    <section className="panel scheduleSection">
      <div className="panelHeader">
        <h2>⏰ Scheduled Scan</h2>
      </div>
      <div className="scheduleCard">
        <div className="scheduleRow">
          <div className="scheduleInfo">
            <div className="scheduleLabel">Daily Automatic Scan</div>
            <div className="scheduleHint">
              {enabled
                ? `Runs every day at ${formatTime12(time)}`
                : 'Scheduled scanning is disabled'}
            </div>
          </div>
          <label className="toggle" id="schedule-toggle">
            <input
              type="checkbox"
              checked={enabled}
              onChange={(e) => setEnabled(e.target.checked)}
            />
            <span className="toggleSlider"></span>
          </label>
        </div>

        {enabled && (
          <div className="scheduleFields">
            <div className="fieldGroup">
              <label className="fieldLabel" htmlFor="scan-time">Scan Time</label>
              <input
                id="scan-time"
                type="time"
                className="timeInput"
                value={time}
                onChange={(e) => setTime(e.target.value)}
              />
            </div>
          </div>
        )}

        <div className="scheduleDivider"></div>

        <div className="scheduleRow">
          <div className="scheduleInfo">
            <div className="scheduleLabel">📧 Email Notification</div>
            <div className="scheduleHint">
              {emailEnabled
                ? `Results will be emailed to ${emailTo || '(not set)'}`
                : 'Email notifications are disabled'}
            </div>
          </div>
          <label className="toggle" id="email-toggle">
            <input
              type="checkbox"
              checked={emailEnabled}
              onChange={(e) => setEmailEnabled(e.target.checked)}
            />
            <span className="toggleSlider"></span>
          </label>
        </div>

        {emailEnabled && (
          <div className="scheduleFields">
            <div className="fieldGroup">
              <label className="fieldLabel" htmlFor="email-to">Recipient Email</label>
              <input
                id="email-to"
                type="email"
                className="emailInput"
                placeholder="admin@example.com"
                value={emailTo}
                onChange={(e) => setEmailTo(e.target.value)}
              />
            </div>
          </div>
        )}

        <div className="scheduleActions">
          {error && <div className="scheduleErrorMsg">⚠ {error}</div>}
          {saved && <div className="scheduleSavedMsg">✓ Schedule saved successfully</div>}
          <button className="primary" onClick={handleSave} disabled={loading}>
            {loading ? 'Saving…' : 'Save Schedule'}
          </button>
        </div>
      </div>
    </section>
  )
}

// ─── Cron helpers ─────────────────────────────────────────────────────────────

function cronToTime(cron) {
  if (!cron) return '11:59'
  const parts = cron.split(' ')
  // format: sec min hour * * *
  const hh = String(parts[2] ?? 11).padStart(2, '0')
  const mm = String(parts[1] ?? 59).padStart(2, '0')
  return `${hh}:${mm}`
}

function formatTime12(time24) {
  const [h, m] = time24.split(':').map(Number)
  const suffix = h >= 12 ? 'PM' : 'AM'
  const hh = h % 12 || 12
  return `${hh}:${String(m).padStart(2, '0')} ${suffix}`
}


// ─── Status Card ─────────────────────────────────────────────────────────────

function StatusCard({ status }) {
  const meta = statusMeta(status)
  return (
    <div className={`card status ${meta.tone}`}>
      <div className="statusIcon" aria-hidden="true">
        {meta.icon}
      </div>
      <div className="statusText">
        <div className="statusLabel">System Status</div>
        <div className="statusValue">{meta.label}</div>
        <div className="statusHint">{meta.hint}</div>
      </div>
    </div>
  )
}

// ─── Metric Card ─────────────────────────────────────────────────────────────

function MetricCard({ label, value, hint }) {
  return (
    <div className="card metric">
      <div className="metricLabel">{label}</div>
      <div className="metricValue">{value}</div>
      <div className="metricHint">{hint}</div>
    </div>
  )
}

// ─── Scan Table (click-to-expand rows) ───────────────────────────────────────

function ScanTable({ scans, apiBase }) {
  const [expandedId, setExpandedId] = React.useState(null)
  const [details, setDetails] = React.useState({}) // scanId -> { loading, warnings, error }

  async function toggleRow(scanId) {
    if (expandedId === scanId) {
      setExpandedId(null)
      return
    }
    setExpandedId(scanId)
    if (details[scanId]) return // already fetched

    setDetails(prev => ({ ...prev, [scanId]: { loading: true, warnings: [], error: null } }))
    try {
      const res = await fetch(`${apiBase}/api/scans/${scanId}`)
      if (!res.ok) throw new Error(`Failed to load details (${res.status})`)
      const data = await res.json()
      setDetails(prev => ({ ...prev, [scanId]: { loading: false, warnings: data.warnings ?? [], error: null } }))
    } catch (e) {
      setDetails(prev => ({ ...prev, [scanId]: { loading: false, warnings: [], error: e.message } }))
    }
  }

  return (
    <div className="tableWrap">
      <table className="table">
        <thead>
          <tr>
            <th style={{ width: 32 }}></th>
            <th>ID</th>
            <th>Started</th>
            <th>Duration</th>
            <th>Files Checked</th>
            <th>Status</th>
          </tr>
        </thead>
        <tbody>
          {scans?.length ? (
            scans.map((s) => (
              <React.Fragment key={s.scanId}>
                <tr className="scanRow" onClick={() => toggleRow(s.scanId)}>
                  <td className="chevronCell">
                    <span className={`chevron ${expandedId === s.scanId ? 'open' : ''}`}>›</span>
                  </td>
                  <td className="mono">{s.scanId}</td>
                  <td>{s.startedAt ? new Date(s.startedAt).toLocaleString() : '—'}</td>
                  <td className="mono">{s.durationMs != null ? `${s.durationMs} ms` : '—'}</td>
                  <td className="mono">{s.totalFilesChecked != null ? s.totalFilesChecked : '—'}</td>
                  <td>
                    <span className={`pill ${pillTone(s.status)}`}>{s.status}</span>
                  </td>
                </tr>
                {expandedId === s.scanId && (
                  <tr className="detailRow">
                    <td colSpan={6} className="detailCell">
                      <WarningsPanel entry={details[s.scanId]} />
                    </td>
                  </tr>
                )}
              </React.Fragment>
            ))
          ) : (
            <tr>
              <td colSpan={6} className="empty">
                No scans yet. Click <strong>Scan Now</strong> to run rkhunter.
              </td>
            </tr>
          )}
        </tbody>
      </table>
    </div>
  )
}

// ─── Warnings Panel ───────────────────────────────────────────────────────────

function WarningsPanel({ entry }) {
  if (!entry || entry.loading) {
    return <div className="detailLoading">Loading warnings…</div>
  }
  if (entry.error) {
    return <div className="detailError">⚠ {entry.error}</div>
  }
  if (!entry.warnings || entry.warnings.length === 0) {
    return (
      <div className="detailEmpty">
        <IconShield /> &nbsp; No warnings detected — system is clean.
      </div>
    )
  }
  return (
    <div className="warningsWrap">
      <div className="warningsTitle">⚠ Warnings Detected ({entry.warnings.length})</div>
      <table className="warningsTable">
        <thead>
          <tr>
            <th>Severity</th>
            <th>Warning</th>
            <th>Count</th>
            <th>Sample rkhunter Output</th>
          </tr>
        </thead>
        <tbody>
          {entry.warnings.map((w) => (
            <tr key={w.code}>
              <td><SeverityBadge severity={w.severity} /></td>
              <td>
                <div className="warnTitle">{w.title}</div>
                <div className="warnCode">{w.code}</div>
              </td>
              <td className="mono">{w.occurrences}×</td>
              <td className="sampleLine">{w.sampleLine ?? '—'}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}

// ─── Severity Badge ───────────────────────────────────────────────────────────

function SeverityBadge({ severity }) {
  const labels = { 5: 'CRITICAL', 4: 'HIGH', 3: 'MEDIUM', 2: 'LOW', 1: 'INFO' }
  const classes = { 5: 'sevCritical', 4: 'sevHigh', 3: 'sevMedium', 2: 'sevLow', 1: 'sevInfo' }
  return (
    <span className={`sevBadge ${classes[severity] ?? 'sevInfo'}`}>
      {labels[severity] ?? severity}
    </span>
  )
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

function statusMeta(status) {
  switch (status) {
    case 'CLEAN':
      return { tone: 'ok', label: 'Clean', hint: 'No warnings found in the latest scan.', icon: <IconShield /> }
    case 'WARNINGS':
      return { tone: 'warn', label: 'Warnings', hint: 'Review warnings; investigate configuration changes.', icon: <IconWarning /> }
    case 'FOUND':
      return { tone: 'bad', label: 'Found', hint: 'Potential rootkit found; treat as incident.', icon: <IconStop /> }
    case 'ERROR':
      return { tone: 'bad', label: 'Error', hint: 'Scan failed (often sudo permissions).', icon: <IconX /> }
    default:
      return { tone: 'neutral', label: 'Unknown', hint: 'No scan data yet.', icon: <IconDots /> }
  }
}

function pillTone(status) {
  if (status === 'CLEAN') return 'pillOk'
  if (status === 'WARNINGS') return 'pillWarn'
  if (status === 'FOUND' || status === 'ERROR') return 'pillBad'
  return 'pillNeutral'
}

// ─── Icons ────────────────────────────────────────────────────────────────────

function IconShield() {
  return (
    <svg viewBox="0 0 24 24" width="18" height="18" fill="none" aria-hidden="true" style={{ verticalAlign: 'middle' }}>
      <path d="M12 2l7 4v7c0 5-3.5 8.5-7 9-3.5-.5-7-4-7-9V6l7-4z" stroke="currentColor" strokeWidth="1.8" strokeLinejoin="round" />
      <path d="M8.5 12l2.2 2.2L15.8 9" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  )
}
function IconWarning() {
  return (
    <svg viewBox="0 0 24 24" width="22" height="22" fill="none" aria-hidden="true">
      <path d="M12 3l10 18H2L12 3z" stroke="currentColor" strokeWidth="1.8" strokeLinejoin="round" />
      <path d="M12 9v5" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" />
      <path d="M12 17.5h.01" stroke="currentColor" strokeWidth="3" strokeLinecap="round" />
    </svg>
  )
}
function IconStop() {
  return (
    <svg viewBox="0 0 24 24" width="22" height="22" fill="none" aria-hidden="true">
      <path d="M7 3h10l4 4v10l-4 4H7l-4-4V7l4-4z" stroke="currentColor" strokeWidth="1.8" strokeLinejoin="round" />
      <path d="M9 9l6 6" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" />
      <path d="M15 9l-6 6" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" />
    </svg>
  )
}
function IconX() {
  return (
    <svg viewBox="0 0 24 24" width="22" height="22" fill="none" aria-hidden="true">
      <path d="M6 6l12 12M18 6L6 18" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" />
    </svg>
  )
}
function IconDots() {
  return (
    <svg viewBox="0 0 24 24" width="22" height="22" fill="none" aria-hidden="true">
      <circle cx="7" cy="12" r="1.6" fill="currentColor" />
      <circle cx="12" cy="12" r="1.6" fill="currentColor" />
      <circle cx="17" cy="12" r="1.6" fill="currentColor" />
    </svg>
  )
}
