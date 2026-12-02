import React, { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { FaChartBar } from "react-icons/fa";
import { getCurrentUser, getStats } from "../api/auth";
import { formatDateTimeBg } from "../utils/dateTime";

const token = () => localStorage.getItem("token");
const errorText = (error, fallback) => error?.data?.message || error?.message || fallback;

// Validated categorical slots (blue, orange, aqua); text always uses text colours, never the series colour.
const C = { blue: "#257de0", orange: "#f47230", aqua: "#00b894", grid: "#e2e8f0", axis: "#64748b" };

const PERIODS = [
  { value: "day", label: "Ден" },
  { value: "week", label: "Седмица" },
  { value: "month", label: "Месец" },
  { value: "term", label: "Срок" },
  { value: "year", label: "Година" },
];
const PREVIOUS = { day: "вчера", week: "същите дни миналата седмица", month: "същите дни миналия месец", term: "миналия срок", year: "миналата учебна година" };
const MONTHS = ["яну", "фев", "мар", "апр", "май", "юни", "юли", "авг", "сеп", "окт", "ное", "дек"];
const WEEKDAYS = ["нд", "пн", "вт", "ср", "чт", "пт", "сб"];
const REPAIR_LABEL = {
  door: "Врати и брави",
  window: "Прозорци",
  heating: "Отопление",
  plumbing: "ВиК",
  electricity: "Електричество",
  furniture: "Мебели",
  internet: "Интернет",
  other: "Друго",
};

const parseDay = (key) => {
  const [y, m, d] = key.split("-").map(Number);
  return new Date(y, m - 1, d || 1);
};

const bucketLabel = (key, granularity, period) => {
  if (granularity === "hour") return `${key}:00`;
  const date = parseDay(key);
  if (granularity === "month") return MONTHS[date.getMonth()];
  if (period === "week") return WEEKDAYS[date.getDay()];
  return `${date.getDate()}.${String(date.getMonth() + 1).padStart(2, "0")}`;
};

const bucketTitle = (key, granularity) => {
  if (granularity === "hour") return `${key}:00 – ${key}:59`;
  const date = parseDay(key);
  if (granularity === "month") return `${MONTHS[date.getMonth()]} ${date.getFullYear()}`;
  if (granularity === "week") return `седмица от ${date.getDate()}.${String(date.getMonth() + 1).padStart(2, "0")}`;
  return `${WEEKDAYS[date.getDay()]}, ${date.getDate()}.${String(date.getMonth() + 1).padStart(2, "0")}`;
};

const pct = (value) => (value == null ? "–" : `${Math.round(value * 100)}%`);
const share = (part, total) => (total ? part / total : null);
const duration = (seconds) => {
  if (seconds == null) return "–";
  const s = Math.round(seconds);
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, "0")} мин`;
};
const hours = (h) => (h == null ? "–" : h < 24 ? `${h.toFixed(1).replace(".", ",")} ч` : `${(h / 24).toFixed(1).replace(".", ",")} дни`);

// --- KPI tile ---------------------------------------------------------------------------

const Kpi = ({ label, value, delta, better, note }) => {
  const tone = delta == null || delta === 0 ? "text-slate-500" : better ? "text-green-700" : "text-red-700";
  return (
    <div className="flex flex-col gap-0.5 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
      <span className="text-[11px] font-bold uppercase tracking-wide text-slate-500">{label}</span>
      <span className="text-2xl font-extrabold text-slate-900">{value}</span>
      <span className={`text-xs font-bold ${tone}`}>
        {delta == null ? "няма данни за сравнение" : delta === 0 ? "без промяна" : `${delta > 0 ? "▲" : "▼"} ${Math.abs(delta)}`}
        {note && <span className="font-medium text-slate-500"> {note}</span>}
      </span>
    </div>
  );
};

// --- Charts (plain SVG, hover shows exact values) -----------------------------------------

const W = 640;
const H = 230;
const PAD = { left: 40, right: 12, top: 16, bottom: 28 };
const innerW = W - PAD.left - PAD.right;
const innerH = H - PAD.top - PAD.bottom;

const niceMax = (value) => {
  if (value <= 4) return 4;
  const step = Math.pow(10, Math.floor(Math.log10(value)));
  return Math.ceil(value / step) * step;
};

const Axes = ({ max, format = (v) => v, labels, every }) => (
  <g>
    {[0, 0.25, 0.5, 0.75, 1].map((t) => {
      const y = PAD.top + innerH - innerH * t;
      return (
        <g key={t}>
          <line x1={PAD.left} x2={W - PAD.right} y1={y} y2={y} stroke={C.grid} />
          <text x={PAD.left - 6} y={y + 4} textAnchor="end" fontSize="11" fill={C.axis}>
            {format(Math.round(max * t * 100) / 100)}
          </text>
        </g>
      );
    })}
    {labels.map((label, i) =>
      i % every === 0 ? (
        <text key={i} x={PAD.left + (i + 0.5) * (innerW / labels.length)} y={H - 8} textAnchor="middle" fontSize="11" fill={C.axis}>
          {label}
        </text>
      ) : null
    )}
  </g>
);

const Tooltip = ({ x, lines }) => (
  <div
    className="pointer-events-none absolute top-1 z-10 -translate-x-1/2 whitespace-nowrap rounded-lg bg-slate-900 px-3 py-2 text-xs text-white shadow-lg"
    style={{ left: `${(x / W) * 100}%` }}
  >
    {lines.map((line, i) => (
      <div key={i} className={i === 0 ? "font-bold" : ""}>
        {line}
      </div>
    ))}
  </div>
);

const roundedBar = (x, y, w, h) => {
  if (h <= 0) return "";
  const r = Math.min(4, w / 2, h);
  return `M${x},${y + h} L${x},${y + r} Q${x},${y} ${x + r},${y} L${x + w - r},${y} Q${x + w},${y} ${x + w},${y + r} L${x + w},${y + h} Z`;
};

/** Hover handling shared by all time charts: the bucket under the pointer. */
const useHover = (count) => {
  const [hover, setHover] = useState(null);
  const onMove = (event) => {
    const rect = event.currentTarget.getBoundingClientRect();
    const x = ((event.clientX - rect.left) / rect.width) * W - PAD.left;
    const i = Math.floor((x / innerW) * count);
    setHover(i >= 0 && i < count ? i : null);
  };
  return { hover, onMove, onLeave: () => setHover(null) };
};

const LineChart = ({ values, labels, titles, every, label }) => {
  const { hover, onMove, onLeave } = useHover(values.length);
  const slot = innerW / values.length;
  const point = (v, i) => [PAD.left + (i + 0.5) * slot, PAD.top + innerH - innerH * v];
  const segments = [];
  let current = [];
  values.forEach((v, i) => {
    if (v == null) {
      if (current.length) segments.push(current);
      current = [];
    } else current.push(point(v, i));
  });
  if (current.length) segments.push(current);
  return (
    <div className="relative">
      <svg viewBox={`0 0 ${W} ${H}`} width="100%" role="img" aria-label={label} onMouseMove={onMove} onMouseLeave={onLeave} style={{ display: "block" }}>
        <Axes max={1} format={(v) => `${Math.round(v * 100)}%`} labels={labels} every={every} />
        {segments.map((seg, s) => (
          <g key={s}>
            {seg.length > 1 && (
              <path
                d={`M${seg.map((p) => p.join(",")).join(" L")} L${seg[seg.length - 1][0]},${PAD.top + innerH} L${seg[0][0]},${PAD.top + innerH} Z`}
                fill={C.blue}
                opacity="0.1"
              />
            )}
            <path d={`M${seg.map((p) => p.join(",")).join(" L")}`} fill="none" stroke={C.blue} strokeWidth="2" strokeLinejoin="round" />
            {seg.length === 1 && <circle cx={seg[0][0]} cy={seg[0][1]} r="4" fill={C.blue} />}
          </g>
        ))}
        {hover != null && (
          <g>
            <line x1={PAD.left + (hover + 0.5) * slot} x2={PAD.left + (hover + 0.5) * slot} y1={PAD.top} y2={PAD.top + innerH} stroke="#94a3b8" strokeDasharray="3 3" />
            {values[hover] != null && <circle cx={point(values[hover], hover)[0]} cy={point(values[hover], hover)[1]} r="5" fill={C.blue} stroke="#ffffff" strokeWidth="2" />}
          </g>
        )}
      </svg>
      {hover != null && <Tooltip x={PAD.left + (hover + 0.5) * slot} lines={[titles[hover], values[hover] == null ? "няма данни" : `${pct(values[hover])} в общежитието`]} />}
    </div>
  );
};

/** Two series per bucket, either stacked (inspections) or side by side (оборки). */
const BarChart = ({ a, b, labels, titles, every, stacked, colors, names, label }) => {
  const { hover, onMove, onLeave } = useHover(a.length);
  const max = niceMax(Math.max(1, ...a.map((v, i) => (stacked ? v + b[i] : Math.max(v, b[i])))));
  const slot = innerW / a.length;
  const y = (v) => (innerH * v) / max;
  return (
    <div className="relative">
      <svg viewBox={`0 0 ${W} ${H}`} width="100%" role="img" aria-label={label} onMouseMove={onMove} onMouseLeave={onLeave} style={{ display: "block" }}>
        <Axes max={max} labels={labels} every={every} />
        {a.map((va, i) => {
          const base = PAD.top + innerH;
          if (stacked) {
            const bw = Math.max(2, slot * 0.6);
            const x = PAD.left + i * slot + (slot - bw) / 2;
            const ha = y(va);
            const hb = y(b[i]);
            return (
              <g key={i} opacity={hover == null || hover === i ? 1 : 0.5}>
                {ha > 0 && <rect x={x} y={base - ha} width={bw} height={ha} fill={colors[0]} />}
                {hb > 0 && <path d={roundedBar(x, base - ha - hb - (ha > 0 ? 2 : 0), bw, hb)} fill={colors[1]} />}
              </g>
            );
          }
          const bw = Math.max(2, slot * 0.32);
          const xa = PAD.left + i * slot + slot / 2 - bw - 1;
          return (
            <g key={i} opacity={hover == null || hover === i ? 1 : 0.5}>
              <path d={roundedBar(xa, base - y(va), bw, y(va))} fill={colors[0]} />
              <path d={roundedBar(xa + bw + 2, base - y(b[i]), bw, y(b[i]))} fill={colors[1]} />
            </g>
          );
        })}
      </svg>
      {hover != null && (
        <Tooltip x={PAD.left + (hover + 0.5) * slot} lines={[titles[hover], `${names[0]}: ${a[hover]}`, `${names[1]}: ${b[hover]}`]} />
      )}
    </div>
  );
};

const SingleBars = ({ values, labels, titles, every, label, unit }) => {
  const { hover, onMove, onLeave } = useHover(values.length);
  const max = niceMax(Math.max(1, ...values));
  const slot = innerW / values.length;
  const peak = values.indexOf(Math.max(...values));
  return (
    <div className="relative">
      <svg viewBox={`0 0 ${W} ${H}`} width="100%" role="img" aria-label={label} onMouseMove={onMove} onMouseLeave={onLeave} style={{ display: "block" }}>
        <Axes max={max} labels={labels} every={every} />
        {values.map((v, i) => {
          const bw = slot * 0.62;
          const h = (innerH * v) / max;
          return <path key={i} d={roundedBar(PAD.left + i * slot + (slot - bw) / 2, PAD.top + innerH - h, bw, h)} fill={C.blue} opacity={hover == null || hover === i ? 1 : 0.5} />;
        })}
        {values[peak] > 0 && (
          <text x={PAD.left + (peak + 0.5) * slot} y={PAD.top + innerH - (innerH * values[peak]) / max - 6} textAnchor="middle" fontSize="11" fontWeight="700" fill="#0f172a">
            пик {labels[peak]}
          </text>
        )}
      </svg>
      {hover != null && <Tooltip x={PAD.left + (hover + 0.5) * slot} lines={[titles[hover], `${values[hover]} ${unit}`]} />}
    </div>
  );
};

const Legend = ({ items }) => (
  <div className="flex flex-wrap gap-4 text-xs text-slate-600">
    {items.map(([color, label]) => (
      <span key={label} className="flex items-center gap-1.5">
        <span className="h-3 w-3 rounded" style={{ background: color }} />
        {label}
      </span>
    ))}
  </div>
);

const Card = ({ title, sub, legend, children, className = "" }) => (
  <section className={`flex flex-col gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm sm:p-5 ${className}`}>
    <div className="flex flex-wrap items-start justify-between gap-2">
      <div>
        <h2 className="text-base font-extrabold text-slate-900">{title}</h2>
        {sub && <p className="text-xs text-slate-500">{sub}</p>}
      </div>
      {legend}
    </div>
    {children}
  </section>
);

const Empty = ({ children = "Няма данни за този период." }) => <p className="py-8 text-center text-sm text-slate-400">{children}</p>;

// --- Page -----------------------------------------------------------------------------------

const Stats = () => {
  const navigate = useNavigate();
  const [user, setUser] = useState(null);
  const [period, setPeriod] = useState("week");
  const [dorm, setDorm] = useState("");
  const [data, setData] = useState(null);
  const [table, setTable] = useState(false);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    if (!token()) {
      navigate("/login");
      return;
    }
    try {
      const currentUser = user || (await getCurrentUser(token()));
      if (!currentUser || !["admin", "counselor"].includes(currentUser.role)) {
        navigate("/");
        return;
      }
      if (!user) setUser(currentUser);
      setData(await getStats(token(), period, dorm));
      setError("");
    } catch (err) {
      if (err?.status === 401) navigate("/login");
      else setError(errorText(err, "Грешка при зареждане на статистиката."));
    }
  }, [navigate, user, period, dorm]);

  useEffect(() => {
    load();
  }, [load]);

  const canPickDorm = user?.role === "admin" || (user?.role === "counselor" && !user?.dormitory);

  if (!data) {
    return <div className="min-h-screen bg-slate-50 px-4 py-12 text-center text-slate-400">{error || "Зареждане..."}</div>;
  }

  const t = data.totals;
  const p = data.previous;
  const labels = data.buckets.map((key) => bucketLabel(key, data.granularity, data.period));
  const titles = data.buckets.map((key) => bucketTitle(key, data.granularity));
  const every = data.granularity === "hour" ? 3 : labels.length > 16 ? Math.ceil(labels.length / 8) : 1;
  const cleanNow = share(t.inspections_passed, t.inspections_passed + t.inspections_failed);
  const cleanBefore = share(p.inspections_passed, p.inspections_passed + p.inspections_failed);
  const points = (a, b) => (a == null || b == null ? null : Math.round((a - b) * 100));
  const hoursFrom = 6;
  const kitchenHours = data.kitchen_by_hour.slice(hoursFrom);
  const kitchenLabels = kitchenHours.map((_, i) => `${String(i + hoursFrom).padStart(2, "0")}:00`);
  const repairMax = Math.max(1, ...data.repairs_by_category.map((r) => r.count));
  const anyInspections = data.inspections_passed.some(Boolean) || data.inspections_failed.some(Boolean);
  const anyCleanups = data.cleanups_given.some(Boolean) || data.cleanups_done.some(Boolean);

  return (
    <div className="min-h-screen bg-slate-50">
      <div className="mx-auto max-w-7xl space-y-5 px-4 py-6 sm:py-8">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div>
            <h1 className="flex items-center gap-2 text-xl font-bold text-gray-900">
              <FaChartBar className="text-[#791c1c]" /> Статистика
            </h1>
            <p className="text-sm text-gray-500">
              {data.from === data.to ? data.from.split("-").reverse().join(".") : `${data.from.split("-").reverse().join(".")} – ${data.to.split("-").reverse().join(".")}`}
              {" · "}сравнено с {PREVIOUS[data.period]}
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            {canPickDorm && (
              <div className="flex rounded-xl border border-slate-200 bg-white p-1" role="group" aria-label="Общежитие">
                {[
                  ["", "Двете"],
                  ["1", "Общ. 1"],
                  ["2", "Общ. 2"],
                ].map(([value, label]) => (
                  <button
                    key={label}
                    type="button"
                    aria-pressed={dorm === value}
                    onClick={() => setDorm(value)}
                    className={`min-h-[36px] rounded-lg px-3 text-sm font-semibold ${dorm === value ? "bg-slate-800 text-white" : "text-slate-600 hover:bg-slate-50"}`}
                  >
                    {label}
                  </button>
                ))}
              </div>
            )}
            <div className="flex rounded-xl border border-slate-200 bg-white p-1" role="group" aria-label="Период">
              {PERIODS.map((option) => (
                <button
                  key={option.value}
                  type="button"
                  aria-pressed={period === option.value}
                  onClick={() => setPeriod(option.value)}
                  className={`min-h-[36px] rounded-lg px-3 text-sm font-semibold ${period === option.value ? "bg-[#791c1c] text-white" : "text-slate-600 hover:bg-slate-50"}`}
                >
                  {option.label}
                </button>
              ))}
            </div>
            <button type="button" onClick={() => window.print()} className="min-h-[44px] rounded-xl border border-slate-200 bg-white px-4 text-sm font-semibold text-slate-700 hover:bg-slate-50">
              Принтирай / PDF
            </button>
          </div>
        </div>

        {error && <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>}

        <div className="grid grid-cols-2 gap-3 md:grid-cols-3 xl:grid-cols-6">
          <Kpi label="Средно присъствие" value={pct(t.presence)} delta={points(t.presence, p.presence)} better={t.presence >= p.presence} note={points(t.presence, p.presence) != null ? "пр. пункта" : null} />
          <Kpi label="Изрядни проверки" value={pct(cleanNow)} delta={points(cleanNow, cleanBefore)} better={cleanNow >= cleanBefore} note={points(cleanNow, cleanBefore) != null ? "пр. пункта" : null} />
          <Kpi label="Дадени оборки" value={t.cleanups_given} delta={t.cleanups_given - p.cleanups_given} better={t.cleanups_given <= p.cleanups_given} note={`· ${t.cleanups_done} изпълнени`} />
          <Kpi label="Поправени ремонти" value={t.repairs_fixed} delta={t.repairs_fixed - p.repairs_fixed} better={t.repairs_fixed >= p.repairs_fixed} note={`· ср. ${hours(t.repair_fix_hours)}`} />
          <Kpi label="SOS сигнали" value={t.sos_alerts} delta={t.sos_alerts - p.sos_alerts} better={t.sos_alerts <= p.sos_alerts} note={`· отговор ${duration(t.sos_response_seconds)}`} />
          <Kpi label="Външни лица" value={t.guests} delta={t.guests - p.guests} better note={`· кухня: ${t.kitchen_requests} заявки`} />
        </div>

        <div className="flex justify-end">
          <button type="button" onClick={() => setTable((v) => !v)} className="text-sm font-semibold text-[#791c1c] hover:underline">
            {table ? "Покажи графики" : "Покажи като таблица"}
          </button>
        </div>

        {table ? (
          <Card title="Данни по периоди">
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead className="text-left text-xs text-slate-500">
                  <tr>
                    <th className="px-2 py-2">Период</th>
                    <th className="px-2 py-2">Присъствие</th>
                    <th className="px-2 py-2">Изрядни проверки</th>
                    <th className="px-2 py-2">Неизрядни</th>
                    <th className="px-2 py-2">Дадени оборки</th>
                    <th className="px-2 py-2">Изпълнени оборки</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.buckets.map((key, i) => (
                    <tr key={key}>
                      <td className="px-2 py-1.5 font-semibold">{titles[i]}</td>
                      <td className="px-2 py-1.5">{pct(data.presence[i])}</td>
                      <td className="px-2 py-1.5">{data.inspections_passed[i]}</td>
                      <td className="px-2 py-1.5">{data.inspections_failed[i]}</td>
                      <td className="px-2 py-1.5">{data.cleanups_given[i]}</td>
                      <td className="px-2 py-1.5">{data.cleanups_done[i]}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </Card>
        ) : (
          <>
            <div className="grid gap-5 lg:grid-cols-[1.6fr,1fr]">
              <Card title="Присъствие" sub={data.granularity === "hour" ? "% от учениците в общежитието през деня" : "% от учениците в общежитието вечер (21:00)"}>
                {data.presence.some((v) => v != null) ? (
                  <LineChart values={data.presence} labels={labels} titles={titles} every={every} label="Присъствие в общежитието" />
                ) : (
                  <Empty />
                )}
              </Card>
              <Card title="Чистота на стаите" sub="по проверките за периода">
                <div className="grid grid-cols-2 gap-4">
                  <div>
                    <div className="text-xs font-bold text-green-700">Най-чисти</div>
                    {data.cleanest.length === 0 ? (
                      <p className="mt-2 text-sm text-slate-400">Няма проверки.</p>
                    ) : (
                      <ol className="mt-1">
                        {data.cleanest.map((a, i) => (
                          <li key={`${a.dormitory}-${a.unit}`} className="flex gap-2 border-t border-slate-100 py-1.5 text-sm first:border-t-0">
                            <span className="w-4 text-slate-400">{i + 1}</span>
                            <b>{a.unit}</b>
                            <span className="text-slate-500">
                              {a.passed}/{a.passed + a.failed} изрядни
                            </span>
                          </li>
                        ))}
                      </ol>
                    )}
                  </div>
                  <div>
                    <div className="text-xs font-bold text-red-700">Най-много забележки</div>
                    {data.most_failed.length === 0 ? (
                      <p className="mt-2 text-sm text-slate-400">Няма неизрядни.</p>
                    ) : (
                      <ol className="mt-1">
                        {data.most_failed.map((a, i) => (
                          <li key={`${a.dormitory}-${a.unit}`} className="flex gap-2 border-t border-slate-100 py-1.5 text-sm first:border-t-0">
                            <span className="w-4 text-slate-400">{i + 1}</span>
                            <b>{a.unit}</b>
                            <span className="text-slate-500">{a.failed} неизрядни</span>
                          </li>
                        ))}
                      </ol>
                    )}
                  </div>
                </div>
              </Card>
            </div>

            <div className="grid gap-5 lg:grid-cols-2">
              <Card title="Проверка на стаите" sub="брой проверки (апартамент × ден)" legend={<Legend items={[[C.blue, "изрядни"], [C.orange, "неизрядни"]]} />}>
                {anyInspections ? (
                  <BarChart stacked a={data.inspections_passed} b={data.inspections_failed} labels={labels} titles={titles} every={every} colors={[C.blue, C.orange]} names={["изрядни", "неизрядни"]} label="Проверки на стаите по периоди" />
                ) : (
                  <Empty />
                )}
              </Card>
              <Card title="Оборки" sub="дадени срещу изпълнени" legend={<Legend items={[[C.orange, "дадени"], [C.aqua, "изпълнени"]]} />}>
                {anyCleanups ? (
                  <BarChart a={data.cleanups_given} b={data.cleanups_done} labels={labels} titles={titles} every={every} colors={[C.orange, C.aqua]} names={["дадени", "изпълнени"]} label="Оборки по периоди" />
                ) : (
                  <Empty />
                )}
              </Card>
            </div>

            <div className="grid gap-5 lg:grid-cols-3">
              <Card title="Ремонти по вид" sub="заявки за периода">
                {data.repairs_by_category.length === 0 ? (
                  <Empty />
                ) : (
                  <ul className="space-y-2">
                    {data.repairs_by_category.map((r) => (
                      <li key={r.key} className="grid grid-cols-[110px,1fr,24px] items-center gap-2 text-sm">
                        <span className="truncate text-slate-600">{REPAIR_LABEL[r.key] || r.key}</span>
                        <span className="h-3.5 rounded-r" style={{ width: `${(r.count / repairMax) * 100}%`, background: C.blue }} title={`${REPAIR_LABEL[r.key] || r.key}: ${r.count}`} />
                        <b className="text-slate-900">{r.count}</b>
                      </li>
                    ))}
                  </ul>
                )}
              </Card>
              <Card title="Кухня по час" sub="заявки за уреди през периода">
                {kitchenHours.some(Boolean) ? (
                  <SingleBars values={kitchenHours} labels={kitchenLabels} titles={kitchenLabels} every={3} unit="заявки" label="Заявки за кухнята по час" />
                ) : (
                  <Empty />
                )}
              </Card>
              <Card title="Евакуации" sub="последните приключени">
                {data.evacuations.length === 0 ? (
                  <Empty>Още няма проведени евакуации.</Empty>
                ) : (
                  <ul className="space-y-2 text-sm">
                    {data.evacuations.map((e) => (
                      <li key={e.started_at} className="flex justify-between gap-2 border-t border-slate-100 pt-2 first:border-t-0 first:pt-0">
                        <span>
                          {formatDateTimeBg(e.started_at, { month: "short" })} · {e.drill ? "учебна" : "истинска"}
                        </span>
                        <b>
                          {duration(e.seconds)} · {e.out}/{e.total}
                        </b>
                      </li>
                    ))}
                    {data.evacuations.length > 1 && (
                      <li className={`text-xs font-bold ${data.evacuations[0].seconds <= data.evacuations[1].seconds ? "text-green-700" : "text-red-700"}`}>
                        {data.evacuations[0].seconds <= data.evacuations[1].seconds ? "▼" : "▲"} {duration(Math.abs(data.evacuations[0].seconds - data.evacuations[1].seconds))}{" "}
                        {data.evacuations[0].seconds <= data.evacuations[1].seconds ? "по-бързо" : "по-бавно"} от предишната
                      </li>
                    )}
                  </ul>
                )}
              </Card>
            </div>
          </>
        )}
      </div>
    </div>
  );
};

export default Stats;
