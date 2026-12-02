import React, { useCallback, useEffect, useMemo, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { FaMapMarkedAlt, FaTimes } from "react-icons/fa";
import {
  endEvacuation,
  getActiveEvacuations,
  getCurrentUser,
  getDormMap,
  getKitchen,
  getRecentEvacuations,
  setEvacuationOut,
  startEvacuation,
} from "../api/auth";
import FloorPlan from "./FloorPlan";
import { DORM_ONE_FLOORS, DORM_ONE_UNITS, FLOORS } from "../utils/dormLayout";
import { formatDateTimeBg, formatTimeBg } from "../utils/dateTime";
import { EVACUATION_UPDATED_EVENT } from "./EvacuationBanner";

const token = () => localStorage.getItem("token");
const errorText = (error, fallback) => error?.data?.message || error?.message || fallback;

const LAYERS = [
  { value: "presence", label: "Присъствие" },
  { value: "inspection", label: "Проверка" },
  { value: "cleanups", label: "Оборки" },
  { value: "repairs", label: "Ремонти" },
  { value: "noise", label: "Шум и SOS" },
];

const COLORS = {
  green: { fill: "#dcfce7", text: "#166534" },
  red: { fill: "#fee2e2", text: "#991b1b" },
  amber: { fill: "#fef3c7", text: "#92400e" },
  grey: { fill: "#f1f5f9", text: "#64748b" },
  white: { fill: "#ffffff", text: "#334155" },
};

const PRESENCE_LABEL = { in: "в общежитието", pending: "чака отписване", away: "отписан/а", unknown: "без статус" };
const PRESENCE_STYLE = {
  in: "bg-green-100 text-green-800",
  pending: "bg-amber-100 text-amber-800",
  away: "bg-slate-100 text-slate-600",
  unknown: "bg-slate-100 text-slate-500",
};
const RATING = { clean: "Чисто", ok: "Става", dirty: "Мръсно" };
const RATING_STYLE = { clean: "bg-green-100 text-green-800", ok: "bg-amber-100 text-amber-800", dirty: "bg-red-100 text-red-800" };
const PART_LABEL = (part, unit) =>
  ({ small: `${unit}М`, big: `${unit}Г`, corridor: "Коридор", toilet: "Тоалетна", bathroom: "Баня" })[part] || part;
const SOS_LABEL = { sick: "Болен/а", injury: "Нараняване", room: "Проблем в стаята", safety: "Застрашен/а", other: "Друго" };

export const emptyApartment = (unit) => ({ unit, residents: [], inspection: null, inspection_parts: [], repairs: [], noise: [], sos: [], guests: [] });

// How an apartment looks on the map for the chosen view.
export const lookFor = (apartment, layer, evacuation) => {
  const a = apartment;
  const residents = a.residents;
  if (layer === "evacuation" && evacuation) {
    const inList = evacuation.students.filter((s) => residents.some((r) => r.id === s.student_id));
    if (inList.length === 0) return { ...COLORS.grey, caption: residents.length ? "няма вътре" : "" };
    const missing = inList.filter((s) => !s.out).length;
    return missing
      ? { ...COLORS.red, badge: missing, caption: `${inList.length - missing}/${inList.length} навън`, label: `липсват ${missing}` }
      : { ...COLORS.green, caption: "всички навън", label: "всички навън" };
  }
  if (layer === "presence") {
    if (residents.length === 0) return { ...COLORS.white, caption: "празен" };
    const inside = residents.filter((r) => r.presence !== "away").length;
    const pending = residents.some((r) => r.presence === "pending");
    const sickCount = residents.filter((r) => r.sick).length;
    const guests = (a.guests || []).length;
    const caption = [`${inside}/${residents.length} тук`, sickCount ? `${sickCount} болен` : null, guests ? `+${guests} външ.` : null]
      .filter(Boolean)
      .join(" · ");
    if (pending) return { ...COLORS.amber, caption, label: "има чакащо отписване" };
    return inside ? { ...COLORS.green, caption } : { ...COLORS.grey, caption: "всички отписани" };
  }
  if (layer === "inspection") {
    if (!a.inspection) return { ...COLORS.white, caption: residents.length ? "непроверен" : "" };
    if (a.inspection === "passed") return { ...COLORS.green, caption: "изряден" };
    return a.inspection === "recheck"
      ? { ...COLORS.amber, caption: "провери отново" }
      : { ...COLORS.red, caption: "неизряден" };
  }
  if (layer === "cleanups") {
    const left = residents.reduce((sum, r) => sum + r.cleanups_left, 0);
    const who = residents.filter((r) => r.cleanups_left > 0).length;
    return left ? { ...COLORS.red, badge: left, caption: `${who} с оборки`, label: `${left} оборки` } : { ...COLORS.white };
  }
  if (layer === "repairs") {
    if (a.repairs.length === 0) return { ...COLORS.white };
    const urgent = a.repairs.some((r) => r.urgent);
    return {
      ...(urgent ? COLORS.red : COLORS.amber),
      badge: a.repairs.length,
      badgeColor: urgent ? "#dc2626" : "#d97706",
      caption: urgent ? "спешен ремонт" : "ремонт",
    };
  }
  if (layer === "noise") {
    if (a.sos.length) return { ...COLORS.red, pulse: true, caption: "SOS", label: "активен SOS" };
    const open = a.noise.filter((n) => n.status === "open").length;
    if (open) return { ...COLORS.amber, badge: open, badgeColor: "#d97706", caption: "шум" };
    return a.noise.length ? { ...COLORS.white, caption: "шум (проверен)" } : { ...COLORS.white };
  }
  return { ...COLORS.white };
};

const Legend = ({ layer }) => {
  const items = {
    evacuation: [["green", "Всички навън"], ["red", "Липсва някой (числото = колко)"], ["grey", "Никой не е вътре"]],
    presence: [["green", "В общежитието"], ["amber", "Има чакащо отписване"], ["grey", "Всички отписани"], ["white", "Празен"]],
    inspection: [["green", "Изряден"], ["amber", "За повторна проверка"], ["red", "Неизряден"], ["white", "Непроверен днес"]],
    cleanups: [["red", "Има оборки (числото = общо оставащи)"], ["white", "Няма оборки"]],
    repairs: [["red", "Спешен ремонт"], ["amber", "Отворен ремонт"], ["white", "Няма"]],
    noise: [["red", "Активен SOS (мига)"], ["amber", "Сигнал за шум (48 ч)"], ["white", "Няма"]],
  }[layer];
  return (
    <div className="flex flex-wrap gap-x-5 gap-y-2 text-xs text-slate-700">
      {items.map(([color, label]) => (
        <span key={label} className="flex items-center gap-2">
          <span className="h-4 w-4 rounded border border-slate-400" style={{ background: COLORS[color].fill }} />
          {label}
        </span>
      ))}
      <span className="text-slate-500">М / Г = малка и голяма стая</span>
    </div>
  );
};

// --- Apartment details ---------------------------------------------------------

const ApartmentPanel = ({ apartment, evacuation, onClose, onToggleOut, busy }) => {
  const a = apartment;
  const marks = evacuation ? Object.fromEntries(evacuation.students.map((s) => [s.student_id, s])) : {};
  const byBedroom = (bedroom) => a.residents.filter((r) => r.bedroom === bedroom);
  const groups = [
    [`${a.unit}М (малка)`, byBedroom("small")],
    [`${a.unit}Г (голяма)`, byBedroom("big")],
    ["Без М/Г", a.residents.filter((r) => !r.bedroom)],
  ].filter(([, list]) => list.length);

  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/40 sm:items-center" role="dialog" aria-modal="true">
      <div className="max-h-[92vh] w-full max-w-lg space-y-4 overflow-y-auto rounded-t-2xl bg-slate-50 p-5 shadow-xl sm:rounded-2xl">
        <div className="flex items-start justify-between">
          <h2 className="text-2xl font-bold text-slate-900">Апартамент {a.unit}</h2>
          <button type="button" onClick={onClose} aria-label="Затвори" className="rounded-lg p-2 text-slate-500 hover:bg-slate-200">
            <FaTimes />
          </button>
        </div>

        {a.sos.length > 0 && (
          <div className="rounded-xl border-2 border-red-400 bg-red-50 px-4 py-3 text-sm text-red-900">
            <b>Активен SOS:</b>{" "}
            {a.sos.map((s) => `${s.student_name} — ${SOS_LABEL[s.category] || s.category}`).join("; ")}{" "}
            <Link to="/sos" className="font-semibold">
              Виж →
            </Link>
          </div>
        )}

        <section className="rounded-xl border border-slate-200 bg-white p-4">
          <h3 className="mb-2 text-sm font-bold uppercase tracking-wide text-slate-500">Живеят тук</h3>
          {groups.length === 0 ? (
            <p className="text-sm text-slate-400">Няма ученици с тази стая.</p>
          ) : (
            groups.map(([title, list]) => (
              <div key={title} className="mb-2 last:mb-0">
                <div className="text-xs font-semibold text-slate-500">{title}</div>
                <ul className="divide-y divide-slate-100">
                  {list.map((r) => {
                    const mark = marks[r.id];
                    return (
                      <li key={r.id} className="flex flex-wrap items-center justify-between gap-2 py-2">
                        <div>
                          <div className="font-semibold text-slate-900">{r.name}</div>
                          <div className="mt-0.5 flex flex-wrap gap-1 text-[11px]">
                            <span className={`rounded-full px-2 py-0.5 font-semibold ${PRESENCE_STYLE[r.presence]}`}>
                              {PRESENCE_LABEL[r.presence]}
                            </span>
                            {r.sick && <span className="rounded-full bg-amber-100 px-2 py-0.5 font-semibold text-amber-800">болен/а днес</span>}
                            {r.cleanups_left > 0 && (
                              <span className="rounded-full bg-red-100 px-2 py-0.5 font-semibold text-red-800">
                                {r.cleanups_left} оборки
                              </span>
                            )}
                          </div>
                        </div>
                        {evacuation &&
                          (mark ? (
                            <button
                              type="button"
                              disabled={busy}
                              onClick={() => onToggleOut(r.id, !mark.out)}
                              className={`min-h-[40px] rounded-lg px-3 py-2 text-sm font-semibold disabled:opacity-60 ${
                                mark.out ? "bg-green-700 text-white" : "border-2 border-red-300 text-red-700"
                              }`}
                            >
                              {mark.out ? "✓ Навън" : "Отбележи навън"}
                            </button>
                          ) : (
                            <span className="text-xs text-slate-500">не е бил/а вътре</span>
                          ))}
                      </li>
                    );
                  })}
                </ul>
              </div>
            ))
          )}
        </section>

        <section className="rounded-xl border border-slate-200 bg-white p-4">
          <h3 className="mb-2 text-sm font-bold uppercase tracking-wide text-slate-500">Днешна проверка</h3>
          {a.inspection_parts.length === 0 ? (
            <p className="text-sm text-slate-400">
              Още не е проверен.{" "}
              <Link to="/inspections" className="font-semibold">
                Провери →
              </Link>
            </p>
          ) : (
            <ul className="space-y-1 text-sm">
              {a.inspection_parts.map((part) => (
                <li key={part.part} className="flex items-center justify-between gap-2">
                  <span>
                    {PART_LABEL(part.part, a.unit)}
                    {part.note ? <span className="text-slate-500"> — „{part.note}“</span> : ""}
                  </span>
                  <span className={`rounded-full px-2 py-0.5 text-xs font-semibold ${RATING_STYLE[part.rating]}`}>
                    {RATING[part.rating]}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </section>

        {(a.guests || []).length > 0 && (
          <section className="rounded-xl border border-blue-200 bg-blue-50 p-4">
            <h3 className="mb-1 text-sm font-bold uppercase tracking-wide text-blue-700">Външни лица в момента</h3>
            <ul className="space-y-1 text-sm text-blue-900">
              {a.guests.map((g) => (
                <li key={g.id}>
                  <b>{g.guest_name}</b> при {g.host_name}
                  {g.arrived_at ? ` · от ${formatTimeBg(g.arrived_at)}` : ""}
                </li>
              ))}
            </ul>
          </section>
        )}

        {a.repairs.length > 0 && (
          <section className="rounded-xl border border-slate-200 bg-white p-4">
            <h3 className="mb-2 text-sm font-bold uppercase tracking-wide text-slate-500">Отворени ремонти</h3>
            <ul className="space-y-2 text-sm">
              {a.repairs.map((r) => (
                <li key={r.id}>
                  {r.urgent && <span className="mr-1 rounded bg-red-600 px-1.5 py-0.5 text-[10px] font-bold text-white">СПЕШНО</span>}
                  {r.description}
                  <div className="text-xs text-slate-500">
                    {r.location} · {formatDateTimeBg(r.created_at, { month: "short" })}
                  </div>
                </li>
              ))}
            </ul>
          </section>
        )}

        {a.noise.length > 0 && (
          <section className="rounded-xl border border-slate-200 bg-white p-4">
            <h3 className="mb-2 text-sm font-bold uppercase tracking-wide text-slate-500">Сигнали за шум (48 ч)</h3>
            <ul className="space-y-1 text-sm">
              {a.noise.map((n) => (
                <li key={n.id}>
                  Стая {n.room} · {formatDateTimeBg(n.created_at, { month: "short" })} —{" "}
                  {n.status === "open" ? <b className="text-amber-700">непроверен</b> : "проверен"}
                  {n.note ? <span className="text-slate-500"> („{n.note}“)</span> : ""}
                </li>
              ))}
            </ul>
          </section>
        )}
      </div>
    </div>
  );
};

// --- Evacuation bar -----------------------------------------------------------------

const Elapsed = ({ since }) => {
  const [now, setNow] = useState(Date.now());
  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(timer);
  }, []);
  const seconds = Math.max(0, Math.floor((now - new Date(since).getTime()) / 1000));
  return (
    <span>
      {Math.floor(seconds / 60)}:{String(seconds % 60).padStart(2, "0")}
    </span>
  );
};

const EvacuationBar = ({ evacuation, onEnd, busy }) => {
  const missing = evacuation.students.filter((s) => !s.out);
  return (
    <div className="space-y-3 rounded-2xl border-2 border-red-300 bg-red-50 p-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-3">
          <span className="animate-pulse rounded-full bg-red-600 px-3 py-1 text-xs font-extrabold tracking-wider text-white">
            {evacuation.drill ? "УЧЕБНА ЕВАКУАЦИЯ" : "ЕВАКУАЦИЯ"}
          </span>
          <span className="text-sm text-red-900">
            Започната в {formatTimeBg(evacuation.started_at)} от {evacuation.started_by_name} · <Elapsed since={evacuation.started_at} />
          </span>
        </div>
        <div className="flex items-center gap-4">
          <span className="text-sm text-red-900">
            Навън:{" "}
            <b className="text-2xl text-slate-900">
              {evacuation.out} / {evacuation.total}
            </b>
          </span>
          <button
            type="button"
            disabled={busy}
            onClick={onEnd}
            className="min-h-[44px] rounded-lg bg-slate-900 px-4 py-2 text-sm font-semibold text-white hover:bg-slate-800 disabled:opacity-60"
          >
            Приключи
          </button>
        </div>
      </div>
      {missing.length > 0 && (
        <div className="text-sm text-red-900">
          <b>Липсват ({missing.length}):</b> {missing.map((s) => `${s.name}${s.room ? ` (${s.room})` : ""}`).join(", ")}
        </div>
      )}
    </div>
  );
};

// --- Page ----------------------------------------------------------------------------

const DormMap = () => {
  const navigate = useNavigate();
  const [user, setUser] = useState(null);
  const [dorm, setDorm] = useState(null);
  const [data, setData] = useState(null);
  const [kitchen, setKitchen] = useState(null);
  const [evacuations, setEvacuations] = useState([]);
  const [recent, setRecent] = useState([]);
  const [layer, setLayer] = useState("presence");
  const [floor, setFloor] = useState("all");
  const [selected, setSelected] = useState(null);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    if (!token()) {
      navigate("/login");
      return;
    }
    try {
      const currentUser = user || (await getCurrentUser(token()));
      if (!currentUser) {
        navigate("/login");
        return;
      }
      if (!["admin", "counselor"].includes(currentUser.role)) {
        navigate("/");
        return;
      }
      if (!user) setUser(currentUser);
      const [map, active, ended, kitchenData] = await Promise.all([
        getDormMap(token(), dorm),
        getActiveEvacuations(token()),
        getRecentEvacuations(token()).catch(() => []),
        getKitchen(token()).catch(() => null),
      ]);
      setData(map);
      if (!dorm) setDorm(map?.dormitory || "1");
      setEvacuations(Array.isArray(active) ? active : []);
      setRecent(Array.isArray(ended) ? ended : []);
      setKitchen(kitchenData);
      setError("");
    } catch (err) {
      if (err?.status === 401) {
        navigate("/login");
        return;
      }
      setError(errorText(err, "Грешка при зареждане на картата."));
    }
  }, [navigate, user, dorm]);

  const evacuation = evacuations.find((e) => e.dormitory === (data?.dormitory || dorm));

  useEffect(() => {
    load();
    const timer = setInterval(load, evacuation ? 5000 : 20000);
    return () => clearInterval(timer);
  }, [load, evacuation]);

  useEffect(() => {
    if (evacuation) setLayer("evacuation");
    else setLayer((current) => (current === "evacuation" ? "presence" : current));
  }, [evacuation]);

  const apartments = useMemo(
    () => Object.fromEntries((data?.apartments || []).map((apartment) => [apartment.unit, apartment])),
    [data]
  );
  const apartment = (unit) => apartments[unit] || emptyApartment(unit);

  const kitchenInfo = useMemo(() => {
    if (!kitchen?.devices) return {};
    const count = (group) => {
      const list = kitchen.devices.filter((d) => d.group === group);
      return `${list.filter((d) => d.used_by).length}/${list.length}`;
    };
    return { kitchen: [`Готвене ${count("cooking")}`, `Пране ${count("laundry")}`] };
  }, [kitchen]);

  const run = async (fn, okText) => {
    setBusy(true);
    setError("");
    setMessage("");
    try {
      await fn();
      if (okText) setMessage(okText);
      window.dispatchEvent(new Event(EVACUATION_UPDATED_EVENT));
      await load();
    } catch (err) {
      setError(errorText(err, "Грешка."));
    } finally {
      setBusy(false);
    }
  };

  const handleStart = () => {
    const answer = window.prompt(
      `Започване на евакуация в Общежитие ${data.dormitory}.\nНапиши 1 за УЧЕБНА или 2 за ИСТИНСКА евакуация:`,
      "1"
    );
    if (answer === null) return;
    const drill = answer.trim() !== "2";
    run(() => startEvacuation(token(), data.dormitory, drill), drill ? "Учебната евакуация започна." : "Евакуацията започна.");
  };

  const handleEnd = () => {
    const missing = evacuation.total - evacuation.out;
    const text = missing
      ? `Още ${missing} ученици не са отбелязани навън. Да приключа ли евакуацията?`
      : "Всички са навън. Да приключа ли евакуацията?";
    if (window.confirm(text)) run(() => endEvacuation(token(), evacuation.id), "Евакуацията е приключена и записана.");
  };

  const toggleOut = (studentId, out) => run(() => setEvacuationOut(token(), evacuation.id, studentId, out));

  if (!data) {
    return (
      <div className="min-h-screen bg-slate-50 px-4 py-12 text-center text-slate-400">
        {error ? <span className="text-red-700">{error}</span> : "Зареждане..."}
      </div>
    );
  }

  const isDormOne = data.dormitory === "1";
  const canSwitchDorm = user?.role === "admin" || (user?.role === "counselor" && !user?.dormitory);
  const unplaced = isDormOne ? (data.apartments || []).filter((a) => !DORM_ONE_UNITS.has(a.unit)) : data.apartments || [];
  const look = (unit) => lookFor(apartment(unit), layer, evacuation);
  const shownFloors = floor === "all" ? FLOORS : [floor];
  const layers = evacuation ? [{ value: "evacuation", label: "Евакуация" }, ...LAYERS] : LAYERS;

  return (
    <div className="min-h-screen bg-slate-50">
      <div className="mx-auto max-w-7xl space-y-4 px-4 py-6 sm:py-8">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div>
            <h1 className="flex items-center gap-2 text-xl font-bold text-gray-900">
              <FaMapMarkedAlt className="text-[#791c1c]" /> Карта на Общежитие {data.dormitory}
            </h1>
            <p className="text-sm text-gray-500">
              {isDormOne ? "Натисни апартамент, за да видиш кой живее там." : "Планът на това общежитие още не е въведен — показваме апартаментите като списък."}
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            {canSwitchDorm &&
              ["1", "2"].map((value) => (
                <button
                  key={value}
                  type="button"
                  onClick={() => {
                    setDorm(value);
                    setData(null);
                    setSelected(null);
                  }}
                  className={`min-h-[40px] rounded-lg border-2 px-3 text-sm font-semibold ${
                    data.dormitory === value ? "border-slate-800 bg-slate-800 text-white" : "border-slate-200 bg-white text-slate-600"
                  }`}
                >
                  Общежитие {value}
                </button>
              ))}
            {!evacuation && (
              <button
                type="button"
                disabled={busy}
                onClick={handleStart}
                className="min-h-[40px] rounded-lg bg-red-600 px-4 text-sm font-bold text-white hover:bg-red-700 disabled:opacity-60"
              >
                Започни евакуация
              </button>
            )}
          </div>
        </div>

        {message && <div className="rounded-xl border border-green-200 bg-green-50 px-4 py-3 text-sm text-green-800">{message}</div>}
        {error && <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>}
        {evacuation && <EvacuationBar evacuation={evacuation} onEnd={handleEnd} busy={busy} />}

        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex flex-wrap gap-2" role="tablist" aria-label="Изглед">
            {layers.map((option) => (
              <button
                key={option.value}
                type="button"
                role="tab"
                aria-selected={layer === option.value}
                onClick={() => setLayer(option.value)}
                className={`min-h-[40px] rounded-full px-4 text-sm font-semibold ${
                  layer === option.value
                    ? option.value === "evacuation"
                      ? "bg-red-600 text-white"
                      : "bg-[#791c1c] text-white"
                    : "border border-slate-200 bg-white text-slate-600"
                }`}
              >
                {option.label}
              </button>
            ))}
          </div>
          {isDormOne && (
            <div className="flex flex-wrap gap-1">
              {["all", ...FLOORS].map((value) => (
                <button
                  key={value}
                  type="button"
                  onClick={() => setFloor(value)}
                  className={`min-h-[40px] rounded-lg px-3 text-sm font-semibold ${
                    floor === value ? "bg-slate-800 text-white" : "border border-slate-200 bg-white text-slate-600"
                  }`}
                >
                  {value === "all" ? "Всички етажи" : `Етаж ${value}`}
                </button>
              ))}
            </div>
          )}
        </div>
        <Legend layer={layer} />

        {isDormOne &&
          shownFloors.map((f) => (
            <div key={f} className="space-y-2 rounded-2xl border border-slate-200 bg-white p-3 shadow-sm sm:p-4">
              <div className="text-base font-extrabold text-slate-900">Етаж {f}</div>
              <div className="overflow-x-auto">
                <div className="min-w-[720px]">
                  <FloorPlan
                    floor={f}
                    cells={DORM_ONE_FLOORS[f]}
                    look={look}
                    selected={selected}
                    onSelect={setSelected}
                    roomInfo={f === 2 ? kitchenInfo : {}}
                  />
                </div>
              </div>
            </div>
          ))}

        {unplaced.length > 0 && (
          <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
            <h2 className="mb-3 font-bold text-slate-900">
              {isDormOne ? "Стаи, които не са на плана" : "Апартаменти"}
            </h2>
            <div className="grid grid-cols-2 gap-2 sm:grid-cols-4 lg:grid-cols-6">
              {unplaced.map((a) => {
                const style = look(a.unit);
                return (
                  <button
                    key={a.unit}
                    type="button"
                    onClick={() => setSelected(a.unit)}
                    className={`rounded-xl border-2 p-3 text-left ${style.pulse ? "animate-pulse" : ""}`}
                    style={{ background: style.fill, borderColor: "#cbd5e1", color: style.text }}
                  >
                    <div className="text-lg font-bold">{a.unit}</div>
                    <div className="text-xs font-semibold">{style.caption || `${a.residents.length} ученици`}</div>
                  </button>
                );
              })}
            </div>
          </div>
        )}

        {data.unassigned?.length > 0 && (
          <p className="text-sm text-slate-500">
            {data.unassigned.length} ученици нямат въведена стая и не се виждат на картата.
          </p>
        )}

        {recent.length > 0 && (
          <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
            <h2 className="mb-2 font-bold text-slate-900">Последни евакуации</h2>
            <ul className="divide-y divide-slate-100 text-sm">
              {recent.map((e) => {
                const seconds = Math.round((new Date(e.ended_at) - new Date(e.started_at)) / 1000);
                const missing = e.students.filter((s) => !s.out);
                return (
                  <li key={e.id} className="py-2">
                    <b>{formatDateTimeBg(e.started_at, { month: "short" })}</b> · Общ. {e.dormitory} ·{" "}
                    {e.drill ? "учебна" : "истинска"} · {Math.floor(seconds / 60)} мин {seconds % 60} сек · навън {e.out}/{e.total}
                    {missing.length > 0 && <span className="text-red-700"> · липсваха: {missing.map((s) => s.name).join(", ")}</span>}
                  </li>
                );
              })}
            </ul>
          </div>
        )}
      </div>

      {selected && (
        <ApartmentPanel
          apartment={apartment(selected)}
          evacuation={evacuation}
          onClose={() => setSelected(null)}
          onToggleOut={toggleOut}
          busy={busy}
        />
      )}
    </div>
  );
};

export default DormMap;
