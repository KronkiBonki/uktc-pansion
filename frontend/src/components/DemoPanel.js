import React, { useEffect, useState } from "react";
import { FaFlask } from "react-icons/fa";
import { clearDemo, getDemoStatus, loadDemo } from "../api/auth";

export const DEMO_CHANGED_EVENT = "uktc:demo-changed";

const ROLE = { counselor: "Възпитател", maintenance: "Майстор", student: "Ученик", admin: "Админ" };

/** Admin only: turn demo mode on (load sample data) or off (remove it). */
const DemoPanel = ({ onChanged }) => {
  const [status, setStatus] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    getDemoStatus(localStorage.getItem("token"))
      .then(setStatus)
      .catch(() => setStatus(null));
  }, []);

  if (!status?.allowed) return null;

  const toggle = async () => {
    const turningOn = !status.active;
    const question = turningOn
      ? "Да заредя ли демо данни? Ще се добавят около 40 демо ученици с история за последните 2 седмици. Истинските данни не се променят."
      : "Да изтрия ли всички демо данни? Истинските потребители и данни остават.";
    if (!window.confirm(question)) return;
    setBusy(true);
    setError("");
    try {
      const token = localStorage.getItem("token");
      setStatus(turningOn ? await loadDemo(token) : await clearDemo(token));
      window.dispatchEvent(new Event(DEMO_CHANGED_EVENT));
      onChanged?.();
      // Reload so every card on the page shows the new data straight away.
      window.location.reload();
    } catch (err) {
      setError(err?.data?.message || "Грешка.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <section className="rounded-2xl border border-violet-200 bg-violet-50 p-4 shadow-sm sm:p-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <span className="flex h-10 w-10 items-center justify-center rounded-full bg-violet-100 text-violet-700">
            <FaFlask aria-hidden="true" />
          </span>
          <div>
            <h2 className="font-extrabold text-slate-900">Демо режим</h2>
            <p className="text-sm text-slate-600">
              {status.active ? "Заредени са примерни данни за представяне." : "Зарежда примерни ученици, стаи и история, за да се види как работи системата."}
            </p>
          </div>
        </div>
        <button
          type="button"
          role="switch"
          aria-checked={status.active}
          aria-label="Демо режим"
          disabled={busy}
          onClick={toggle}
          className={`relative h-9 w-16 flex-shrink-0 rounded-full transition-colors disabled:opacity-60 ${status.active ? "bg-violet-600" : "bg-slate-300"}`}
        >
          <span className={`absolute top-1 h-7 w-7 rounded-full bg-white shadow transition-all ${status.active ? "left-8" : "left-1"}`} />
        </button>
      </div>
      {busy && <p className="mt-3 text-sm font-semibold text-violet-800">Моля, изчакай няколко секунди...</p>}
      {error && <p className="mt-3 text-sm text-red-700">{error}</p>}
      {status.active && status.accounts.length > 0 && (
        <div className="mt-4 overflow-x-auto rounded-xl border border-violet-200 bg-white">
          <table className="w-full text-sm">
            <thead className="text-left text-xs text-slate-500">
              <tr>
                <th className="px-3 py-2">Роля</th>
                <th className="px-3 py-2">Име</th>
                <th className="px-3 py-2">Имейл за вход</th>
                <th className="px-3 py-2">Стая</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {status.accounts.map((account) => (
                <tr key={account.email}>
                  <td className="px-3 py-2">{ROLE[account.role] || account.role}{account.dormitory ? ` · общ. ${account.dormitory}` : ""}</td>
                  <td className="px-3 py-2 font-semibold">{account.name}</td>
                  <td className="px-3 py-2 font-mono text-xs">{account.email}</td>
                  <td className="px-3 py-2">{account.room || "–"}</td>
                </tr>
              ))}
            </tbody>
          </table>
          <p className="border-t border-slate-100 px-3 py-2 text-sm">
            Парола за всички демо акаунти: <b className="font-mono">{status.password}</b>
          </p>
        </div>
      )}
    </section>
  );
};

export default DemoPanel;
