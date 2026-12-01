import { Link } from 'react-router-dom'
import { useT } from '../translations'

/**
 * Compact building card. Address is shown in the campus map popup, so the
 * card itself focuses on identity (short + full name) and room status counts.
 */
function BuildingCard({ building }) {
  const info = building.buildingInfo
  const rooms = building.rooms || []
  const encodedName = encodeURIComponent(info.fullName)
  const { t } = useT()

  const statusCounts = rooms.reduce((acc, room) => {
    const status = room.status?.toLowerCase() || 'unknown'
    acc[status] = (acc[status] || 0) + 1
    return acc
  }, {})

  return (
    <Link to={`/buildings/${encodedName}`} style={{ textDecoration: 'none' }}>
      <div
        className="card building-card"
        style={{ padding: '16px 18px', display: 'flex', flexDirection: 'column', gap: 10 }}
      >
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 10 }}>
          <h3 className="card-title" style={{ margin: 0, fontSize: 14 }}>{info.fullName}</h3>
          <span style={{
            padding: '2px 8px',
            background: 'var(--bg-tertiary)',
            borderRadius: 4,
            fontSize: 11,
            fontWeight: 700,
            color: 'var(--text-secondary)',
            letterSpacing: '0.02em',
          }}>
            {info.shortName}
          </span>
        </div>

        <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
          🏠 {rooms.length} {t('common.rooms').toLowerCase()}
        </div>

        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6 }}>
          {Object.entries(statusCounts).map(([status, count]) => (
            <span
              key={status}
              className="room-mini-badge"
              style={{
                background: getStatusBgColor(status),
                color: getStatusColor(status),
                padding: '2px 8px',
                borderRadius: 12,
                fontSize: 11,
                fontWeight: 600,
                lineHeight: 1.4,
              }}
            >
              {count} {t(`status.${status}`)}
            </span>
          ))}
        </div>
      </div>
    </Link>
  )
}

function getStatusColor(status) {
  const colors = {
    free: 'var(--status-free)',
    occupied: 'var(--status-occupied)',
    full: 'var(--status-full)',
    reserved: 'var(--status-reserved)',
    event: 'var(--status-event)',
  }
  return colors[status] || 'var(--text-secondary)'
}

function getStatusBgColor(status) {
  const colors = {
    free: 'rgba(0, 230, 118, 0.15)',
    occupied: 'rgba(255, 196, 0, 0.15)',
    full: 'rgba(255, 82, 82, 0.15)',
    reserved: 'rgba(124, 77, 255, 0.15)',
    event: 'rgba(255, 110, 64, 0.15)',
  }
  return colors[status] || 'var(--bg-tertiary)'
}

export default BuildingCard
