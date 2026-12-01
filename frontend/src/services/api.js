const API_BASE = '/api/v1'

const DEFAULT_PAGE_SIZE = 1000
export const DATA_REFRESH_INTERVAL_MS = 30_000
export const MAX_DATA_AGE_MS = 5 * 60 * 1000

// ── Auth ──────────────────────────────────────────────────────────────────
function storeSession(data) {
    localStorage.setItem('token', data.token)
    localStorage.setItem('role',  data.role)
    localStorage.setItem('username', data.username)
    localStorage.setItem('loginTime', Date.now().toString())
    if (data.role === 'GUEST') {
        localStorage.setItem('fakeMode', 'true')
    } else {
        localStorage.removeItem('fakeMode')
    }
    clearBuildingsCache()
    window.dispatchEvent(new Event('occupi-auth-change'))
}

export async function login(username, password) {
    const res = await fetch(`${API_BASE}/auth/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username, password })
    })
    if (!res.ok) {
        const data = await res.json().catch(() => ({}))
        throw new Error(data.error || 'Invalid credentials')
    }
    const data = await res.json()
    storeSession(data)
    return data
}

export async function loginAsGuest() {
    const res = await fetch(`${API_BASE}/auth/guest`, { method: 'POST' })
    if (!res.ok) throw new Error('Guest login unavailable')
    const data = await res.json()
    storeSession(data)
    return data
}

export async function register(email, password) {
    const res = await fetch(`${API_BASE}/auth/register`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username: email, password })
    })
    const data = await res.json()
    if (!res.ok) throw new Error(data.error || 'Registration failed')
    return data
}

const SESSION_DURATION_MS = 24 * 60 * 60 * 1000 // 24 hours

export function logout() {
    localStorage.removeItem('token')
    localStorage.removeItem('role')
    localStorage.removeItem('username')
    localStorage.removeItem('loginTime')
    localStorage.removeItem('fakeMode')
    localStorage.removeItem('favorites')
    clearBuildingsCache()
    window.dispatchEvent(new Event('occupi-auth-change'))
}

export function getToken()    { return localStorage.getItem('token') }
export function getRole()     { return localStorage.getItem('role') }
export function getUsername() { return localStorage.getItem('username') }
export function isLoggedIn()  {
    if (!getToken()) return false
    const loginTime = Number(localStorage.getItem('loginTime'))
    if (!loginTime || Date.now() - loginTime > SESSION_DURATION_MS) {
        logout()
        return false
    }
    return true
}
export function isAdmin() { return getRole() === 'ADMIN' || getRole() === 'SUPER_ADMIN' }
export function isSuperAdmin() { return getRole() === 'SUPER_ADMIN' }
export function isGuest() { return getRole() === 'GUEST' }

// ── Fake Data Mode ─────────────────────────────────────────────────────────
export function isFakeMode() {
    return isGuest() || localStorage.getItem('fakeMode') === 'true'
}

export function setFakeMode(val) {
    if (isGuest()) return // guests are always in fake mode
    localStorage.setItem('fakeMode', val ? 'true' : 'false')
}

function hashInt(str) {
    let h = 5381
    for (let i = 0; i < str.length; i++) {
        h = (Math.imul(h, 33) ^ str.charCodeAt(i)) >>> 0
    }
    return h
}

function fakeOccupancy(roomName, seats) {
    if (!seats || seats <= 0) return 0
    const hourSlot = Math.floor(Date.now() / (1000 * 60 * 60))
    const h = hashInt(roomName + String(hourSlot))
    return h % (seats + 1)
}

function fakeRoomStatus(occupancy, seats, room) {
    if (room.currentEvents?.length > 0) return 'EVENT'
    if (seats > 0 && occupancy >= seats) return 'FULL'
    if (occupancy > 0) return 'OCCUPIED'
    return 'FREE'
}

export function applyFakeDataToRoom(room) {
    const occ = fakeOccupancy(room.name ?? '', room.seats ?? 0)
    return { ...room, occupancy: occ, status: fakeRoomStatus(occ, room.seats ?? 0, room) }
}

export function applyFakeData(buildings) {
    return buildings.map(b => ({
        ...b,
        rooms: (b.rooms || []).map(applyFakeDataToRoom)
    }))
}

async function authorizedFetch(path, options = {}) {
  const token = getToken()
  const headers = {
    ...(options.headers || {}),
    ...(token ? { Authorization: `Bearer ${token}` } : {})
  }

  let response
  try {
    response = await fetch(`${API_BASE}${path}`, {
      ...options,
      headers
    })
  } catch {
    throw new Error('Unable to reach server')
  }

  if (response.status === 401) {
    logout()
    window.location.href = '/login'
    throw new Error('Unauthorized')
  }

  return response
}

async function fetchJson(path, options = {}, errorMessage = 'Failed to fetch data') {
  const response = await authorizedFetch(path, options)
  if (!response.ok) {
    throw new Error(errorMessage)
  }
  return response.json()
}

function adminActionError(response, fallback) {
  if (response.status === 400) return 'Invalid request'
  if (response.status === 403) return 'You are not allowed to perform this action'
  if (response.status === 404) return 'User not found'
  return fallback
}

function parseBuildingInfoKey(rawKey) {
  const info = {
    shortName: 'UNKNOWN',
    fullName: rawKey,
    street: '',
    postcode: '',
    city: 'Unknown',
    department: ''
  }

  const matches = [...rawKey.matchAll(/(\w+)=([^,\]]+)/g)]
  matches.forEach(([, key, value]) => {
    if (key in info) {
      info[key] = value.trim()
    }
  })

  return info
}

function convertSearchResultMap(searchResultMap = {}) {
  return Object.entries(searchResultMap).map(([buildingInfoKey, rooms]) => ({
    buildingInfo: parseBuildingInfoKey(buildingInfoKey),
    rooms: Array.isArray(rooms) ? rooms : []
  }))
}

function buildRoomsQuery(page = 0, size = DEFAULT_PAGE_SIZE, filters = {}) {
  const queryParams = new URLSearchParams({
    page: String(page),
    size: String(size)
  })

  const appendIfPresent = (key, value) => {
    if (value !== undefined && value !== null && value !== '') {
      queryParams.append(key, String(value))
    }
  }

  appendIfPresent('query', filters.query)
  appendIfPresent('city', filters.city)
  appendIfPresent('building', filters.building)
  appendIfPresent('roomType', filters.roomType)
  appendIfPresent('floor', filters.floor)
  if (Number.isFinite(filters.capacity) && filters.capacity > 0) {
    queryParams.append('capacity', String(filters.capacity))
  }
  const infrastructure = filters.infrastructure || []
  infrastructure.forEach(value => appendIfPresent('infrastructure', value))

  return queryParams.toString()
}

async function loadRoomsPage(page = 0, size = DEFAULT_PAGE_SIZE, filters = {}) {
  return fetchJson(`/rooms?${buildRoomsQuery(page, size, filters)}`, {}, 'Failed to fetch rooms')
}

function mapToSearchModel(rawResponse) {
  const results = convertSearchResultMap(rawResponse.searchResult)
  const currentPage = rawResponse.currentPage ?? 0
  const totalPages = rawResponse.totalPages ?? 0

  return {
    ...rawResponse,
    results,
    hasPrevious: currentPage > 0,
    hasNext: currentPage + 1 < totalPages
  }
}

async function loadAllKnownRooms() {
  const firstPage = await loadRoomsPage(0, DEFAULT_PAGE_SIZE)
  if ((firstPage.totalPages ?? 1) <= 1) {
    return mapToSearchModel(firstPage)
  }

  const pagePromises = []
  for (let p = 1; p < firstPage.totalPages; p++) {
    pagePromises.push(loadRoomsPage(p, DEFAULT_PAGE_SIZE))
  }

  const additionalPages = await Promise.all(pagePromises)
  const mergedResults = [firstPage, ...additionalPages]
    .flatMap(page => convertSearchResultMap(page.searchResult))

  return {
    ...firstPage,
    totalResults: mergedResults.reduce((sum, item) => sum + item.rooms.length, 0),
    results: mergedResults,
    hasPrevious: false,
    hasNext: false
  }
}

const BUILDINGS_CACHE_TTL_MS = 30_000
let buildingsCache = null
let buildingsCacheTime = 0
let buildingsCachePromise = null

function clearBuildingsCache() {
  buildingsCache = null
  buildingsCacheTime = 0
  buildingsCachePromise = null
}

/**
 * Fetch all buildings. Caches the raw response for BUILDINGS_CACHE_TTL_MS so
 * navigation between Dashboard/Building/Room/Search reuses one network call.
 * Pass { force: true } from auto-refresh paths to bypass the cache.
 */
export async function fetchBuildings({ force = false } = {}) {
  const now = Date.now()
  const cacheFresh = buildingsCache && (now - buildingsCacheTime) < BUILDINGS_CACHE_TTL_MS

  if (!force && cacheFresh) {
    return isFakeMode() ? applyFakeData(buildingsCache) : buildingsCache
  }

  if (buildingsCachePromise) {
    return buildingsCachePromise
  }

  buildingsCachePromise = loadAllKnownRooms()
    .then(roomData => {
      buildingsCache = roomData.results
      buildingsCacheTime = Date.now()
      return isFakeMode() ? applyFakeData(buildingsCache) : buildingsCache
    })
    .finally(() => {
      buildingsCachePromise = null
    })

  return buildingsCachePromise
}

/**
 * Fetch a single building by name.
 */
export async function fetchBuildingByName(name) {
  const buildings = await fetchBuildings()
  const found = buildings.find(b => b.buildingInfo.fullName === name)
  if (!found) throw new Error('Building not found')
  return found
}

/**
 * Fetch all building names.
 */
export async function fetchBuildingNames() {
  const buildings = await fetchBuildings()
  return buildings.map(b => b.buildingInfo.fullName)
}

/**
 * Fetch all locations (cities).
 */
export async function fetchLocations() {
  const buildings = await fetchBuildings()
  return [...new Set(buildings.map(b => b.buildingInfo.city))]
}

/**
 * Fetch rooms in a building.
 */
export async function fetchRoomsInBuilding(buildingName) {
  const building = await fetchBuildingByName(buildingName)
  return building.rooms
}

/**
 * Fetch a specific room.
 */
export async function fetchRoom(buildingName, roomName) {
  const rooms = await fetchRoomsInBuilding(buildingName)
  const found = rooms.find(r => r.name === roomName)
  if (!found) throw new Error('Room not found')
  return isFakeMode() ? applyFakeDataToRoom(found) : found
}

/**
 * Fetch occupancy prediction for a specific room.
 *
 * @param {string} buildingName - building full name
 * @param {string} roomName     - room name
 * @param {('hourly'|'daily')=} range - optional aggregation range; when omitted the legacy 3-slot response is returned
 */
export async function fetchRoomPrediction(buildingName, roomName, range) {
  const token = getToken()
  const search = range ? `?range=${encodeURIComponent(range)}` : ''
  const response = await fetch(
    `${API_BASE}/buildings/${encodeURIComponent(buildingName)}/rooms/${encodeURIComponent(roomName)}/prediction${search}`,
    {
      headers: token ? { Authorization: `Bearer ${token}` } : {}
    }
  )

  if (response.status === 401) {
    logout()
    window.location.href = '/login'
    throw new Error('Unauthorized')
  }

  if (!response.ok) {
    throw new Error('Failed to fetch occupancy prediction')
  }

  return response.json()
}

/**
 * Search rooms through the paginated backend endpoint.
 */
export async function searchRooms(params = {}) {
  const page = Number.isInteger(params.page) ? params.page : 0
  const size = params.size || 10

  const raw = await loadRoomsPage(page, size, params)
  const mapped = mapToSearchModel(raw)
  let finalResults = isFakeMode() ? applyFakeData(mapped.results) : mapped.results

  // Guest events are stored only in localStorage (never sent to the backend),
  // so we augment the backend results with any rooms whose fake events match the query.
  if (isGuest() && params.query) {
    finalResults = await augmentWithFakeEventMatches(finalResults, params.query)
  }

  return {
    ...mapped,
    results: finalResults
  }
}

/**
 * Augments a search result list (fake mode only) with rooms whose localStorage-stored
 * events contain the query in their title, description, or tags.
 * Rooms already present in {@code currentResults} are not duplicated.
 *
 * @param {Array} currentResults - existing `[{buildingInfo, rooms}]` array
 * @param {string} query - search query
 * @returns {Promise<Array>} augmented results
 */
async function augmentWithFakeEventMatches(currentResults, query) {
  const q = query.toLowerCase()
  try {
    const fakeStore = JSON.parse(localStorage.getItem(FAKE_EVENTS_KEY) ?? '{}')
    const matchingRoomNames = new Set(
      Object.entries(fakeStore)
        .filter(([, events]) => events.some(e =>
          (e.title ?? '').toLowerCase().includes(q) ||
          (e.description ?? '').toLowerCase().includes(q) ||
          (e.tags ?? []).some(t => t.toLowerCase().includes(q))
        ))
        .map(([roomName]) => roomName)
    )
    if (matchingRoomNames.size === 0) return currentResults

    const alreadyFound = new Set(
      currentResults.flatMap(b => (b.rooms || []).map(r => r.name))
    )
    const newNames = [...matchingRoomNames].filter(n => !alreadyFound.has(n))
    if (newNames.length === 0) return currentResults

    // Fetch all buildings (cached) and pick out the extra rooms
    const allBuildings = await fetchBuildings()
    const extra = []
    for (const building of allBuildings) {
      const matched = (building.rooms || []).filter(r => newNames.includes(r.name))
      if (matched.length > 0) {
        extra.push({ ...building, rooms: matched.map(applyFakeDataToRoom) })
      }
    }
    return [...currentResults, ...extra]
  } catch {
    return currentResults
  }
}

/**
 * Fetch room types from loaded room data.
 */
export async function fetchRoomTypes() {
  const buildings = await fetchBuildings()
  const types = new Set()
  buildings.forEach(b => b.rooms.forEach(r => r.roomType && types.add(r.roomType)))
  return [...types].reduce((acc, type) => {
    acc[type] = type.replace(/_/g, ' ')
    return acc
  }, {})
}

/**
 * Fetch infrastructure types from loaded room data.
 */
export async function fetchInfrastructureTypes() {
  const buildings = await fetchBuildings()
  const infra = new Set()
  buildings.forEach(b => b.rooms.forEach(r => {
    const values = r.equipment?.roomInfrastructure || []
    values.forEach(value => infra.add(value))
  }))

  return [...infra].reduce((acc, type) => {
    acc[type] = type.replace(/_/g, ' ')
    return acc
  }, {})
}

// ── Fake event store (localStorage-backed so events survive page reload) ────
const FAKE_EVENTS_KEY = 'occupi_fake_events'

function getFakeEvents(roomName) {
    try {
        const data = JSON.parse(localStorage.getItem(FAKE_EVENTS_KEY) ?? '{}')
        return data[roomName] ?? []
    } catch {
        return []
    }
}

function addFakeEvent(roomName, event) {
    try {
        const data = JSON.parse(localStorage.getItem(FAKE_EVENTS_KEY) ?? '{}')
        data[roomName] = [...(data[roomName] ?? []), event]
        localStorage.setItem(FAKE_EVENTS_KEY, JSON.stringify(data))
    } catch { /* ignore storage errors */ }
    return event
}

/**
 * Fetch all events for a specific room.
 * Guests use the local fake event store. Authenticated users always use the
 * backend so user permissions cannot be bypassed through fake mode.
 *
 * @param {string} buildingName - The full name of the building (unused in URL, kept for API symmetry).
 * @param {string} roomName - The name of the room.
 */
export async function fetchRoomEvents(buildingName, roomName) {
  if (isGuest()) return getFakeEvents(roomName)
  return fetchJson(`/rooms/${encodeURIComponent(roomName)}/events`, {}, 'Failed to fetch room events')
}

/**
 * Returns the most-used event tags across all rooms, ordered by frequency.
 * Guests aggregate tags from the localStorage-backed fake event store.
 *
 * @param {number} [limit=5] - Maximum number of tags to return.
 * @returns {Promise<Array<{tag: string, count: number}>>}
 */
export async function fetchTopEventTags(limit = 5) {
  if (isGuest()) {
    try {
      const store = JSON.parse(localStorage.getItem('occupi_fake_events') ?? '{}')
      const freq = {}
      Object.values(store).forEach(events =>
        events.forEach(e => (e.tags ?? []).forEach(tag => {
          freq[tag] = (freq[tag] ?? 0) + 1
        }))
      )
      return Object.entries(freq)
        .sort((a, b) => b[1] - a[1])
        .slice(0, limit)
        .map(([tag, count]) => ({ tag, count }))
    } catch {
      return []
    }
  }
  return fetchJson(`/events/tags?limit=${limit}`, {}, 'Failed to fetch top event tags')
}

/**
 * Create a new event for a specific room.
 * Guests store events in the local fake event store. Authenticated users always
 * call the backend, where DENY_CREATE_EVENTS is enforced.
 *
 * @param {string} roomName - The name of the room.
 * @param {{ title, description, startDate, endDate, tags }} event - Event payload.
 */
export async function createRoomEvent(roomName, event) {
  if (isGuest()) return addFakeEvent(roomName, event)
  const response = await authorizedFetch(`/rooms/${encodeURIComponent(roomName)}/events`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(event),
  })
  if (!response.ok) {
    if (response.status === 403) {
      throw new Error('You do not have permission to create events')
    }
    const text = await response.text().catch(() => '')
    throw new Error(text || 'Failed to create event')
  }
  return response.json()
}

export async function deleteRoomEvent(roomName, eventId) {
  const response = await authorizedFetch(`/admin/rooms/${encodeURIComponent(roomName)}/events/${encodeURIComponent(eventId)}`, {
    method: 'DELETE'
  })
  if (!response.ok) {
    if (response.status === 404) throw new Error('Event not found')
    throw new Error(adminActionError(response, 'Failed to delete event'))
  }
}

export async function fetchDataRefreshStatus() {
  return fetchJson('/data-refresh-status', {}, 'Failed to fetch data status')
}

/**
 * Submits user feedback by posting subject and message to the feedback endpoint.
 *
 * @param {string} subject - The feedback subject line.
 * @param {string} message - The feedback body text.
 */
export async function sendFeedback(subject, message) {
  const response = await authorizedFetch('/feedback', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ subject, message })
  })
  if (!response.ok) throw new Error('Failed to send feedback')
}

/**
 * Fetch the occupancy history for a specific room.
 *
 * @param {string} buildingName - The full name of the building.
 * @param {string} roomName - The name of the room.
 */
export async function fetchRoomHistory(buildingName, roomName) {
  return fetchJson(`/rooms/${encodeURIComponent(roomName)}/history`, {}, 'Failed to fetch room history')
}

/**
 * Fetch daily-aggregated occupancy history for the last N days (default 7, max 31 server-side).
 *
 * @param {string} roomName - The name of the room.
 * @param {number} [days=7] - How many days of history to request.
 * @returns {Promise<Array<{date: string, averageOccupancy: number, peakOccupancy: number, sampleCount: number}>>}
 */
export async function fetchRoomHistoryDaily(roomName, days = 7) {
  return fetchJson(
    `/rooms/${encodeURIComponent(roomName)}/history/daily?days=${days}`,
    {},
    'Failed to fetch daily room history'
  )
}

/**
 * Fetch hourly-aggregated occupancy history for a specific date (24 buckets, hour 0..23).
 *
 * @param {string} roomName - The name of the room.
 * @param {string} isoDate  - The day to look up in `YYYY-MM-DD` form.
 * @returns {Promise<Array<{hour: number, averageOccupancy: number, peakOccupancy: number, sampleCount: number}>>}
 */
export async function fetchRoomHistoryHourly(roomName, isoDate) {
  return fetchJson(
    `/rooms/${encodeURIComponent(roomName)}/history/hourly?date=${encodeURIComponent(isoDate)}`,
    {},
    'Failed to fetch hourly room history'
  )
}

/**
 * Fetch the reservations for a specific room.
 *
 * @param {string} buildingName - The full name of the building.
 * @param {string} roomName - The name of the room.
 */
export async function fetchRoomReservations(buildingName, roomName) {
  return fetchJson(`/rooms/${encodeURIComponent(roomName)}/reservations`, {}, 'Failed to fetch reservations')
}

/**
 * Returns room IDs that have at least one real (non-seeded) sensor reading.
 * Empty array means no real sensor data has been received yet.
 */
export async function fetchRealSensorRoomIds() {
  return fetchJson('/rooms/real-sensor-room-ids', {}, 'Failed to fetch real sensor room IDs')
}

export async function fetchUsers() {
  return fetchJson('/admin/users', {}, 'Failed to fetch users')
}

export async function changeUserRole(userId, role) {
  const response = await authorizedFetch(`/admin/users/${encodeURIComponent(userId)}/role`, {
    method: 'PATCH',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ role })
  })
  if (!response.ok) {
    throw new Error(adminActionError(response, 'Failed to update role'))
  }
}

export async function changeUserEnabled(userId, enabled) {
  const response = await authorizedFetch(`/admin/users/${encodeURIComponent(userId)}/enabled`, {
    method: 'PATCH',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ enabled })
  })
  if (!response.ok) {
    throw new Error(adminActionError(response, 'Failed to update access'))
  }
}

export async function changeUserPermission(userId, permission, denied) {
  const response = await authorizedFetch(`/admin/users/${encodeURIComponent(userId)}/permissions`, {
    method: 'PATCH',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ permission, denied })
  })
  if (!response.ok) {
    throw new Error(adminActionError(response, 'Failed to update permissions'))
  }
}

// ── System Status / Maintenance ──────────────────────────────────────────
/**
 * Fetches the current system status including maintenance information.
 * This endpoint is publicly accessible.
 */
export async function fetchSystemStatus() {
    const response = await fetch('/api/v1/system-status')
    if (!response.ok) {
        throw new Error('Failed to fetch system status')
    }
    return response.json()
}

/**
 * Updates the system status (maintenance mode, message, severity).
 * Requires ADMIN or SUPER_ADMIN role.
 */
export async function updateSystemStatus(statusData) {
    const response = await authorizedFetch('/admin/system-status', {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(statusData)
    })
    if (!response.ok) {
        throw new Error(adminActionError(response, 'Failed to update system status'))
    }
    return response.json()
}

/**
 * Fetches all (non-expired) scheduled maintenance windows.
 * Requires ADMIN role.
 */
export async function fetchScheduledMaintenances() {
    const response = await authorizedFetch('/admin/system-status/scheduled')
    if (!response.ok) {
        throw new Error('Failed to fetch scheduled maintenances')
    }
    return response.json()
}

/**
 * Creates a new scheduled maintenance window.
 * @param {{ message, severity, startTime, endTime }} data - startTime/endTime as ISO-8601 strings
 */
export async function createScheduledMaintenance(data) {
    const response = await authorizedFetch('/admin/system-status/scheduled', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(data)
    })
    if (!response.ok) {
        throw new Error('Failed to create scheduled maintenance')
    }
    return response.json()
}

/**
 * Deletes a scheduled maintenance window by ID.
 */
export async function deleteScheduledMaintenance(id) {
    const response = await authorizedFetch(`/admin/system-status/scheduled/${encodeURIComponent(id)}`, {
        method: 'DELETE'
    })
    if (!response.ok && response.status !== 404) {
        throw new Error('Failed to delete scheduled maintenance')
    }
}

// ── Favourites ─────────────────────────────────────────────────────────────
// Guests have no persistent account, so favourites are kept in localStorage
// and are cleared automatically on logout. Authenticated users (USER/ADMIN)
// use the backend so favourites survive across devices and sessions.

function getLocalFavorites() {
    try { return JSON.parse(localStorage.getItem('favorites') || '[]') } catch { return [] }
}
function setLocalFavorites(list) {
    localStorage.setItem('favorites', JSON.stringify(list))
}

export async function fetchFavorites() {
    if (isGuest()) return getLocalFavorites()
    return fetchJson('/favorites', {}, 'Failed to fetch favourites')
}

export async function addFavorite(roomName) {
    if (isGuest()) {
        const list = getLocalFavorites()
        if (!list.includes(roomName)) setLocalFavorites([...list, roomName])
        return
    }
    await fetchJson(`/favorites/${encodeURIComponent(roomName)}`, { method: 'POST' }, 'Failed to add favourite')
}

export async function removeFavorite(roomName) {
    if (isGuest()) {
        setLocalFavorites(getLocalFavorites().filter(r => r !== roomName))
        return
    }
    const response = await authorizedFetch(`/favorites/${encodeURIComponent(roomName)}`, { method: 'DELETE' })
    if (!response.ok) throw new Error('Failed to remove favourite')
}

export async function fetchRoomComments(roomName) {
  if (isFakeMode()) return []  // oder localStorage-Fallback wie bei Events
  return fetchJson(
    `/rooms/${encodeURIComponent(roomName)}/comments`,
    {}, 'Failed to fetch comments'
  )
}

export async function createRoomComment(roomName, content) {
  const res = await authorizedFetch(
    `/rooms/${encodeURIComponent(roomName)}/comments`,
    { method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ content }) }
  )
  if (!res.ok) throw new Error((await res.text()) || 'Failed to create comment')
  return res.json()
}

export async function deleteComment(commentId) {
  const res = await authorizedFetch(`/comments/${commentId}`, { method: 'DELETE' })
  if (!res.ok) throw new Error('Failed to delete comment')
}

// ── Ratings ────────────────────────────────────────────────────────────────
// Multi-criteria room ratings (quietness, comfort, brightness, air quality,
// temperature), each 1–5. The backend aggregates them into per-criterion
// averages and an overall score. Guests/fake mode have no persistent account,
// so the summary is empty and rating is disabled in the UI.

const EMPTY_RATING_SUMMARY = {
  overall: 0,
  averages: { quietness: 0, comfort: 0, brightness: 0, airQuality: 0, temperature: 0 },
  count: 0,
  myRating: null
}

export async function fetchRoomRating(roomName) {
  if (isFakeMode()) return EMPTY_RATING_SUMMARY
  return fetchJson(
    `/rooms/${encodeURIComponent(roomName)}/ratings`,
    {}, 'Failed to fetch ratings'
  )
}

export async function submitRoomRating(roomName, scores) {
  const res = await authorizedFetch(
    `/rooms/${encodeURIComponent(roomName)}/ratings`,
    { method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(scores) }
  )
  if (!res.ok) throw new Error((await res.text()) || 'Failed to submit rating')
  return res.json()
}

export async function removeRoomRating(roomName) {
  const res = await authorizedFetch(
    `/rooms/${encodeURIComponent(roomName)}/ratings`,
    { method: 'DELETE' }
  )
  if (!res.ok) throw new Error('Failed to remove rating')
  return res.json()
}