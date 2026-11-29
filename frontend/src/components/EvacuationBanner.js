import React, { useCallback, useEffect, useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { FaRunning } from "react-icons/fa";
import { getActiveEvacuations, markMyselfOut } from "../api/auth";

export const EVACUATION_UPDATED_EVENT = "uktc:evacuation-updated";

// Red bar on every page while an evacuation is going on. Students can say they are out;
// staff see how many are out and jump to the map.
const EvacuationBanner = ({ token, role }) => {
  const location = useLocation();
  const [active, setActive] = useState([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    if (!token) return;
    try {
      const data = await getActiveEvacuations(token);
      setActive(Array.isArray(data) ? data : []);
    } catch {
      // try again on the next poll
    }
  }, [token]);

  useEffect(() => {
    load();
    const timer = setInterval(load, 15000);
    window.addEventListener(EVACUATION_UPDATED_EVENT, load);
    return () => {
      clearInterval(timer);
      window.removeEventListener(EVACUATION_UPDATED_EVENT, load);
    };
  }, [load]);

  if (active.length === 0) return null;
  const isStudent = role === "student";

  const imOut = async () => {
    setBusy(true);
    setError("");
    try {
      await markMyselfOut(token);
      await load();
    } catch (err) {
      setError(err?.data?.message || "Не успяхме да те отбележим. Кажи на възпитателя.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div role="alert" className="bg-red-600 text-white">
      {active.map((evacuation) => {
        const me = isStudent ? evacuation.students[0] : null;
        return (
          <div key={evacuation.id} className="mx-auto flex max-w-7xl flex-wrap items-center gap-x-4 gap-y-2 px-4 py-2 sm:px-6 lg:px-8">
            <FaRunning className="animate-pulse" aria-hidden="true" />
            <span className="font-extrabold tracking-wide">
              {evacuation.drill ? "УЧЕБНА ЕВАКУАЦИЯ" : "ЕВАКУАЦИЯ"} — Общежитие {evacuation.dormitory}
            </span>
            {isStudent ? (
              <>
                <span className="text-red-100">Напусни сградата по указаните маршрути и иди на сборния пункт.</span>
                <span className="ml-auto">
                  {me?.out ? (
                    <span className="rounded-lg bg-white/20 px-3 py-1 text-sm font-semibold">✓ Отбелязан/а си навън</span>
                  ) : (
                    <button
                      type="button"
                      disabled={busy}
                      onClick={imOut}
                      className="min-h-[40px] rounded-lg bg-white px-4 py-1 text-sm font-bold text-red-700 hover:bg-red-50 disabled:opacity-60"
                    >
                      Навън съм
                    </button>
                  )}
                </span>
                {error && <span className="w-full text-sm text-red-100">{error}</span>}
              </>
            ) : (
              <>
                <span className="text-red-100">
                  Навън: <b className="text-white">{evacuation.out} / {evacuation.total}</b>
                </span>
                {location.pathname !== "/map" && (
                  <Link
                    to="/map"
                    className="ml-auto min-h-[36px] rounded-lg bg-white px-3 py-1 text-sm font-bold text-red-700 hover:bg-red-50"
                  >
                    Към картата
                  </Link>
                )}
              </>
            )}
          </div>
        );
      })}
    </div>
  );
};

export default EvacuationBanner;
