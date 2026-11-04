import { useCallback, useEffect, useState } from "react";
import api from "../api/axios";
import {
    formatLocaleDate,
    translateStatus,
    useLocale,
} from "../i18n/LocaleContext";

function NotificationIcon() {
    return (
        <svg
            viewBox="0 0 24 24"
            width="19"
            height="19"
            fill="none"
            stroke="currentColor"
            strokeWidth="1.8"
            strokeLinecap="round"
            strokeLinejoin="round"
            aria-hidden="true"
        >
            <path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9" />
            <path d="M10 21h4" />
        </svg>
    );
}

function CitizenNotifications({ onNavigate }) {
    const { locale, t } = useLocale();
    const [isOpen, setIsOpen] = useState(false);
    const [notifications, setNotifications] = useState([]);
    const [unreadCount, setUnreadCount] = useState(0);
    const [error, setError] = useState("");

    const refreshNotifications = useCallback(async () => {
        try {
            const response = await api.get("/notifications/my");
            setNotifications(response.data.items || []);
            setUnreadCount(response.data.unreadCount || 0);
            setError("");
        } catch (requestError) {
            console.error("Unable to load citizen notifications:", requestError);
            setError(t("Unable to load notifications."));
        }
    }, [t]);

    useEffect(() => {
        const initialLoad = window.setTimeout(refreshNotifications, 0);
        const timer = window.setInterval(refreshNotifications, 30000);
        return () => {
            window.clearTimeout(initialLoad);
            window.clearInterval(timer);
        };
    }, [refreshNotifications]);

    const markAsRead = async (notificationId) => {
        try {
            await api.patch(`/notifications/${notificationId}/read`);
            setNotifications((current) =>
                current.map((notification) =>
                    notification.id === notificationId
                        ? { ...notification, readAt: new Date().toISOString() }
                        : notification
                )
            );
            setUnreadCount((current) => Math.max(0, current - 1));
        } catch (requestError) {
            console.error("Unable to mark notification as read:", requestError);
            setError(t("Unable to update this notification."));
        }
    };

    const markAllAsRead = async () => {
        try {
            await api.patch("/notifications/read-all");
            const readAt = new Date().toISOString();
            setNotifications((current) =>
                current.map((notification) => ({
                    ...notification,
                    readAt: notification.readAt || readAt,
                }))
            );
            setUnreadCount(0);
            setError("");
        } catch (requestError) {
            console.error("Unable to mark notifications as read:", requestError);
            setError(t("Unable to update your notifications."));
        }
    };

    const getNotificationMessage = (notification) => {
        if (notification.type === "ISSUE_ASSIGNED") {
            return t("Your report has been assigned to a department.");
        }
        if (notification.type === "REOPEN_APPROVED") {
            return t("Your request to reopen this report was approved.");
        }
        if (notification.type === "REOPEN_DECLINED") {
            return t("Your request to reopen this report was declined.");
        }
        return `${t("Your report status changed to")} ${translateStatus(
            locale,
            notification.status
        )}.`;
    };

    const openReport = async (notification) => {
        if (!notification.readAt) {
            await markAsRead(notification.id);
        }
        setIsOpen(false);
        onNavigate("/issues");
    };

    return (
        <div className="citizen-notifications">
            <button
                type="button"
                className="citizen-notifications-toggle"
                onClick={() => {
                    setIsOpen((open) => !open);
                    if (!isOpen) refreshNotifications();
                }}
                aria-label={`${t("Notifications")}${
                    unreadCount ? `, ${unreadCount} ${t("unread")}` : ""
                }`}
                aria-expanded={isOpen}
                aria-controls="citizen-notifications-panel"
                title={t("Notifications")}
            >
                <NotificationIcon />
                {unreadCount > 0 && (
                    <span className="citizen-notifications-count">
                        {unreadCount > 99 ? "99+" : unreadCount}
                    </span>
                )}
            </button>

            {isOpen && (
                <section
                    className="citizen-notifications-panel"
                    id="citizen-notifications-panel"
                    aria-label={t("Notifications")}
                >
                    <header className="citizen-notifications-header">
                        <div>
                            <h2>{t("Notifications")}</h2>
                            <span>
                                {unreadCount
                                    ? `${unreadCount} ${t("unread")}`
                                    : t("You’re all caught up.")}
                            </span>
                        </div>
                        {unreadCount > 0 && (
                            <button
                                type="button"
                                className="citizen-notifications-mark-all"
                                onClick={markAllAsRead}
                            >
                                {t("Mark all as read")}
                            </button>
                        )}
                    </header>

                    {error && (
                        <div
                            className="citizen-notifications-error"
                            role="alert"
                        >
                            <span>{error}</span>
                            <button
                                type="button"
                                onClick={refreshNotifications}
                            >
                                {t("Retry")}
                            </button>
                        </div>
                    )}

                    <div className="citizen-notifications-list">
                        {!error && notifications.length === 0 ? (
                            <p className="citizen-notifications-empty">
                                {t("No notifications yet. Updates to your reports will appear here.")}
                            </p>
                        ) : (
                            notifications.map((notification) => (
                                <button
                                    type="button"
                                    className={`citizen-notification-item${
                                        notification.readAt ? "" : " unread"
                                    }`}
                                    key={notification.id}
                                    onClick={() => openReport(notification)}
                                >
                                    <span className="citizen-notification-indicator" />
                                    <span className="citizen-notification-copy">
                                        <strong>
                                            #{notification.issueId}{" "}
                                            {notification.issueTitle}
                                        </strong>
                                        <span>
                                            {getNotificationMessage(notification)}
                                        </span>
                                        <small>
                                            {formatLocaleDate(
                                                notification.createdAt,
                                                locale,
                                                {
                                                    day: "numeric",
                                                    month: "short",
                                                    year: "numeric",
                                                    hour: "numeric",
                                                    minute: "2-digit",
                                                }
                                            )}
                                        </small>
                                    </span>
                                </button>
                            ))
                        )}
                    </div>
                </section>
            )}
        </div>
    );
}

export default CitizenNotifications;
