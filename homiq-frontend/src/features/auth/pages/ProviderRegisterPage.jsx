import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import authService from "../services/authService";
import api from "../../../services/api";
import "../styles/auth.css";

export default function ProviderRegisterPage() {
  const navigate = useNavigate();
  const [step, setStep] = useState("register");
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [categories, setCategories] = useState([]);
  const [passwordVisible, setPasswordVisible] = useState(false);
  const [form, setForm] = useState({
    name: "", email: "", phone: "", password: "", mobileNumber: "",
    skills: "", experienceYears: 0, address: "", categoryIds: [],
  });
  const [otp, setOtp] = useState("");

  useEffect(() => {
    api.get("/service-categories")
      .then((response) => setCategories(response.data.filter((category) => category.active)))
      .catch(() => setError("Service categories could not be loaded. You can still submit without selecting one."));
  }, []);

  function update(event) {
    const { name, value } = event.target;
    setForm((previous) => ({
      ...previous,
      [name]: name === "experienceYears"
        ? Number(value)
        : name === "categoryIds"
          ? value.split(",").map((item) => Number(item.trim())).filter(Boolean)
          : value,
    }));
  }

  async function register(event) {
    event.preventDefault();
    setError("");
    try {
      const response = await authService.providerRegister(form);
      const developmentOtp = response?.developmentOtp;
      setOtp(developmentOtp || "");
      setSuccess(
        developmentOtp
          ? `Development OTP: ${developmentOtp}`
          : response?.message || "OTP sent to your email."
      );
      setStep("otp");
    } catch (err) {
      setError(err.response?.data?.message || "Provider registration failed.");
    }
  }

  async function verify(event) {
    event.preventDefault();
    setError("");
    try {
      await authService.verifyProviderEmail({
        email: form.email,
        otp,
      });
      navigate("/provider/login", {
        replace: true,
        state: { message: "Verification successful. Please wait for approval." },
      });
    } catch (err) {
      setError(err.response?.data?.message || "OTP verification failed.");
    }
  }

  return (
    <main className="auth-page">
      <form className="auth-card" onSubmit={step === "register" ? register : verify}>
        <Link to="/" className="auth-logo">Homi<span>Q</span></Link>
        <h1>{step === "register" ? "Provider Registration" : "Verify Email"}</h1>
        {error && <p className="auth-error" role="alert">{error}</p>}
        {success && <p className="auth-success" role="status">{success}</p>}
        {step === "register" ? (
          <>
            {[
              ["name", "Full name", "text"],
              ["email", "Email", "email"],
              ["phone", "Phone", "tel"],
              ["mobileNumber", "Mobile number", "tel"],
              ["skills", "Skills", "text"],
              ["address", "Address", "text"],
            ].map(([name, label, type]) => (
              <div className="form-group" key={name}>
                <label htmlFor={name}>{label}</label>
                <input id={name} name={name} type={type} value={form[name]}
                  onChange={update} required />
              </div>
            ))}
            <div className="form-group">
              <label htmlFor="password">Password</label>
              <div className="auth-password-wrap">
                <input id="password" name="password" type={passwordVisible ? "text" : "password"}
                  autoComplete="new-password" minLength={8} maxLength={72}
                  value={form.password} onChange={update} required />
                <button type="button" className="auth-password-toggle"
                  aria-label={passwordVisible ? "Hide password" : "Show password"}
                  aria-pressed={passwordVisible} onClick={() => setPasswordVisible((visible) => !visible)}>
                  {passwordVisible ? "Hide" : "Show"}
                </button>
              </div>
            </div>
            <div className="form-group">
              <label htmlFor="experienceYears">Experience (years)</label>
              <input id="experienceYears" name="experienceYears" type="number"
                min="0" value={form.experienceYears} onChange={update} />
            </div>
            <fieldset className="provider-category-picker">
              <legend>Services you provide</legend>
              {categories.length === 0
                ? <p>There are no active service categories to select.</p>
                : categories.map((category) => (
                  <label key={category.id}>
                    <input type="checkbox" checked={form.categoryIds.includes(category.id)}
                      onChange={(event) => setForm((previous) => ({
                        ...previous,
                        categoryIds: event.target.checked
                          ? [...previous.categoryIds, category.id]
                          : previous.categoryIds.filter((id) => id !== category.id),
                      }))} />
                    <span>{category.name}</span>
                  </label>
                ))}
            </fieldset>
            <button className="auth-submit" type="submit">Send OTP</button>
          </>
        ) : (
          <>
            <div className="form-group">
              <label htmlFor="otp">6-digit OTP</label>
              <input id="otp" value={otp} onChange={(event) => setOtp(event.target.value)}
                pattern="[0-9]{6}" required />
            </div>
            <button className="auth-submit" type="submit">Verify</button>
          </>
        )}
      </form>
    </main>
  );
}
