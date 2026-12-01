import { useEffect, useMemo, useState } from 'react'
import { fetchRoomHistoryDaily, fetchRoomHistoryHourly } from '../services/api'
import { useT } from '../translations'
import OccupancyBarChart from './OccupancyBarChart'
import RangeToggle from './RangeToggle'

const HISTORY_WINDOW_DAYS = 7

function todayIso() {
  const now = new Date()
  const year = now.getFullYear()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function formatWeekday(isoDate, locale) {
  const date = new Date(`${isoDate}T00:00:00`)
  if (Number.isNaN(date.getTime())) return isoDate
  return date.toLocaleDateString(locale, { weekday: 'short', day: '2-digit', month: '2-digit' })
}

function formatHour(hour, locale) {
  const date = new Date()
  date.setHours(hour, 0, 0, 0)
  return date.toLocaleTimeString(locale, { hour: '2-digit', minute: '2-digit' })
}

export default function RoomHistoryPanel({ roomName, capacity, refreshKey = 0 }) {
  const { t, lang } = useT()
  const locale = lang === 'de' ? 'de-CH' : 'en-CH'

  const [range, setRange] = useState('week')
  const [selectedDate, setSelectedDate] = useState(todayIso)
  const [daily, setDaily] = useState([])
  const [hourly, setHourly] = useState([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState(null)

  useEffect(() => {
    let cancelled = false
    async function load() {
      setLoading(true)
      setError(null)
      try {
        if (range === 'week') {
          const data = await fetchRoomHistoryDaily(roomName, HISTORY_WINDOW_DAYS)
          if (!cancelled) setDaily(Array.isArray(data) ? data : [])
        } else {
          const data = await fetchRoomHistoryHourly(roomName, selectedDate)
          if (!cancelled) setHourly(Array.isArray(data) ? data : [])
        }
      } catch (err) {
        if (!cancelled) setError(err.message)
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => { cancelled = true }
  }, [range, selectedDate, roomName, refreshKey])

  const chartData = useMemo(() => {
    if (range === 'week') {
      return daily.map(entry => ({
        key: entry.date,
        label: formatWeekday(entry.date, locale),
        value: entry.averageOccupancy,
        peak: entry.peakOccupancy,
        sampleCount: entry.sampleCount
      }))
    }
    return hourly.map(entry => ({
      key: String(entry.hour),
      label: formatHour(entry.hour, locale),
      value: entry.averageOccupancy,
      peak: entry.peakOccupancy,
      sampleCount: entry.sampleCount
    }))
  }, [range, daily, hourly, locale])

  const totalSamples = chartData.reduce((sum, entry) => sum + (entry.sampleCount || 0), 0)
  const tooltipLabels = {
    average: t('room.history.tooltipAverage'),
    peak: t('room.history.tooltipPeak'),
    samples: t('room.history.tooltipSamples')
  }

  return (
    <div className="card prediction-panel">
      <div className="prediction-header" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: '12px', flexWrap: 'wrap' }}>
        <div>
          <h3 className="prediction-title">{t('room.history')}</h3>
          <p className="prediction-helper-text">
            {range === 'week' ? t('room.history.weekHint') : t('room.history.dayHint')}
          </p>
        </div>
        <div style={{ display: 'flex', gap: '8px', alignItems: 'center', flexWrap: 'wrap' }}>
          {range === 'day' && (
            <label style={{ display: 'flex', gap: '6px', alignItems: 'center', fontSize: '12px', color: 'var(--text-muted)' }}>
              <span>{t('room.history.datePicker')}:</span>
              <input
                type="date"
                value={selectedDate}
                max={todayIso()}
                onChange={e => setSelectedDate(e.target.value)}
                style={{
                  padding: '4px 8px',
                  border: '1px solid var(--border)',
                  borderRadius: 'var(--radius-md)',
                  background: 'var(--bg-input)',
                  color: 'var(--text-primary)',
                  fontSize: '12px'
                }}
              />
            </label>
          )}
          <RangeToggle
            value={range}
            onChange={setRange}
            weekLabel={t('room.history.weekToggle')}
            dayLabel={t('room.history.dayToggle')}
          />
        </div>
      </div>

      {loading ? (
        <div className="prediction-empty-state"><p>{t('room.history.loading')}</p></div>
      ) : error ? (
        <div className="prediction-empty-state">
          <p>{t('room.history.error')}</p>
          <span className="prediction-helper-text">{error}</span>
        </div>
      ) : totalSamples === 0 ? (
        <div className="prediction-empty-state"><p>{t('room.history.empty')}</p></div>
      ) : (
        <OccupancyBarChart
          data={chartData}
          capacity={capacity}
          tooltipLabels={tooltipLabels}
        />
      )}
    </div>
  )
}
