import { useState, useRef } from 'react'
import { useT } from '../translations'

/**
 * Modal dialog for creating a new room event.
 *
 * Props:
 *   onClose      – called when the user cancels or closes the dialog
 *   onSubmit     – async function({ title, description, startDate, endDate, tags })
 *                  called with the validated payload; should throw on API failure
 *   initialDate  – ISO date string (YYYY-MM-DD) pre-filled in the start-date field
 *
 * Time entry:
 *   German (24 h): "14:30", "14.30", "1430"
 *   English (12 h): "2:30 PM", "2:30pm", "2:30 am", "230pm", "230 AM"
 *                   Plain 24 h input like "14:30" is intentionally rejected in
 *                   English mode so the user is aware of the expected format.
 */
export default function NewEventModal({ onClose, onSubmit, initialDate = '' }) {
    const { t, lang } = useT()
    const use12h = lang !== 'de'

    const [form, setForm] = useState({
        title: '',
        description: '',
        startDate: initialDate,
        startTime: '',
        endDate: '',
        endTime: '',
    })
    const [tags, setTags] = useState([])
    const [tagInput, setTagInput] = useState('')
    const tagInputRef = useRef(null)
    const [error, setError] = useState(null)
    const [submitting, setSubmitting] = useState(false)

    const todayIso = new Date().toISOString().split('T')[0]

    function handleChange(e) {
        setForm(f => ({ ...f, [e.target.name]: e.target.value }))
    }

    /**
     * Parses a 24-hour time string to "HH:MM", or null on failure.
     * Accepted: "HH:MM", "HH.MM", "HHMM".
     */
    function parseTime24(raw) {
        if (!raw) return null
        const s = raw.trim()
        const withSep = s.match(/^([0-9]{1,2})[:.]([0-9]{2})$/)
        if (withSep) return `${withSep[1].padStart(2, '0')}:${withSep[2]}`
        const noSep = s.match(/^([0-9]{2})([0-9]{2})$/)
        if (noSep) return `${noSep[1]}:${noSep[2]}`
        return null
    }

    /**
     * Parses a 12-hour AM/PM time string to "HH:MM" (24-hour), or null on failure.
     * Accepted formats (case-insensitive, optional space before am/pm):
     *   "2:30 PM", "2:30pm", "2.30 AM", "230pm", "230 AM", "12:00 pm", "12:00 am"
     *
     * Rejects bare 24-hour input like "14:30" so users are never silently
     * misinterpreted (e.g. "15:00" would wrongly become "15:00" instead of an error).
     */
    function parseTime12(raw) {
        if (!raw) return null
        const s = raw.trim()
        // Must end with am/pm (optional separating space)
        const m = s.match(/^([0-9]{1,2})(?:[:.]([0-9]{2}))?\s*(am|pm)$/i)
        if (!m) return null
        let h = parseInt(m[1], 10)
        const min = m[2] ? parseInt(m[2], 10) : 0
        const period = m[3].toLowerCase()
        if (h < 1 || h > 12 || min < 0 || min > 59) return null
        if (period === 'am') {
            if (h === 12) h = 0        // 12:xx AM → 00:xx
        } else {
            if (h !== 12) h += 12     // 1–11 PM → 13–23; 12 PM stays 12
        }
        return `${String(h).padStart(2, '0')}:${String(min).padStart(2, '0')}`
    }

    function parseTime(raw) {
        return use12h ? parseTime12(raw) : parseTime24(raw)
    }

    function isValidTime(hhmm) {
        if (!hhmm) return false
        const [h, m] = hhmm.split(':').map(Number)
        return h >= 0 && h <= 23 && m >= 0 && m <= 59
    }

    /** Normalises a raw tag token: strips leading #, lowercases, removes spaces. */
    function normaliseTag(raw) {
        return raw.replace(/^#+/, '').replace(/\s+/g, '').toLowerCase()
    }

    function commitTagInput() {
        const normalised = normaliseTag(tagInput.trim())
        if (normalised && !tags.includes(normalised)) {
            setTags(prev => [...prev, normalised])
        }
        setTagInput('')
    }

    function handleTagKeyDown(e) {
        if (e.key === 'Enter' || e.key === ',' || e.key === ' ') {
            e.preventDefault()
            commitTagInput()
        } else if (e.key === 'Backspace' && tagInput === '' && tags.length > 0) {
            setTags(prev => prev.slice(0, -1))
        }
    }

    function removeTag(tag) {
        setTags(prev => prev.filter(t => t !== tag))
    }

    async function handleSubmit(e) {
        e.preventDefault()
        setError(null)

        const startTime = parseTime(form.startTime)
        const endTime   = parseTime(form.endTime)

        if (!form.startDate) {
            setError(t('event.errStartDate'))
            return
        }
        if (!startTime || !isValidTime(startTime)) {
            setError(use12h ? t('event.errStartTime12') : t('event.errStartTime24'))
            return
        }
        if (!endTime || !isValidTime(endTime)) {
            setError(use12h ? t('event.errEndTime12') : t('event.errEndTime24'))
            return
        }

        const startDatetime = `${form.startDate}T${startTime}:00`
        const endDateStr    = form.endDate || form.startDate
        const endDatetime   = `${endDateStr}T${endTime}:00`

        if (endDatetime <= startDatetime) {
            setError(t('event.errEndBeforeStart'))
            return
        }
        if (new Date(endDatetime) <= new Date()) {
            setError(t('event.errEndInPast'))
            return
        }

        try {
            setSubmitting(true)
            await onSubmit({
                title: form.title,
                description: form.description,
                startDate: startDatetime,
                endDate: endDatetime,
                tags,
            })
        } catch (err) {
            setError(err.message)
        } finally {
            setSubmitting(false)
        }
    }

    const startTimePlaceholder = use12h
        ? t('event.startTimePlaceholder')
        : t('event.startTimePlaceholder24')
    const endTimePlaceholder = use12h
        ? t('event.endTimePlaceholder')
        : t('event.endTimePlaceholder24')

    return (
        <div
            className="modal-overlay"
            onClick={e => { if (e.target === e.currentTarget) onClose() }}
        >
            <div className="modal" role="dialog" aria-modal="true" aria-labelledby="new-event-title">
                <div className="modal-header">
                    <h3 id="new-event-title" className="modal-title">{t('event.modalTitle')}</h3>
                    <button className="modal-close" onClick={onClose} aria-label="Close dialog">×</button>
                </div>

                <form onSubmit={handleSubmit} noValidate>
                    <div className="form-group">
                        <label className="form-label" htmlFor="evt-title">{t('event.fieldName')} *</label>
                        <input
                            id="evt-title"
                            className="input"
                            name="title"
                            value={form.title}
                            onChange={handleChange}
                            required
                            maxLength={80}
                            placeholder={t('event.namePlaceholder')}
                        />
                    </div>

                    <div className="form-group">
                        <label className="form-label" htmlFor="evt-description">
                            {t('event.fieldDescription')}{' '}
                            <span style={{ color: 'var(--text-muted)', fontWeight: 400 }}>{t('event.fieldOptional')}</span>
                        </label>
                        {/* Unified description + tags box */}
                        <div className="input" style={{ padding: 0, overflow: 'hidden' }}>
                            <textarea
                                id="evt-description"
                                name="description"
                                value={form.description}
                                onChange={handleChange}
                                rows={3}
                                placeholder={t('event.descriptionPlaceholder')}
                                style={{
                                    display: 'block', width: '100%', resize: 'vertical',
                                    border: 'none', outline: 'none', background: 'transparent',
                                    padding: '8px 12px', fontSize: '14px',
                                    color: 'var(--text-primary)', fontFamily: 'inherit',
                                    boxSizing: 'border-box',
                                }}
                            />
                            <div style={{ borderTop: '1px solid var(--border)', margin: '0 8px' }} />
                            {/* Tag chip area */}
                            <div
                                style={{
                                    display: 'flex', flexWrap: 'wrap', gap: '6px',
                                    alignItems: 'center', cursor: 'text',
                                    padding: '6px 12px',
                                }}
                                onClick={() => tagInputRef.current?.focus()}
                            >
                                {tags.map(tag => (
                                    <span key={tag} style={{
                                        display: 'inline-flex', alignItems: 'center', gap: '4px',
                                        padding: '2px 8px', borderRadius: '4px',
                                        background: 'var(--blue-light)', color: 'var(--blue)',
                                        fontSize: '12px', fontWeight: 600, whiteSpace: 'nowrap',
                                    }}>
                                        #{tag}
                                        <button
                                            type="button"
                                            onClick={e => { e.stopPropagation(); removeTag(tag) }}
                                            aria-label={`Remove tag ${tag}`}
                                            style={{
                                                background: 'none', border: 'none', cursor: 'pointer',
                                                color: 'var(--blue)', fontWeight: 700, padding: '0 2px',
                                                lineHeight: 1, fontSize: '14px',
                                            }}
                                        >×</button>
                                    </span>
                                ))}
                                <input
                                    ref={tagInputRef}
                                    id="evt-tags"
                                    type="text"
                                    value={tagInput}
                                    onChange={e => setTagInput(e.target.value)}
                                    onKeyDown={handleTagKeyDown}
                                    onBlur={commitTagInput}
                                    placeholder={tags.length === 0 ? t('event.tagPlaceholder') : ''}
                                    style={{
                                        border: 'none', outline: 'none', background: 'transparent',
                                        fontSize: '13px', flex: '1 1 120px', minWidth: '80px',
                                        color: 'var(--text-muted)',
                                    }}
                                />
                            </div>
                        </div>
                    </div>

                    <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '14px' }}>
                        <div className="form-group">
                            <label className="form-label" htmlFor="evt-start-date">{t('event.fieldStartDate')} *</label>
                            <input
                                id="evt-start-date"
                                className="input"
                                type="date"
                                name="startDate"
                                value={form.startDate}
                                onChange={handleChange}
                                required
                                min={todayIso}
                                lang={lang === 'de' ? 'de-DE' : 'en-US'}
                            />
                        </div>
                        <div className="form-group">
                            <label className="form-label" htmlFor="evt-start-time">{t('event.fieldStartTime')} *</label>
                            <input
                                id="evt-start-time"
                                className="input"
                                type="text"
                                inputMode={use12h ? 'text' : 'numeric'}
                                name="startTime"
                                value={form.startTime}
                                onChange={handleChange}
                                placeholder={startTimePlaceholder}
                                maxLength={use12h ? 8 : 5}
                            />
                        </div>
                    </div>

                    <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '14px' }}>
                        <div className="form-group" style={{ marginBottom: 0 }}>
                            <label className="form-label" htmlFor="evt-end-date">
                                {t('event.fieldEndDate')}{' '}
                                <span style={{ color: 'var(--text-muted)', fontWeight: 400 }}>{t('event.fieldOptional')}</span>
                            </label>
                            <input
                                id="evt-end-date"
                                className="input"
                                type="date"
                                name="endDate"
                                value={form.endDate}
                                onChange={handleChange}
                                min={form.startDate || todayIso}
                                lang={lang === 'de' ? 'de-DE' : 'en-US'}
                            />
                        </div>
                        <div className="form-group" style={{ marginBottom: 0 }}>
                            <label className="form-label" htmlFor="evt-end-time">{t('event.fieldEndTime')} *</label>
                            <input
                                id="evt-end-time"
                                className="input"
                                type="text"
                                inputMode={use12h ? 'text' : 'numeric'}
                                name="endTime"
                                value={form.endTime}
                                onChange={handleChange}
                                placeholder={endTimePlaceholder}
                                maxLength={use12h ? 8 : 5}
                            />
                        </div>
                    </div>

                    {error && <p className="modal-error" style={{ marginTop: '16px' }}>{error}</p>}

                    <div className="modal-footer">
                        <button type="button" className="btn btn-secondary" onClick={onClose}>
                            {t('event.cancel')}
                        </button>
                        <button type="submit" className="btn btn-primary" disabled={submitting}>
                            {submitting ? t('event.creating') : t('event.create')}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    )
}
