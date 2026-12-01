import { Link } from 'react-router-dom'
import StatusBadge from './StatusBadge'
import { useT } from '../translations'

/**
 * Room card component displaying room info
 */
function RoomCard({ room, buildingName, isFavorite }) {
  const { t } = useT()
  const encodedBuilding = encodeURIComponent(buildingName)
  const encodedRoom = encodeURIComponent(room.name)

  return (
    <Link
      to={`/buildings/${encodedBuilding}/rooms/${encodedRoom}`}
      style={{ textDecoration: 'none' }}
    >
      <div className="card room-card">
        <div className="card-header">
          <h3 className="card-title">{room.name}</h3>
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
            {isFavorite && <span style={{ fontSize: '16px', lineHeight: 1 }}>❤️</span>}
            <StatusBadge status={room.status} />
          </div>
        </div>
        
        <div className="room-info">
          <div className="room-stat">
            <span className="room-stat-label">{t('room.floor')}</span>
            <span className="room-stat-value">{room.floor}</span>
          </div>
          <div className="room-stat">
            <span className="room-stat-label">{t('room.seats')}</span>
            <span className="room-stat-value">{room.seats}</span>
          </div>
          <div className="room-stat">
            <span className="room-stat-label">{t('room.occupancy')}</span>
            <span className="room-stat-value">{room.occupancy}/{room.seats}</span>
          </div>
        </div>
        
        {room.equipment?.roomInfrastructure?.length > 0 && (
          <div className="equipment-list">
            {room.equipment.roomInfrastructure.map(infra => (
              <span key={infra} className="equipment-tag">{t('infra.' + infra)}</span>
            ))}
          </div>
        )}
        
        {room.accessible && (
          <div style={{ marginTop: '12px', fontSize: '13px', color: 'var(--text-muted)' }}>
            ♿ {t('common.accessible')}
          </div>
        )}
      </div>
    </Link>
  )
}

export default RoomCard
