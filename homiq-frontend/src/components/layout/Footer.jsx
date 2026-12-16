import { Link } from 'react-router-dom'

function Footer() {
  return (
    <footer className="footer" id="contact">
      <div className="footer-container">
        <div className="footer-brand-block">
          <Link className="footer-logo" to="/">Homi<span>Q</span></Link>
          <p>Thoughtful help for the place you call home.</p>
        </div>
        <div className="footer-support-block">
          <h2>Need help?</h2>
          <p>For booking updates, sign in to your customer account. Service professionals can access their work area through the provider portal.</p>
          <div className="footer-support-actions">
            <Link to="/login">Customer support access</Link>
            <Link to="/provider/login">Provider portal</Link>
          </div>
        </div>
        <nav className="footer-links" aria-label="Footer navigation">
          <Link to="/#services">Services</Link>
          <Link to="/#about">About HomiQ</Link>
          <Link to="/login">Customer sign in</Link>
          <Link to="/admin/login">Admin portal</Link>
        </nav>
        <p className="footer-copyright">© {new Date().getFullYear()} HomiQ. All rights reserved.</p>
      </div>
    </footer>
  )
}

export default Footer
