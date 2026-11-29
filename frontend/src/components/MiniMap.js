import React from "react";
import { Link } from "react-router-dom";
import { DORM_ONE_FLOORS } from "../utils/dormLayout";

// A simple status board of Общежитие 1 for Начало: one small tile per apartment, laid out like
// the building, coloured only by what needs attention. The full plan is on /map.

const TILE = {
  ok: "bg-green-100 text-green-800 border-green-200",
  pending: "bg-amber-100 text-amber-900 border-amber-300",
  away: "bg-slate-100 text-slate-400 border-slate-200",
  empty: "bg-white text-slate-300 border-dashed border-slate-200",
  alert: "bg-red-500 text-white border-red-600 animate-pulse",
  missing: "bg-red-100 text-red-800 border-red-300",
};

const statusOf = (apartment, evacuation) => {
  if (!apartment || apartment.residents.length === 0) return { key: "empty" };
  if (apartment.sos.length) return { key: "alert", title: "Активен SOS" };
  if (evacuation) {
    const ids = new Set(apartment.residents.map((r) => r.id));
    const marks = evacuation.students.filter((s) => ids.has(s.student_id));
    const missing = marks.filter((s) => !s.out).length;
    if (missing) return { key: "alert", title: `Липсват ${missing} при евакуацията`, count: missing };
    return { key: marks.length ? "ok" : "away", title: marks.length ? "Всички навън" : "Никой не е вътре" };
  }
  const inside = apartment.residents.filter((r) => r.presence !== "away").length;
  if (apartment.residents.some((r) => r.presence === "pending")) return { key: "pending", title: "Чака отписване" };
  return inside ? { key: "ok", title: `${inside} в общежитието` } : { key: "away", title: "Всички са отписани" };
};

const MiniMap = ({ apartments, evacuation, kitchenBusy, kitchenTotal }) => {
  const byUnit = Object.fromEntries((apartments || []).map((a) => [a.unit, a]));

  const tileFor = (cell) => {
    if (cell.kind === "stairs") return <div key={cell.key} aria-hidden="true" />;
    if (cell.kind === "room") {
      if (cell.key === "kitchen") {
        const busy = kitchenBusy > 0;
        return (
          <Link
            key={cell.key}
            to="/kitchen"
            title={busy ? `Заети уреди: ${kitchenBusy} от ${kitchenTotal}` : "Кухнята е свободна"}
            className={`flex h-9 items-center justify-center rounded-md border text-[10px] font-bold leading-tight ${
              busy ? "border-amber-300 bg-amber-100 text-amber-900" : "border-slate-200 bg-slate-50 text-slate-500"
            }`}
          >
            {busy ? `Кухня ${kitchenBusy}` : "Кухня"}
          </Link>
        );
      }
      return <div key={cell.key} aria-hidden="true" />;
    }
    const status = statusOf(byUnit[cell.unit], evacuation);
    return (
      <Link
        key={cell.unit}
        to="/map"
        title={`${cell.unit}${status.title ? ` — ${status.title}` : ""}`}
        aria-label={`Апартамент ${cell.unit}${status.title ? `: ${status.title}` : ""}`}
        className={`relative flex h-9 items-center justify-center rounded-md border text-[11px] font-bold ${TILE[status.key]}`}
      >
        {cell.unit.slice(1)}
        {status.count > 0 && (
          <span className="absolute -right-1 -top-1 flex h-4 min-w-[16px] items-center justify-center rounded-full bg-white px-1 text-[10px] font-extrabold text-red-700 shadow">
            {status.count}
          </span>
        )}
      </Link>
    );
  };

  return (
    <div className="space-y-2">
      {[4, 3, 2, 1].map((floor) => {
        const cells = DORM_ONE_FLOORS[floor].filter((cell) => cell.key !== "left");
        const top = cells.filter((cell) => cell.y === 0);
        const bottom = cells.filter((cell) => cell.y !== 0);
        return (
          <div key={floor} className="flex items-stretch gap-3">
            <div className="flex w-8 flex-shrink-0 items-center justify-center rounded-md bg-slate-800 text-sm font-extrabold text-white">
              {floor}
            </div>
            <div className="grid flex-1 grid-cols-10 gap-1">
              {top.map(tileFor)}
              {bottom.map(tileFor)}
            </div>
          </div>
        );
      })}
    </div>
  );
};

export const MiniMapLegend = ({ evacuation }) => (
  <div className="flex flex-wrap gap-x-4 gap-y-1 text-xs text-slate-600">
    <span className="flex items-center gap-1.5"><span className="h-3 w-3 rounded bg-green-100 ring-1 ring-green-300" />{evacuation ? "всички навън" : "в общежитието"}</span>
    {!evacuation && <span className="flex items-center gap-1.5"><span className="h-3 w-3 rounded bg-amber-100 ring-1 ring-amber-300" />чака отписване</span>}
    <span className="flex items-center gap-1.5"><span className="h-3 w-3 rounded bg-slate-100 ring-1 ring-slate-200" />{evacuation ? "никой вътре" : "отписани"}</span>
    <span className="flex items-center gap-1.5"><span className="h-3 w-3 rounded bg-red-500" />{evacuation ? "липсва някой" : "SOS"}</span>
    <span className="flex items-center gap-1.5"><span className="h-3 w-3 rounded bg-amber-100 ring-1 ring-amber-300" />кухня: брой заети уреди</span>
  </div>
);

export default MiniMap;
