import { useEffect, useState } from 'react'
import { useT } from '../translations'
import '../styles/maintenance-banner.css'

/**
 * Dismiss key is scoped per banner identity:
 *   - Scheduled window  → "maint-<scheduledId>"
 *   - Manual maintenance → "maint-manual"
 */
function dismissKey(status) {
  return status?.scheduledId
    ? `maint-${status.scheduledId}`
    : 'maint-manual'
}

function MaintenanceBanner() {
  const { t } = useT()
  const [status, setStatus] = useState(null)
  const [loading, setLoading] = useState(true)
  const [isDismissed, setIsDismissed] = useState(false)
  const [dismissChecked, setDismissChecked] = useState(false)

  useEffect(() => {
    const loadStatus = async () => {
      try {
        const response = await fetch('/api/v1/system-status')
        if (response.ok) {
          const data = await response.json()
          setStatus(data)
        }
      } catch (error) {
        console.error('Failed to fetch system status:', error)
      } finally {
        setLoading(false)
      }
    }

    void loadStatus()

    const interval = setInterval(() => {
      void loadStatus()
    }, 60000)

    return () => clearInterval(interval)
  }, [])

  // Once status is known, check if this specific banner has been dismissed
  useEffect(() => {
    if (!loading) {
      const key = dismissKey(status)
      setIsDismissed(sessionStorage.getItem(key) === 'true')
      setDismissChecked(true)
    }
  }, [status, loading])

  const handleDismiss = () => {
    const key = dismissKey(status)
    sessionStorage.setItem(key, 'true')
    setIsDismissed(true)
  }

  if (loading || !dismissChecked || isDismissed || !status?.maintenanceEnabled) {
    return null
  }

  const severityClass = `maintenance-banner-${status.severity?.toLowerCase() ?? 'info'}`
  const prefix = status.severity === 'CRITICAL'
    ? t('maintenance.bannerCritical')
    : t('maintenance.bannerPrefix')

  return (
    <div className={`maintenance-banner ${severityClass}`}>
      <div className="maintenance-banner-content">
        <span className="maintenance-banner-icon">⚠️</span>
        <div className="maintenance-banner-text">
          <strong>{prefix}</strong>
          {status.message}
        </div>
      </div>
      <button
        type="button"
        className="maintenance-banner-close"
        onClick={handleDismiss}
        aria-label={t('maintenance.bannerDismiss')}
      >
        ✕
      </button>
    </div>
  )
}

export default MaintenanceBanner
