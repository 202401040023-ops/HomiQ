import { Link, useLocation } from 'react-router-dom'
import homeInterior from '../../../assets/home-interior.png'
import electrician from '../../../assets/Electrician.png'
import '../styles/auth.css'

const accounts = [
  {
    role: 'customer',
    title: 'I am a Customer',
    description: 'Find trusted professionals and book home services easily.',
    image: homeInterior,
    imageAlt: 'Warm, welcoming home interior',
    registerPath: '/register/customer',
    loginPath: '/login/customer',
    registerAction: 'Continue as Customer',
    loginAction: 'Login as Customer',
    label: 'FOR YOUR HOME',
  },
  {
    role: 'provider',
    title: 'I am a Service Provider',
    description: 'Join HomiQ, offer your services, and grow your business.',
    image: electrician,
    imageAlt: 'Home service professional working safely',
    registerPath: '/provider/register',
    loginPath: '/provider/login',
    registerAction: 'Join as Service Provider',
    loginAction: 'Login as Provider',
    label: 'FOR PROFESSIONALS',
  },
]

export default function AccountChoicePage({ mode = 'register' }) {
  const location = useLocation()
  const isLogin = mode === 'login'

  return (
    <main className="account-choice-page">
      <div className="account-choice-shell">
        <header className="account-choice-header">
          <Link className="account-choice-brand" to="/" aria-label="HomiQ home">
            Homi<span>Q</span>
          </Link>
          <Link className="account-choice-home" to="/">
            <span aria-hidden="true">←</span> Back to home
          </Link>
        </header>

        <section
          className="account-choice-content"
          aria-labelledby="account-choice-title"
        >
          <p className="account-choice-eyebrow">
            {isLogin ? 'WELCOME BACK' : 'A BETTER WAY TO CARE FOR HOME'}
          </p>
          <h1 id="account-choice-title">
            {isLogin ? 'Choose your HomiQ account' : 'Join HomiQ – Choose Your Role'}
          </h1>
          <p className="account-choice-intro">
            {isLogin
              ? 'Select the account you use to continue to your HomiQ portal.'
              : 'Tell us how you would like to use HomiQ. You can continue with the existing secure sign-up flow for your account.'}
          </p>

          <div className="account-choice-grid">
            {accounts.map((account) => (
              <Link
                className={`account-choice-card account-choice-card--${account.role}`}
                key={account.role}
                to={isLogin ? account.loginPath : account.registerPath}
                state={isLogin ? location.state : undefined}
              >
                <div className="account-choice-image">
                  <img
                    src={account.image}
                    alt={account.imageAlt}
                    loading="lazy"
                  />
                  <span className="account-choice-image-label">
                    {account.label}
                  </span>
                </div>
                <div className="account-choice-card-body">
                  <span className="account-choice-card-kicker">
                    {account.role === 'customer'
                      ? 'A little more ease at home'
                      : 'Build your service business'}
                  </span>
                  <h2>{account.title}</h2>
                  <p>{account.description}</p>
                  <span className="account-choice-action">
                    {isLogin ? account.loginAction : account.registerAction}
                    <span aria-hidden="true">→</span>
                  </span>
                </div>
              </Link>
            ))}
          </div>

          <p className="account-choice-switch">
            {isLogin ? 'New to HomiQ?' : 'Already have a HomiQ account?'}{' '}
            <Link to={isLogin ? '/register' : '/login'}>
              {isLogin ? 'Get started' : 'Log in'}
            </Link>
          </p>
          {isLogin && (
            <p className="account-choice-admin">
              Administrator?{' '}
              <Link to="/admin/login">Use the secure admin sign in</Link>
            </p>
          )}
        </section>
      </div>
    </main>
  )
}
