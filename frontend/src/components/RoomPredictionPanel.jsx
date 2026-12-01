import { useEffect, useMemo, useState } from 'react'
import { fetchRoomPrediction } from '../services/api'
import { useT } from '../translations'
import OccupancyBarChart from './OccupancyBarChart'
import RangeToggle from './RangeToggle'

function formatWeekday(slotStart, locale) {
  const date = new Date(slotStart)
  if (Number.isNaN(date.getTime())) return slotStart
  return date.toLocaleDateString(locale, { weekday: 'short', day: '2-digit', month: '2-digit' })
}

function formatHour(slotStart, locale) {
  const date = new Date(slotStart)
  if (Number.isNaN(date.getTime())) return slotStart
  return date.toLocaleTimeString(locale, { hour: '2-digit', minute: '2-digit' })
}

export default function RoomPredictionPanel({ buildingName, roomName, refreshKey = 0 }) {
  const { t, lang } = useT()
  const locale = lang === 'de' ? 'de-CH' : 'en-CH'

  const [range, setRange] = useState('week')
  const [prediction, setPrediction] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  useEffect(() => {
    let cancelled = false
    async function load() {
      setLoading(true)
      setError(null)
      try {
        const backendRange = range === 'week' ? 'daily' : 'hourly'
        const data = await fetchRoomPrediction(buildingName, roomName, backendRange)
        if (!cancelled) setPrediction(data)
      } catch (err) {
        if (!cancelled) {
          setPrediction(null)
          setError(err.message)
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => { cancelled = true }
  }, [range, buildingName, roomName, refreshKey])

  const chartData = useMemo(() => {
    if (!prediction?.predictions?.length) return []
    return prediction.predictions.map(slot => ({
      key: slot.slotStart,
      label: range === 'week' ? formatWeekday(slot.slotStart, locale) : formatHour(slot.slotStart, locale),
      value: slot.predictedOccupancy,
      peak: null,
      sampleCount: slot.sampleSize
    }))
  }, [prediction, range, locale])

  const tooltipLabels = {
    average: t('room.history.tooltipAverage'),
    peak: t('room.history.tooltipPeak'),
    samples: t('prediction.dataPoints')
  }

  const isEmpty = !loading && !error && (!prediction?.historyAvailable || chartData.length === 0)
  const capacity = prediction?.seats ?? 0

  return (
    <div className="card prediction-panel">
      <div
        className="prediction-header"
        style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: '12px', flexWrap: 'wrap' }}
      >
        <div>
          <h3 className="prediction-title">{t('prediction.title')}</h3>
          <p className="prediction-helper-text">
            {range === 'week' ? t('prediction.weekHint') : t('prediction.dayHint')}
          </p>
        </div>
        <RangeToggle
          value={range}
          onChange={setRange}
          weekLabel={t('prediction.weekToggle')}
          dayLabel={t('prediction.dayToggle')}
        />
      </div>

      {loading ? (
        <div className="prediction-empty-state"><p>{t('prediction.loading')}</p></div>
      ) : error ? (
        <div className="prediction-empty-state">
          <p>{t('prediction.error')}</p>
          <span className="prediction-helper-text">{error}</span>
        </div>
      ) : isEmpty ? (
        <div className="prediction-empty-state"><p>{t('prediction.noHistory')}</p></div>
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
