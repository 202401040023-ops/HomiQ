
import { Link } from 'react-router-dom'
import Navbar from '../../../components/layout/Navbar'
import Footer from '../../../components/layout/Footer'
import HeroSection from '../components/HeroSection'
import ServiceCategories from '../components/ServiceCategories'
import HowItWorks from '../components/HowItWorks'
import '../styles/home.css'

function HomePage() {
  return (
    <>
      <Navbar />
      <main>
        <HeroSection />
        <ServiceCategories />
        <section className="home-benefits" id="why-homiq">
          <div className="home-section-intro">
            <p className="eyebrow">MADE FOR REAL LIFE</p>
            <h2>Home care, without the hassle.</h2>
            <p>Book what you need, when you need it, and keep the details close at hand.</p>
          </div>
          <div className="home-benefit-grid">
            <article className="home-benefit-card">
              <span className="home-benefit-icon">⌕</span>
              <h3>Find the right service</h3>
              <p>Browse the services currently available on HomiQ and choose what suits your home.</p>
            </article>
            <article className="home-benefit-card">
              <span className="home-benefit-icon">◷</span>
              <h3>Book on your schedule</h3>
              <p>Share your address and preferred time in a clear, guided booking flow.</p>
            </article>
            <article className="home-benefit-card">
              <span className="home-benefit-icon">✓</span>
              <h3>Track each request</h3>
              <p>See your booking status and account notifications from your customer dashboard.</p>
            </article>
          </div>
        </section>

        <section className="homiq-about" id="about">
          <div className="homiq-about-mark" aria-hidden="true">H</div>
          <div>
            <p className="eyebrow">ABOUT HOMIQ</p>
            <h2>Reliable help for the place you call home.</h2>
            <p>HomiQ brings customers and household service professionals together through a simple service discovery and booking experience.</p>
          </div>
          <Link to="/register" className="homiq-about-link">Join HomiQ <span aria-hidden="true">→</span></Link>
        </section>
        <section className="booking-cta" id="book-now">
          <div className="booking-cta-copy">
            <p className="eyebrow">A BETTER WAY TO CARE FOR HOME</p>
            <h2>More time for what matters.</h2>
            <p>Find the right help for your home, all in one place.</p>
          </div>
          <Link to="/booking" className="booking-cta-button">
            Book a Service <span aria-hidden="true">→</span>
          </Link>
        </section>
        <HowItWorks />
        <section className="home-safety">
          <div className="home-safety-mark" aria-hidden="true">H</div>
          <div>
            <p className="eyebrow">A MORE THOUGHTFUL WAY TO BOOK</p>
            <h2>Built around clarity and care.</h2>
            <p>Customer accounts are email-verified, and new service-provider accounts require administrator approval before job access.</p>
          </div>
          <Link to="/register" className="home-safety-link">Create your account <span>→</span></Link>
        </section>
      </main>
      <Footer />
    </>
  )
}

export default HomePage
