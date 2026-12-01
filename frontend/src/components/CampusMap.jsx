import { useEffect, useRef } from 'react'
import { useNavigate } from 'react-router-dom'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'

import { useT } from '../translations'
import {
  ZHAW_OVERVIEW,
  coordsForBuilding,
  groupByLocation,
  zhawMapUrl,
} from '../util/buildingCoordinates'

const TILE_URL = 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png'
const TILE_ATTRIBUTION = '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'

function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, ch => ({
    '&': '&amp;',
    '<': '&lt;',
    '>': '&gt;',
    '"': '&quot;',
    "'": '&#39;',
  }[ch]))
}

function buildIcon({ highlighted = false, label = '' } = {}) {
  const background = highlighted ? '#0F4F8F' : '#1E6FBF'
  const ring = highlighted ? '0 0 0 4px rgba(30, 111, 191, 0.30)' : '0 1px 3px rgba(0,0,0,0.25)'
  return L.divIcon({
    className: 'campus-map-pin',
    html: `
      <span style="
        display:inline-flex;
        align-items:center;
        justify-content:center;
        width:34px;height:34px;
        border-radius:50% 50% 50% 0;
        transform:rotate(-45deg);
        background:${background};
        color:#fff;
        font-weight:700;
        font-size:11px;
        letter-spacing:0.02em;
        border:2px solid #fff;
        box-shadow:${ring};
      ">
        <span style="transform:rotate(45deg);">${escapeHtml(label)}</span>
      </span>
    `,
    iconSize: [34, 34],
    iconAnchor: [17, 30],
    popupAnchor: [0, -28],
  })
}

function singlePopupHtml({ building, t }) {
  const info = building.buildingInfo
  const fullName = escapeHtml(info.fullName ?? info.shortName ?? '')
  const address = escapeHtml(
    [info.street, [info.postcode, info.city].filter(Boolean).join(' ')].filter(Boolean).join(', ')
  )
  const short = escapeHtml(info.shortName ?? '')
  return `
    <div class="campus-map-popup">
      <div style="font-weight:700;font-size:13px;margin-bottom:2px;">${fullName}</div>
      <div style="font-size:12px;color:#555;margin-bottom:8px;">${address}</div>
      <div style="display:flex;flex-direction:column;gap:6px;">
        <a class="popup-detail" data-building="${escapeHtml(info.fullName ?? '')}" href="#" style="font-size:12px;font-weight:600;color:#1E6FBF;text-decoration:none;">${t('map.popup.viewBuilding')} →</a>
        <a class="popup-zhaw" href="${zhawMapUrl(short)}" target="_blank" rel="noopener noreferrer" style="font-size:12px;color:#444;text-decoration:none;">${t('map.openZhaw')} ↗</a>
      </div>
    </div>
  `
}

function groupPopupHtml({ group, t }) {
  const count = group.buildings.length
  const rows = group.buildings.map(b => {
    const info = b.buildingInfo
    const full = escapeHtml(info.fullName ?? '')
    const short = escapeHtml(info.shortName ?? '')
    return `
      <li style="display:flex;align-items:center;justify-content:space-between;gap:8px;padding:4px 0;border-top:1px solid #eee;">
        <span style="font-size:12px;color:#222;">
          <strong style="margin-right:6px;">${short}</strong>${full}
        </span>
        <span style="display:flex;gap:6px;flex-shrink:0;">
          <a class="popup-detail" data-building="${escapeHtml(info.fullName ?? '')}" href="#" title="${t('map.popup.viewBuilding')}" style="font-size:12px;font-weight:600;color:#1E6FBF;text-decoration:none;">→</a>
          <a class="popup-zhaw" href="${zhawMapUrl(short)}" target="_blank" rel="noopener noreferrer" title="${t('map.openZhaw')}" style="font-size:12px;color:#444;text-decoration:none;">↗</a>
        </span>
      </li>
    `
  }).join('')
  return `
    <div class="campus-map-popup" style="max-width:280px;">
      <div style="font-weight:700;font-size:13px;margin-bottom:6px;">${t('map.popup.multiple', { count })}</div>
      <ul style="list-style:none;padding:0;margin:0;max-height:220px;overflow-y:auto;">${rows}</ul>
    </div>
  `
}

/**
 * Interactive Leaflet map of ZHAW campus locations. Buildings sharing the
 * same address are grouped under one marker.
 *
 * @param {Object[]} buildings   - list of buildings to plot (with .buildingInfo)
 * @param {string?}  focus       - optional short name to centre and highlight
 * @param {number}   height      - map height in px
 * @param {('campus'|'building')} variant
 */
function CampusMap({ buildings = [], focus = null, height = 380, variant = 'campus' }) {
  const containerRef = useRef(null)
  const mapRef = useRef(null)
  const navigate = useNavigate()
  const { t } = useT()

  useEffect(() => {
    if (!containerRef.current || mapRef.current) return

    const map = L.map(containerRef.current, {
      zoomControl: true,
      scrollWheelZoom: false,
    }).setView([ZHAW_OVERVIEW.lat, ZHAW_OVERVIEW.lng], ZHAW_OVERVIEW.zoom)

    const tileLayer = L.tileLayer(TILE_URL, { attribution: TILE_ATTRIBUTION, maxZoom: 19 }).addTo(map)
    tileLayer.getContainer()?.classList.add('campus-map-tiles--mono')
    mapRef.current = map

    return () => {
      map.remove()
      mapRef.current = null
    }
  }, [])

  useEffect(() => {
    const map = mapRef.current
    if (!map) return

    map.eachLayer(layer => {
      if (layer instanceof L.Marker) map.removeLayer(layer)
    })

    const groups = groupByLocation(buildings)
    const focusShort = focus?.toUpperCase()
    const markers = []
    let focusMarker = null

    for (const group of groups) {
      const single = group.buildings.length === 1
      const containsFocus = focusShort != null && group.buildings.some(b => b.buildingInfo?.shortName?.toUpperCase() === focusShort)
      const label = single
        ? (group.buildings[0].buildingInfo?.shortName ?? '')
        : String(group.buildings.length)

      const marker = L.marker([group.lat, group.lng], {
        icon: buildIcon({ highlighted: containsFocus, label }),
        zIndexOffset: containsFocus ? 1000 : 0,
      }).addTo(map)

      const popupContent = single
        ? singlePopupHtml({ building: group.buildings[0], t })
        : groupPopupHtml({ group, t })
      marker.bindPopup(popupContent, { closeButton: true })

      marker.on('popupopen', e => {
        const node = e.popup.getElement()
        if (!node) return
        node.querySelectorAll('.popup-detail').forEach(link => {
          link.addEventListener('click', ev => {
            ev.preventDefault()
            const name = link.getAttribute('data-building')
            if (name) navigate(`/buildings/${encodeURIComponent(name)}`)
          }, { once: true })
        })
      })

      markers.push(marker)
      if (containsFocus) focusMarker = marker
    }

    if (variant === 'building' && focusShort) {
      if (focusMarker) {
        const { lat, lng } = focusMarker.getLatLng()
        map.setView([lat, lng], 17, { animate: false })
        return
      }
      const fallback = coordsForBuilding(buildings[0]?.buildingInfo)
      if (fallback) {
        map.setView([fallback.lat, fallback.lng], fallback.zoom ?? 15, { animate: false })
        return
      }
    }

    if (markers.length > 1) {
      const group = L.featureGroup(markers)
      map.fitBounds(group.getBounds().pad(0.25), { animate: false })
    } else if (markers.length === 1) {
      const { lat, lng } = markers[0].getLatLng()
      map.setView([lat, lng], 16, { animate: false })
    } else {
      map.setView([ZHAW_OVERVIEW.lat, ZHAW_OVERVIEW.lng], ZHAW_OVERVIEW.zoom, { animate: false })
    }
  }, [buildings, focus, variant, navigate, t])

  // Re-invalidate size when the container is laid out (helps when the map is
  // first rendered inside a scrolling card).
  useEffect(() => {
    const map = mapRef.current
    if (!map) return
    const id = window.requestAnimationFrame(() => map.invalidateSize())
    return () => window.cancelAnimationFrame(id)
  })

  return (
    <div
      ref={containerRef}
      role="region"
      aria-label={variant === 'building' ? t('map.buildingTitle', { name: focus ?? '' }) : t('map.campusTitle')}
      style={{
        width: '100%',
        height,
        borderRadius: 'var(--radius-md, 8px)',
        overflow: 'hidden',
        border: '1px solid var(--border)',
        background: 'var(--bg-tertiary)',
      }}
    />
  )
}

export default CampusMap
