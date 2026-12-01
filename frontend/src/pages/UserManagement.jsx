import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  changeUserEnabled,
  changeUserPermission,
  changeUserRole,
  fetchUsers,
  getRole,
  getUsername,
  isAdmin,
  logout
} from '../services/api'
import { useT } from '../translations'

const ASSIGNABLE_ROLES = ['USER', 'ADMIN', 'SUPER_ADMIN']
const DENY_CREATE_EVENTS = 'DENY_CREATE_EVENTS'

const ROLE_KEYS = {
  USER: 'userManagement.role.user',
  ADMIN: 'userManagement.role.admin',
  SUPER_ADMIN: 'userManagement.role.superAdmin',
}

function UserManagement() {
  const navigate = useNavigate()
  const [users, setUsers] = useState([])
  const [loading, setLoading] = useState(true)
  const [savingId, setSavingId] = useState(null)
  const [error, setError] = useState(null)
  const [message, setMessage] = useState(null)
  const currentUsername = getUsername()
  const currentUser = users.find(user => user.username === currentUsername)
  const currentRole = currentUser?.role ?? getRole()
  const currentIsSuperAdmin = currentRole === 'SUPER_ADMIN'
  const activeSuperAdminCount = users.filter(user => user.role === 'SUPER_ADMIN' && user.enabled).length
  const { t } = useT()

  useEffect(() => {
    if (!isAdmin()) {
      navigate('/', { replace: true })
      return
    }
    void loadUsers()
  }, [])

  async function loadUsers() {
    try {
      setLoading(true)
      setError(null)
      const data = await fetchUsers()
      setUsers(Array.isArray(data) ? data : [])
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  async function handleRoleChange(user, role) {
    if (role === user.role) return

    try {
      setSavingId(user.id)
      setError(null)
      setMessage(null)
      await changeUserRole(user.id, role)
      if (user.username === currentUsername && role !== 'SUPER_ADMIN') {
        logout()
        navigate('/login', { replace: true })
        return
      }
      setMessage(t('userManagement.msg.roleUpdated', { username: user.username, role: t(ROLE_KEYS[role] ?? role) }))
      await loadUsers()
    } catch (err) {
      setError(err.message)
    } finally {
      setSavingId(null)
    }
  }

  async function handleEnabledChange(user, enabled) {
    const confirmKey = enabled
    ? 'userManagement.confirm.enableAccess'
    : 'userManagement.confirm.disableAccess'
    if (!window.confirm(t(confirmKey, { username: user.username }))) return

    try {
      setSavingId(user.id)
      setError(null)
      setMessage(null)
      await changeUserEnabled(user.id, enabled)
      if (user.username === currentUsername && !enabled) {
        logout()
        navigate('/login', { replace: true })
        return
      }
      const msgKey = enabled 
      ? 'userManagement.msg.accessEnabled'
      : 'userManagement.msg.accessDisabled'
      setMessage(t(msgKey, { username: user.username }))
      await loadUsers()
    } catch (err) {
      setError(err.message)
    } finally {
      setSavingId(null)
    }
  }

  async function handlePermissionChange(user, denied) {
    try {
      setSavingId(user.id)
      setError(null)
      setMessage(null)
      await changeUserPermission(user.id, DENY_CREATE_EVENTS, denied)
      setMessage(t(
        denied ? 'userManagement.msg.createEventsDenied' : 'userManagement.msg.createEventsAllowed',
        { username: user.username }
      ))
      await loadUsers()
    } catch (err) {
      setError(err.message)
    } finally {
      setSavingId(null)
    }
  }

  function canSetEnabled(user) {
    if (user.role === 'SUPER_ADMIN') {
      return currentIsSuperAdmin && !user.enabled
    }
    return true
  }

  function canManagePermissions(user) {
    if (currentIsSuperAdmin) {
      return user.role !== 'SUPER_ADMIN'
    }
    return user.role === 'USER' || user.role === 'GUEST'
  }

  function isCreateEventsDenied(user) {
    return Array.isArray(user.permissions) && user.permissions.includes(DENY_CREATE_EVENTS)
  }

  function roleSelectDisabled(user) {
    return !currentIsSuperAdmin
      || savingId === user.id
      || (user.role === 'SUPER_ADMIN' && user.username !== currentUsername)
  }

  function roleOptionDisabled(user, role) {
    return user.role === 'SUPER_ADMIN' && role !== 'SUPER_ADMIN' && activeSuperAdminCount <= 1
  }

  if (loading) {
    return (
      <div className="loading">
        <div className="spinner"></div>
      </div>
    )
  }

  return (
    <div>
      <header className="page-header">
        <h1 className="page-title">{t('userManagement.title')}</h1>
        <p className="page-subtitle">{t('userManagement.subtitle')}</p>
      </header>

      {message && <div className="user-management-alert success">{message}</div>}
      {error && <div className="user-management-alert error">{error}</div>}

      <div className="card user-management-panel">
        <div className="card-header">
          <h2 className="card-title">{t('userManagement.users')}</h2>
          <button className="btn btn-secondary" onClick={() => void loadUsers()}>
            {t('common.refresh')}
          </button>
        </div>

        <div className="user-table-wrapper">
          <table className="user-table">
            <thead>
              <tr>
                <th>{t('userManagement.col.user')}</th>
                <th>{t('userManagement.col.role')}</th>
                <th>{t('userManagement.col.status')}</th>
                <th>{t('userManagement.col.changeRole')}</th>
                <th>{t('userManagement.col.permissions')}</th>
                <th>{t('userManagement.col.access')}</th>
              </tr>
            </thead>
            <tbody>
              {users.map(user => (
                <tr key={user.id}>
                  <td>
                    <div className="user-identity">
                      <span className="user-name">{user.username}</span>
                      <span className="user-id">ID {user.id}</span>
                    </div>
                  </td>
                  <td>
                    <span className={`role-badge role-${user.role?.toLowerCase().replaceAll('_', '-')}`}>
                      {t(ROLE_KEYS[user.role] ?? user.role)}
                    </span>
                  </td>
                  <td>
                    <span className={`access-badge ${user.enabled ? 'access-active' : 'access-disabled'}`}>
                      {user.enabled ? t('userManagement.status.active') : t('userManagement.status.disabled')}
                    </span>
                  </td>
                  <td>
                    <select
                      className="select role-select"
                      value={ASSIGNABLE_ROLES.includes(user.role) ? user.role : ''}
                      disabled={roleSelectDisabled(user)}
                      onChange={e => void handleRoleChange(user, e.target.value)}
                    >
                      {!ASSIGNABLE_ROLES.includes(user.role) && (
                        <option value="" disabled>{t('userManagement.role.selectRole')}</option>
                      )}
                      {ASSIGNABLE_ROLES.map(role => (
                        <option key={role} value={role} disabled={roleOptionDisabled(user, role)}>
                          {t(ROLE_KEYS[role])}
                        </option>
                      ))}
                    </select>
                  </td>
                  <td>
                    {canManagePermissions(user) ? (
                      <label className="permission-toggle">
                        <input
                          type="checkbox"
                          checked={isCreateEventsDenied(user)}
                          disabled={savingId === user.id}
                          onChange={e => void handlePermissionChange(user, e.target.checked)}
                        />
                        <span>{t('userManagement.permission.denyCreateEvents')}</span>
                      </label>
                    ) : (
                      <span className="user-action-muted">{t('userManagement.action.notAvailable')}</span>
                    )}
                  </td>
                  <td>
                    {canSetEnabled(user) ? (
                      <button
                        className={`btn btn-secondary ${user.enabled ? 'danger-button' : ''}`}
                        disabled={savingId === user.id}
                        onClick={() => void handleEnabledChange(user, !user.enabled)}
                      >
                        {user.enabled ? t('userManagement.action.disableAccess') : t('userManagement.action.enableAccess')}
                      </button>
                    ) : (
                      <span className="user-action-muted">{t('userManagement.action.notAvailable')}</span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        {users.length === 0 && (
          <div className="empty-state">
            <p>{t('userManagement.noUsers')}</p>
          </div>
        )}
      </div>
    </div>
  )
}

export default UserManagement
