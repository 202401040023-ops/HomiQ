
import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import authService from "../auth/services/authService";
import "./CustomerProfilePage.css";

export default function CustomerProfilePage() {
  const navigate = useNavigate();

  const [customer, setCustomer] = useState(null);
  const [name, setName] = useState("");
  const [phone, setPhone] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  useEffect(() => {
    let active = true;

    async function loadProfile() {
      try {
        const data = await authService.getCurrentCustomer();

        if (active) {
          setCustomer(data);
          setName(data.name || "");
          setPhone(data.phone || "");
        }
      } catch {
        if (active) {
          navigate("/login", {
            replace: true,
            state: { message: "Please log in to continue." },
          });
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    loadProfile();

    return () => {
      active = false;
    };
  }, [navigate]);

  async function handleSaveProfile(event) {
    event.preventDefault();
    setError("");
    setSuccess("");

    if (!name.trim() || !phone.trim()) {
      setError("Please enter your name and phone number.");
      return;
    }

    setSaving(true);

    try {
      const updated = await authService.updateProfile({
        name: name.trim(),
        phone: phone.trim(),
      });

      setCustomer((current) => ({ ...current, ...updated }));
      setName(updated.name || name.trim());
      setPhone(updated.phone || phone.trim());
      setSuccess("Your profile was updated successfully.");
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to update your profile. Please try again."
      );
    } finally {
      setSaving(false);
    }
  }

  if (loading) {
    return (
      <div className="profile-loading">
        <div className="profile-spinner" />
        <p>Loading your profile...</p>
      </div>
    );
  }

  if (!customer) return null;

  const firstName = customer.name?.trim().split(/\s+/)[0] || "Customer";

  return (
    <div className="profile-page">
      <header className="profile-topbar">
        <Link to="/customer/dashboard" className="profile-brand">
          Homi<span>Q</span>
          <small>Home Services, Made Easy</small>
        </Link>

        <Link to="/customer/dashboard" className="profile-back-link">
          ← Back to Dashboard
        </Link>
      </header>

      <main className="profile-main">
        <div className="profile-breadcrumb">
          <Link to="/customer/dashboard">Dashboard</Link>
          <span>/</span>
          <span>Edit Profile</span>
        </div>

        <section className="profile-heading">
          <span className="profile-eyebrow">ACCOUNT SETTINGS</span>
          <h1>Edit your profile</h1>
          <p>Keep your personal information accurate and up to date.</p>
        </section>

        {error && (
          <div className="profile-message profile-error" role="alert">
            {error}
          </div>
        )}

        {success && (
          <div className="profile-message profile-success" role="status">
            {success}
          </div>
        )}

        <section className="profile-card">
          <div className="profile-card-header">
            <div className="profile-avatar">
              {firstName.charAt(0).toUpperCase()}
            </div>
            <div>
              <h2>{customer.name || "Customer"}</h2>
              <p>{customer.email}</p>
              <span className="profile-account-badge">
                Customer Account
              </span>
            </div>
          </div>

          <div className="profile-divider" />

          <form onSubmit={handleSaveProfile}>
            <div className="profile-form-heading">
              <h3>Personal Information</h3>
              <p>Update the details associated with your account.</p>
            </div>

            <div className="profile-fields">
              <label className="profile-field">
                <span>Full name</span>
                <input
                  type="text"
                  value={name}
                  onChange={(event) => setName(event.target.value)}
                  maxLength={100}
                  autoComplete="name"
                  required
                  disabled={saving}
                  placeholder="Enter your full name"
                />
              </label>

              <label className="profile-field">
                <span>Email address</span>
                <input
                  type="email"
                  value={customer.email || ""}
                  readOnly
                  disabled={saving}
                />
                <small>Email address cannot be changed here.</small>
              </label>

              <label className="profile-field">
                <span>Phone number</span>
                <input
                  type="tel"
                  value={phone}
                  onChange={(event) => setPhone(event.target.value)}
                  maxLength={20}
                  autoComplete="tel"
                  required
                  disabled={saving}
                  placeholder="Enter your phone number"
                />
              </label>
            </div>

            <div className="profile-form-actions">
              <button
                type="button"
                className="profile-cancel-btn"
                onClick={() => navigate("/customer/dashboard")}
                disabled={saving}
              >
                Cancel
              </button>

              <button
                type="submit"
                className="profile-save-btn"
                disabled={saving}
              >
                {saving ? "Saving..." : "Save Changes"}
              </button>
            </div>
          </form>
        </section>

        <p className="profile-security-note">
          Your account information is used to manage your HomiQ services.
        </p>
      </main>
    </div>
  );
}
