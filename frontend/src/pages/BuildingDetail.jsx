import { useState, useEffect } from 'react'
import { useParams, Link } from 'react-router-dom'
import { DATA_REFRESH_INTERVAL_MS, fetchBuildingByName, fetchFavorites } from '../services/api'
import { useFakeData } from '../App'
import RoomCard from '../components/RoomCard'
import LocationMap from '../components/LocationMap'
import useAutoRefresh from '../hooks/useAutoRefresh'
import { useT } from '../translations'

function BuildingDetail() {
  const { buildingName } = useParams()
  const { fakeMode, realRoomIds } = useFakeData()
  const [building, setBuilding] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [favorites, setFavorites] = useState([])
  const { t } = useT()

  useEffect(() => {
    void loadBuilding()
    fetchFavorites().then(setFavorites).catch(() => setFavorites([]))
  }, [buildingName, fakeMode])

  useAutoRefresh(() => loadBuilding({ silent: true }), [buildingName, fakeMode], DATA_REFRESH_INTERVAL_MS)
  
  async function loadBuilding(options = {}) {
    const { silent = false } = options
    const hasData = Boolean(building)

    try {
      if (!silent || !hasData) {
        setLoading(true)
        setError(null)
      }

      const data = await fetchBuildingByName(decodeURIComponent(buildingName))
      setBuilding(data)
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
  
  if (loading) {
    return (
      <div className="loading">
        <div className="spinner"></div>
      </div>
    )
  }
  
  if (error || !building) {
    return (
      <div className="empty-state">
        <div className="empty-state-icon">🏢</div>
        <p>{t('building.notFound')}</p>
        <Link to="/" className="btn btn-secondary" style={{ marginTop: '16px' }}>
          {t('building.backToDashboard')}
        </Link>
      </div>
    )
  }
  
  const info = building.buildingInfo
  const allRooms = building.rooms || []
  const rooms = realRoomIds ? allRooms.filter(r => realRoomIds.has(r.name)) : allRooms
  const floors = [...new Set(rooms.map(r => r.floor))].sort()
  
  return (
    <div>
      <nav className="breadcrumb">
        <Link to="/">{t('nav.dashboard')}</Link>
        <span className="breadcrumb-separator">/</span>
        <span className="breadcrumb-current">{info.fullName}</span>
      </nav>
      
      <header className="page-header">
        <div style={{ display: 'flex', alignItems: 'center', gap: '16px' }}>
          <h1 className="page-title">{info.fullName}</h1>
          <span style={{ 
            padding: '6px 14px', 
            background: 'var(--accent-glow)', 
            border: '1px solid var(--accent-primary)',
            borderRadius: '8px',
            fontSize: '14px',
            color: 'var(--accent-primary)',
            fontWeight: '600'
          }}>
            {info.shortName}
          </span>
        </div>
        <p className="page-subtitle">
          📍 {info.street}, {info.postcode} {info.city} · {info.department}
        </p>
      </header>
      
      <div className="stats-grid" style={{ marginBottom: '32px' }}>
        <div className="stat-card">
          <div className="stat-value">{rooms.length}</div>
          <div className="stat-label">{t('building.totalRooms')}</div>
        </div>
        <div className="stat-card">
          <div className="stat-value">{floors.length}</div>
          <div className="stat-label">{t('building.floors')}</div>
        </div>
        <div className="stat-card">
          <div className="stat-value" style={{ color: 'var(--status-free)' }}>
            {rooms.filter(r => r.status?.toLowerCase() === 'free').length}
          </div>
          <div className="stat-label">{t('building.free')}</div>
        </div>
        <div className="stat-card">
          <div className="stat-value" style={{ color: 'var(--status-occupied)' }}>
            {rooms.filter(r => ['occupied', 'full'].includes(r.status?.toLowerCase())).length}
          </div>
          <div className="stat-label">{t('building.inUse')}</div>
        </div>
      </div>

      <div style={{ marginBottom: '32px' }}>
        <LocationMap variant="building" building={building} />
      </div>

      {floors.map(floor => {
        const floorRooms = rooms.filter(r => r.floor === floor)
        return (
          <div key={floor} style={{ marginBottom: '40px' }}>
            <h2 style={{ 
              fontSize: '18px', 
              fontWeight: '600', 
              marginBottom: '20px',
              color: 'var(--text-secondary)'
            }}>
              {t('building.floor')} {floor}
              <span style={{ 
                marginLeft: '12px', 
                fontSize: '14px', 
                color: 'var(--text-muted)' 
              }}>
                ({floorRooms.length} {t('common.rooms').toLowerCase()})
              </span>
            </h2>
            <div className="grid grid-3">
              {floorRooms.map(room => (
                <RoomCard key={room.name} room={room} buildingName={info.fullName} isFavorite={favorites.includes(room.name)} />
              ))}
            </div>
          </div>
        )
      })}
    </div>
  )
}

export default BuildingDetail
