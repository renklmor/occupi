import { useEffect, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { useT } from '../translations'

export default function VerifyEmailPage() {
    const [searchParams] = useSearchParams()
    const navigate = useNavigate()
    const [status, setStatus] = useState('verifying') // 'verifying' | 'error'
    const { t } = useT()

    useEffect(() => {
        const token = searchParams.get('token')
        if (!token) {
            setStatus('error')
            return
        }
        fetch(`/api/v1/auth/verify?token=${encodeURIComponent(token)}`)
            .then(res => {
                if (res.ok) {
                    navigate('/login?verified=true', { replace: true })
                } else {
                    setStatus('error')
                }
            })
            .catch(() => setStatus('error'))
    }, [])

    return (
        <div className="login-page">
            <div className="login-card">
                <div className="login-header">
                    <div className="login-logo">
                        <div className="logo-icon">O</div>
                        <span className="logo-text">Occupi</span>
                    </div>
                </div>
                {status === 'verifying' && (
                    <p style={{ textAlign: 'center', color: 'var(--text-muted)' }}>{t('verify.verifying')}</p>
                )}
                {status === 'error' && (
                    <>
                        <p style={{ textAlign: 'center', color: 'var(--status-full)', marginBottom: 12 }}>
                            {t('verify.invalid')}
                        </p>
                        <button
                            className="btn btn-secondary"
                            style={{ width: '100%', justifyContent: 'center' }}
                            onClick={() => navigate('/login')}
                        >
                            {t('verify.backToLogin')}
                        </button>
                    </>
                )}
            </div>
        </div>
    )
}
