/**
 * Real-world coordinates for known ZHAW buildings. Values come from geocoding
 * the public street address on OpenStreetMap (Nominatim); buildings whose
 * backend address is generic ("Technikumstrasse area") fall back to the
 * cluster centre of that campus and are grouped on the map.
 *
 * The authoritative campus map is still {@link zhawMapUrl} — we link out for
 * the precise floor plan.
 */

const CITY_COORDS = {
  Winterthur: { lat: 47.4978, lng: 8.7285, zoom: 15 },
  Wädenswil: { lat: 47.2210, lng: 8.6795, zoom: 15 },
  Waedenswil: { lat: 47.2210, lng: 8.6795, zoom: 15 },
  Zürich: { lat: 47.3870, lng: 8.5180, zoom: 14 },
  Zurich: { lat: 47.3870, lng: 8.5180, zoom: 14 },
}

const TECH_AREA = { lat: 47.4973, lng: 8.7293 }
const REIDBACH_AREA = { lat: 47.2192, lng: 8.6876 }
const GRUENTAL_AREA = { lat: 47.2188, lng: 8.6799 }
const SCHLOSS_AREA = { lat: 47.2230, lng: 8.6759 }

const BUILDING_COORDS = {
  // ── Zürich ─────────────────────────────────────────────────────────────
  ZL: { lat: 47.3779, lng: 8.5323 },          // Lagerstrasse 45
  ZT: { lat: 47.3908, lng: 8.5122 },          // Pfingstweidstrasse 96 (Toni-Areal)
  ZF: { lat: 47.3916, lng: 8.5151 },          // Förrlibuckstrasse 60

  // ── Winterthur — Technikum campus ──────────────────────────────────────
  TB: { lat: 47.4973, lng: 8.7293 },          // Technikumstrasse 9
  TC: { lat: 47.4973, lng: 8.7308 },          // Zeughausstrasse 77
  TN: { lat: 47.4978, lng: 8.7265 },          // Technikumstrasse 71
  TO: { ...TECH_AREA },                       // Eulachpassage
  TS: { lat: 47.4973, lng: 8.7264 },          // Lagerhausstrasse 1
  TD: { lat: 47.4989, lng: 8.7294 },          // Obere Kirchgasse 12
  TE: { lat: 47.4973, lng: 8.7293 },          // Technikumstrasse 9
  TF: { ...TECH_AREA },
  TG: { lat: 47.4984, lng: 8.7294 },          // Steinberggasse 12
  TH: { lat: 47.4973, lng: 8.7293 },          // Technikumstrasse 9
  TL: { ...TECH_AREA },
  TM: { ...TECH_AREA },
  TP: { ...TECH_AREA },
  TV: { ...TECH_AREA },
  TW: { ...TECH_AREA },
  TY: { ...TECH_AREA },
  TU: { lat: 47.4982, lng: 8.7255 },          // Technikumstrasse 81/83
  CAI: { ...TECH_AREA },
  ISC: { ...TECH_AREA },
  IMPE: { ...TECH_AREA },
  ZAV: { ...TECH_AREA },

  // ── Wädenswil — Grüental / Schloss ────────────────────────────────────
  GO: { lat: 47.2188, lng: 8.6799 },          // Grüentalstrasse 14
  GP: { ...GRUENTAL_AREA },                   // Grüental area
  GQ: { ...SCHLOSS_AREA },                    // Schloss area
  GS: { lat: 47.2230, lng: 8.6759 },          // Schloss 4
  GT: { lat: 47.2174, lng: 8.6816 },          // Grüentalstrasse 28
  GU: { lat: 47.2221, lng: 8.6776 },          // Müller-Thurgau-Strasse 27

  // ── Wädenswil — Reidbach campus ───────────────────────────────────────
  RA: { lat: 47.2192, lng: 8.6876 },          // Einsiedlerstrasse 31
  RC: { ...REIDBACH_AREA },
  RD: { ...REIDBACH_AREA },
}

export const ZHAW_OVERVIEW = { lat: 47.4055, lng: 8.6840, zoom: 10 }

export function coordsForBuilding(buildingInfo) {
  if (!buildingInfo) return null
  const short = buildingInfo.shortName?.toUpperCase()
  const byShortName = short ? BUILDING_COORDS[short] : null
  if (byShortName) return { ...byShortName, zoom: 17, source: 'building' }
  const byCity = CITY_COORDS[buildingInfo.city]
  if (byCity) return { ...byCity, source: 'city' }
  return null
}

function locationKey(lat, lng) {
  // Round to ~10m so buildings sharing an imprecise "area" address group.
  return `${lat.toFixed(4)},${lng.toFixed(4)}`
}

/**
 * Group a list of buildings by their map location. Co-located buildings (same
 * Nominatim hit, or the same campus-cluster fallback) are bundled into one
 * group so the map only shows one clickable marker per spot.
 */
export function groupByLocation(buildings = []) {
  const groups = new Map()
  for (const b of buildings) {
    const coords = coordsForBuilding(b.buildingInfo)
    if (!coords || coords.source !== 'building') continue
    const key = locationKey(coords.lat, coords.lng)
    if (!groups.has(key)) {
      groups.set(key, { lat: coords.lat, lng: coords.lng, buildings: [] })
    }
    groups.get(key).buildings.push(b)
  }
  return [...groups.values()]
}

/**
 * Deep-link to the official ZHAW campus map ({@code maps.zhaw.ch}), focused on
 * the given building short code. ZHAW myMaps accepts {@code ?building=XX}.
 */
export function zhawMapUrl(shortName) {
  if (!shortName) return 'https://maps.zhaw.ch/'
  const params = new URLSearchParams({ building: shortName.toUpperCase() })
  return `https://maps.zhaw.ch/?${params.toString()}`
}
