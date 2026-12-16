import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import authService from "../services/authService";
import "../styles/auth.css";

export default function AdminLoginPage() {
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [passwordVisible, setPasswordVisible] = useState(false);
  const [error, setError] = useState("");

  async function submit(event) {
    event.preventDefault();
    setError("");
    try {
      await authService.adminLogin({ email, password });
      navigate("/admin/dashboard", { replace: true });
    } catch (err) {
      setError(err.response?.data?.message || "Admin login failed.");
    }
  }

  return (
    <main className="auth-page">
      <form className="auth-card" onSubmit={submit}>
        <Link to="/" className="auth-logo">Homi<span>Q</span></Link>
        <h1>Administrator Login</h1>
        {error && <p className="auth-error" role="alert">{error}</p>}
        <div className="form-group">
          <label htmlFor="email">Email</label>
          <input id="email" type="email" value={email}
            onChange={(event) => setEmail(event.target.value)} required />
        </div>
        <div className="form-group">
          <label htmlFor="password">Password</label>
          <div className="auth-password-wrap">
            <input id="password" type={passwordVisible ? "text" : "password"} value={password}
              autoComplete="current-password"
              onChange={(event) => setPassword(event.target.value)} required />
            <button type="button" className="auth-password-toggle"
              aria-label={passwordVisible ? "Hide password" : "Show password"}
              onClick={() => setPasswordVisible((visible) => !visible)}>
              {passwordVisible ? "Hide" : "Show"}
            </button>
          </div>
        </div>
        <button className="auth-submit" type="submit">Login</button>
      </form>
    </main>
  );
}
