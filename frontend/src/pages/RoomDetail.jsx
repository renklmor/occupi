import { useState, useEffect } from 'react'
import { useParams, Link } from 'react-router-dom'
import { DATA_REFRESH_INTERVAL_MS, fetchRoom, fetchFavorites, addFavorite, removeFavorite } from '../services/api'
import { useFakeData } from '../App'
import RoomPredictionPanel from '../components/RoomPredictionPanel'
import RoomHistoryPanel from '../components/RoomHistoryPanel'
import StatusBadge from '../components/StatusBadge'
import EventBox from '../components/EventBox'
import useAutoRefresh from '../hooks/useAutoRefresh'
import { useT } from '../translations'
import CommentBox from '../components/CommentBox'
import RatingBox from '../components/RatingBox'

function RoomDetail() {
  const { buildingName, roomName } = useParams()
  const { fakeMode } = useFakeData()
  const [room, setRoom] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [eventsRefreshKey, setEventsRefreshKey] = useState(0)
  const [isFavorite, setIsFavorite] = useState(false)
  const [favoriteLoading, setFavoriteLoading] = useState(false)
  const [dataNonce, setDataNonce] = useState(0)

  const { t } = useT()

  const decodedBuilding = decodeURIComponent(buildingName)
  const decodedRoom = decodeURIComponent(roomName)

  useEffect(() => {
    void loadRoom()
    void loadFavoriteStatus()
  }, [buildingName, roomName, fakeMode])

  useAutoRefresh(() => loadRoom({ silent: true }), [buildingName, roomName, fakeMode], DATA_REFRESH_INTERVAL_MS)

  async function loadRoom(options = {}) {
    const { silent = false } = options
    const hasData = Boolean(room)

    try {
      if (!silent || !hasData) {
        setLoading(true)
        setError(null)
      }
      const data = await fetchRoom(decodedBuilding, decodedRoom)
      setRoom(data)
      setError(null)
    } catch (err) {
      if (!silent || !hasData) {
        setError(err.message)
      }
    } finally {
      if (!silent || !hasData) {
        setLoading(false)
      }
    }
  }

  async function loadFavoriteStatus() {
    try {
      const favorites = await fetchFavorites()
      setIsFavorite(favorites.includes(decodedRoom))
    } catch {
      setIsFavorite(false)
    }
  }

  async function toggleFavorite() {
    if (favoriteLoading) return
    setFavoriteLoading(true)
    try {
      if (isFavorite) {
        await removeFavorite(decodedRoom)
        setIsFavorite(false)
      } else {
        await addFavorite(decodedRoom)
        setIsFavorite(true)
      }
    } catch {
      // silently ignore — state stays unchanged
    } finally {
      setFavoriteLoading(false)
    }
  }


  function formatRoomType(type) {
    if (!type) return t('common.unknown')
    return type.replace(/_/g, ' ').toLowerCase().replace(/\b\w/g, c => c.toUpperCase())
  }

  function formatInfrastructure(item) {
    if (!item) return ''
    return item.replace(/_/g, ' ').toLowerCase().replace(/\b\w/g, c => c.toUpperCase())
  }

  if (loading) {
    return (
      <div className="loading">
        <div className="spinner"></div>
      </div>
    )
  }
  
  if (error || !room) {
    return (
      <div className="empty-state">
        <div className="empty-state-icon">🚪</div>
        <p>Room not found</p>
        <Link to="/" className="btn btn-secondary" style={{ marginTop: '16px' }}>
          Back to Dashboard
        </Link>
      </div>
    )
  }


  const events = room.currentEvents || []
  const equipment = room.equipment || {}
  const infrastructure = equipment.roomInfrastructure || []

  return (
    <div>
      <nav className="breadcrumb">
        <Link to="/">{t('nav.dashboard')}</Link>
        <span className="breadcrumb-separator">/</span>
        <Link to={`/buildings/${buildingName}`}>{decodedBuilding}</Link>
        <span className="breadcrumb-separator">/</span>
        <span className="breadcrumb-current">{room.name}</span>
      </nav>

      <header className="page-header" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
        <div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '16px', marginBottom: '8px' }}>
            <h1 className="page-title">{room.name}</h1>
            <StatusBadge status={room.status} />
            <button
              onClick={toggleFavorite}
              disabled={favoriteLoading}
              title={isFavorite ? 'Remove from favourites' : 'Add to favourites'}
              style={{
                background: 'none',
                border: 'none',
                cursor: favoriteLoading ? 'default' : 'pointer',
                fontSize: '24px',
                lineHeight: 1,
                padding: '4px',
                opacity: favoriteLoading ? 0.5 : 1,
                transition: 'transform 0.15s ease',
              }}
              onMouseEnter={e => { if (!favoriteLoading) e.currentTarget.style.transform = 'scale(1.2)' }}
              onMouseLeave={e => { e.currentTarget.style.transform = 'scale(1)' }}
            >
              {isFavorite ? '❤️' : '🤍'}
            </button>
          </div>
          <p className="page-subtitle">
            {t('room.floor')} {room.floor} · {formatRoomType(room.roomType)} · {decodedBuilding}
          </p>
        </div>
        <button
          className="btn btn-secondary"
          onClick={() => { void loadRoom(); setDataNonce(n => n + 1); setEventsRefreshKey(k => k + 1) }}
        >
          {t('common.refresh')}
        </button>
      </header>

      <div className="grid grid-2" style={{ marginBottom: '32px' }}>
        <div className="card">
          <h3 className="card-title" style={{ marginBottom: '20px' }}>{t('room.information')}</h3>

          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2, 1fr)', gap: '20px' }}>
            <div className="room-stat">
              <span className="room-stat-label">{t('room.seats')}</span>
              <span className="room-stat-value">{room.seats}</span>
            </div>
            <div className="room-stat">
              <span className="room-stat-label">{t('room.currentOccupancy')}</span>
              <span className="room-stat-value">{room.occupancy}</span>
            </div>
            <div className="room-stat">
              <span className="room-stat-label">{t('room.roomType')}</span>
              <span className="room-stat-value" style={{ fontSize: '14px' }}>
                {formatRoomType(room.roomType)}
              </span>
            </div>
            <div className="room-stat">
              <span className="room-stat-label">{t('room.accessibility')}</span>
              <span className="room-stat-value" style={{ fontSize: '14px' }}>
                {room.accessible ? `♿ ${t('common.accessible')}` : t('common.standard')}
              </span>
            </div>
          </div>

          {room.description && (
            <div style={{ marginTop: '20px', paddingTop: '20px', borderTop: '1px solid var(--border-color)' }}>
              <span className="room-stat-label">{t('room.description')}</span>
              <p style={{ marginTop: '8px', color: 'var(--text-secondary)', lineHeight: '1.6' }}>
                {room.description}
              </p>
            </div>
          )}
        </div>

        <div className="card">
          <h3 className="card-title" style={{ marginBottom: '20px' }}>{t('room.equipment')}</h3>

          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2, 1fr)', gap: '20px', marginBottom: '20px' }}>
            <div className="room-stat">
              <span className="room-stat-label">{t('room.wallPlugs')}</span>
              <span className="room-stat-value">{equipment.wallplugs || 0}</span>
            </div>
            <div className="room-stat">
              <span className="room-stat-label">{t('room.wifiQuality')}</span>
              <span className="room-stat-value">
                {'📶'.repeat(equipment.wifiQuality || 0)}
                <span style={{ color: 'var(--text-muted)', marginLeft: '8px' }}>
                  {equipment.wifiQuality || 0}/5
                </span>
              </span>
            </div>
          </div>

          {infrastructure.length > 0 && (
            <div>
              <span className="room-stat-label">{t('room.infrastructure')}</span>
              <div className="equipment-list" style={{ marginTop: '12px' }}>
                {infrastructure.map(item => (
                  <span key={item} className="equipment-tag">
                    {getInfrastructureIcon(item)} {t('infra.' + item)}
                  </span>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>

      <EventBox building={decodedBuilding} roomName={decodedRoom} refreshKey={eventsRefreshKey} />
      <RatingBox roomName={decodedRoom} />
      <CommentBox roomName={decodedRoom} />
      
      <div className="card" style={{ marginTop: '24px', padding: '10px 20px', display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '16px', flexWrap: 'wrap' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '12px', minWidth: 0 }}>
          <span style={{ fontWeight: 600, fontSize: '14px', whiteSpace: 'nowrap' }}>{t('room.upcomingReservations')}</span>
          <span style={{ color: 'var(--text-muted)', fontSize: '13px' }}>{t('room.noReservationSystem')}</span>
        </div>
        <a
          href="https://rooms.zhaw.ch/"
          target="_blank"
          rel="noopener noreferrer"
          className="btn btn-secondary"
          style={{ whiteSpace: 'nowrap', flexShrink: 0, padding: '5px 12px', fontSize: '13px' }}
        >
          {t('room.goToReservation')}
        </a>
      </div>

      <div style={{ marginTop: '24px' }}>
        <RoomHistoryPanel roomName={decodedRoom} capacity={room.seats} refreshKey={dataNonce} />
      </div>

      <div style={{ marginTop: '24px' }}>
        <RoomPredictionPanel buildingName={decodedBuilding} roomName={decodedRoom} refreshKey={dataNonce} />
      </div>
    </div>
  )
}

function getInfrastructureIcon(item) {
  const icons = {
    BLACKBOARD: '📋',
    WHITEBOARD: '🖼️',
    FLIPCHART: '📊',
    PROJECTOR: '📽️',
    AIR_CONDITIONER: '❄️',
  }
  return icons[item] || '📦'
}

export default RoomDetail