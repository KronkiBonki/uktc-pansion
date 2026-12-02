import React, { useCallback, useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import {
  acknowledgeSos,
  getActiveEvacuations,
  getActiveSos,
  getDisciplineBoard,
  getDormMap,
  getNoiseReports,
  getNotificationFeed,
  getRules,
  getSickToday,
  getVisits,
} from "../api/auth";
import { AnnouncementsPreview } from "./Announcements";
import MiniMap, { MiniMapLegend, MiniMapStyleSwitch, useMiniMapStyle } from "./MiniMap";
import { SOS_UPDATED_EVENT, sosCategoryLabel } from "./Sos";
import { formatDateTimeBg, formatTimeBg } from "../utils/dateTime";

const token = () => localStorage.getItem("token");
const DAY = 24 * 60 * 60 * 1000;

const TONES = {
  green: "border-green-200 bg-green-50 text-green-800",
  amber: "border-amber-200 bg-amber-50 text-amber-800",
  red: "border-red-200 bg-red-50 text-red-800",
  slate: "border-slate-200 bg-white text-slate-700",
};

const Kpi = ({ to, label, value, sub, tone = "slate" }) => (
  <Link to={to} className={`group flex flex-col gap-0.5 rounded-2xl border p-4 shadow-sm transition-shadow hover:shadow-md ${TONES[tone]}`}>
    <span className="text-[11px] font-semibold uppercase tracking-wide opacity-80">{label}</span>
    <span className="text-2xl font-extrabold text-slate-900">{value}</span>
    <span className="text-xs font-semibold">{sub}</span>
  </Link>
);

const SEVERITY_DOT = { info: "bg-blue-500", success: "bg-green-500", warning: "bg-amber-500", error: "bg-red-500" };

/**
 * Начало for admins and counselors: what is going on right now and what needs doing, with links
 * into every section. Takes the data AdminHome already loads and fetches the rest itself.
 */
const StaffOverview = ({ user, occupancy, pendingRequests, repairs, kitchen, inspections }) => {
  const [sos, setSos] = useState([]);
  const [noise, setNoise] = useState([]);
  const [discipline, setDiscipline] = useState(null);
  const [rules, setRules] = useState(null);
  const [map, setMap] = useState(null);
  const [feed, setFeed] = useState([]);
  const [evacuations, setEvacuations] = useState([]);
  const [sick, setSick] = useState([]);
  const [visits, setVisits] = useState([]);
  const [busySos, setBusySos] = useState(null);
  const [mapStyle, setMapStyle] = useMiniMapStyle();

  const load = useCallback(() => {
    const t = token();
    if (!t) return;
    getActiveSos(t).then((d) => setSos(Array.isArray(d) ? d : [])).catch(() => setSos([]));
    getNoiseReports(t).then((d) => setNoise(Array.isArray(d) ? d : [])).catch(() => setNoise([]));
    getDisciplineBoard(t).then((d) => setDiscipline(Array.isArray(d) ? d : null)).catch(() => setDiscipline(null));
    getRules(t).then(setRules).catch(() => setRules(null));
    getDormMap(t).then(setMap).catch(() => setMap(null));
    getNotificationFeed(t).then((d) => setFeed(Array.isArray(d) ? d : [])).catch(() => setFeed([]));
    getSickToday(t).then((d) => setSick(Array.isArray(d) ? d : [])).catch(() => setSick([]));
    getVisits(t).then((d) => setVisits(Array.isArray(d) ? d : [])).catch(() => setVisits([]));
    getActiveEvacuations(t).then((d) => setEvacuations(Array.isArray(d) ? d : [])).catch(() => setEvacuations([]));
  }, []);

  useEffect(() => {
    load();
    const timer = setInterval(load, 30000);
    window.addEventListener(SOS_UPDATED_EVENT, load);
    return () => {
      clearInterval(timer);
      window.removeEventListener(SOS_UPDATED_EVENT, load);
    };
  }, [load, user?.dormitory]);

  const openSos = sos.filter((alert) => alert.status === "open");
  const openNoise = noise.filter((report) => report.status === "open");
  const openRepairs = repairs.filter((r) => r.status === "new" || r.status === "in_progress");
  const newRepairs = repairs.filter((r) => r.status === "new");
  const urgentRepairs = openRepairs.filter((r) => r.urgent).length;
  const owing = (discipline || []).filter((s) => s.remaining > 0);
  const notMarked = owing.filter((s) => !s.today);
  const inspected = inspections ? inspections.filter((a) => a.today).length : 0;
  const failed = inspections ? inspections.filter((a) => a.today && !a.today.passed).length : 0;
  const recheck = inspections ? inspections.filter((a) => a.today?.recheck).length : 0;
  const busy = kitchen ? kitchen.devices.filter((d) => d.used_by).length : 0;
  const kitchenPending = kitchen?.can_review ? kitchen.pending.length : 0;
  const evacuation = evacuations.find((e) => e.dormitory === "1");
  const pendingVisits = visits.filter((v) => v.status === "pending");
  const guestsInside = visits.filter((v) => v.status === "inside");
  const missingRules = rules?.id && rules.not_confirmed ? rules.not_confirmed.length : 0;

  // "За теб днес": everything that waits for someone, most urgent first.
  const todos = [
    pendingRequests.length && { n: pendingRequests.length, text: "заявки за отписване чакат подпис", to: "/attendance", btn: "Прегледай", weight: 1 },
    kitchenPending && { n: kitchenPending, text: "заявки за кухнята чакат одобрение", to: "/kitchen", btn: "Към кухнята", weight: 2 },
    openNoise.length && { n: openNoise.length, text: `сигнала за шум не са проверени (${openNoise.map((r) => r.room).join(", ")})`, to: "/discipline", btn: "Провери", weight: 3 },
    inspections && inspections.length - inspected && { n: inspections.length - inspected, text: "апартамента още не са проверени днес", to: "/inspections", btn: "Започни проверка", weight: 4 },
    recheck && { n: recheck, text: "апартамента чакат повторна проверка", to: "/inspections", btn: "Провери отново", weight: 4 },
    notMarked.length && { n: notMarked.length, text: "ученици не са отбелязани за днешната оборка", to: "/discipline", btn: "Отбележи", weight: 5 },
    pendingVisits.length && { n: pendingVisits.length, text: "външни лица чакат одобрение", to: "/visitors", btn: "Към списъка", weight: 2 },
    newRepairs.length && { n: newRepairs.length, text: "нови заявки за ремонт", to: "/repairs", btn: "Виж", weight: 6 },
    missingRules && { n: missingRules, text: "ученици още не са потвърдили правилата", to: "/rules", btn: "Кои са", weight: 7 },
  ]
    .filter(Boolean)
    .sort((a, b) => a.weight - b.weight);
  const todoTotal = todos.reduce((sum, item) => sum + item.n, 0);

  // "Тази седмица" from the inspections (last 7 days) and repairs.
  const week = useMemo(() => {
    if (!inspections) return null;
    const days = inspections.flatMap((a) => a.week || []);
    const cleanShare = days.length ? Math.round((days.filter((d) => d.passed).length / days.length) * 100) : null;
    let best = null;
    inspections.forEach((a) => {
      const passed = (a.week || []).filter((d) => d.passed).length;
      if (passed > 0 && (!best || passed > best.passed)) best = { unit: a.unit, passed };
    });
    const fixed = repairs.filter((r) => r.status === "fixed" && r.updated_at && Date.now() - new Date(r.updated_at).getTime() < 7 * DAY).length;
    return { cleanShare, best, fixed };
  }, [inspections, repairs]);


  const comeNow = async (alert) => {
    setBusySos(alert.id);
    try {
      await acknowledgeSos(token(), alert.id);
      window.dispatchEvent(new Event(SOS_UPDATED_EVENT));
    } catch {
      // the banner and the SOS page show the latest state
    } finally {
      setBusySos(null);
      load();
    }
  };

  return (
    <div className="space-y-5">
      {(openSos.length > 0 || openNoise.length > 0 || urgentRepairs > 0) && (
        <div className="space-y-2">
          {openSos.map((alert) => (
            <div key={alert.id} className="flex flex-wrap items-center gap-3 rounded-2xl bg-red-600 px-4 py-3 text-white">
              <span className="rounded-md bg-white/20 px-2 py-1 text-xs font-extrabold tracking-wider">SOS</span>
              <span className="flex-1 text-sm sm:text-base">
                <b>{alert.student_name}</b>
                {alert.student_room ? ` · стая ${alert.student_room}` : ""} · {sosCategoryLabel(alert.category)} · {formatTimeBg(alert.created_at)}
              </span>
              <button
                type="button"
                disabled={busySos === alert.id}
                onClick={() => comeNow(alert)}
                className="min-h-[40px] rounded-lg bg-white px-4 text-sm font-bold text-red-700 hover:bg-red-50 disabled:opacity-60"
              >
                Идвам
              </button>
            </div>
          ))}
          {openNoise.slice(0, 2).map((report) => (
            <div key={report.id} className="flex flex-wrap items-center gap-3 rounded-2xl border border-amber-200 bg-amber-50 px-4 py-2.5 text-sm text-amber-900">
              <b>Шум</b>
              <span className="flex-1">
                Анонимен сигнал от стая {report.room} · {formatTimeBg(report.created_at)}
              </span>
              <Link to="/discipline" className="font-semibold">
                Провери →
              </Link>
            </div>
          ))}
          {urgentRepairs > 0 && (
            <div className="flex flex-wrap items-center gap-3 rounded-2xl border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-900">
              <b>Ремонт</b>
              <span className="flex-1">{urgentRepairs === 1 ? "1 спешен ремонт е отворен" : `${urgentRepairs} спешни ремонта са отворени`}</span>
              <Link to="/repairs" className="font-semibold">
                Виж →
              </Link>
            </div>
          )}
        </div>
      )}

      <div className="grid grid-cols-2 gap-3 md:grid-cols-3 xl:grid-cols-6">
        <Kpi
          to="/attendance"
          label="В общежитието"
          value={occupancy ? `${occupancy.enrolled} / ${occupancy.total_students}` : "–"}
          sub={[
            pendingRequests.length ? `${pendingRequests.length} чакат отписване` : null,
            sick.length ? `${sick.length} болни` : null,
            guestsInside.length ? `${guestsInside.length} външни лица` : null,
          ]
            .filter(Boolean)
            .join(" · ") || "няма чакащи отписвания"}
          tone="green"
        />
        <Kpi
          to="/inspections"
          label="Проверка на стаите"
          value={inspections ? `${inspected} / ${inspections.length}` : "–"}
          sub={failed ? `${failed} неизрядни${recheck ? ` · ${recheck} за повторна` : ""}` : inspected ? "всички изрядни" : "още няма проверки"}
          tone={failed ? "amber" : "slate"}
        />
        <Kpi
          to="/discipline"
          label="Оборки днес"
          value={discipline ? `${owing.length - notMarked.length} / ${owing.length}` : "–"}
          sub={owing.length ? (notMarked.length ? `${notMarked.length} не са отбелязани` : "всички отбелязани") : "никой няма оборки"}
          tone={notMarked.length ? "amber" : "slate"}
        />
        <Kpi
          to="/repairs"
          label="Ремонти"
          value={`${openRepairs.length} отворени`}
          sub={urgentRepairs ? `${urgentRepairs} спешни` : "няма спешни"}
          tone={urgentRepairs ? "red" : "slate"}
        />
        <Kpi
          to="/kitchen"
          label="Кухня и пералня"
          value={kitchen ? `${busy} заети` : "–"}
          sub={kitchenPending ? `${kitchenPending} заявки чакат` : `от ${kitchen?.devices.length ?? 10} уреда`}
          tone={kitchenPending ? "amber" : "slate"}
        />
        <Kpi
          to="/rules"
          label="Правила"
          value={rules?.id && rules.student_count != null ? `${rules.confirmed_count} / ${rules.student_count}` : "–"}
          sub={rules?.id ? (missingRules ? `${missingRules} не са потвърдили` : "всички потвърдиха") : "още не са публикувани"}
          tone={missingRules ? "amber" : "slate"}
        />
      </div>

      <div className="grid gap-5 lg:grid-cols-[1.7fr,1fr]">
        <div className="space-y-5">
          <section className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm sm:p-5">
            <div className="flex items-baseline justify-between gap-2">
              <h2 className="text-lg font-extrabold text-slate-900">За теб днес</h2>
              <span className="text-xs text-slate-500">{todoTotal ? `${todoTotal} неща · по спешност` : ""}</span>
            </div>
            {todos.length === 0 ? (
              <p className="py-6 text-center text-sm text-slate-500">Всичко е наред — няма нищо чакащо.</p>
            ) : (
              <ul className="mt-2">
                {todos.map((item) => (
                  <li key={item.text} className="flex items-center gap-3 border-t border-slate-100 py-3 first:border-t-0">
                    <span className="flex h-10 min-w-[40px] items-center justify-center rounded-xl bg-red-50 px-2 text-base font-extrabold text-[#791c1c]">
                      {item.n}
                    </span>
                    <span className="flex-1 text-sm sm:text-[15px]">{item.text}</span>
                    <Link
                      to={item.to}
                      className="min-h-[40px] whitespace-nowrap rounded-lg border border-slate-200 px-3 py-2 text-sm font-semibold text-[#791c1c] hover:bg-slate-50"
                    >
                      {item.btn}
                    </Link>
                  </li>
                ))}
              </ul>
            )}
          </section>

        </div>

        <div className="space-y-5">
          {(sick.length > 0 || guestsInside.length > 0) && (
            <section className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm sm:p-5">
              <h2 className="text-lg font-extrabold text-slate-900">Днес в общежитието</h2>
              {sick.length > 0 && (
                <div className="mt-2">
                  <div className="text-xs font-bold uppercase tracking-wide text-amber-700">Болни ({sick.length})</div>
                  <ul className="mt-1 space-y-1 text-sm">
                    {sick.map((s) => (
                      <li key={s.id}>
                        <b>{s.student_name}</b>
                        {s.student_room ? <span className="text-slate-500"> · {s.student_room}</span> : ""}
                        {s.note ? <span className="text-slate-500"> — „{s.note}“</span> : ""}
                      </li>
                    ))}
                  </ul>
                </div>
              )}
              {guestsInside.length > 0 && (
                <div className="mt-3">
                  <div className="text-xs font-bold uppercase tracking-wide text-blue-700">Външни лица в момента ({guestsInside.length})</div>
                  <ul className="mt-1 space-y-1 text-sm">
                    {guestsInside.map((v) => (
                      <li key={v.id}>
                        <b>{v.guest_name}</b> <span className="text-slate-500">при {v.student_name}{v.student_room ? ` · ${v.student_room}` : ""}</span>
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </section>
          )}
          <AnnouncementsPreview limit={2} />

          <section className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm sm:p-5">
            <h2 className="text-lg font-extrabold text-slate-900">Последно в общежитието</h2>
            {feed.length === 0 ? (
              <p className="py-4 text-sm text-slate-400">Няма нови събития.</p>
            ) : (
              <ul className="mt-2 space-y-2">
                {feed.slice(0, 7).map((item) => (
                  <li key={item.id} className="flex gap-2.5 text-sm">
                    <span className={`mt-1.5 h-2 w-2 flex-shrink-0 rounded-full ${SEVERITY_DOT[item.severity] || "bg-slate-400"}`} />
                    <span className="min-w-0 flex-1">
                      <span className="font-semibold text-slate-800">{item.title}</span>
                      {item.message && <span className="block truncate text-slate-500">{item.message}</span>}
                    </span>
                    <span className="whitespace-nowrap text-xs text-slate-400">{formatDateTimeBg(item.created_at, { month: "short" })}</span>
                  </li>
                ))}
              </ul>
            )}
          </section>

          {week && (
            <section className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm sm:p-5">
              <h2 className="text-lg font-extrabold text-slate-900">Тази седмица</h2>
              <div className="mt-3 grid grid-cols-3 gap-2 text-center">
                <div className="rounded-xl bg-slate-50 px-1 py-3">
                  <div className="text-xl font-extrabold">{week.cleanShare == null ? "–" : `${week.cleanShare}%`}</div>
                  <div className="text-[11px] text-slate-500">изрядни проверки</div>
                </div>
                <div className="rounded-xl bg-slate-50 px-1 py-3">
                  <div className="text-xl font-extrabold">{week.fixed}</div>
                  <div className="text-[11px] text-slate-500">поправени ремонта</div>
                </div>
                <div className="rounded-xl bg-slate-50 px-1 py-3">
                  <div className="text-xl font-extrabold">{week.best ? week.best.unit : "–"}</div>
                  <div className="text-[11px] text-slate-500">най-чиста стая</div>
                </div>
              </div>
            </section>
          )}
        </div>
      </div>

      {map?.dormitory === "1" && (
        <section className="space-y-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm sm:p-5">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="text-lg font-extrabold text-slate-900">
              Общежитие 1 {evacuation ? <span className="text-red-600">· евакуация</span> : "на един поглед"}
            </h2>
            <div className="flex items-center gap-3">
              <MiniMapStyleSwitch style={mapStyle} onChange={setMapStyle} />
              <Link to="/map" className="text-sm font-semibold">
                Отвори картата →
              </Link>
            </div>
          </div>
          <div className="max-w-5xl">
            <MiniMap style={mapStyle} apartments={map.apartments} evacuation={evacuation} kitchenBusy={busy} />
          </div>
          <MiniMapLegend style={mapStyle} evacuation={evacuation} />
        </section>
      )}
    </div>
  );
};

export default StaffOverview;
