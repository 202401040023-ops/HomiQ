
import { useEffect, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import authService from '../../auth/services/authService'
import api from '../../../services/api'
import BookingForm from '../components/BookingForm'
import BookingHeader from '../components/BookingHeader'
import BookingSuccess from '../components/BookingSuccess'
import {
  createBooking,
  getAvailableServices,
} from '../services/bookingService'
import '../styles/booking.css'

function BookingPage({ onBack }) {
  const location = useLocation()
  const navigate = useNavigate()
  const [categories, setCategories] = useState([])
  const [availableCategories, setAvailableCategories] = useState([])
  const [availabilityVersion, setAvailabilityVersion] = useState(0)
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [booking, setBooking] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    const from = `${location.pathname}${location.search}${location.hash}`
    if (!sessionStorage.getItem('homiqAccessToken')) {
      navigate('/login', {
        replace: true,
        state: { from },
      })
      return
    }

    let active = true

    async function loadBookingPage() {
      try {
        await authService.getCurrentCustomer()

        const [categoryResponse, availableResponse] = await Promise.all([
          api.get('/service-categories'),
          getAvailableServices(),
        ])
        const data = categoryResponse.data
        if (active) {
          setCategories(Array.isArray(data) ? data.filter((item) => item.active) : [])
          setAvailableCategories(
            Array.isArray(availableResponse) ? availableResponse : [],
          )
          setAvailabilityVersion((current) => current + 1)
        }
      } catch (err) {
        if (!active) return

        if (err.response?.status === 401) {
          navigate('/login', {
            replace: true,
            state: { from },
          })
          return
        }

        setError(err.message || 'Could not load services.')
      } finally {
        if (active) setLoading(false)
      }
    }

    loadBookingPage()
    const availabilityTimer = window.setInterval(loadBookingPage, 15000)

    return () => {
      active = false
      window.clearInterval(availabilityTimer)
    }
  }, [location.hash, location.pathname, location.search, navigate])

  async function handleBooking(form, resetForm) {
    setSubmitting(true)
    setBooking(null)
    setError('')

    try {
      const result = await createBooking(form)
      setBooking(result)
      resetForm()
    } catch (err) {
      setError(err.response?.data?.message || err.message || 'Unable to create booking.')
    } finally {
      setSubmitting(false)
    }
  }

  function handleBookAnother() {
    setBooking(null)
    setError('')
  }

  return (
    <main className="booking-page">
      <div className="booking-container">
        {booking ? (
          <BookingSuccess
            booking={booking}
            onBookAnother={handleBookAnother}
            onBack={onBack}
          />
        ) : (
          <div className="booking-layout">
            <BookingHeader onBack={onBack} />

            <section className="booking-card">
              <div className="booking-card-header">
                <h2>Book a Service</h2>
                <p>
                  A few simple steps and your request is on its way.
                </p>
              </div>

              {loading ? (
                <p className="booking-loading">Loading services...</p>
              ) : error && categories.length === 0 ? (
                <p
                  className="booking-message booking-message--error"
                  role="alert"
                >
                  {error}
                </p>
              ) : (
                <BookingForm
                  categories={categories}
                  availableCategories={availableCategories}
                  availabilityVersion={availabilityVersion}
                  onSubmit={handleBooking}
                  submitting={submitting}
                  initialCategoryId={(() => {
                    const params = new URLSearchParams(location.search)
                    const requestedId = params.get('categoryId')
                    const requestedName = params.get('service')
                    if (requestedId) return requestedId
                    if (requestedName) return categories.find((item) => item.name?.toLowerCase() === requestedName.toLowerCase())?.id || ''
                    return ''
                  })()}
                />
              )}

              {error && categories.length > 0 && (
                <p
                  className="booking-message booking-message--error"
                  role="alert"
                >
                  {error}
                </p>
              )}
            </section>
          </div>
        )}
      </div>
    </main>
  )
}

export default BookingPage
