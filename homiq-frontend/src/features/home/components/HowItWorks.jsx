const steps = [
  {
    number: '01',
    title: 'Choose a Service',
    description: 'Find the service your home needs.',
  },
  {
    number: '02',
    title: 'Book a Professional',
    description: 'Choose a suitable time for your service.',
  },
  {
    number: '03',
    title: 'Relax at Home',
    description: 'Get your household work done conveniently.',
  },
]

function HowItWorks() {
  return (
    <section className="how-it-works" id="how-it-works">
      <p className="eyebrow">SIMPLE AND CONVENIENT</p>
      <h2>How HomiQ Works</h2>

      <div className="steps">
        {steps.map((step) => (
          <article className="step-card" key={step.number}>
            <span className="step-number">{step.number}</span>
            <h3>{step.title}</h3>
            <p>{step.description}</p>
          </article>
        ))}
      </div>
    </section>
  )
}

export default HowItWorks