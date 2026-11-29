// Floor plans of Общежитие 1 (ул. Перуша 4), drawn from the evacuation plans on each floor.
// Every floor has the same shape: a block on the left, then 10 columns of 105 px with a corridor
// in the middle. Apartments (e.g. 217) are split into М (left) and Г (right).

export const PLAN_WIDTH = 1200;
export const PLAN_HEIGHT = 300;
const COL = 105;
const X0 = 150;
const TOP_H = 120;
const BOTTOM_Y = 170;
const BOTTOM_H = 130;

const LEFT_BLOCK = {
  1: { label: "Лафка / барче", sub: "само в учебно време", tone: "shared" },
  2: { label: "Фитнес зала", tone: "service" },
  3: { label: "Зала за аеробика", tone: "service" },
  4: { label: "Тенис на маса", tone: "service" },
};

const pad = (n) => String(n).padStart(2, "0");

export const buildFloor = (floor) => {
  const cells = [];
  const left = LEFT_BLOCK[floor];
  cells.push({ kind: "room", key: "left", x: 0, y: 0, w: X0, h: PLAN_HEIGHT, ...left });

  for (let i = 0; i < 10; i += 1) {
    const x = X0 + i * COL;
    // Top row: склад / кухня / възпитатели spot, then 05, 07 ... 21.
    if (i === 0) {
      const spot =
        floor === 1
          ? { label: "Възпитатели", tone: "staff" }
          : floor === 2
            ? { label: "Кухня", sub: "и пералня", tone: "shared", key: "kitchen" }
            : { label: "Склад", tone: "service" };
      cells.push({ kind: "room", key: spot.key || `top0-${floor}`, x, y: 0, w: COL, h: TOP_H, ...spot });
    } else if (i === 1 && floor === 1) {
      cells.push({ kind: "room", key: "entrance", x, y: 0, w: COL, h: TOP_H, label: "Вход", sub: "на сградата", tone: "exit" });
    } else {
      cells.push({ kind: "apartment", unit: `${floor}${pad(3 + 2 * i)}`, x, y: 0, w: COL, h: TOP_H, top: true });
    }

    // Bottom row: 02, stairs, 04 ... 16, stairs.
    if (i === 0) {
      if (floor === 1) {
        cells.push({ kind: "room", key: "staff2", x, y: BOTTOM_Y, w: COL, h: BOTTOM_H, label: "Възпитатели", tone: "staff" });
      } else {
        cells.push({ kind: "apartment", unit: `${floor}02`, x, y: BOTTOM_Y, w: COL, h: BOTTOM_H, top: false });
      }
    } else if (i === 1) {
      if (floor === 1) {
        cells.push({ kind: "room", key: "staff3", x, y: BOTTOM_Y, w: COL, h: BOTTOM_H, label: "Възпитатели", tone: "staff" });
      } else {
        cells.push({ kind: "stairs", key: `stairs-l-${floor}`, x, y: BOTTOM_Y, w: COL, h: BOTTOM_H });
      }
    } else if (i === 9) {
      cells.push({ kind: "stairs", key: `stairs-r-${floor}`, x, y: BOTTOM_Y, w: COL, h: BOTTOM_H });
    } else {
      cells.push({ kind: "apartment", unit: `${floor}${pad(2 + 2 * i)}`, x, y: BOTTOM_Y, w: COL, h: BOTTOM_H, top: false });
    }
  }
  return cells;
};

export const FLOORS = [1, 2, 3, 4];
export const DORM_ONE_FLOORS = Object.fromEntries(FLOORS.map((floor) => [floor, buildFloor(floor)]));
export const DORM_ONE_UNITS = new Set(
  FLOORS.flatMap((floor) => DORM_ONE_FLOORS[floor].filter((cell) => cell.kind === "apartment").map((cell) => cell.unit))
);
