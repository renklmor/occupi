/**
 * Segmented control for switching between the week and day views in the
 * RoomHistoryPanel and RoomPredictionPanel.
 *
 * @param {{value: 'week'|'day', onChange: (v: 'week'|'day') => void, weekLabel: string, dayLabel: string}} props
 */
export default function RangeToggle({ value, onChange, weekLabel, dayLabel }) {
  const isWeek = value === 'week'
  return (
    <div
      role="tablist"
      style={{
        display: 'inline-flex',
        border: '1px solid var(--border)',
        borderRadius: 'var(--radius-md)',
        background: 'var(--bg-card)',
        overflow: 'hidden'
      }}
    >
      <button
        type="button"
        role="tab"
        aria-selected={isWeek}
        onClick={() => onChange('week')}
        style={buttonStyle(isWeek)}
      >
        {weekLabel}
      </button>
      <button
        type="button"
        role="tab"
        aria-selected={!isWeek}
        onClick={() => onChange('day')}
        style={buttonStyle(!isWeek)}
      >
        {dayLabel}
      </button>
    </div>
  )
}

function buttonStyle(active) {
  return {
    padding: '6px 12px',
    fontSize: '12px',
    fontWeight: 600,
    background: active ? 'var(--blue)' : 'transparent',
    color: active ? 'var(--on-primary)' : 'var(--text-secondary)',
    border: 'none',
    cursor: 'pointer',
    transition: 'background 0.15s ease'
  }
}
