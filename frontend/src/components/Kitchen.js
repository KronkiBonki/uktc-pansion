import React, { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { FaBlender, FaFire, FaTshirt } from "react-icons/fa";
import { createKitchenRequest, getKitchen, kitchenRequestAction, releaseKitchenDevice } from "../api/auth";
import { formatDateTimeBg, formatTimeBg } from "../utils/dateTime";

// Every device in the shared kitchen/laundry room, with its automatic time limit (for the hint text).
export const DEVICES = [
  { value: "stove1", label: "Котлон 1", group: "cooking", limit: "2 ч" },
  { value: "stove2", label: "Котлон 2", group: "cooking", limit: "2 ч" },
  { value: "stove3", label: "Котлон 3", group: "cooking", limit: "2 ч" },
  { value: "stove4", label: "Котлон 4", group: "cooking", limit: "2 ч" },
  { value: "oven", label: "Фурна", group: "cooking", limit: "4 ч" },
  { value: "microwave", label: "Микровълнова", group: "cooking", limit: "10 мин" },
  { value: "washer1", label: "Пералня 1", group: "laundry", limit: "3 ч" },
  { value: "washer2", label: "Пералня 2", group: "laundry", limit: "3 ч" },
  { value: "washer3", label: "Пералня 3", group: "laundry", limit: "3 ч" },
  { value: "dryer", label: "Сушилня", group: "laundry", limit: "3 ч" },
];

const GROUPS = [
  { value: "cooking", label: "Кухня", icon: FaFire },
  { value: "laundry", label: "Пералня", icon: FaTshirt },
];

const STATUS = {
  pending: { label: "Чака одобрение", className: "bg-amber-100 text-amber-800" },
  approved: { label: "Одобрено", className: "bg-green-100 text-green-800" },
  rejected: { label: "Отказано", className: "bg-red-100 text-red-700" },
  finished: { label: "Приключено", className: "bg-slate-200 text-slate-700" },
  cancelled: { label: "Отменено", className: "bg-slate-200 text-slate-700" },
};

const deviceLabel = (value) => DEVICES.find((d) => d.value === value)?.label || value;
const errorText = (error, fallback) => error?.data?.message || error?.message || fallback;

// An approved request whose devices have all timed out is shown as finished.
const statusOf = (request) => (request.status === "approved" && !request.in_use ? "finished" : request.status);

const StatusBadge = ({ request }) => {
  const config = STATUS[statusOf(request)] || STATUS.pending;
  return <span className={`rounded-full px-2.5 py-1 text-xs font-semibold ${config.className}`}>{config.label}</span>;
};

const studentLine = (person) =>
  [
    person.student_name,
    person.student_room ? `Стая ${person.student_room}` : null,
    person.student_dormitory ? `Общ. ${person.student_dormitory}` : null,
  ]
    .filter(Boolean)
    .join(" · ");

/** Board of all 10 devices, grouped into kitchen and laundry: free (green) or taken (red). */
const DeviceBoard = ({ devices, staffView, onRelease, busyKey }) => (
  <div className="space-y-4">
    {GROUPS.map((group) => {
      const Icon = group.icon;
      return (
        <div key={group.value} className="space-y-2">
          <h3 className="flex items-center gap-2 text-sm font-semibold text-slate-600">
            <Icon aria-hidden="true" /> {group.label}
          </h3>
          <div className="grid grid-cols-2 gap-2 sm:grid-cols-3 lg:grid-cols-6">
            {devices
              .filter((state) => state.group === group.value)
              .map((state) => (
                <div
                  key={state.device}
                  className={`rounded-xl border p-3 ${state.used_by ? "border-red-200 bg-red-50" : "border-green-200 bg-green-50"}`}
                >
                  <div className="text-sm font-bold text-slate-900">{deviceLabel(state.device)}</div>
                  {state.used_by ? (
                    <div className="mt-0.5 space-y-0.5 text-xs text-red-800">
                      <div className="font-semibold">Зает</div>
                      {staffView && <div>{studentLine(state.used_by)}</div>}
                      {state.until && <div>до ~{formatTimeBg(state.until)}</div>}
                      {staffView && (
                        <button
                          type="button"
                          disabled={busyKey === `${state.used_by.request_id}|${state.device}`}
                          onClick={() => onRelease(state.used_by.request_id, state.device)}
                          className="mt-1 rounded-md border border-red-200 bg-white px-2 py-0.5 font-semibold text-red-700 hover:bg-red-100 disabled:opacity-60"
                        >
                          Освободи
                        </button>
                      )}
                    </div>
                  ) : (
                    <div className="mt-0.5 text-xs font-semibold text-green-800">Свободен</div>
                  )}
                </div>
              ))}
          </div>
        </div>
      );
    })}
  </div>
);

/** One request with its devices; approved devices can be freed one by one or all at once. */
const RequestCard = ({ request, showStudent, actions, onRelease, busyKey }) => (
  <div className="rounded-2xl border border-slate-200 bg-white p-4 space-y-2">
    <div className="flex flex-wrap items-center justify-between gap-2">
      <span className="font-semibold text-slate-900">
        {showStudent ? studentLine(request) : formatDateTimeBg(request.created_at, { month: "short" })}
      </span>
      <StatusBadge request={request} />
    </div>
    <div className="flex flex-wrap gap-2">
      {request.devices.map((item) => {
        const canRelease = onRelease && request.status === "approved" && item.in_use;
        return (
          <span
            key={item.device}
            className={`inline-flex items-center gap-1.5 rounded-lg border px-2 py-1 text-xs ${
              item.in_use ? "border-green-200 bg-green-50 text-green-900" : "border-slate-200 bg-slate-50 text-slate-600"
            }`}
          >
            {deviceLabel(item.device)}
            {item.in_use && item.release_at && <span className="opacity-70">до ~{formatTimeBg(item.release_at)}</span>}
            {request.status === "approved" && !item.in_use && <span className="opacity-70">свободен</span>}
            {canRelease && (
              <button
                type="button"
                disabled={busyKey === `${request.id}|${item.device}`}
                onClick={() => onRelease(request.id, item.device)}
                className="rounded border border-green-300 bg-white px-1.5 font-semibold text-green-800 hover:bg-green-100 disabled:opacity-60"
              >
                Освободи
              </button>
            )}
          </span>
        );
      })}
    </div>
    {request.note && <div className="text-sm text-slate-500">„{request.note}“</div>}
    {actions}
  </div>
);

const useActions = (reload) => {
  const [busyKey, setBusyKey] = useState("");
  const [message, setMessage] = useState({ text: "", type: "" });

  const run = async (key, fn) => {
    setBusyKey(key);
    setMessage({ text: "", type: "" });
    try {
      const result = await fn();
      if (result?.message) setMessage({ text: result.message, type: "success" });
      await reload();
      return true;
    } catch (error) {
      setMessage({ text: errorText(error, "Грешка."), type: "error" });
      return false;
    } finally {
      setBusyKey("");
    }
  };

  return { busyKey, message, setMessage, run };
};

const Message = ({ message }) =>
  message.text ? (
    <div
      className={`rounded-xl px-4 py-3 text-sm border ${
        message.type === "error" ? "bg-red-50 text-red-700 border-red-200" : "bg-green-50 text-green-700 border-green-200"
      }`}
    >
      {message.text}
    </div>
  ) : null;

const StudentView = ({ data, reload }) => {
  const [selected, setSelected] = useState([]);
  const [note, setNote] = useState("");
  const { busyKey, message, setMessage, run } = useActions(reload);
  const token = localStorage.getItem("token");

  const taken = new Set(data.devices.filter((state) => state.used_by).map((state) => state.device));
  const open = data.mine.filter((request) => request.status === "pending" || (request.status === "approved" && request.in_use));
  const past = data.mine.filter((request) => !open.includes(request));

  const toggle = (value) =>
    setSelected((current) => (current.includes(value) ? current.filter((v) => v !== value) : [...current, value]));

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (selected.length === 0) {
      setMessage({ text: "Изберете поне един уред или машина.", type: "error" });
      return;
    }
    const ok = await run("create", () =>
      createKitchenRequest(token, { devices: selected, note: note.trim() || null })
    );
    if (ok) {
      setSelected([]);
      setNote("");
    }
  };

  const release = (requestId, device) =>
    run(`${requestId}|${device}`, () => releaseKitchenDevice(token, requestId, device));

  return (
    <div className="space-y-5">
      <section className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5 shadow-sm space-y-3">
        <h2 className="font-bold text-slate-900">Какво е свободно сега</h2>
        <DeviceBoard devices={data.devices} staffView={false} />
      </section>

      <Message message={message} />

      {open.length > 0 && (
        <section className="space-y-3">
          <h2 className="font-bold text-slate-900">Активни заявки</h2>
          {open.map((request) => (
            <RequestCard
              key={request.id}
              request={request}
              onRelease={release}
              busyKey={busyKey}
              actions={
                request.status === "pending" ? (
                  <button
                    type="button"
                    disabled={busyKey === `cancel-${request.id}`}
                    onClick={() => run(`cancel-${request.id}`, () => kitchenRequestAction(token, request.id, "cancel"))}
                    className="rounded-lg border-2 border-slate-300 px-3 py-1.5 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-60"
                  >
                    Отмени заявката
                  </button>
                ) : (
                  <div className="flex flex-wrap items-center gap-3">
                    <button
                      type="button"
                      disabled={busyKey === `finish-${request.id}`}
                      onClick={() => run(`finish-${request.id}`, () => kitchenRequestAction(token, request.id, "finish"))}
                      className="rounded-lg bg-green-700 px-3 py-1.5 text-sm font-semibold text-white hover:bg-green-800 disabled:opacity-60"
                    >
                      Приключих всичко
                    </button>
                    <span className="text-xs text-slate-500">Одобрено от {request.reviewed_by_name || "персонала"}</span>
                  </div>
                )
              }
            />
          ))}
        </section>
      )}

      <form onSubmit={handleSubmit} className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5 shadow-sm space-y-4">
        <div>
          <h2 className="font-bold text-slate-900">Нова заявка</h2>
          <p className="text-sm text-slate-500">
            Изберете всичко, което ще ползвате — може няколко наведнъж (напр. фурна + котлон + пералня).
          </p>
        </div>
        {GROUPS.map((group) => (
          <fieldset key={group.value}>
            <legend className="mb-2 text-sm font-semibold text-gray-600">{group.label}</legend>
            <div className="grid grid-cols-2 gap-2 sm:grid-cols-3 lg:grid-cols-6">
              {DEVICES.filter((device) => device.group === group.value).map((device) => {
                const isTaken = taken.has(device.value);
                const isSelected = selected.includes(device.value);
                return (
                  <button
                    key={device.value}
                    type="button"
                    disabled={isTaken}
                    aria-pressed={isSelected}
                    onClick={() => toggle(device.value)}
                    className={`rounded-lg border-2 px-2 py-2 text-sm font-semibold disabled:cursor-not-allowed disabled:opacity-50 ${
                      isSelected ? "border-[#791c1c] bg-red-50 text-[#791c1c]" : "border-slate-200 text-slate-600 hover:border-slate-300"
                    }`}
                  >
                    {isSelected ? "✓ " : ""}
                    {device.label}
                    <span className="block text-xs font-normal opacity-70">{isTaken ? "зает" : `до ${device.limit}`}</span>
                  </button>
                );
              })}
            </div>
          </fieldset>
        ))}
        <div>
          <label htmlFor="kitchen-note" className="mb-1 block text-sm font-semibold text-gray-600">
            Бележка <span className="font-normal text-gray-400">(по желание)</span>
          </label>
          <input
            id="kitchen-note"
            maxLength={200}
            value={note}
            onChange={(event) => setNote(event.target.value)}
            placeholder="напр. пека пиле, пържа скариди, пера второ пране"
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-[#791c1c] focus:outline-none"
          />
        </div>
        <button
          type="submit"
          disabled={busyKey === "create"}
          className="w-full rounded-lg bg-[#791c1c] px-4 py-2.5 text-sm font-semibold text-white hover:bg-[#5f1616] disabled:opacity-60"
        >
          {busyKey === "create" ? "Изпращане..." : `Изпрати заявка${selected.length ? ` (${selected.length})` : ""}`}
        </button>
      </form>

      {past.length > 0 && (
        <section className="space-y-2">
          <h2 className="font-bold text-slate-900">Днешни заявки</h2>
          {past.map((request) => (
            <RequestCard key={request.id} request={request} />
          ))}
        </section>
      )}
    </div>
  );
};

const StaffView = ({ data, reload }) => {
  const { busyKey, message, run } = useActions(reload);
  const token = localStorage.getItem("token");

  const release = (requestId, device) =>
    run(`${requestId}|${device}`, () => releaseKitchenDevice(token, requestId, device));

  return (
    <div className="space-y-5">
      <Message message={message} />

      <section className="space-y-3">
        <h2 className="font-bold text-slate-900">Чакащи заявки ({data.pending.length})</h2>
        {!data.can_review && (
          <div className="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900">
            Кухнята е в сградата на Общежитие 1 — заявките се одобряват от възпитател, който дежури там.
          </div>
        )}
        {data.pending.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-slate-200 bg-white py-8 text-center text-sm text-slate-400">
            Няма чакащи заявки.
          </div>
        ) : (
          <div className="grid gap-3 md:grid-cols-2">
            {data.pending.map((request) => (
              <RequestCard
                key={request.id}
                request={request}
                showStudent
                actions={
                  data.can_review && (
                    <div className="flex gap-2">
                      <button
                        type="button"
                        disabled={busyKey === `review-${request.id}`}
                        onClick={() => run(`review-${request.id}`, () => kitchenRequestAction(token, request.id, "approve"))}
                        className="rounded-lg bg-green-700 px-3 py-1.5 text-sm font-semibold text-white hover:bg-green-800 disabled:opacity-60"
                      >
                        Одобри
                      </button>
                      <button
                        type="button"
                        disabled={busyKey === `review-${request.id}`}
                        onClick={() => run(`review-${request.id}`, () => kitchenRequestAction(token, request.id, "reject"))}
                        className="rounded-lg border-2 border-slate-300 bg-white px-3 py-1.5 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-60"
                      >
                        Откажи
                      </button>
                    </div>
                  )
                }
              />
            ))}
          </div>
        )}
      </section>

      <section className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5 shadow-sm space-y-3">
        <h2 className="font-bold text-slate-900">Уреди и машини</h2>
        <DeviceBoard devices={data.devices} staffView onRelease={release} busyKey={busyKey} />
      </section>

      <section className="space-y-3">
        <h2 className="font-bold text-slate-900">В кухнята сега ({data.active.length})</h2>
        {data.active.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-slate-200 bg-white py-6 text-center text-sm text-slate-400">
            Никой не ползва кухнята в момента.
          </div>
        ) : (
          <div className="grid gap-3 md:grid-cols-2">
            {data.active.map((request) => (
              <RequestCard
                key={request.id}
                request={request}
                showStudent
                onRelease={release}
                busyKey={busyKey}
                actions={
                  <button
                    type="button"
                    disabled={busyKey === `finish-${request.id}`}
                    onClick={() => run(`finish-${request.id}`, () => kitchenRequestAction(token, request.id, "finish"))}
                    className="rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-60"
                  >
                    Освободи всичко
                  </button>
                }
              />
            ))}
          </div>
        )}
      </section>
    </div>
  );
};

const Kitchen = () => {
  const navigate = useNavigate();
  const [data, setData] = useState(null);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    const token = localStorage.getItem("token");
    if (!token) {
      navigate("/login");
      return;
    }
    try {
      setData(await getKitchen(token));
      setError("");
    } catch (err) {
      if (err?.status === 401) {
        navigate("/login");
        return;
      }
      setError(errorText(err, "Грешка при зареждане."));
    }
  }, [navigate]);

  useEffect(() => {
    load();
    // Devices change while the page is open, so refresh every 30 seconds.
    const timer = setInterval(load, 30000);
    return () => clearInterval(timer);
  }, [load]);

  return (
    <div className="min-h-screen bg-slate-50">
      <div className="max-w-5xl mx-auto px-4 py-6 sm:py-8 space-y-5">
        <div>
          <h1 className="text-xl font-bold text-gray-900 flex items-center gap-2">
            <FaBlender className="text-[#791c1c]" /> Кухня и пералня
          </h1>
          <p className="text-gray-500 text-sm">
            {data?.staff_view
              ? "Общата кухня в Общежитие 1: одобрявай заявки и следи уредите"
              : "Поискай котлон, фурна, микровълнова, пералня или сушилня — може няколко наведнъж"}
          </p>
        </div>
        {error && <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>}
        {!data ? (
          <div className="py-12 text-center text-slate-400">Зареждане...</div>
        ) : data.staff_view ? (
          <StaffView data={data} reload={load} />
        ) : (
          <StudentView data={data} reload={load} />
        )}
      </div>
    </div>
  );
};

export default Kitchen;
