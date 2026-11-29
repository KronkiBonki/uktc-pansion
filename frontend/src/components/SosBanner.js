import React, { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { FaLifeRing } from "react-icons/fa";
import { acknowledgeSos, getActiveSos } from "../api/auth";
import { formatTimeBg } from "../utils/dateTime";
import { SOS_UPDATED_EVENT, sosCategoryLabel, sosStudentLine } from "./Sos";

const POLL_MS = 15000;

// Red bar under the top menu for counselors on duty and admins whenever a student needs help.
// It checks every 15 seconds, so an alert shows up on whatever page staff have open.
const SosBanner = ({ token }) => {
  const [alerts, setAlerts] = useState([]);
  const [busyId, setBusyId] = useState(null);

  const load = useCallback(async () => {
    if (!token) return;
    try {
      const data = await getActiveSos(token);
      setAlerts(Array.isArray(data) ? data : []);
    } catch {
      // A failed poll should never break the page; the next one will try again.
    }
  }, [token]);

  useEffect(() => {
    load();
    const timer = setInterval(load, POLL_MS);
    window.addEventListener(SOS_UPDATED_EVENT, load);
    return () => {
      clearInterval(timer);
      window.removeEventListener(SOS_UPDATED_EVENT, load);
    };
  }, [load]);

  const open = alerts.filter((alert) => alert.status === "open");

  // Make the browser tab stand out while someone is waiting for help.
  useEffect(() => {
    const original = document.title;
    if (open.length > 0) document.title = `(${open.length}) SOS — ${original.replace(/^\(\d+\) SOS — /, "")}`;
    return () => {
      document.title = original.replace(/^\(\d+\) SOS — /, "");
    };
  }, [open.length]);

  if (open.length === 0) return null;

  const acknowledge = async (id) => {
    setBusyId(id);
    try {
      await acknowledgeSos(token, id);
      window.dispatchEvent(new Event(SOS_UPDATED_EVENT));
      await load();
    } catch {
      await load();
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div role="alert" className="bg-red-600 text-white">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-2 space-y-2">
        {open.map((alert) => (
          <div key={alert.id} className="flex flex-wrap items-center gap-x-3 gap-y-2">
            <FaLifeRing className="animate-pulse" aria-hidden="true" />
            <span className="font-bold">SOS: {sosStudentLine(alert)}</span>
            <span className="text-red-100">
              {sosCategoryLabel(alert.category)}
              {alert.message ? ` — „${alert.message}“` : ""} · {formatTimeBg(alert.created_at)}
            </span>
            <span className="ml-auto flex gap-2">
              <button
                type="button"
                disabled={busyId === alert.id}
                onClick={() => acknowledge(alert.id)}
                className="rounded-lg bg-white px-3 py-1 text-sm font-bold text-red-700 hover:bg-red-50 disabled:opacity-60"
              >
                Идвам
              </button>
              <Link to="/sos" className="rounded-lg border border-white/60 px-3 py-1 text-sm font-semibold text-white hover:bg-white/10">
                Виж
              </Link>
            </span>
          </div>
        ))}
      </div>
    </div>
  );
};

export default SosBanner;
