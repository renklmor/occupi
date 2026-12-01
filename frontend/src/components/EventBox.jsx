import { useState, useEffect } from 'react'
import { fetchRoomEvents, createRoomEvent, deleteRoomEvent, fetchSystemStatus, isAdmin } from '../services/api'
import { useFakeData } from '../App'
import { useT } from '../translations'
import NewEventModal from './NewEventModal'

/**
 * Replaces the Events card on the RoomDetail page.
 * Shows a month calendar on the left and a per-day event list on the right.
 *
 * Props:
 *   building  – full building name (passed through to fetchRoomEvents)
 *   roomName  – room name used to fetch / create events
 */
export default function EventBox({ building, roomName, refreshKey = 0 }) {
    const { fakeMode } = useFakeData()
    const { t, lang } = useT()
    const locale = lang === 'de' ? 'de-CH' : 'en-GB'

    // Locale-aware month names and weekday abbreviations
    const MONTH_NAMES = Array.from({ length: 12 }, (_, i) =>
        new Date(2000, i, 1).toLocaleDateString(locale, { month: 'long' })
    )
    const WEEKDAYS = Array.from({ length: 7 }, (_, i) =>
        new Date(2000, 0, 3 + i).toLocaleDateString(locale, { weekday: 'short' }).replace('.', '')
    )

    const today = new Date()
    const [viewYear, setViewYear] = useState(today.getFullYear())
    const [viewMonth, setViewMonth] = useState(today.getMonth()) // 0-based
    const [selectedDay, setSelectedDay] = useState({              // default to today
        year: today.getFullYear(), month: today.getMonth(), day: today.getDate(),
    })
    const [events, setEvents] = useState([])
    const [loading, setLoading] = useState(true)
    const [loadError, setLoadError] = useState(null)
    const [showModal, setShowModal] = useState(false)
    const [showWarning, setShowWarning] = useState(false)
    const [eventVisibleMonths, setEventVisibleMonths] = useState(3)
    const [deletingId, setDeletingId] = useState(null)
    const admin = isAdmin()

    useEffect(() => {
        loadEvents()
    }, [building, roomName, refreshKey, eventVisibleMonths])

    useEffect(() => {
        let cancelled = false
        fetchSystemStatus()
            .then(status => {
                if (cancelled) return
                const months = Number(status?.eventVisibleMonths)
                setEventVisibleMonths(Number.isFinite(months) && months >= 1 ? Math.min(months, 12) : 3)
            })
            .catch(() => {
                if (!cancelled) setEventVisibleMonths(3)
            })
        return () => { cancelled = true }
    }, [])

    useEffect(() => {
        const maxVisibleMonth = new Date(today.getFullYear(), today.getMonth() + eventVisibleMonths - 1, 1)
        const currentViewMonth = new Date(viewYear, viewMonth, 1)
        if (currentViewMonth > maxVisibleMonth) {
            setViewYear(maxVisibleMonth.getFullYear())
            setViewMonth(maxVisibleMonth.getMonth())
            setSelectedDay({
                year: maxVisibleMonth.getFullYear(),
                month: maxVisibleMonth.getMonth(),
                day: 1,
            })
        }
    }, [eventVisibleMonths, viewYear, viewMonth])

    async function loadEvents() {
        try {
            setLoading(true)
            setLoadError(null)
            const data = await fetchRoomEvents(building, roomName)
            const sorted = Array.isArray(data)
                ? [...data].sort((a, b) => new Date(a.startDate) - new Date(b.startDate))
                : []
            setEvents(sorted)

            // If no events fall on today, jump the calendar and selection to the
            // first visible event's date so the user sees their events immediately.
            const todayStart = new Date(today.getFullYear(), today.getMonth(), today.getDate())
            const todayEnd   = new Date(today.getFullYear(), today.getMonth(), today.getDate(), 23, 59, 59, 999)
            const visibleWindowEnd = new Date(today.getFullYear(), today.getMonth() + eventVisibleMonths, 0, 23, 59, 59, 999)
            const hasEventToday = sorted.some(e => new Date(e.startDate) <= todayEnd && new Date(e.endDate) >= todayStart)
            const firstVisibleEvent = sorted.find(e => new Date(e.startDate) <= visibleWindowEnd && new Date(e.endDate) >= todayStart)
            if (!hasEventToday && firstVisibleEvent) {
                const first = new Date(firstVisibleEvent.startDate)
                const y = first.getFullYear()
                const m = first.getMonth()
                const d = first.getDate()
                setViewYear(y)
                setViewMonth(m)
                setSelectedDay({ year: y, month: m, day: d })
            }
        } catch (err) {
            setEvents([])
            setLoadError(err.message ?? 'Failed to load events')
        } finally {
            setLoading(false)
        }
    }

    async function handleCreateEvent(payload) {
        await createRoomEvent(roomName, payload)
        setShowModal(false)
        await loadEvents()
    }

    async function handleDeleteEvent(event) {
        if (!event?.id) return
        if (!window.confirm(t('room.confirmDeleteEvent', { title: event.title }))) return

        try {
            setDeletingId(event.id)
            setLoadError(null)
            await deleteRoomEvent(roomName, event.id)
            await loadEvents()
        } catch (err) {
            setLoadError(err.message ?? 'Failed to delete event')
        } finally {
            setDeletingId(null)
        }
    }

    // ── Calendar helpers ──────────────────────────────────────────
    const firstOfMonth = new Date(viewYear, viewMonth, 1)
    const daysInMonth = new Date(viewYear, viewMonth + 1, 0).getDate()
    // Convert JS Sunday=0 to Monday=0 grid offset
    const startOffset = (firstOfMonth.getDay() + 6) % 7

    const isCurrentMonthView =
        viewYear === today.getFullYear() && viewMonth === today.getMonth()

    // Total visible months include the current month.
    const maxDate = new Date(today.getFullYear(), today.getMonth() + eventVisibleMonths - 1, 1)
    const isMaxMonthView = firstOfMonth >= maxDate

    function goToPrevMonth() {
        if (isCurrentMonthView) return
        if (viewMonth === 0) {
            setViewMonth(11)
            setViewYear(y => y - 1)
        } else {
            setViewMonth(m => m - 1)
        }
    }

    function goToNextMonth() {
        if (isMaxMonthView) return
        if (viewMonth === 11) {
            setViewMonth(0)
            setViewYear(y => y + 1)
        } else {
            setViewMonth(m => m + 1)
        }
    }

    /** True when at least one event spans the given calendar day. */
    function dayHasEvent(d) {
        const dayStart = new Date(viewYear, viewMonth, d)
        const dayEnd   = new Date(viewYear, viewMonth, d, 23, 59, 59, 999)
        return events.some(e => {
            const start = new Date(e.startDate)
            const end   = new Date(e.endDate)
            return start <= dayEnd && end >= dayStart
        })
    }

    function isToday(d) {
        return (
            viewYear  === today.getFullYear() &&
            viewMonth === today.getMonth() &&
            d         === today.getDate()
        )
    }

    function isSelected(d) {
        return (
            selectedDay !== null &&
            selectedDay.year  === viewYear &&
            selectedDay.month === viewMonth &&
            selectedDay.day   === d
        )
    }

    // ── Events for the selected day ───────────────────────────────
    const eventsForSelected = selectedDay
        ? events.filter(e => {
              const s = new Date(selectedDay.year, selectedDay.month, selectedDay.day)
              const t = new Date(selectedDay.year, selectedDay.month, selectedDay.day, 23, 59, 59, 999)
              const start = new Date(e.startDate)
              const end   = new Date(e.endDate)
              return start <= t && end >= s
          })
        : []

    // Indices in eventsForSelected that overlap with at least one other event.
    // Two events overlap when their time ranges intersect: A.start < B.end && B.start < A.end.
    const overlappingIndices = (() => {
        const result = new Set()
        for (let i = 0; i < eventsForSelected.length; i++) {
            for (let j = i + 1; j < eventsForSelected.length; j++) {
                const a = eventsForSelected[i]
                const b = eventsForSelected[j]
                if (new Date(a.startDate) < new Date(b.endDate) &&
                    new Date(b.startDate) < new Date(a.endDate)) {
                    result.add(i)
                    result.add(j)
                }
            }
        }
        return result
    })()

    function formatEventRange(start, end) {
        const s = new Date(start)
        const e = new Date(end)
        const sDay = s.toLocaleDateString(locale, { weekday: 'short' })
        const sDate = s.toLocaleDateString(locale, { day: '2-digit', month: '2-digit', year: 'numeric' })
        const timeOpts = { hour: '2-digit', minute: '2-digit', hour12: lang !== 'de' }
        const st = s.toLocaleTimeString(locale, timeOpts)
        const et = e.toLocaleTimeString(locale, timeOpts)
        const sameDay = s.getFullYear() === e.getFullYear()
            && s.getMonth() === e.getMonth()
            && s.getDate() === e.getDate()
        if (sameDay) {
            return `${sDay}, ${sDate}, ${st}–${et}`
        }
        const eDay = e.toLocaleDateString(locale, { weekday: 'short' })
        const eDate = e.toLocaleDateString(locale, { day: '2-digit', month: '2-digit', year: 'numeric' })
        return `${sDay}, ${sDate}, ${st} – ${eDay}, ${eDate}, ${et}`
    }

    return (
        <div className="card">
            <div className="card-header">
                <h3 className="card-title">{t('room.events')}</h3>
                <span style={{ color: 'var(--text-muted)', fontSize: '14px' }}>
                    {loading ? '…' : `${events.length} ${t('room.scheduled')}`}
                </span>
            </div>

            <div className="event-box-layout">
                {/* ── Left: Calendar ── */}
                <div className="event-calendar">
                    <div className="event-calendar-nav">
                        <button
                            className="event-calendar-nav-btn"
                            onClick={goToPrevMonth}
                            disabled={isCurrentMonthView}
                            aria-label={t('room.previousMonth')}
                        >
                            ‹
                        </button>
                        <span className="event-calendar-month">
                            {MONTH_NAMES[viewMonth]} {viewYear}
                        </span>
                        <button
                            className="event-calendar-nav-btn"
                            onClick={goToNextMonth}
                            disabled={isMaxMonthView}
                            aria-label={t('room.nextMonth')}
                        >
                            ›
                        </button>
                    </div>

                    <div className="event-calendar-grid">
                        {WEEKDAYS.map(d => (
                            <div key={d} className="event-calendar-weekday">{d}</div>
                        ))}

                        {Array.from({ length: startOffset }, (_, i) => (
                            <div key={`pad-${i}`} />
                        ))}

                        {Array.from({ length: daysInMonth }, (_, i) => {
                            const d        = i + 1
                            const hasEvent = dayHasEvent(d)
                            const selected = isSelected(d)
                            const todayDay = isToday(d)

                            const classes = [
                                'event-calendar-day',
                                hasEvent ? 'has-event' : '',
                                selected  ? 'selected'  : '',
                                todayDay  ? 'today'     : '',
                            ].filter(Boolean).join(' ')

                            return (
                                <button
                                    key={d}
                                    className={classes}
                                    onClick={() => setSelectedDay({ year: viewYear, month: viewMonth, day: d })}
                                    aria-label={`${d} ${MONTH_NAMES[viewMonth]} ${viewYear}${hasEvent ? ', ' + t('room.hasEvents') : ''}`}
                                    aria-pressed={selected}
                                >
                                    {d}
                                </button>
                            )
                        })}
                    </div>
                </div>

                {/* ── Right: Event list + New Event button ── */}
                <div className="event-detail-panel">
                    <div className="event-detail-list" style={{ maxHeight: '300px' }}>
                        {loading ? (
                            <div style={{ display: 'flex', justifyContent: 'center', padding: '32px' }}>
                                <div className="spinner" />
                            </div>
                        ) : loadError ? (
                            <div className="empty-state" style={{ padding: '28px 0', color: 'var(--red, #c0392b)' }}>
                                <div className="empty-state-icon">⚠️</div>
                                <p>{loadError}</p>
                            </div>
                        ) : !selectedDay ? (
                            <div className="empty-state" style={{ padding: '28px 0' }}>
                                <div className="empty-state-icon">📅</div>
                                <p>{t('room.selectDate')}</p>
                            </div>
                        ) : eventsForSelected.length === 0 ? (
                            <div className="empty-state" style={{ padding: '28px 0' }}>
                                <div className="empty-state-icon">📅</div>
                                <p>{t('room.noEventsOn', { day: selectedDay.day, month: MONTH_NAMES[selectedDay.month] })}</p>
                            </div>
                        ) : (
                            eventsForSelected.map((event, idx) => {
                                const isOverlapping = overlappingIndices.has(idx)
                                return (
                                    <div key={idx} className={`event-item${isOverlapping ? ' event-item--overlap' : ''}`}>
                                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '8px' }}>
                                            <div className="event-title" style={{ marginBottom: 0 }}>{event.title}</div>
                                            <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexShrink: 0 }}>
                                                <span className="event-time">{formatEventRange(event.startDate, event.endDate)}</span>
                                                <span className={`event-sequence-badge${isOverlapping ? ' event-sequence-badge--overlap' : ''}`}>
                                                    #{idx + 1}
                                                </span>
                                            </div>
                                        </div>
                                        {isOverlapping && (
                                            <div className="event-overlap-hint">{t('room.overlapHint')}</div>
                                        )}
                                        {event.description && (
                                            <p style={{
                                                marginTop: '4px',
                                                fontSize: '12.5px',
                                                color: 'var(--text-secondary)',
                                                lineHeight: '1.5',
                                            }}>
                                                {event.description}
                                            </p>
                                        )}
                                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: '8px', gap: '8px' }}>
                                            <div style={{ display: 'flex', gap: '6px', flexWrap: 'wrap' }}>
                                                {event.tags?.map(tag => (
                                                    <span key={tag} style={{
                                                        padding: '2px 8px',
                                                        background: 'var(--blue-light)',
                                                        borderRadius: '4px',
                                                        fontSize: '11px',
                                                        color: 'var(--blue)',
                                                    }}>
                                                        #{tag}
                                                    </span>
                                                ))}
                                            </div>
                                            <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexShrink: 0 }}>
                                                {admin && event.id && (
                                                    <button
                                                        type="button"
                                                        className="event-delete-button"
                                                        disabled={deletingId === event.id}
                                                        onClick={() => void handleDeleteEvent(event)}
                                                    >
                                                        {deletingId === event.id ? t('room.deletingEvent') : t('room.deleteEvent')}
                                                    </button>
                                                )}
                                                <a
                                                    href="mailto:occupi@example.com"
                                                    style={{
                                                        flexShrink: 0,
                                                        padding: '3px 10px',
                                                        borderRadius: '4px',
                                                        background: 'var(--blue-light)',
                                                        color: 'var(--blue)',
                                                        fontSize: '12px',
                                                        fontWeight: 600,
                                                        textDecoration: 'none',
                                                    }}
                                                >
                                                    {t('room.contactOrganizer')}
                                                </a>
                                            </div>
                                        </div>
                                    </div>
                                )
                            })
                        )}
                    </div>

                    <div style={{ display: 'flex', justifyContent: 'flex-end', alignItems: 'center', gap: '8px', paddingTop: '16px' }}>
                        <button
                            className="btn-info-hint"
                            onClick={() => setShowWarning(true)}
                            aria-label="Content guidelines"
                            title="Content guidelines"
                        >
                            i
                        </button>
                        <button className="btn btn-primary" onClick={() => setShowModal(true)}>
                            {t('room.newEvent')}
                        </button>
                    </div>
                </div>
            </div>

            {showModal && (
                <NewEventModal
                    onClose={() => setShowModal(false)}
                    onSubmit={handleCreateEvent}
                    initialDate={selectedDay
                        ? `${selectedDay.year}-${String(selectedDay.month + 1).padStart(2, '0')}-${String(selectedDay.day).padStart(2, '0')}`
                        : ''
                    }
                />
            )}

            {showWarning && (
                <div
                    className="modal-overlay"
                    onClick={() => setShowWarning(false)}
                >
                    <div
                        className="modal"
                        role="dialog"
                        aria-modal="true"
                        style={{ maxWidth: '420px' }}
                        onClick={e => e.stopPropagation()}
                    >
                        <div className="modal-header">
                            <h3 className="modal-title">{t('room.contentGuidelines')}</h3>
                            <button className="modal-close" onClick={() => setShowWarning(false)} aria-label="Close">×</button>
                        </div>
                        <p style={{ fontSize: '14px', color: 'var(--text-secondary)', lineHeight: '1.6' }}>
                            {t('room.contentGuidelinesText')}
                        </p>
                    </div>
                </div>
            )}
        </div>
    )
}
