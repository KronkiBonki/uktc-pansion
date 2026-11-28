import React, { useState } from "react";
import { setDuty } from "../api/auth";
import { USER_UPDATED_EVENT } from "./Avatar";

const OPTIONS = [
  { value: "1", label: "Общежитие 1" },
  { value: "2", label: "Общежитие 2" },
  { value: "both", label: "И двете" },
];

export const dutyLabel = (dormitory) => (dormitory ? `Общежитие ${dormitory}` : "И двете общежития");

// Counselors pick where they are on duty today; lists, emails and announcements follow this choice.
const DutySwitch = ({ user, onChange }) => {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const current = user?.dormitory || "both";

  const choose = async (value) => {
    if (value === current || busy) return;
    const token = localStorage.getItem("token");
    setBusy(true);
    setError("");
    try {
      const result = await setDuty(token, value);
      window.dispatchEvent(new Event(USER_UPDATED_EVENT));
      if (onChange) await onChange(result.user);
    } catch (err) {
      setError(err?.data?.message || err?.message || "Грешка при смяна на общежитието.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="rounded-2xl border border-amber-200 bg-amber-50 px-4 py-3 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
      <div>
        <div className="text-sm font-semibold text-amber-900">Днес дежуря в</div>
        <div className="text-xs text-amber-800">Виждате ученици, заявки и имейли само за избраното общежитие.</div>
      </div>
      <div className="flex gap-2" role="group" aria-label="Днес дежуря в">
        {OPTIONS.map((option) => (
          <button
            key={option.value}
            type="button"
            aria-pressed={current === option.value}
            disabled={busy}
            onClick={() => choose(option.value)}
            className={`rounded-lg border-2 px-3 py-2 text-sm font-semibold disabled:opacity-60 ${
              current === option.value
                ? "border-[#791c1c] bg-white text-[#791c1c]"
                : "border-amber-200 bg-amber-50 text-amber-900 hover:border-amber-300"
            }`}
          >
            {option.label}
          </button>
        ))}
      </div>
      {error && <p className="text-sm text-red-700">{error}</p>}
    </div>
  );
};

export default DutySwitch;
