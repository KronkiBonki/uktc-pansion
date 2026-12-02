import React, { useCallback, useEffect, useMemo, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { FaBan, FaBook, FaCheck, FaGavel, FaPlus, FaTimes, FaUndo, FaVolumeUp } from "react-icons/fa";
import {
  cancelPenalty,
  getCurrentUser,
  getDisciplineBoard,
  getMyDiscipline,
  getMyNoiseReports,
  getNoiseReports,
  getStudentDiscipline,
  givePenalty,
  handleNoiseReport,
  markCleanup,
  reportNoise,
  undoCleanup,
} from "../api/auth";
import { formatDateOnlyBg, formatDateTimeBg, formatTimeBg } from "../utils/dateTime";

export const REASONS = [
  { value: "noise", label: "Шум" },
  { value: "curfew", label: "Вечерен час" },
  { value: "dirty_room", label: "Мръсна стая" },
  { value: "behavior", label: "Поведение" },
  { value: "other", label: "Друго" },
];

const reasonLabel = (value) =>
  value === "missed" ? "Не се яви на оборка" : REASONS.find((reason) => reason.value === value)?.label || value;
const errorText = (error, fallback) => error?.data?.message || error?.message || fallback;
const token = () => localStorage.getItem("token");
const plural = (n) => (n === 1 ? "оборка" : "оборки");
const studentLine = (s) =>
  [s.student_name, s.student_room ? `стая ${s.student_room}` : null, s.student_dormitory ? `общ. ${s.student_dormitory}` : null]
    .filter(Boolean)
    .join(" · ");

const Progress = ({ done, given }) => (
  <div className="h-2 overflow-hidden rounded-full bg-slate-100">
    <div className="h-full bg-green-600" style={{ width: `${given ? Math.min(100, (done / given) * 100) : 0}%` }} />
  </div>
);

const Notice = ({ kind = "ok", children }) => (
  <div
    className={`rounded-xl border px-4 py-3 text-sm ${
      kind === "error" ? "border-red-200 bg-red-50 text-red-700" : "border-green-200 bg-green-50 text-green-800"
    }`}
  >
    {children}
  </div>
);

// --- History (used by both the student page and the staff detail panel) -------

const History = ({ data, isAdmin, onChanged }) => {
  const [busy, setBusy] = useState(null);
  const [error, setError] = useState("");

  const run = async (key, fn) => {
    setBusy(key);
    setError("");
    try {
      const result = await fn();
      onChanged?.(result);
    } catch (err) {
      setError(errorText(err, "Грешка."));
    } finally {
      setBusy(null);
    }
  };

  return (
    <div className="space-y-4">
      {error && <Notice kind="error">{error}</Notice>}
      <section>
        <h3 className="mb-2 text-sm font-bold uppercase tracking-wide text-slate-500">Дадени оборки</h3>
        {(data.penalties || []).length === 0 ? (
          <p className="text-sm text-slate-400">Няма.</p>
        ) : (
          <ul className="divide-y divide-slate-100 rounded-xl border border-slate-200 bg-white">
            {data.penalties.map((penalty) => (
              <li key={penalty.id} className={`px-3 py-2 text-sm ${penalty.active ? "" : "opacity-60"}`}>
                <div className="flex items-start justify-between gap-2">
                  <div className={penalty.active ? "" : "line-through"}>
                    <b>
                      {penalty.reason === "missed" ? "+" : ""}
                      {penalty.amount} {plural(penalty.amount)}
                    </b>{" "}
                    — {reasonLabel(penalty.reason)}
                    {penalty.note && penalty.reason !== "missed" ? `: „${penalty.note}“` : ""}
                  </div>
                  {isAdmin && penalty.active && onChanged && (
                    <button
                      type="button"
                      disabled={busy === `p${penalty.id}`}
                      onClick={() => {
                        const note = window.prompt("Причина за отмяната (по желание):", "");
                        if (note === null) return;
                        run(`p${penalty.id}`, async () => (await cancelPenalty(token(), penalty.id, note || null))?.student);
                      }}
                      className="flex flex-shrink-0 items-center gap-1 rounded-lg border border-slate-200 px-2 py-1 text-xs font-semibold text-slate-600 hover:bg-slate-50"
                    >
                      <FaBan size={10} /> Отмени
                    </button>
                  )}
                </div>
                <div className="text-xs text-slate-500">
                  {formatDateTimeBg(penalty.created_at, { month: "short" })}
                  {penalty.given_by_name ? ` · ${penalty.given_by_name}` : ""}
                  {!penalty.active &&
                    ` · отменено от ${penalty.cancelled_by_name || "—"}${penalty.cancel_note ? ` („${penalty.cancel_note}“)` : ""}`}
                </div>
              </li>
            ))}
          </ul>
        )}
      </section>
      <section>
        <h3 className="mb-2 text-sm font-bold uppercase tracking-wide text-slate-500">Сутрешни оборки</h3>
        {(data.sessions || []).length === 0 ? (
          <p className="text-sm text-slate-400">Още няма.</p>
        ) : (
          <ul className="divide-y divide-slate-100 rounded-xl border border-slate-200 bg-white">
            {data.sessions.map((session) => (
              <li key={session.id} className="flex items-center justify-between gap-2 px-3 py-2 text-sm">
                <span>
                  {formatDateOnlyBg(session.date, { month: "short" })} —{" "}
                  {session.status === "done" ? (
                    <span className="font-semibold text-green-700">изпълнена</span>
                  ) : (
                    <span className="font-semibold text-red-700">не се яви (+1)</span>
                  )}
                  {session.marked_by_name && <span className="text-xs text-slate-500"> · {session.marked_by_name}</span>}
                </span>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
};

// --- Staff: give оборки ------------------------------------------------------

const GiveForm = ({ students, onClose, onSaved, preselect }) => {
  const [query, setQuery] = useState("");
  const [studentId, setStudentId] = useState(preselect || null);
  const [amount, setAmount] = useState(1);
  const [reason, setReason] = useState("");
  const [note, setNote] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  const selected = students.find((s) => s.student_id === studentId);
  const matches = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return students.slice(0, 8);
    return students
      .filter((s) => s.student_name.toLowerCase().includes(q) || (s.student_room || "").toLowerCase().includes(q))
      .slice(0, 8);
  }, [students, query]);

  const handleSave = async () => {
    if (!studentId) return setError("Изберете ученик.");
    if (!reason) return setError("Изберете причина.");
    if (reason === "other" && !note.trim()) return setError("Опишете причината.");
    setBusy(true);
    setError("");
    try {
      const result = await givePenalty(token(), studentId, Number(amount), reason, note.trim() || null);
      onSaved(result?.message);
    } catch (err) {
      setError(errorText(err, "Оборките не бяха записани."));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/40 sm:items-center" role="dialog" aria-modal="true">
      <div className="max-h-[92vh] w-full max-w-lg space-y-4 overflow-y-auto rounded-t-2xl bg-white p-5 shadow-xl sm:rounded-2xl">
        <div className="flex items-center justify-between">
          <h2 className="text-xl font-bold text-slate-900">Дай оборки</h2>
          <button type="button" onClick={onClose} aria-label="Затвори" className="rounded-lg p-2 text-slate-500 hover:bg-slate-100">
            <FaTimes />
          </button>
        </div>

        <div>
          <label className="mb-1 block text-sm font-semibold text-gray-600" htmlFor="give-student">
            Ученик
          </label>
          {selected ? (
            <div className="flex items-center justify-between rounded-lg border border-slate-200 px-3 py-2 text-sm">
              <span>
                <b>{selected.student_name}</b> {selected.student_room ? `· стая ${selected.student_room}` : ""}
                {selected.remaining > 0 && <span className="text-slate-500"> · остават {selected.remaining}</span>}
              </span>
              <button type="button" onClick={() => setStudentId(null)} className="text-xs font-semibold text-[#791c1c]">
                смени
              </button>
            </div>
          ) : (
            <>
              <input
                id="give-student"
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                placeholder="Име или стая"
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-[#791c1c] focus:outline-none"
              />
              <ul className="mt-1 max-h-48 overflow-y-auto rounded-lg border border-slate-100">
                {matches.map((s) => (
                  <li key={s.student_id}>
                    <button
                      type="button"
                      onClick={() => setStudentId(s.student_id)}
                      className="w-full px-3 py-2 text-left text-sm hover:bg-slate-50"
                    >
                      {studentLine(s)}
                    </button>
                  </li>
                ))}
                {matches.length === 0 && <li className="px-3 py-2 text-sm text-slate-400">Няма такъв ученик.</li>}
              </ul>
            </>
          )}
        </div>

        <div>
          <label className="mb-1 block text-sm font-semibold text-gray-600" htmlFor="give-amount">
            Брой оборки (= брой сутрини)
          </label>
          <div className="flex flex-wrap items-center gap-2">
            {[1, 2, 3, 5, 10].map((n) => (
              <button
                key={n}
                type="button"
                onClick={() => setAmount(n)}
                className={`h-10 w-12 rounded-lg border-2 text-sm font-bold ${
                  Number(amount) === n ? "border-[#791c1c] bg-[#791c1c] text-white" : "border-slate-200 text-slate-700"
                }`}
              >
                {n}
              </button>
            ))}
            <input
              id="give-amount"
              type="number"
              min={1}
              max={60}
              value={amount}
              onChange={(event) => setAmount(event.target.value)}
              className="h-10 w-20 rounded-lg border border-slate-200 px-3 text-sm focus:border-[#791c1c] focus:outline-none"
            />
          </div>
        </div>

        <div>
          <span className="mb-1 block text-sm font-semibold text-gray-600">Причина</span>
          <div className="flex flex-wrap gap-2">
            {REASONS.map((option) => (
              <button
                key={option.value}
                type="button"
                aria-pressed={reason === option.value}
                onClick={() => setReason(option.value)}
                className={`rounded-full border-2 px-3 py-1.5 text-sm font-semibold ${
                  reason === option.value ? "border-[#791c1c] bg-red-50 text-[#791c1c]" : "border-slate-200 text-slate-700"
                }`}
              >
                {option.label}
              </button>
            ))}
          </div>
        </div>

        <div>
          <label className="mb-1 block text-sm font-semibold text-gray-600" htmlFor="give-note">
            Бележка {reason !== "other" && <span className="font-normal text-gray-400">(по желание)</span>}
          </label>
          <input
            id="give-note"
            maxLength={300}
            value={note}
            onChange={(event) => setNote(event.target.value)}
            placeholder="напр. шум след 22:00"
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-[#791c1c] focus:outline-none"
          />
        </div>

        {error && <p className="text-sm text-red-700">{error}</p>}
        <button
          type="button"
          onClick={handleSave}
          disabled={busy}
          className="w-full rounded-lg bg-[#791c1c] px-4 py-3 font-semibold text-white hover:bg-[#5f1616] disabled:opacity-60"
        >
          {busy ? "Записване..." : `Дай ${amount || ""} ${plural(Number(amount))}`}
        </button>
      </div>
    </div>
  );
};

// --- Staff: student detail ---------------------------------------------------

const StudentPanel = ({ studentId, isAdmin, onClose, onChanged }) => {
  const [data, setData] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    getStudentDiscipline(token(), studentId)
      .then(setData)
      .catch((err) => setError(errorText(err, "Грешка при зареждане.")));
  }, [studentId]);

  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/40 sm:items-center" role="dialog" aria-modal="true">
      <div className="max-h-[92vh] w-full max-w-lg space-y-4 overflow-y-auto rounded-t-2xl bg-slate-50 p-5 shadow-xl sm:rounded-2xl">
        <div className="flex items-start justify-between gap-2">
          <div>
            <h2 className="text-xl font-bold text-slate-900">{data?.student_name || "..."}</h2>
            {data && <p className="text-sm text-slate-500">{studentLine(data)}</p>}
          </div>
          <button type="button" onClick={onClose} aria-label="Затвори" className="rounded-lg p-2 text-slate-500 hover:bg-slate-200">
            <FaTimes />
          </button>
        </div>
        {error && <Notice kind="error">{error}</Notice>}
        {data && (
          <>
            <div className="grid grid-cols-4 gap-2 text-center">
              {[
                ["Дадени", data.given],
                ["Изпълнени", data.done],
                ["Пропуснати", data.missed],
                ["Остават", data.remaining],
              ].map(([label, value]) => (
                <div key={label} className="rounded-xl border border-slate-200 bg-white py-2">
                  <div className="text-xl font-bold text-slate-900">{value}</div>
                  <div className="text-[11px] text-slate-500">{label}</div>
                </div>
              ))}
            </div>
            <History
              data={data}
              isAdmin={isAdmin}
              onChanged={(updated) => {
                if (updated) setData(updated);
                onChanged();
              }}
            />
          </>
        )}
      </div>
    </div>
  );
};

// --- Staff: noise reports ----------------------------------------------------

const NoiseList = ({ reports, reload }) => {
  const [busy, setBusy] = useState(null);
  const [error, setError] = useState("");

  const handle = async (report) => {
    const note = window.prompt(`Какво установихте в стая ${report.room}? (по желание)`, "");
    if (note === null) return;
    setBusy(report.id);
    setError("");
    try {
      await handleNoiseReport(token(), report.id, note || null);
      await reload();
    } catch (err) {
      setError(errorText(err, "Грешка."));
    } finally {
      setBusy(null);
    }
  };

  if (reports.length === 0) {
    return (
      <div className="rounded-2xl border border-dashed border-slate-200 bg-white py-8 text-center text-sm text-slate-400">
        Няма сигнали за шум през последните 48 часа.
      </div>
    );
  }
  return (
    <div className="space-y-2">
      {error && <Notice kind="error">{error}</Notice>}
      <p className="text-xs text-slate-500">
        Сигналите се подават между 22:00 и 01:00, до 2 на нощ от ученик. Виждате кой е подал всеки сигнал.
      </p>
      {reports.map((report) => {
        const open = report.status === "open";
        return (
          <div
            key={report.id}
            className={`flex flex-wrap items-center justify-between gap-2 rounded-xl border-2 px-4 py-3 ${
              open ? "border-amber-300 bg-amber-50" : "border-slate-200 bg-white opacity-70"
            }`}
          >
            <div className="min-w-0">
              <div className="font-bold text-slate-900">
                Стая {report.room} <span className="text-xs font-normal text-slate-500">· общ. {report.dormitory}</span>
              </div>
              <div className="text-sm text-slate-600">
                {formatDateTimeBg(report.created_at, { month: "short" })}
                {report.note ? ` · „${report.note}“` : ""}
              </div>
              {report.reporter_name && (
                <div className="text-xs text-slate-500">
                  Подаден от <b className="font-semibold text-slate-700">{report.reporter_name}</b>
                  {report.reporter_room ? ` (стая ${report.reporter_room})` : ""}
                </div>
              )}
              {!open && (
                <div className="text-xs text-slate-500">
                  Проверено от {report.handled_by_name} в {formatTimeBg(report.handled_at)}
                  {report.handled_note ? ` — „${report.handled_note}“` : ""}
                </div>
              )}
            </div>
            {open && (
              <button
                type="button"
                disabled={busy === report.id}
                onClick={() => handle(report)}
                className="rounded-lg bg-[#791c1c] px-3 py-2 text-sm font-semibold text-white hover:bg-[#5f1616] disabled:opacity-60"
              >
                Проверено
              </button>
            )}
          </div>
        );
      })}
    </div>
  );
};

// --- Staff view --------------------------------------------------------------

const StaffView = ({ user }) => {
  const [students, setStudents] = useState(null);
  const [noise, setNoise] = useState([]);
  const [tab, setTab] = useState("cleanups");
  const [giving, setGiving] = useState(null);
  const [detail, setDetail] = useState(null);
  const [showFinished, setShowFinished] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(null);
  const isAdmin = user.role === "admin";

  const load = useCallback(async () => {
    try {
      const [board, reports] = await Promise.all([getDisciplineBoard(token()), getNoiseReports(token())]);
      setStudents(Array.isArray(board) ? board : []);
      setNoise(Array.isArray(reports) ? reports : []);
    } catch (err) {
      setError(errorText(err, "Грешка при зареждане."));
    }
  }, []);

  useEffect(() => {
    load();
    const timer = setInterval(load, 30000);
    return () => clearInterval(timer);
  }, [load]);

  const act = async (key, fn) => {
    setBusy(key);
    setError("");
    setMessage("");
    try {
      const result = await fn();
      setMessage(result?.message || "Записано.");
      await load();
    } catch (err) {
      setError(errorText(err, "Грешка."));
    } finally {
      setBusy(null);
    }
  };

  if (!students) return <div className="py-12 text-center text-slate-400">Зареждане...</div>;

  const owing = students.filter((s) => s.remaining > 0);
  const finished = students.filter((s) => s.given > 0 && s.remaining === 0);
  const openNoise = noise.filter((report) => report.status === "open").length;
  const doneToday = owing.filter((s) => s.today).length;

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center gap-2">
        {[
          ["cleanups", `Оборки (${owing.length})`],
          ["noise", `Шум${openNoise ? ` (${openNoise})` : ""}`],
        ].map(([value, label]) => (
          <button
            key={value}
            type="button"
            onClick={() => setTab(value)}
            className={`rounded-full px-4 py-2 text-sm font-semibold ${
              tab === value ? "bg-[#791c1c] text-white" : "border border-slate-200 bg-white text-slate-600"
            } ${value === "noise" && openNoise ? "ring-2 ring-amber-400" : ""}`}
          >
            {label}
          </button>
        ))}
        <Link to="/rules" className="ml-auto flex items-center gap-1 text-sm font-semibold text-[#791c1c] hover:underline">
          <FaBook size={12} /> Правила
        </Link>
      </div>

      {message && <Notice>{message}</Notice>}
      {error && <Notice kind="error">{error}</Notice>}

      {tab === "noise" ? (
        <NoiseList reports={noise} reload={load} />
      ) : (
        <>
          <div className="flex flex-wrap items-center justify-between gap-2">
            <p className="text-sm text-slate-600">
              Днес отбелязани: <b>{doneToday}</b> / {owing.length}
            </p>
            <button
              type="button"
              onClick={() => setGiving({})}
              className="flex items-center gap-2 rounded-lg bg-[#791c1c] px-4 py-2 text-sm font-semibold text-white hover:bg-[#5f1616]"
            >
              <FaPlus size={12} /> Дай оборки
            </button>
          </div>

          {owing.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-slate-200 bg-white py-8 text-center text-sm text-slate-400">
              Никой няма оставащи оборки.
            </div>
          ) : (
            <div className="space-y-2">
              {owing.map((s) => (
                <div key={s.student_id} className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <button type="button" onClick={() => setDetail(s.student_id)} className="min-w-0 text-left">
                      <div className="font-bold text-slate-900 hover:underline">{s.student_name}</div>
                      <div className="text-xs text-slate-500">
                        {[s.student_room ? `стая ${s.student_room}` : null, `общ. ${s.student_dormitory}`, s.last_reason ? reasonLabel(s.last_reason) : null]
                          .filter(Boolean)
                          .join(" · ")}
                      </div>
                    </button>
                    <div className="text-right">
                      <div className="text-2xl font-bold text-[#791c1c]">{s.remaining}</div>
                      <div className="text-[11px] text-slate-500">остават</div>
                    </div>
                  </div>
                  <div className="mt-2">
                    <Progress done={s.done} given={s.given} />
                    <div className="mt-1 text-xs text-slate-500">
                      {s.done} / {s.given} изпълнени{s.missed ? ` · ${s.missed} пропуснати` : ""}
                    </div>
                  </div>
                  <div className="mt-3 flex flex-wrap items-center gap-2">
                    {s.today ? (
                      <>
                        <span
                          className={`rounded-full px-3 py-1 text-xs font-semibold ${
                            s.today.status === "done" ? "bg-green-100 text-green-800" : "bg-red-100 text-red-800"
                          }`}
                        >
                          Днес: {s.today.status === "done" ? "изпълни" : "не се яви (+1)"}
                        </span>
                        <button
                          type="button"
                          disabled={busy === `u${s.student_id}`}
                          onClick={() => act(`u${s.student_id}`, () => undoCleanup(token(), s.today.id))}
                          className="flex items-center gap-1 text-xs font-semibold text-slate-500 hover:text-slate-800"
                        >
                          <FaUndo size={10} /> отмени
                        </button>
                      </>
                    ) : (
                      <>
                        <button
                          type="button"
                          disabled={busy === `d${s.student_id}`}
                          onClick={() => act(`d${s.student_id}`, () => markCleanup(token(), s.student_id, "done"))}
                          className="flex items-center gap-1 rounded-lg bg-green-700 px-3 py-2 text-sm font-semibold text-white hover:bg-green-800 disabled:opacity-60"
                        >
                          <FaCheck size={12} /> Изпълни днес
                        </button>
                        <button
                          type="button"
                          disabled={busy === `m${s.student_id}`}
                          onClick={() => {
                            if (window.confirm(`${s.student_name} не се е явил/а? Ще се добави 1 оборка.`)) {
                              act(`m${s.student_id}`, () => markCleanup(token(), s.student_id, "missed"));
                            }
                          }}
                          className="flex items-center gap-1 rounded-lg border-2 border-red-300 px-3 py-1.5 text-sm font-semibold text-red-700 hover:bg-red-50 disabled:opacity-60"
                        >
                          <FaTimes size={12} /> Не се яви
                        </button>
                      </>
                    )}
                    <button
                      type="button"
                      onClick={() => setGiving({ preselect: s.student_id })}
                      className="ml-auto text-xs font-semibold text-[#791c1c] hover:underline"
                    >
                      + още оборки
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}

          {finished.length > 0 && (
            <div>
              <button
                type="button"
                onClick={() => setShowFinished((value) => !value)}
                className="text-sm font-semibold text-slate-600 hover:underline"
              >
                {showFinished ? "Скрий" : "Покажи"} изпълнилите всичко ({finished.length})
              </button>
              {showFinished && (
                <div className="mt-2 overflow-x-auto rounded-xl border border-slate-200 bg-white">
                  <table className="w-full text-sm">
                    <thead className="text-left text-xs text-slate-500">
                      <tr>
                        <th className="px-3 py-2">Ученик</th>
                        <th className="px-3 py-2">Стая</th>
                        <th className="px-3 py-2">Изпълнени</th>
                        <th className="px-3 py-2">Пропуснати</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {finished.map((s) => (
                        <tr key={s.student_id} onClick={() => setDetail(s.student_id)} className="cursor-pointer hover:bg-slate-50">
                          <td className="px-3 py-2 font-semibold">{s.student_name}</td>
                          <td className="px-3 py-2">{s.student_room || "—"}</td>
                          <td className="px-3 py-2">
                            {s.done} / {s.given}
                          </td>
                          <td className="px-3 py-2">{s.missed}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          )}
        </>
      )}

      {giving && (
        <GiveForm
          students={students}
          preselect={giving.preselect}
          onClose={() => setGiving(null)}
          onSaved={async (text) => {
            setGiving(null);
            setMessage(text || "Записано.");
            await load();
          }}
        />
      )}
      {detail && <StudentPanel studentId={detail} isAdmin={isAdmin} onClose={() => setDetail(null)} onChanged={load} />}
    </div>
  );
};

// --- Student view ------------------------------------------------------------

// Quiet hours for noise reports (the server checks this too, in Bulgarian time).
const noiseOpenNow = () => {
  const hour = Number(
    new Intl.DateTimeFormat("en-GB", { hour: "2-digit", hour12: false, timeZone: "Europe/Sofia" }).format(new Date())
  );
  return hour >= 22 || hour < 1;
};

const NoiseForm = () => {
  const [open, setOpen] = useState(noiseOpenNow);
  const [room, setRoom] = useState("");
  const [note, setNote] = useState("");
  const [reports, setReports] = useState([]);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  const load = useCallback(() => {
    getMyNoiseReports(token())
      .then((data) => setReports(Array.isArray(data) ? data : []))
      .catch(() => setReports([]));
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  useEffect(() => {
    const timer = setInterval(() => setOpen(noiseOpenNow()), 60000);
    return () => clearInterval(timer);
  }, []);

  const send = async () => {
    if (!room.trim()) return setError("Въведете стаята, от която идва шумът.");
    setBusy(true);
    setError("");
    setMessage("");
    try {
      const result = await reportNoise(token(), room.trim(), note.trim() || null);
      setMessage(result?.message || "Изпратено.");
      setRoom("");
      setNote("");
      load();
    } catch (err) {
      setError(errorText(err, "Сигналът не беше изпратен."));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-3 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
      <h2 className="flex items-center gap-2 font-bold text-slate-900">
        <FaVolumeUp className="text-[#791c1c]" /> Сигнал за шум
      </h2>
      <p className="text-sm text-slate-500">
        Сигналът <b>не е анонимен</b> — възпитателят вижда кой го е подал. Може да се подава между <b>22:00 и 01:00</b>,
        най-много <b>2 пъти за нощта</b>, като вторият — поне 15 минути след първия.
      </p>
      {!open && (
        <Notice kind="error">В момента не може да се подава сигнал за шум. Опитайте между 22:00 и 01:00.</Notice>
      )}
      <div className="grid gap-2 sm:grid-cols-[120px_1fr_auto]">
        <input
          aria-label="Стая"
          value={room}
          maxLength={10}
          onChange={(event) => setRoom(event.target.value)}
          placeholder="Стая"
          className="rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-[#791c1c] focus:outline-none"
        />
        <input
          aria-label="Бележка"
          value={note}
          maxLength={200}
          onChange={(event) => setNote(event.target.value)}
          placeholder="напр. силна музика (по желание)"
          className="rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-[#791c1c] focus:outline-none"
        />
        <button
          type="button"
          onClick={send}
          disabled={busy || !open}
          className="rounded-lg bg-[#791c1c] px-4 py-2 text-sm font-semibold text-white hover:bg-[#5f1616] disabled:opacity-60"
        >
          Изпрати
        </button>
      </div>
      {message && <Notice>{message}</Notice>}
      {error && <Notice kind="error">{error}</Notice>}
      {reports.length > 0 && (
        <ul className="space-y-1 text-sm">
          {reports.map((report) => (
            <li key={report.id} className="text-slate-600">
              Стая {report.room} · {formatTimeBg(report.created_at)} —{" "}
              {report.status === "open" ? (
                <span className="font-semibold text-amber-700">изпратен</span>
              ) : (
                <span className="font-semibold text-green-700">проверен</span>
              )}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
};

const StudentView = () => {
  const [data, setData] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    getMyDiscipline(token())
      .then(setData)
      .catch((err) => setError(errorText(err, "Грешка при зареждане.")));
  }, []);

  return (
    <div className="space-y-4">
      {error && <Notice kind="error">{error}</Notice>}
      {data && (
        <div
          className={`rounded-2xl border-2 p-5 ${data.remaining > 0 ? "border-red-300 bg-red-50" : "border-green-300 bg-green-50"}`}
        >
          {data.remaining > 0 ? (
            <>
              <div className="text-3xl font-bold text-red-800">
                Остават ти {data.remaining} {plural(data.remaining)}
              </div>
              <div className="mt-2">
                <Progress done={data.done} given={data.given} />
              </div>
              <div className="mt-1 text-sm text-red-900">
                {data.done} / {data.given} изпълнени
                {data.missed ? ` · ${data.missed} пропуснати (всяка пропусната добавя +1)` : ""}
              </div>
              {data.today && (
                <div className="mt-2 text-sm font-semibold text-slate-700">
                  Днес: {data.today.status === "done" ? "изпълнена ✓" : "не се яви (+1)"}
                </div>
              )}
            </>
          ) : (
            <div className="text-xl font-bold text-green-800">Нямаш оставащи оборки</div>
          )}
        </div>
      )}
      {data && data.given > 0 && <History data={data} isAdmin={false} />}
      <NoiseForm />
    </div>
  );
};

const Discipline = () => {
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
      <div className="mx-auto max-w-4xl space-y-5 px-4 py-6 sm:py-8">
        <div className="flex items-start justify-between gap-2">
          <div>
            <h1 className="flex items-center gap-2 text-xl font-bold text-gray-900">
              <FaGavel className="text-[#791c1c]" /> Дисциплина
            </h1>
            <p className="text-sm text-gray-500">
              {staff ? "Оборки, сигнали за шум и правила на общежитието" : "Твоите оборки и сигнал за шум"}
            </p>
          </div>
          {!staff && user && (
            <Link to="/rules" className="flex items-center gap-1 text-sm font-semibold text-[#791c1c] hover:underline">
              <FaBook size={12} /> Правила
            </Link>
          )}
        </div>
        {!user ? (
          <div className="py-12 text-center text-slate-400">Зареждане...</div>
        ) : staff ? (
          <StaffView user={user} />
        ) : (
          <StudentView />
        )}
      </div>
    </div>
  );
};

export default Discipline;
