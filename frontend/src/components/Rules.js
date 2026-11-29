import React, { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { FaBook, FaCheck } from "react-icons/fa";
import { acknowledgeRules, getCurrentUser, getRules, updateRules } from "../api/auth";
import { formatDateTimeBg } from "../utils/dateTime";

// Fired after a student confirms the rules so the reminder bar in the menu disappears.
export const RULES_UPDATED_EVENT = "uktc:rules-updated";

const errorText = (error, fallback) => error?.data?.message || error?.message || fallback;
const token = () => localStorage.getItem("token");

const Rules = () => {
  const navigate = useNavigate();
  const [user, setUser] = useState(null);
  const [rules, setRules] = useState(null);
  const [editing, setEditing] = useState(false);
  const [draft, setDraft] = useState("");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [showMissing, setShowMissing] = useState(false);

  useEffect(() => {
    if (!token()) {
      navigate("/login");
      return;
    }
    Promise.all([getCurrentUser(token()), getRules(token())])
      .then(([currentUser, data]) => {
        if (!currentUser) {
          navigate("/login");
          return;
        }
        setUser(currentUser);
        setRules(data);
        if (currentUser.role === "admin" && !data?.id) setEditing(true);
      })
      .catch((err) => (err?.status === 401 ? navigate("/login") : setError(errorText(err, "Грешка при зареждане."))));
  }, [navigate]);

  const isAdmin = user?.role === "admin";
  const isStudent = user?.role === "student";
  const isStaff = isAdmin || user?.role === "counselor";

  const save = async () => {
    if (!draft.trim()) return setError("Правилата не може да са празни.");
    if (rules?.id && !window.confirm("Всички ученици ще трябва да потвърдят новата версия. Продължаваш ли?")) return;
    setBusy(true);
    setError("");
    try {
      setRules(await updateRules(token(), draft));
      setEditing(false);
      setMessage("Правилата са публикувани.");
    } catch (err) {
      setError(errorText(err, "Правилата не бяха записани."));
    } finally {
      setBusy(false);
    }
  };

  const acknowledge = async () => {
    setBusy(true);
    setError("");
    try {
      setRules(await acknowledgeRules(token()));
      window.dispatchEvent(new Event(RULES_UPDATED_EVENT));
      setMessage("Благодарим! Потвърждението е записано.");
    } catch (err) {
      setError(errorText(err, "Грешка."));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="min-h-screen bg-slate-50">
      <div className="mx-auto max-w-3xl space-y-5 px-4 py-6 sm:py-8">
        <div className="flex items-start justify-between gap-2">
          <div>
            <h1 className="flex items-center gap-2 text-xl font-bold text-gray-900">
              <FaBook className="text-[#791c1c]" /> Правила на общежитието
            </h1>
            {rules?.id && (
              <p className="text-sm text-gray-500">
                Последна промяна: {formatDateTimeBg(rules.updated_at, { month: "short" })}
                {rules.updated_by_name ? ` · ${rules.updated_by_name}` : ""}
              </p>
            )}
          </div>
          {isAdmin && rules?.id && !editing && (
            <button
              type="button"
              onClick={() => {
                setDraft(rules.body || "");
                setEditing(true);
                setMessage("");
              }}
              className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50"
            >
              Редактирай
            </button>
          )}
        </div>

        {message && <div className="rounded-xl border border-green-200 bg-green-50 px-4 py-3 text-sm text-green-800">{message}</div>}
        {error && <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>}

        {!user || !rules ? (
          !error && <div className="py-12 text-center text-slate-400">Зареждане...</div>
        ) : editing ? (
          <div className="space-y-3 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <label htmlFor="rules-body" className="block text-sm font-semibold text-gray-600">
              Текст на правилата (всяко правило на нов ред)
            </label>
            <textarea
              id="rules-body"
              rows={16}
              value={draft}
              onChange={(event) => setDraft(event.target.value)}
              placeholder={"1. ...\n2. ...\n3. ..."}
              className="w-full rounded-lg border border-slate-200 px-3 py-2 font-mono text-sm focus:border-[#791c1c] focus:outline-none"
            />
            <div className="flex gap-2">
              {rules.id && (
                <button
                  type="button"
                  onClick={() => setEditing(false)}
                  className="flex-1 rounded-lg border border-slate-200 px-4 py-2.5 font-semibold text-slate-700 hover:bg-slate-50"
                >
                  Отказ
                </button>
              )}
              <button
                type="button"
                onClick={save}
                disabled={busy}
                className="flex-1 rounded-lg bg-[#791c1c] px-4 py-2.5 font-semibold text-white hover:bg-[#5f1616] disabled:opacity-60"
              >
                {busy ? "Публикуване..." : "Публикувай"}
              </button>
            </div>
          </div>
        ) : !rules.id ? (
          <div className="rounded-2xl border border-dashed border-slate-200 bg-white py-10 text-center text-sm text-slate-500">
            Администраторът още не е публикувал правилата.
          </div>
        ) : (
          <>
            <article className="whitespace-pre-wrap rounded-2xl border border-slate-200 bg-white p-5 text-[15px] leading-relaxed text-slate-800 shadow-sm">
              {rules.body}
            </article>

            {isStudent &&
              (rules.acknowledged ? (
                <div className="flex items-center gap-2 rounded-xl border border-green-200 bg-green-50 px-4 py-3 text-sm font-semibold text-green-800">
                  <FaCheck /> Потвърдил/а си, че си прочел/а правилата.
                </div>
              ) : (
                <button
                  type="button"
                  onClick={acknowledge}
                  disabled={busy}
                  className="w-full rounded-2xl bg-[#791c1c] px-4 py-4 text-lg font-bold text-white hover:bg-[#5f1616] disabled:opacity-60"
                >
                  Прочетох и приемам правилата
                </button>
              ))}

            {isStaff && rules.student_count != null && (
              <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                <div className="flex items-baseline justify-between">
                  <span className="text-2xl font-bold text-slate-900">
                    {rules.confirmed_count} / {rules.student_count}
                  </span>
                  <span className="text-sm text-slate-500">ученици потвърдиха</span>
                </div>
                {rules.not_confirmed?.length > 0 && (
                  <>
                    <button
                      type="button"
                      onClick={() => setShowMissing((value) => !value)}
                      className="mt-2 text-sm font-semibold text-[#791c1c] hover:underline"
                    >
                      {showMissing ? "Скрий" : "Покажи"} кой още не е потвърдил ({rules.not_confirmed.length})
                    </button>
                    {showMissing && (
                      <ul className="mt-2 grid gap-1 text-sm text-slate-700 sm:grid-cols-2">
                        {rules.not_confirmed.map((person) => (
                          <li key={person.id}>
                            {person.name}
                            {person.room ? <span className="text-slate-500"> · стая {person.room}</span> : ""}
                          </li>
                        ))}
                      </ul>
                    )}
                  </>
                )}
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
};

export default Rules;
