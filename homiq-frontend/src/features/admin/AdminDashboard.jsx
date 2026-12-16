import { useCallback, useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import api from "../../services/api";
import authService from "../auth/services/authService";
import NotificationBell from "../notification/NotificationBell";

const navigation = [
  ["overview", "Overview", "◫"],
  ["customers", "Customers", "♙"],
  ["providers", "Providers", "⌂"],
  ["bookings", "Bookings", "▤"],
  ["services", "Service categories", "✦"],
  ["administrators", "Manage Admins", "♙"],
  ["audit", "Audit log", "⌕"],
];

function AdminDashboard() {
  const navigate = useNavigate();
  const [section, setSection] = useState("overview");
  const [customers, setCustomers] = useState([]);
  const [providers, setProviders] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [categories, setCategories] = useState([]);
  const [auditLogs, setAuditLogs] = useState([]);
  const [admins, setAdmins] = useState([]);
  const [invitations, setInvitations] = useState([]);
  const [search, setSearch] = useState("");
  const [bookingStatus, setBookingStatus] = useState("ALL");
  const [categoryForm, setCategoryForm] = useState({ name: "", description: "" });
  const [editingCategory, setEditingCategory] = useState(null);
  const [inviteEmail, setInviteEmail] = useState("");
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const loadDashboard = useCallback(async () => {
    try {
      const [
        customerResponse,
        providerResponse,
        bookingResponse,
        categoryResponse,
        adminResponse,
        invitationResponse,
        logsResponse,
      ] =
        await Promise.all([
          api.get("/admin/customers"),
          api.get("/admin/providers"),
          api.get("/bookings"),
          api.get("/service-categories"),
          api.get("/admin/admins"),
          api.get("/admin/invitations"),
          api.get("/admin/audit-logs"),
        ]);
      setCustomers(customerResponse.data);
      setProviders(providerResponse.data);
      setBookings(bookingResponse.data);
      setCategories(categoryResponse.data);
      setAdmins(adminResponse.data);
      setInvitations(invitationResponse.data);
      setAuditLogs(logsResponse.data);
    } catch (err) {
      setError(err.response?.data?.message || "Unable to load administrative data.");
      if (err.response?.status === 401) {
        navigate("/admin/login", { replace: true });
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

  const filteredCustomers = useMemo(() => customers.filter((customer) =>
    `${customer.name} ${customer.email} ${customer.status}`.toLowerCase().includes(search.toLowerCase())
  ), [customers, search]);
  const filteredProviders = useMemo(() => providers.filter((provider) =>
    `${provider.name} ${provider.email} ${provider.status}`.toLowerCase().includes(search.toLowerCase())
  ), [providers, search]);
  const filteredBookings = useMemo(() => bookings.filter((booking) =>
    (bookingStatus === "ALL" || booking.status === bookingStatus)
      && `${booking.id} ${booking.serviceName} ${booking.customerName} ${booking.status}`.toLowerCase().includes(search.toLowerCase())
  ), [bookings, bookingStatus, search]);

  async function changeStatus(path, body, successText) {
    setBusy(true);
    setError("");
    setNotice("");
    try {
      await api.patch(path, body);
      setNotice(successText);
      await loadDashboard();
    } catch (err) {
      setError(err.response?.data?.message || "Could not update this account.");
    } finally {
      setBusy(false);
    }
  }

  async function saveCategory(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    setNotice("");
    try {
      if (editingCategory) {
        await api.put(`/service-categories/${editingCategory.id}`, categoryForm);
        setNotice("Service category updated.");
      } else {
        await api.post("/service-categories", categoryForm);
        setNotice("Service category created.");
      }
      setCategoryForm({ name: "", description: "" });
      setEditingCategory(null);
      await loadDashboard();
    } catch (err) {
      setError(err.response?.data?.message || "Could not save this category.");
    } finally {
      setBusy(false);
    }
  }

  async function deleteCategory(category) {
    if (!window.confirm(`Delete “${category.name}”?`)) return;
    setBusy(true);
    setError("");
    try {
      await api.delete(`/service-categories/${category.id}`);
      setNotice("Service category deleted.");
      await loadDashboard();
    } catch (err) {
      setError(err.response?.data?.message || "Could not delete this category.");
    } finally {
      setBusy(false);
    }
  }

  async function resendInvitation(invitation) {
    setBusy(true);
    setError("");
    setNotice("");
    try {
      await api.post(`/admin/invitations/${invitation.id}/resend`);
      setNotice("Invitation resent.");
      await loadDashboard();
    } catch (err) {
      setError(err.response?.data?.message || "Could not resend invitation.");
    } finally {
      setBusy(false);
    }
  }

  async function cancelInvitation(invitation) {
    if (!window.confirm(`Cancel the invitation for ${invitation.email}?`)) return;
    setBusy(true);
    setError("");
    setNotice("");
    try {
      await api.post(`/admin/invitations/${invitation.id}/cancel`);
      setNotice("Invitation cancelled.");
      await loadDashboard();
    } catch (err) {
      setError(err.response?.data?.message || "Could not cancel invitation.");
    } finally {
      setBusy(false);
    }
  }

  async function revokeAdmin(admin) {
    if (!window.confirm(
      `Revoke ADMIN access for ${admin.email}? This cannot be undone.`)) return;
    setBusy(true);
    setError("");
    setNotice("");
    try {
      await api.delete(`/admin/admins/${admin.id}`);
      setNotice("ADMIN role revoked.");
      await loadDashboard();
    } catch (err) {
      setError(err.response?.data?.message || "Could not revoke ADMIN role.");
    } finally {
      setBusy(false);
    }
  }

  async function inviteAdmin(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    setNotice("");
    try {
      await api.post("/admin/invitations", { email: inviteEmail });
      setInviteEmail("");
      setNotice("Admin invitation sent.");
      await loadDashboard();
    } catch (err) {
      setError(err.response?.data?.message || "Could not send invitation.");
    } finally {
      setBusy(false);
    }

  }

  async function logout() {
    try {
      await authService.logout();
    } finally {
      navigate("/admin/login", { replace: true });
    }
  }

  const pendingProviders = providers.filter((provider) => provider.status === "PENDING_APPROVAL").length;
  const activeBookings = bookings.filter((booking) =>
    ["PENDING_ASSIGNMENT", "ASSIGNED", "ACCEPTED", "IN_PROGRESS"].includes(booking.status)
  ).length;
  const completedBookings = bookings.filter((booking) => booking.status === "COMPLETED").length;
  const activeProviders = providers.filter(
    (provider) => ["ACTIVE", "APPROVED"].includes(provider.status)
  ).length;
  const pendingBookings = bookings.filter(
    (booking) => ["PENDING_ASSIGNMENT", "ASSIGNED", "ACCEPTED", "IN_PROGRESS"].includes(booking.status)
  ).length;
  const statusCounts = bookings.reduce((counts, booking) => {
    const status = booking.status || "UNKNOWN";
    counts[status] = (counts[status] || 0) + 1;
    return counts;
  }, {});
  const statusDistribution = Object.entries(statusCounts).sort(
    ([, left], [, right]) => right - left
  );
  const maxStatusCount = Math.max(1, ...statusDistribution.map(([, count]) => count));

  return (
    <div className="admin-shell">
      <aside className="admin-sidebar">
        <button type="button" className="portal-brand admin-brand" onClick={() => setSection("overview")}>
          <span className="portal-brand-mark">H</span><span>Homi<span>Q</span><small>CONTROL CENTER</small></span>
        </button>
        <p className="admin-nav-label">WORKSPACE</p>
        <nav className="admin-nav" aria-label="Admin sections">
          {navigation.map(([key, label, icon]) => (
            <button type="button" key={key} className={section === key ? "is-active" : ""}
              onClick={() => { setSection(key); setSearch(""); }}>
              <span aria-hidden="true">{icon}</span>{label}
              {key === "providers" && pendingProviders > 0 && <b>{pendingProviders}</b>}
            </button>
          ))}
        </nav>
        <div className="admin-sidebar-bottom">
          <span className="admin-role-chip">ADMIN</span>
          <button type="button" onClick={logout}>↪ Sign out</button>
        </div>
      </aside>

      <main className="admin-main">
        <header className="admin-topbar">
          <div className="admin-breadcrumb">HomiQ <span>/</span> {navigation.find(([key]) => key === section)?.[1] || (section === "audit" ? "Audit log" : "Administrators")}</div>
          <div className="admin-topbar-actions">
            <NotificationBell />
            <button type="button" className="portal-outline-button" onClick={loadDashboard}>↻ Refresh data</button>
          </div>
        </header>
        <div className="admin-page-content">
          {error && <div className="portal-alert portal-alert-error" role="alert">{error}</div>}
          {notice && <div className="portal-alert portal-alert-success" role="status">{notice}</div>}
          {loading ? (
            <div className="portal-loading" role="status">Loading HomiQ administration…</div>
          ) : (
            <>
              {section === "overview" && (
                <>
                  <section className="admin-page-heading">
                    <div><p className="portal-eyebrow">OVERVIEW</p><h1>Good day, admin.</h1><p>Live operational data from HomiQ accounts and bookings.</p></div>
                  </section>
                  <div className="admin-metric-grid">
                    <Metric label="Customers" value={customers.length} icon="♙" tone="blue" />
                    <Metric label="Service providers" value={providers.length} icon="⌂" tone="teal" />
                    <Metric label="Awaiting approval" value={pendingProviders} icon="◷" tone="amber" />
                    <Metric label="Total bookings" value={bookings.length} icon="▤" tone="violet" />
                    <Metric label="Active providers" value={activeProviders} icon="✓" tone="green" />
                    <Metric label="Pending bookings" value={pendingBookings} icon="◷" tone="rose" />
                  </div>
                  <section className="admin-overview-grid">
                    <article className="admin-panel">
                      <div className="admin-panel-heading"><div><p className="portal-eyebrow">BOOKING ACTIVITY</p><h2>Service requests</h2></div></div>
                      <div className="admin-booking-summary">
                        <div><strong>{activeBookings}</strong><span>Active</span></div>
                        <div><strong>{completedBookings}</strong><span>Completed</span></div>
                        <div><strong>{bookings.filter((booking) => booking.status === "CANCELLED").length}</strong><span>Cancelled</span></div>
                      </div>
                      <button type="button" className="admin-inline-link" onClick={() => setSection("bookings")}>Review all bookings →</button>
                    </article>
                    <article className="admin-panel admin-approval-panel">
                      <p className="portal-eyebrow">PROVIDER ONBOARDING</p>
                      <h2>{pendingProviders ? `${pendingProviders} provider${pendingProviders === 1 ? "" : "s"} need review` : "No pending approvals"}</h2>
                      <p>New provider accounts require an admin decision before job access.</p>
                      <button type="button" className="portal-primary-button" onClick={() => setSection("providers")}>Review providers</button>
                    </article>
                  </section>
                  <section className="admin-analytics-grid">
                    <article className="admin-panel admin-status-chart">
                      <div className="admin-panel-heading"><div><p className="portal-eyebrow">REPORTS & ANALYTICS</p><h2>Booking status distribution</h2></div></div>
                      {statusDistribution.length === 0 ? (
                        <EmptyTable label="No booking data available yet." />
                      ) : (
                        <div className="admin-chart-bars">
                          {statusDistribution.map(([status, count]) => (
                            <div className="admin-chart-row" key={status}>
                              <span>{status.replaceAll("_", " ")}</span>
                              <div><i style={{ width: `${Math.max(8, (count / maxStatusCount) * 100)}%` }} /></div>
                              <strong>{count}</strong>
                            </div>
                          ))}
                        </div>
                      )}
                    </article>
                    <article className="admin-panel admin-revenue-panel">
                      <p className="portal-eyebrow">REVENUE OVERVIEW</p>
                      <h2>Pricing data unavailable</h2>
                      <p>HomiQ currently stores booking status and service details, but does not store transaction prices. Revenue totals cannot be calculated without changing the existing data model.</p>
                      <span className="admin-data-note">No fake revenue data is shown.</span>
                    </article>
                  </section>
                  <section className="admin-panel">
                    <div className="admin-panel-heading">
                      <div><p className="portal-eyebrow">LATEST ACTIVITY</p><h2>Recent bookings</h2></div>
                      <button type="button" className="admin-inline-link" onClick={() => setSection("bookings")}>View all →</button>
                    </div>
                    <BookingTable bookings={bookings.slice(0, 5)} />
                  </section>
                </>
              )}

              {section === "customers" && (
                <section className="admin-panel">
                  <ListHeading title="Customers" description={`${customers.length} customer accounts`} search={search} setSearch={setSearch} />
                  <div className="admin-table-wrap">
                    <table className="admin-table"><thead><tr><th>Customer</th><th>Email</th><th>Status</th><th>Account action</th></tr></thead>
                      <tbody>{filteredCustomers.map((customer) => (
                        <tr key={customer.id}><td><strong>{customer.name}</strong><small>Customer #{customer.id}</small></td>
                          <td>{customer.email}</td><td><StatusPill value={customer.status} /></td>
                          <td><button className="admin-row-action" type="button" disabled={busy}
                            onClick={() => changeStatus(`/admin/customers/${customer.id}/status`, { status: customer.status === "BLOCKED" ? "ACTIVE" : "BLOCKED" }, "Customer status updated.")}>
                            {customer.status === "BLOCKED" ? "Unblock" : "Block"}
                          </button></td></tr>
                      ))}</tbody>
                    </table>
                    {filteredCustomers.length === 0 && <EmptyTable label="No customers match your search." />}
                  </div>
                </section>
              )}

              {section === "providers" && (
                <section className="admin-panel">
                  <ListHeading title="Service providers" description={`${pendingProviders} awaiting approval · ${providers.length} total`} search={search} setSearch={setSearch} />
                  <div className="admin-table-wrap">
                    <table className="admin-table"><thead><tr><th>Provider</th><th>Email</th><th>Status</th><th>Review / access</th></tr></thead>
                      <tbody>{filteredProviders.map((provider) => (
                        <tr key={provider.id}><td><strong>{provider.name}</strong><small>Provider #{provider.id}</small></td>
                          <td>{provider.email}</td><td><StatusPill value={provider.status} /></td>
                          <td className="admin-actions-cell">
                            {provider.status === "PENDING_APPROVAL" ? <>
                              <button className="admin-row-action positive" disabled={busy} onClick={() => changeStatus(`/admin/providers/${provider.id}/status`, { status: "APPROVED" }, "Provider approved.")}>Approve</button>
                              <button className="admin-row-action negative" disabled={busy} onClick={() => changeStatus(`/admin/providers/${provider.id}/status`, { status: "REJECTED" }, "Provider rejected.")}>Reject</button>
                            </> : provider.status === "APPROVED" ? (
                              <button className="admin-row-action negative" disabled={busy} onClick={() => changeStatus(`/admin/providers/${provider.id}/status`, { status: "SUSPENDED" }, "Provider suspended.")}>Suspend</button>
                            ) : provider.status === "SUSPENDED" ? (
                              <button className="admin-row-action positive" disabled={busy} onClick={() => changeStatus(`/admin/providers/${provider.id}/status`, { status: "APPROVED" }, "Provider reactivated.")}>Reactivate</button>
                            ) : <span className="table-muted">No action available</span>}
                          </td></tr>
                      ))}</tbody>
                    </table>
                    {filteredProviders.length === 0 && <EmptyTable label="No providers match your search." />}
                  </div>
                </section>
              )}

              {section === "bookings" && (
                <section className="admin-panel">
                  <ListHeading title="Bookings" description={`${bookings.length} service requests`} search={search} setSearch={setSearch}>
                    <select className="admin-filter" aria-label="Filter bookings by status" value={bookingStatus} onChange={(event) => setBookingStatus(event.target.value)}>
                      <option value="ALL">All statuses</option>
                      {[...new Set(bookings.map((booking) => booking.status))].map((status) => <option key={status}>{status}</option>)}
                    </select>
                  </ListHeading>
                  <BookingTable bookings={filteredBookings} />
                </section>
              )}

              {section === "services" && (
                <section className="admin-services-layout">
                  <article className="admin-panel">
                    <div className="admin-panel-heading"><div><p className="portal-eyebrow">{editingCategory ? "EDIT CATEGORY" : "SERVICE CATALOG"}</p><h2>{editingCategory ? "Update category" : "Add a category"}</h2></div></div>
                    <form className="admin-form" onSubmit={saveCategory}>
                      <label>Category name<input value={categoryForm.name} maxLength={100} required onChange={(event) => setCategoryForm({ ...categoryForm, name: event.target.value })} /></label>
                      <label>Description<textarea value={categoryForm.description} maxLength={500} rows={3} onChange={(event) => setCategoryForm({ ...categoryForm, description: event.target.value })} /></label>
                      <div className="admin-form-actions">
                        <button className="portal-primary-button" type="submit" disabled={busy}>{busy ? "Saving…" : editingCategory ? "Save changes" : "Add category"}</button>
                        {editingCategory && <button className="portal-outline-button" type="button" onClick={() => { setEditingCategory(null); setCategoryForm({ name: "", description: "" }); }}>Cancel</button>}
                      </div>
                    </form>
                  </article>
                  <article className="admin-panel">
                    <div className="admin-panel-heading"><div><p className="portal-eyebrow">CURRENT CATALOG</p><h2>Service categories</h2></div></div>
                    <div className="admin-category-list">
                      {categories.map((category) => (
                        <div className="admin-category-row" key={category.id}>
                          <span className="category-symbol">✦</span>
                          <div><strong>{category.name}</strong><small>{category.description || "No description"}</small></div>
                          <StatusPill value={category.active ? "ACTIVE" : "INACTIVE"} />
                          <button type="button" className="admin-row-action" disabled={busy}
                            onClick={() => { setEditingCategory(category); setCategoryForm({ name: category.name, description: category.description || "" }); }}>Edit</button>
                          <button type="button" className="admin-row-action negative" disabled={busy}
                            onClick={() => deleteCategory(category)}>Delete</button>
                        </div>
                      ))}
                      {categories.length === 0 && <EmptyTable label="No categories have been created yet." />}
                    </div>
                    <p className="admin-note">Category activation is not available in the current API; the catalog supports create, edit, and delete.</p>
                  </article>
                </section>
              )}

              {section === "administrators" && (
                <>
                  <section className="admin-panel admin-admin-creation">
                    <div className="admin-panel-heading">
                      <div><p className="portal-eyebrow">ADMIN INVITATIONS</p><h2>Manage Admins</h2><p>Invite another person. ADMIN access is granted only after the invitation is accepted.</p></div>
                    </div>
                    <form className="admin-form" onSubmit={inviteAdmin}>
                      <label>Email address<input type="email" value={inviteEmail} required
                        onChange={(event) => setInviteEmail(event.target.value)} /></label>
                      <button className="portal-primary-button" type="submit" disabled={busy}>{busy ? "Sending…" : "Send Admin Invitation"}</button>
                    </form>
                  </section>

                  <section className="admin-panel">
                    <div className="admin-panel-heading"><div><p className="portal-eyebrow">ACTIVE ADMINS</p><h2>Administrator accounts</h2><p>{admins.length} active or inactive ADMIN accounts</p></div></div>
                    <div className="admin-table-wrap"><table className="admin-table">
                      <thead><tr><th>Administrator</th><th>Email</th><th>Status</th><th>Action</th></tr></thead>
                      <tbody>{admins.map((admin) => (
                        <tr key={admin.id}><td><strong>{admin.name}</strong><small>Admin #{admin.id}</small></td><td>{admin.email}</td><td><StatusPill value={admin.status} /></td>
                          <td><button type="button" className="admin-row-action negative" disabled={busy} onClick={() => revokeAdmin(admin)}>Revoke ADMIN</button></td></tr>
                      ))}</tbody>
                    </table>{admins.length === 0 && <EmptyTable label="No ADMIN accounts found." />}</div>
                  </section>

                  <section className="admin-panel">
                    <div className="admin-panel-heading"><div><p className="portal-eyebrow">INVITATION HISTORY</p><h2>Pending invitations</h2><p>All invitation status and resend history.</p></div></div>
                    <div className="admin-table-wrap"><table className="admin-table">
                      <thead><tr><th>Email</th><th>Inviter</th><th>Status</th><th>Expires</th><th>Actions</th></tr></thead>
                      <tbody>{invitations.map((invitation) => (
                        <tr key={invitation.id}><td>{invitation.email}</td><td>{invitation.inviterName}<small>{invitation.inviterEmail}</small></td>
                          <td><StatusPill value={invitation.status} /></td><td>{invitation.expiresAt ? new Date(invitation.expiresAt).toLocaleString() : "—"}</td>
                          <td className="admin-actions-cell">
                            {["PENDING", "EXPIRED", "FAILED"].includes(invitation.status) && <button type="button" className="admin-row-action" disabled={busy} onClick={() => resendInvitation(invitation)}>Resend</button>}
                            {invitation.status === "PENDING" && <button type="button" className="admin-row-action negative" disabled={busy} onClick={() => cancelInvitation(invitation)}>Cancel</button>}
                          </td></tr>
                      ))}</tbody>
                    </table>{invitations.length === 0 && <EmptyTable label="No invitations have been sent." />}</div>
                  </section>
                </>
              )}

              {section === "audit" && (
                <section className="admin-panel">
                  <div className="admin-panel-heading"><div><p className="portal-eyebrow">ADMIN</p><h2>Administrative audit log</h2><p>Administrative operations recorded by the backend.</p></div></div>
                  <div className="admin-table-wrap"><table className="admin-table">
                    <thead><tr><th>Action</th><th>Actor ID</th><th>Details</th><th>Time</th></tr></thead>
                    <tbody>{auditLogs.map((log) => <tr key={log.id}><td><StatusPill value={log.action} /></td><td>{log.actorId}</td><td>{log.details}</td><td>{log.createdAt ? new Date(log.createdAt).toLocaleString() : "—"}</td></tr>)}</tbody>
                  </table>{auditLogs.length === 0 && <EmptyTable label="No administrative audit events found." />}</div>
                </section>
              )}
            </>
          )}
        </div>
      </main>
    </div>
  );
}

function Metric({ label, value, icon, tone }) {
  return <article className="admin-metric-card"><span className={`admin-metric-icon ${tone}`}>{icon}</span><div><span>{label}</span><strong>{value}</strong></div><i aria-hidden="true">↗</i></article>;
}

function ListHeading({ title, description, search, setSearch, children }) {
  return <div className="admin-panel-heading admin-list-heading">
    <div><p className="portal-eyebrow">MANAGEMENT</p><h2>{title}</h2><p>{description}</p></div>
    <div className="admin-list-tools">{children}<label className="admin-search"><span aria-hidden="true">⌕</span><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search..." aria-label={`Search ${title}`} /></label></div>
  </div>;
}

function StatusPill({ value }) {
  const tone = (value || "unknown").toLowerCase().replaceAll("_", "-");
  return <span className={`admin-status-pill ${tone}`}>{(value || "UNKNOWN").replaceAll("_", " ")}</span>;
}

function EmptyTable({ label }) {
  return <div className="admin-empty-table">{label}</div>;
}

function BookingTable({ bookings }) {
  return <div className="admin-table-wrap"><table className="admin-table">
    <thead><tr><th>Booking</th><th>Service</th><th>Customer</th><th>Scheduled</th><th>Status</th></tr></thead>
    <tbody>{bookings.map((booking) => <tr key={booking.id}>
      <td><strong>#{booking.id}</strong></td><td>{booking.serviceName}</td>
      <td>{booking.customerName}<small>{booking.customerPhone}</small></td>
      <td>{booking.scheduledAt ? new Date(booking.scheduledAt).toLocaleString() : "—"}</td>
      <td><StatusPill value={booking.status} /></td>
    </tr>)}</tbody>
  </table>{bookings.length === 0 && <EmptyTable label="No bookings match this view." />}</div>;
}

export default AdminDashboard;
