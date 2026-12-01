import { useState, useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import { DATA_REFRESH_INTERVAL_MS, fetchBuildings, fetchTopEventTags, fetchFavorites } from '../services/api'
import { useFakeData } from '../App'
import BuildingCard from '../components/BuildingCard'
import RoomCard from '../components/RoomCard'
import LocationMap from '../components/LocationMap'
import useAutoRefresh from '../hooks/useAutoRefresh'
import { useT } from '../translations'

function Dashboard() {
  const { t } = useT()
  const { fakeMode, realRoomIds } = useFakeData()
  const navigate = useNavigate()
  const [buildings, setBuildings] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [topTags, setTopTags] = useState([])
  const [favoriteRooms, setFavoriteRooms] = useState([])

  useEffect(() => {
    void loadBuildings()
    void fetchTopEventTags(5).then(setTopTags).catch(() => setTopTags([]))
  }, [fakeMode])

  useAutoRefresh(() => loadBuildings({ silent: true }), [fakeMode], DATA_REFRESH_INTERVAL_MS)

  async function loadBuildings(options = {}) {
    const { silent = false } = options
    const hasData = buildings.length > 0

    try {
      if (!silent || !hasData) {
        setLoading(true)
        setError(null)
      }

      const data = await fetchBuildings()
      setBuildings(data)
      setError(null)
      const favoriteNames = await fetchFavorites().catch(() => [])
      const matched = []
      for (const b of data) {
        for (const room of (b.rooms || [])) {
          if (favoriteNames.includes(room.name)) {
            matched.push({ room, buildingName: b.buildingInfo.fullName })
          }
        }
      }
      setFavoriteRooms(matched)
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

  const visibleBuildings = realRoomIds
    ? buildings
        .map(b => ({ ...b, rooms: (b.rooms || []).filter(r => realRoomIds.has(r.name)) }))
        .filter(b => b.rooms.length > 0)
    : buildings
  const stats = calculateStats(visibleBuildings)

  if (loading) {
    return (
      <div className="loading">
        <div className="spinner"></div>
      </div>
    )
  }

  if (error) {
    return (
      <div className="empty-state">
        <div className="empty-state-icon">⚠️</div>
        <p>{t('dashboard.error.loading')}</p>
        <button className="btn btn-secondary" onClick={loadBuildings} style={{ marginTop: '16px' }}>
          {t('common.tryAgain')}
        </button>
      </div>
    )
  }

  return (
    <div>
      <header className="page-header">
        <h1 className="page-title">{t('dashboard.title')}</h1>
        <p className="page-subtitle">{t('dashboard.subtitle')}</p>
      </header>

      <div style={{ marginBottom: '28px' }}>
        <LocationMap variant="campus" buildings={visibleBuildings} height={400} />
      </div>

      <div className="stats-grid" style={{ marginBottom: '28px' }}>
        <div className="stat-card">
          <div className="stat-value">{stats.totalBuildings}</div>
          <div className="stat-label">{t('dashboard.stat.buildings')}</div>
        </div>
        <div className="stat-card">
          <div className="stat-value">{stats.totalRooms}</div>
          <div className="stat-label">{t('dashboard.stat.totalRooms')}</div>
        </div>
        <div className="stat-card">
          <div className="stat-value" style={{ color: 'var(--status-free)' }}>{stats.freeRooms}</div>
          <div className="stat-label">{t('dashboard.stat.freeRooms')}</div>
        </div>
        <div className="stat-card">
          <div className="stat-value" style={{ color: 'var(--status-occupied)' }}>{stats.occupiedRooms}</div>
          <div className="stat-label">{t('dashboard.stat.occupied')}</div>
        </div>
      </div>

      {topTags.length > 0 && (
        <div className="card" style={{ marginBottom: '28px', padding: '16px 20px', background: 'var(--blue-light)', border: '1px solid var(--blue-mid)' }}>
          <div style={{ fontSize: '13px', fontWeight: '600', color: 'var(--blue)', marginBottom: '10px', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
            Top Event Tags
          </div>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
            {topTags.map(({ tag }) => (
              <button
                key={tag}
                onClick={() => navigate(`/search?q=${encodeURIComponent(tag)}`)}
                style={{
                  background: 'var(--blue)',
                  border: '1px solid var(--blue)',
                  borderRadius: '20px',
                  padding: '4px 12px',
                  fontSize: '13px',
                  cursor: 'pointer',
                  color: '#fff',
                  fontWeight: '500',
                }}
              >
                #{tag}
              </button>
            ))}
          </div>
        </div>
      )}

      <div style={{ marginBottom: '20px', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <h2 style={{ fontSize: '18px', fontWeight: '700' }}>{t('dashboard.heading.buildings')}</h2>
        <button className="btn btn-secondary" onClick={() => void loadBuildings()}>
          {t('common.refresh')}
        </button>
      </div>

      {groupBuildingsByCity(visibleBuildings).map(({ city, buildings: cityBuildings }) => (
        <section key={city} style={{ marginBottom: '28px' }}>
          <div style={{
            display: 'flex',
            alignItems: 'baseline',
            justifyContent: 'space-between',
            marginBottom: '12px',
          }}>
            <h3 style={{
              fontSize: '13px',
              fontWeight: '700',
              color: 'var(--text-secondary)',
              textTransform: 'uppercase',
              letterSpacing: '0.06em',
              margin: 0,
            }}>
              📍 {city}
            </h3>
            <span style={{ fontSize: '12px', color: 'var(--text-muted)' }}>
              {cityBuildings.length} {t('dashboard.stat.buildings').toLowerCase()}
            </span>
          </div>
          <div className="grid grid-3">
            {cityBuildings.map(building => (
              <BuildingCard key={building.buildingInfo?.shortName} building={building} />
            ))}
          </div>
        </section>
      ))}

      {visibleBuildings.length === 0 && realRoomIds && realRoomIds.size === 0 && (
        <div className="empty-state">
          <div className="empty-state-icon">📡</div>
          <p style={{ fontWeight: 600 }}>{t('dashboard.empty.noSensorData')}</p>
          <p style={{ fontSize: 13, marginTop: 6, color: 'var(--text-muted)' }}>
            {t('dashboard.empty.sensorBody')}
          </p>
        </div>
      )}

      {visibleBuildings.length === 0 && (!realRoomIds || realRoomIds.size > 0) && (
        <div className="empty-state">
          <div className="empty-state-icon">🏢</div>
          <p>{t('dashboard.empty.noBuildings')}</p>
        </div>
      )}

      {favoriteRooms.length > 0 && (
        <div style={{ marginBottom: '40px', marginTop: '32px' }}>
          <h2 style={{ fontSize: '18px', fontWeight: '700', marginBottom: '20px' }}>
            ❤️ Favourite Rooms
          </h2>
          <div className="grid grid-3">
            {favoriteRooms.map(({ room, buildingName }) => (
              <RoomCard key={room.name} room={room} buildingName={buildingName} isFavorite />
            ))}
          </div>
        </div>
      )}
    </div>
  )
}

const CITY_ORDER = ['Winterthur', 'Wädenswil', 'Zürich']

function groupBuildingsByCity(buildings) {
  const byCity = new Map()
  for (const b of buildings) {
    const city = b.buildingInfo?.city || 'Other'
    if (!byCity.has(city)) byCity.set(city, [])
    byCity.get(city).push(b)
  }
  for (const list of byCity.values()) {
    list.sort((a, b) =>
      (a.buildingInfo?.shortName || '').localeCompare(b.buildingInfo?.shortName || '')
    )
  }
  return [...byCity.entries()]
    .sort(([a], [b]) => {
      const ia = CITY_ORDER.indexOf(a)
      const ib = CITY_ORDER.indexOf(b)
      if (ia === -1 && ib === -1) return a.localeCompare(b)
      if (ia === -1) return 1
      if (ib === -1) return -1
      return ia - ib
    })
    .map(([city, buildingsForCity]) => ({ city, buildings: buildingsForCity }))
}

function calculateStats(buildings) {
  let totalRooms = 0
  let freeRooms = 0
  let occupiedRooms = 0

  buildings.forEach(building => {
    const rooms = building.rooms || []
    totalRooms += rooms.length
    rooms.forEach(room => {
      const status = room.status?.toLowerCase()
      if (status === 'free') freeRooms++
      if (status === 'occupied' || status === 'full') occupiedRooms++
    })
  })

  return { totalBuildings: buildings.length, totalRooms, freeRooms, occupiedRooms }
}

export default Dashboard
