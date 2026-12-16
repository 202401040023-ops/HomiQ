
import { useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import authService from "../services/authService";
import "../styles/auth.css";

export default function CustomerLoginPage() {
  const navigate = useNavigate();
  const location = useLocation();

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [passwordVisible, setPasswordVisible] = useState(false);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const message = location.state?.message;

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    setLoading(true);

    try {
      await authService.login({
        email: email.trim(),
        password,
      });

      const returnPath = location.state?.from;
      const destination =
        typeof returnPath === "string" &&
        returnPath.startsWith("/") &&
        !returnPath.startsWith("//")
          ? returnPath
          : "/customer/dashboard";

      navigate(destination, { replace: true });
    } catch (err) {
      setError(
        err.response?.status === 401
          ? "Invalid email or password."
          : err.response?.data?.message ||
            "Login failed. Please try again."
      );
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="auth-page">
      <form className="auth-card" onSubmit={handleSubmit}>
        <Link to="/" className="auth-logo">
          Homi<span>Q</span>
        </Link>

        <h1>Welcome back!</h1>
        <p className="auth-subtitle">
          Sign in to book and manage your household services.
        </p>

        {message && (
          <p className="auth-success" role="status">{message}</p>
        )}

        {error && (
          <p className="auth-error" role="alert">{error}</p>
        )}

        <div className="form-group">
          <label htmlFor="email">Email address</label>
          <input
            id="email"
            name="email"
            type="email"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            placeholder="you@example.com"
            autoComplete="email"
            required
          />
        </div>

        <div className="form-group">
          <label htmlFor="password">Password</label>
          <div className="auth-password-wrap">
            <input id="password" name="password"
              type={passwordVisible ? "text" : "password"}
              value={password} onChange={(event) => setPassword(event.target.value)}
              placeholder="Enter your password" autoComplete="current-password" required />
            <button type="button" className="auth-password-toggle"
              aria-label={passwordVisible ? "Hide password" : "Show password"}
              aria-pressed={passwordVisible}
              onClick={() => setPasswordVisible((visible) => !visible)}>
              {passwordVisible ? "Hide" : "Show"}
            </button>
          </div>
        </div>

        <button className="auth-submit" type="submit" disabled={loading}>
          {loading ? "Logging in..." : "Login to HomiQ"}
        </button>

        <p className="auth-switch">
          <Link to="/forgot-password">Forgot password?</Link>
        </p>

        <p className="auth-switch">
          New to HomiQ? <Link to="/register">Create an account</Link>
        </p>

        <Link to="/" className="auth-back">← Back to Home</Link>
      </form>
    </main>
  );
}
