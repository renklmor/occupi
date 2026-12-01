import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, Cell } from 'recharts'

const LEVEL_COLORS = {
  high: 'var(--status-full)',
  medium: 'var(--status-occupied)',
  low: 'var(--status-free)',
  empty: 'var(--border)'
}

function levelFor(percent) {
  if (percent >= 70) return 'high'
  if (percent >= 40) return 'medium'
  if (percent > 0) return 'low'
  return 'empty'
}

function CustomTooltip({ active, payload, capacity, labels }) {
  if (!active || !payload?.length) return null
  const datum = payload[0].payload
  return (
    <div
      style={{
        background: 'var(--bg-card)',
        border: '1px solid var(--border)',
        borderRadius: 'var(--radius-md)',
        padding: '10px 12px',
        boxShadow: 'var(--shadow-md)',
        fontSize: '12px',
        color: 'var(--text-primary)',
        minWidth: '160px'
      }}
    >
      <div style={{ fontWeight: 700, marginBottom: '6px' }}>{datum.label}</div>
      <div style={{ display: 'flex', justifyContent: 'space-between', gap: '12px' }}>
        <span style={{ color: 'var(--text-muted)' }}>{labels.average}</span>
        <span style={{ fontWeight: 600 }}>{datum.value}{capacity ? ` / ${capacity}` : ''}</span>
      </div>
      {datum.peak != null && (
        <div style={{ display: 'flex', justifyContent: 'space-between', gap: '12px' }}>
          <span style={{ color: 'var(--text-muted)' }}>{labels.peak}</span>
          <span style={{ fontWeight: 600 }}>{datum.peak}{capacity ? ` / ${capacity}` : ''}</span>
        </div>
      )}
      {datum.sampleCount != null && (
        <div style={{ display: 'flex', justifyContent: 'space-between', gap: '12px', color: 'var(--text-muted)' }}>
          <span>{labels.samples}</span>
          <span>{datum.sampleCount}</span>
        </div>
      )}
    </div>
  )
}

/**
 * Renders a single-series bar chart for occupancy data.
 *
 * @param {Array<{key:string, label:string, value:number, peak?:number, sampleCount?:number}>} data
 * @param {number} capacity room capacity (used to scale the y-axis and color the bars)
 * @param {{average:string, peak:string, samples:string}} tooltipLabels
 * @param {number} [height=260]
 */
export default function OccupancyBarChart({ data, capacity, tooltipLabels, height = 260 }) {
  const yMax = Math.max(capacity || 0, ...data.map(d => d.peak ?? d.value), 1)

  return (
    <div style={{ width: '100%', height }}>
      <ResponsiveContainer>
        <BarChart data={data} margin={{ top: 10, right: 12, left: -10, bottom: 0 }}>
          <XAxis
            dataKey="label"
            tick={{ fill: 'var(--text-muted)', fontSize: 11 }}
            axisLine={{ stroke: 'var(--border)' }}
            tickLine={false}
            interval={0}
          />
          <YAxis
            tick={{ fill: 'var(--text-muted)', fontSize: 11 }}
            axisLine={{ stroke: 'var(--border)' }}
            tickLine={false}
            domain={[0, yMax]}
            allowDecimals={false}
            width={36}
          />
          <Tooltip
            cursor={{ fill: 'var(--bg-hover)' }}
            content={<CustomTooltip capacity={capacity} labels={tooltipLabels} />}
          />
          <Bar dataKey="value" radius={[4, 4, 0, 0]}>
            {data.map(entry => {
              const percent = capacity > 0 ? (entry.value / capacity) * 100 : 0
              return <Cell key={entry.key} fill={LEVEL_COLORS[levelFor(percent)]} />
            })}
          </Bar>
        </BarChart>
      </ResponsiveContainer>
    </div>
  )
}
