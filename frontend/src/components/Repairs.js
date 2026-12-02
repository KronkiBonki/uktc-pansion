import React, { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { FaExclamationTriangle, FaTools } from "react-icons/fa";
import {
  changeRepairStatus,
  createRepairRequest,
  getCurrentUser,
  getMyRepairRequests,
  getRepairRequests,
} from "../api/auth";
import { formatDateTimeBg } from "../utils/dateTime";
import { AnnouncementsPreview } from "./Announcements";
import DutySwitch from "./DutySwitch";

export const REPAIR_CATEGORIES = [
  { value: "door", label: "Врата / брава" },
  { value: "window", label: "Прозорец" },
  { value: "heating", label: "Отопление", urgent: true },
  { value: "plumbing", label: "Вода / ВиК", urgent: true },
  { value: "electricity", label: "Ток / осветление", urgent: true },
  { value: "furniture", label: "Мебели" },
  { value: "internet", label: "Интернет" },
  { value: "other", label: "Друго" },
];

const STATUS = {
  new: { label: "Нова", className: "bg-blue-100 text-blue-800" },
  in_progress: { label: "В процес", className: "bg-amber-100 text-amber-800" },
  fixed: { label: "Поправено", className: "bg-green-100 text-green-800" },
  rejected: { label: "Отказана", className: "bg-slate-200 text-slate-700" },
};

const categoryLabel = (value) => REPAIR_CATEGORIES.find((c) => c.value === value)?.label || value;
const isClosed = (status) => status === "fixed" || status === "rejected";
const errorText = (error, fallback) => error?.data?.message || error?.message || fallback;

const StatusBadge = ({ status }) => {
  const config = STATUS[status] || STATUS.new;
  return (
    <span className={`inline-block rounded-full px-2.5 py-1 text-xs font-semibold ${config.className}`}>{config.label}</span>
  );
};

const RequestCard = ({ request, staffView, children }) => (
  <div
    className={`rounded-2xl border bg-white p-4 shadow-sm space-y-2 ${
      request.urgent && !isClosed(request.status) ? "border-red-300" : "border-slate-200"
    }`}
  >
    <div className="flex flex-wrap items-center justify-between gap-2">
      <div className="flex flex-wrap items-center gap-2">
        <span className="font-bold text-slate-900">{request.location}</span>
        <span className="text-sm text-slate-500">· {categoryLabel(request.category)}</span>
        {request.urgent && (
          <span className="inline-flex items-center gap-1 rounded-full bg-red-100 px-2 py-0.5 text-xs font-semibold text-red-700">
            <FaExclamationTriangle size={10} /> Спешно
          </span>
        )}
      </div>
      <StatusBadge status={request.status} />
    </div>
    <p className="text-sm text-slate-700 whitespace-pre-line break-words">{request.description}</p>
    <div className="text-xs text-slate-500">
      {staffView && (
        <>
          {request.student_name}
          {request.dormitory ? ` · Общежитие ${request.dormitory}` : ""}
          {request.student_room ? ` · Стая ${request.student_room}` : ""} ·{" "}
        </>
      )}
      Подадена {formatDateTimeBg(request.created_at, { month: "short" })}
    </div>
    {request.staff_comment && (
      <div className="rounded-lg bg-slate-50 px-3 py-2 text-sm text-slate-700">
        <span className="font-semibold">Коментар{request.handled_by_name ? ` (${request.handled_by_name})` : ""}:</span>{" "}
        {request.staff_comment}
      </div>
    )}
    {children}
  </div>
);

const StudentView = ({ requests, onCreated, room }) => {
  const defaultLocation = room ? `Стая ${room}` : "";
  const [form, setForm] = useState({ location: defaultLocation, category: "", description: "" });
  const [sending, setSending] = useState(false);
  const [message, setMessage] = useState({ text: "", type: "" });

  const update = (field, value) => setForm((current) => ({ ...current, [field]: value }));

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (!form.location.trim() || !form.category || !form.description.trim()) {
      setMessage({ text: "Попълнете място, вид и описание на проблема.", type: "error" });
      return;
    }
    const token = localStorage.getItem("token");
    if (!token) return;
    setSending(true);
    setMessage({ text: "", type: "" });
    try {
      const result = await createRepairRequest(token, {
        location: form.location.trim(),
        category: form.category,
        description: form.description.trim(),
      });
      setMessage({ text: result.message || "Заявката е изпратена.", type: "success" });
      setForm({ location: defaultLocation, category: "", description: "" });
      await onCreated();
    } catch (error) {
      setMessage({ text: errorText(error, "Грешка при изпращане."), type: "error" });
    } finally {
      setSending(false);
    }
  };

  return (
    <div className="grid gap-5 lg:grid-cols-[0.9fr,1.1fr]">
      <form onSubmit={handleSubmit} className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5 shadow-sm space-y-4 h-fit">
        <h2 className="font-bold text-slate-900">Съобщи за проблем</h2>
        <div>
          <label htmlFor="repair-location" className="block text-sm font-semibold text-gray-600 mb-1">
            Стая или място
          </label>
          <input
            id="repair-location"
            type="text"
            maxLength={100}
            value={form.location}
            onChange={(event) => update("location", event.target.value)}
            placeholder="напр. Стая 214, баня ет. 2"
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-[#791c1c] focus:outline-none"
          />
        </div>
        <div>
          <label htmlFor="repair-category" className="block text-sm font-semibold text-gray-600 mb-1">
            Вид на проблема
          </label>
          <select
            id="repair-category"
            value={form.category}
            onChange={(event) => update("category", event.target.value)}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm bg-white focus:border-[#791c1c] focus:outline-none"
          >
            <option value="">Изберете...</option>
            {REPAIR_CATEGORIES.map((category) => (
              <option key={category.value} value={category.value}>
                {category.label}
              </option>
            ))}
          </select>
        </div>
        <div>
          <label htmlFor="repair-description" className="block text-sm font-semibold text-gray-600 mb-1">
            Описание
          </label>
          <textarea
            id="repair-description"
            rows={4}
            maxLength={2000}
            value={form.description}
            onChange={(event) => update("description", event.target.value)}
            placeholder="напр. Пантата на вратата е счупена и вратата не се затваря."
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-[#791c1c] focus:outline-none"
          />
        </div>
        {REPAIR_CATEGORIES.find((category) => category.value === form.category)?.urgent && (
          <p className="flex items-center gap-2 rounded-lg bg-red-50 px-3 py-2 text-sm text-red-800">
            <FaExclamationTriangle size={12} />
            Проблеми с отопление, вода и ток се изпращат автоматично като спешни.
          </p>
        )}
        {message.text && (
          <div
            className={`rounded-lg px-3 py-2 text-sm ${
              message.type === "error" ? "bg-red-50 text-red-700" : "bg-green-50 text-green-700"
            }`}
          >
            {message.text}
          </div>
        )}
        <button
          type="submit"
          disabled={sending}
          className="w-full rounded-lg bg-[#791c1c] px-4 py-2.5 text-sm font-semibold text-white hover:bg-[#5f1616] disabled:opacity-60"
        >
          {sending ? "Изпращане..." : "Изпрати заявка"}
        </button>
      </form>

      <div className="space-y-3">
        <h2 className="font-bold text-slate-900">Моите заявки</h2>
        {requests.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-slate-200 bg-white py-10 text-center text-sm text-slate-400">
            Още нямате заявки за ремонт.
          </div>
        ) : (
          requests.map((request) => <RequestCard key={request.id} request={request} staffView={false} />)
        )}
      </div>
    </div>
  );
};

const StaffActions = ({ request, onChange }) => {
  const [comment, setComment] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  if (isClosed(request.status)) return null;

  const run = async (status) => {
    if (status === "rejected" && !comment.trim()) {
      setError("При отказ напишете причина в коментара.");
      return;
    }
    setBusy(true);
    setError("");
    try {
      await onChange(request.id, status, comment.trim());
      setComment("");
    } catch (err) {
      setError(errorText(err, "Грешка при обновяване."));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-2 border-t border-slate-100 pt-3">
      <label className="sr-only" htmlFor={`comment-${request.id}`}>
        Коментар
      </label>
      <input
        id={`comment-${request.id}`}
        type="text"
        value={comment}
        onChange={(event) => {
          setComment(event.target.value);
          setError("");
        }}
        placeholder="Коментар (по желание; задължителен при отказ)"
        className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-[#791c1c] focus:outline-none"
      />
      {error && <p className="text-sm text-red-600">{error}</p>}
      <div className="flex flex-wrap gap-2">
        {request.status === "new" && (
          <button
            type="button"
            disabled={busy}
            onClick={() => run("in_progress")}
            className="rounded-lg border-2 border-amber-500 px-3 py-1.5 text-sm font-semibold text-amber-700 hover:bg-amber-50 disabled:opacity-60"
          >
            Поемам
          </button>
        )}
        <button
          type="button"
          disabled={busy}
          onClick={() => run("fixed")}
          className="rounded-lg bg-green-700 px-3 py-1.5 text-sm font-semibold text-white hover:bg-green-800 disabled:opacity-60"
        >
          Поправено
        </button>
        <button
          type="button"
          disabled={busy}
          onClick={() => run("rejected")}
          className="rounded-lg border-2 border-slate-300 px-3 py-1.5 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-60"
        >
          Откажи
        </button>
      </div>
    </div>
  );
};

const StaffView = ({ requests, onStatusChange }) => {
  const [showClosed, setShowClosed] = useState(false);
  const open = requests.filter((request) => !isClosed(request.status));
  const visible = showClosed ? requests : open;
  const urgentCount = open.filter((request) => request.urgent).length;

  return (
    <div className="space-y-4">
      <div className="grid grid-cols-3 gap-3">
        <div className="rounded-2xl border border-blue-100 bg-blue-50 p-4">
          <div className="text-2xl font-bold text-blue-800">{open.filter((r) => r.status === "new").length}</div>
          <div className="text-sm text-blue-800">Нови</div>
        </div>
        <div className="rounded-2xl border border-amber-100 bg-amber-50 p-4">
          <div className="text-2xl font-bold text-amber-800">{open.filter((r) => r.status === "in_progress").length}</div>
          <div className="text-sm text-amber-800">В процес</div>
        </div>
        <div className="rounded-2xl border border-red-100 bg-red-50 p-4">
          <div className="text-2xl font-bold text-red-700">{urgentCount}</div>
          <div className="text-sm text-red-700">Спешни</div>
        </div>
      </div>
      <label className="flex items-center gap-2 text-sm text-slate-700">
        <input type="checkbox" checked={showClosed} onChange={(event) => setShowClosed(event.target.checked)} />
        Покажи и приключените заявки
      </label>
      {visible.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-200 bg-white py-10 text-center text-sm text-slate-400">
          Няма отворени заявки за ремонт.
        </div>
      ) : (
        <div className="grid gap-3 md:grid-cols-2">
          {visible.map((request) => (
            <RequestCard key={request.id} request={request} staffView>
              <StaffActions request={request} onChange={onStatusChange} />
            </RequestCard>
          ))}
        </div>
      )}
    </div>
  );
};

const Repairs = () => {
  const navigate = useNavigate();
  const [user, setUser] = useState(null);
  const [requests, setRequests] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const staffView = ["admin", "counselor", "maintenance"].includes(user?.role);

  const load = useCallback(async () => {
    const token = localStorage.getItem("token");
    if (!token) {
      navigate("/login");
      return;
    }
    try {
      const currentUser = user || (await getCurrentUser(token));
      if (!currentUser) {
        navigate("/login");
        return;
      }
      setUser(currentUser);
      const isStaff = ["admin", "counselor", "maintenance"].includes(currentUser.role);
      const data = isStaff ? await getRepairRequests(token) : await getMyRepairRequests(token);
      setRequests(Array.isArray(data) ? data : []);
      setError("");
    } catch (err) {
      if (err?.status === 401) {
        navigate("/login");
        return;
      }
      setError(errorText(err, "Грешка при зареждане на заявките."));
    } finally {
      setLoading(false);
    }
  }, [navigate, user]);

  useEffect(() => {
    load();
    // Load once on open; later reloads are triggered by actions.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleStatusChange = async (id, status, comment) => {
    const token = localStorage.getItem("token");
    const result = await changeRepairStatus(token, id, status, comment);
    setRequests((current) => current.map((request) => (request.id === id ? result.request : request)));
  };

  return (
    <div className="min-h-screen bg-slate-50">
      <div className="max-w-5xl mx-auto px-4 py-6 sm:py-8 space-y-5">
        <div>
          <h1 className="text-xl font-bold text-gray-900 flex items-center gap-2">
            <FaTools className="text-[#791c1c]" /> Ремонти
          </h1>
          <p className="text-gray-500 text-sm">
            {staffView ? "Заявки за ремонт от учениците" : "Съобщи за нещо счупено и следи кога ще бъде поправено"}
          </p>
        </div>
        {error && <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>}
        {user?.role === "maintenance" && <AnnouncementsPreview limit={2} />}
        {user?.role === "counselor" && (
          <DutySwitch
            user={user}
            onChange={async (nextUser) => {
              setUser(nextUser);
              const token = localStorage.getItem("token");
              const data = await getRepairRequests(token);
              setRequests(Array.isArray(data) ? data : []);
            }}
          />
        )}
        {loading ? (
          <div className="py-12 text-center text-slate-400">Зареждане...</div>
        ) : staffView ? (
          <StaffView requests={requests} onStatusChange={handleStatusChange} />
        ) : (
          <StudentView requests={requests} onCreated={load} room={user?.room} />
        )}
      </div>
    </div>
  );
};

export default Repairs;
