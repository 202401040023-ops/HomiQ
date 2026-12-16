
import { useCallback, useEffect, useState } from "react";
import {
  getNotifications,
  getUnreadCount,
  markNotificationRead,
  markAllNotificationsRead,
} from "./notificationApi";
import "./NotificationBell.css";

export default function NotificationBell() {
  const [open, setOpen] = useState(false);
  const [items, setItems] = useState([]);
  const [unread, setUnread] = useState(0);
  const [error, setError] = useState("");

  const refreshCount = useCallback(async () => {
    if (!sessionStorage.getItem("homiqAccessToken")) {
      setUnread(0);
      return;
    }

    try {
      const count = await getUnreadCount();
      setUnread(count);
    } catch {
      setError("Unable to load notifications.");
    }
  }, []);

  const loadNotifications = useCallback(async () => {
    if (!sessionStorage.getItem("homiqAccessToken")) {
      setError("Sign in to view notifications.");
      return;
    }

    try {
      setError("");
      const data = await getNotifications();
      setItems(data);
      await refreshCount();
    } catch {
      setError("Unable to load notifications.");
    }
  }, [refreshCount]);

  useEffect(() => {
    Promise.resolve().then(refreshCount);
    const timer = window.setInterval(refreshCount, 15000);
    return () => window.clearInterval(timer);
  }, [refreshCount]);

  async function togglePanel() {
    const nextOpen = !open;
    setOpen(nextOpen);

    if (nextOpen) {
      await loadNotifications();
    }
  }

  async function handleRead(id) {
    try {
      await markNotificationRead(id);
      setItems((previous) =>
        previous.map((item) =>
          item.id === id ? { ...item, read: true } : item
        )
      );
      await refreshCount();
    } catch {
      setError("Unable to update notification.");
    }
  }

  async function handleReadAll() {
    try {
      await markAllNotificationsRead();
      setItems((previous) =>
        previous.map((item) => ({ ...item, read: true }))
      );
      setUnread(0);
    } catch {
      setError("Unable to update notifications.");
    }
  }

  return (
    <div className="hq-notification">
      <button
        type="button"
        className="hq-notification-bell"
        onClick={togglePanel}
        aria-label={`Notifications, ${unread} unread`}
        aria-expanded={open}
      >
        <span aria-hidden="true">🔔</span>

        {unread > 0 && (
          <span className="hq-notification-badge">
            {unread > 99 ? "99+" : unread}
          </span>
        )}
      </button>

      {open && (
        <>
          <button
            type="button"
            className="hq-notification-backdrop"
            aria-label="Close notifications"
            onClick={() => setOpen(false)}
          />

          <section
            className="hq-notification-panel"
            aria-label="Notifications"
          >
            <header className="hq-notification-header">
              <strong>Notifications</strong>
              <button type="button" onClick={handleReadAll}>
                Mark all read
              </button>
            </header>

            {error && (
              <p className="hq-notification-error">{error}</p>
            )}

            {!error && items.length === 0 && (
              <p className="hq-notification-empty">
                You have no notifications yet.
              </p>
            )}

            <div className="hq-notification-items">
              {items.map((item) => (
                <article
                  key={item.id}
                  className={`hq-notification-item ${
                    item.read ? "is-read" : "is-unread"
                  }`}
                >
                  <div>
                    <strong>{item.title}</strong>
                    <p>{item.message}</p>
                    <time>
                      {new Date(item.createdAt).toLocaleString()}
                    </time>
                  </div>

                  {!item.read && (
                    <button
                      type="button"
                      onClick={() => handleRead(item.id)}
                    >
                      Mark read
                    </button>
                  )}
                </article>
              ))}
            </div>
          </section>
        </>
      )}
    </div>
  );
}
