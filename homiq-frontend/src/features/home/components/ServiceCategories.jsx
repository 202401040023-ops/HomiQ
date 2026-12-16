import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import Cleaning from '../../../assets/Cleaning.png'
import Plumbing from '../../../assets/Plumbing.png'
import Electrician from '../../../assets/Electrician.png'
import Carpentry from '../../../assets/Carpentry.png'
import Painting from '../../../assets/Painting.png'
import HomeSalon from '../../../assets/Home Salon.png'
import HomeInterior from '../../../assets/home-interior.png'
import { getServiceCategories } from '../services/categoryService'

const knownServices = [
  { match: 'clean', image: Cleaning, description: 'Keep your home fresh, clean and beautiful.', tag: 'Popular' },
  { match: 'plumb', image: Plumbing, description: 'Reliable solutions for leaks and pipe repairs.' },
  { match: 'electric', image: Electrician, description: 'Professional electrical repairs and installations.' },
  { match: 'carpent', image: Carpentry, description: 'Furniture repairs and expert woodwork.' },
  { match: 'paint', image: Painting, description: 'Give your walls a fresh new look.' },
  { match: 'salon', image: HomeSalon, description: 'Personal care and beauty services at home.' },
  { match: 'interior', image: HomeInterior, description: 'Make your living space more beautiful.' },
]

function ServiceCategories() {
  const [services, setServices] = useState([])
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')

  useEffect(() => {
    let active = true
    getServiceCategories()
      .then((data) => {
        if (!active) return
        const activeCategories = Array.isArray(data) ? data.filter((item) => item.active) : []
        setServices(activeCategories.map((item) => {
          const known = knownServices.find((service) => item.name?.toLowerCase().includes(service.match))
          return {
            ...item,
            image: known?.image || HomeInterior,
            description: item.description || known?.description || 'Book a trusted professional for this service.',
            tag: known?.tag,
          }
        }))
      })
      .catch(() => {
        if (active) setLoadError('Services are temporarily unavailable. Please try again shortly.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])

  return (
    <section className="homiq-services" id="services">
      <div className="homiq-services-container">
        <div className="homiq-services-heading">
          <div>
            <span className="homiq-section-tag">OUR SERVICES</span>
            <h2>Everything your home<br /><span>needs, in one place.</span></h2>
            <p>Explore our available home services and find the right professional for every need.</p>
          </div>
          <Link to="/booking" className="homiq-view-all">View All Services →</Link>
        </div>

        {loading ? <p className="homiq-services-feedback" role="status">Loading available services…</p> : null}
        {loadError ? <p className="homiq-services-feedback" role="alert">{loadError}</p> : null}
        {!loading && !loadError && services.length === 0 ? <p className="homiq-services-feedback">No services are currently available. Please check back soon.</p> : null}

        <div className="homiq-service-grid">
          {services.map((service) => (
            <Link to={`/booking?categoryId=${encodeURIComponent(service.id)}`} className="homiq-service-card" key={service.id}>
              <div className="homiq-service-image">
                <img src={service.image} alt={service.name} loading="lazy" />
                {service.tag && <span className="homiq-service-tag">{service.tag}</span>}
                <span className="homiq-service-arrow" aria-hidden="true">↗</span>
              </div>
              <div className="homiq-service-info">
                <h3>{service.name}</h3>
                <p>{service.description}</p>
                <span className="homiq-service-link">Book Service <span aria-hidden="true">→</span></span>
              </div>
            </Link>
          ))}
        </div>
      </div>
    </section>
  )
}

export default ServiceCategories
