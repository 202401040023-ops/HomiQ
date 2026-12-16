
import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import authService from "../services/authService";
import "../styles/auth.css";

export default function CustomerRegisterPage() {
  const navigate = useNavigate();

  const [step, setStep] = useState("register");

  const [form, setForm] = useState({
    name: "",
    email: "",
    phone: "",
    password: "",
    confirmPassword: "",
  });

  const [otp, setOtp] = useState("");
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [loading, setLoading] = useState(false);
  const [passwordVisible, setPasswordVisible] = useState(false);
  const [confirmVisible, setConfirmVisible] = useState(false);

  function handleChange(event) {
    const { name, value } = event.target;

    setForm((previous) => ({
      ...previous,
      [name]: value,
    }));
  }

  async function handleRegister(event) {
    event.preventDefault();

    setError("");
    setSuccess("");

    const name = form.name.trim();
    const email = form.email.trim().toLowerCase();
    const phone = form.phone.trim();

    if (!name) {
      setError("Please enter your full name.");
      return;
    }

    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      setError("Please enter a valid email address.");
      return;
    }

    if (form.password.length < 8) {
      setError("Password must contain at least 8 characters.");
      return;
    }

    if (form.password !== form.confirmPassword) {
      setError("Passwords do not match.");
      return;
    }

    setLoading(true);

    try {
      const response = await authService.register({
        name,
        email,
        phone,
        password: form.password,
      });
      const developmentOtp = response?.developmentOtp;

      setForm((previous) => ({
        ...previous,
        name,
        email,
        phone,
      }));

      setOtp(developmentOtp || "");
      setStep("otp");

      setSuccess(
        developmentOtp
          ? `Development OTP: ${developmentOtp}`
          : response?.message ||
            "OTP sent to your email. Please check your inbox."
      );
    } catch (err) {
      const status = err.response?.status;
      const backendMessage =
        err.response?.data?.detail ||
        err.response?.data?.message;

      if (status === 409) {
        setError("This email is already registered.");
      } else if (status === 400) {
        setError(
          backendMessage ||
            "Please check your registration details."
        );
      } else if (status === 502) {
        setError(
          "We couldn't send the OTP. Please check your email address."
        );
      } else if (!err.response) {
        setError(
          "Unable to connect to the server. Please try again."
        );
      } else {
        setError(
          backendMessage ||
            "We couldn't send the OTP. Please try again."
        );
      }
    } finally {
      setLoading(false);
    }
  }

  async function handleVerifyOtp(event) {
    event.preventDefault();

    setError("");
    setSuccess("");

    if (!/^\d{6}$/.test(otp)) {
      setError("Enter a valid 6-digit OTP.");
      return;
    }

    setLoading(true);

    try {
      const response = await authService.verifyEmail({
        email: form.email.trim().toLowerCase(),
        otp,
      });

      navigate("/login/customer", {
        replace: true,
        state: {
          message:
            response?.message ||
            "Email verified successfully! Please log in.",
        },
      });
    } catch (err) {
      const status = err.response?.status;
      const backendMessage =
        err.response?.data?.detail ||
        err.response?.data?.message;

      if (status === 400) {
        setError(
          backendMessage ||
            "Invalid or expired OTP. Please try again."
        );
      } else if (status === 404) {
        setError(
          backendMessage ||
            "Registration not found. Please register again."
        );
      } else if (status === 502) {
        setError(
          "We couldn't verify your email right now. Please try again."
        );
      } else if (!err.response) {
        setError(
          "Unable to connect to the server. Please try again."
        );
      } else {
        setError(
          backendMessage ||
            "Email verification failed. Please try again."
        );
      }
    } finally {
      setLoading(false);
    }
  }

  function returnToRegistration() {
    setStep("register");
    setOtp("");
    setError("");
    setSuccess("");
  }

  return (
    <main className="auth-page">
      <section className="auth-card">
        <Link to="/" className="auth-logo">
          Homi<span>Q</span>
        </Link>

        {step === "register" ? (
          <>
            <h1>Create your account</h1>

            <p className="auth-subtitle">
              Join HomiQ and book household services with ease.
            </p>

            {error && (
              <p className="auth-error" role="alert">
                {error}
              </p>
            )}

            <form onSubmit={handleRegister}>
              <div className="form-group">
                <label htmlFor="name">Full name</label>
                <input
                  id="name"
                  name="name"
                  type="text"
                  value={form.name}
                  onChange={handleChange}
                  placeholder="Enter your full name"
                  autoComplete="name"
                  maxLength={100}
                  required
                />
              </div>

              <div className="form-group">
                <label htmlFor="email">Email address</label>
                <input
                  id="email"
                  name="email"
                  type="email"
                  value={form.email}
                  onChange={handleChange}
                  placeholder="you@example.com"
                  autoComplete="email"
                  maxLength={150}
                  required
                />
              </div>

              <div className="form-group">
                <label htmlFor="phone">Phone number</label>
                <input
                  id="phone"
                  name="phone"
                  type="tel"
                  value={form.phone}
                  onChange={handleChange}
                  placeholder="Enter your phone number"
                  autoComplete="tel"
                  maxLength={15}
                  required
                />
              </div>

              <div className="form-group">
                <label htmlFor="password">Password</label>
                <div className="auth-password-wrap">
                  <input
                    id="password"
                    name="password"
                    type={passwordVisible ? "text" : "password"}
                    value={form.password}
                    onChange={handleChange}
                    placeholder="At least 8 characters"
                    autoComplete="new-password"
                    minLength={8}
                    maxLength={72}
                    required
                  />
                  <button type="button" className="auth-password-toggle"
                    aria-label={passwordVisible ? "Hide password" : "Show password"}
                    onClick={() => setPasswordVisible((visible) => !visible)}>
                    {passwordVisible ? "Hide" : "Show"}
                  </button>
                </div>
              </div>

              <div className="form-group">
                <label htmlFor="confirmPassword">
                  Confirm password
                </label>
                <div className="auth-password-wrap">
                  <input
                    id="confirmPassword"
                    name="confirmPassword"
                    type={confirmVisible ? "text" : "password"}
                    value={form.confirmPassword}
                    onChange={handleChange}
                    placeholder="Re-enter your password"
                    autoComplete="new-password"
                    minLength={8}
                    maxLength={72}
                    required
                  />
                  <button type="button" className="auth-password-toggle"
                    aria-label={confirmVisible ? "Hide confirm password" : "Show confirm password"}
                    onClick={() => setConfirmVisible((visible) => !visible)}>
                    {confirmVisible ? "Hide" : "Show"}
                  </button>
                </div>
              </div>

              <button
                className="auth-submit"
                type="submit"
                disabled={loading}
              >
                {loading ? "Sending OTP..." : "Create Account"}
              </button>
            </form>

            <p className="auth-switch">
              Already have an account?{" "}
              <Link to="/login">Login</Link>
            </p>
          </>
        ) : (
          <>
            <div className="otp-icon" aria-hidden="true">
              ✉
            </div>

            <h1>Verify your email</h1>

            <p className="auth-subtitle">
              Enter the 6-digit code sent to{" "}
              <strong>{form.email}</strong>.
            </p>

            {success && (
              <p className="auth-success" role="status">
                {success}
              </p>
            )}

            {error && (
              <p className="auth-error" role="alert">
                {error}
              </p>
            )}

            <form onSubmit={handleVerifyOtp}>
              <div className="form-group">
                <label htmlFor="otp">
                  6-digit verification code
                </label>

                <input
                  id="otp"
                  name="otp"
                  type="text"
                  inputMode="numeric"
                  autoComplete="one-time-code"
                  value={otp}
                  onChange={(event) =>
                    setOtp(
                      event.target.value
                        .replace(/\D/g, "")
                        .slice(0, 6)
                    )
                  }
                  placeholder="Enter OTP"
                  maxLength={6}
                  pattern="[0-9]{6}"
                  className="otp-input"
                  required
                />
              </div>

              <button
                className="auth-submit"
                type="submit"
                disabled={loading || otp.length !== 6}
              >
                {loading ? "Verifying..." : "Verify Email"}
              </button>
            </form>

            <button
              className="auth-secondary"
              type="button"
              onClick={returnToRegistration}
              disabled={loading}
            >
              ← Back to registration
            </button>
          </>
        )}

        <Link to="/" className="auth-back">
          ← Back to Home
        </Link>
      </section>
    </main>
  );
}
