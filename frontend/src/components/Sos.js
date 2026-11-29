import React, { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  FaBandAid,
  FaDoorClosed,
  FaLifeRing,
  FaPhoneAlt,
  FaQuestionCircle,
  FaShieldAlt,
  FaUserMd,
} from "react-icons/fa";
import { acknowledgeSos, getCurrentUser, getMySos, getRecentSos, raiseSos, resolveSos } from "../api/auth";
import { formatTimeBg } from "../utils/dateTime";
import { USER_UPDATED_EVENT } from "./Avatar";

export const SOS_CATEGORIES = [
  { value: "sick", label: "Болен/а съм", icon: FaUserMd },
  { value: "injury", label: "Нараняване", icon: FaBandAid },
  { value: "room", label: "Проблем в стаята", icon: FaDoorClosed },
  { value: "safety", label: "Чувствам се застрашен/а", icon: FaShieldAlt },
  { value: "other", label: "Друго", icon: FaQuestionCircle },
];

// Fired after staff act on an alert so the red banner refreshes right away.
export const SOS_UPDATED_EVENT = "uktc:sos-updated";

export const sosCategoryLabel = (value) => SOS_CATEGORIES.find((c) => c.value === value)?.label || value;
const errorText = (error, fallback) => error?.data?.message || error?.message || fallback;

export const sosStudentLine = (alert) =>
  [
    alert.student_name,
    alert.student_room ? `Стая ${alert.student_room}` : null,
    alert.student_dormitory ? `Общежитие ${alert.student_dormitory}` : null,
  ]
    .filter(Boolean)
    .join(" · ");

const EmergencyNote = () => (
  <div className="rounded-2xl border-2 border-red-300 bg-white px-4 py-3 text-sm text-red-900 flex items-start gap-3">
    <FaPhoneAlt className="mt-0.5 flex-shrink-0 text-red-600" aria-hidden="true" />
    <div>
      <b>При опасност за живота, пожар или тежко нараняване звънни веднага на 112.</b> Този бутон само уведомява
      възпитателя на дежурство и не замества спешните служби.
    </div>
  </div>
);

const StudentView = ({ alerts, reload }) => {
  const [category, setCategory] = useState("");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const active = alerts.find((alert) => alert.status !== "resolved");

  const handleSend = async () => {
    if (!category) {
      setError("Изберете какво се е случило.");
      return;
    }
    setBusy(true);
    setError("");
    try {
      await raiseSos(localStorage.getItem("token"), category, message.trim() || null);
      setCategory("");
      setMessage("");
      await reload();
    } catch (err) {
      setError(errorText(err, "Сигналът не беше изпратен. Опитайте отново или звъннете на възпитателя."));
    } finally {
      setBusy(false);
    }
  };

  if (active) {
    const acknowledged = active.status === "acknowledged";
    return (
      <div className="space-y-4">
        <div
          role="status"
          className={`rounded-2xl border-2 p-6 text-center space-y-2 ${
            acknowledged ? "border-green-300 bg-green-50" : "border-red-300 bg-red-50"
          }`}
        >
          <div className={`text-2xl font-bold ${acknowledged ? "text-green-800" : "text-red-700"}`}>
            {acknowledged ? `${active.acknowledged_by_name || "Възпитателят"} идва` : "Сигналът е изпратен"}
          </div>
          <p className={acknowledged ? "text-green-900" : "text-red-900"}>
            {acknowledged
              ? "Остани на място. Помощта е на път."
              : "Възпитателят на дежурство е уведомен. Изчакай — страницата се обновява сама."}
          </p>
          <p className="text-sm text-slate-600">
            {sosCategoryLabel(active.category)} · изпратено в {formatTimeBg(active.created_at)}
          </p>
        </div>
        <EmergencyNote />
      </div>
    );
  }

  return (
    <div className="space-y-4">
      <EmergencyNote />
      <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm space-y-4">
        <h2 className="font-bold text-slate-900">Какво се случи?</h2>
        <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
          {SOS_CATEGORIES.map((option) => {
            const Icon = option.icon;
            return (
              <button
                key={option.value}
                type="button"
                aria-pressed={category === option.value}
                onClick={() => {
                  setCategory(option.value);
                  setError("");
                }}
                className={`flex items-center gap-3 rounded-xl border-2 px-4 py-3 text-left font-semibold ${
                  category === option.value
                    ? "border-red-600 bg-red-50 text-red-800"
                    : "border-slate-200 text-slate-700 hover:border-slate-300"
                }`}
              >
                <Icon aria-hidden="true" /> {option.label}
              </button>
            );
          })}
        </div>
        <div>
          <label htmlFor="sos-message" className="mb-1 block text-sm font-semibold text-gray-600">
            Кратко съобщение <span className="font-normal text-gray-400">(по желание)</span>
          </label>
          <input
            id="sos-message"
            maxLength={300}
            value={message}
            onChange={(event) => setMessage(event.target.value)}
            placeholder="напр. висока температура, не мога да стана"
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-red-600 focus:outline-none"
          />
        </div>
        {error && <p className="text-sm text-red-700">{error}</p>}
        <button
          type="button"
          onClick={handleSend}
          disabled={busy}
          className="w-full rounded-2xl bg-red-600 px-4 py-5 text-xl font-bold text-white shadow hover:bg-red-700 disabled:opacity-60"
        >
          {busy ? "Изпращане..." : "ИЗПРАТИ SOS"}
        </button>
      </div>
    </div>
  );
};

const StaffView = ({ alerts, reload }) => {
  const [notes, setNotes] = useState({});
  const [busyId, setBusyId] = useState(null);
  const [error, setError] = useState("");
  const token = localStorage.getItem("token");
  const active = alerts.filter((alert) => alert.status !== "resolved");
  const resolved = alerts.filter((alert) => alert.status === "resolved");

  const act = async (id, fn) => {
    setBusyId(id);
    setError("");
    try {
      await fn();
      window.dispatchEvent(new Event(SOS_UPDATED_EVENT));
      await reload();
    } catch (err) {
      setError(errorText(err, "Грешка."));
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div className="space-y-5">
      {error && <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>}
      <section className="space-y-3">
        <h2 className="font-bold text-slate-900">Активни сигнали ({active.length})</h2>
        {active.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-slate-200 bg-white py-8 text-center text-sm text-slate-400">
            Няма активни SOS сигнали.
          </div>
        ) : (
          active.map((alert) => (
            <div
              key={alert.id}
              className={`rounded-2xl border-2 p-4 space-y-2 ${
                alert.status === "open" ? "border-red-400 bg-red-50" : "border-amber-300 bg-amber-50"
              }`}
            >
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="text-lg font-bold text-slate-900">{sosStudentLine(alert)}</span>
                <span className="text-sm text-slate-600">в {formatTimeBg(alert.created_at)}</span>
              </div>
              <div className="font-semibold text-red-800">{sosCategoryLabel(alert.category)}</div>
              {alert.message && <div className="text-sm text-slate-800">„{alert.message}“</div>}
              {alert.status === "acknowledged" && (
                <div className="text-sm text-amber-900">
                  Поето от {alert.acknowledged_by_name} в {formatTimeBg(alert.acknowledged_at)}
                </div>
              )}
              <div className="flex flex-wrap items-center gap-2">
                {alert.status === "open" && (
                  <button
                    type="button"
                    disabled={busyId === alert.id}
                    onClick={() => act(alert.id, () => acknowledgeSos(token, alert.id))}
                    className="rounded-lg bg-red-600 px-4 py-2 text-sm font-bold text-white hover:bg-red-700 disabled:opacity-60"
                  >
                    Идвам
                  </button>
                )}
                <label className="sr-only" htmlFor={`sos-note-${alert.id}`}>
                  Бележка
                </label>
                <input
                  id={`sos-note-${alert.id}`}
                  value={notes[alert.id] || ""}
                  onChange={(event) => setNotes((current) => ({ ...current, [alert.id]: event.target.value }))}
                  maxLength={300}
                  placeholder="Бележка (по желание)"
                  className="min-w-[160px] flex-1 rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm focus:border-red-600 focus:outline-none"
                />
                <button
                  type="button"
                  disabled={busyId === alert.id}
                  onClick={() => act(alert.id, () => resolveSos(token, alert.id, (notes[alert.id] || "").trim() || null))}
                  className="rounded-lg bg-green-700 px-4 py-2 text-sm font-semibold text-white hover:bg-green-800 disabled:opacity-60"
                >
                  Решено
                </button>
              </div>
            </div>
          ))
        )}
      </section>

      {resolved.length > 0 && (
        <section className="space-y-2">
          <h2 className="font-bold text-slate-900">Решени днес</h2>
          {resolved.map((alert) => (
            <div key={alert.id} className="rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm">
              <div className="flex flex-wrap justify-between gap-2">
                <span className="font-semibold text-slate-900">{sosStudentLine(alert)}</span>
                <span className="text-slate-500">
                  {formatTimeBg(alert.created_at)} → {formatTimeBg(alert.resolved_at)}
                </span>
              </div>
              <div className="text-slate-600">
                {sosCategoryLabel(alert.category)} · решено от {alert.resolved_by_name}
                {alert.resolution_note ? ` · „${alert.resolution_note}“` : ""}
              </div>
            </div>
          ))}
        </section>
      )}
    </div>
  );
};

const Sos = () => {
  const navigate = useNavigate();
  const [user, setUser] = useState(null);
  const [alerts, setAlerts] = useState(null);
  const [error, setError] = useState("");

  const staffView = user?.role === "admin" || user?.role === "counselor";

  const load = useCallback(async () => {
    const token = localStorage.getItem("token");
    if (!token) {
      navigate("/login");
      return;
    }
    try {
      const currentUser = await getCurrentUser(token);
      if (!currentUser) {
        navigate("/login");
        return;
      }
      setUser(currentUser);
      const isStaff = currentUser.role === "admin" || currentUser.role === "counselor";
      const data = isStaff ? await getRecentSos(token) : await getMySos(token);
      setAlerts(Array.isArray(data) ? data : []);
      setError("");
    } catch (err) {
      if (err?.status === 401) {
        navigate("/login");
        return;
      }
      setError(errorText(err, "Грешка при зареждане."));
    }
  }, [navigate]);

  useEffect(() => {
    load();
    const timer = setInterval(load, 15000);
    window.addEventListener(USER_UPDATED_EVENT, load);
    window.addEventListener(SOS_UPDATED_EVENT, load);
    return () => {
      clearInterval(timer);
      window.removeEventListener(USER_UPDATED_EVENT, load);
      window.removeEventListener(SOS_UPDATED_EVENT, load);
    };
  }, [load]);

  return (
    <div className="min-h-screen bg-slate-50">
      <div className="max-w-3xl mx-auto px-4 py-6 sm:py-8 space-y-5">
        <div>
          <h1 className="text-xl font-bold text-gray-900 flex items-center gap-2">
            <FaLifeRing className="text-red-600" /> {staffView ? "SOS сигнали" : "Нужда от помощ"}
          </h1>
          <p className="text-gray-500 text-sm">
            {staffView
              ? "Сигнали от учениците в общежитието, където дежурите"
              : "Уведоми веднага възпитателя на дежурство"}
          </p>
        </div>
        {error && <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>}
        {!alerts ? (
          <div className="py-12 text-center text-slate-400">Зареждане...</div>
        ) : staffView ? (
          <StaffView alerts={alerts} reload={load} />
        ) : (
          <StudentView alerts={alerts} reload={load} />
        )}
      </div>
    </div>
  );
};

export default Sos;
