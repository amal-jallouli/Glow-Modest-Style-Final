import React from 'react'
import ReactDOM from 'react-dom/client'
import App from './App'
import './index.css'
import { normalizeLocation } from './lib/router'

normalizeLocation()

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>,
)
