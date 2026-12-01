import { useTheme } from '../theme'

const labels = {
  light: 'Light theme',
  'semi-light': 'Dim theme',
  dark: 'Dark theme',
}

const icons = {
  light: '☀️',
  'semi-light': '🌤️',
  dark: '🌙',
}

export default function ThemeSwitcher() {
  const { theme, setTheme, themes } = useTheme()

  return (
    <div style={{ display: 'flex', gap: '6px' }}>
      {themes.map(mode => (
        <button
          key={mode}
          type="button"
          className={`btn ${theme === mode ? 'btn-primary' : 'btn-secondary'}`}
          style={{ flex: 1, justifyContent: 'center', fontSize: '13px' }}
          onClick={() => setTheme(mode)}
          aria-pressed={theme === mode}
          aria-label={labels[mode]}
          title={labels[mode]}
        >
          {icons[mode]}
        </button>
      ))}
    </div>
  )
}