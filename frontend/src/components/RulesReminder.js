import React, { useCallback, useEffect, useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { FaBook } from "react-icons/fa";
import { getRules } from "../api/auth";
import { RULES_UPDATED_EVENT } from "./Rules";

// Amber bar under the menu for students who have not confirmed the current dorm rules yet.
const RulesReminder = ({ token }) => {
  const location = useLocation();
  const [pending, setPending] = useState(false);

  const load = useCallback(() => {
    if (!token) return;
    getRules(token)
      .then((rules) => setPending(Boolean(rules?.id) && !rules.acknowledged))
      .catch(() => setPending(false));
  }, [token]);

  useEffect(() => {
    load();
    window.addEventListener(RULES_UPDATED_EVENT, load);
    return () => window.removeEventListener(RULES_UPDATED_EVENT, load);
  }, [load]);

  if (!pending || location.pathname === "/rules") return null;

  return (
    <div className="bg-amber-400 text-[#4a1010]">
      <div className="mx-auto flex max-w-7xl flex-wrap items-center gap-2 px-4 py-2 text-sm sm:px-6 lg:px-8">
        <FaBook aria-hidden="true" />
        <span className="font-semibold">Има нови правила на общежитието.</span>
        <Link to="/rules" className="ml-auto rounded-lg bg-white/80 px-3 py-1 font-bold hover:bg-white">
          Прочети и потвърди
        </Link>
      </div>
    </div>
  );
};

export default RulesReminder;
