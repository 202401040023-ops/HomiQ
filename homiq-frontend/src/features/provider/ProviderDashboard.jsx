import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import api from "../../services/api";
import authService from "../auth/services/authService";
import NotificationBell from "../notification/NotificationBell";

const nextStatuses = {
  ASSIGNED: ["ACCEPTED", "CANCELLED"],
  ACCEPTED: ["IN_PROGRESS", "CANCELLED"],
  IN_PROGRESS: ["COMPLETED"],
};

function ProviderDashboard() {
  const navigate = useNavigate();
  const [profile, setProfile] = useState(null);
  const [jobs, setJobs] = useState([]);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [loading, setLoading] = useState(true);
  const [uploading, setUploading] = useState(false);

  const loadDashboard = useCallback(async () => {
    try {
      const profileResponse = await api.get("/providers/me");
      setProfile(profileResponse.data);
      if (profileResponse.data.status === "APPROVED") {
        const jobsResponse = await api.get("/bookings");
        setJobs(jobsResponse.data);
      } else {
        setJobs([]);
      }
    } catch (err) {
      setError(err.response?.data?.message || "Unable to load your provider portal.");
      if (err.response?.status === 401) {
        navigate("/provider/login", { replace: true });
      }
    } finally {
      setLoading(false);
    }
  }, [navigate]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadDashboard();
    });
    return () => {
      active = false;
    };
  }, [loadDashboard]);

  async function updateJobStatus(jobId, status) {
    setError("");
    try {
      const response = await api.patch(`/providers/bookings/${jobId}/status`, { status });
      setJobs((current) => current.map((job) => job.id === jobId ? response.data : job));
      setNotice(`Booking #${jobId} updated to ${status.toLowerCase().replace("_", " ")}.`);
    } catch (err) {
      setError(err.response?.data?.message || "Could not update this booking.");
    }
  }

  async function uploadDocument(event) {
    event.preventDefault();
    const formElement = event.currentTarget;
    const file = formElement.elements.namedItem("document")?.files?.[0];
    if (!file) return;
    setUploading(true);
    setError("");
    setNotice("");
    try {
      const data = new FormData();
      data.append("file", file);
      const response = await api.post("/providers/document", data, {
        headers: { "Content-Type": "multipart/form-data" },
      });
      setNotice(response.data.message);
    } catch (err) {
      setError(err.response?.data?.message || "Document upload failed.");
    } finally {
      setUploading(false);
      formElement.reset();
    }

  }

  async function toggleAvailability() {
    setError("");
    setNotice("");
    try {
      const response = await api.patch("/providers/availability", {
        availableForBookings: !profile.availableForBookings,
      });
      setProfile((current) => ({
        ...current,
        availableForBookings: response.data.availableForBookings,
      }));
      setNotice(
        response.data.availableForBookings
          ? "You are now available for new bookings."
          : "You are now unavailable for new bookings.",
      );
    } catch (err) {
      setError(
        err.response?.data?.message
          || "Could not update your availability.",
      );
    }
  }

  async function logout() {
    try {
      await authService.logout();
    } finally {
      navigate("/provider/login", { replace: true });
    }
  }

  const pendingJobs = jobs.filter(
    (job) => job.status === "ASSIGNED"
  );
  const acceptedJobs = jobs.filter(
    (job) => job.status === "ACCEPTED" || job.status === "IN_PROGRESS"
  );
  const completedJobs = jobs.filter(
    (job) => job.status === "COMPLETED"
  );
  const incomingJobs = jobs.filter(
    (job) => ["ASSIGNED", "ACCEPTED", "IN_PROGRESS"].includes(job.status)
  );
  const historyJobs = jobs.filter(
    (job) => ["COMPLETED", "CANCELLED"].includes(job.status)
  );

  return (
    <div className="portal-shell provider-portal">
      <header className="portal-topbar">
        <button type="button" className="portal-brand" onClick={() => navigate("/provider/dashboard")}>
          <span className="portal-brand-mark">H</span><span>Homi<span>Q</span><small>PROVIDER PORTAL</small></span>
        </button>
        <nav className="portal-topnav" aria-label="Provider navigation">
          <a href="#provider-jobs">My jobs</a>
          <a href="#provider-profile">Profile</a>
        </nav>
        <div className="portal-topbar-actions">
          <NotificationBell />
          <button type="button" className="portal-quiet-button" onClick={logout}>Sign out</button>
        </div>
      </header>

      <main className="portal-content">
        {error && <div className="portal-alert portal-alert-error" role="alert">{error}</div>}
        {notice && <div className="portal-alert portal-alert-success" role="status">{notice}</div>}
        {loading ? (
          <div className="portal-loading" role="status">Loading your provider workspace…</div>
        ) : (
          <>
            <section className="portal-welcome">
              <div>
                <p className="portal-eyebrow">YOUR HOMIQ WORKSPACE</p>
                <h1>Welcome{profile?.name ? `, ${profile.name.split(" ")[0]}` : " back"}.</h1>
                <p>Manage your profile and keep track of the work assigned to you.</p>
              </div>
              <div className="provider-welcome-actions">
                <span className={`portal-status-badge status-${(profile?.status || "pending").toLowerCase()}`}>
                  {profile?.status?.replaceAll("_", " ") || "STATUS UNAVAILABLE"}
                </span>
                {["ACTIVE", "APPROVED"].includes(profile?.status) && (
                  <button type="button"
                    className={`provider-availability-toggle ${profile.availableForBookings ? "is-on" : ""}`}
                    onClick={toggleAvailability}
                    aria-pressed={profile.availableForBookings}>
                    <span aria-hidden="true" />
                    {profile.availableForBookings ? "Available for bookings" : "Unavailable for bookings"}
                  </button>
                )}
              </div>
            </section>

            {profile?.status !== "APPROVED" && (
              <section className="approval-notice">
                <span className="approval-notice-icon">◷</span>
                <div>
                  <h2>{profile?.status === "REJECTED" ? "Application not approved" : profile?.status === "SUSPENDED" ? "Provider access is paused" : "Your profile is awaiting approval"}</h2>
                  <p>
                    {profile?.status === "PENDING_APPROVAL"
                      ? "The HomiQ team needs to approve your account before job requests become available."
                      : "Job management becomes available when your provider account is active and approved."}
                  </p>
                </div>
              </section>
            )}

            <section className="portal-stat-grid">
              <article className="portal-stat-card"><span>Total bookings</span><strong>{jobs.length}</strong><small>All assigned requests</small></article>
              <article className="portal-stat-card"><span>Pending requests</span><strong>{pendingJobs.length}</strong><small>Waiting for your response</small></article>
              <article className="portal-stat-card"><span>Accepted / active</span><strong>{acceptedJobs.length}</strong><small>Accepted or in progress</small></article>
              <article className="portal-stat-card"><span>Completed</span><strong>{completedJobs.length}</strong><small>Successfully completed jobs</small></article>
            </section>

            <section className="portal-card" id="provider-jobs">
              <div className="portal-section-heading">
                <div><p className="portal-eyebrow">BOOKING WORKFLOW</p><h2>Incoming requests</h2></div>
                {profile?.status === "APPROVED" && <button type="button" className="portal-outline-button" onClick={loadDashboard}>Refresh</button>}
              </div>
              {profile?.status !== "APPROVED" ? (
                <div className="portal-empty-state"><span>⌂</span><h3>Job access is locked until approval</h3><p>Once approved, assigned bookings and status actions will appear here.</p></div>
              ) : incomingJobs.length === 0 ? (
                <div className="portal-empty-state"><span>⌂</span><h3>No incoming requests</h3><p>New assigned work will appear here.</p></div>
              ) : (
                <div className="portal-job-list">
                  {incomingJobs.map((job) => (
                    <article className="portal-job-card" key={job.id}>
                      <div className="portal-job-heading">
                        <div><span className="portal-job-id">BOOKING #{job.id}</span><h3>{job.serviceName}</h3></div>
                        <span className={`portal-status-badge status-${job.status.toLowerCase()}`}>{job.status.replaceAll("_", " ")}</span>
                      </div>
                      <div className="portal-job-details">
                        <p><span>Scheduled</span>{job.scheduledAt ? new Date(job.scheduledAt).toLocaleString() : "Not specified"}</p>
                        <p><span>Customer</span>{job.customerName}</p>
                        <p><span>Contact</span>{job.customerPhone}</p>
                        <p><span>Service address</span>{job.address}</p>
                      </div>
                      <div className="portal-job-actions">
                        {(nextStatuses[job.status] || []).map((status) => (
                          <button key={status} type="button"
                            className={status === "CANCELLED" ? "portal-outline-button danger" : "portal-primary-button"}
                            onClick={() => updateJobStatus(job.id, status)}>
                            {status === "CANCELLED" ? "Decline" : status.replaceAll("_", " ")}
                          </button>
                        ))}
                      </div>
                    </article>
                  ))}
                </div>
              )}
            </section>

            <section className="portal-card" id="provider-history">
              <div className="portal-section-heading">
                <div><p className="portal-eyebrow">SERVICE HISTORY</p><h2>Booking history</h2></div>
              </div>
              {historyJobs.length === 0 ? (
                <div className="portal-empty-state"><span>▤</span><h3>No completed bookings yet</h3><p>Your completed and cancelled jobs will appear here.</p></div>
              ) : (
                <div className="portal-history-list">
                  {historyJobs.map((job) => (
                    <article className="portal-history-row" key={job.id}>
                      <div><strong>{job.serviceName}</strong><small>Booking #{job.id} · {job.customerName}</small></div>
                      <span className={`portal-status-badge status-${job.status.toLowerCase()}`}>{job.status.replaceAll("_", " ")}</span>
                    </article>
                  ))}
                </div>
              )}
            </section>

            <section className="portal-card" id="provider-profile">
              <div className="portal-section-heading">
                <div><p className="portal-eyebrow">YOUR DETAILS</p><h2>Provider profile</h2></div>
              </div>
              {profile && (
                <div className="portal-profile-grid">
                  <div><span>Full name</span><strong>{profile.name}</strong></div>
                  <div><span>Email</span><strong>{profile.email}</strong></div>
                  <div><span>Mobile</span><strong>{profile.mobileNumber}</strong></div>
                  <div><span>Experience</span><strong>{profile.experienceYears} years</strong></div>
                  <div><span>Skills</span><strong>{profile.skills}</strong></div>
                  <div><span>Service address</span><strong>{profile.address}</strong></div>
                </div>
              )}
              {profile?.categories?.length > 0 && (
                <div className="provider-services-offered">
                  <p className="portal-eyebrow">SERVICES OFFERED</p>
                  <div>
                    {profile.categories.map((category) => (
                      <span key={category.id}>{category.name}</span>
                    ))}
                  </div>
                </div>
              )}
              <form className="portal-upload-form" onSubmit={uploadDocument}>
                <div><h3>Required document</h3><p>Upload a PDF, JPG, JPEG, or PNG file (maximum 5 MB).</p></div>
                <input name="document" type="file" accept=".pdf,.jpg,.jpeg,.png" required />
                <button className="portal-primary-button" type="submit" disabled={uploading}>
                  {uploading ? "Uploading…" : "Upload document"}
                </button>
              </form>
            </section>
          </>
        )}
      </main>
    </div>
  );
}

export default ProviderDashboard;
