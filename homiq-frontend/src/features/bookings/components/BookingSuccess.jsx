
function BookingSuccess({ booking, onBookAnother, onBack }) {
  return (
    <section
      className="booking-success"
      role="status"
      aria-live="polite"
    >
      <div className="booking-success-icon" aria-hidden="true">
        ✓
      </div>

      <p className="booking-success-eyebrow">
        BOOKING CONFIRMED
      </p>

      <h2>Your service is booked!</h2>

      <p className="booking-success-description">
        Thank you for choosing HomiQ. Your booking has
        been submitted successfully.
      </p>

      {booking?.id != null && (
        <div className="booking-success-id">
          <span>Booking ID</span>
          <strong>#{booking.id}</strong>
        </div>
      )}

      {booking?.status && (
        <div className="booking-success-status">
          <span>Current Status</span>
          <strong>{booking.status.replaceAll('_', ' ')}</strong>
        </div>
      )}

      <div className="booking-success-actions">
        <button
          type="button"
          className="booking-submit-button"
          onClick={onBookAnother}
        >
          Book Another Service
        </button>

        <button
          type="button"
          className="booking-back-button"
          onClick={onBack}
        >
          Back to Home
        </button>
      </div>
    </section>
  )
}

export default BookingSuccess
