import { createContext, useContext, useState, useEffect } from 'react'

const THEMES = ['light', 'semi-light', 'dark']
const ThemeContext = createContext(null)

function getInitialTheme() {
    const stored = localStorage.getItem('theme')
    if (THEMES.includes(stored)) return stored
    // Fallback:
    return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'
}

export function ThemeProvider({ children }) {
    const [theme, setTheme] = useState(getInitialTheme)

    useEffect(() => {
        localStorage.setItem('theme', theme)
        document.documentElement.setAttribute('data-theme', theme)
    }, [theme])

    return (
        <ThemeContext.Provider value={{ theme, setTheme, themes: THEMES }}>
            {children}
        </ThemeContext.Provider>
    )
}

export const useTheme = () => useContext(ThemeContext)