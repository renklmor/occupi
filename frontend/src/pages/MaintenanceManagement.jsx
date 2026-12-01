import { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  createScheduledMaintenance,
  deleteScheduledMaintenance,
  fetchScheduledMaintenances,
  fetchSystemStatus,
  isAdmin,
  isSuperAdmin,
  updateSystemStatus,
} from '../services/api'
import { useT } from '../translations'
import '../styles/maintenance-management.css'

function scheduledStatus(maintenanceWindow) {
  const now = new Date()
  const start = new Date(maintenanceWindow.startTime)
  const end = new Date(maintenanceWindow.endTime)
  if (now >= start && now < end) return 'active'
  if (now < start) return 'upcoming'
  return 'expired'
}

function formatLocal(iso, lang) {
  if (!iso) return '-'
  return new Date(iso).toLocaleString(lang === 'de' ? 'de-CH' : 'en-US')
}

function clampVisibleMonths(value) {
  const numeric = Number(value)
  if (!Number.isFinite(numeric)) return 3
  return Math.min(12, Math.max(1, numeric))
}

function MaintenanceManagement() {
  const navigate = useNavigate()
  const { t, lang } = useT()

  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [saveStatus, setSaveStatus] = useState('')
  const messageTimerRef = useRef(null)
  const savedFadeRef = useRef(null)
  const [formData, setFormData] = useState({
    maintenanceEnabled: false,
    message: '',
    severity: 'INFO',
    eventVisibleMonths: 3,
  })

  const [scheduled, setScheduled] = useState([])
  const [schedLoading, setSchedLoading] = useState(true)
  const [schedError, setSchedError] = useState(null)
  const [addingWindow, setAddingWindow] = useState(false)
  const [schedFormVisible, setSchedFormVisible] = useState(false)
  const [schedFormData, setSchedFormData] = useState({
    message: '',
    severity: 'INFO',
    startTime: '',
    endTime: '',
  })
  const [schedFormError, setSchedFormError] = useState(null)

  useEffect(() => {
    return () => {
      clearTimeout(messageTimerRef.current)
      clearTimeout(savedFadeRef.current)
    }
  }, [])

  useEffect(() => {
    if (!isAdmin() && !isSuperAdmin()) {
      navigate('/', { replace: true })
      return
    }

    const loadStatus = async () => {
      try {
        setLoading(true)
        setError(null)
        const data = await fetchSystemStatus()
        setFormData({
          maintenanceEnabled: Boolean(data.maintenanceEnabled),
          message: data.message ?? '',
          severity: data.severity ?? 'INFO',
          eventVisibleMonths: clampVisibleMonths(data.eventVisibleMonths ?? 3),
        })
      } catch (err) {
        setError(t('maintenance.errLoad') + ': ' + err.message)
      } finally {
        setLoading(false)
      }
    }

    const loadScheduled = async () => {
      try {
        setSchedLoading(true)
        setSchedError(null)
        const data = await fetchScheduledMaintenances()
        setScheduled(Array.isArray(data) ? data : [])
      } catch (err) {
        setSchedError(err.message)
      } finally {
        setSchedLoading(false)
      }
    }

    void loadStatus()
    void loadScheduled()
  }, [navigate])

  const doSave = async (data) => {
    setSaveStatus('saving')
    clearTimeout(savedFadeRef.current)
    try {
      await updateSystemStatus({
        ...data,
        eventVisibleMonths: clampVisibleMonths(data.eventVisibleMonths),
      })
      setError(null)
      setSaveStatus('saved')
      savedFadeRef.current = setTimeout(() => setSaveStatus(''), 2500)
    } catch (err) {
      setSaveStatus('error')
      setError(err.message || t('maintenance.errSave'))
    }
  }

  const handleImmediateChange = (e) => {
    const { name, value, type, checked } = e.target
    const nextValue = type === 'checkbox' ? checked : value
    const updated = { ...formData, [name]: nextValue }
    setFormData(updated)
    void doSave(updated)
  }

  const handleEventVisibleMonthsChange = (e) => {
    const updated = {
      ...formData,
      eventVisibleMonths: clampVisibleMonths(e.target.value),
    }
    setFormData(updated)
    void doSave(updated)
  }

  const handleMessageChange = (e) => {
    const updated = { ...formData, message: e.target.value }
    setFormData(updated)
    clearTimeout(messageTimerRef.current)
    messageTimerRef.current = setTimeout(() => void doSave(updated), 800)
  }

  const handleSchedFormChange = (e) => {
    const { name, value } = e.target
    setSchedFormData((prev) => ({ ...prev, [name]: value }))
  }

  const handleAddWindow = async (e) => {
    e.preventDefault()
    setSchedFormError(null)
    const start = new Date(schedFormData.startTime)
    const end = new Date(schedFormData.endTime)
    if (end <= start) {
      setSchedFormError(t('maintenance.scheduledErrEndBeforeStart'))
      return
    }
    if (start < new Date()) {
      setSchedFormError(t('maintenance.scheduledErrStartInPast'))
      return
    }
    setAddingWindow(true)
    try {
      const newWindow = await createScheduledMaintenance({
        message: schedFormData.message,
        severity: schedFormData.severity,
        startTime: start.toISOString(),
        endTime: end.toISOString(),
      })
      setScheduled((prev) => [...prev, newWindow])
      setSchedFormData({ message: '', severity: 'INFO', startTime: '', endTime: '' })
      setSchedFormVisible(false)
    } catch (err) {
      setSchedFormError(err.message)
    } finally {
      setAddingWindow(false)
    }
  }

  const handleDeleteWindow = async (id) => {
    try {
      await deleteScheduledMaintenance(id)
      setScheduled((prev) => prev.filter((maintenanceWindow) => maintenanceWindow.id !== id))
    } catch (err) {
      setSchedError(err.message)
    }
  }

  if (loading) {
    return <div className="maintenance-management-loading">{t('maintenance.loading')}</div>
  }

  const autosaveLabel =
    saveStatus === 'saving' ? t('maintenance.autosaveSaving') :
    saveStatus === 'saved' ? t('maintenance.autosaveSaved') :
    saveStatus === 'error' ? t('maintenance.autosaveError') : ''

  return (
    <div className="maintenance-management-container">
      <header className="page-header" style={{ marginBottom: '28px' }}>
        <div className="maint-header-row">
          <div>
            <h1 className="page-title">{t('maintenance.title')}</h1>
            <p className="page-subtitle">{t('maintenance.subtitle')}</p>
          </div>
          {autosaveLabel && (
            <span className={`maintenance-autosave-indicator maintenance-autosave-${saveStatus}`}>
              {autosaveLabel}
            </span>
          )}
        </div>
      </header>

      {error && <div className="maintenance-management-error">{error}</div>}

      <div className="card" style={{ marginBottom: '24px' }}>
        <div className="card-header">
          <h2 className="card-title">{t('maintenance.eventSettingsTitle')}</h2>
        </div>

        <div className="form-group event-settings-field">
          <label htmlFor="eventVisibleMonths" className="form-label">
            {t('maintenance.eventVisibleMonthsLabel')}
          </label>
          <input
            id="eventVisibleMonths"
            name="eventVisibleMonths"
            type="number"
            min="1"
            max="12"
            className="input settings-number-input"
            value={formData.eventVisibleMonths}
            onChange={handleEventVisibleMonthsChange}
          />
          <p className="form-help-text">{t('maintenance.eventVisibleMonthsHelp')}</p>
        </div>
      </div>

      <div className="card" style={{ marginBottom: '24px' }}>
        <div className="card-header">
          <h2 className="card-title">{t('maintenance.enableLabel')}</h2>
        </div>

        <div className="form-group">
          <label htmlFor="maintenanceEnabled" className="form-label-checkbox">
            <input
              type="checkbox"
              id="maintenanceEnabled"
              name="maintenanceEnabled"
              checked={formData.maintenanceEnabled}
              onChange={handleImmediateChange}
            />
            <span>{t('maintenance.enableLabel')}</span>
          </label>
          <p className="form-help-text">{t('maintenance.enableHelp')}</p>
        </div>

        <div className="form-group">
          <label htmlFor="message" className="form-label">{t('maintenance.messageLabel')}</label>
          <textarea
            id="message"
            name="message"
            className="input"
            value={formData.message}
            onChange={handleMessageChange}
            placeholder={t('maintenance.messagePlaceholder')}
            rows={4}
            maxLength={500}
          />
          <p className="form-help-text">{formData.message.length}/500</p>
        </div>

        <div className="form-group">
          <label htmlFor="severity" className="form-label">{t('maintenance.severityLabel')}</label>
          <select
            id="severity"
            name="severity"
            className="select"
            value={formData.severity}
            onChange={handleImmediateChange}
          >
            <option value="INFO">{t('maintenance.severityInfo')}</option>
            <option value="WARNING">{t('maintenance.severityWarning')}</option>
            <option value="CRITICAL">{t('maintenance.severityCritical')}</option>
          </select>
          <p className="form-help-text">{t('maintenance.severityHelp')}</p>
        </div>

        <div className="maintenance-management-preview">
          <h3>{t('maintenance.previewTitle')}</h3>
          <div className={`maintenance-banner maintenance-banner-${formData.severity.toLowerCase()}`}>
            <div className="maintenance-banner-content">
              <span className="maintenance-banner-icon" aria-hidden="true">&#9888;&#65039;</span>
              <div className="maintenance-banner-text">
                <strong>
                  {formData.severity === 'CRITICAL'
                    ? t('maintenance.bannerCritical')
                    : t('maintenance.bannerPrefix')}
                </strong>
                {formData.message || t('maintenance.previewPlaceholder')}
              </div>
            </div>
          </div>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">{t('maintenance.scheduledTitle')}</h2>
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            onClick={() => setSchedFormVisible((visible) => !visible)}
          >
            + {t('maintenance.scheduledFormTitle')}
          </button>
        </div>

        {schedError && <div className="maintenance-management-error">{schedError}</div>}

        {schedFormVisible && (
          <form className="scheduled-form" onSubmit={handleAddWindow}>
            {schedFormError && <div className="maintenance-management-error">{schedFormError}</div>}
            <div className="scheduled-form-grid">
              <div className="form-group">
                <label className="form-label">{t('maintenance.scheduledFromLabel')}</label>
                <input
                  type="datetime-local"
                  name="startTime"
                  className="input"
                  value={schedFormData.startTime}
                  onChange={handleSchedFormChange}
                  lang={lang === 'de' ? 'de-DE' : 'en-US'}
                  required
                />
              </div>
              <div className="form-group">
                <label className="form-label">{t('maintenance.scheduledToLabel')}</label>
                <input
                  type="datetime-local"
                  name="endTime"
                  className="input"
                  value={schedFormData.endTime}
                  onChange={handleSchedFormChange}
                  lang={lang === 'de' ? 'de-DE' : 'en-US'}
                  required
                />
              </div>
              <div className="form-group">
                <label className="form-label">{t('maintenance.severityLabel')}</label>
                <select
                  className="select"
                  name="severity"
                  value={schedFormData.severity}
                  onChange={handleSchedFormChange}
                >
                  <option value="INFO">{t('maintenance.severityInfo')}</option>
                  <option value="WARNING">{t('maintenance.severityWarning')}</option>
                  <option value="CRITICAL">{t('maintenance.severityCritical')}</option>
                </select>
              </div>
              <div className="form-group scheduled-form-message">
                <label className="form-label">{t('maintenance.messageLabel')}</label>
                <textarea
                  name="message"
                  className="input"
                  value={schedFormData.message}
                  onChange={handleSchedFormChange}
                  placeholder={t('maintenance.messagePlaceholder')}
                  rows={2}
                  maxLength={500}
                />
              </div>
            </div>

            <div className="maintenance-management-preview">
              <h3>{t('maintenance.previewTitle')}</h3>
              <div className={`maintenance-banner maintenance-banner-${schedFormData.severity.toLowerCase()}`}>
                <div className="maintenance-banner-content">
                  <span className="maintenance-banner-icon" aria-hidden="true">&#9888;&#65039;</span>
                  <div className="maintenance-banner-text">
                    <strong>
                      {schedFormData.severity === 'CRITICAL'
                        ? t('maintenance.bannerCritical')
                        : t('maintenance.bannerPrefix')}
                    </strong>
                    {schedFormData.message || t('maintenance.previewPlaceholder')}
                  </div>
                </div>
              </div>
            </div>

            <div className="form-actions">
              <button type="submit" className="btn btn-primary" disabled={addingWindow}>
                {addingWindow ? t('maintenance.scheduledAdding') : t('maintenance.scheduledAddBtn')}
              </button>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => { setSchedFormVisible(false); setSchedFormError(null) }}
              >
                {t('event.cancel')}
              </button>
            </div>
          </form>
        )}

        {schedLoading ? (
          <div className="maintenance-management-loading">{t('maintenance.loading')}</div>
        ) : scheduled.length === 0 ? (
          <p className="maintenance-scheduled-empty">{t('maintenance.scheduledEmpty')}</p>
        ) : (
          <table className="scheduled-table">
            <thead>
              <tr>
                <th>{t('maintenance.scheduledCol.start')}</th>
                <th>{t('maintenance.scheduledCol.end')}</th>
                <th>{t('maintenance.scheduledCol.severity')}</th>
                <th>{t('maintenance.scheduledCol.message')}</th>
                <th>{t('maintenance.scheduledCol.status')}</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {scheduled.map((maintenanceWindow) => {
                const status = scheduledStatus(maintenanceWindow)
                const severityKey = `maintenance.severity${maintenanceWindow.severity.charAt(0)}${maintenanceWindow.severity.slice(1).toLowerCase()}`
                return (
                  <tr key={maintenanceWindow.id}>
                    <td>{formatLocal(maintenanceWindow.startTime, lang)}</td>
                    <td>{formatLocal(maintenanceWindow.endTime, lang)}</td>
                    <td>
                      <span className={`severity-badge severity-${maintenanceWindow.severity.toLowerCase()}`}>
                        {t(severityKey)}
                      </span>
                    </td>
                    <td className="scheduled-table-message">{maintenanceWindow.message}</td>
                    <td>
                      <span className={`status-badge status-${status}`}>
                        {t(`maintenance.scheduledStatus.${status}`)}
                      </span>
                    </td>
                    <td>
                      <button
                        type="button"
                        className="btn btn-danger btn-sm"
                        onClick={() => handleDeleteWindow(maintenanceWindow.id)}
                      >
                        {t('maintenance.scheduledDelete')}
                      </button>
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        )}
      </div>
    </div>
  )
}

export default MaintenanceManagement
