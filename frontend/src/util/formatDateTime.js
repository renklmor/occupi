/**
 * Formats a date/time string (ISO 8601 or LocalDateTime) into the Swiss locale
 * format:  dd.MM.yyyy, HH:mm
 *
 * @param {string|null|undefined} dateStr
 * @returns {string}
 */
export function formatDateTime(dateStr) {
    if (!dateStr) return ''
    return new Date(dateStr).toLocaleString('de-CH', {
        day: '2-digit', month: '2-digit', year: 'numeric',
        hour: '2-digit', minute: '2-digit',
    })
}
