import React, { useCallback, useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { FaMapMarkerAlt, FaCheckCircle, FaTimesCircle, FaClock, FaPenNib } from "react-icons/fa";
import {
  getCalendarData,
  getCurrentUser,
  getMyHistory,
  updateStatus,
} from "../api/auth";
import SignaturePad from "./SignaturePad";
import CalendarPanel from "./CalendarPanel";
import { AnnouncementsPreview } from "./Announcements";
import StudentOverview from "./StudentOverview";
import { formatDateTimeBg } from "../utils/dateTime";
import {
  deriveEffectiveStatus,
  getLatestReviewOutcome,
  hasPendingUnenrollmentRequest,
} from "../utils/studentStatus";

const currentMonthValue = () => {
  const now = new Date();
  return `${now.getFullYear()}-${`${now.getMonth() + 1}`.padStart(2, "0")}`;
};

const locationSuggestions = [
  "София",
  "Варна",
  "Пловдив",
  "Бургас",
  "Русе",
  "Стара Загора",
  "При родител/настойник",
  "Практика / стаж",
];

const statusConfig = {
  enrolled: {
    label: "Записан",
    icon: <FaCheckCircle />,
    bg: "bg-green-50",
    border: "border-green-200",
    text: "text-green-700",
    iconBg: "bg-green-100 text-green-500",
  },
  unenrolled: {
    label: "Отписан",
    icon: <FaTimesCircle />,
    bg: "bg-slate-100",
    border: "border-slate-200",
    text: "text-slate-600",
    iconBg: "bg-slate-200 text-slate-400",
  },
  null: {
    label: "Няма данни",
    icon: <FaClock />,
    bg: "bg-white",
    border: "border-slate-200",
    text: "text-slate-400",
    iconBg: "bg-slate-100 text-slate-300",
  },
};

const HistoryItem = ({ entry }) => {
  const statusLabel =
    entry.approval_status === "pending"
      ? "Отписване в изчакване"
      : entry.status === "enrolled"
      ? "Записан"
      : entry.approval_status === "rejected"
      ? "Отказано отписване"
      : "Отписан";

  const statusClass =
    entry.approval_status === "pending"
      ? "bg-amber-100 text-amber-700"
      : entry.status === "enrolled"
      ? "bg-green-100 text-green-600"
      : entry.approval_status === "rejected"
      ? "bg-red-100 text-red-600"
      : "bg-slate-100 text-slate-500";

  return (
    <div className="flex flex-col gap-2 sm:flex-row sm:items-start sm:justify-between py-3 border-b border-slate-50 last:border-0">
      <div className="flex items-start gap-3 min-w-0">
        <div className={`w-8 h-8 rounded-full flex items-center justify-center text-xs font-bold flex-shrink-0 mt-0.5 ${statusClass}`}>
          {entry.approval_status === "pending" ? "..." : entry.status === "enrolled" ? "OK" : "X"}
        </div>
        <div className="min-w-0">
          <p className="text-sm font-medium text-slate-700">{statusLabel}</p>
          {entry.location && (
            <p className="text-xs text-gray-400 flex items-center gap-1 mt-0.5 break-words">
              <FaMapMarkerAlt size={9} /> {entry.location}
            </p>
          )}
          {entry.signature && (
            <div className="mt-0.5 flex items-center gap-1">
              <FaPenNib size={9} className="text-gray-400 flex-shrink-0" />
              {entry.signature.startsWith("data:") ? (
                <img src={entry.signature} alt="подпис" className="h-6 max-w-28 object-contain rounded" />
              ) : (
                <span className="text-xs text-gray-400 italic break-words">{entry.signature}</span>
              )}
            </div>
          )}
          {entry.review_signature && (
            <div className="mt-1 rounded-lg border border-slate-100 bg-slate-50 px-2 py-1.5">
              <p className="text-[11px] font-medium text-slate-500 mb-1">
                Подпис на {entry.approved_by_role === "admin" ? "администратор" : "възпитател"}
                {entry.approved_by_name ? `: ${entry.approved_by_name}` : ""}
              </p>
              <img src={entry.review_signature} alt="подпис на служител" className="h-8 max-w-32 object-contain rounded" />
            </div>
          )}
        </div>
      </div>
      <span className="text-xs text-gray-400 sm:flex-shrink-0 pl-11 sm:pl-0">
        {formatDateTimeBg(entry.timestamp)}
      </span>
    </div>
  );
};

const Home = () => {
  const [user, setUser] = useState(null);
  const [status, setStatus] = useState("");
  const [location, setLocation] = useState("");
  const [signature, setSignature] = useState(null);
  const [history, setHistory] = useState([]);
  const [message, setMessage] = useState({ text: "", type: "" });
  const [submitting, setSubmitting] = useState(false);
  const [calendarMonth, setCalendarMonth] = useState(currentMonthValue());
  const [calendarData, setCalendarData] = useState({ attendance: [], events: [] });
  const navigate = useNavigate();

  const currentStatus = useMemo(() => deriveEffectiveStatus(history), [history]);
  const hasPendingRequest = useMemo(() => hasPendingUnenrollmentRequest(history), [history]);
  const latestReview = useMemo(() => getLatestReviewOutcome(history), [history]);
  const currentConfig = statusConfig[currentStatus] ?? statusConfig.null;

  const loadUserAndHistory = useCallback(async (token) => {
    const [currentUser, currentHistory] = await Promise.all([
      getCurrentUser(token),
      getMyHistory(token),
    ]);

    if (!currentUser) {
      throw new Error("Missing user");
    }

    if (currentUser.role !== "student") {
      navigate("/admin");
      return;
    }

    setUser(currentUser);
    setHistory(Array.isArray(currentHistory) ? currentHistory : []);
  }, [navigate]);

  const loadCalendar = async (token, month) => {
    const data = await getCalendarData(token, month);
    setCalendarData({
      attendance: Array.isArray(data.attendance) ? data.attendance : [],
      events: Array.isArray(data.events) ? data.events : [],
    });
  };

  useEffect(() => {
    const token = localStorage.getItem("token");
    if (!token) {
      navigate("/login");
      return;
    }

    loadUserAndHistory(token).catch(() => {
      localStorage.removeItem("token");
      navigate("/login");
    });
  }, [loadUserAndHistory, navigate]);

  useEffect(() => {
    const token = localStorage.getItem("token");
    if (!token) return;

    loadCalendar(token, calendarMonth).catch(() => {});
  }, [calendarMonth]);

  const handleSubmit = async () => {
    if (!status) {
      setMessage({ text: "Моля, изберете статус.", type: "error" });
      return;
    }

    const finalLocation = location.trim();
    if (status === "unenrolled" && !finalLocation) {
      setMessage({ text: "Моля, въведете локация при отписване.", type: "error" });
      return;
    }

    const token = localStorage.getItem("token");
    if (!token) {
      navigate("/login");
      return;
    }

    setSubmitting(true);
    setMessage({ text: "", type: "" });

    try {
      const payload = { status };
      if (status === "unenrolled") {
        payload.location = finalLocation;
        if (signature) {
          payload.signature = signature;
        }
      }

      const result = await updateStatus(token, payload);
      setMessage({ text: result.message || "Статусът е актуализиран.", type: "success" });

      await Promise.all([loadUserAndHistory(token), loadCalendar(token, calendarMonth)]);
      setStatus("");
      setLocation("");
      setSignature(null);
    } catch (error) {
      setMessage({ text: error?.data?.message || error?.message || "Грешка при изпращане.", type: "error" });
    } finally {
      setSubmitting(false);
    }
  };

  const selectedLocation = location.trim();
  const canSubmit =
    Boolean(status) &&
    !hasPendingRequest &&
    status !== currentStatus &&
    !(status === "unenrolled" && !selectedLocation);

  return (
    <div className="min-h-screen bg-slate-50">
      <div className="max-w-5xl mx-auto px-4 py-6 sm:py-8 space-y-5">
        <div>
          <h1 className="text-xl font-bold text-gray-900 break-words">Здравей, {user?.full_name || "..."}</h1>
          <p className="text-gray-400 text-sm">Всичко за теб в общежитието на едно място</p>
        </div>

        <StudentOverview />

        <AnnouncementsPreview />

        <div className="grid gap-5 xl:grid-cols-[1.1fr,0.9fr]">
          <div className="space-y-5">
            <div className={`rounded-2xl border p-4 sm:p-5 shadow-sm flex items-center gap-4 ${currentConfig.bg} ${currentConfig.border}`}>
              <div className={`w-12 h-12 sm:w-14 sm:h-14 rounded-full flex items-center justify-center text-xl flex-shrink-0 ${currentConfig.iconBg}`}>
                {currentConfig.icon}
              </div>
              <div className="min-w-0">
                <p className="text-xs font-semibold text-gray-400 uppercase tracking-wider mb-0.5">Текущ статус</p>
                <p className={`text-lg sm:text-xl font-bold ${currentConfig.text}`}>{currentConfig.label}</p>
                {history[0]?.timestamp && (
                  <p className="text-xs text-gray-400 mt-0.5">{formatDateTimeBg(history[0].timestamp, { month: "long" })}</p>
                )}
              </div>
            </div>

            <div className="bg-white rounded-2xl border border-slate-200 shadow-sm p-4 sm:p-6">
              <h2 className="text-base font-semibold text-gray-900 mb-4">Промяна на статус</h2>

              {hasPendingRequest && (
                <div className="mb-4 rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">
                  Имате заявка за отписване, която още чака одобрение.
                </div>
              )}

              {!hasPendingRequest && latestReview?.approval_status === "rejected" && (
                <div className="mb-4 rounded-xl border border-red-100 bg-red-50 px-4 py-3 text-sm text-red-600">
                  Последната заявка за отписване е отказана. Можете да подадете нова.
                </div>
              )}

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 mb-4">
                {[
                  {
                    value: "enrolled",
                    label: "Запиши се",
                    hint: "Присъствам",
                    activeStyle: "border-green-500 bg-green-50 text-green-700",
                    disabledStyle: "border-slate-100 bg-slate-50 text-slate-300",
                  },
                  {
                    value: "unenrolled",
                    label: "Отпиши се",
                    hint: "Не присъствам",
                    activeStyle: "border-red-400 bg-red-50 text-red-700",
                    disabledStyle: "border-slate-100 bg-slate-50 text-slate-300",
                  },
                ].map(({ value, label, hint, activeStyle, disabledStyle }) => {
                  const isCurrent = currentStatus === value;
                  const isPendingChoice = hasPendingRequest && value === "unenrolled";
                  const isSelected = status === value;

                  return (
                    <button
                      key={value}
                      type="button"
                      onClick={() => {
                        if (!isCurrent && !isPendingChoice) {
                          setStatus(value);
                          setMessage({ text: "", type: "" });
                        }
                      }}
                      disabled={isCurrent || isPendingChoice}
                      className={`py-4 px-3 rounded-xl border-2 font-medium text-sm transition-all ${
                        isCurrent || isPendingChoice
                          ? `${disabledStyle} cursor-not-allowed`
                          : isSelected
                          ? activeStyle
                          : "border-slate-200 text-gray-600 hover:border-slate-300 hover:bg-slate-50"
                      }`}
                    >
                      <div className="text-base font-semibold">{label}</div>
                      <div className="text-xs opacity-70 mt-1">{hint}</div>
                      {isCurrent && <div className="text-xs mt-1 opacity-60">Текущ избор</div>}
                      {isPendingChoice && <div className="text-xs mt-1 opacity-60">Чака одобрение</div>}
                    </button>
                  );
                })}
              </div>

              {status === "unenrolled" && (
                <div className="space-y-3 mb-4">
                  <div>
                    <label className="block text-sm font-semibold text-gray-600 mb-1.5 flex items-center gap-1.5">
                      <FaMapMarkerAlt size={11} className="text-slate-400" />
                      Локация <span className="text-red-400">*</span>
                    </label>
                    <input
                      list="unenrollment-location-suggestions"
                      value={location}
                      onChange={(event) => setLocation(event.target.value)}
                      placeholder="Например: София, ж.к. Студентски град, бл. 12"
                      className="w-full px-4 py-3 border border-slate-200 rounded-xl bg-white focus:outline-none focus:ring-2 focus:ring-[#791c1c]/20 focus:border-[#791c1c] transition text-sm"
                    />
                    <datalist id="unenrollment-location-suggestions">
                      {locationSuggestions.map((option) => (
                        <option key={option} value={option} />
                      ))}
                    </datalist>
                    <p className="mt-2 text-xs text-slate-400">
                      Можете да въведете точен адрес, град или друго уточнение за местоположението.
                    </p>
                  </div>

                  <div>
                    <label className="block text-sm font-semibold text-gray-600 mb-1.5 flex items-center gap-1.5">
                      <FaPenNib size={11} className="text-slate-400" />
                      Подпис <span className="text-slate-400 font-normal text-xs">(по избор)</span>
                    </label>
                    <div className="overflow-hidden rounded-2xl border border-slate-100">
                      <SignaturePad onChange={setSignature} />
                    </div>
                  </div>
                </div>
              )}

              {message.text && (
                <div
                  className={`mb-4 p-3.5 rounded-xl text-sm border flex items-center gap-2 ${
                    message.type === "success"
                      ? "bg-green-50 border-green-100 text-green-700"
                      : "bg-red-50 border-red-100 text-red-600"
                  }`}
                >
                  {message.type === "success" ? "OK" : "!"} {message.text}
                </div>
              )}

              <button
                onClick={handleSubmit}
                disabled={!canSubmit || submitting}
                className="w-full py-3.5 bg-[#791c1c] text-white font-semibold rounded-xl hover:bg-[#6b1818] transition-all disabled:opacity-40 disabled:cursor-not-allowed shadow-sm"
              >
                {submitting ? "Изпращане..." : "Потвърди статус"}
              </button>
            </div>
          </div>

          <CalendarPanel
            title="Моят календар"
            month={calendarMonth}
            onMonthChange={setCalendarMonth}
            attendance={calendarData.attendance}
            events={calendarData.events}
          />
        </div>

        {history.length > 0 && (
          <div className="bg-white rounded-2xl border border-slate-200 shadow-sm p-4 sm:p-6">
            <h2 className="text-base font-semibold text-gray-900 mb-4">Последна активност</h2>
            <div className="space-y-2">
              {history.map((entry, index) => (
                <HistoryItem key={`${entry.timestamp}-${index}`} entry={entry} />
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

export default Home;
