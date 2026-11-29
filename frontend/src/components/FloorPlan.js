import React from "react";
import { PLAN_HEIGHT, PLAN_WIDTH } from "../utils/dormLayout";

const ROOM_TONES = {
  service: { fill: "#e2e8f0", text: "#475569" },
  shared: { fill: "#fef3c7", text: "#92400e" },
  staff: { fill: "#dbeafe", text: "#1e3a8a" },
  exit: { fill: "#d1fae5", text: "#065f46" },
};

// One floor of the dorm. `look(unit)` returns { fill, text, badge, badgeColor, pulse, label } for an
// apartment; `roomInfo` can add a live line to a named room (e.g. the kitchen).
const FloorPlan = ({ floor, cells, look, onSelect, selected, roomInfo = {} }) => {
  const handleKey = (event, unit) => {
    if (event.key === "Enter" || event.key === " ") {
      event.preventDefault();
      onSelect(unit);
    }
  };

  return (
    <svg
      viewBox={`-4 -4 ${PLAN_WIDTH + 8} ${PLAN_HEIGHT + 8}`}
      width="100%"
      role="group"
      aria-label={`План на етаж ${floor}`}
      style={{ display: "block" }}
    >
      <rect x="0" y="0" width={PLAN_WIDTH} height={PLAN_HEIGHT} fill="#f8fafc" stroke="#0f172a" strokeWidth="3" />
      <rect x="150" y="120" width="1050" height="50" fill="#ffffff" />
      <text x="680" y="150" textAnchor="middle" fontSize="12" fill="#94a3b8" letterSpacing="3">
        КОРИДОР
      </text>

      {cells.map((cell) => {
        if (cell.kind === "stairs") {
          return (
            <g key={cell.key} aria-hidden="true">
              <rect x={cell.x} y={cell.y} width={cell.w} height={cell.h} fill="#f1f5f9" stroke="#0f172a" strokeWidth="2" />
              {Array.from({ length: 8 }, (_, k) => (
                <line key={k} x1={cell.x + 18 + k * 9} y1={cell.y + 45} x2={cell.x + 18 + k * 9} y2={cell.y + 75} stroke="#475569" strokeWidth="2" />
              ))}
              <text x={cell.x + cell.w / 2} y={cell.y + cell.h - 25} textAnchor="middle" fontSize="12" fontWeight="600" fill="#047857">
                Стълбище
              </text>
            </g>
          );
        }

        if (cell.kind === "room") {
          const tone = ROOM_TONES[cell.tone] || ROOM_TONES.service;
          const extra = [].concat(roomInfo[cell.key] || []);
          const lines = [cell.label, ...(extra.length ? [] : [cell.sub]), ...extra].filter(Boolean);
          const startY = cell.y + cell.h / 2 - (lines.length - 1) * 8 + 4;
          return (
            <g key={cell.key}>
              <rect x={cell.x} y={cell.y} width={cell.w} height={cell.h} fill={tone.fill} stroke="#0f172a" strokeWidth="2" />
              {lines.map((line, index) => (
                <text
                  key={line + index}
                  x={cell.x + cell.w / 2}
                  y={startY + index * 16}
                  textAnchor="middle"
                  fontSize={index === 0 ? 13 : 11}
                  fontWeight={index === 0 || extra.includes(line) ? 700 : 400}
                  fill={index > 0 && extra.includes(line) ? "#b45309" : tone.text}
                >
                  {line}
                </text>
              ))}
            </g>
          );
        }

        const style = look(cell.unit);
        const isSelected = selected === cell.unit;
        const doorY = cell.top ? cell.y + cell.h : cell.y;
        const letterY = cell.top ? cell.y + cell.h - 12 : cell.y + 20;
        return (
          <g
            key={cell.unit}
            role="button"
            tabIndex={0}
            aria-label={`Апартамент ${cell.unit}${style.label ? `: ${style.label}` : ""}`}
            onClick={() => onSelect(cell.unit)}
            onKeyDown={(event) => handleKey(event, cell.unit)}
            style={{ cursor: "pointer", outline: "none" }}
            className={style.pulse ? "animate-pulse" : ""}
          >
            <rect
              x={cell.x}
              y={cell.y}
              width={cell.w}
              height={cell.h}
              fill={style.fill}
              stroke={isSelected ? "#791c1c" : "#0f172a"}
              strokeWidth={isSelected ? 5 : 2}
            />
            <line x1={cell.x + cell.w / 2} y1={cell.y} x2={cell.x + cell.w / 2} y2={cell.y + cell.h} stroke="#94a3b8" strokeWidth="1.5" strokeDasharray="4 3" />
            <line x1={cell.x + cell.w / 2 - 14} y1={doorY} x2={cell.x + cell.w / 2 + 14} y2={doorY} stroke={style.fill} strokeWidth="4" />
            <text x={cell.x + cell.w / 4} y={letterY} textAnchor="middle" fontSize="11" fill="#475569">
              М
            </text>
            <text x={cell.x + (3 * cell.w) / 4} y={letterY} textAnchor="middle" fontSize="11" fill="#475569">
              Г
            </text>
            <text
              x={cell.x + cell.w / 2}
              y={cell.y + cell.h / 2 + (cell.top ? -6 : 6)}
              textAnchor="middle"
              fontSize="16"
              fontWeight="700"
              fill={style.text}
            >
              {cell.unit}
            </text>
            {style.caption && (
              <text
                x={cell.x + cell.w / 2}
                y={cell.y + cell.h / 2 + (cell.top ? 12 : 24)}
                textAnchor="middle"
                fontSize="11"
                fontWeight="600"
                fill={style.text}
              >
                {style.caption}
              </text>
            )}
            {style.badge != null && (
              <g>
                <circle cx={cell.x + cell.w - 15} cy={cell.top ? cell.y + 15 : cell.y + cell.h - 15} r="11" fill={style.badgeColor || "#dc2626"} />
                <text
                  x={cell.x + cell.w - 15}
                  y={(cell.top ? cell.y + 15 : cell.y + cell.h - 15) + 4}
                  textAnchor="middle"
                  fontSize="11"
                  fontWeight="700"
                  fill="#ffffff"
                >
                  {style.badge}
                </text>
              </g>
            )}
          </g>
        );
      })}
    </svg>
  );
};

export default FloorPlan;
