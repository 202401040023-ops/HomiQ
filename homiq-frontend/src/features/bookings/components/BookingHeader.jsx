
function BookingHeader({ onBack }) {
  return (
    <header className="booking-intro">
      <button
        className="booking-back-button"
        type="button"
        onClick={onBack}
      >
        ← Back to Home
      </button>

      <span className="booking-eyebrow">
        HOMIQ HOME SERVICES
      </span>

      <h1>
        Your home,
        <br />
        <span>our care.</span>
      </h1>

      <p>
        Book trusted professionals for your home.
        Choose a service, select a convenient time,
        and let HomiQ take care of the rest.
      </p>

      <div className="booking-benefits">
        <div className="booking-benefit">
          <div className="booking-benefit-icon">🏠</div>
          <div>
            <h3>Home Services</h3>
            <p>Choose from available service categories.</p>
          </div>
        </div>

        <div className="booking-benefit">
          <div className="booking-benefit-icon">📅</div>
          <div>
            <h3>Flexible Scheduling</h3>
            <p>Select your preferred date and time.</p>
          </div>
        </div>

        <div className="booking-benefit">
          <div className="booking-benefit-icon">✓</div>
          <div>
            <h3>Easy Booking</h3>
            <p>Submit your details in a few simple steps.</p>
          </div>
        </div>
      </div>
    </header>
  )
}

export default BookingHeader
