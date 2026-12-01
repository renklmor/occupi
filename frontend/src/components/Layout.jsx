import { Outlet, NavLink, Link, useNavigate } from 'react-router-dom'
import DataStatusBanner from './DataStatusBanner'
import FeedbackButton from './FeedbackButton'
import { logout, getUsername, isGuest, isSuperAdmin, isAdmin } from '../services/api'
import { useFakeData } from '../App'
import { useT } from '../translations'
import { useTheme } from '../theme'
import ThemeSwitcher from './ThemeSwitcher'

function Layout() {
  const navigate = useNavigate()
  const { fakeMode, setFakeMode } = useFakeData()
  const guest = isGuest()
  const { t, lang, setLang } = useT()
  const { theme, setTheme } = useTheme()

  function handleLogout() {
    logout()
    navigate('/login', { replace: true })
  }

  return (
    <div className="app-layout">
      <aside className="sidebar">
        <Link to="/" className="logo">
          <div className="logo-icon">O</div>
          <span className="logo-text">Occupi</span>
        </Link>

        <nav style={{ flex: 1, overflowY: 'auto', minHeight: 0 }}>
          <div className="nav-section">
            <div className="nav-label">{t('nav.main')}</div>
            <NavLink to="/" end className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
              <span className="nav-icon">📊</span>
              {t('nav.dashboard')}
            </NavLink>
            <NavLink to="/search" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
              <span className="nav-icon">🔍</span>
              {t('nav.search')}
            </NavLink>
            {isAdmin() && (
              <NavLink to="/admin/users" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
                <span className="nav-icon">👥</span>
                {t('nav.userManagement')}
              </NavLink>
            )}
            {(isAdmin() || isSuperAdmin()) && (
              <NavLink to="/admin/maintenance" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
                <span className="nav-icon">🔧</span>
                {t('maintenance.navLabel')}
              </NavLink>
            )}
          </div>

          <div className="nav-section">
            <div className="nav-label">{t('nav.legend')}</div>
            <div style={{ padding: '0 16px' }}>
              <StatusLegend />
            </div>
          </div>

          <div className="nav-section">
            <div className="nav-label">{t('nav.language')}</div>
            <div style={{ padding: '0 16px', display: 'flex', gap: '8px' }}>
              <button
                type="button"
                className={`btn ${lang === 'en' ? 'btn-primary' : 'btn-secondary'}`}
                style={{ flex: 1, justifyContent: 'center', fontSize: '13px' }}
                onClick={() => setLang('en')}
              >
                EN
              </button>
              <button
                type="button"
                className={`btn ${lang === 'de' ? 'btn-primary' : 'btn-secondary'}`}
                style={{ flex: 1, justifyContent: 'center', fontSize: '13px' }}
                onClick={() => setLang('de')}
              >
                DE
              </button>
            </div>
          </div>
          <div className="nav-section">
            <div className="nav-label">{t('nav.theme')}</div>
            <div style={{ padding: '0 16px' }}>
              <ThemeSwitcher />
            </div>
          </div>
        </nav>

        <div style={{ flexShrink: 0, padding: '16px', borderTop: '1px solid var(--border)' }}>
          {!guest && (
            <div style={{ marginBottom: '10px' }}>
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '10px' }}>
                <span style={{ fontSize: '13px', color: 'var(--text-secondary)' }}>
                  {fakeMode ? t('nav.simulatedData') : t('nav.realData')}
                </span>
                <button
                  role="switch"
                  aria-checked={!fakeMode}
                  onClick={() => setFakeMode(!fakeMode)}
                  title={fakeMode ? t('nav.realDataTooltip') : t('nav.simulatedDataTooltip')}
                  style={{
                    position: 'relative',
                    display: 'inline-flex',
                    alignItems: 'center',
                    width: '44px',
                    height: '26px',
                    borderRadius: '13px',
                    border: 'none',
                    cursor: 'pointer',
                    padding: '3px',
                    transition: 'background 0.25s',
                    background: fakeMode ? 'var(--border)' : 'var(--success)',
                    flexShrink: 0,
                  }}
                >
                  <span style={{
                    display: 'block',
                    width: '20px',
                    height: '20px',
                    borderRadius: '50%',
                    background: 'var(--bg-card)',
                    boxShadow: 'var(--shadow-sm)',
                    transform: fakeMode ? 'translateX(0)' : 'translateX(18px)',
                    transition: 'transform 0.25s',
                  }} />
                </button>
              </div>
            </div>)}
          {guest && (
            <div style={{ fontSize: '12px', color: 'var(--text-muted)', textAlign: 'center', marginBottom: '10px' }}>
              {t('nav.viewingSimulated')}
            </div>
          )}
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '8px' }}>
            <span style={{ fontSize: '13px', color: 'var(--text-muted)', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
              {getUsername() ?? 'guest'}
            </span>
            <button
              className="btn btn-secondary"
              style={{ fontSize: '12px', padding: '5px 10px', flexShrink: 0 }}
              onClick={handleLogout}
            >
              {t('nav.logout')}
            </button>
          </div>
        </div>
      </aside>

      <main className="main-content">
        <DataStatusBanner />
        <Outlet />
      </main>

      <FeedbackButton />
    </div>
  )
}

function StatusLegend() {
  const { t } = useT()
  const statuses = [
    { key: 'free', label: t('status.free') },
    { key: 'occupied', label: t('status.occupied') },
    { key: 'full', label: t('status.full') },
    { key: 'reserved', label: t('status.reserved') },
    { key: 'event', label: t('status.event') },
  ]

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '8px', marginTop: '8px' }}>
      {statuses.map(({ key, label }) => (
        <div key={key} style={{ display: 'flex', alignItems: 'center', gap: '10px', fontSize: '13px' }}>
          <span className={`status-badge status-${key}`}>
            {label}
          </span>
        </div>
      ))}
    </div>
  )
}

export default Layout
