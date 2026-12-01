import { useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { login, loginAsGuest, register } from '../services/api'
import { useT } from '../translations'
import LibraryBackground from '../components/LibraryBackground'
import ThemeSwitcher from '../components/ThemeSwitcher'

export default function LoginPage() {
    const [mode, setMode] = useState('login') // 'login' | 'register' | 'registered'
    const [username, setUsername] = useState('')
    const [password, setPassword] = useState('')
    const [passwordConfirm, setPasswordConfirm] = useState('')
    const [error, setError] = useState('')
    const [loading, setLoading] = useState(false)
    const navigate = useNavigate()
    const [searchParams] = useSearchParams()
    const { t, lang, setLang } = useT()
    const [cardEl, setCardEl] = useState(null)

    const justVerified = searchParams.get('verified') === 'true'
    const tokenError = searchParams.get('error') === 'invalid-token'

    async function handleSubmit(e) {
        e.preventDefault()
        setError('')

        if (mode === 'register') {
            const domain = username.toLowerCase().split('@').pop()
            if (domain !== 'zhaw.ch' && domain !== 'students.zhaw.ch') {
                setError(t('login.error.invalidEmail'))
                return
            }
            if (password !== passwordConfirm) {
                setError(t('login.error.passwordsMismatch'))
                return
            }
            if (password.length < 6) {
                setError(t('login.error.passwordTooShort'))
                return
            }
        }

        setLoading(true)
        try {
            if (mode === 'login') {
                await login(username, password)
                navigate('/')
            } else {
                await register(username, password)
                setMode('registered')
            }
        } catch (err) {
            setError(err.message || (mode === 'login' ? t('login.error.invalidLogin') : t('login.error.registration')))
        } finally {
            setLoading(false)
        }
    }

    async function handleGuest() {
        setError('')
        setLoading(true)
        try {
            await loginAsGuest()
            navigate('/')
        } catch {
            setError(t('login.error.guest'))
        } finally {
            setLoading(false)
        }
    }

    function switchMode(next) {
        setMode(next)
        setError('')
        setUsername('')
        setPassword('')
        setPasswordConfirm('')
    }

    const languageToggle = (
        <div style={{ display: 'flex', justifyContent: 'center', gap: '8px', marginTop: 16 }}>
            <button
                type="button"
                className={`btn ${lang === 'en' ? 'btn-primary' : 'btn-secondary'}`}
                style={{ fontSize: '12px', padding: '4px 12px' }}
                onClick={() => setLang('en')}
            >
                EN
            </button>
            <button
                type="button"
                className={`btn ${lang === 'de' ? 'btn-primary' : 'btn-secondary'}`}
                style={{ fontSize: '12px', padding: '4px 12px' }}
                onClick={() => setLang('de')}
            >
                DE
            </button>
        </div>
    )

    if (mode === 'registered') {
        return (
            <div className="login-page">
                <LibraryBackground cardEl={cardEl} />
                <div className="login-card" ref={setCardEl}>
                    <div className="login-header">
                        <div className="login-logo">
                            <div className="logo-icon">O</div>
                            <span className="logo-text">Occupi</span>
                        </div>
                        <p className="login-subtitle">{t('login.subtitle')}</p>
                    </div>
                    <p style={{ textAlign: 'center', marginBottom: 8, fontWeight: 500 }}>{t('login.checkInbox')}</p>
                    <p style={{ fontSize: 13, color: 'var(--text-muted)', textAlign: 'center', marginBottom: 20 }}>
                        {t('login.confirmationSent', { email: username })}
                    </p>
                    <button
                        className="btn btn-primary"
                        style={{ width: '100%', justifyContent: 'center', padding: '10px 16px' }}
                        onClick={() => switchMode('login')}
                    >
                        {t('login.backToSignIn')}
                    </button>
                    <div style={{ marginTop: 16 }}>
                        <ThemeSwitcher />
                    </div>
                    {languageToggle}
                </div>
            </div>
        )
    }

    const buttonLabel = mode === 'login' ? t('login.signIn') : t('login.createAccount')

    return (
        <div className="login-page">
            <LibraryBackground cardEl={cardEl} />
            <div className="login-card" ref={setCardEl}>
                <div className="login-header">
                    <div className="login-logo">
                        <div className="logo-icon">O</div>
                        <span className="logo-text">Occupi</span>
                    </div>
                    <p className="login-subtitle">{t('login.subtitle')}</p>
                </div>

                {justVerified && (
                    <p style={{ color: 'var(--status-free)', fontSize: 13, marginBottom: 12, textAlign: 'center' }}>
                        {t('login.emailVerified')}
                    </p>
                )}
                {tokenError && (
                    <p style={{ color: 'var(--status-full)', fontSize: 13, marginBottom: 12, textAlign: 'center' }}>
                        {t('login.linkInvalid')}
                    </p>
                )}

                <form onSubmit={handleSubmit}>
                    <div className="form-group">
                        <label className="form-label">
                            {mode === 'register' ? t('login.zhawEmail') : t('login.email')}
                        </label>
                        <input
                            className="input"
                            type={mode === 'register' ? 'email' : 'text'}
                            placeholder={mode === 'register' ? t('login.zhawEmailPlaceholder') : t('login.emailPlaceholder')}
                            value={username}
                            onChange={e => setUsername(e.target.value)}
                            autoComplete="username"
                        />
                    </div>
                    <div className="form-group">
                        <label className="form-label">{t('login.password')}</label>
                        <input
                            className="input"
                            type="password"
                            placeholder={t('login.passwordPlaceholder')}
                            value={password}
                            onChange={e => setPassword(e.target.value)}
                            autoComplete={mode === 'register' ? 'new-password' : 'current-password'}
                        />
                    </div>
                    {mode === 'register' && (
                        <div className="form-group">
                            <label className="form-label">{t('login.confirmPassword')}</label>
                            <input
                                className="input"
                                type="password"
                                placeholder={t('login.repeatPassword')}
                                value={passwordConfirm}
                                onChange={e => setPasswordConfirm(e.target.value)}
                                autoComplete="new-password"
                            />
                        </div>
                    )}
                    {error && (
                        <p style={{ color: 'var(--status-full)', fontSize: 13, marginBottom: 12 }}>{error}</p>
                    )}
                    <button
                        type="submit"
                        className="btn btn-primary"
                        style={{ width: '100%', justifyContent: 'center', padding: '10px 16px' }}
                        disabled={loading}
                    >
                        {loading ? '...' : buttonLabel}
                    </button>
                </form>

                <div style={{ display: 'flex', alignItems: 'center', gap: '10px', margin: '16px 0' }}>
                    <div style={{ flex: 1, height: '1px', background: 'var(--border)' }} />
                    <span style={{ fontSize: '12px', color: 'var(--text-muted)' }}>{t('common.or')}</span>
                    <div style={{ flex: 1, height: '1px', background: 'var(--border)' }} />
                </div>

                <button
                    className="btn btn-secondary"
                    style={{ width: '100%', justifyContent: 'center', padding: '10px 16px' }}
                    onClick={handleGuest}
                    disabled={loading}
                >
                    {t('login.continueAsGuest')}
                </button>

                <p style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: 16, textAlign: 'center' }}>
                    {mode === 'login' ? (
                        <>{t('login.noAccount')}{' '}
                            <button
                                style={{ background: 'none', border: 'none', color: 'var(--accent)', cursor: 'pointer', fontSize: 12, padding: 0 }}
                                onClick={() => switchMode('register')}
                            >
                                {t('login.register')}
                            </button>
                        </>
                    ) : (
                        <>{t('login.haveAccount')}{' '}
                            <button
                                style={{ background: 'none', border: 'none', color: 'var(--accent)', cursor: 'pointer', fontSize: 12, padding: 0 }}
                                onClick={() => switchMode('login')}
                            >
                                {t('login.signIn')}
                            </button>
                        </>
                    )}
                </p>
                <div style={{ marginTop: 16 }}>
                    <ThemeSwitcher />
                </div>
                {languageToggle}
            </div>
        </div>
    )
}
