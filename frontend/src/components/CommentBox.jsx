import { useEffect, useState } from 'react'
import { useT } from '../translations'
import {
    fetchRoomComments, createRoomComment, deleteComment,
    getUsername, isAdmin, isGuest
} from '../services/api'

export default function CommentBox({ roomName }) {
    const { t, lang } = useT()
    const locale = lang === 'de' ? 'de-CH' : 'en-CH'
    const [comments, setComments] = useState([])
    const [text, setText] = useState('')
    const [error, setError] = useState(null)
    const me = getUsername()
    const MAX = 1000
    const [submitting, setSubmitting] = useState(false)

    useEffect(() => { load() }, [roomName])

    async function load() {
        try { setComments(await fetchRoomComments(roomName)) }
        catch (e) { setError(t('comments.error.load')) }
    }

    async function submit() {
        if (!text.trim()) return
        try {
            setSubmitting(true); setError(null)
            await createRoomComment(roomName, text.trim())
            setText(''); load()
        } catch (e) { setError(t('comments.error.create')) }
        finally {
        setSubmitting(false)
    }
    }

    async function remove(id) {
    if (!window.confirm(t('comments.confirmDelete'))) return
    try { await deleteComment(id); load() }
    catch { setError(t('comments.error.delete')) }
}

    return (
        <div className="card" style={{ marginTop: '24px' }}>
            <div className="card-header">
                <h3 className="card-title">{t('comments.title')}</h3>
            </div>
            <div style={{ padding: '16px 20px' }}>
                {!isGuest() && <>
                <textarea
                    value={text}
                    onChange={e => setText(e.target.value)}
                    placeholder={t('comments.placeholder')}
                    maxLength={MAX}
                    rows={3}
                />
                <div style={{ fontSize: '12px', color: 'var(--text-muted)' }}>
                    {t('comments.charsRemaining', { n: MAX - text.length })}
                </div>
                <button
                    className="btn btn-primary"
                    onClick={submit}
                    disabled={!text.trim() || submitting}
                >
                    {submitting ? t('comments.sending') : t('comments.send')}
                </button>
                </>}

                {error && <p style={{ color: 'var(--accent-danger)' }}>{error}</p>}

                {comments.length === 0 && !error && (
                    <p style={{ color: 'var(--text-muted)' }}>{t('comments.empty')}</p>
                )}

                {comments.map(c => (
                    <div key={c.id} /* … Styling … */>
                        <strong>{c.author ?? t('comments.deletedUser')}</strong>
                        <span style={{ color: 'var(--text-muted)', marginLeft: '8px' }}>
                            {new Date(c.createdAt).toLocaleString(locale, {
                                day: '2-digit', month: '2-digit', year: 'numeric',
                                hour: '2-digit', minute: '2-digit'
                            })}
                        </span>
                        {(c.author === me || isAdmin()) && (
                            <button onClick={() => remove(c.id)}>
                                {t('comments.delete')}
                            </button>
                        )}
                        <p>{c.content}</p>
                    </div>
                ))}
            </div>
        </div>
    )
}