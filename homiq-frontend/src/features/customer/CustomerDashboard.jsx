
import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import "./CustomerDashboard.css";

import authService from "../auth/services/authService";
import NotificationBell from "../notification/NotificationBell";
import { getNotifications } from "../notification/notificationApi";
import api from "../../services/api";

function CustomerDashboard() {
  const navigate = useNavigate();

  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);
  const [customer, setCustomer] = useState(null);
  const [bookings, setBookings] = useState([]);
  const [availableCategories, setAvailableCategories] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [pageError, setPageError] = useState("");
  const [loading, setLoading] = useState(true);
  const [serviceSearch, setServiceSearch] = useState("");
  const [selectedBooking, setSelectedBooking] = useState(null);

  useEffect(() => {
    let active = true;

    async function loadCustomer() {
      try {
        const [
          result,
          bookingResponse,
          availabilityResponse,
          notificationResponse,
        ] = await Promise.all([
          authService.getCurrentCustomer(),
          api.get("/bookings"),
          api.get("/service-availability/categories"),
          getNotifications(),
        ]);

        if (active && result) {
          setCustomer(result);
          const list = Array.isArray(bookingResponse.data)
            ? bookingResponse.data
            : [];

          setBookings(list);
          setAvailableCategories(
            Array.isArray(availabilityResponse.data)
              ? availabilityResponse.data
              : []
          );
          setNotifications(
            Array.isArray(notificationResponse)
              ? notificationResponse
              : []
          );
        }
      } catch (error) {
        if (active) {
          setPageError(error.response?.data?.message || "We couldn't load your dashboard.");
          if (error.response?.status === 401) {
            navigate("/login", { replace: true });
          }
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    loadCustomer();
    const availabilityTimer = window.setInterval(loadCustomer, 15000);

    return () => {
      active = false;
      window.clearInterval(availabilityTimer);
    };
  }, [navigate]);

  function goToBooking() {
    navigate("/booking");
  }

  function goToBookings() {
    document.getElementById("booking-history")?.scrollIntoView({
      behavior: "smooth",
      block: "start",
    });
  }

  async function showBookingDetails(bookingId) {
    try {
      const response = await api.get(`/bookings/${bookingId}`);
      setSelectedBooking(response.data);
    } catch (error) {
      setPageError(error.response?.data?.message || "Unable to load booking details.");
    }
  }

  function goToProfile() {
    setProfileOpen(false);
    navigate("/customer/profile");
  }

  async function handleLogout() {
    try {
      await authService.logout();
    } catch (error) {
      setPageError(error.response?.data?.message || "Signed out locally; server logout could not be confirmed.");
    } finally {
      navigate("/login");
    }
  }

  const name =
    customer?.name ||
    customer?.fullName ||
    customer?.firstName ||
    "Customer";

  const upcomingBookings = bookings.filter((booking) =>
    ["PENDING", "PENDING_ASSIGNMENT", "ASSIGNED", "CONFIRMED", "UPCOMING", "ACCEPTED", "IN_PROGRESS"].includes(
      String(booking.status || "").toUpperCase()
    )
  );

  const completedBookings = bookings.filter(
    (booking) =>
      String(booking.status || "").toUpperCase() === "COMPLETED"
  );

  const pendingBookings = bookings.filter((booking) =>
    ["PENDING", "PENDING_ASSIGNMENT"].includes(
      String(booking.status || "").toUpperCase()
    )
  );

  function serviceIcon(name = "") {
    const key = name.toLowerCase();
    if (key.includes("clean")) return "✦";
    if (key.includes("plumb")) return "⌁";
    if (key.includes("electric")) return "ϟ";
    if (key.includes("paint")) return "◒";
    if (key.includes("repair")) return "⚒";
    return "⌂";
  }

  const visibleCategories = availableCategories.filter((category) =>
    category.name.toLowerCase().includes(serviceSearch.trim().toLowerCase())
  );

  function formatDate(value) {
    if (!value) return "Date not available";

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) return value;

    return date.toLocaleDateString("en-IN", {
      day: "numeric",
      month: "short",
      year: "numeric",
    });
  }

  return (
    <div className="hq-dashboard">
      {/* Header */}
      <header className="hq-header">
        <div className="hq-header-left">
          <button
            type="button"
            className="hq-icon-button"
            onClick={() => {
              setSidebarOpen((open) => !open);
              setProfileOpen(false);
            }}
            aria-label="Toggle navigation menu"
            aria-expanded={sidebarOpen}
          >
            ☰
          </button>

          <button
            type="button"
            className="hq-brand"
            onClick={() => navigate("/customer/dashboard")}
          >
            <span className="hq-brand-mark">H</span>
            <span>Homi<span className="hq-brand-accent">Q</span></span>
          </button>
        </div>

        <div className="hq-header-actions">
          <NotificationBell />

          <button
            type="button"
            className="hq-profile-trigger"
            onClick={() => {
              setProfileOpen((open) => !open);
              setSidebarOpen(false);
            }}
            aria-label="Toggle profile panel"
            aria-expanded={profileOpen}
          >
            <span className="hq-avatar">
              {name.charAt(0).toUpperCase()}
            </span>
            <span className="hq-profile-trigger-name">{name}</span>
            <span aria-hidden="true">⌄</span>
          </button>
        </div>
      </header>

      {/* Click-to-open sidebar */}
      {sidebarOpen && (
        <>
          <button
            type="button"
            className="hq-overlay"
            aria-label="Close navigation menu"
            onClick={() => setSidebarOpen(false)}
          />

          <aside className="hq-sidebar">
            <div className="hq-sidebar-heading">
              <span>MENU</span>
              <button
                type="button"
                className="hq-close-button"
                onClick={() => setSidebarOpen(false)}
                aria-label="Close menu"
              >
                ×
              </button>
            </div>

            <button
              type="button"
              className="hq-menu-item active"
              onClick={() => {
                setSidebarOpen(false);
                navigate("/customer/dashboard");
              }}
            >
              <span>▦</span> Dashboard
            </button>

            <button
              type="button"
              className="hq-menu-item"
              onClick={() => {
                setSidebarOpen(false);
                goToBooking();
              }}
            >
              <span>＋</span> Book a Service
            </button>

            <button
              type="button"
              className="hq-menu-item"
              onClick={() => {
                setSidebarOpen(false);
                goToBookings();
              }}
            >
              <span>▤</span> My Bookings
            </button>

            <button
              type="button"
              className="hq-menu-item"
              onClick={() => {
                setSidebarOpen(false);
                goToProfile();
              }}
            >
              <span>♙</span> My Profile
            </button>

            <button
              type="button"
              className="hq-menu-item"
              onClick={() => {
                setSidebarOpen(false);
                goToProfile();
              }}
            >
              <span>⚙</span> Settings
            </button>

            <div className="hq-sidebar-bottom">
              <p>Your home, in good hands.</p>
              <span>Manage bookings and profile details from this dashboard.</span>
            </div>
          </aside>
        </>
      )}

      {/* Click-to-open profile panel */}
      {profileOpen && (
        <>
          <button
            type="button"
            className="hq-profile-overlay"
            aria-label="Close profile panel"
            onClick={() => setProfileOpen(false)}
          />

          <aside className="hq-profile-panel">
            <div className="hq-panel-heading">
              <h3>My Account</h3>
              <button
                type="button"
                className="hq-close-button"
                onClick={() => setProfileOpen(false)}
                aria-label="Close profile"
              >
                ×
              </button>
            </div>

            <div className="hq-panel-user">
              <span className="hq-avatar hq-avatar-large">
                {name.charAt(0).toUpperCase()}
              </span>
              <h3>{name}</h3>
              <p>{customer?.email || "Welcome to HomiQ"}</p>
            </div>

            <button
              type="button"
              className="hq-panel-action"
              onClick={goToProfile}
            >
              <span>♙</span>
              <span>Edit Profile</span>
              <span>›</span>
            </button>

            <button
              type="button"
              className="hq-panel-action"
              onClick={() => {
                setProfileOpen(false);
                goToProfile();
              }}
            >
              <span>⚙</span>
              <span>Account Settings</span>
              <span>›</span>
            </button>

            <button
              type="button"
              className="hq-panel-logout"
              onClick={handleLogout}
            >
              ↪ Sign Out
            </button>
          </aside>
        </>
      )}

      {/* Main dashboard */}
      <main className="hq-main">
        {pageError && <p className="dashboard-alert" role="alert">{pageError}</p>}
        {loading && <div className="dashboard-loading" role="status">Loading your HomiQ dashboard…</div>}
        <div className="hq-welcome-row">
          <div>
            <p className="hq-eyebrow">CUSTOMER DASHBOARD</p>
            <h1>Welcome back, {name}!</h1>
            <p className="hq-subtitle">
              Your home deserves the best care. Let’s make it happen.
            </p>
          </div>

          <button
            type="button"
            className="hq-primary-button"
            onClick={goToBooking}
          >
            + Book a Service
          </button>
        </div>

        {/* Hero image: place the image file in public/images */}
        <section className="hq-hero">
          <div className="hq-hero-content">
            <span className="hq-hero-label">HOMIQ HOME SERVICES</span>
            <h2>A happier home starts here.</h2>
            <p>
              Trusted professionals for cleaning, repairs and everyday
              home care — all in one place.
            </p>
            <button
              type="button"
              className="hq-hero-button"
              onClick={goToBooking}
            >
              Explore Services <span>→</span>
            </button>
          </div>
          <div className="hq-hero-image" role="img" aria-label="Professional helping with home cleaning" />
        </section>

        {/* Stats */}
        <section className="hq-stats-grid">
          <article className="hq-stat-card">
            <div className="hq-stat-icon mint">▤</div>
            <div>
              <p>Total Bookings</p>
              <h2>{bookings.length}</h2>
              <span>All your service requests</span>
            </div>
          </article>

          <article className="hq-stat-card">
            <div className="hq-stat-icon amber">◷</div>
            <div>
              <p>Pending Requests</p>
              <h2>{pendingBookings.length}</h2>
              <span>Waiting for provider assignment</span>
            </div>
          </article>

          <article className="hq-stat-card">
            <div className="hq-stat-icon blue">◷</div>
            <div>
              <p>Upcoming Bookings</p>
              <h2>{upcomingBookings.length}</h2>
              <span>Scheduled or in progress</span>
            </div>
          </article>

          <article className="hq-stat-card">
            <div className="hq-stat-icon orange">✓</div>
            <div>
              <p>Completed Services</p>
              <h2>{completedBookings.length}</h2>
              <span>Services completed</span>
            </div>
          </article>
        </section>

        {/* Popular services */}
        <section className="hq-section" id="popular-services">
          <div className="hq-section-heading">
            <div>
              <h2>Services for your home</h2>
              <p>Browse the categories currently available on HomiQ.</p>
              <span className="hq-section-count">
                {visibleCategories.length} available
              </span>
            </div>
          </div>

          <div className="dashboard-search-row">
            <label className="dashboard-search">
              <span aria-hidden="true">⌕</span>
              <input aria-label="Search services" placeholder="Search available services"
                value={serviceSearch} onChange={(event) => setServiceSearch(event.target.value)} />
            </label>
            {serviceSearch && (
              <button type="button" className="dashboard-search-clear"
                onClick={() => setServiceSearch("")}>Clear</button>
            )}
          </div>

          <div className="hq-services-grid">
            {visibleCategories.map((service) => (
              <article className="hq-service-card" key={service.id}>
                <div className="hq-service-icon">{serviceIcon(service.name)}</div>
                <h3>{service.name}</h3>
                <p>{service.description || "A service option for your home."}</p>
                <span className="hq-service-availability">
                  {service.providerCount} provider{service.providerCount === 1 ? "" : "s"} available
                </span>
                <button
                  type="button"
                  onClick={() => navigate(`/booking?categoryId=${service.id}`)}
                  className="hq-service-button"
                >
                  Book this service <span>→</span>
                </button>
              </article>
            ))}
            {!loading && visibleCategories.length === 0 && (
              <p className="dashboard-empty-inline">
                {serviceSearch ? "No available services match that search." : "No services currently have an available provider."}
              </p>
            )}
          </div>
        </section>

        <section className="hq-section hq-recent-activity">
          <div className="hq-section-heading">
            <div>
              <h2>Recent activity</h2>
              <p>Latest updates related to your HomiQ account.</p>
            </div>
          </div>
          <div className="hq-activity-card">
            {notifications.length === 0 ? (
              <div className="hq-empty-state compact">
                <span>◉</span>
                <h3>No recent activity</h3>
                <p>Booking updates and account notices will appear here.</p>
              </div>
            ) : (
              notifications.slice(0, 4).map((notification) => (
                <article className="hq-activity-row" key={notification.id}>
                  <span className={`hq-activity-dot ${notification.read ? "is-read" : ""}`} />
                  <div>
                    <strong>{notification.title}</strong>
                    <p>{notification.message}</p>
                  </div>
                  <time>{notification.createdAt
                    ? new Date(notification.createdAt).toLocaleString()
                    : "Recently"}</time>
                </article>
              ))
            )}
          </div>
        </section>

        {/* Recent bookings */}
        <section className="hq-section" id="booking-history">
          <div className="hq-section-heading">
            <div>
              <h2>Recent Bookings</h2>
              <p>Keep track of your latest home services.</p>
            </div>
            <button
              type="button"
              className="hq-text-button"
              onClick={goToBookings}
            >
              View All →
            </button>
          </div>

          <div className="hq-bookings-card">
            {bookings.length === 0 ? (
              <div className="hq-empty-state">
                <span>🏡</span>
                <h3>No bookings yet</h3>
                <p>Your service bookings will appear here.</p>
                <button
                  type="button"
                  className="hq-primary-button"
                  onClick={goToBooking}
                >
                  Book your first service
                </button>
              </div>
            ) : (
              <div className="hq-booking-list">
                {bookings.slice(0, 5).map((booking, index) => (
                  <div
                    className="hq-booking-row"
                    key={booking.id || booking.bookingId || index}
                  >
                    <div className="hq-booking-icon">🏠</div>
                    <div className="hq-booking-details">
                      <h3>
                        {booking.serviceName ||
                          booking.serviceCategory?.name ||
                          booking.service?.name ||
                          "Home Service"}
                      </h3>
                      <p>
                        {formatDate(
                          booking.bookingDate ||
                            booking.scheduledDate ||
                            booking.createdAt
                        )}
                      </p>
                    </div>
                    <span
                      className={`hq-status status-${String(
                        booking.status || "pending"
                      ).toLowerCase()}`}
                    >
                      {booking.status || "Pending"}
                    </span>
                    <button
                      type="button"
                      className="hq-detail-button"
                      onClick={() => showBookingDetails(booking.id)}
                    >
                      Details
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>
        </section>

        <footer className="hq-footer">
          <span>© {new Date().getFullYear()} HomiQ</span>
          <span>Making everyday home care easier.</span>
        </footer>
      </main>
      {selectedBooking && (
        <div className="dashboard-modal-backdrop" role="presentation"
          onClick={() => setSelectedBooking(null)}>
          <section className="dashboard-modal" role="dialog" aria-modal="true"
            aria-labelledby="booking-modal-title" onClick={(event) => event.stopPropagation()}>
            <button type="button" className="dashboard-modal-close"
              aria-label="Close booking details" onClick={() => setSelectedBooking(null)}>×</button>
            <p className="hq-eyebrow">BOOKING DETAILS</p>
            <h2 id="booking-modal-title">{selectedBooking.serviceName || "Home service"}</h2>
            <dl className="booking-review">
              <div><dt>Booking</dt><dd>#{selectedBooking.id}</dd></div>
              <div><dt>Status</dt><dd>{selectedBooking.status}</dd></div>
              <div><dt>Scheduled</dt><dd>{formatDate(selectedBooking.scheduledAt)}</dd></div>
              <div><dt>Address</dt><dd>{selectedBooking.address}</dd></div>
            </dl>
            <button type="button" className="hq-primary-button"
              onClick={() => setSelectedBooking(null)}>Close</button>
          </section>
        </div>
      )}
    </div>
  );
}

export default CustomerDashboard;
