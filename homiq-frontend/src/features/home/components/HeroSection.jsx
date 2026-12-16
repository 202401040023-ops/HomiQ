import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import homeInterior from '../../../assets/home-interior.png'

function HeroSection() {
  const [service, setService] = useState('')
  const navigate = useNavigate()

  const handleSearch = (e) => {
    e.preventDefault()

    if (service.trim()) {
      navigate(`/booking?service=${encodeURIComponent(service.trim())}`)
    } else {
      navigate('/booking')
    }
  }

  return (
    <section className="homiq-hero">
      <div className="homiq-hero-inner">

        <div className="homiq-hero-content">
          <span className="homiq-hero-tag">
            ✦ YOUR HOME, OUR CARE
          </span>

          <h1>
            A happier home
            <br />
            starts with <span>HomiQ.</span>
          </h1>

          <p className="homiq-hero-description">
            From everyday cleaning to essential home repairs,
            find trusted professionals for all your home needs.
          </p>

          <form className="homiq-search" onSubmit={handleSearch}>
            <span className="search-icon">⌕</span>

            <input
              type="text"
              placeholder="What service do you need?"
              value={service}
              onChange={(e) => setService(e.target.value)}
            />

            <button type="submit">
              Explore Services →
            </button>
          </form>

          <div className="homiq-trust-points">
            <span>✓ Easy Booking</span>
            <span>✓ Verified Providers</span>
            <span>✓ Convenient Home Services</span>
          </div>
        </div>

        <div className="homiq-hero-visual">
          <img
            src={homeInterior}
            alt="Beautiful and comfortable home interior"
            className="homiq-hero-image"
          />

          <div className="homiq-floating-card">
            <span className="floating-check">✓</span>
            <div>
              <strong>Home care made easy</strong>
              <p>Everything your home needs</p>
            </div>
          </div>

          <div className="homiq-image-decoration" />
        </div>

      </div>
    </section>
  )
}

export default HeroSection