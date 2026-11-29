import React, { useState } from "react";
import { Link } from "react-router-dom";

// Mini map of Общежитие 1 for Начало, in two looks the user can switch between:
//  - "plan": each floor is a light outline with a corridor, every apartment is a coloured dot;
//  - "building": the building from the side, windows light up where someone is in.
// Only what needs attention stands out: SOS / missing in an evacuation blinks red,
// a pending sign-out is amber, and the kitchen shows how many devices are taken.

const STYLE_KEY = "uktc:minimap-style";

const pad = (n) => String(n).padStart(2, "0");
const LEFT = { 1: "Лафка", 2: "Фитнес", 3: "Аеробика", 4: "Тенис" };

// Apartments of a floor in plan order: top row (05..21) and bottom row (02..16).
const floorSlots = (floor) => {
  const slots = [];
  for (let i = 0; i < 10; i += 1) {
    if (i === 0) slots.push({ i, row: "top", kind: "room", label: { 1: "Възп.", 2: "Кухня", 3: "Склад", 4: "Склад" }[floor] });
    else if (i === 1 && floor === 1) slots.push({ i, row: "top", kind: "room", label: "Вход" });
    else slots.push({ i, row: "top", kind: "apt", unit: `${floor}${pad(3 + 2 * i)}` });

    if (i === 9 || (i === 1 && floor !== 1)) continue;
    if (floor === 1 && (i === 0 || i === 1)) slots.push({ i, row: "bottom", kind: "room", label: "Възп." });
    else slots.push({ i, row: "bottom", kind: "apt", unit: `${floor}${pad(2 + 2 * i)}` });
  }
  return slots;
};

// Apartments of a floor in number order, as windows along the façade.
const floorUnits = (floor) => {
  const numbers = floor === 1 ? [4, 6, 8, 10, 12, 14, 16, 7, 9, 11, 13, 15, 17, 19, 21] : [2, 4, 6, 8, 10, 12, 14, 16, 5, 7, 9, 11, 13, 15, 17, 19, 21];
  return numbers.sort((a, b) => a - b).map((n) => `${floor}${pad(n)}`);
};

const statusOf = (apartment, evacuation) => {
  if (!apartment || apartment.residents.length === 0) return { key: "empty", title: "празен" };
  if (apartment.sos.length) return { key: "alert", title: "активен SOS" };
  if (evacuation) {
    const ids = new Set(apartment.residents.map((r) => r.id));
    const marks = evacuation.students.filter((s) => ids.has(s.student_id));
    const missing = marks.filter((s) => !s.out).length;
    if (missing) return { key: "alert", title: `липсват ${missing} при евакуацията` };
    return marks.length ? { key: "in", title: "всички навън" } : { key: "away", title: "никой не е вътре" };
  }
  if (apartment.residents.some((r) => r.presence === "pending")) return { key: "pending", title: "чака отписване" };
  const inside = apartment.residents.filter((r) => r.presence !== "away").length;
  return inside ? { key: "in", title: `${inside} в общежитието` } : { key: "away", title: "всички са отписани" };
};

const DOT = { in: "#22c55e", pending: "#f59e0b", away: "#cbd5e1", empty: "#ffffff", alert: "#ef4444" };

const KitchenChip = ({ cx, cy, busy }) => (
  <g>
    <title>{busy ? `Кухня и пералня: ${busy} заети уреда` : "Кухнята е свободна"}</title>
    <rect x={cx - 36} y={cy - 13} width="72" height="26" rx="13" fill={busy ? "#fef3c7" : "#f8fafc"} stroke={busy ? "#f59e0b" : "#cbd5e1"} strokeWidth="1.5" />
    <text x={cx} y={cy + 4} textAnchor="middle" fontSize="11" fontWeight="800" fill={busy ? "#92400e" : "#94a3b8"}>
      {busy ? `Кухня · ${busy}` : "Кухня"}
    </text>
  </g>
);

// --- Variant B: simplified plan with dots ------------------------------------------

const PlanView = ({ status, kitchenBusy }) => {
  const W = 1100;
  const FH = 86;
  const GAP = 14;
  const x0 = 48;
  const w = W - x0 - 10;
  const colw = (w - 170) / 10;
  return (
    <svg viewBox={`0 0 ${W} ${4 * (FH + GAP)}`} width="100%" role="img" aria-label="Опростен план на Общежитие 1" style={{ display: "block" }}>
      {[4, 3, 2, 1].map((floor, idx) => {
        const y = idx * (FH + GAP);
        return (
          <g key={floor}>
            <text x="14" y={y + FH / 2 + 6} fontSize="18" fontWeight="800" fill="#0f172a">
              {floor}
            </text>
            <rect x={x0} y={y} width={w} height={FH} rx="14" fill="#f8fafc" stroke="#cbd5e1" strokeWidth="2" />
            <line x1={x0 + 150} y1={y + FH / 2} x2={x0 + w - 20} y2={y + FH / 2} stroke="#e2e8f0" strokeWidth="10" strokeLinecap="round" />
            <text x={x0 + 70} y={y + FH / 2 + 5} textAnchor="middle" fontSize="12" fontWeight="600" fill="#94a3b8">
              {LEFT[floor]}
            </text>
            {floorSlots(floor).map((slot) => {
              const cx = x0 + 160 + slot.i * colw + colw / 2;
              const cy = slot.row === "top" ? y + 20 : y + FH - 20;
              if (slot.kind === "room") {
                if (slot.label === "Кухня") return <KitchenChip key={`${floor}-k`} cx={cx} cy={cy} busy={kitchenBusy} />;
                return (
                  <text key={`${floor}-${slot.row}-${slot.i}`} x={cx} y={cy + 4} textAnchor="middle" fontSize="11" fontWeight={slot.label === "Вход" ? 700 : 400} fill={slot.label === "Вход" ? "#047857" : "#94a3b8"}>
                    {slot.label}
                  </text>
                );
              }
              const st = status(slot.unit);
              return (
                <g key={slot.unit} className={st.key === "alert" ? "animate-pulse" : ""}>
                  <title>{`${slot.unit} — ${st.title}`}</title>
                  <circle cx={cx} cy={cy} r="11" fill={DOT[st.key]} stroke={st.key === "away" || st.key === "empty" ? "#cbd5e1" : "none"} strokeWidth="1.5" />
                  <text x={cx + 16} y={cy + 4} fontSize="10" fill="#64748b">
                    {slot.unit.slice(1)}
                  </text>
                </g>
              );
            })}
          </g>
        );
      })}
    </svg>
  );
};

// --- Variant A: the building with lit windows ---------------------------------------

const WINDOW = {
  in: { fill: "#fde68a", stroke: "#f59e0b", width: 0 },
  pending: { fill: "#fde68a", stroke: "#f59e0b", width: 2, dash: "4 3" },
  away: { fill: "#3f1212", stroke: "#3f1212", width: 0 },
  empty: { fill: "#5b1a1a", stroke: "#5b1a1a", width: 0 },
  alert: { fill: "#ef4444", stroke: "#ffffff", width: 2 },
};

const BuildingView = ({ status, kitchenBusy }) => {
  const W = 1100;
  const FH = 78;
  const TOP = 60;
  const bx = 40;
  const bw = W - 80;
  const start = bx + 56;
  const step = (bw - 56 - 120) / 17;
  return (
    <svg viewBox={`0 0 ${W} ${TOP + 4 * FH + 20}`} width="100%" role="img" aria-label="Общежитие 1 като сграда със светещи прозорци" style={{ display: "block" }}>
      <rect x="0" y={TOP + 4 * FH} width={W} height="16" fill="#e2e8f0" />
      <rect x={bx} y={TOP} width={bw} height={4 * FH} rx="6" fill="#7f1d1d" />
      <rect x={bx - 10} y={TOP - 14} width={bw + 20} height="16" rx="4" fill="#5f1616" />
      <text x={W / 2} y={TOP - 24} textAnchor="middle" fontSize="15" fontWeight="800" fill="#334155" letterSpacing="2">
        ОБЩЕЖИТИЕ 1
      </text>
      {[4, 3, 2, 1].map((floor, idx) => {
        const y = TOP + idx * FH;
        const offset = floor === 1 ? step * 2 : 0;
        return (
          <g key={floor}>
            {idx > 0 && <line x1={bx} y1={y} x2={bx + bw} y2={y} stroke="#5f1616" strokeWidth="3" />}
            <text x={bx + 22} y={y + FH / 2 + 6} textAnchor="middle" fontSize="16" fontWeight="800" fill="#fecaca">
              {floor}
            </text>
            {floorUnits(floor).map((unit, i) => {
              const st = status(unit);
              const look = WINDOW[st.key];
              const x = start + offset + i * step + 4;
              const ww = step - 8;
              const wy = y + 16;
              const wh = FH - 32;
              const lit = st.key === "in" || st.key === "pending";
              return (
                <g key={unit} className={st.key === "alert" ? "animate-pulse" : ""}>
                  <title>{`${unit} — ${st.title}`}</title>
                  <rect x={x} y={wy} width={ww} height={wh} rx="4" fill={look.fill} stroke={look.stroke} strokeWidth={look.width} strokeDasharray={look.dash} />
                  <line x1={x + ww / 2} y1={wy} x2={x + ww / 2} y2={wy + wh} stroke={lit ? "#7f1d1d" : "#2a0a0a"} strokeWidth="1.5" opacity="0.5" />
                  <text x={x + ww / 2} y={wy + wh + 12} textAnchor="middle" fontSize="9" fontWeight="600" fill="#fecaca">
                    {unit.slice(1)}
                  </text>
                </g>
              );
            })}
            {floor === 2 && (
              <g>
                <title>{kitchenBusy ? `Кухня и пералня: ${kitchenBusy} заети уреда` : "Кухнята е свободна"}</title>
                <rect x={bx + bw - 112} y={y + 14} width="100" height={FH - 28} rx="8" fill={kitchenBusy ? "#fef3c7" : "#fde68a33"} stroke={kitchenBusy ? "#f59e0b" : "#fecaca"} strokeWidth="2" />
                <text x={bx + bw - 62} y={y + FH / 2 - 2} textAnchor="middle" fontSize="12" fontWeight="800" fill={kitchenBusy ? "#92400e" : "#fecaca"}>
                  Кухня
                </text>
                <text x={bx + bw - 62} y={y + FH / 2 + 14} textAnchor="middle" fontSize="11" fontWeight="700" fill={kitchenBusy ? "#b45309" : "#fecaca"}>
                  {kitchenBusy ? `${kitchenBusy} заети` : "свободна"}
                </text>
              </g>
            )}
            {floor === 1 && (
              <g>
                <rect x={start + 8} y={y + 14} width={step * 2 - 16} height={FH - 14} rx="6" fill="#1f2937" />
                <text x={start + step} y={y + FH / 2 + 6} textAnchor="middle" fontSize="11" fontWeight="700" fill="#e5e7eb">
                  Вход
                </text>
              </g>
            )}
          </g>
        );
      })}
    </svg>
  );
};

const readStyle = () => {
  try {
    return localStorage.getItem(STYLE_KEY) === "building" ? "building" : "plan";
  } catch {
    return "plan";
  }
};

export const useMiniMapStyle = () => {
  const [style, setStyle] = useState(readStyle);
  const change = (next) => {
    setStyle(next);
    try {
      localStorage.setItem(STYLE_KEY, next);
    } catch {
      // only a convenience: the choice is just not remembered
    }
  };
  return [style, change];
};

export const MiniMapStyleSwitch = ({ style, onChange }) => (
  <div className="inline-flex rounded-lg border border-slate-200 bg-slate-50 p-0.5" role="group" aria-label="Изглед на мини картата">
    {[
      ["plan", "План"],
      ["building", "Сграда"],
    ].map(([value, label]) => (
      <button
        key={value}
        type="button"
        aria-pressed={style === value}
        onClick={() => onChange(value)}
        className={`min-h-[32px] rounded-md px-3 text-xs font-semibold ${
          style === value ? "bg-white text-slate-900 shadow-sm" : "text-slate-500 hover:text-slate-800"
        }`}
      >
        {label}
      </button>
    ))}
  </div>
);

const MiniMap = ({ style = "plan", apartments, evacuation, kitchenBusy }) => {
  const byUnit = Object.fromEntries((apartments || []).map((a) => [a.unit, a]));
  const status = (unit) => statusOf(byUnit[unit], evacuation);
  return (
    <Link to="/map" aria-label="Отвори картата на общежитието" className="block rounded-xl focus:outline-none focus:ring-2 focus:ring-[#791c1c]">
      {style === "building" ? (
        <BuildingView status={status} kitchenBusy={kitchenBusy} />
      ) : (
        <PlanView status={status} kitchenBusy={kitchenBusy} />
      )}
    </Link>
  );
};

export const MiniMapLegend = ({ style = "plan", evacuation }) => {
  const swatch = (bg, border) => <span className="h-3 w-3 rounded-full" style={{ background: bg, border: `1.5px solid ${border}` }} />;
  const building = style === "building";
  return (
    <div className="flex flex-wrap gap-x-4 gap-y-1 text-xs text-slate-600">
      <span className="flex items-center gap-1.5">
        {building ? swatch("#fde68a", "#f59e0b") : swatch("#22c55e", "#22c55e")}
        {evacuation ? "всички навън" : building ? "свети = има някой" : "в общежитието"}
      </span>
      {!evacuation && (
        <span className="flex items-center gap-1.5">
          {building ? swatch("#fde68a", "#b45309") : swatch("#f59e0b", "#f59e0b")}
          чака отписване{building ? " (пунктир)" : ""}
        </span>
      )}
      <span className="flex items-center gap-1.5">
        {building ? swatch("#3f1212", "#3f1212") : swatch("#cbd5e1", "#cbd5e1")}
        {evacuation ? "никой не е вътре" : building ? "тъмно = отписани" : "отписани"}
      </span>
      <span className="flex items-center gap-1.5">
        {swatch("#ef4444", "#ef4444")}
        {evacuation ? "липсва някой (мига)" : "SOS (мига)"}
      </span>
    </div>
  );
};

export default MiniMap;
