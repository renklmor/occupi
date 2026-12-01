import { use } from 'react'
import { useEffect, useMemo, useRef, useState } from 'react'

// --- Tunables -------------------------------------------------------------
const TRIGGER_RADIUS = 100   // px: cursor distance at which the student flees
const FORBIDDEN_BUFFER = 32  // px: extra padding around the login card

const TABLE_W = 260
const TABLE_H = 40
const CHAIR = 20
const CHAIR_GAP = 4          // gap between chair and table edge
const PER_SIDE = 4           // chairs per long side of a table
const ROW_GAP = 170          // vertical distance between table rows
const COL_GAP = 90           // horizontal distance between tables

// --- Layout ---------------------------------------------------------------
function generateLayout(width, height) {
    const colStep = TABLE_W + COL_GAP
    const cols = Math.max(1, Math.floor((width + COL_GAP) / colStep))
    const rows = Math.max(1, Math.floor(height / ROW_GAP))

    const gridW = cols * colStep - COL_GAP
    const gridH = rows * ROW_GAP

    const ox = (width - gridW) / 2
    const oy = (height - gridH) / 2 + (ROW_GAP - TABLE_H) / 2

    const tables = []
    const seats = []

    for (let r = 0; r < rows; r++) {
        for (let c = 0; c < cols; c++) {
            const tx = ox + c * colStep
            const ty = oy + r * ROW_GAP
            tables.push({ x: tx, y: ty })

            for (let s = 0; s < PER_SIDE; s++) {
                const cx = tx + (s + 0.5) * (TABLE_W / PER_SIDE)
                // chair above the table
                seats.push({ cx, cy: ty - CHAIR_GAP - CHAIR / 2 })
                // chair below the table
                seats.push({ cx, cy: ty + TABLE_H + CHAIR_GAP + CHAIR / 2 })
            }
        }
    }

    return { tables, seats }
}

function inForbidden(x, y, fb) {
    return !!fb && x >= fb.left && x <= fb.right && y >= fb.top && y <= fb.bottom
}

// --- Component ------------------------------------------------------------
export default function LibraryBackground({ cardEl }) {
    const [size, setSize] = useState(() => ({
        w: typeof window !== 'undefined' ? window.innerWidth : 1280,
        h: typeof window !== 'undefined' ? window.innerHeight : 800,
    }))
    const [forbidden, setForbidden] = useState(null)
    const [studentIdx, setStudentIdx] = useState(0)
    const enabledRef = useRef(true)

    // Live mirrors of state for the (single, stable) mousemove listener.
    // Lets us register the listener once on mount instead of re-attaching
    // it on every student move / layout change.
    const studentIdxRef = useRef(studentIdx)
    const validIndicesRef = useRef([])
    const seatsRef = useRef([])

    // Disable the cahse on "touch-only" devices
    useEffect(() => {
        if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') return
        const mq = window.matchMedia('(hover: hover) and (pointer: fine)')
        enabledRef.current = mq.matches
        const onChange = e => { enabledRef.current = e.matches }
        mq.addEventListener?.('change', onChange)
        return () => mq.removeEventListener?.('change', onChange)
    }, [])

    // Track viewport size
    useEffect(() => {
        function onResize() {
            setSize({ w: window.innerWidth, h: window.innerHeight })
        }
        window.addEventListener('resize', onResize)
        return () => window.removeEventListener('resize', onResize)
    }, [])

    // Track the login card's bounding rect (re-measure on resize / card size change)
    useEffect(() => {
        if (!cardEl) {
            setForbidden(null)
            return
        }
        function update() {
            const r = cardEl.getBoundingClientRect()
            setForbidden({
                left: r.left - FORBIDDEN_BUFFER,
                right: r.right + FORBIDDEN_BUFFER,
                top: r.top - FORBIDDEN_BUFFER,
                bottom: r.bottom + FORBIDDEN_BUFFER,
            })
        }
        update()
        const ro = new ResizeObserver(update)
        ro.observe(cardEl)
        window.addEventListener('resize', update)
        return () => {
            ro.disconnect()
            window.removeEventListener('resize', update)
        }
    }, [cardEl])

    const layout = useMemo(() => generateLayout(size.w, size.h), [size.w, size.h])

    const validIndices = useMemo(() => {
        const out = []
        for (let i = 0; i < layout.seats.length; i++) {
            const s = layout.seats[i]
            if (!inForbidden(s.cx, s.cy, forbidden)) out.push(i)
        }
        return out
    }, [layout, forbidden])

    // Make sure the student always sits on a valid seat after layout/forbidden changes
    useEffect(() => {
        if (validIndices.length === 0) return
        if (!validIndices.includes(studentIdx)) {
            setStudentIdx(validIndices[Math.floor(Math.random() * validIndices.length)])
        }
    }, [validIndices, studentIdx])

    useEffect(() => { studentIdxRef.current = studentIdx }, [studentIdx])
    useEffect(() => { validIndicesRef.current = validIndices }, [validIndices])
    useEffect(() => { seatsRef.current = layout.seats }, [layout])

    // The chase: register ONCE on mount, read live state via refs.

    useEffect(() => {
        function onMove(e) {
            if (!enabledRef.current) return
            const seats = seatsRef.current
            const valid = validIndicesRef.current
            const idx = studentIdxRef.current
            const seat = seats[idx]
            if (!seat) return

            const r2 = TRIGGER_RADIUS * TRIGGER_RADIUS
            const dx = e.clientX - seat.cx
            const dy = e.clientY - seat.cy
            if (dx * dx + dy * dy >= r2) return

            // Build the pool of escape seats. Exclude:
            //   (a) the current seat, and
            //   (b) any seat that itself lies within the cursor's trigger radius —
            //       otherwise the student teleports next to the cursor and has to
            //       flee again on the next mousemove tick (chain-flee).
            const safe = []
            for (const j of valid) {
                if (j === idx) continue
                const sj = seats[j]
                const sdx = e.clientX - sj.cx
                const sdy = e.clientY - sj.cy
                if (sdx * sdx + sdy * sdy >= r2) safe.push(j)
            }

            // If every alternative seat is inside the cursor's radius (dense layout,
            // very small viewport), fall back to any non-current valid seat so the
            // student still visibly moves. If even that pool is empty (only one
            // valid seat exists at all), do nothing — avoids a no-op state update.
            const pool = safe.length > 0
                ? safe
                : valid.filter(j => j !== idx)
            if (pool.length === 0) return

            setStudentIdx(pool[Math.floor(Math.random() * pool.length)])
        }
        window.addEventListener('mousemove', onMove)
        return () => window.removeEventListener('mousemove', onMove)
    }, [])

    const studentSeat = layout.seats[studentIdx]
    const studentVisible = studentSeat && validIndices.includes(studentIdx)

    return (
        <svg
            className="library-bg"
            width={size.w}
            height={size.h}
            viewBox={`0 0 ${size.w} ${size.h}`}
            shapeRendering="crispEdges"
            aria-hidden="true"
        >
            {/* Tables */}
            {layout.tables.map((t, i) => (
                <rect
                    key={`t-${i}`}
                    x={t.x}
                    y={t.y}
                    width={TABLE_W}
                    height={TABLE_H}
                    rx={3}
                    fill="var(--library-table)"
                    stroke="var(--library-table-edge)"
                    strokeWidth="1"
                />
            ))}
            {/* Chairs */}
            {layout.seats.map((s, i) => (
                <rect
                    key={`c-${i}`}
                    x={s.cx - CHAIR / 2}
                    y={s.cy - CHAIR / 2}
                    width={CHAIR}
                    height={CHAIR}
                    rx={2}
                    fill="var(--library-chair)"
                    stroke="var(--library-chair-edge)"
                    strokeWidth="1"
                />
            ))}
            {/* The fleeing student */}
            {studentVisible && <PixelStudent cx={studentSeat.cx} cy={studentSeat.cy} />}
        </svg>
    )
}


// --- Pixel art student ----------------------------------------------------
const PIXEL = 3 // SVG units per "pixel" — student ends up 30x42 SVG units

const SHEET = (() => {
    const HAIR = 'var(--library-student-hair)'
    const SKIN = 'var(--library-student-skin)'
    const SHIRT = 'var(--library-student-shirt)'
    const PANTS = 'var(--library-student-pants)'
    const SHOES = 'var(--library-student-shoes)'
    const EYE = 'var(--library-student-eye)'
    const _ = null
    return [
        [_, _, HAIR, HAIR, HAIR, HAIR, HAIR, HAIR, _, _],
        [_, HAIR, HAIR, HAIR, HAIR, HAIR, HAIR, HAIR, HAIR, _],
        [_, HAIR, HAIR, HAIR, HAIR, HAIR, HAIR, HAIR, HAIR, _],
        [_, HAIR, SKIN, SKIN, SKIN, SKIN, SKIN, SKIN, HAIR, _],
        [_, HAIR, SKIN, EYE, SKIN, SKIN, EYE, SKIN, HAIR, _],
        [_, _, SKIN, SKIN, SKIN, SKIN, SKIN, SKIN, _, _],
        [_, _, SKIN, SKIN, SKIN, SKIN, SKIN, SKIN, _, _],
        [_, SHIRT, SHIRT, SHIRT, SHIRT, SHIRT, SHIRT, SHIRT, SHIRT, _],
        [SHIRT, SHIRT, SHIRT, SHIRT, SHIRT, SHIRT, SHIRT, SHIRT, SHIRT, SHIRT],
        [SHIRT, SHIRT, SHIRT, SHIRT, SHIRT, SHIRT, SHIRT, SHIRT, SHIRT, SHIRT],
        [_, SHIRT, SHIRT, SHIRT, SHIRT, SHIRT, SHIRT, SHIRT, SHIRT, _],
        [_, _, PANTS, PANTS, _, _, PANTS, PANTS, _, _],
        [_, _, PANTS, PANTS, _, _, PANTS, PANTS, _, _],
        [_, _, SHOES, SHOES, _, _, SHOES, SHOES, _, _],
    ]
})()

function PixelStudent({ cx, cy }) {
    const W = SHEET[0].length
    const H = SHEET.length
    const ox = cx - (W * PIXEL) / 2
    const oy = cy - (H * PIXEL) / 2
    return (
        <g>
            {SHEET.flatMap((row, r) =>
                row.map((color, c) =>
                    color ? (
                        <rect
                            key={`${r}-${c}`}
                            x={ox + c * PIXEL}
                            y={oy + r * PIXEL}
                            width={PIXEL}
                            height={PIXEL}
                            fill={color}
                        />
                    ) : null
                )
            )}
        </g>
    )
}