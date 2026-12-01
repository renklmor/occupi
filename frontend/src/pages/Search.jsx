import { useState, useEffect } from 'react'
import { useSearchParams } from 'react-router-dom'
import {
  DATA_REFRESH_INTERVAL_MS,
  fetchBuildingNames,
  fetchFavorites,
  fetchInfrastructureTypes,
  fetchLocations,
  fetchRoomTypes,
  searchRooms
} from '../services/api'
import { useFakeData } from '../App'
import RoomCard from '../components/RoomCard'
import useAutoRefresh from '../hooks/useAutoRefresh'
import { useT } from '../translations'

const DEFAULT_SEARCH = {
  query: '',
  city: '',
  building: '',
  roomType: '',
  capacity: '',
  floor: '',
  infrastructure: [],
  page: 0
}
const AUTO_SEARCH_DELAY_MS = 300

function Search() {
  const { fakeMode, realRoomIds } = useFakeData()
  const [searchParams] = useSearchParams()
  const [results, setResults] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState(null)
  const { t } = useT()

  // Filter options
  const [locations, setLocations] = useState([])
  const [buildingNames, setBuildingNames] = useState([])
  const [roomTypes, setRoomTypes] = useState({})
  const [infrastructureTypes, setInfrastructureTypes] = useState({})
  const [availableFloors, setAvailableFloors] = useState([])

  // Filter values
  const [query, setQuery] = useState(() => searchParams.get('q') ?? '')
  const [city, setCity] = useState('')
  const [building, setBuilding] = useState('')
  const [roomType, setRoomType] = useState('')
  const [capacity, setCapacity] = useState('')
  const [floor, setFloor] = useState('')
  const [selectedInfrastructure, setSelectedInfrastructure] = useState([])
  const [page, setPage] = useState(0)
  const [activeSearch, setActiveSearch] = useState(DEFAULT_SEARCH)
  const [favorites, setFavorites] = useState([])
  const pageSize = 10

  useEffect(() => {
    void loadFilterOptions()
    fetchFavorites().then(setFavorites).catch(() => setFavorites([]))
  }, [fakeMode])

  // Sync ?q= URL param into query state when navigating to this page from elsewhere
  // (e.g. clicking a tag on the Dashboard while Search is already mounted)
  useEffect(() => {
    const qParam = searchParams.get('q') ?? ''
    if (qParam !== query) {
      setQuery(qParam)
    }
  }, [searchParams])

  // Update available floors when filters change (but not floor itself)
  useEffect(() => {
    const loadFloors = async () => {
      const floors = await getAvailableFloors()
      setAvailableFloors(floors)
      // If currently selected floor is no longer available, clear it
      if (floor && !floors.includes(floor)) {
        setFloor('')
      }
    }
    void loadFloors()
  }, [query, city, building, roomType, capacity, selectedInfrastructure, fakeMode])

  useEffect(() => {
    const searchState = {
      query,
      city,
      building,
      roomType,
      capacity,
      floor,
      infrastructure: [...selectedInfrastructure]
    }
    const timeoutId = window.setTimeout(() => {
      void performSearch(0, searchState)
    }, AUTO_SEARCH_DELAY_MS)

    return () => window.clearTimeout(timeoutId)
  }, [query, city, building, roomType, capacity, floor, selectedInfrastructure, fakeMode])

  useAutoRefresh(
    () => performSearch(activeSearch.page ?? 0, activeSearch, { silent: true }),
    [
      activeSearch.page,
      activeSearch.query,
      activeSearch.city,
      activeSearch.building,
      activeSearch.roomType,
      activeSearch.capacity,
      activeSearch.floor,
      activeSearch.infrastructure.join('|')
    ],
    DATA_REFRESH_INTERVAL_MS
  )
  
  async function loadFilterOptions() {
    try {
      const [locs, buildings, types, infra] = await Promise.all([
        fetchLocations(),
        fetchBuildingNames(),
        fetchRoomTypes(),
        fetchInfrastructureTypes()
      ])
      setLocations(Array.from(locs))
      setBuildingNames(Array.from(buildings))
      setRoomTypes(types)
      setInfrastructureTypes(infra)
    } catch (err) {
      console.error('Failed to load filter options:', err)
    }
  }
  
  async function performSearch(newPage = 0, searchState = activeSearch, options = {}) {
    const { silent = false } = options
    const hasResults = results !== null

    try {
      if (!silent || !hasResults) {
        setLoading(true)
        setError(null)
      }
      
      const params = {
        query: searchState.query || undefined,
        city: searchState.city || undefined,
        building: searchState.building || undefined,
        roomType: searchState.roomType || undefined,
        floor: searchState.floor || undefined,
        capacity: searchState.capacity ? parseInt(searchState.capacity, 10) : undefined,
        infrastructure: searchState.infrastructure.length > 0 ? searchState.infrastructure : undefined,
        page: newPage,
        size: pageSize
      }
      
      const data = await searchRooms(params)
      const resolvedPage = data.currentPage ?? newPage
      setResults(data)
      setPage(resolvedPage)
      setActiveSearch({
        ...searchState,
        page: resolvedPage
      })
      setError(null)
    } catch (err) {
      if (!silent || !hasResults) {
        setError(err.message)
      }
    } finally {
      if (!silent || !hasResults) {
        setLoading(false)
      }
    }
  }
  
  function handleSearch(e) {
    e.preventDefault()
    void performSearch(0, {
      query,
      city,
      building,
      roomType,
      capacity,
      floor,
      infrastructure: [...selectedInfrastructure]
    })
  }
  
  function toggleInfrastructure(infra) {
    setSelectedInfrastructure(prev => 
      prev.includes(infra) 
        ? prev.filter(i => i !== infra)
        : [...prev, infra]
    )
  }
  
  function clearFilters() {
    setQuery('')
    setCity('')
    setBuilding('')
    setRoomType('')
    setCapacity('')
    setFloor('')
    setSelectedInfrastructure([])
    setPage(0)
  }
  
  /**
   * Calculate available floors based on current filters.
   * Fetches all rooms matching current filters and extracts unique floors.
   */
  async function getAvailableFloors() {
    try {
      // Build search parameters without the floor filter to get all matching rooms
      const params = {
        query: query || undefined,
        city: city || undefined,
        building: building || undefined,
        roomType: roomType || undefined,
        capacity: capacity ? parseInt(capacity, 10) : undefined,
        infrastructure: selectedInfrastructure.length > 0 ? selectedInfrastructure : undefined
        // Note: NOT including floor parameter here
      }

      // Load all pages to get all available rooms
      const firstPage = await searchRooms({ ...params, page: 0, size: 1000 })

      // Extract unique floors from results
      const floorsSet = new Set()
      firstPage.results?.forEach(buildingResult => {
        buildingResult.rooms?.forEach(room => {
          if (room.floor !== null && room.floor !== undefined) {
            floorsSet.add(String(room.floor))
          }
        })
      })

      // Sort floors naturally (handle both numeric and alphanumeric)
      return Array.from(floorsSet).sort((a, b) => {
        const aNum = parseInt(a, 10)
        const bNum = parseInt(b, 10)
        if (!isNaN(aNum) && !isNaN(bNum)) {
          return aNum - bNum
        }
        return a.localeCompare(b)
      })
    } catch (err) {
      console.error('Failed to load available floors:', err)
      return []
    }
  }

  // Convert search results to flat list of rooms with building info, optionally filtered to real data
  const roomResults = results?.results
    ? results.results.flatMap(buildingResult => {
        const buildingInfo = buildingResult.buildingInfo
        return buildingResult.rooms.map(room => ({
          room,
          buildingName: buildingInfo?.fullName || t('search.unknownBuilding')
        }))
      }).filter(item => !realRoomIds || realRoomIds.has(item.room.name))
    : []
  
  return (
    <div>
      <header className="page-header">
        <h1 className="page-title">{t('search.title')}</h1>
        <p className="page-subtitle">{t('search.subtitle')}</p>
      </header>
      
      <form onSubmit={handleSearch}>
        <div className="search-bar">
          <span className="search-icon">🔍</span>
          <input
            type="text"
            className="search-input"
            placeholder={t('search.placeholder')}
            value={query}
            onChange={e => setQuery(e.target.value)}
          />
        </div>
        
        <div className="filters-panel">
          <div className="filters-grid">
            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label">{t('search.city')}</label>
              <select className="select" value={city} onChange={e => setCity(e.target.value)}>
                <option value="">{t('search.allCities')}</option>
                {locations.map(loc => (
                  <option key={loc} value={loc}>{loc}</option>
                ))}
              </select>
            </div>
            
            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label">{t('search.building')}</label>
              <select className="select" value={building} onChange={e => setBuilding(e.target.value)}>
                <option value="">{t('search.allBuildings')}</option>
                {buildingNames.map(name => (
                  <option key={name} value={name}>{name}</option>
                ))}
              </select>
            </div>
            
            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label">{t('search.roomType')}</label>
              <select className="select" value={roomType} onChange={e => setRoomType(e.target.value)}>
                <option value="">{t('search.allTypes')}</option>
                {Object.entries(roomTypes).map(([key, displayName]) => (
                  <option key={key} value={key}>{displayName}</option>
                ))}
              </select>
            </div>
            
            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label">{t('search.minCapacity')}</label>
              <input
                type="number"
                className="input"
                placeholder="0"
                min="0"
                value={capacity}
                onChange={e => setCapacity(e.target.value)}
              />
            </div>

            <div className="form-group" style={{ marginBottom: 0 }}>
              <label className="form-label">{t('search.floor')}</label>
              <select className="select" value={floor} onChange={e => setFloor(e.target.value)}>
                <option value="">{t('search.allFloors')}</option>
                {availableFloors.map(f => (
                  <option key={f} value={f}>{f}</option>
                ))}
              </select>
            </div>
          </div>

          <div style={{ marginTop: '20px' }}>
            <label className="form-label">{t('search.equipment')}</label>
            <div className="checkbox-group">
              {Object.entries(infrastructureTypes).map(([key, displayName]) => (
                <label key={key} className="checkbox-item">
                  <input
                    type="checkbox"
                    checked={selectedInfrastructure.includes(key)}
                    onChange={() => toggleInfrastructure(key)}
                  />
                  <span>{t('infra.' + key)}</span>
                </label>
              ))}
            </div>
          </div>
          
          <div style={{ display: 'flex', gap: '12px', marginTop: '24px', alignItems: 'center', flexWrap: 'wrap' }}>
            <button type="button" className="btn btn-secondary" onClick={clearFilters}>
              {t('search.clearFilters')}
            </button>
            <span style={{ fontSize: 12, color: 'var(--text-muted)' }}>
              {t('search.filtersAutoApply')}
            </span>
          </div>
        </div>
      </form>
      
      {loading && (
        <div className="loading">
          <div className="spinner"></div>
        </div>
      )}
      
      {error && (
        <div className="empty-state">
          <div className="empty-state-icon">⚠️</div>
          <p>{t('common.error')}: {error}</p>
        </div>
      )}
      
      {!loading && results && (
        <>
          <div style={{ marginBottom: '20px', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <p style={{ color: 'var(--text-muted)' }}>
              {t('common.found')} <strong style={{ color: 'var(--text-primary)' }}>{results.totalResults}</strong> {t('search.foundRooms').toLowerCase()}
            </p>
          </div>
          
          {roomResults.length === 0 ? (
            <div className="empty-state">
              <div className="empty-state-icon">🔍</div>
              {t('search.noMatch')}
              <button className="btn btn-secondary" onClick={clearFilters} style={{ marginTop: '16px' }}>
                {t('search.clearFilters')}
              </button>
            </div>
          ) : (
            <>
              <div className="grid grid-3">
                {roomResults.map(item => (
                  <RoomCard key={item.room.name} room={item.room} buildingName={item.buildingName} isFavorite={favorites.includes(item.room.name)} />
                ))}
              </div>
              
              {results.totalPages > 1 && (
                <div className="pagination">
                  <button
                    className="pagination-btn"
                    disabled={!results.hasPrevious}
                    onClick={() => void performSearch(page - 1, activeSearch)}
                  >
                    ← {t('common.previous')}
                  </button>
                  <span className="pagination-info">
                    {t('common.page')} {results.displayPageNumber} {t('common.of')} {results.totalPages}
                  </span>
                  <button
                    className="pagination-btn"
                    disabled={!results.hasNext}
                    onClick={() => void performSearch(page + 1, activeSearch)}
                  >
                    {t('common.next')} →
                  </button>
                </div>
              )}
            </>
          )}
        </>
      )}
    </div>
  )
}

export default Search
