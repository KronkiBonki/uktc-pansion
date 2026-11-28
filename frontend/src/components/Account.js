import React, { useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import { FaCamera, FaDoorOpen, FaEnvelope, FaCalendarAlt, FaShieldAlt, FaTools, FaTrashAlt, FaUserGraduate } from "react-icons/fa";
import { getCurrentUser, removeAvatar, setAvatar } from "../api/auth";
import Avatar, { USER_UPDATED_EVENT } from "./Avatar";
import { fileToSquareAvatar } from "../utils/imageResize";

const ROLE_LABELS = {
  admin: "Администратор",
  counselor: "Възпитател",
  maintenance: "Майстор",
  student: "Ученик",
};

const ROLE_BADGES = {
  admin: "bg-red-100 text-[#791c1c]",
  counselor: "bg-amber-100 text-amber-700",
  maintenance: "bg-teal-100 text-teal-800",
  student: "bg-blue-100 text-blue-700",
};

const Account = () => {
  const [user, setUser] = useState(null);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState({ text: "", type: "" });
  const fileInput = useRef(null);
  const navigate = useNavigate();
  const token = localStorage.getItem("token");

  useEffect(() => {
    if (!token) {
      navigate("/login");
      return;
    }

    getCurrentUser(token)
      .then((currentUser) => {
        if (currentUser) {
          setUser(currentUser);
          return;
        }

        localStorage.removeItem("token");
        navigate("/login");
      })
      .catch(() => {
        localStorage.removeItem("token");
        navigate("/login");
      });
  }, [navigate, token]);

  const applyUser = (nextUser, text) => {
    setUser(nextUser);
    setMessage({ text, type: "success" });
    window.dispatchEvent(new Event(USER_UPDATED_EVENT));
  };

  const handleFile = async (event) => {
    const file = event.target.files?.[0];
    event.target.value = "";
    if (!file) return;
    setBusy(true);
    setMessage({ text: "", type: "" });
    try {
      const image = await fileToSquareAvatar(file);
      const result = await setAvatar(token, image);
      applyUser(result.user, "Снимката е запазена.");
    } catch (error) {
      setMessage({ text: error?.data?.message || error?.message || "Грешка при качване.", type: "error" });
    } finally {
      setBusy(false);
    }
  };

  const handleRemove = async () => {
    setBusy(true);
    setMessage({ text: "", type: "" });
    try {
      const result = await removeAvatar(token);
      applyUser(result.user, "Снимката е премахната.");
    } catch (error) {
      setMessage({ text: error?.data?.message || error?.message || "Грешка при премахване.", type: "error" });
    } finally {
      setBusy(false);
    }
  };

  if (!user) {
    return (
      <div className="min-h-screen bg-slate-50 flex items-center justify-center">
        <div className="text-slate-400 text-sm">Зареждане...</div>
      </div>
    );
  }

  const roleLabel = ROLE_LABELS[user.role] || ROLE_LABELS.student;
  const roleIcon =
    user.role === "admin" ? (
      <FaShieldAlt size={13} />
    ) : user.role === "maintenance" ? (
      <FaTools size={13} />
    ) : (
      <FaUserGraduate size={13} />
    );

  return (
    <div className="min-h-screen bg-slate-50">
      <div className="max-w-lg mx-auto px-4 py-8">
        <div className="bg-white rounded-2xl border border-slate-200 shadow-sm overflow-hidden">
          <div className="bg-[#791c1c] h-32 relative">
            <div className="absolute inset-0 opacity-10 overflow-hidden">
              <div className="absolute -top-8 -right-8 w-40 h-40 rounded-full bg-white" />
              <div className="absolute -bottom-4 -left-4 w-24 h-24 rounded-full bg-white" />
            </div>
          </div>

          <div className="px-6 pb-6">
            {/* relative + z-10 keeps the picture above the red banner it overlaps. */}
            <div className="relative z-10 -mt-12 mb-4 flex items-end justify-between">
              <div className="relative">
                <div className="rounded-2xl border-4 border-white bg-white shadow-lg">
                  <Avatar user={user} className="w-24 h-24 text-3xl" rounded="rounded-xl" />
                </div>
                <button
                  type="button"
                  onClick={() => fileInput.current?.click()}
                  disabled={busy}
                  aria-label="Смени снимката"
                  className="absolute -bottom-2 -right-2 w-9 h-9 rounded-full bg-[#791c1c] text-white border-2 border-white shadow flex items-center justify-center hover:bg-[#5f1616] disabled:opacity-60"
                >
                  <FaCamera size={14} />
                </button>
                <input
                  ref={fileInput}
                  type="file"
                  accept="image/jpeg,image/png,image/webp"
                  onChange={handleFile}
                  className="hidden"
                />
              </div>
              <span className={`mb-1 px-3 py-1 rounded-full text-xs font-semibold ${ROLE_BADGES[user.role] || ROLE_BADGES.student}`}>
                {roleLabel}
              </span>
            </div>

            <h2 className="text-xl font-bold text-gray-900 mb-0.5 break-words">{user.full_name}</h2>
            <p className="text-gray-400 text-sm mb-3 break-all">{user.email}</p>

            <div className="mb-5 flex flex-wrap items-center gap-3 text-sm">
              <button
                type="button"
                onClick={() => fileInput.current?.click()}
                disabled={busy}
                className="font-semibold text-[#791c1c] hover:underline disabled:opacity-60"
              >
                {busy ? "Обработване..." : user.avatar ? "Смени снимката" : "Качи снимка"}
              </button>
              {user.avatar && (
                <button
                  type="button"
                  onClick={handleRemove}
                  disabled={busy}
                  className="inline-flex items-center gap-1 text-slate-500 hover:text-red-600 disabled:opacity-60"
                >
                  <FaTrashAlt size={11} /> Премахни
                </button>
              )}
            </div>

            {message.text && (
              <div
                className={`mb-4 rounded-lg px-3 py-2 text-sm ${
                  message.type === "error" ? "bg-red-50 text-red-700" : "bg-green-50 text-green-700"
                }`}
              >
                {message.text}
              </div>
            )}

            <div className="space-y-1 border-t border-slate-100 pt-5">
              <InfoRow icon={<FaEnvelope size={13} />} label="Имейл адрес" value={user.email} />
              <InfoRow icon={roleIcon} label="Роля в системата" value={roleLabel} />
              <InfoRow
                icon={<FaCalendarAlt size={13} />}
                label="Дата на регистрация"
                value={new Date(user.created_at).toLocaleDateString("bg-BG", {
                  day: "numeric",
                  month: "long",
                  year: "numeric",
                })}
              />
              {user.role === "student" && (
                <InfoRow
                  icon={<FaUserGraduate size={13} />}
                  label="Общежитие"
                  value={user.dormitory ? `Общежитие ${user.dormitory}` : "Няма избрано"}
                />
              )}
              {user.role === "counselor" && (
                <InfoRow
                  icon={<FaUserGraduate size={13} />}
                  label="Днес дежури в"
                  value={user.dormitory ? `Общежитие ${user.dormitory}` : "И двете общежития"}
                />
              )}
              {user.role === "student" && (
                <InfoRow
                  icon={<FaDoorOpen size={13} />}
                  label="Стая"
                  value={user.room ? `Стая ${user.room}` : "Не е въведена (въвежда се от администратора)"}
                />
              )}
            </div>
          </div>
        </div>

        <button
          onClick={() => navigate(-1)}
          className="mt-4 w-full py-3 text-sm font-medium text-slate-500 hover:text-slate-700 transition-colors"
        >
          ← Назад
        </button>
      </div>
    </div>
  );
};

const InfoRow = ({ icon, label, value }) => (
  <div className="flex items-center gap-3 py-3 border-b border-slate-50 last:border-0">
    <div className="w-9 h-9 rounded-xl bg-slate-100 flex items-center justify-center text-slate-400 flex-shrink-0">
      {icon}
    </div>
    <div className="min-w-0">
      <p className="text-xs text-gray-400 leading-none mb-0.5">{label}</p>
      <p className="text-sm font-medium text-gray-800 truncate">{value}</p>
    </div>
  </div>
);

export default Account;
