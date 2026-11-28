import React from "react";

// Fired after the logged-in user changes (e.g. new profile picture) so the top menu reloads it.
export const USER_UPDATED_EVENT = "uktc:user-updated";

// Two letters from the name, e.g. "Konstantin Naydenov" -> "KN".
export const initialsOf = (name) => {
  const parts = (name || "").trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return "?";
  const first = parts[0].charAt(0);
  const last = parts.length > 1 ? parts[parts.length - 1].charAt(0) : "";
  return `${first}${last}`.toUpperCase();
};

// Profile picture, or the user's initials when there is none.
const Avatar = ({ user, className = "w-9 h-9 text-sm", rounded = "rounded-full" }) => {
  if (user?.avatar) {
    return (
      <img
        src={user.avatar}
        alt={`Снимка на ${user.full_name || "потребител"}`}
        className={`${className} ${rounded} object-cover flex-shrink-0`}
      />
    );
  }
  return (
    <div
      aria-hidden="true"
      className={`${className} ${rounded} flex-shrink-0 bg-red-50 text-[#791c1c] font-bold flex items-center justify-center select-none`}
    >
      {initialsOf(user?.full_name)}
    </div>
  );
};

export default Avatar;
