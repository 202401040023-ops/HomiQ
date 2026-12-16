import { useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import NotificationBell from '../../features/notification/NotificationBell'

function Navbar() {
  const [menuOpen, setMenuOpen] = useState(false)
  const location = useLocation()
  const isSignedIn = Boolean(sessionStorage.getItem('homiqAccessToken'))

  const closeMenu = () => setMenuOpen(false)

  return (
    <header className="navbar">
      <div className="navbar-container">

        <Link
          to="/"
          className="navbar-logo"
          onClick={closeMenu}
        >
          <span className="navbar-logo-icon">
            <svg viewBox="0 0 32 32" fill="none" aria-hidden="true">
              <path
                d="M5.4 12.7 16 4l10.6 8.7V29H5.4V12.7Z"
                fill="#142B45"
              />
              <path
                d="M2.2 14 16 2.8 29.8 14"
                stroke="#0F9D91"
                strokeWidth="3.4"
                strokeLinejoin="round"
                strokeLinecap="round"
              />
              <path
                d="m16 24.4-6.4-6.1a4.2 4.2 0 0 1 5.94-5.94l.46.46.46-.46a4.2 4.2 0 0 1 5.94 5.94L16 24.4Z"
                fill="#0F9D91"
              />
            </svg>
          </span>

          <span className="navbar-brand">
            Homi<span>Q</span>
          </span>
        </Link>

        <button
          className="navbar-menu-toggle"
          type="button"
          aria-label="Toggle menu"
          aria-expanded={menuOpen}
          onClick={() => setMenuOpen(!menuOpen)}
        >
          {menuOpen ? '✕' : '☰'}
        </button>

        <nav className={`navbar-links ${menuOpen ? 'menu-open' : ''}`} data-route={location.pathname}>
          <Link to="/" onClick={closeMenu}>Home</Link>
          <a href="/#services" onClick={closeMenu}>Services</a>
          <a href="/#how-it-works" onClick={closeMenu}>
            How It Works
          </a>
          <a href="/#about" onClick={closeMenu}>About Us</a>
          <a href="/#contact" onClick={closeMenu}>Contact</a>

          {isSignedIn && <div className="navbar-notification" onClick={closeMenu}>
            <NotificationBell />
          </div>}

          <Link to="/login" onClick={closeMenu} aria-label="Choose a login account">
            Login
          </Link>

          <Link to="/register" onClick={closeMenu} aria-label="Get started with HomiQ">
            Get Started
          </Link>
        </nav>
      </div>
    </header>
  )
}

export default Navbar
