import React, { useCallback, useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { FaBroom, FaExclamationTriangle, FaRedo, FaTimes } from "react-icons/fa";
import { getCurrentUser, getInspectionBoard, getMyInspection, saveInspection } from "../api/auth";
import { formatTimeBg } from "../utils/dateTime";

export const PARTS = ["small", "big", "corridor", "toilet", "bathroom"];

export const partLabel = (part, unit) => {
  switch (part) {
    case "small":
      return `${unit}М (малка стая)`;
    case "big":
      return `${unit}Г (голяма стая)`;
    case "corridor":
      return "Коридор";
    case "toilet":
      return "Тоалетна";
    case "bathroom":
      return "Баня";
    default:
      return part;
  }
};

export const RATINGS = [
  { value: "clean", label: "Чисто", active: "bg-green-600 text-white border-green-600", badge: "bg-green-100 text-green-800", faint: "bg-green-50 border-green-200 text-green-800" },
  { value: "ok", label: "Става", active: "bg-amber-500 text-white border-amber-500", badge: "bg-amber-100 text-amber-800", faint: "bg-amber-50 border-amber-200 text-amber-900" },
  { value: "dirty", label: "Мръсно", active: "bg-red-600 text-white border-red-600", badge: "bg-red-100 text-red-800", faint: "bg-red-50 border-red-200 text-red-800" },
];

const ratingInfo = (value) => RATINGS.find((rating) => rating.value === value);
const errorText = (error, fallback) => error?.data?.message || error?.message || fallback;
const WEEKDAYS = ["Нд", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб"];

// The status of an apartment today: not inspected yet, passed, failed, or failed and waiting for a recheck.
export const apartmentStatus = (apartment) => {
  if (!apartment.today) return "pending";
  if (apartment.today.passed) return "passed";
  return apartment.today.recheck ? "recheck" : "failed";
};

const STATUS_STYLES = {
  pending: { tile: "border-slate-200 bg-white", text: "text-slate-500", label: "Непроверен" },
  passed: { tile: "border-green-300 bg-green-50", text: "text-green-800", label: "Изряден" },
  failed: { tile: "border-red-300 bg-red-50", text: "text-red-800", label: "Не е изряден" },
  recheck: { tile: "border-amber-300 bg-amber-50", text: "text-amber-900", label: "Провери отново" },
};

// Seven dots for the last 7 days: green = passed, red = failed, grey = not inspected.
const WeekDots = ({ apartment }) => {
  const byDate = Object.fromEntries((apartment.week || []).map((day) => [day.date, day.passed]));
  const [y, m, d] = String(apartment.date).split("-").map(Number);
  const days = Array.from({ length: 7 }, (_, index) => {
    const date = new Date(y, m - 1, d - 6 + index);
    const key = `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
    return { key, weekday: WEEKDAYS[date.getDay()], passed: byDate[key] };
  });
  return (
    <div className="flex gap-1" aria-label="Последните 7 дни">
      {days.map((day) => (
        <span
          key={day.key}
          title={`${day.weekday}: ${day.passed === undefined ? "не е проверен" : day.passed ? "изряден" : "не е изряден"}`}
          className={`h-2.5 w-2.5 rounded-full ${
            day.passed === undefined ? "bg-slate-200" : day.passed ? "bg-green-500" : "bg-red-500"
          }`}
        />
      ))}
    </div>
  );
};

const residentsFor = (apartment, bedroom) =>
  apartment.residents.filter((resident) => resident.bedroom === bedroom).map((resident) => resident.name);

// The rating form for one apartment.
const InspectionForm = ({ apartment, onClose, onSaved }) => {
  // A recheck starts with an empty form; the first inspection's results are shown faintly
  // on the buttons so the counselor sees what was wrong before giving the new rating.
  const isRecheck = Boolean(apartment.today && !apartment.today.passed && apartment.today.recheck);
  const previous = useMemo(
    () => Object.fromEntries((apartment.today?.parts || []).map((item) => [item.part, item])),
    [apartment]
  );
  const initial = useMemo(() => {
    const ratings = {};
    const notes = {};
    if (!isRecheck) {
      (apartment.today?.parts || []).forEach((item) => {
        ratings[item.part] = item.rating;
        notes[item.part] = item.note || "";
      });
    }
    return { ratings, notes };
  }, [apartment, isRecheck]);
  const [ratings, setRatings] = useState(initial.ratings);
  const [notes, setNotes] = useState(initial.notes);
  const [openNotes, setOpenNotes] = useState(() => Object.keys(initial.notes).filter((part) => initial.notes[part]));
  const [recheck, setRecheck] = useState(Boolean(apartment.today?.recheck) && !isRecheck);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  const anyDirty = PARTS.some((part) => ratings[part] === "dirty");
  const complete = PARTS.every((part) => ratings[part]);

  const setAll = (value) => setRatings(Object.fromEntries(PARTS.map((part) => [part, value])));

  const handleSave = async () => {
    if (!complete) {
      setError("Оценете всички части на апартамента.");
      return;
    }
    setBusy(true);
    setError("");
    try {
      const parts = PARTS.map((part) => ({ part, rating: ratings[part], note: (notes[part] || "").trim() || null }));
      const result = await saveInspection(localStorage.getItem("token"), apartment.dormitory, apartment.unit, parts, anyDirty && recheck);
      onSaved(result?.apartment, result?.message);
    } catch (err) {
      setError(errorText(err, "Проверката не беше записана."));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/40 sm:items-center" role="dialog" aria-modal="true">
      <div className="max-h-[92vh] w-full max-w-lg overflow-y-auto rounded-t-2xl bg-white p-5 shadow-xl sm:rounded-2xl space-y-4">
        <div className="flex items-start justify-between gap-3">
          <div>
            <h2 className="text-xl font-bold text-slate-900">Апартамент {apartment.unit}</h2>
            <p className="text-sm text-slate-500">
              Общежитие {apartment.dormitory} · {apartment.residents.map((resident) => resident.name).join(", ")}
            </p>
          </div>
          <button type="button" onClick={onClose} aria-label="Затвори" className="rounded-lg p-2 text-slate-500 hover:bg-slate-100">
            <FaTimes />
          </button>
        </div>

        {isRecheck && (
          <div className="flex items-start gap-2 rounded-xl border border-amber-300 bg-amber-50 px-4 py-3 text-sm text-amber-900">
            <FaRedo className="mt-0.5 shrink-0" size={12} />
            <span>
              <b>Повторна проверка.</b> Бледо оцветени са оценките от първата проверка
              {apartment.today?.updated_at ? ` (${formatTimeBg(apartment.today.updated_at)})` : ""}. Дайте новата оценка.
            </span>
          </div>
        )}

        <button
          type="button"
          onClick={() => setAll("clean")}
          className="w-full rounded-lg border border-green-300 bg-green-50 px-3 py-2 text-sm font-semibold text-green-800 hover:bg-green-100"
        >
          Всичко е чисто
        </button>

        {PARTS.map((part) => {
          const people = part === "small" || part === "big" ? residentsFor(apartment, part) : [];
          const before = isRecheck ? previous[part] : null;
          return (
            <div key={part} className="space-y-2 border-t border-slate-100 pt-3">
              <div className="flex items-baseline justify-between gap-2">
                <span className="font-semibold text-slate-900">{partLabel(part, apartment.unit)}</span>
                {people.length > 0 && <span className="truncate text-xs text-slate-500">{people.join(", ")}</span>}
              </div>
              {before && (
                <p className="text-xs text-slate-500">
                  Първа проверка: <b className="font-semibold">{ratingInfo(before.rating)?.label || before.rating}</b>
                  {before.note ? ` — ${before.note}` : ""}
                </p>
              )}
              <div className="grid grid-cols-3 gap-2" role="radiogroup" aria-label={partLabel(part, apartment.unit)}>
                {RATINGS.map((rating) => (
                  <button
                    key={rating.value}
                    type="button"
                    role="radio"
                    aria-checked={ratings[part] === rating.value}
                    onClick={() => setRatings((current) => ({ ...current, [part]: rating.value }))}
                    title={before?.rating === rating.value ? "Оценка от първата проверка" : undefined}
                    className={`rounded-lg border-2 px-2 py-2 text-sm font-semibold ${
                      ratings[part] === rating.value
                        ? rating.active
                        : before?.rating === rating.value
                          ? `${rating.faint} border-dashed`
                          : "border-slate-200 text-slate-700 hover:border-slate-300"
                    }`}
                  >
                    {rating.label}
                  </button>
                ))}
              </div>
              {openNotes.includes(part) ? (
                <input
                  aria-label={`Бележка за ${partLabel(part, apartment.unit)}`}
                  value={notes[part] || ""}
                  maxLength={200}
                  onChange={(event) => setNotes((current) => ({ ...current, [part]: event.target.value }))}
                  placeholder="напр. дрехи по пода"
                  className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-[#791c1c] focus:outline-none"
                />
              ) : (
                <button
                  type="button"
                  onClick={() => setOpenNotes((current) => [...current, part])}
                  className="text-xs font-semibold text-[#791c1c] hover:underline"
                >
                  + бележка
                </button>
              )}
            </div>
          );
        })}

        {anyDirty && (
          <label className="flex items-center gap-3 rounded-xl border border-amber-300 bg-amber-50 px-4 py-3 text-sm text-amber-900">
            <input type="checkbox" checked={recheck} onChange={(event) => setRecheck(event.target.checked)} className="h-4 w-4" />
            <span>
              <b>Провери отново по-късно днес</b> — апартаментът ще се вижда в списъка „За повторна проверка“.
            </span>
          </label>
        )}

        {complete && (
          <div className={`rounded-xl px-4 py-3 text-sm font-semibold ${anyDirty ? "bg-red-50 text-red-800" : "bg-green-50 text-green-800"}`}>
            {anyDirty ? "Апартаментът НЕ е изряден (има „Мръсно“)." : "Апартаментът е изряден."}
          </div>
        )}
        {error && <p className="text-sm text-red-700">{error}</p>}

        <div className="flex gap-2">
          <button type="button" onClick={onClose} className="flex-1 rounded-lg border border-slate-200 px-4 py-2.5 font-semibold text-slate-700 hover:bg-slate-50">
            Отказ
          </button>
          <button
            type="button"
            onClick={handleSave}
            disabled={busy}
            className="flex-1 rounded-lg bg-[#791c1c] px-4 py-2.5 font-semibold text-white hover:bg-[#5f1616] disabled:opacity-60"
          >
            {busy ? "Записване..." : "Запази"}
          </button>
        </div>
      </div>
    </div>
  );
};

const FILTERS = [
  { value: "all", label: "Всички" },
  { value: "pending", label: "Непроверени" },
  { value: "recheck", label: "За повторна проверка" },
  { value: "failed", label: "Неизрядни" },
];

const StaffView = ({ apartments, setApartments }) => {
  const [filter, setFilter] = useState("all");
  const [dorm, setDorm] = useState("all");
  const [editing, setEditing] = useState(null);
  const [message, setMessage] = useState("");

  const dorms = [...new Set(apartments.map((apartment) => apartment.dormitory))].sort();
  const inDorm = apartments.filter((apartment) => dorm === "all" || apartment.dormitory === dorm);
  const counts = inDorm.reduce(
    (acc, apartment) => ({ ...acc, [apartmentStatus(apartment)]: (acc[apartmentStatus(apartment)] || 0) + 1 }),
    {}
  );
  const inspected = inDorm.length - (counts.pending || 0);
  const repeat = inDorm.filter((apartment) => apartment.repeat_offender);
  const shown = inDorm.filter((apartment) => {
    const status = apartmentStatus(apartment);
    if (filter === "all") return true;
    if (filter === "failed") return status === "failed" || status === "recheck";
    return status === filter;
  });

  const handleSaved = (updated, text) => {
    if (updated) {
      setApartments((current) =>
        current.map((apartment) =>
          apartment.dormitory === updated.dormitory && apartment.unit === updated.unit ? updated : apartment
        )
      );
    }
    setMessage(text || "Записано.");
    setEditing(null);
  };

  if (apartments.length === 0) {
    return (
      <div className="rounded-2xl border border-dashed border-slate-200 bg-white px-4 py-10 text-center text-sm text-slate-500">
        Няма ученици с въведена стая. Администраторът въвежда стаята на всеки ученик като <b>217М</b> или <b>217Г</b> при редакция на потребителя.
      </div>
    );
  }

  return (
    <div className="space-y-4">
      <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
        <div className="flex items-baseline justify-between">
          <span className="text-2xl font-bold text-slate-900">
            {inspected} / {inDorm.length}
          </span>
          <span className="text-sm text-slate-500">проверени днес</span>
        </div>
        <div className="mt-2 h-2 overflow-hidden rounded-full bg-slate-100">
          <div className="h-full bg-[#791c1c]" style={{ width: `${inDorm.length ? (inspected / inDorm.length) * 100 : 0}%` }} />
        </div>
        <div className="mt-2 flex flex-wrap gap-x-4 gap-y-1 text-xs text-slate-600">
          <span>✅ {counts.passed || 0} изрядни</span>
          <span>❌ {(counts.failed || 0) + (counts.recheck || 0)} неизрядни</span>
          <span>🔁 {counts.recheck || 0} за повторна</span>
        </div>
      </div>

      {repeat.length > 0 && (
        <div className="flex items-start gap-3 rounded-2xl border-2 border-red-300 bg-red-50 px-4 py-3 text-sm text-red-900">
          <FaExclamationTriangle className="mt-0.5 flex-shrink-0 text-red-600" aria-hidden="true" />
          <div>
            <b>Неизрядни 3+ пъти за последните 7 дни:</b>{" "}
            {repeat.map((apartment) => `${apartment.unit} (${apartment.failed_days}×)`).join(", ")}
          </div>
        </div>
      )}

      {message && <div className="rounded-xl border border-green-200 bg-green-50 px-4 py-3 text-sm text-green-800">{message}</div>}

      <div className="flex flex-wrap gap-2">
        {dorms.length > 1 &&
          ["all", ...dorms].map((value) => (
            <button
              key={`dorm-${value}`}
              type="button"
              onClick={() => setDorm(value)}
              className={`rounded-full px-3 py-1.5 text-xs font-semibold ${
                dorm === value ? "bg-slate-800 text-white" : "bg-white text-slate-600 border border-slate-200"
              }`}
            >
              {value === "all" ? "Двете общежития" : `Общежитие ${value}`}
            </button>
          ))}
        {FILTERS.map((option) => (
          <button
            key={option.value}
            type="button"
            onClick={() => setFilter(option.value)}
            className={`rounded-full px-3 py-1.5 text-xs font-semibold ${
              filter === option.value ? "bg-[#791c1c] text-white" : "bg-white text-slate-600 border border-slate-200"
            }`}
          >
            {option.label}
          </button>
        ))}
      </div>

      <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-4">
        {shown.map((apartment) => {
          const status = apartmentStatus(apartment);
          const style = STATUS_STYLES[status];
          return (
            <button
              key={`${apartment.dormitory}-${apartment.unit}`}
              type="button"
              onClick={() => {
                setMessage("");
                setEditing(apartment);
              }}
              className={`rounded-2xl border-2 p-3 text-left shadow-sm transition-shadow hover:shadow-md ${style.tile}`}
            >
              <div className="flex items-start justify-between gap-1">
                <span className="text-2xl font-bold text-slate-900">{apartment.unit}</span>
                {apartment.repeat_offender && <FaExclamationTriangle className="text-red-600" title="3+ неизрядни за седмицата" />}
              </div>
              {dorms.length > 1 && <div className="text-[11px] text-slate-500">Общежитие {apartment.dormitory}</div>}
              <div className={`mt-1 flex items-center gap-1 text-xs font-semibold ${style.text}`}>
                {status === "recheck" && <FaRedo size={10} />}
                {style.label}
                {apartment.today && ` · ${formatTimeBg(apartment.today.updated_at)}`}
              </div>
              <div className="mt-1 truncate text-xs text-slate-500">
                {apartment.residents.map((resident) => resident.name.split(" ")[0]).join(", ")}
              </div>
              <div className="mt-2">
                <WeekDots apartment={apartment} />
              </div>
            </button>
          );
        })}
      </div>
      {shown.length === 0 && <p className="py-6 text-center text-sm text-slate-400">Няма апартаменти в този филтър.</p>}

      {editing && <InspectionForm apartment={editing} onClose={() => setEditing(null)} onSaved={handleSaved} />}
    </div>
  );
};

const StudentView = ({ data }) => {
  const apartment = data?.apartment;
  if (!apartment) {
    return (
      <div className="rounded-2xl border border-dashed border-slate-200 bg-white px-4 py-10 text-center text-sm text-slate-500">
        Администраторът още не е въвел стаята ти.
      </div>
    );
  }
  const status = apartmentStatus(apartment);
  const style = STATUS_STYLES[status];
  const parts = apartment.today?.parts || [];

  return (
    <div className="space-y-4">
      <div className={`rounded-2xl border-2 p-5 ${style.tile}`}>
        <div className="flex items-baseline justify-between gap-2">
          <span className="text-2xl font-bold text-slate-900">Апартамент {apartment.unit}</span>
          <WeekDots apartment={apartment} />
        </div>
        <div className={`mt-1 text-lg font-semibold ${style.text}`}>
          {status === "pending" ? "Още не е проверен днес" : style.label}
        </div>
        {apartment.today && (
          <div className="text-sm text-slate-600">
            Проверено от {apartment.today.inspector_name || "възпитател"} в {formatTimeBg(apartment.today.updated_at)}
            {status === "recheck" && " · ще бъде проверен отново днес"}
          </div>
        )}
      </div>

      {apartment.repeat_offender && (
        <div className="flex items-start gap-3 rounded-2xl border-2 border-red-300 bg-red-50 px-4 py-3 text-sm text-red-900">
          <FaExclamationTriangle className="mt-0.5 flex-shrink-0 text-red-600" aria-hidden="true" />
          <div>
            Апартаментът е бил неизряден <b>{apartment.failed_days} пъти</b> за последните 7 дни.
          </div>
        </div>
      )}

      {parts.length > 0 && (
        <div className="rounded-2xl border border-slate-200 bg-white shadow-sm divide-y divide-slate-100">
          {parts.map((item) => {
            const info = ratingInfo(item.rating);
            const mine = item.part === data.my_bedroom;
            return (
              <div key={item.part} className={`px-4 py-3 ${mine ? "bg-slate-50" : ""}`}>
                <div className="flex items-center justify-between gap-2">
                  <span className="font-semibold text-slate-900">
                    {partLabel(item.part, apartment.unit)}
                    {mine && <span className="ml-2 text-xs font-normal text-slate-500">(твоята стая)</span>}
                  </span>
                  {info && <span className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${info.badge}`}>{info.label}</span>}
                </div>
                {item.note && <div className="mt-0.5 text-sm text-slate-600">„{item.note}“</div>}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};

const Inspections = () => {
  const navigate = useNavigate();
  const [user, setUser] = useState(null);
  const [apartments, setApartments] = useState(null);
  const [mine, setMine] = useState(null);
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
      if (currentUser.role === "admin" || currentUser.role === "counselor") {
        const data = await getInspectionBoard(token);
        setApartments(Array.isArray(data) ? data : []);
      } else {
        setMine((await getMyInspection(token)) || {});
      }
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
  }, [load]);

  const loading = staffView ? apartments === null : mine === null;

  return (
    <div className="min-h-screen bg-slate-50">
      <div className="max-w-5xl mx-auto px-4 py-6 sm:py-8 space-y-5">
        <div>
          <h1 className="text-xl font-bold text-gray-900 flex items-center gap-2">
            <FaBroom className="text-[#791c1c]" /> {staffView ? "Проверка на стаите" : "Чистота на стаята"}
          </h1>
          <p className="text-gray-500 text-sm">
            {staffView
              ? "Оценете всяка част на апартамента. Едно „Мръсно“ прави целия апартамент неизряден."
              : "Резултатът от днешната проверка на възпитателя"}
          </p>
        </div>
        {error && <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>}
        {!user || loading ? (
          !error && <div className="py-12 text-center text-slate-400">Зареждане...</div>
        ) : staffView ? (
          <StaffView apartments={apartments} setApartments={setApartments} />
        ) : (
          <StudentView data={mine} />
        )}
      </div>
    </div>
  );
};

export default Inspections;
