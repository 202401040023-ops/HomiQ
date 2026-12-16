import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import api from "../../services/api";
import "../auth/styles/auth.css";

export default function AdminInvitationAcceptPage() {
  const { token } = useParams();
  const navigate = useNavigate();
  const [details, setDetails] = useState(null);
  const [profile, setProfile] = useState({ name: "", phone: "", password: "" });
  const [otp, setOtp] = useState("");
  const [otpRequired, setOtpRequired] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    api.get(`/admin-invitations/${token}`)
      .then((response) => setDetails(response.data))
      .catch((err) => setError(
        err.response?.data?.message || "This invitation is invalid."));
  }, [token]);

  async function accept(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      const response = await api.post("/admin-invitations/accept", {
        token,
        name: details.existingAccount ? undefined : profile.name,
        phone: details.existingAccount ? undefined : profile.phone,
        password: details.existingAccount ? undefined : profile.password,
      });
      if (response.data.accepted) {
        setNotice("Admin invitation accepted. You can now log in.");
      } else {
        setOtpRequired(true);
        setNotice("A verification OTP was sent to your email.");
      }
    } catch (err) {
      setError(err.response?.data?.message || "Could not accept invitation.");
    } finally {
      setBusy(false);
    }
  }

  async function verify(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      await api.post("/admin-invitations/verify", { token, otp });
      setNotice("Admin invitation accepted. You can now log in.");
      setOtpRequired(false);
    } catch (err) {
      setError(err.response?.data?.message || "Could not verify OTP.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth-page">
      <section className="auth-card">
        <Link to="/" className="auth-logo">Homi<span>Q</span></Link>
        <h1>HomiQ Admin Invitation</h1>
        {error && <p className="auth-error" role="alert">{error}</p>}
        {notice && <p className="auth-success" role="status">{notice}</p>}
        {!details && !error && <p>Checking invitation…</p>}
        {details && !notice?.includes("accepted") && (
          <>
            <p>Invitation for <strong>{details.email}</strong></p>
            {details.existingAccount && details.emailVerified && (
              <p>This existing account will receive equal ADMIN permissions.</p>
            )}
            {otpRequired ? (
              <form onSubmit={verify}>
                <div className="form-group">
                  <label htmlFor="otp">Email verification OTP</label>
                  <input id="otp" value={otp} onChange={(event) => setOtp(event.target.value)}
                    pattern="[0-9]{6}" required />
                </div>
                <button className="auth-submit" type="submit" disabled={busy}>Verify and accept</button>
              </form>
            ) : (
              <form onSubmit={accept}>
                {!details.existingAccount && (
                  <>
                    <div className="form-group">
                      <label htmlFor="name">Full name</label>
                      <input id="name" value={profile.name} required
                        onChange={(event) => setProfile({ ...profile, name: event.target.value })} />
                    </div>
                    <div className="form-group">
                      <label htmlFor="phone">Phone</label>
                      <input id="phone" value={profile.phone} required
                        onChange={(event) => setProfile({ ...profile, phone: event.target.value })} />
                    </div>
                    <div className="form-group">
                      <label htmlFor="password">Password</label>
                      <input id="password" type="password" value={profile.password}
                        minLength={8} required
                        onChange={(event) => setProfile({ ...profile, password: event.target.value })} />
                    </div>
                  </>
                )}
                <button className="auth-submit" type="submit" disabled={busy}>
                  {details.existingAccount && details.emailVerified
                    ? "Accept invitation"
                    : "Send verification OTP"}
                </button>
              </form>
            )}
          </>
        )}
        {notice?.includes("accepted") && (
          <button type="button" className="auth-submit"
            onClick={() => navigate("/admin/login")}>Go to Admin login</button>
        )}
      </section>
    </main>
  );
}
