import { useEffect, useState } from 'react'
import { useT } from '../translations'
import {
    fetchRoomRating, submitRoomRating, removeRoomRating,
    isFakeMode
} from '../services/api'

// The five rated criteria. `key` matches the backend DTO fields; `labelKey`
// resolves to a localized label. Keeping this as data makes the criteria a
// single source of truth for both the summary and the input rows.
const CRITERIA = [
    { key: 'quietness',   labelKey: 'ratings.criteria.quietness' },
    { key: 'comfort',     labelKey: 'ratings.criteria.comfort' },
    { key: 'brightness',  labelKey: 'ratings.criteria.brightness' },
    { key: 'airQuality',  labelKey: 'ratings.criteria.airQuality' },
    { key: 'temperature', labelKey: 'ratings.criteria.temperature' },
]

const STARS = [1, 2, 3, 4, 5]
const STAR_COLOR = 'var(--accent-warning, #f5a623)'
const emptyDraft = () => ({ quietness: 0, comfort: 0, brightness: 0, airQuality: 0, temperature: 0 })

/** Clickable 1–5 star selector for a single criterion. */
function StarSelect({ value, onChange, label }) {
    return (
        <span role="radiogroup" aria-label={label}>
            {STARS.map(n => (
                <button
                    key={n}
                    type="button"
                    onClick={() => onChange(n)}
                    aria-label={`${n} / 5`}
                    aria-checked={n === value}
                    role="radio"
                    style={{
                        background: 'none', border: 'none', cursor: 'pointer',
                        fontSize: '22px', lineHeight: 1, padding: '0 2px',
                        color: n <= value ? STAR_COLOR : 'var(--text-muted)'
                    }}
                >
                    {n <= value ? '★' : '☆'}
                </button>
            ))}
        </span>
    )
}

/** Read-only star display rounded to the nearest whole star. */
function StarDisplay({ value }) {
    const rounded = Math.round(value)
    return (
        <span aria-hidden="true" style={{ letterSpacing: '1px' }}>
            {STARS.map(n => (
                <span key={n} style={{ color: n <= rounded ? STAR_COLOR : 'var(--text-muted)' }}>
                    {n <= rounded ? '★' : '☆'}
                </span>
            ))}
        </span>
    )
}

export default function RatingBox({ roomName }) {
    const { t } = useT()
    const [summary, setSummary] = useState(null)
    const [draft, setDraft] = useState(emptyDraft())
    const [submitting, setSubmitting] = useState(false)
    const [error, setError] = useState(null)
    const readOnly = isFakeMode()

    useEffect(() => { load() }, [roomName])

    async function load() {
        try {
            setError(null)
            const data = await fetchRoomRating(roomName)
            setSummary(data)
            setDraft(data.myRating ? { ...data.myRating } : emptyDraft())
        } catch {
            setError(t('ratings.error.load'))
        }
    }

    const draftComplete = CRITERIA.every(c => draft[c.key] >= 1)

    function setCriterion(key, value) {
        setDraft(prev => ({ ...prev, [key]: value }))
    }

    async function submit() {
        if (!draftComplete) return
        try {
            setSubmitting(true); setError(null)
            const data = await submitRoomRating(roomName, draft)
            setSummary(data)
            setDraft(data.myRating ? { ...data.myRating } : emptyDraft())
        } catch {
            setError(t('ratings.error.submit'))
        } finally {
            setSubmitting(false)
        }
    }

    async function remove() {
        if (!window.confirm(t('ratings.confirmRemove'))) return
        try {
            setSubmitting(true); setError(null)
            const data = await removeRoomRating(roomName)
            setSummary(data)
            setDraft(emptyDraft())
        } catch {
            setError(t('ratings.error.remove'))
        } finally {
            setSubmitting(false)
        }
    }

    const hasRatings = summary && summary.count > 0
    const alreadyRated = summary && summary.myRating

    return (
        <div className="card" style={{ marginTop: '24px' }}>
            <div className="card-header">
                <h3 className="card-title">{t('ratings.title')}</h3>
            </div>

            <div style={{ padding: '16px 20px' }}>
                {/* Aggregate summary */}
                {hasRatings ? (
                    <>
                        <div style={{ display: 'flex', alignItems: 'baseline', gap: '10px' }}>
                            <span style={{ fontSize: '34px', fontWeight: 700 }}>
                                {summary.overall.toFixed(1)}
                            </span>
                            <span style={{ color: 'var(--text-muted)' }}>/ 5</span>
                            <StarDisplay value={summary.overall} />
                        </div>
                        <div style={{ fontSize: '12px', color: 'var(--text-muted)', marginBottom: '12px' }}>
                            {t('ratings.overall')} · {t('ratings.basedOn', { n: summary.count })}
                        </div>

                        {CRITERIA.map(c => (
                            <div key={c.key} style={{
                                display: 'flex', justifyContent: 'space-between',
                                alignItems: 'center', padding: '3px 0'
                            }}>
                                <span>{t(c.labelKey)}</span>
                                <span style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                                    <span style={{ color: 'var(--text-muted)', fontVariantNumeric: 'tabular-nums' }}>
                                        {summary.averages[c.key].toFixed(1)}
                                    </span>
                                    <StarDisplay value={summary.averages[c.key]} />
                                </span>
                            </div>
                        ))}
                    </>
                ) : (
                    !error && <p style={{ color: 'var(--text-muted)' }}>{t('ratings.empty')}</p>
                )}

                {error && <p style={{ color: 'var(--accent-danger)' }}>{error}</p>}

                {/* User input */}
                <hr style={{ border: 'none', borderTop: '1px solid var(--border, #e0e0e0)', margin: '16px 0' }} />

                {readOnly ? (
                    <p style={{ color: 'var(--text-muted)' }}>{t('ratings.loginRequired')}</p>
                ) : (
                    <>
                        <div style={{ fontWeight: 600, marginBottom: '8px' }}>{t('ratings.yourRating')}</div>
                        {CRITERIA.map(c => (
                            <div key={c.key} style={{
                                display: 'flex', justifyContent: 'space-between',
                                alignItems: 'center', padding: '4px 0'
                            }}>
                                <span>{t(c.labelKey)}</span>
                                <StarSelect
                                    value={draft[c.key]}
                                    onChange={v => setCriterion(c.key, v)}
                                    label={t(c.labelKey)}
                                />
                            </div>
                        ))}
                        <div style={{ display: 'flex', gap: '10px', marginTop: '12px' }}>
                            <button
                                className="btn btn-primary"
                                onClick={submit}
                                disabled={!draftComplete || submitting}
                            >
                                {submitting
                                    ? t('ratings.saving')
                                    : (alreadyRated ? t('ratings.update') : t('ratings.submit'))}
                            </button>
                            {alreadyRated && (
                                <button className="btn" onClick={remove} disabled={submitting}>
                                    {t('ratings.remove')}
                                </button>
                            )}
                        </div>
                    </>
                )}
            </div>
        </div>
    )
}