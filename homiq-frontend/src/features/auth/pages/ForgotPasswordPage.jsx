import { useState } from "react";
import { Link } from "react-router-dom";
import authService from "../services/authService";
import "../styles/auth.css";

export default function ForgotPasswordPage() {
  const [step, setStep] = useState("email");
  const [email, setEmail] = useState("");
  const [otp, setOtp] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  async function sendOtp(event) {
    event.preventDefault();
    setError("");
    setMessage("");
    try {
      const response = await authService.forgotPassword(email);
      setMessage(response.message);
      setStep("reset");
    } catch (err) {
      setError(err.response?.data?.message || "Unable to send OTP.");
    }
  }

  async function resetPassword(event) {
    event.preventDefault();
    setError("");
    try {
      const response = await authService.resetPassword({
        email,
        otp,
        newPassword,
      });
      setMessage(response.message);
      setStep("done");
    } catch (err) {
      setError(err.response?.data?.message || "Password reset failed.");
    }
  }

  return (
    <main className="auth-page">
      <form className="auth-card"
        onSubmit={step === "email" ? sendOtp : resetPassword}>
        <Link to="/" className="auth-logo">Homi<span>Q</span></Link>
        <h1>Reset Password</h1>
        {message && <p className="auth-success">{message}</p>}
        {error && <p className="auth-error" role="alert">{error}</p>}
        {step === "email" && (
          <>
            <div className="form-group">
              <label htmlFor="email">Email</label>
              <input id="email" type="email" value={email}
                onChange={(event) => setEmail(event.target.value)} required />
            </div>
            <button className="auth-submit" type="submit">Send Reset OTP</button>
          </>
        )}
        {step === "reset" && (
          <>
            <div className="form-group">
              <label htmlFor="otp">6-digit OTP</label>
              <input id="otp" value={otp}
                onChange={(event) => setOtp(event.target.value)}
                pattern="[0-9]{6}" required />
            </div>
            <div className="form-group">
              <label htmlFor="newPassword">New password</label>
              <input id="newPassword" type="password" value={newPassword}
                onChange={(event) => setNewPassword(event.target.value)}
                minLength={8} maxLength={72} required />
            </div>
            <button className="auth-submit" type="submit">Reset Password</button>
          </>
        )}
        {step === "done" && (
          <Link className="auth-submit" to="/login">Return to login</Link>
        )}
      </form>
    </main>
  );
}
