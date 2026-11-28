import React, { useCallback, useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { FaBullhorn } from "react-icons/fa";
import {
  createAnnouncement,
  deleteAnnouncement,
  getAnnouncements,
  getCurrentUser,
  getManagedAnnouncements,
  updateAnnouncement,
} from "../api/auth";
import Avatar from "./Avatar";
import { formatDateTimeBg } from "../utils/dateTime";

const ROLE_LABELS = {
  admin: "Администратор",
  counselor: "Възпитател",
  maintenance: "Майстор",
  student: "Ученик",
};

const POSTER_ROLES = ["admin", "counselor", "maintenance"];

const audienceLabel = (audience) => (audience === "all" || !audience ? "Всички" : `Общежитие ${audience}`);

// "2026-11-30" -> "30.11"
const shortDate = (value) => {
  if (!value) return "";
  const [, month, day] = value.split("-");
  return `${Number(day)}.${month}`;
};

const todayValue = () => {
  const now = new Date();
  return `${now.getFullYear()}-${`${now.getMonth() + 1}`.padStart(2, "0")}-${`${now.getDate()}`.padStart(2, "0")}`;
};

const isExpired = (announcement) => Boolean(announcement.visible_until) && announcement.visible_until < todayValue();

const errorText = (error, fallback) => error?.data?.message || error?.message || fallback;

export const AnnouncementCard = ({ announcement, children }) => {
  const important = announcement.important;
  return (
    <div
      className={`rounded-2xl border p-4 space-y-2 ${
        important ? "border-rose-200 bg-rose-50" : "border-slate-200 bg-white"
      } ${isExpired(announcement) ? "opacity-60" : ""}`}
    >
      <div className="flex flex-wrap items-center gap-2">
        {important && (
          <span className="rounded-full bg-rose-700 px-2 py-0.5 text-[11px] font-bold text-white">ВАЖНО</span>
        )}
        <span
          className={`rounded-full px-2 py-0.5 text-[11px] font-semibold ${
            important ? "bg-rose-100 text-rose-800" : "bg-slate-100 text-slate-700"
          }`}
        >
          {audienceLabel(announcement.audience)}
        </span>
        {announcement.visible_until && (
          <span className={`text-xs ${important ? "text-rose-800" : "text-slate-500"}`}>
            {isExpired(announcement) ? "изтекло" : `до ${shortDate(announcement.visible_until)}`}
          </span>
        )}
      </div>
      <h3 className={`font-bold break-words ${important ? "text-rose-900" : "text-slate-900"}`}>{announcement.title}</h3>
      <p className={`text-sm whitespace-pre-line break-words ${important ? "text-rose-950" : "text-slate-700"}`}>
        {announcement.body}
      </p>
      <div className={`flex items-center gap-2 text-xs ${important ? "text-rose-800" : "text-slate-500"}`}>
        <Avatar
          user={{ full_name: announcement.author_name || "?", avatar: announcement.author_avatar }}
          className="w-6 h-6 text-[10px]"
        />
        <span>
          {announcement.author_name || "Изтрит потребител"}
          {announcement.author_role ? ` · ${ROLE_LABELS[announcement.author_role] || ""}` : ""} ·{" "}
          {formatDateTimeBg(announcement.created_at, { month: "short" })}
          {announcement.emailed ? " · изпратено по имейл" : ""}
        </span>
      </div>
      {children}
    </div>
  );
};

/** Compact list for home pages: the newest few announcements and a link to all. */
export const AnnouncementsPreview = ({ limit = 3 }) => {
  const [items, setItems] = useState(null);

  useEffect(() => {
    const token = localStorage.getItem("token");
    if (!token) return;
    getAnnouncements(token)
      .then((data) => setItems(Array.isArray(data) ? data : []))
      .catch(() => setItems([]));
  }, []);

  if (!items || items.length === 0) return null;

  return (
    <section className="space-y-3" aria-labelledby="announcements-preview-title">
      <div className="flex items-center justify-between">
        <h2 id="announcements-preview-title" className="font-bold text-slate-900 flex items-center gap-2">
          <FaBullhorn className="text-[#791c1c]" size={14} /> Съобщения
        </h2>
        <Link to="/announcements" className="text-sm font-semibold text-[#791c1c] hover:underline">
          Всички
        </Link>
      </div>
      <div className="grid gap-3 md:grid-cols-2">
        {items.slice(0, limit).map((announcement) => (
          <AnnouncementCard key={announcement.id} announcement={announcement} />
        ))}
      </div>
    </section>
  );
};

const emptyForm = (user) => ({
  title: "",
  body: "",
  audience: user?.role === "counselor" && user?.dormitory ? user.dormitory : "all",
  important: false,
  visibleUntil: "",
  sendEmail: true,
});

const Composer = ({ user, editing, onSaved, onCancel }) => {
  const [form, setForm] = useState(() =>
    editing
      ? {
          title: editing.title,
          body: editing.body,
          audience: editing.audience || "all",
          important: editing.important,
          visibleUntil: editing.visible_until || "",
          sendEmail: false,
        }
      : emptyForm(user)
  );
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState({ text: "", type: "" });

  const counselorDorm = user?.role === "counselor" ? user?.dormitory : null;
  const audienceOptions = counselorDorm ? [counselorDorm] : ["all", "1", "2"];
  const update = (field, value) => setForm((current) => ({ ...current, [field]: value }));

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (!form.title.trim() || !form.body.trim()) {
      setMessage({ text: "Попълнете заглавие и текст.", type: "error" });
      return;
    }
    const token = localStorage.getItem("token");
    setBusy(true);
    setMessage({ text: "", type: "" });
    const payload = {
      title: form.title.trim(),
      body: form.body.trim(),
      audience: form.audience,
      important: form.important,
      visibleUntil: form.visibleUntil || null,
      sendEmail: editing ? false : form.sendEmail,
    };
    try {
      const result = editing
        ? await updateAnnouncement(token, editing.id, payload)
        : await createAnnouncement(token, payload);
      setMessage({ text: result.message, type: "success" });
      if (!editing) setForm(emptyForm(user));
      await onSaved();
    } catch (error) {
      setMessage({ text: errorText(error, "Грешка при запазване."), type: "error" });
    } finally {
      setBusy(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5 shadow-sm space-y-4 h-fit">
      <h2 className="font-bold text-slate-900">{editing ? "Редакция на съобщение" : "Ново съобщение"}</h2>
      <div>
        <label htmlFor="ann-title" className="block text-sm font-semibold text-gray-600 mb-1">
          Заглавие
        </label>
        <input
          id="ann-title"
          maxLength={120}
          value={form.title}
          onChange={(event) => update("title", event.target.value)}
          placeholder="напр. Спиране на водата"
          className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-[#791c1c] focus:outline-none"
        />
      </div>
      <div>
        <label htmlFor="ann-body" className="block text-sm font-semibold text-gray-600 mb-1">
          Текст
        </label>
        <textarea
          id="ann-body"
          rows={4}
          maxLength={2000}
          value={form.body}
          onChange={(event) => update("body", event.target.value)}
          placeholder="напр. Утре от 9:00 до 12:00 няма да има вода на 2-ри етаж."
          className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-[#791c1c] focus:outline-none"
        />
      </div>
      <fieldset>
        <legend className="block text-sm font-semibold text-gray-600 mb-1">За кого</legend>
        <div className="grid grid-cols-3 gap-2">
          {audienceOptions.map((option) => (
            <button
              key={option}
              type="button"
              aria-pressed={form.audience === option}
              onClick={() => update("audience", option)}
              className={`rounded-lg border-2 px-2 py-2 text-sm font-semibold ${
                form.audience === option
                  ? "border-[#791c1c] bg-red-50 text-[#791c1c]"
                  : "border-slate-200 text-slate-600 hover:border-slate-300"
              }`}
            >
              {audienceLabel(option)}
            </button>
          ))}
        </div>
        {counselorDorm && (
          <p className="mt-1 text-xs text-slate-500">Възпитателите публикуват само за своето общежитие.</p>
        )}
      </fieldset>
      <div className="grid gap-3 sm:grid-cols-2">
        <div>
          <label htmlFor="ann-until" className="block text-sm font-semibold text-gray-600 mb-1">
            Показвай до <span className="font-normal text-gray-400">(по желание)</span>
          </label>
          <input
            id="ann-until"
            type="date"
            min={todayValue()}
            value={form.visibleUntil}
            onChange={(event) => update("visibleUntil", event.target.value)}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-[#791c1c] focus:outline-none"
          />
        </div>
        <div className="flex flex-col justify-end gap-2 text-sm text-slate-700">
          <label className="flex items-center gap-2">
            <input type="checkbox" checked={form.important} onChange={(event) => update("important", event.target.checked)} />
            Важно (червено, най-отгоре)
          </label>
          {!editing && (
            <label className="flex items-center gap-2">
              <input type="checkbox" checked={form.sendEmail} onChange={(event) => update("sendEmail", event.target.checked)} />
              Изпрати и по имейл
            </label>
          )}
        </div>
      </div>
      {message.text && (
        <div
          className={`rounded-lg px-3 py-2 text-sm ${
            message.type === "error" ? "bg-red-50 text-red-700" : "bg-green-50 text-green-700"
          }`}
        >
          {message.text}
        </div>
      )}
      <div className="flex gap-2">
        <button
          type="submit"
          disabled={busy}
          className="flex-1 rounded-lg bg-[#791c1c] px-4 py-2.5 text-sm font-semibold text-white hover:bg-[#5f1616] disabled:opacity-60"
        >
          {busy ? "Запазване..." : editing ? "Запази промените" : "Публикувай"}
        </button>
        {editing && (
          <button
            type="button"
            onClick={onCancel}
            className="rounded-lg border border-slate-200 px-4 py-2.5 text-sm font-semibold text-slate-600 hover:bg-slate-50"
          >
            Отказ
          </button>
        )}
      </div>
    </form>
  );
};

const Announcements = () => {
  const navigate = useNavigate();
  const [user, setUser] = useState(null);
  const [visible, setVisible] = useState([]);
  const [managed, setManaged] = useState([]);
  const [editing, setEditing] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const canPost = POSTER_ROLES.includes(user?.role);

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
      const poster = POSTER_ROLES.includes(currentUser.role);
      const [visibleData, managedData] = await Promise.all([
        getAnnouncements(token),
        poster ? getManagedAnnouncements(token) : Promise.resolve([]),
      ]);
      setVisible(Array.isArray(visibleData) ? visibleData : []);
      setManaged(Array.isArray(managedData) ? managedData : []);
      setError("");
    } catch (err) {
      if (err?.status === 401) {
        navigate("/login");
        return;
      }
      setError(errorText(err, "Грешка при зареждане на съобщенията."));
    } finally {
      setLoading(false);
    }
  }, [navigate]);

  useEffect(() => {
    load();
  }, [load]);

  const handleDelete = async (announcement) => {
    const token = localStorage.getItem("token");
    try {
      await deleteAnnouncement(token, announcement.id);
      if (editing?.id === announcement.id) setEditing(null);
      await load();
    } catch (err) {
      setError(errorText(err, "Грешка при изтриване."));
    }
  };

  const manageIds = new Set(managed.map((announcement) => announcement.id));
  // Posters see everything they can edit (expired included) plus everything else currently visible.
  const list = canPost
    ? [...managed, ...visible.filter((announcement) => !manageIds.has(announcement.id))].sort((a, b) => {
        if (a.important !== b.important) return a.important ? -1 : 1;
        return String(b.created_at).localeCompare(String(a.created_at));
      })
    : visible;

  return (
    <div className="min-h-screen bg-slate-50">
      <div className="max-w-5xl mx-auto px-4 py-6 sm:py-8 space-y-5">
        <div>
          <h1 className="text-xl font-bold text-gray-900 flex items-center gap-2">
            <FaBullhorn className="text-[#791c1c]" /> Съобщения
          </h1>
          <p className="text-gray-500 text-sm">
            {canPost ? "Публикувай съобщение за всички или за едно общежитие" : "Новини и важна информация за общежитието"}
          </p>
        </div>
        {error && <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>}
        {loading ? (
          <div className="py-12 text-center text-slate-400">Зареждане...</div>
        ) : (
          <div className={canPost ? "grid gap-5 lg:grid-cols-[0.9fr,1.1fr]" : ""}>
            {canPost && (
              <Composer
                key={editing ? `edit-${editing.id}` : "new"}
                user={user}
                editing={editing}
                onSaved={async () => {
                  setEditing(null);
                  await load();
                }}
                onCancel={() => setEditing(null)}
              />
            )}
            <div className="space-y-3">
              {canPost && <h2 className="font-bold text-slate-900">Публикувани</h2>}
              {list.length === 0 ? (
                <div className="rounded-2xl border border-dashed border-slate-200 bg-white py-10 text-center text-sm text-slate-400">
                  Няма съобщения.
                </div>
              ) : (
                list.map((announcement) => (
                  <AnnouncementCard key={announcement.id} announcement={announcement}>
                    {manageIds.has(announcement.id) && (
                      <div className="flex gap-2 pt-1">
                        <button
                          type="button"
                          onClick={() => setEditing(announcement)}
                          className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-600 hover:bg-slate-50"
                        >
                          Редакция
                        </button>
                        <button
                          type="button"
                          onClick={() => handleDelete(announcement)}
                          className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-50"
                        >
                          Изтрий
                        </button>
                      </div>
                    )}
                  </AnnouncementCard>
                ))
              )}
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

export default Announcements;
