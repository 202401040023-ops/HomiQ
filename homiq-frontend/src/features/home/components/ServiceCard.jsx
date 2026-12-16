
import { Link } from 'react-router-dom'

function ServiceCard({ icon, name, description, categoryId }) {
  return (
    <article className="service-card">
      <div className="service-card-top">
        <div className="service-icon" aria-hidden="true">
          {icon}
        </div>

        <span className="service-card-arrow" aria-hidden="true">
          ↗
        </span>
      </div>

      <div className="service-card-content">
        <h3>{name}</h3>
        <p>{description}</p>
      </div>

      <Link to={`/booking?categoryId=${categoryId}`} className="service-link">
        <span>Explore service</span>
        <span className="service-link-arrow" aria-hidden="true">
          →
        </span>
      </Link>
    </article>
  )
}

export default ServiceCard
