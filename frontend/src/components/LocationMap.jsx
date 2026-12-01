import CampusMap from './CampusMap'
import { useT } from '../translations'
import { zhawMapUrl } from '../util/buildingCoordinates'

/**
 * Card-shaped wrapper around {@link CampusMap}. Used on the Dashboard
 * (campus-wide overview) and on the BuildingDetail page (single building
 * focus). Always includes a link out to the authoritative ZHAW campus map.
 */
function LocationMap({
  variant = 'campus',
  building,
  buildings = [],
  height,
  showHeader = true,
}) {
  const { t } = useT()
  const info = building?.buildingInfo
  const isBuilding = variant === 'building'

  const data = isBuilding ? (building ? [building] : []) : buildings
  const focus = isBuilding ? info?.shortName : null
  const mapHeight = height ?? (isBuilding ? 320 : 380)

  const title = isBuilding
    ? t('map.buildingTitle', { name: info?.fullName ?? info?.shortName ?? '' })
    : t('map.campusTitle')
  const subtitle = isBuilding
    ? (info ? `${info.street}, ${info.postcode} ${info.city}` : '')
    : t('map.campusSubtitle')
  const zhawHref = zhawMapUrl(info?.shortName)

  return (
    <section className="card location-map" aria-label={title}>
      {showHeader && (
        <div className="card-header" style={{ marginBottom: 12, alignItems: 'center', gap: 12, flexWrap: 'wrap' }}>
          <div>
            <h3 className="card-title">🗺️ {title}</h3>
            {subtitle && (
              <div style={{ fontSize: 13, color: 'var(--text-muted)', marginTop: 2 }}>{subtitle}</div>
            )}
          </div>
          <a
            className="btn btn-primary"
            href={zhawHref}
            target="_blank"
            rel="noopener noreferrer"
            style={{ fontSize: 13 }}
          >
            {t('map.openZhaw')} ↗
          </a>
        </div>
      )}
      <CampusMap
        buildings={data}
        focus={focus}
        height={mapHeight}
        variant={variant}
      />
    </section>
  )
}

export default LocationMap
