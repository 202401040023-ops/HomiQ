import { useEffect, useRef, useState } from 'react'
import { getAvailableProviders } from '../services/bookingService'

const steps = ['Service', 'Address', 'Schedule', 'Review']

function BookingForm({
  categories,
  availableCategories,
  availabilityVersion,
  onSubmit,
  submitting,
  initialCategoryId = '',
}) {
  const formElement = useRef(null)
  const [step, setStep] = useState(0)
  const [minimumDateTime] = useState(() => new Date(
    Date.now() - new Date().getTimezoneOffset() * 60000,
  ).toISOString().slice(0, 16))
  const [form, setForm] = useState({
    serviceCategoryId: initialCategoryId,
    providerId: '',
    customerName: '',
    customerPhone: '',
    address: '',
    scheduledAt: '',
  })
  const [serviceSearch, setServiceSearch] = useState(() => (
    categories.find((category) =>
      String(category.id) === String(initialCategoryId))?.name || ''
  ))
  const [serviceMessage, setServiceMessage] = useState('')
  const [providers, setProviders] = useState([])
  const [providerLoading, setProviderLoading] = useState(false)
  const [providerError, setProviderError] = useState('')

  function handleChange(event) {
    setForm((previous) => ({
      ...previous,
      [event.target.name]: event.target.value,
    }))
  }

  function selectCategory(category) {
    setForm((previous) => ({
      ...previous,
      serviceCategoryId: String(category.id),
      providerId: '',
    }))
    setServiceSearch(category.name)
    setServiceMessage('')
  }

  function handleServiceSearch(event) {
    const value = event.target.value
    setServiceSearch(value)
    setServiceMessage('')
    const exactCategory = categories.find(
      (category) => category.name.toLowerCase() === value.trim().toLowerCase(),
    )
    if (!exactCategory) {
      setForm((previous) => ({
        ...previous,
        serviceCategoryId: '',
        providerId: '',
      }))
      return
    }
    const available = availableCategories.some(
      (category) => String(category.id) === String(exactCategory.id),
    )
    if (available) {
      selectCategory(exactCategory)
    } else {
      setForm((previous) => ({
        ...previous,
        serviceCategoryId: '',
        providerId: '',
      }))
      setServiceMessage(
        'Sorry! No service provider is currently available for this service. Please try another service.',
      )
    }
  }

  function handleServiceSearchBlur() {
    if (!serviceSearch.trim()) {
      setServiceMessage('')
      return
    }
    const exactCategory = categories.find(
      (category) =>
        category.name.toLowerCase() === serviceSearch.trim().toLowerCase(),
    )
    if (!exactCategory) {
      setServiceMessage('This service is not currently offered on HomiQ.')
    }
  }

  useEffect(() => {
    if (!form.serviceCategoryId) return
    const stillAvailable = availableCategories.some(
      (category) =>
        String(category.id) === String(form.serviceCategoryId),
    )
    if (!stillAvailable) {
      let active = true
      async function clearUnavailableCategory() {
        if (!active) return
        setForm((previous) => ({
          ...previous,
          serviceCategoryId: '',
          providerId: '',
        }))
        setProviders([])
        setProviderError('')
        setServiceMessage(
          'Sorry! No service provider is currently available for this service. Please try another service.',
        )
      }
      clearUnavailableCategory()
      return () => {
        active = false
      }
    }

    let active = true
    async function loadProviders() {
      setProviderLoading(true)
      setProviderError('')
      try {
        const data = await getAvailableProviders(form.serviceCategoryId)
        if (!active) return
        setProviders(data)
        setForm((previous) => {
          if (previous.providerId
              && !data.some((provider) =>
                String(provider.id) === String(previous.providerId))) {
            return { ...previous, providerId: '' }
          }
          return previous
        })
      } catch (err) {
        if (!active) return
        setProviders([])
        setProviderError(
          err.response?.data?.message
            || 'Unable to load providers for this service.',
        )
      } finally {
        if (active) setProviderLoading(false)
      }
    }
    loadProviders()
    return () => {
      active = false
    }
  }, [availabilityVersion, availableCategories, form.serviceCategoryId])

  function continueToNextStep() {
    if (!formElement.current?.reportValidity()) return
    setStep((current) => Math.min(current + 1, steps.length - 1))
  }

  function handleSubmit(event) {
    event.preventDefault()
    onSubmit(form, () => {
      setForm({
        serviceCategoryId: '',
        providerId: '',
        customerName: '',
        customerPhone: '',
        address: '',
        scheduledAt: '',
      })
      setServiceSearch('')
      setServiceMessage('')
      setStep(0)
    })
  }

  const selectedCategory = categories.find(
    (category) => String(category.id) === String(form.serviceCategoryId),
  )

  return (
    <form className="booking-form" ref={formElement} onSubmit={handleSubmit}>
      <ol className="booking-stepper" aria-label="Booking steps">
        {steps.map((label, index) => (
          <li className={index <= step ? 'is-current' : ''} key={label}>
            <span>{index < step ? '✓' : `0${index + 1}`}</span>
            <small>{label}</small>
          </li>
        ))}
      </ol>

      {step === 0 && (
        <div className="booking-step-content">
          <p className="booking-step-kicker">STEP 1 OF 4</p>
          <h3>What can we help with?</h3>
          <p className="booking-step-description">Choose from services currently available on HomiQ.</p>
          <label className="booking-field">
            <span>Available service</span>
            <select
              name="serviceCategoryId"
              value={form.serviceCategoryId}
              onChange={(event) => {
                const category = availableCategories.find(
                  (item) => String(item.id) === event.target.value,
                )
                if (category) selectCategory(category)
                else {
                  setForm((previous) => ({
                    ...previous,
                    serviceCategoryId: '',
                    providerId: '',
                  }))
                  setServiceSearch('')
                }
              }}
              required
            >
              <option value="">Select a service</option>
              {availableCategories.map((category) => (
                <option key={category.id} value={category.id}>{category.name}</option>
              ))}
            </select>
          </label>

          <label className="booking-field">
            <span>Or search for a service</span>
            <input
              name="serviceSearch"
              value={serviceSearch}
              list="homiq-service-options"
              placeholder="Type a service name"
              onChange={handleServiceSearch}
              onBlur={handleServiceSearchBlur}
              autoComplete="off"
            />
            <datalist id="homiq-service-options">
              {categories.map((category) => (
                <option key={category.id} value={category.name} />
              ))}
            </datalist>
          </label>

          {serviceMessage && (
            <p className="booking-message booking-message--error" role="alert">
              {serviceMessage}
            </p>
          )}

          {form.serviceCategoryId && (
            <label className="booking-field">
              <span>Available provider</span>
              <select
                name="providerId"
                value={form.providerId}
                onChange={handleChange}
                required
                disabled={providerLoading || providers.length === 0}
              >
                <option value="">
                  {providerLoading ? 'Loading providers…' : 'Select a provider'}
                </option>
                {providers.map((provider) => (
                  <option key={provider.id} value={provider.id}>
                    {provider.name} · {provider.experienceYears} years · {provider.skills}
                  </option>
                ))}
              </select>
            </label>
          )}

          {providerError && (
            <p className="booking-message booking-message--error" role="alert">
              {providerError}
            </p>
          )}
          {!providerLoading && form.serviceCategoryId
            && providers.length === 0 && !providerError && (
            <p className="booking-message booking-message--error" role="alert">
              Sorry! No service provider is currently available for this service. Please try another service.
            </p>
          )}
        </div>
      )}

      {step === 1 && (
        <div className="booking-step-content">
          <p className="booking-step-kicker">STEP 2 OF 4</p>
          <h3>Where should we come?</h3>
          <p className="booking-step-description">Share the best contact and service address.</p>
          <label className="booking-field">
            <span>Your name</span>
            <input name="customerName" value={form.customerName} onChange={handleChange}
              autoComplete="name" maxLength={100} required />
          </label>
          <label className="booking-field">
            <span>Phone number</span>
            <input name="customerPhone" type="tel" value={form.customerPhone}
              onChange={handleChange} autoComplete="tel" maxLength={20} required />
          </label>
          <label className="booking-field">
            <span>Service address</span>
            <textarea name="address" value={form.address} onChange={handleChange}
              rows={3} maxLength={500} required />
          </label>
        </div>
      )}

      {step === 2 && (
        <div className="booking-step-content">
          <p className="booking-step-kicker">STEP 3 OF 4</p>
          <h3>Choose a time that works.</h3>
          <p className="booking-step-description">Select a future date and time for your service.</p>
          <label className="booking-field">
            <span>Preferred date and time</span>
            <input name="scheduledAt" type="datetime-local" value={form.scheduledAt}
              min={minimumDateTime} onChange={handleChange} required />
          </label>
        </div>
      )}

      {step === 3 && (
        <div className="booking-step-content">
          <p className="booking-step-kicker">STEP 4 OF 4</p>
          <h3>Review your request.</h3>
          <p className="booking-step-description">Check the details before confirming your booking.</p>
          <dl className="booking-review">
            <div><dt>Service</dt><dd>{selectedCategory?.name}</dd></div>
            <div><dt>Provider</dt><dd>{providers.find(
              (provider) => String(provider.id) === String(form.providerId),
            )?.name}</dd></div>
            <div><dt>Name</dt><dd>{form.customerName}</dd></div>
            <div><dt>Phone</dt><dd>{form.customerPhone}</dd></div>
            <div><dt>Address</dt><dd>{form.address}</dd></div>
            <div><dt>Scheduled</dt><dd>{form.scheduledAt ? new Date(form.scheduledAt).toLocaleString() : ''}</dd></div>
          </dl>
        </div>
      )}

      <div className="booking-form-actions">
        {step > 0 && (
          <button type="button" className="booking-back-step"
            onClick={() => setStep((current) => current - 1)} disabled={submitting}>
            Back
          </button>
        )}
        {step < steps.length - 1 ? (
          <button type="button" className="booking-next-step"
            onClick={continueToNextStep} disabled={submitting}>
            Continue <span aria-hidden="true">→</span>
          </button>
        ) : (
          <button type="submit" className="booking-next-step" disabled={submitting}>
            {submitting ? 'Sending request…' : 'Confirm booking'}
          </button>
        )}
      </div>
    </form>
  )
}

export default BookingForm
