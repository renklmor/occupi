import { useState } from 'react'
import { sendFeedback } from '../services/api'
import { useT } from '../translations'

export default function FeedbackButton() {
    const [open, setOpen] = useState(false)
    const [subject, setSubject] = useState('')
    const [message, setMessage] = useState('')
    const [status, setStatus] = useState(null) // 'sending' | 'success' | 'error'
    const { t } = useT()

    async function handleSubmit(e) {
        e.preventDefault()
        if (!subject.trim() || !message.trim()) return
        setStatus('sending')
        try {
            await sendFeedback(subject.trim(), message.trim())
            setStatus('success')
            setSubject('')
            setMessage('')
            setTimeout(() => { setOpen(false); setStatus(null) }, 1800)
        } catch {
            setStatus('error')
        }
    }

    function handleClose() {
        setOpen(false)
        setStatus(null)
        setSubject('')
        setMessage('')
    }

    return (
        <>
            <button className="feedback-fab" onClick={() => setOpen(true)} title={t('feedback.tooltip')}>
                ✉
            </button>

            {open && (
                <div className="feedback-overlay" onClick={handleClose}>
                    <div className="feedback-modal" onClick={e => e.stopPropagation()}>
                        <div className="feedback-modal-header">
                            <h3>{t('feedback.title')}</h3>
                            <button className="feedback-close" onClick={handleClose}>✕</button>
                        </div>

                        {status === 'success' ? (
                            <p className="feedback-success">{t('feedback.success')}</p>
                        ) : (
                            <form onSubmit={handleSubmit}>
                                <input
                                    className="feedback-input"
                                    placeholder={t('feedback.subject')}
                                    value={subject}
                                    onChange={e => setSubject(e.target.value)}
                                    disabled={status === 'sending'}
                                />
                                <textarea
                                    className="feedback-textarea"
                                    placeholder={t('feedback.message')}
                                    value={message}
                                    onChange={e => setMessage(e.target.value)}
                                    rows={5}
                                    disabled={status === 'sending'}
                                />
                                {status === 'error' && (
                                    <p className="feedback-error">{t('feedback.error')}</p>
                                )}
                                <button
                                    className="feedback-submit"
                                    type="submit"
                                    disabled={status === 'sending' || !subject.trim() || !message.trim()}
                                >
                                    {status === 'sending' ? t('feedback.sending') : t('feedback.send')}
                                </button>
                            </form>
                        )}
                    </div>
                </div>
            )}
        </>
    )
}
