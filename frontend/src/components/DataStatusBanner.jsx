import { useEffect, useState } from 'react'
import { DATA_REFRESH_INTERVAL_MS, MAX_DATA_AGE_MS, fetchDataRefreshStatus } from '../services/api'
import { useT } from '../translations'

function DataStatusBanner() {
  const { t, lang } = useT()
  const locale = lang === 'de' ? 'de-CH' : 'en-CH'

  const [status, setStatus] = useState(null)
  const [browserOffline, setBrowserOffline] = useState(
    typeof navigator !== 'undefined' ? !navigator.onLine : false
  )
  const [serverReachable, setServerReachable] = useState(true)
  const [now, setNow] = useState(Date.now())

  useEffect(() => {
    let active = true

    async function loadStatus() {
      try {
        const nextStatus = await fetchDataRefreshStatus()
        if (!active) {
          return
        }

        setStatus(nextStatus)
        setServerReachable(true)
        setNow(Date.now())
      } catch {
        if (!active) {
          return
        }

        setServerReachable(false)
        setNow(Date.now())
      }
    }

    function handleOnline() {
      setBrowserOffline(false)
      void loadStatus()
    }

    function handleOffline() {
      setBrowserOffline(true)
      setNow(Date.now())
    }

    void loadStatus()

    const intervalId = window.setInterval(() => {
      void loadStatus()
    }, DATA_REFRESH_INTERVAL_MS)

    window.addEventListener('online', handleOnline)
    window.addEventListener('offline', handleOffline)

    return () => {
      active = false
      window.clearInterval(intervalId)
      window.removeEventListener('online', handleOnline)
      window.removeEventListener('offline', handleOffline)
    }
  }, [])

  function formatTimestamp(timestamp) {
    if (!timestamp) {
      return null
    }

    return timestamp.toLocaleTimeString(locale, {
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit'
    })
  }

  function unavailableBanner(prefix, formattedLastSuccess, isStale, noDataMessage, tooltip) {
    if (formattedLastSuccess && isStale) {
      return { variant: 'error', message: `${prefix}. ${t('banner.olderThan5Min')}: ${formattedLastSuccess}`, tooltip }
    }
    if (formattedLastSuccess) {
      return { variant: 'warning', message: `${prefix}. ${t('banner.lastUpdate')}: ${formattedLastSuccess}`, tooltip }
    }
    return { variant: 'error', message: noDataMessage, tooltip }
  }

  function buildBannerState(status, environment) {
    const { browserOffline, serverReachable, now } = environment
    const lastSuccessfulRefresh = parseTimestamp(status?.lastSuccessfulRefresh)
    const staleByTime = isOlderThanMaxAge(lastSuccessfulRefresh, now)
    const formattedLastSuccess = formatTimestamp(lastSuccessfulRefresh)

    if (browserOffline) {
      return unavailableBanner(t('banner.offlinePrefix'), formattedLastSuccess, staleByTime, t('banner.offline'))
    }

    if (!serverReachable) {
      return unavailableBanner(t('banner.serverUnavailablePrefix'), formattedLastSuccess, staleByTime, t('banner.serverDown'))
    }

    if (!status?.lastRefreshAttempt) {
      return { variant: 'warning', message: t('banner.loading') }
    }

    if (status.offline) {
      return unavailableBanner(t('banner.offlinePrefix'), formattedLastSuccess, status.stale || staleByTime, t('banner.offlineNoUpdate'), status.lastErrorSummary)
    }

    if (formattedLastSuccess && (status.stale || staleByTime)) {
      return { variant: 'warning', message: `${t('banner.dataStale')}: ${formattedLastSuccess}`, tooltip: status.lastErrorSummary }
    }

    if (formattedLastSuccess) {
      return { variant: 'current', message: `${t('banner.dataCurrent')}: ${formattedLastSuccess}`, tooltip: status.lastErrorSummary }
    }

    return {
      variant: 'warning',
      message: t('banner.loading')
    }
  }

  const banner = buildBannerState(status, {
    browserOffline,
    serverReachable,
    now
  })

  return (
    <div
      className={`data-status-banner data-status-${banner.variant}`}
      title={banner.tooltip || undefined}
    >
      <div className="data-status-copy">
        <span className="data-status-eyebrow">{t('banner.liveData')}</span>
        <strong>{banner.message}</strong>
      </div>
      <span className="data-status-meta">{t('banner.autoRefresh')}</span>
    </div>
  )
}

function parseTimestamp(value) {
  if (!value) {
    return null
  }

  const parsed = new Date(value)
  return Number.isNaN(parsed.getTime()) ? null : parsed
}

function isOlderThanMaxAge(timestamp, now) {
  return Boolean(timestamp) && now - timestamp.getTime() > MAX_DATA_AGE_MS
}

export default DataStatusBanner
