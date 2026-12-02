import React, { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { FaBlender, FaBroom, FaGavel, FaLifeRing, FaThermometerHalf, FaUserFriends } from "react-icons/fa";
import { cancelSick, getKitchen, getMyDiscipline, getMyInspection, getMySick, getMySos, getMyVisits, reportSick } from "../api/auth";
import { VISIT_STATUS, visitWhen } from "./Visitors";

const token = () => localStorage.getItem("token");
const errorText = (error, fallback) => error?.data?.message || error?.message || fallback;

const TONE = {
  green: "border-green-200 bg-green-50",
  amber: "border-amber-200 bg-amber-50",
  red: "border-red-200 bg-red-50",
  slate: "border-slate-200 bg-white",
};

const Card = ({ to, icon: Icon, title, value, sub, tone = "slate" }) => (
  <Link to={to} className={`flex flex-col gap-1 rounded-2xl border p-4 shadow-sm transition-shadow hover:shadow-md ${TONE[tone]}`}>
    <span className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wide text-slate-500">
      <Icon aria-hidden="true" /> {title}
    </span>
    <span className="text-lg font-extrabold leading-tight text-slate-900">{value}</span>
    {sub && <span className="text-xs text-slate-600">{sub}</span>}
  </Link>
);

const RESULT = {
  passed: { text: "Изряден", tone: "green" },
  failed: { text: "Неизряден", tone: "red" },
  recheck: { text: "Ще бъде проверен отново", tone: "amber" },
};
const RATING = { clean: "чисто", ok: "става", dirty: "мръсно" };

/** Top of the student's Начало: SOS and "sick today" first, then оборки, room, kitchen and guests. */
const StudentOverview = () => {
  const [discipline, setDiscipline] = useState(null);
  const [room, setRoom] = useState(null);
  const [kitchen, setKitchen] = useState(null);
  const [sick, setSick] = useState(null);
  const [visits, setVisits] = useState([]);
  const [sos, setSos] = useState([]);
  const [sickNote, setSickNote] = useState("");
  const [askingNote, setAskingNote] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  const load = useCallback(() => {
    const t = token();
    if (!t) return;
    getMyDiscipline(t).then(setDiscipline).catch(() => setDiscipline(null));
    getMyInspection(t).then(setRoom).catch(() => setRoom(null));
    getKitchen(t).then(setKitchen).catch(() => setKitchen(null));
    getMySick(t).then(setSick).catch(() => setSick(null));
    getMyVisits(t).then((d) => setVisits(Array.isArray(d) ? d : [])).catch(() => setVisits([]));
    getMySos(t).then((d) => setSos(Array.isArray(d) ? d : [])).catch(() => setSos([]));
  }, []);

  useEffect(() => {
    load();
    const timer = setInterval(load, 30000);
    return () => clearInterval(timer);
  }, [load]);

  const toggleSick = async () => {
    setBusy(true);
    setError("");
    try {
      setSick(sick?.sick ? await cancelSick(token()) : await reportSick(token(), sickNote.trim() || null));
      setSickNote("");
      setAskingNote(false);
    } catch (err) {
      setError(errorText(err, "Не успяхме да запишем. Кажи на възпитателя."));
    } finally {
      setBusy(false);
    }
  };

  // Оборки
  const left = discipline?.remaining ?? 0;
  const cleanups = discipline
    ? left > 0
      ? {
          value: `Остават ${left}`,
          sub: discipline.today ? `Днес: ${discipline.today.status === "done" ? "изпълнена ✓" : "не се яви (+1)"}` : `${discipline.done} / ${discipline.given} изпълнени`,
          tone: "red",
        }
      : { value: "Нямаш оборки", sub: null, tone: "green" }
    : { value: "–", sub: null, tone: "slate" };

  // Стаята ми
  const apartment = room?.apartment;
  const today = apartment?.today;
  const myPart = today?.parts?.find((p) => p.part === room?.my_bedroom);
  const result = today ? RESULT[today.passed ? "passed" : today.recheck ? "recheck" : "failed"] : null;
  const roomCard = !apartment
    ? { value: "Няма въведена стая", sub: null, tone: "slate" }
    : !today
      ? { value: "Още не е проверена", sub: `Апартамент ${apartment.unit}`, tone: "slate" }
      : { value: result.text, sub: myPart ? `Твоята стая: ${RATING[myPart.rating]}` : `Апартамент ${apartment.unit}`, tone: result.tone };

  // Кухня
  const free = (group) => {
    const list = (kitchen?.devices || []).filter((d) => d.group === group);
    return `${list.filter((d) => !d.used_by).length}/${list.length}`;
  };
  const myKitchen = (kitchen?.mine || []).find((r) => r.status === "pending" || (r.status === "approved" && r.in_use));
  const kitchenCard = kitchen
    ? {
        value: `Свободни: готвене ${free("cooking")} · пране ${free("laundry")}`,
        sub: myKitchen ? (myKitchen.status === "pending" ? "Твоята заявка чака одобрение" : "Имаш одобрена заявка") : "Заяви уред",
        tone: myKitchen ? "amber" : "slate",
      }
    : { value: "–", sub: null, tone: "slate" };

  // Външни лица
  const nextVisit = visits.find((v) => ["inside", "approved", "pending"].includes(v.status));
  const visitCard = nextVisit
    ? { value: nextVisit.guest_name, sub: `${visitWhen(nextVisit)} · ${VISIT_STATUS[nextVisit.status].label}`, tone: nextVisit.status === "pending" ? "amber" : "green" }
    : { value: "Няма заявени", sub: "Заяви външно лице", tone: "slate" };

  const activeSos = sos.find((alert) => alert.status !== "resolved");

  return (
    <div className="space-y-4">
      <div className="grid gap-3 sm:grid-cols-2">
        <Link
          to="/sos"
          className={`flex items-center gap-4 rounded-2xl p-4 shadow-sm transition-colors ${
            activeSos ? "bg-red-50 ring-2 ring-red-300" : "bg-red-600 text-white hover:bg-red-700"
          }`}
        >
          <span className={`flex h-12 w-12 flex-shrink-0 items-center justify-center rounded-full ${activeSos ? "bg-red-100 text-red-600" : "bg-white/20"}`}>
            <FaLifeRing size={22} aria-hidden="true" />
          </span>
          <span>
            <span className={`block text-lg font-extrabold ${activeSos ? "text-red-800" : ""}`}>
              {activeSos ? (activeSos.status === "acknowledged" ? `${activeSos.acknowledged_by_name} идва` : "SOS е изпратен") : "SOS — нужда от помощ"}
            </span>
            <span className={`text-sm ${activeSos ? "text-red-700" : "text-red-100"}`}>
              {activeSos ? "Отвори, за да видиш статуса" : "Възпитателят на дежурство ще бъде уведомен веднага"}
            </span>
          </span>
        </Link>

        <div className={`rounded-2xl border p-4 shadow-sm ${sick?.sick ? "border-amber-300 bg-amber-50" : "border-slate-200 bg-white"}`}>
          <div className="flex items-center gap-4">
            <span className={`flex h-12 w-12 flex-shrink-0 items-center justify-center rounded-full ${sick?.sick ? "bg-amber-100 text-amber-700" : "bg-slate-100 text-slate-500"}`}>
              <FaThermometerHalf size={20} aria-hidden="true" />
            </span>
            <div className="min-w-0 flex-1">
              <div className="text-lg font-extrabold text-slate-900">{sick?.sick ? "Днес си болен/а" : "Болен/а ли си днес?"}</div>
              <div className="text-sm text-slate-600">
                {sick?.sick ? "Възпитателите знаят, че оставаш в общежитието." : "Отбележи, ако оставаш в общежитието вместо да ходиш на училище."}
              </div>
            </div>
          </div>
          {askingNote && !sick?.sick && (
            <input
              aria-label="Какво те боли"
              value={sickNote}
              maxLength={200}
              onChange={(event) => setSickNote(event.target.value)}
              placeholder="Какво те боли? (по желание)"
              className="mt-3 w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-[#791c1c] focus:outline-none"
            />
          )}
          <div className="mt-3 flex gap-2">
            {sick?.sick ? (
              <button type="button" disabled={busy} onClick={toggleSick} className="min-h-[40px] rounded-lg border border-slate-300 bg-white px-3 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-60">
                Вече съм добре
              </button>
            ) : askingNote ? (
              <>
                <button type="button" disabled={busy} onClick={toggleSick} className="min-h-[40px] rounded-lg bg-amber-500 px-4 text-sm font-bold text-white hover:bg-amber-600 disabled:opacity-60">
                  Потвърди
                </button>
                <button type="button" onClick={() => setAskingNote(false)} className="min-h-[40px] rounded-lg px-3 text-sm font-semibold text-slate-500">
                  Отказ
                </button>
              </>
            ) : (
              <button type="button" onClick={() => setAskingNote(true)} className="min-h-[40px] rounded-lg border border-amber-300 bg-amber-50 px-4 text-sm font-semibold text-amber-800 hover:bg-amber-100">
                Болен/а съм днес
              </button>
            )}
          </div>
          {error && <p className="mt-2 text-sm text-red-700">{error}</p>}
        </div>
      </div>

      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <Card to="/discipline" icon={FaGavel} title="Оборки" {...cleanups} />
        <Card to="/inspections" icon={FaBroom} title="Стаята ми днес" {...roomCard} />
        <Card to="/kitchen" icon={FaBlender} title="Кухня" {...kitchenCard} />
        <Card to="/visitors" icon={FaUserFriends} title="Външни лица" {...visitCard} />
      </div>
    </div>
  );
};

export default StudentOverview;
