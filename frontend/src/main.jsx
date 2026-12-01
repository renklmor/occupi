import React from 'react'
import ReactDOM from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import App from './App.jsx'
import { Languages } from './translations.jsx'
import './styles/index.css'
import { ThemeProvider } from './theme.jsx'

ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <BrowserRouter>
      <ThemeProvider>
        <Languages>
          <App />
        </Languages>
      </ThemeProvider>
    </BrowserRouter>
  </React.StrictMode>,
)
