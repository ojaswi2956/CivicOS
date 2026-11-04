import { useEffect, useRef, useState } from "react";
import api from "../api/axios";
import {
    formatLocaleDate,
    translateStatus,
    useLocale,
} from "../i18n/LocaleContext";

const starterQuestions = [
    "How do I report an issue?",
    "How do I track my reports?",
    "What happens after I report an issue?",
];

function getAnswer(question, t) {
    const normalizedQuestion = question.toLowerCase();

    if (
        normalizedQuestion.includes("after") ||
        normalizedQuestion.includes("review") ||
        normalizedQuestion.includes("process") ||
        normalizedQuestion.includes("बाद") ||
        normalizedQuestion.includes("समीक्षा") ||
        normalizedQuestion.includes("प्रक्रिया")
    ) {
        return {
            text: t(
                "Your report is added for review. The civic team can verify it, assign it to a department, and update its status as work progresses."
            ),
            action: t("View My Reports"),
        };
    }

    if (
        normalizedQuestion.includes("email") ||
        normalizedQuestion.includes("verif") ||
        normalizedQuestion.includes("sign in") ||
        normalizedQuestion.includes("login") ||
        normalizedQuestion.includes("password") ||
        normalizedQuestion.includes("ईमेल") ||
        normalizedQuestion.includes("सत्यापन") ||
        normalizedQuestion.includes("साइन इन") ||
        normalizedQuestion.includes("पासवर्ड")
    ) {
        return {
            text: t(
                "Citizen accounts need a verified email address before sign-in. If you just registered, open the verification link sent to your email. If you cannot sign in, contact your CivicOS administrator."
            ),
        };
    }

    if (
        normalizedQuestion.includes("report") ||
        normalizedQuestion.includes("submit") ||
        normalizedQuestion.includes("new issue") ||
        normalizedQuestion.includes("दर्ज") ||
        normalizedQuestion.includes("समस्या")
    ) {
        return {
            text: t(
                "Open Manage Issues, choose Report New Issue, fill in the details and location, then submit your report. You can attach a photo too."
            ),
            action: t("Open Manage Issues"),
        };
    }

    if (
        normalizedQuestion.includes("department") ||
        normalizedQuestion.includes("contact") ||
        normalizedQuestion.includes("help") ||
        normalizedQuestion.includes("विभाग") ||
        normalizedQuestion.includes("संपर्क") ||
        normalizedQuestion.includes("मदद")
    ) {
        return {
            text: t(
                "I can help with reporting and tracking issues. For a report that needs attention, open Manage Issues to review its status or contact your local civic office."
            ),
            action: t("Open Manage Issues"),
        };
    }

    return {
        text: t(
            "I can help with reporting an issue, tracking your reports, what happens after submission, or account verification. Choose one of the suggested questions to get started."
        ),
    };
}

function AssistantIcon({ isOpen }) {
    return (
        <svg
            viewBox="0 0 24 24"
            width="22"
            height="22"
            fill="none"
            stroke="currentColor"
            strokeWidth="1.8"
            strokeLinecap="round"
            strokeLinejoin="round"
            aria-hidden="true"
        >
            {isOpen ? (
                <path d="m6 6 12 12M18 6 6 18" />
            ) : (
                <>
                    <path d="M20 11.5a7.5 7.5 0 0 1-7.5 7.5H6l-3 2v-6a7.5 7.5 0 1 1 17-3.5Z" />
                    <path d="M8 11h.01M12 11h.01M16 11h.01" />
                </>
            )}
        </svg>
    );
}

function CivicAssistant({ onNavigate }) {
    const { locale, t } = useLocale();
    const [isOpen, setIsOpen] = useState(false);
    const [loadingReports, setLoadingReports] = useState(false);
    const [message, setMessage] = useState("");
    const [messages, setMessages] = useState([
        {
            id: 0,
            sender: "assistant",
            text: t(
                "Hi! I’m the CivicOS assistant. I can help you report an issue, track your reports, and understand what happens next."
            ),
        },
    ]);
    const nextMessageId = useRef(1);
    const messageListRef = useRef(null);

    useEffect(() => {
        const messageList = messageListRef.current;
        if (messageList) {
            messageList.scrollTop = messageList.scrollHeight;
        }
    }, [messages, isOpen]);

    const askQuestion = async (question, intentQuestion = question) => {
        const normalizedQuestion = intentQuestion.toLowerCase();
        const userMessage = {
            id: nextMessageId.current++,
            sender: "user",
            text: question,
        };

        setMessages((currentMessages) => [...currentMessages, userMessage]);

        const tracksReports =
            normalizedQuestion.includes("track") ||
            normalizedQuestion.includes("status") ||
            normalizedQuestion.includes("my issue") ||
            normalizedQuestion.includes("my report") ||
            normalizedQuestion.includes("देखूँ") ||
            normalizedQuestion.includes("देखें") ||
            normalizedQuestion.includes("स्थिति") ||
            normalizedQuestion.includes("ट्रैक");

        if (tracksReports) {
            setLoadingReports(true);
            try {
                const response = await api.get("/issues/my");
                if (!Array.isArray(response.data)) {
                    throw new Error("Unexpected reports response");
                }

                const requestedReportId = normalizedQuestion.match(
                    /(?:report|issue|#)\s*#?(\d+)/
                )?.[1];
                const citizenReports = requestedReportId
                    ? response.data.filter(
                          (report) =>
                              String(report.id) === requestedReportId
                      )
                    : response.data;
                const reports = [...citizenReports]
                    .sort((first, second) => {
                        const firstDate = new Date(first.createdAt).getTime();
                        const secondDate = new Date(second.createdAt).getTime();
                        return (
                            (Number.isNaN(secondDate) ? 0 : secondDate) -
                            (Number.isNaN(firstDate) ? 0 : firstDate)
                        );
                    })
                    .slice(0, 5);

                setMessages((currentMessages) => [
                    ...currentMessages,
                    {
                        id: nextMessageId.current++,
                        sender: "assistant",
                        text: reports.length
                            ? requestedReportId
                                ? t("Here is the status of your report.")
                                : t("Here are your latest reports and their current status.")
                            : requestedReportId
                              ? t("I couldn't find that report in your account.")
                              : t("You haven't submitted any reports yet."),
                        reports,
                        action: t("Open Manage Issues"),
                    },
                ]);
            } catch (error) {
                console.error(
                    "Unable to load citizen reports in assistant:",
                    error
                );
                setMessages((currentMessages) => [
                    ...currentMessages,
                    {
                        id: nextMessageId.current++,
                        sender: "assistant",
                        text: t("Unable to load your reports right now. Please try again."),
                    },
                ]);
            } finally {
                setLoadingReports(false);
            }
            return;
        }

        const answer = getAnswer(intentQuestion, t);
        const assistantMessage = {
            id: nextMessageId.current++,
            sender: "assistant",
            ...answer,
        };

        setMessages((currentMessages) => [
            ...currentMessages,
            assistantMessage,
        ]);
    };

    const handleSubmit = (event) => {
        event.preventDefault();
        const question = message.trim();
        if (!question) {
            return;
        }
        askQuestion(question);
        setMessage("");
    };

    return (
        <div className="civic-assistant">
            {isOpen && (
                <section
                    className="civic-assistant-panel"
                    aria-label={t("CivicOS assistant")}
                >
                    <header className="civic-assistant-header">
                        <div className="civic-assistant-avatar" aria-hidden="true">
                            C
                        </div>
                        <div className="civic-assistant-heading">
                            <strong>{t("CivicOS assistant")}</strong>
                            <span>{t("Here to help with civic reports")}</span>
                        </div>
                        <button
                            type="button"
                            className="civic-assistant-close"
                            onClick={() => setIsOpen(false)}
                            aria-label={t("Close chat")}
                        >
                            <AssistantIcon isOpen />
                        </button>
                    </header>

                    <div
                        className="civic-assistant-messages"
                        ref={messageListRef}
                        aria-live="polite"
                        aria-relevant="additions"
                    >
                        {messages.map((chatMessage) => (
                            <div
                                className={`civic-assistant-message ${chatMessage.sender}`}
                                key={chatMessage.id}
                            >
                                <p>{chatMessage.text}</p>
                                {chatMessage.reports?.length > 0 && (
                                    <div className="civic-assistant-report-list">
                                        {chatMessage.reports.map((report) => (
                                            <article
                                                className="civic-assistant-report"
                                                key={report.id}
                                            >
                                                <strong>
                                                    #{report.id}{" "}
                                                    {report.title ||
                                                        t("Untitled issue")}
                                                </strong>
                                                <span>
                                                    {t("Status")}:{" "}
                                                    {translateStatus(
                                                        locale,
                                                        report.status
                                                    )}
                                                </span>
                                                <small>
                                                    {formatLocaleDate(
                                                        report.createdAt,
                                                        locale,
                                                        {
                                                            day: "numeric",
                                                            month: "short",
                                                            year: "numeric",
                                                        }
                                                    )}
                                                </small>
                                            </article>
                                        ))}
                                    </div>
                                )}
                                {chatMessage.action && (
                                    <button
                                        type="button"
                                        className="civic-assistant-action"
                                        onClick={() => onNavigate("/issues")}
                                    >
                                        {chatMessage.action}
                                        <span aria-hidden="true">→</span>
                                    </button>
                                )}
                            </div>
                        ))}

                        {messages.length === 1 && (
                            <div className="civic-assistant-prompts">
                                {starterQuestions.map((question) => (
                                    <button
                                        type="button"
                                        key={question}
                                        onClick={() =>
                                            askQuestion(t(question), question)
                                        }
                                    >
                                        {t(question)}
                                    </button>
                                ))}
                            </div>
                        )}
                        {loadingReports && (
                            <div
                                className="civic-assistant-loading"
                                role="status"
                            >
                                {t("Checking your reports...")}
                            </div>
                        )}
                    </div>

                    <form
                        className="civic-assistant-form"
                        onSubmit={handleSubmit}
                    >
                        <label className="sr-only" htmlFor="civic-assistant-input">
                            {t("Ask a question")}
                        </label>
                        <input
                            id="civic-assistant-input"
                            value={message}
                            onChange={(event) => setMessage(event.target.value)}
                            placeholder={t("Ask about reports or your account")}
                            maxLength={300}
                            disabled={loadingReports}
                        />
                        <button
                            type="submit"
                            disabled={!message.trim() || loadingReports}
                            aria-label={t("Send message")}
                        >
                            <span aria-hidden="true">↑</span>
                        </button>
                    </form>
                    <p className="civic-assistant-disclaimer">
                        {t("This assistant uses preset CivicOS guidance.")}
                    </p>
                </section>
            )}

            <button
                type="button"
                className={`civic-assistant-toggle${isOpen ? " open" : ""}`}
                onClick={() => setIsOpen((open) => !open)}
                aria-label={
                    isOpen ? t("Close chat") : t("Open CivicOS assistant")
                }
                aria-expanded={isOpen}
            >
                <AssistantIcon isOpen={isOpen} />
                {!isOpen && <span>{t("Help")}</span>}
            </button>
        </div>
    );
}

export default CivicAssistant;
