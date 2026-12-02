import React, { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { FaUserFriends } from "react-icons/fa";
import { getCurrentUser, getMyVisits, getVisits, moveVisit, requestVisit } from "../api/auth";
import { formatDateOnlyBg, formatTimeBg } from "../utils/dateTime";

const token = () => localStorage.getItem("token");
const errorText = (error, fallback) => error?.data?.message || error?.message || fallback;

export const VISIT_STATUS = {
  pending: { label: "Чака одобрение", className: "bg-amber-100 text-amber-800" },
  approved: { label: "Одобрено", className: "bg-green-100 text-green-800" },
  rejected: { label: "Отказано", className: "bg-red-100 text-red-800" },
  inside: { label: "В общежитието", className: "bg-blue-100 text-blue-800" },
  left: { label: "Тръгнал/а", className: "bg-slate-100 text-slate-600" },
  cancelled: { label: "Отменено", className: "bg-slate-100 text-slate-500" },
};

const localDate = (offsetDays = 0) => {
  const d = new Date();
  d.setDate(d.getDate() + offsetDays);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
};

export const visitWhen = (visit) => {
  const today = localDate(0);
  const tomorrow = localDate(1);
  const day =
    visit.visit_date === today ? "днес" : visit.visit_date === tomorrow ? "утре" : formatDateOnlyBg(visit.visit_date, { month: "short", year: undefined });
  return `${day}${visit.visit_time ? ` в ${visit.visit_time}` : ""}`;
};

const Badge = ({ status }) => {
  const config = VISIT_STATUS[status] || VISIT_STATUS.pending;
  return <span className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${config.className}`}>{config.label}</span>;
};

const Notice = ({ kind = "ok", children }) => (
  <div
    className={`rounded-xl border px-4 py-3 text-sm ${
      kind === "error" ? "border-red-200 bg-red-50 text-red-700" : "border-green-200 bg-green-50 text-green-800"
    }`}
  >
    {children}
  </div>
);

// --- Student ---------------------------------------------------------------------

const StudentView = () => {
  const [visits, setVisits] = useState([]);
  const [form, setForm] = useState({ guest_name: "", relation: "", visit_date: localDate(0), visit_time: "", note: "" });
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  const load = useCallback(() => {
    getMyVisits(token())
      .then((data) => setVisits(Array.isArray(data) ? data : []))
      .catch((err) => setError(errorText(err, "Грешка при зареждане.")));
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const set = (key) => (event) => setForm((current) => ({ ...current, [key]: event.target.value }));

  const submit = async (event) => {
    event.preventDefault();
    if (!form.guest_name.trim()) {
      setError("Въведете името на външното лице.");
      return;
    }
    setBusy(true);
    setError("");
    setMessage("");
    try {
      const result = await requestVisit(token(), {
        guest_name: form.guest_name.trim(),
        relation: form.relation.trim() || null,
        visit_date: form.visit_date,
        visit_time: form.visit_time || null,
        note: form.note.trim() || null,
      });
      setMessage(result?.message || "Изпратено.");
      setForm((current) => ({ ...current, guest_name: "", relation: "", visit_time: "", note: "" }));
      load();
    } catch (err) {
      setError(errorText(err, "Заявката не беше изпратена."));
    } finally {
      setBusy(false);
    }
  };

  const cancel = async (visit) => {
    if (!window.confirm(`Да отменя ли посещението на ${visit.guest_name}?`)) return;
    try {
      await moveVisit(token(), visit.id, "cancelled");
      load();
    } catch (err) {
      setError(errorText(err, "Грешка."));
    }
  };

  const inputClass = "w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-[#791c1c] focus:outline-none";

  return (
    <div className="space-y-5">
      <form onSubmit={submit} className="space-y-3 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
        <h2 className="font-bold text-slate-900">Заяви външно лице</h2>
        <div className="grid gap-3 sm:grid-cols-2">
          <div>
            <label htmlFor="visit-name" className="mb-1 block text-sm font-semibold text-gray-600">Име на външното лице</label>
            <input id="visit-name" maxLength={100} value={form.guest_name} onChange={set("guest_name")} className={inputClass} />
          </div>
          <div>
            <label htmlFor="visit-relation" className="mb-1 block text-sm font-semibold text-gray-600">
              Кой е <span className="font-normal text-gray-400">(по желание)</span>
            </label>
            <input id="visit-relation" maxLength={60} value={form.relation} onChange={set("relation")} placeholder="напр. майка, брат, приятел" className={inputClass} />
          </div>
          <div>
            <label htmlFor="visit-date" className="mb-1 block text-sm font-semibold text-gray-600">Дата</label>
            <input id="visit-date" type="date" min={localDate(0)} max={localDate(14)} value={form.visit_date} onChange={set("visit_date")} className={inputClass} />
          </div>
          <div>
            <label htmlFor="visit-time" className="mb-1 block text-sm font-semibold text-gray-600">
              Час <span className="font-normal text-gray-400">(по желание)</span>
            </label>
            <input id="visit-time" type="time" value={form.visit_time} onChange={set("visit_time")} className={inputClass} />
          </div>
        </div>
        <div>
          <label htmlFor="visit-note" className="mb-1 block text-sm font-semibold text-gray-600">
            Бележка <span className="font-normal text-gray-400">(по желание)</span>
          </label>
          <input id="visit-note" maxLength={200} value={form.note} onChange={set("note")} className={inputClass} />
        </div>
        {message && <Notice>{message}</Notice>}
        {error && <Notice kind="error">{error}</Notice>}
        <button type="submit" disabled={busy} className="w-full rounded-lg bg-[#791c1c] px-4 py-3 font-semibold text-white hover:bg-[#5f1616] disabled:opacity-60">
          {busy ? "Изпращане..." : "Изпрати заявка"}
        </button>
      </form>

      <section className="space-y-2">
        <h2 className="font-bold text-slate-900">Моите посещения</h2>
        {visits.length === 0 ? (
          <p className="text-sm text-slate-400">Още няма.</p>
        ) : (
          visits.map((visit) => (
            <div key={visit.id} className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-slate-200 bg-white px-4 py-3">
              <div>
                <div className="font-semibold text-slate-900">
                  {visit.guest_name}
                  {visit.relation && <span className="font-normal text-slate-500"> · {visit.relation}</span>}
                </div>
                <div className="text-xs text-slate-500">{visitWhen(visit)}</div>
              </div>
              <div className="flex items-center gap-2">
                <Badge status={visit.status} />
                {(visit.status === "pending" || visit.status === "approved") && (
                  <button type="button" onClick={() => cancel(visit)} className="text-xs font-semibold text-slate-500 hover:text-red-700">
                    Отмени
                  </button>
                )}
              </div>
            </div>
          ))
        )}
      </section>
    </div>
  );
};

// --- Staff -------------------------------------------------------------------------

const StaffView = () => {
  const [visits, setVisits] = useState(null);
  const [busy, setBusy] = useState(null);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  const load = useCallback(() => {
    getVisits(token())
      .then((data) => setVisits(Array.isArray(data) ? data : []))
      .catch((err) => setError(errorText(err, "Грешка при зареждане.")));
  }, []);

  useEffect(() => {
    load();
    const timer = setInterval(load, 30000);
    return () => clearInterval(timer);
  }, [load]);

  const move = async (visit, status) => {
    setBusy(`${visit.id}-${status}`);
    setError("");
    setMessage("");
    try {
      const result = await moveVisit(token(), visit.id, status);
      setMessage(result?.message || "Записано.");
      load();
    } catch (err) {
      setError(errorText(err, "Грешка."));
    } finally {
      setBusy(null);
    }
  };

  if (!visits) return <div className="py-12 text-center text-slate-400">Зареждане...</div>;

  const today = localDate(0);
  const pending = visits.filter((v) => v.status === "pending");
  const inside = visits.filter((v) => v.status === "inside");
  const expected = visits.filter((v) => v.status === "approved");
  const done = visits.filter((v) => ["left", "rejected", "cancelled"].includes(v.status) && v.visit_date <= today);

  const Row = ({ visit, children }) => (
    <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-200 bg-white px-4 py-3">
      <div className="min-w-0">
        <div className="font-semibold text-slate-900">
          {visit.guest_name}
          {visit.relation && <span className="font-normal text-slate-500"> · {visit.relation}</span>}
        </div>
        <div className="text-xs text-slate-500">
          при {visit.student_name}
          {visit.student_room ? ` · стая ${visit.student_room}` : ""} · {visitWhen(visit)}
          {visit.arrived_at ? ` · пристигна ${formatTimeBg(visit.arrived_at)}` : ""}
          {visit.left_at ? ` · тръгна ${formatTimeBg(visit.left_at)}` : ""}
        </div>
        {visit.note && <div className="text-sm text-slate-600">„{visit.note}“</div>}
      </div>
      <div className="flex flex-wrap items-center gap-2">{children}</div>
    </div>
  );

  const button = (visit, status, label, style) => (
    <button
      type="button"
      disabled={busy === `${visit.id}-${status}`}
      onClick={() => move(visit, status)}
      className={`min-h-[40px] rounded-lg px-3 py-2 text-sm font-semibold disabled:opacity-60 ${style}`}
    >
      {label}
    </button>
  );

  const Section = ({ title, list, empty, render }) => (
    <section className="space-y-2">
      <h2 className="font-bold text-slate-900">
        {title} ({list.length})
      </h2>
      {list.length === 0 ? <p className="text-sm text-slate-400">{empty}</p> : list.map(render)}
    </section>
  );

  return (
    <div className="space-y-6">
      {message && <Notice>{message}</Notice>}
      {error && <Notice kind="error">{error}</Notice>}
      <Section
        title="В общежитието сега"
        list={inside}
        empty="Няма външни лица в момента."
        render={(v) => (
          <Row key={v.id} visit={v}>
            {button(v, "left", "Тръгна", "bg-slate-800 text-white hover:bg-slate-700")}
          </Row>
        )}
      />
      <Section
        title="Чакат одобрение"
        list={pending}
        empty="Няма чакащи заявки."
        render={(v) => (
          <Row key={v.id} visit={v}>
            {button(v, "approved", "Одобри", "bg-green-700 text-white hover:bg-green-800")}
            {button(v, "rejected", "Откажи", "border-2 border-red-300 text-red-700 hover:bg-red-50")}
          </Row>
        )}
      />
      <Section
        title="Очаквани"
        list={expected}
        empty="Няма одобрени предстоящи посещения."
        render={(v) => (
          <Row key={v.id} visit={v}>
            {button(v, "inside", "Пристигна", "bg-blue-700 text-white hover:bg-blue-800")}
          </Row>
        )}
      />
      {done.length > 0 && (
        <Section
          title="Приключили (вчера и днес)"
          list={done}
          empty=""
          render={(v) => (
            <Row key={v.id} visit={v}>
              <Badge status={v.status} />
            </Row>
          )}
        />
      )}
    </div>
  );
};

const Visitors = () => {
  const navigate = useNavigate();
  const [user, setUser] = useState(null);

  useEffect(() => {
    if (!token()) {
      navigate("/login");
      return;
    }
    getCurrentUser(token())
      .then((currentUser) => (currentUser ? setUser(currentUser) : navigate("/login")))
      .catch(() => navigate("/login"));
  }, [navigate]);

  const staff = user?.role === "admin" || user?.role === "counselor";

  return (
    <div className="min-h-screen bg-slate-50">
      <div className="mx-auto max-w-3xl space-y-5 px-4 py-6 sm:py-8">
        <div>
          <h1 className="flex items-center gap-2 text-xl font-bold text-gray-900">
            <FaUserFriends className="text-[#791c1c]" /> Външни лица
          </h1>
          <p className="text-sm text-gray-500">
            {staff ? "Одобряване на външни лица и отбелязване кога идват и си тръгват" : "Заяви външно лице — възпитателят трябва да го одобри"}
          </p>
        </div>
        {!user ? <div className="py-12 text-center text-slate-400">Зареждане...</div> : staff ? <StaffView /> : <StudentView />}
      </div>
    </div>
  );
};

export default Visitors;
