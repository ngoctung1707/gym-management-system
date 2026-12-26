// =====================================================================
// Gym DS Builder – Nhóm 11 (Science-base-lifter) – Bước 6: Design System
// Chạy 1 lần trong file "Gym – UI". Plugin sẽ:
//  1) Kiểm tra/bổ sung Variables, Text styles, Effect styles, Grid styles
//  2) Dựng trang "01 Design System": Nguyên tắc, Màu, Chữ, Khoảng cách,
//     Icon và các Component có biến thể (variants) + trạng thái.
// Chạy lại được: các Section do plugin tạo (tên bắt đầu "DS · ") sẽ được
// xoá và dựng lại; mọi thứ khác trong file giữ nguyên.
// =====================================================================

const BV = "Be Vietnam Pro";
const BC = "Barlow Condensed";
const ERR = [];
let V = {};      // name -> Variable
let TS = {};     // name -> TextStyle
let ES = {};     // name -> EffectStyle
let GS = {};     // name -> GridStyle
const ICON = {}; // name -> ComponentNode
const SETS = {}; // name -> ComponentSetNode / ComponentNode
const KEYS = {}; // "Set.Prop" -> property key

// ---------------------------------------------------------------------
// 1. FOUNDATIONS
// ---------------------------------------------------------------------
function hex(h) {
  h = h.replace("#", "");
  return { r: parseInt(h.slice(0, 2), 16) / 255, g: parseInt(h.slice(2, 4), 16) / 255, b: parseInt(h.slice(4, 6), 16) / 255 };
}
function toHex(c) {
  const f = (x) => ("0" + Math.round(x * 255).toString(16)).slice(-2);
  return ("#" + f(c.r) + f(c.g) + f(c.b)).toUpperCase();
}
function uniq(a) { return a.filter((x, i) => a.indexOf(x) === i); }

const PRIM = {
  orange: { 50: "#FFF4ED", 100: "#FFE6D5", 200: "#FFC9A8", 300: "#FFA470", 400: "#FF8547", 500: "#FF6B2C", 600: "#EA580C", 700: "#C2410C", 800: "#9A3412", 900: "#7C2D12" },
  ink: { 0: "#FFFFFF", 50: "#F8FAFC", 100: "#F1F4F8", 200: "#E3E8EF", 300: "#CDD5DF", 400: "#9AA4B2", 500: "#697586", 600: "#4B5565", 700: "#364152", 800: "#202939", 900: "#121926", 950: "#0B1220" },
  green: { 100: "#DCFCE7", 500: "#22C55E", 700: "#15803D", 900: "#14532D" },
  blue: { 100: "#DBEAFE", 500: "#3B82F6", 700: "#1D4ED8", 900: "#1E3A8A" },
  amber: { 100: "#FEF3C7", 500: "#F59E0B", 700: "#B45309", 900: "#78350F" },
  red: { 100: "#FEE2E2", 500: "#EF4444", 700: "#B91C1C", 900: "#7F1D1D" },
  violet: { 100: "#EDE9FE", 500: "#8B5CF6", 700: "#6D28D9", 900: "#4C1D95" }
};
const BG = ["FRAME_FILL", "SHAPE_FILL"], TX = ["TEXT_FILL"], ST = ["STROKE_COLOR"], IC = ["SHAPE_FILL", "STROKE_COLOR"];
// [name, primitive alias, scopes, usage]
const SEM = [
  ["bg/canvas", "ink/50", BG, "Nền màn hình (60%)"],
  ["bg/surface", "ink/0", BG, "Nền thẻ, sheet, bảng"],
  ["bg/surface-muted", "ink/100", BG, "Nền phụ, skeleton, header bảng"],
  ["bg/structure", "ink/950", BG, "Khối cấu trúc (30%): hero, KPI, Kiosk"],
  ["bg/disabled", "ink/100", BG, "Nền thành phần bị vô hiệu"],
  ["text/primary", "ink/950", TX, "Chữ chính"],
  ["text/secondary", "ink/600", TX, "Chữ phụ, mô tả"],
  ["text/tertiary", "ink/500", TX, "Chú thích, placeholder"],
  ["text/on-brand", "ink/950", TX, "Chữ trên nền cam (nút chính)"],
  ["text/inverse", "ink/0", TX, "Chữ trên nền tối"],
  ["text/brand", "orange/700", TX, "Liên kết, nhãn tab đang chọn"],
  ["text/disabled", "ink/400", TX, "Chữ bị vô hiệu"],
  ["text/on-danger", "ink/0", TX, "Chữ trên nút nguy hiểm"],
  ["border/default", "ink/200", ST, "Viền thẻ, ô nhập"],
  ["border/strong", "ink/300", ST, "Viền nút phụ"],
  ["border/focus", "blue/500", ST, "Viền khi focus (bàn phím)"],
  ["border/error", "red/700", ST, "Viền ô nhập lỗi"],
  ["brand/primary", "orange/500", BG.concat(ST), "Nút chính, điểm nhấn (10%)"],
  ["brand/primary-hover", "orange/400", BG, "Hover nút chính (Web)"],
  ["brand/primary-pressed", "orange/600", BG, "Nhấn nút chính"],
  ["brand/subtle", "orange/50", BG, "Nền tab/chip đang chọn"],
  ["icon/default", "ink/700", IC, "Icon thường"],
  ["icon/muted", "ink/400", IC, "Icon trang trí (không mang nghĩa)"],
  ["icon/brand", "orange/600", IC, "Icon đang chọn"],
  ["icon/inverse", "ink/0", IC, "Icon trên nền tối"],
  ["danger/solid", "red/700", BG, "Nút hành động không hoàn tác"],
  ["status/active/fg", "green/700", TX.concat(IC), "Đang hoạt động"],
  ["status/active/bg", "green/100", BG, "Nền trạng thái hoạt động"],
  ["status/upcoming/fg", "blue/700", TX.concat(IC), "Sắp hiệu lực / thông tin"],
  ["status/upcoming/bg", "blue/100", BG, "Nền trạng thái sắp tới"],
  ["status/pending/fg", "amber/700", TX.concat(IC), "Chờ xử lý / sắp hết hạn"],
  ["status/pending/bg", "amber/100", BG, "Nền trạng thái chờ"],
  ["status/expired/fg", "red/700", TX.concat(IC), "Hết hạn / lỗi"],
  ["status/expired/bg", "red/100", BG, "Nền trạng thái hết hạn"],
  ["status/paused/fg", "violet/700", TX.concat(IC), "Bảo lưu"],
  ["status/paused/bg", "violet/100", BG, "Nền trạng thái bảo lưu"],
  ["status/neutral/fg", "ink/600", TX.concat(IC), "Đã dời / trung tính"],
  ["status/neutral/bg", "ink/100", BG, "Nền trạng thái trung tính"],
  ["chart/weight", "orange/500", IC, "Đường cân nặng"],
  ["chart/fat", "blue/500", IC, "Đường % mỡ"],
  ["chart/muscle", "green/500", IC, "Đường khối cơ"],
  ["chart/grid", "ink/200", ST, "Lưới biểu đồ"],
  ["kiosk/bg", "ink/950", BG, "Nền Kiosk (tối, chống chói)"],
  ["kiosk/surface", "ink/900", BG, "Thẻ trên Kiosk"],
  ["kiosk/surface-raised", "ink/800", BG, "Nút phụ Kiosk"],
  ["kiosk/text-primary", "ink/50", TX, "Chữ chính Kiosk"],
  ["kiosk/text-secondary", "ink/300", TX, "Chữ phụ Kiosk"],
  ["kiosk/border", "ink/700", ST, "Viền Kiosk"],
  ["kiosk/success", "green/500", uniq(BG.concat(IC)), "Check-in thành công"],
  ["kiosk/warning", "amber/500", uniq(BG.concat(IC)), "Cảnh báo Kiosk"],
  ["kiosk/error", "red/500", uniq(BG.concat(IC)), "Không nhận diện được"]
];
const DIMS = [].concat(
  [0, 2, 4, 8, 12, 16, 20, 24, 32, 40, 48, 64].map((n) => ["space/" + n, n, ["GAP"]]),
  [["radius/none", 0, ["CORNER_RADIUS"]], ["radius/sm", 6, ["CORNER_RADIUS"]], ["radius/md", 10, ["CORNER_RADIUS"]],
   ["radius/lg", 16, ["CORNER_RADIUS"]], ["radius/xl", 24, ["CORNER_RADIUS"]], ["radius/full", 999, ["CORNER_RADIUS"]],
   ["size/touch-min", 48, ["WIDTH_HEIGHT"]], ["size/touch-kiosk", 72, ["WIDTH_HEIGHT"]], ["size/icon-sm", 16, ["WIDTH_HEIGHT"]],
   ["size/icon-md", 24, ["WIDTH_HEIGHT"]], ["size/icon-lg", 32, ["WIDTH_HEIGHT"]],
   ["border-width/default", 1, ["STROKE_FLOAT"]], ["border-width/focus", 2, ["STROKE_FLOAT"]]]
);
const TEXT_STYLES = [
  ["Metric/XL", BC, "Bold", 72, 76, 0, "ORIGINAL", "Số liệu lớn – Kiosk, KPI Dashboard"],
  ["Metric/L", BC, "Bold", 44, 48, 0, "ORIGINAL", "Chỉ số cơ thể chính trên Mobile"],
  ["Metric/M", BC, "SemiBold", 28, 32, 0, "ORIGINAL", "Số trong thẻ chỉ số"],
  ["Mobile/H1", BV, "Bold", 26, 34, -1, "ORIGINAL", "Tiêu đề màn hình Mobile"],
  ["Mobile/H2", BV, "SemiBold", 20, 28, -0.5, "ORIGINAL", "Tiêu đề khối"],
  ["Mobile/H3", BV, "SemiBold", 17, 24, 0, "ORIGINAL", "Tiêu đề thẻ"],
  ["Web/H1", BV, "Bold", 32, 40, -1, "ORIGINAL", "Tiêu đề trang Web"],
  ["Web/H2", BV, "SemiBold", 24, 32, -0.5, "ORIGINAL", "Tiêu đề khối Web"],
  ["Web/H3", BV, "SemiBold", 18, 26, 0, "ORIGINAL", "Tiêu đề bảng, thẻ Web"],
  ["Kiosk/Title", BV, "Bold", 44, 54, -1, "ORIGINAL", "Thông điệp chính Kiosk"],
  ["Kiosk/Body", BV, "Medium", 26, 36, 0, "ORIGINAL", "Hướng dẫn Kiosk"],
  ["Kiosk/Button", BV, "Bold", 24, 32, 0, "ORIGINAL", "Nhãn nút Kiosk"],
  ["Body/L", BV, "Regular", 16, 24, 0, "ORIGINAL", "Văn bản chính"],
  ["Body/L-Strong", BV, "SemiBold", 16, 24, 0, "ORIGINAL", "Nhấn mạnh"],
  ["Body/M", BV, "Regular", 14, 20, 0, "ORIGINAL", "Văn bản phụ, ô bảng"],
  ["Body/M-Strong", BV, "SemiBold", 14, 20, 0, "ORIGINAL", "Nhãn trường, tiêu đề cột"],
  ["Label/Button", BV, "SemiBold", 16, 24, 0, "ORIGINAL", "Nhãn nút"],
  ["Label/Badge", BV, "SemiBold", 12, 16, 0.5, "ORIGINAL", "Nhãn trạng thái"],
  ["Label/Nav", BV, "Medium", 11, 14, 0, "ORIGINAL", "Nhãn điều hướng dưới"],
  ["Label/Nav-Active", BV, "SemiBold", 11, 14, 0, "ORIGINAL", "Nhãn điều hướng dưới – tab đang chọn"],
  ["Caption", BV, "Regular", 12, 16, 0, "ORIGINAL", "Chú thích, helper"],
  ["Overline", BV, "SemiBold", 12, 16, 8, "UPPER", "Nhãn nhóm"]
];

async function ensureFoundations() {
  const cols = await figma.variables.getLocalVariableCollectionsAsync();
  const getCol = (name) => {
    let c = cols.find((x) => x.name === name);
    if (!c) { c = figma.variables.createVariableCollection(name); c.renameMode(c.modes[0].modeId, "Value"); cols.push(c); }
    return c;
  };
  const all = await figma.variables.getLocalVariablesAsync();
  const byName = {};
  for (const v of all) byName[v.name] = v;

  const prim = getCol("Primitives"), pm = prim.modes[0].modeId;
  for (const fam of Object.keys(PRIM)) for (const s of Object.keys(PRIM[fam])) {
    const n = fam + "/" + s;
    if (!byName[n]) {
      const v = figma.variables.createVariable(n, prim, "COLOR");
      v.setValueForMode(pm, hex(PRIM[fam][s])); v.scopes = []; v.setVariableCodeSyntax("WEB", "var(--" + fam + "-" + s + ")");
      byName[n] = v;
    }
  }
  const col = getCol("Color"), cm = col.modes[0].modeId;
  for (const row of SEM) {
    if (!byName[row[0]]) {
      const v = figma.variables.createVariable(row[0], col, "COLOR");
      v.setValueForMode(cm, { type: "VARIABLE_ALIAS", id: byName[row[1]].id }); v.scopes = uniq(row[2]);
      v.setVariableCodeSyntax("WEB", "var(--color-" + row[0].replace(/\//g, "-") + ")");
      byName[row[0]] = v;
    }
    byName[row[0]].description = row[3];
  }
  const dim = getCol("Dimension"), dm = dim.modes[0].modeId;
  for (const d of DIMS) {
    if (!byName[d[0]]) {
      const v = figma.variables.createVariable(d[0], dim, "FLOAT");
      v.setValueForMode(dm, d[1]); v.scopes = d[2]; v.setVariableCodeSyntax("WEB", "var(--" + d[0].replace(/\//g, "-") + ")");
      byName[d[0]] = v;
    }
  }
  V = byName;

  const tss = await figma.getLocalTextStylesAsync();
  for (const t of tss) TS[t.name] = t;
  for (const r of TEXT_STYLES) {
    if (!TS[r[0]]) {
      const s = figma.createTextStyle(); s.name = r[0]; s.fontName = { family: r[1], style: r[2] }; s.fontSize = r[3];
      s.lineHeight = { unit: "PIXELS", value: r[4] }; s.letterSpacing = { unit: "PERCENT", value: r[5] }; s.textCase = r[6]; s.description = r[7];
      TS[r[0]] = s;
    }
  }
  const ess = await figma.getLocalEffectStylesAsync();
  for (const e of ess) ES[e.name] = e;
  const sh = (y, b, a) => ({ type: "DROP_SHADOW", color: { r: 11 / 255, g: 18 / 255, b: 32 / 255, a: a }, offset: { x: 0, y: y }, radius: b, spread: 0, visible: true, blendMode: "NORMAL" });
  const EFF = [
    ["Elevation/1 – Card", [sh(1, 2, 0.06), sh(1, 3, 0.08)]],
    ["Elevation/2 – Raised", [sh(4, 8, 0.06), sh(2, 4, 0.06)]],
    ["Elevation/3 – Overlay", [sh(12, 24, 0.12), sh(4, 8, 0.06)]],
    ["Focus/Ring", [{ type: "DROP_SHADOW", color: { r: 59 / 255, g: 130 / 255, b: 246 / 255, a: 0.35 }, offset: { x: 0, y: 0 }, radius: 0, spread: 4, visible: true, blendMode: "NORMAL" }]]
  ];
  for (const e of EFF) if (!ES[e[0]]) { const s = figma.createEffectStyle(); s.name = e[0]; s.effects = e[1]; ES[e[0]] = s; }

  const gss = await figma.getLocalGridStylesAsync();
  for (const g of gss) GS[g.name] = g;
  const col8 = { r: 1, g: 0.42, b: 0.17, a: 0.10 };
  const GRIDS = [
    ["Grid/Mobile – 4 cột (390)", 4, 20, 16, "Mobile 390×844: 4 cột, lề 20, gutter 16"],
    ["Grid/Web – 12 cột (1440)", 12, 32, 24, "Web 1440: 12 cột, lề 32, gutter 24 (sidebar 248 chiếm 2 cột)"],
    ["Grid/Kiosk – 6 cột (1080)", 6, 64, 32, "Kiosk dọc 1080×1920: 6 cột, lề 64, gutter 32"]
  ];
  for (const g of GRIDS) if (!GS[g[0]]) {
    const s = figma.createGridStyle(); s.name = g[0]; s.description = g[4];
    s.layoutGrids = [{ pattern: "COLUMNS", alignment: "STRETCH", count: g[1], offset: g[2], gutterSize: g[3], visible: true, color: col8 }];
    GS[g[0]] = s;
  }
}

function resolveHex(name) {
  let v = V[name];
  for (let i = 0; i < 5 && v; i++) {
    const val = v.valuesByMode[Object.keys(v.valuesByMode)[0]];
    if (val && val.type === "VARIABLE_ALIAS") { const id = val.id; v = Object.values(V).find((x) => x.id === id); }
    else if (val && typeof val === "object" && "r" in val) return toHex(val);
    else return null;
  }
  return null;
}
function aliasName(name) {
  const v = V[name]; if (!v) return "";
  const val = v.valuesByMode[Object.keys(v.valuesByMode)[0]];
  if (val && val.type === "VARIABLE_ALIAS") { const t = Object.values(V).find((x) => x.id === val.id); return t ? t.name : ""; }
  return "";
}
function lum(h) {
  const c = hex(h); const f = (x) => (x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4));
  return 0.2126 * f(c.r) + 0.7152 * f(c.g) + 0.0722 * f(c.b);
}
function contrast(a, b) { const la = lum(a), lb = lum(b); return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05); }

// ---------------------------------------------------------------------
// 2. HELPERS
// ---------------------------------------------------------------------
function paint(name, opacity) {
  const v = V[name]; if (!v) throw new Error("Thiếu biến " + name);
  const p = { type: "SOLID", color: { r: 0, g: 0, b: 0 } };
  if (opacity != null) p.opacity = opacity;
  return figma.variables.setBoundVariableForPaint(p, "color", v);
}
function bindF(node, field, varName) { if (V[varName]) node.setBoundVariable(field, V[varName]); }
function sp(n) { return "space/" + n; }
function gap(f, n) { f.itemSpacing = n; bindF(f, "itemSpacing", sp(n)); }
function pad(f, h, v) {
  f.paddingLeft = h; f.paddingRight = h; f.paddingTop = v; f.paddingBottom = v;
  bindF(f, "paddingLeft", sp(h)); bindF(f, "paddingRight", sp(h)); bindF(f, "paddingTop", sp(v)); bindF(f, "paddingBottom", sp(v));
}
const RAD = { none: 0, sm: 6, md: 10, lg: 16, xl: 24, full: 999 };
function rad(n, key, cornersTop) {
  const r = RAD[key];
  const corners = cornersTop ? ["topLeftRadius", "topRightRadius"] : ["topLeftRadius", "topRightRadius", "bottomLeftRadius", "bottomRightRadius"];
  for (const c of corners) { n[c] = r; bindF(n, c, "radius/" + key); }
}
function strokeOf(n, varName, w) { n.strokes = [paint(varName)]; n.strokeWeight = w || 1; n.strokeAlign = "INSIDE"; }
async function eff(n, name) { if (ES[name]) await n.setEffectStyleIdAsync(ES[name].id); }

function af(name, dir, o) {
  o = o || {};
  const f = figma.createFrame(); f.name = name; f.layoutMode = dir;
  f.primaryAxisSizingMode = "AUTO"; f.counterAxisSizingMode = "AUTO"; f.fills = []; f.clipsContent = false;
  if (o.gap != null) gap(f, o.gap);
  if (o.px != null || o.py != null) pad(f, o.px || 0, o.py || 0);
  if (o.fill) f.fills = [paint(o.fill)];
  if (o.radius) rad(f, o.radius);
  if (o.stroke) strokeOf(f, o.stroke, o.sw);
  if (o.align) f.counterAxisAlignItems = o.align;       // MIN | CENTER | MAX
  if (o.justify) f.primaryAxisAlignItems = o.justify;   // MIN | CENTER | MAX | SPACE_BETWEEN
  if (o.w) fixW(f, o.w);
  if (o.h) fixH(f, o.h);
  return f;
}
function comp(name, dir, o) {
  o = o || {};
  const c = figma.createComponent(); c.name = name;
  c.layoutMode = dir; c.primaryAxisSizingMode = "AUTO"; c.counterAxisSizingMode = "AUTO"; c.clipsContent = false;
  if (o.gap != null) gap(c, o.gap);
  if (o.px != null || o.py != null) pad(c, o.px || 0, o.py || 0);
  c.fills = o.fill ? [paint(o.fill)] : [];
  if (o.radius) rad(c, o.radius, o.topOnly);
  if (o.stroke) strokeOf(c, o.stroke, o.sw);
  if (o.align) c.counterAxisAlignItems = o.align;
  if (o.justify) c.primaryAxisAlignItems = o.justify;
  if (o.w) fixW(c, o.w);
  if (o.h) fixH(c, o.h);
  return c;
}
function fixW(f, w) {
  const h = Math.max(f.height, 1); f.resize(w, h);
  if (f.layoutMode === "VERTICAL") { f.counterAxisSizingMode = "FIXED"; f.primaryAxisSizingMode = "AUTO"; }
  else if (f.layoutMode === "HORIZONTAL") { f.primaryAxisSizingMode = "FIXED"; f.counterAxisSizingMode = "AUTO"; }
}
function fixH(f, h) {
  f.resize(Math.max(f.width, 1), h);
  if (f.layoutMode === "VERTICAL") { f.primaryAxisSizingMode = "FIXED"; }
  else if (f.layoutMode === "HORIZONTAL") { f.counterAxisSizingMode = "FIXED"; }
}
function add(parent, kids) { for (const k of kids) if (k) parent.appendChild(k); return parent; }
function fillW(n) { if (n.type === "TEXT") n.textAutoResize = "HEIGHT"; n.layoutSizingHorizontal = "FILL"; return n; }
function grow(n) { n.layoutGrow = 1; return n; }

async function tx(chars, style, color, o) {
  o = o || {};
  const t = figma.createText();
  await t.setTextStyleIdAsync(TS[style].id);
  t.characters = chars;
  t.fills = [paint(color)];
  t.name = o.name || chars.slice(0, 30);
  if (o.w) { t.textAutoResize = "HEIGHT"; t.resize(o.w, Math.max(t.height, 1)); }
  if (o.align) t.textAlignHorizontal = o.align;
  return t;
}
function rect(name, w, h, color, radiusKey) {
  const r = figma.createRectangle(); r.name = name; r.resize(w, h);
  r.fills = color ? [paint(color)] : [];
  if (radiusKey) rad(r, radiusKey);
  return r;
}
function circle(name, d, color) { const e = figma.createEllipse(); e.name = name; e.resize(d, d); e.fills = color ? [paint(color)] : []; return e; }

function recolor(node, color) {
  const p = paint(color);
  const vs = node.findAll((n) => "strokes" in n && n.strokes && n.strokes.length > 0 && n.type !== "FRAME" && n.type !== "INSTANCE" && n.type !== "COMPONENT");
  for (const v of vs) v.strokes = [p];
}
function ic(name, color, size) {
  const c = ICON[name]; if (!c) throw new Error("Thiếu icon " + name);
  const i = c.createInstance(); i.name = "icon";
  if (size && size !== 24) i.resize(size, size);
  if (color) recolor(i, color);
  return i;
}
function variantOf(setName, props) {
  const set = SETS[setName];
  const want = Object.keys(props).map((k) => k + "=" + props[k]);
  const v = set.children.find((c) => { const parts = c.name.split(", "); return want.every((w) => parts.indexOf(w) >= 0); });
  if (!v) throw new Error("Không tìm thấy biến thể " + setName + " " + want.join(","));
  return v;
}
function inst(setName, props) { return variantOf(setName, props).createInstance(); }

function layoutSet(set, cols, g) {
  g = g || 24;
  const kids = set.children.slice();
  let cw = 0, ch = 0;
  for (const k of kids) { cw = Math.max(cw, k.width); ch = Math.max(ch, k.height); }
  kids.forEach((k, i) => { k.x = g + (i % cols) * (cw + g); k.y = g + Math.floor(i / cols) * (ch + g); });
  const rows = Math.ceil(kids.length / cols);
  set.resizeWithoutConstraints(g + Math.min(cols, kids.length) * (cw + g), g + rows * (ch + g));
  set.fills = [paint("bg/canvas")];
  set.strokes = [{ type: "SOLID", color: { r: 0.59, g: 0.28, b: 1 } }]; set.strokeWeight = 1; set.dashPattern = [6, 4];
  set.cornerRadius = 12;
}
function makeSet(name, comps, parent, cols, desc) {
  const set = figma.combineAsVariants(comps, parent);
  set.name = name; if (desc) set.description = desc;
  layoutSet(set, cols);
  SETS[name] = set;
  return set;
}
function textProp(set, prop, def, nodeName) {
  const key = set.addComponentProperty(prop, "TEXT", def);
  for (const v of set.children) {
    const ts = v.findAll((n) => n.type === "TEXT" && n.name === nodeName);
    for (const t of ts) t.componentPropertyReferences = Object.assign({}, t.componentPropertyReferences || {}, { characters: key });
  }
  KEYS[set.name + "." + prop] = key; return key;
}
function boolProp(set, prop, def, nodeName) {
  const key = set.addComponentProperty(prop, "BOOLEAN", def);
  for (const v of set.children) {
    const ns = v.findAll((n) => n.name === nodeName);
    for (const n of ns) n.componentPropertyReferences = Object.assign({}, n.componentPropertyReferences || {}, { visible: key });
  }
  KEYS[set.name + "." + prop] = key; return key;
}
function swapProp(set, prop, defIcon, nodeName) {
  const key = set.addComponentProperty(prop, "INSTANCE_SWAP", ICON[defIcon].id);
  for (const v of set.children) {
    const ns = v.findAll((n) => n.type === "INSTANCE" && n.name === nodeName);
    for (const n of ns) n.componentPropertyReferences = Object.assign({}, n.componentPropertyReferences || {}, { mainComponent: key });
  }
  KEYS[set.name + "." + prop] = key; return key;
}

// Khối tài liệu cho mỗi component: tiêu đề + mô tả + vùng chứa
async function block(parent, title, desc) {
  const b = af("Block · " + title, "VERTICAL", { gap: 16 });
  add(b, [await tx(title, "Web/H2", "text/primary"), await tx(desc, "Body/M", "text/secondary", { w: 980 })]);
  parent.appendChild(b);
  return b;
}
async function section(name, title, intro, x) {
  const s = figma.createSection(); s.name = name; s.x = x; s.y = 0;
  const c = af("Content", "VERTICAL", { gap: 64 });
  s.appendChild(c); c.x = 80; c.y = 80;
  const head = af("Header", "VERTICAL", { gap: 12 });
  add(head, [await tx("GYM – DESIGN SYSTEM v1 · NHÓM 11", "Overline", "text/brand"),
    await tx(title, "Web/H1", "text/primary"),
    await tx(intro, "Body/L", "text/secondary", { w: 1000 })]);
  c.appendChild(head);
  return { s: s, c: c };
}
function fitSection(sec) { sec.s.resizeWithoutConstraints(sec.c.width + 160, sec.c.height + 160); }

// ---------------------------------------------------------------------
// 3. TRANG TÀI LIỆU NỀN TẢNG
// ---------------------------------------------------------------------
async function buildCover(x) {
  const sec = await section("DS · 0 Nguyên tắc", "Gym – Design System v1",
    "Hệ thống thiết kế dùng chung cho 4 nền tảng: Mobile App (Hội viên, Huấn luyện viên), Web Admin/Trainer Portal, Kiosk check-in và Web Landing. Mọi màu, khoảng cách và bo góc đều là Variables; mọi chữ là Text styles; component có biến thể trạng thái để dựng wireframe (Bước 7) và hi-fi (Bước 8).", x);
  const P = [
    ["Năng lượng nhưng thân thiện", "Cam năng lượng chỉ chiếm ~10% (nút chính, điểm nhấn). Nền sáng, chữ navy giúp người mới (persona Thu Hà) không thấy “gym hầm hố”."],
    ["Rõ trước, đẹp sau", "Một màn hình – một hành động chính. Số liệu cơ thể dùng chữ số lớn (Barlow Condensed) để đọc nhanh giữa hiệp tập."],
    ["Trung tính, không phán xét", "Theo NFR-04: thay đổi cân nặng/mỡ hiển thị bằng màu trung tính, không đỏ/xanh “tốt/xấu”; lời nhắc dùng ngôn từ khích lệ."],
    ["Chạm dễ, đọc xa", "Vùng chạm ≥ 48 px trên Mobile, ≥ 72 px trên Kiosk; chữ Kiosk ≥ 26 px để đọc ở khoảng cách 1–1,5 m."],
    ["Trạng thái không chỉ bằng màu", "Badge luôn có chấm + chữ (WCAG 1.4.1); tương phản chữ ≥ 4,5:1, thành phần đồ hoạ ≥ 3:1."],
    ["Một nguồn sự thật", "Đặt tên token theo vai trò (bg/, text/, status/…) thay vì theo màu, để đổi thương hiệu không phải sửa từng màn hình."]
  ];
  const grid = af("Principles", "HORIZONTAL", { gap: 24 }); grid.layoutWrap = "WRAP"; grid.counterAxisSpacing = 24; fixW(grid, 1104);
  for (let i = 0; i < P.length; i++) {
    const card = af("Principle " + (i + 1), "VERTICAL", { gap: 8, px: 24, py: 24, fill: "bg/surface", radius: "lg", stroke: "border/default", w: 352 });
    add(card, [await tx("0" + (i + 1), "Metric/M", "text/brand"), await tx(P[i][0], "Web/H3", "text/primary")]);
    const d = await tx(P[i][1], "Body/M", "text/secondary"); card.appendChild(d); fillW(d);
    grid.appendChild(card);
  }
  sec.c.appendChild(grid);
  const plat = af("Platforms", "HORIZONTAL", { gap: 16 });
  const PL = [["Mobile 390×844", "Hội viên · Huấn luyện viên"], ["Web 1440", "Admin/Lễ tân · Trainer Portal"], ["Kiosk 1080×1920", "Check-in khuôn mặt/QR"], ["Landing 1440/390", "Khách (Guest)"]];
  for (const p of PL) {
    const c = af(p[0], "VERTICAL", { gap: 4, px: 20, py: 16, fill: "bg/structure", radius: "md", w: 264 });
    add(c, [await tx(p[0], "Body/L-Strong", "text/inverse"), await tx(p[1], "Caption", "kiosk/text-secondary")]);
    plat.appendChild(c);
  }
  sec.c.appendChild(plat);
  fitSection(sec); return sec.s;
}

async function buildColor(x) {
  const sec = await section("DS · 1 Màu sắc", "Màu sắc (Color)",
    "Ba lớp: Primitives (bảng màu gốc, ẩn khỏi bảng chọn) → Color (token theo vai trò, alias tới primitive) → dùng trong component. Tỉ lệ 60–30–10: nền sáng 60%, navy cấu trúc 30%, cam năng lượng 10%. Gói Figma Starter chỉ cho 1 mode, nên giao diện tối của Kiosk dùng nhóm token kiosk/* riêng.", x);
  // 60-30-10
  const b = await block(sec.c, "Tỉ lệ 60 – 30 – 10", "Cam #FF6B2C tạo năng lượng nhưng chỉ dùng cho hành động chính; navy #0B1220 mang lại cảm giác chuyên nghiệp, đáng tin; nền xám rất nhạt giúp nội dung nổi.");
  const bar = af("Ratio bar", "HORIZONTAL", { gap: 0 });
  const parts = [["bg/canvas", 600, "60% · Nền (ink/50)"], ["bg/structure", 300, "30% · Cấu trúc (ink/950)"], ["brand/primary", 100, "10% · Nhấn (orange/500)"]];
  for (const p of parts) {
    const col = af(p[2], "VERTICAL", { gap: 8 });
    const r = rect("swatch", p[1], 72, p[0]); if (p[0] === "bg/canvas") { r.strokes = [paint("border/default")]; r.strokeWeight = 1; }
    add(col, [r, await tx(p[2], "Caption", "text/secondary")]); bar.appendChild(col);
  }
  b.appendChild(bar);
  // Primitives
  const b2 = await block(sec.c, "Primitives", "Bảng màu gốc. Không gắn trực tiếp vào thiết kế – chỉ làm nguồn cho token Color.");
  for (const fam of Object.keys(PRIM)) {
    const row = af("Row " + fam, "HORIZONTAL", { gap: 12, align: "MIN" });
    row.appendChild(await tx(fam, "Body/M-Strong", "text/primary", { w: 80 }));
    for (const s of Object.keys(PRIM[fam])) {
      const cell = af(fam + "/" + s, "VERTICAL", { gap: 6 });
      const r = figma.createRectangle(); r.resize(88, 56); rad(r, "md");
      r.fills = [figma.variables.setBoundVariableForPaint({ type: "SOLID", color: { r: 0, g: 0, b: 0 } }, "color", V[fam + "/" + s])];
      r.strokes = [paint("border/default")]; r.strokeWeight = 1;
      add(cell, [r, await tx(s, "Body/M-Strong", "text/primary"), await tx(PRIM[fam][s], "Caption", "text/tertiary")]);
      row.appendChild(cell);
    }
    b2.appendChild(row);
  }
  // Semantic
  const b3 = await block(sec.c, "Token theo vai trò (Color)", "Mỗi token = vai trò + alias + nơi dùng. Thiết kế chỉ dùng token ở lớp này.");
  const wrap = af("Semantic grid", "HORIZONTAL", { gap: 16 }); wrap.layoutWrap = "WRAP"; wrap.counterAxisSpacing = 12; fixW(wrap, 1416);
  for (const row of SEM) {
    const it = af(row[0], "HORIZONTAL", { gap: 12, px: 12, py: 10, fill: "bg/surface", radius: "md", stroke: "border/default", align: "CENTER", w: 340 });
    const sw = rect("swatch", 40, 40, row[0], "sm"); sw.strokes = [paint("border/default")]; sw.strokeWeight = 1;
    const txt = af("text", "VERTICAL", { gap: 2 });
    add(txt, [await tx(row[0], "Body/M-Strong", "text/primary"), await tx(row[1] + " · " + row[3], "Caption", "text/secondary")]);
    add(it, [sw, txt]); wrap.appendChild(it); grow(txt);
    for (const t of txt.children) fillW(t);
  }
  b3.appendChild(wrap);
  // Contrast
  const b4 = await block(sec.c, "Kiểm tra tương phản (WCAG 2.1)", "Tính tự động từ giá trị biến. Chữ thường cần ≥ 4,5:1 (AA); chữ lớn/đồ hoạ ≥ 3:1. Vì cam #FF6B2C với chữ trắng chỉ đạt 2,84:1, nút chính dùng chữ navy (6,59:1).");
  const pairs = [["text/primary", "bg/surface"], ["text/secondary", "bg/surface"], ["text/tertiary", "bg/surface"], ["text/brand", "bg/surface"],
    ["text/on-brand", "brand/primary"], ["text/on-danger", "danger/solid"], ["status/active/fg", "status/active/bg"], ["status/upcoming/fg", "status/upcoming/bg"],
    ["status/pending/fg", "status/pending/bg"], ["status/expired/fg", "status/expired/bg"], ["status/paused/fg", "status/paused/bg"], ["status/neutral/fg", "status/neutral/bg"],
    ["kiosk/text-primary", "kiosk/bg"], ["kiosk/text-secondary", "kiosk/bg"], ["icon/default", "bg/surface"], ["border/focus", "bg/surface"]];
  const tbl = af("Contrast table", "HORIZONTAL", { gap: 12 }); tbl.layoutWrap = "WRAP"; tbl.counterAxisSpacing = 12; fixW(tbl, 1416);
  for (const p of pairs) {
    const fg = resolveHex(p[0]), bgc = resolveHex(p[1]); const r = fg && bgc ? contrast(fg, bgc) : 0;
    const ok = r >= 4.5 ? "Đạt AA" : (r >= 3 ? "Đạt AA (chữ lớn, đồ hoạ)" : "Không đạt");
    const cell = af(p[0] + " on " + p[1], "HORIZONTAL", { gap: 12, px: 12, py: 12, fill: p[1], radius: "md", stroke: "border/default", align: "CENTER", w: 340 });
    const t1 = await tx("Aa", "Mobile/H2", p[0]);
    const info = af("info", "VERTICAL", { gap: 0 });
    add(info, [await tx(p[0] + " / " + p[1], "Caption", p[1].indexOf("kiosk") === 0 ? "kiosk/text-secondary" : "text/secondary"),
      await tx(r.toFixed(2).replace(".", ",") + ":1 · " + ok, "Body/M-Strong", p[1].indexOf("kiosk") === 0 ? "kiosk/text-primary" : "text/primary")]);
    add(cell, [t1, info]); tbl.appendChild(cell);
  }
  b4.appendChild(tbl);
  fitSection(sec); return sec.s;
}

async function buildType(x) {
  const sec = await section("DS · 2 Typography", "Kiểu chữ (Typography)",
    "Be Vietnam Pro – font thiết kế cho tiếng Việt, dấu thanh rõ, không chồng dấu ở cỡ nhỏ; dùng cho mọi chữ giao diện. Barlow Condensed – chữ số hẹp, mạnh, gợi bảng điểm thể thao; chỉ dùng cho số liệu (cân nặng, % mỡ, KPI, đồng hồ Kiosk). Thang chữ tách theo nền tảng: Mobile, Web, Kiosk.", x);
  const samples = {
    Metric: "62,4 kg · 18,5 %", Mobile: "Buổi tập hôm nay", Web: "Quản lý hội viên", Kiosk: "Chào mừng, Thu Hà!",
    Body: "Kế hoạch tuần này gồm 3 buổi, mỗi buổi khoảng 45 phút. Bạn có thể đổi bài bất cứ lúc nào.",
    Label: "Áp dụng kế hoạch", Caption: "Cập nhật lúc 07:30 · Nguồn: tự nhập", Overline: "Buổi hôm nay"
  };
  const list = af("Type scale", "VERTICAL", { gap: 0, w: 1416 });
  for (const r of TEXT_STYLES) {
    const row = af(r[0], "HORIZONTAL", { gap: 32, py: 16, align: "CENTER" });
    row.strokes = [paint("border/default")]; row.strokeWeight = 1; row.strokeTopWeight = 0; row.strokeLeftWeight = 0; row.strokeRightWeight = 0; row.strokeBottomWeight = 1;
    const meta = af("meta", "VERTICAL", { gap: 2, w: 300 });
    add(meta, [await tx(r[0], "Body/M-Strong", "text/primary"),
      await tx(r[1] + " " + r[2] + " · " + r[3] + "/" + r[4] + " · " + (r[5] ? r[5] + "%" : "0%"), "Caption", "text/tertiary"),
      await tx(r[7], "Caption", "text/secondary")]);
    const key = r[0].split("/")[0];
    let s = samples[key] || samples.Body;
    if (r[0] === "Label/Badge") s = "Đang hoạt động"; if (r[0] === "Label/Nav") s = "Trang chủ · Lịch tập · Cơ thể";
    const sample = await tx(s, r[0], "text/primary");
    add(row, [meta, sample]); list.appendChild(row); fillW(row); grow(sample); sample.textAutoResize = "HEIGHT";
  }
  sec.c.appendChild(list);
  fitSection(sec); return sec.s;
}

async function buildSpacing(x) {
  const sec = await section("DS · 3 Khoảng cách · Bo góc · Đổ bóng · Lưới", "Khoảng cách, bo góc, đổ bóng, lưới",
    "Thang khoảng cách bội số 4 (4/8 pt). Bo góc mềm (10–16 px) tạo cảm giác thân thiện. Đổ bóng nhẹ, chỉ 3 cấp. Lưới cột cho từng nền tảng được lưu thành Grid styles.", x);
  const b1 = await block(sec.c, "Spacing (space/*)", "Dùng cho padding và khoảng cách giữa phần tử. Mobile: lề màn hình 20, khoảng cách giữa thẻ 12–16, giữa khối 24–32.");
  for (const n of [2, 4, 8, 12, 16, 20, 24, 32, 40, 48, 64]) {
    const row = af("space " + n, "HORIZONTAL", { gap: 16, align: "CENTER" });
    add(row, [await tx("space/" + n, "Body/M-Strong", "text/primary", { w: 120 }), rect("bar", n * 4, 16, "brand/primary", "sm"), await tx(n + " px", "Caption", "text/tertiary")]);
    b1.appendChild(row);
  }
  const b2 = await block(sec.c, "Bo góc (radius/*)", "sm 6: badge vuông, ô nhỏ · md 10: nút, ô nhập · lg 16: thẻ · xl 24: modal, bottom sheet · full: chip, badge, nút tròn.");
  const rr = af("radii", "HORIZONTAL", { gap: 24 });
  for (const k of ["none", "sm", "md", "lg", "xl", "full"]) {
    const c = af(k, "VERTICAL", { gap: 8, align: "CENTER" });
    const r = rect("r", 96, 96, "brand/subtle", k); r.strokes = [paint("brand/primary")]; r.strokeWeight = 2;
    add(c, [r, await tx("radius/" + k + " · " + RAD[k], "Caption", "text/secondary")]); rr.appendChild(c);
  }
  b2.appendChild(rr);
  const b3 = await block(sec.c, "Đổ bóng (Effect styles)", "Cấp 1: thẻ trên nền · Cấp 2: thẻ nổi, menu · Cấp 3: modal, bottom sheet, toast · Focus ring: viền xanh 4 px khi điều hướng bằng bàn phím (Web).");
  const er = af("elevations", "HORIZONTAL", { gap: 32, px: 32, py: 32, fill: "bg/canvas", radius: "lg" });
  for (const k of Object.keys(ES)) {
    const c = af(k, "VERTICAL", { gap: 4, px: 20, py: 20, fill: "bg/surface", radius: "lg", w: 200 });
    add(c, [await tx(k, "Body/M-Strong", "text/primary")]);
    await eff(c, k); er.appendChild(c);
  }
  b3.appendChild(er);
  const b4 = await block(sec.c, "Vùng chạm (size/*)", "size/touch-min 48 cho Mobile/Web cảm ứng; size/touch-kiosk 72 cho Kiosk (người dùng đứng, có thể đeo găng/tay ướt).");
  const tr = af("touch", "HORIZONTAL", { gap: 32, align: "MAX" });
  for (const n of [48, 72]) {
    const c = af("touch " + n, "VERTICAL", { gap: 8, align: "CENTER" });
    const r = rect("target", n, n, "brand/subtle", "md"); r.strokes = [paint("brand/primary")]; r.strokeWeight = 1; r.dashPattern = [4, 3];
    add(c, [r, await tx(n + " × " + n, "Caption", "text/secondary")]); tr.appendChild(c);
  }
  b4.appendChild(tr);
  const b5 = await block(sec.c, "Lưới (Grid styles)", "Áp grid style vào frame màn hình ở Bước 7–8. Web: sidebar 248 px + vùng nội dung 12 cột.");
  const gr = af("grids", "VERTICAL", { gap: 24 });
  const GG = [["Grid/Mobile – 4 cột (390)", 390, 240], ["Grid/Kiosk – 6 cột (1080)", 1080, 240], ["Grid/Web – 12 cột (1440)", 1440, 240]];
  for (const g of GG) {
    const c = af(g[0], "VERTICAL", { gap: 8 });
    const f = figma.createFrame(); f.name = g[0]; f.resize(g[1], g[2]); f.fills = [paint("bg/surface")]; f.strokes = [paint("border/default")]; f.strokeWeight = 1;
    if (GS[g[0]]) await f.setGridStyleIdAsync(GS[g[0]].id);
    add(c, [await tx(g[0] + " – " + (GS[g[0]] ? GS[g[0]].description : ""), "Body/M-Strong", "text/primary"), f]); gr.appendChild(c);
  }
  b5.appendChild(gr);
  fitSection(sec); return sec.s;
}

const ICON_SVG = {
  home: '<path d="M3 10.5 12 3l9 7.5"/><path d="M5 9.5V21h14V9.5"/><path d="M9.5 21v-6h5v6"/>',
  calendar: '<rect x="3" y="4" width="18" height="18" rx="2"/><path d="M16 2v4M8 2v4M3 10h18"/>',
  "qr-scan": '<path d="M3 7V5a2 2 0 0 1 2-2h2M17 3h2a2 2 0 0 1 2 2v2M21 17v2a2 2 0 0 1-2 2h-2M7 21H5a2 2 0 0 1-2-2v-2"/><rect x="7" y="7" width="4" height="4"/><rect x="13" y="7" width="4" height="4"/><rect x="7" y="13" width="4" height="4"/><path d="M13 13h4v4"/>',
  "face-scan": '<path d="M3 7V5a2 2 0 0 1 2-2h2M17 3h2a2 2 0 0 1 2 2v2M21 17v2a2 2 0 0 1-2 2h-2M7 21H5a2 2 0 0 1-2-2v-2"/><path d="M8 14s1.5 2 4 2 4-2 4-2"/><path d="M9 9h.01M15 9h.01"/>',
  body: '<path d="M22 12h-4l-3 9L9 3l-3 9H2"/>',
  user: '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
  users: '<circle cx="9" cy="7" r="4"/><path d="M2 21a7 7 0 0 1 14 0"/><path d="M16 3.13a4 4 0 0 1 0 7.75M22 21a7 7 0 0 0-4-6.3"/>',
  dumbbell: '<path d="M6.5 6.5v11M17.5 6.5v11M3.5 9v6M20.5 9v6M6.5 12h11"/>',
  bell: '<path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9"/><path d="M10.3 21a1.94 1.94 0 0 0 3.4 0"/>',
  message: '<path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>',
  "credit-card": '<rect x="2" y="5" width="20" height="14" rx="2"/><path d="M2 10h20"/>',
  settings: '<path d="M4 21v-7M4 10V3M12 21v-9M12 8V3M20 21v-5M20 12V3M1 14h6M9 8h6M17 16h6"/>',
  dashboard: '<rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/>',
  "bar-chart": '<path d="M3 3v18h18"/><path d="M8 17v-5M13 17V8M18 17V9"/>',
  sparkles: '<path d="M12 3l1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9z"/><path d="M19 15v4M17 17h4"/>',
  swap: '<path d="M17 3l4 4-4 4M3 7h18M7 21l-4-4 4-4M21 17H3"/>',
  clock: '<circle cx="12" cy="12" r="10"/><path d="M12 6v6l4 2"/>',
  check: '<path d="M20 6 9 17l-5-5"/>',
  x: '<path d="M18 6 6 18M6 6l12 12"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  minus: '<path d="M5 12h14"/>',
  "chevron-right": '<path d="M9 18l6-6-6-6"/>',
  "chevron-left": '<path d="M15 18l-6-6 6-6"/>',
  "alert-triangle": '<path d="M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z"/><path d="M12 9v4M12 17h.01"/>',
  info: '<circle cx="12" cy="12" r="10"/><path d="M12 16v-4M12 8h.01"/>',
  "trending-up": '<path d="M22 7l-8.5 8.5-5-5L2 17"/><path d="M16 7h6v6"/>',
  "trending-down": '<path d="M22 17l-8.5-8.5-5 5L2 7"/><path d="M16 17h6v-6"/>',
  search: '<circle cx="11" cy="11" r="8"/><path d="M21 21l-4.3-4.3"/>',
  lock: '<rect x="4" y="11" width="16" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/>',
  image: '<rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="9" cy="9" r="2"/><path d="M21 15l-3.1-3.1a2 2 0 0 0-2.8 0L6 21"/>',
  loader: '<path d="M21 12a9 9 0 1 1-6.2-8.6"/>',
  "log-out": '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4M16 17l5-5-5-5M21 12H9"/>'
};
async function buildIcons(x) {
  const sec = await section("DS · 4 Icon", "Icon",
    "32 icon nét (stroke 2 px, lưới 24×24, đầu nét bo tròn – phong cách Lucide, mã nguồn mở). Mỗi icon là một component; trong Button, Nav item… icon được đổi bằng thuộc tính Instance swap. Màu icon đổi qua biến icon/*. Icon luôn đi kèm nhãn chữ, trừ nút đóng/quay lại có nhãn trợ năng.", x);
  const grid = af("Icon grid", "HORIZONTAL", { gap: 16 }); grid.layoutWrap = "WRAP"; grid.counterAxisSpacing = 16; fixW(grid, 1104);
  for (const name of Object.keys(ICON_SVG)) {
    const svg = '<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#364152" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">' + ICON_SVG[name] + "</svg>";
    const cell = af("cell " + name, "VERTICAL", { gap: 8, px: 12, py: 16, fill: "bg/surface", radius: "md", stroke: "border/default", align: "CENTER", w: 122 });
    const f = figma.createNodeFromSvg(svg);
    const c = figma.createComponent(); c.name = "Icon/" + name; c.resize(24, 24); c.fills = []; c.clipsContent = false;
    for (const ch of f.children.slice()) c.appendChild(ch);
    f.remove();
    const p = paint("icon/default");
    for (const v of c.findAll((n) => "strokes" in n && n.strokes && n.strokes.length > 0)) {
      v.strokes = [p];
      if ("constraints" in v) v.constraints = { horizontal: "SCALE", vertical: "SCALE" };
    }
    c.description = "Icon nét 2 px, lưới 24×24. Đổi màu qua biến icon/*.";
    ICON[name] = c;
    add(cell, [c, await tx(name, "Caption", "text/secondary")]);
    grid.appendChild(cell);
  }
  sec.c.appendChild(grid);
  fitSection(sec); return sec.s;
}

// ---------------------------------------------------------------------
// 4. COMPONENT CƠ BẢN
// ---------------------------------------------------------------------
async function buildBasics(x) {
  const sec = await section("DS · 5 Component – Cơ bản", "Component cơ bản",
    "Nút, nút Kiosk, nhãn trạng thái, chip lọc, ô nhập và thông báo nhanh (toast). Mỗi component là một Component set có thuộc tính biến thể; nhãn chữ là thuộc tính Text để sửa trực tiếp trên instance.", x);

  // ---- Button
  const bB = await block(sec.c, "Button", "Style: Primary (1 nút/màn hình, hành động chính) · Secondary (hành động phụ) · Ghost (liên kết, hành động nhẹ) · Danger (không hoàn tác: huỷ hẹn, xoá). State: Default · Pressed · Disabled · Loading. Cao 48 px (vùng chạm tối thiểu), bo 10 px. Nút chính dùng chữ navy trên nền cam để đạt tương phản 6,6:1.");
  const STY = {
    Primary: { fill: "brand/primary", press: "brand/primary-pressed", text: "text/on-brand", icon: "text/on-brand" },
    Secondary: { fill: "bg/surface", press: "bg/surface-muted", text: "text/primary", icon: "icon/default", stroke: "border/strong" },
    Ghost: { fill: null, press: "brand/subtle", text: "text/brand", icon: "icon/brand" },
    Danger: { fill: "danger/solid", press: "danger/solid", text: "text/on-danger", icon: "text/on-danger" }
  };
  const btns = [];
  for (const s of Object.keys(STY)) for (const st of ["Default", "Pressed", "Disabled", "Loading"]) {
    const S = STY[s];
    const c = comp("Style=" + s + ", State=" + st, "HORIZONTAL", { gap: 8, px: 20, py: 12, radius: "md", align: "CENTER", justify: "CENTER" });
    fixH(c, 48); c.primaryAxisSizingMode = "AUTO";
    let fill = S.fill, text = S.text, icon = S.icon;
    if (st === "Pressed") fill = S.press;
    if (st === "Disabled") { fill = s === "Ghost" ? null : "bg/disabled"; text = "text/disabled"; icon = "text/disabled"; }
    c.fills = fill ? [paint(fill)] : [];
    if (st === "Pressed" && s === "Danger") c.opacity = 0.88;
    if (S.stroke && st !== "Disabled") strokeOf(c, S.stroke);
    const i = ic("plus", icon, 20); i.name = "icon"; i.visible = false;
    const sp_ = ic("loader", icon, 20); sp_.name = "spinner"; sp_.visible = st === "Loading";
    const t = await tx(st === "Loading" ? "Đang xử lý…" : "Bắt đầu buổi tập", "Label/Button", text, { name: "label" });
    add(c, [sp_, i, t]);
    btns.push(c);
  }
  const btnSet = makeSet("Button", btns, bB, 4, "Nút bấm Mobile/Web. 1 Primary mỗi màn hình. Loading: giữ nguyên độ rộng, khoá thao tác lặp (chống thanh toán 2 lần – UC-PAY-01).");
  boolProp(btnSet, "Icon trái", false, "icon");
  swapProp(btnSet, "Icon", "plus", "icon");
  // nhãn: chỉ gắn thuộc tính cho các biến thể không phải Loading
  const keyLabel = btnSet.addComponentProperty("Label", "TEXT", "Bắt đầu buổi tập");
  for (const v of btnSet.children) if (v.name.indexOf("Loading") < 0) { const t = v.findOne((n) => n.type === "TEXT" && n.name === "label"); if (t) t.componentPropertyReferences = { characters: keyLabel }; }
  KEYS["Button.Label"] = keyLabel;

  // ---- Kiosk button
  const bK = await block(sec.c, "Button / Kiosk", "Cao 72 px, chữ 24 px Bold, rộng tối thiểu 360 px cho màn hình cảm ứng đứng. Primary dùng cam; Secondary dùng nền navy nhạt trên giao diện tối.");
  const kb = [];
  for (const s of ["Primary", "Secondary"]) {
    const c = comp("Style=" + s, "HORIZONTAL", { gap: 12, px: 40, py: 20, radius: "lg", align: "CENTER", justify: "CENTER", fill: s === "Primary" ? "brand/primary" : "kiosk/surface-raised" });
    fixH(c, 72); fixW(c, 360); c.counterAxisSizingMode = "FIXED";
    if (s === "Secondary") strokeOf(c, "kiosk/border");
    const i = ic(s === "Primary" ? "qr-scan" : "user", s === "Primary" ? "text/on-brand" : "kiosk/text-primary", 28); i.name = "icon";
    add(c, [i, await tx(s === "Primary" ? "Quét mã QR" : "Gọi lễ tân", "Kiosk/Button", s === "Primary" ? "text/on-brand" : "kiosk/text-primary", { name: "label" })]);
    kb.push(c);
  }
  const kSet = makeSet("Button/Kiosk", kb, bK, 2, "Nút Kiosk – vùng chạm 72 px.");
  kSet.fills = [paint("kiosk/bg")];
  swapProp(kSet, "Icon", "qr-scan", "icon");

  // ---- Status badge
  const bS = await block(sec.c, "Status Badge", "Trạng thái gói tập/lịch hẹn. Luôn có chấm + chữ, không chỉ dựa vào màu. Nhãn theo bảng thuật ngữ Bước 5 (VD: RESCHEDULED → “Đã dời”, Bảo lưu thay cho “Freeze”).");
  const ST_ = [["Active", "active", "Đang hoạt động"], ["Upcoming", "upcoming", "Sắp hiệu lực"], ["Pending", "pending", "Chờ thanh toán"],
    ["Expiring", "pending", "Còn 5 ngày"], ["Expired", "expired", "Đã hết hạn"], ["Paused", "paused", "Bảo lưu"], ["Rescheduled", "neutral", "Đã dời"]];
  const bd = [];
  for (const s of ST_) {
    const c = comp("Status=" + s[0], "HORIZONTAL", { gap: 6, px: 10, py: 4, radius: "full", align: "CENTER", fill: "status/" + s[1] + "/bg" });
    const dot = s[0] === "Expiring" ? ic("clock", "status/pending/fg", 12) : circle("dot", 6, "status/" + s[1] + "/fg");
    add(c, [dot, await tx(s[2], "Label/Badge", "status/" + s[1] + "/fg", { name: "label" })]);
    bd.push(c);
  }
  makeSet("Status Badge", bd, bS, 7, "Nhãn trạng thái. Có thể sửa chữ trên instance (VD: “Còn 3 ngày”).");

  // ---- Chip
  const bC = await block(sec.c, "Chip (lọc / chọn)", "Dùng để chọn mục tiêu tập (UC-PLAN-03), lọc nhóm cơ, khoảng thời gian biểu đồ. Cao 36 px; khi gói trong vùng chạm 48 px của hàng chip.");
  const ch = [];
  for (const sel of ["false", "true"]) {
    const on = sel === "true";
    const c = comp("Selected=" + sel, "HORIZONTAL", { gap: 6, px: 14, py: 8, radius: "full", align: "CENTER", fill: on ? "brand/subtle" : "bg/surface", stroke: on ? "brand/primary" : "border/default", sw: on ? 1.5 : 1 });
    const i = ic("check", "icon/brand", 16); i.name = "check"; i.visible = on;
    add(c, [i, await tx("Giảm mỡ", "Body/M-Strong", on ? "text/primary" : "text/secondary", { name: "label" })]);
    ch.push(c);
  }
  const chipSet = makeSet("Chip", ch, bC, 2, "Chip chọn/lọc.");
  textProp(chipSet, "Label", "Giảm mỡ", "label");

  // ---- Input
  const bI = await block(sec.c, "Input (ô nhập có đơn vị)", "Dùng cho form chỉ số cơ thể (UC-BODY-01), đăng nhập, mã khuyến mãi. Nhãn luôn hiển thị phía trên (không dùng placeholder làm nhãn); đơn vị đặt cuối ô; lỗi nói rõ cách sửa.");
  const IN = {
    Default: { stroke: "border/default", value: "VD: 62,5", vcol: "text/tertiary", helper: "Cân vào buổi sáng, trước khi ăn", hcol: "text/tertiary" },
    Focused: { stroke: "border/focus", value: "62,5", vcol: "text/primary", helper: "Cân vào buổi sáng, trước khi ăn", hcol: "text/tertiary" },
    Filled: { stroke: "border/default", value: "62,5", vcol: "text/primary", helper: "Lần trước: 63,3 kg (12/12)", hcol: "text/tertiary" },
    Error: { stroke: "border/error", value: "6,25", vcol: "text/primary", helper: "Cân nặng cần trong khoảng 30–250 kg", hcol: "status/expired/fg" },
    Disabled: { stroke: "border/default", value: "62,5", vcol: "text/disabled", helper: "Chỉ số từ InBody – không sửa được", hcol: "text/tertiary" }
  };
  const ins = [];
  for (const k of Object.keys(IN)) {
    const S = IN[k];
    const c = comp("State=" + k, "VERTICAL", { gap: 6, w: 320 });
    const lab = await tx("Cân nặng", "Body/M-Strong", k === "Disabled" ? "text/disabled" : "text/primary", { name: "label" });
    const field = af("field", "HORIZONTAL", { gap: 8, px: 16, py: 12, radius: "md", align: "CENTER", fill: k === "Disabled" ? "bg/disabled" : "bg/surface", stroke: S.stroke, sw: k === "Focused" ? 2 : 1 });
    fixH(field, 48);
    const val = await tx(S.value, "Body/L", S.vcol, { name: "value" });
    const unit = await tx("kg", "Body/M-Strong", "text/tertiary", { name: "unit" });
    add(field, [val, unit]); grow(val);
    if (k === "Focused") await eff(field, "Focus/Ring");
    const helpRow = af("helper row", "HORIZONTAL", { gap: 6, align: "CENTER" });
    const hi = ic("alert-triangle", "status/expired/fg", 14); hi.name = "error icon"; hi.visible = k === "Error";
    const help = await tx(S.helper, "Caption", S.hcol, { name: "helper" });
    add(helpRow, [hi, help]);
    add(c, [lab, field, helpRow]); fillW(field); fillW(helpRow); grow(help); help.textAutoResize = "HEIGHT";
    ins.push(c);
  }
  const inSet = makeSet("Input", ins, bI, 5, "Ô nhập có nhãn, đơn vị, helper/lỗi. Instance có thể kéo rộng (field = Fill).");
  textProp(inSet, "Label", "Cân nặng", "label");
  textProp(inSet, "Unit", "kg", "unit");

  // ---- Toast
  const bT = await block(sec.c, "Toast (thông báo nhanh)", "Hiện 3–4 giây ở trên thanh điều hướng dưới. Câu ngắn, trung tính, có hướng dẫn bước tiếp theo khi cần.");
  const TO = [["Success", "active", "check", "Đã lưu chỉ số cơ thể."], ["Warning", "pending", "alert-triangle", "Gói tập còn 5 ngày. Gia hạn để không bị gián đoạn."],
    ["Error", "expired", "info", "Chưa kết nối được. Kiểm tra mạng rồi thử lại."], ["Info", "upcoming", "info", "Buổi thứ Năm đã được dời sang thứ Bảy."]];
  const to = [];
  for (const t of TO) {
    const c = comp("Type=" + t[0], "HORIZONTAL", { gap: 12, px: 16, py: 14, radius: "md", align: "CENTER", fill: "status/" + t[1] + "/bg", w: 358 });
    const m = await tx(t[3], "Body/M", "text/primary", { name: "message" });
    add(c, [ic(t[2], "status/" + t[1] + "/fg", 20), m]); grow(m); m.textAutoResize = "HEIGHT";
    await eff(c, "Elevation/3 – Overlay");
    to.push(c);
  }
  makeSet("Toast", to, bT, 2, "Thông báo nhanh sau hành động.");
  fitSection(sec); return sec.s;
}

// ---------------------------------------------------------------------
// 5. COMPONENT NỘI DUNG
// ---------------------------------------------------------------------
function iconTile(iconName, size, bg, fg, radiusKey) {
  const t = af("thumb", "HORIZONTAL", { fill: bg, radius: radiusKey || "md", align: "CENTER", justify: "CENTER" });
  t.primaryAxisSizingMode = "FIXED"; t.counterAxisSizingMode = "FIXED"; t.resize(size, size);
  t.appendChild(ic(iconName, fg, Math.round(size * 0.45)));
  return t;
}
async function buildContent(x) {
  const sec = await section("DS · 6 Component – Nội dung", "Component nội dung",
    "Các khối hiển thị dữ liệu lõi của hệ thống: bài tập trong buổi (PLAN), gói tập (PKG), chỉ số và biểu đồ cơ thể (BODY), form nhập chỉ số và các trạng thái rỗng/đang tải/lỗi.", x);

  // ---- Exercise card
  const bE = await block(sec.c, "Exercise Card", "Thẻ bài tập trong buổi (UC-PLAN-07/10). State: Default (có nút Đổi bài 48×48) · Completed (đã xong, chữ mờ, dấu tick) · Swapped (đã đổi, ghi rõ bài gốc để người dùng không mất phương hướng). Thông tin xếp theo thứ tự đọc: tên → hiệp × lần → nghỉ → nhóm cơ.");
  const ex = [];
  for (const st of ["Default", "Completed", "Swapped"]) {
    const c = comp("State=" + st, "HORIZONTAL", { gap: 12, px: 16, py: 16, radius: "lg", align: "CENTER", fill: "bg/surface", stroke: st === "Swapped" ? "brand/primary" : "border/default", w: 358 });
    await eff(c, "Elevation/1 – Card");
    const thumb = iconTile("dumbbell", 56, st === "Completed" ? "status/active/bg" : "bg/surface-muted", st === "Completed" ? "status/active/fg" : "icon/default");
    const mid = af("info", "VERTICAL", { gap: 4 });
    const name = await tx(st === "Swapped" ? "Bulgarian split squat" : "Squat với tạ đòn", "Mobile/H3", st === "Completed" ? "text/secondary" : "text/primary", { name: "name" });
    const meta = await tx("4 hiệp × 8–10 lần · Nghỉ 90 giây", "Body/M", "text/secondary", { name: "meta" });
    const tag = await tx(st === "Swapped" ? "Đã đổi từ: Squat với tạ đòn" : "Đùi trước · Mông", "Caption", st === "Swapped" ? "text/brand" : "text/tertiary", { name: "tag" });
    add(mid, [name, meta, tag]);
    let right;
    if (st === "Default") { right = af("swap button", "HORIZONTAL", { radius: "full", align: "CENTER", justify: "CENTER", stroke: "border/default" }); right.primaryAxisSizingMode = "FIXED"; right.counterAxisSizingMode = "FIXED"; right.resize(48, 48); right.appendChild(ic("swap", "icon/default", 20)); }
    else if (st === "Completed") { right = af("done", "HORIZONTAL", { radius: "full", align: "CENTER", justify: "CENTER", fill: "status/active/fg" }); right.primaryAxisSizingMode = "FIXED"; right.counterAxisSizingMode = "FIXED"; right.resize(32, 32); right.appendChild(ic("check", "icon/inverse", 18)); }
    else { right = inst("Status Badge", { Status: "Upcoming" }); }
    add(c, [thumb, mid, right]); grow(mid); for (const t of mid.children) fillW(t);
    if (st === "Swapped") { const lb = right.findOne((n) => n.type === "TEXT"); if (lb) lb.characters = "Đã đổi"; }
    ex.push(c);
  }
  const exSet = makeSet("Exercise Card", ex, bE, 1, "Thẻ bài tập trong buổi. Nút Đổi bài mở Bottom Sheet/Swap Exercise.");
  textProp(exSet, "Meta", "4 hiệp × 8–10 lần · Nghỉ 90 giây", "meta");

  // ---- Package card
  const bP = await block(sec.c, "Package Card", "Thẻ gói tập (PKG, G-UX3). Active: thanh còn lại + ngày hết hạn + giá trị đã dùng. Expired: CTA chính “Gia hạn gói”. Thanh tiến độ có số kèm theo, không chỉ dùng màu.");
  const pk = [];
  for (const st of ["Active", "Expired"]) {
    const on = st === "Active";
    const c = comp("Status=" + st, "VERTICAL", { gap: 16, px: 20, py: 20, radius: "lg", fill: "bg/surface", stroke: "border/default", w: 358 });
    await eff(c, "Elevation/1 – Card");
    const head = af("head", "HORIZONTAL", { gap: 8, align: "CENTER", justify: "SPACE_BETWEEN" });
    const ttl = af("title", "VERTICAL", { gap: 2 });
    add(ttl, [await tx("Gói 3 tháng · Không giới hạn", "Mobile/H3", "text/primary", { name: "package" }), await tx(on ? "Hết hạn 15/03/2027" : "Đã hết hạn 01/12/2026", "Body/M", "text/secondary", { name: "expiry" })]);
    add(head, [ttl, inst("Status Badge", { Status: on ? "Active" : "Expired" })]); grow(ttl); for (const tt of ttl.children) fillW(tt);
    head.counterAxisAlignItems = "MIN";
    const prog = af("progress", "VERTICAL", { gap: 6 });
    const track = af("track", "HORIZONTAL", { fill: "bg/surface-muted", radius: "full" }); track.primaryAxisSizingMode = "FIXED"; track.counterAxisSizingMode = "FIXED"; track.resize(318, 8);
    const bar = rect("value", on ? 318 * 0.62 : 0.01, 8, on ? "brand/primary" : "bg/surface-muted", "full");
    track.appendChild(bar);
    const pl = af("labels", "HORIZONTAL", { justify: "SPACE_BETWEEN" });
    add(pl, [await tx(on ? "Còn 56 / 90 ngày" : "0 / 90 ngày", "Body/M-Strong", "text/primary"), await tx(on ? "Đã tập 24 buổi" : "Đã tập 31 buổi", "Body/M", "text/secondary")]);
    add(prog, [track, pl]);
    const btn = inst("Button", { Style: on ? "Secondary" : "Primary", State: "Default" });
    btn.setProperties({ [KEYS["Button.Label"]]: on ? "Xem chi tiết gói" : "Gia hạn gói" });
    add(c, [head, prog, btn]);
    for (const n of [head, prog, btn]) fillW(n); fillW(pl); fillW(track);
    pk.push(c);
  }
  makeSet("Package Card", pk, bP, 2, "Thẻ gói tập của hội viên.");

  // ---- Metric card
  const bM = await block(sec.c, "Metric Card", "Chỉ số cơ thể (BODY). Trend: Down · Up · Flat. Theo NFR-04 và G-UX5, mọi chiều thay đổi đều dùng màu trung tính (text/secondary) và câu mô tả sự kiện, không gắn nhãn tốt/xấu.");
  const mt = [];
  const TR = [["Down", "trending-down", "−0,8 kg so với lần trước"], ["Up", "trending-up", "+0,4 kg so với lần trước"], ["Flat", "minus", "Không đổi so với lần trước"]];
  for (const t of TR) {
    const c = comp("Trend=" + t[0], "VERTICAL", { gap: 4, px: 16, py: 16, radius: "lg", fill: "bg/surface", stroke: "border/default", w: 171 });
    const val = af("value", "HORIZONTAL", { gap: 4, align: "MAX" });
    add(val, [await tx("62,4", "Metric/L", "text/primary", { name: "value" }), await tx("kg", "Body/M-Strong", "text/secondary", { name: "unit" })]);
    const d = af("delta", "HORIZONTAL", { gap: 4, align: "CENTER" });
    const dt = await tx(t[2], "Caption", "text/secondary", { name: "delta" });
    add(d, [ic(t[1], "icon/default", 14), dt]);
    add(c, [await tx("Cân nặng", "Overline", "text/tertiary", { name: "metric" }), val, d]); fillW(d); grow(dt); dt.textAutoResize = "HEIGHT";
    mt.push(c);
  }
  const mSet = makeSet("Metric Card", mt, bM, 3, "Thẻ chỉ số – màu trung tính cho mọi xu hướng.");
  textProp(mSet, "Metric", "Cân nặng", "metric"); textProp(mSet, "Value", "62,4", "value"); textProp(mSet, "Unit", "kg", "unit");

  // ---- Progress chart card
  const bG = await block(sec.c, "Progress Chart Card", "Biểu đồ tiến độ cân nặng và % mỡ (UC-BODY-05). Hai đường dùng màu + kiểu nét khác nhau (liền/đứt) để người mù màu vẫn phân biệt được; có chú giải và nhãn trục. Bộ chọn khoảng thời gian dùng Chip.");
  const cc = comp("Progress Chart Card", "VERTICAL", { gap: 16, px: 16, py: 16, radius: "lg", fill: "bg/surface", stroke: "border/default", w: 358 });
  const hd = af("head", "VERTICAL", { gap: 12 });
  const chips = af("range", "HORIZONTAL", { gap: 6 });
  const c1 = inst("Chip", { Selected: "false" }); c1.setProperties({ [KEYS["Chip.Label"]]: "4 tuần" });
  const c2 = inst("Chip", { Selected: "true" }); c2.setProperties({ [KEYS["Chip.Label"]]: "12 tuần" });
  add(chips, [c1, c2]);
  add(hd, [await tx("Cân nặng & % mỡ", "Mobile/H3", "text/primary"), chips]);
  const plot = figma.createFrame(); plot.name = "plot"; plot.resize(326, 150); plot.fills = []; plot.clipsContent = false;
  for (let i = 0; i < 4; i++) { const ln = figma.createLine(); ln.resize(326, 0); ln.y = 10 + i * 40; ln.strokes = [paint("chart/grid")]; ln.strokeWeight = 1; plot.appendChild(ln); }
  const W = [64.2, 63.9, 63.5, 63.6, 63.1, 62.9, 62.8, 62.4], F = [24.0, 23.8, 23.5, 23.6, 23.1, 22.8, 22.9, 22.5];
  const mk = (arr, lo, hi) => arr.map((v, i) => [i * (326 / (arr.length - 1)), 10 + (hi - v) / (hi - lo) * 120]);
  const path = (pts) => "M " + pts.map((p) => p[0].toFixed(1) + " " + p[1].toFixed(1)).join(" L ");
  const lw = figma.createVector(); lw.name = "line weight"; lw.vectorPaths = [{ windingRule: "NONE", data: path(mk(W, 61.5, 64.5)) }];
  lw.strokes = [paint("chart/weight")]; lw.strokeWeight = 3; lw.strokeCap = "ROUND"; lw.strokeJoin = "ROUND"; lw.fills = [];
  const lf = figma.createVector(); lf.name = "line fat"; lf.vectorPaths = [{ windingRule: "NONE", data: path(mk(F, 21.5, 25)) }];
  lf.strokes = [paint("chart/fat")]; lf.strokeWeight = 3; lf.dashPattern = [6, 4]; lf.strokeCap = "ROUND"; lf.fills = [];
  plot.appendChild(lw); plot.appendChild(lf);
  const last = mk(W, 61.5, 64.5)[W.length - 1]; const dot = circle("last point", 10, "chart/weight"); dot.x = last[0] - 5; dot.y = last[1] - 5; plot.appendChild(dot);
  const ax = af("x axis", "HORIZONTAL", { justify: "SPACE_BETWEEN" });
  for (const l of ["T1", "T3", "T5", "T7", "T9", "T12"]) ax.appendChild(await tx(l, "Caption", "text/tertiary"));
  const lg = af("legend", "HORIZONTAL", { gap: 16 });
  const li = async (color, label, dashed) => { const r = af(label, "HORIZONTAL", { gap: 6, align: "CENTER" }); const s = figma.createLine(); s.resize(18, 0); s.strokes = [paint(color)]; s.strokeWeight = 3; if (dashed) s.dashPattern = [4, 3]; add(r, [s, await tx(label, "Caption", "text/secondary")]); return r; };
  add(lg, [await li("chart/weight", "Cân nặng (kg) – 62,4", false), await li("chart/fat", "% mỡ – 22,5", true)]);
  add(cc, [hd, plot, ax, lg]); fillW(hd); fillW(ax);
  bG.appendChild(cc); SETS["Progress Chart Card"] = cc;
  cc.description = "Biểu đồ 2 đường – dữ liệu minh hoạ.";

  // ---- Body metric form
  const bF = await block(sec.c, "Body Metric Form", "Form nhập chỉ số cơ thể (UC-BODY-01). Ghép từ Input; chỉ bắt buộc cân nặng, các chỉ số khác tuỳ chọn để giảm gánh nặng nhập liệu. Có lựa chọn nguồn “Đo InBody tại phòng”.");
  const fm = comp("Body Metric Form", "VERTICAL", { gap: 16, px: 20, py: 20, radius: "lg", fill: "bg/surface", stroke: "border/default", w: 358 });
  const src = af("source", "HORIZONTAL", { gap: 8 });
  const s1 = inst("Chip", { Selected: "true" }); s1.setProperties({ [KEYS["Chip.Label"]]: "Tự nhập" });
  const s2 = inst("Chip", { Selected: "false" }); s2.setProperties({ [KEYS["Chip.Label"]]: "Đo InBody tại phòng" });
  add(src, [s1, s2]);
  add(fm, [await tx("Nhập chỉ số hôm nay", "Mobile/H2", "text/primary"), src]);
  const FI = [["Cân nặng *", "kg", "Filled"], ["% mỡ cơ thể", "%", "Default"], ["Khối lượng cơ", "kg", "Default"], ["Vòng eo", "cm", "Default"]];
  for (const f of FI) {
    const i = inst("Input", { State: f[2] });
    i.setProperties({ [KEYS["Input.Label"]]: f[0], [KEYS["Input.Unit"]]: f[1] });
    fm.appendChild(i); fillW(i);
  }
  const save = inst("Button", { Style: "Primary", State: "Default" }); save.setProperties({ [KEYS["Button.Label"]]: "Lưu chỉ số" });
  fm.appendChild(save); fillW(save);
  const note = await tx("* Bắt buộc. Các chỉ số khác có thể bổ sung sau.", "Caption", "text/tertiary"); fm.appendChild(note); fillW(note);
  bF.appendChild(fm); SETS["Body Metric Form"] = fm; fm.description = "Form chỉ số cơ thể ghép từ Input + Chip + Button.";

  // ---- State block
  const bX = await block(sec.c, "State Block (rỗng / đang tải / lỗi)", "Mọi danh sách đều có 3 trạng thái này (Bước 4 – screen states). Empty: nói lợi ích + 1 CTA. Loading: skeleton giữ bố cục để tránh nhảy layout. Error: nói nguyên nhân có thể và cách thử lại, không đổ lỗi cho người dùng.");
  const sb = [];
  const SB = [["Empty", "sparkles", "Chưa có kế hoạch tập", "Tạo kế hoạch đầu tiên chỉ mất khoảng 2 phút. AI gợi ý dựa trên mục tiêu của bạn.", "Primary", "Tạo kế hoạch"],
    ["Loading", "loader", "Đang tải kế hoạch…", "", null, ""],
    ["Error", "alert-triangle", "Chưa tải được dữ liệu", "Có thể do kết nối mạng chập chờn. Kiểm tra mạng rồi thử lại nhé.", "Secondary", "Thử lại"]];
  for (const s of SB) {
    const c = comp("Type=" + s[0], "VERTICAL", { gap: 12, px: 24, py: 32, radius: "lg", align: "CENTER", fill: "bg/surface", stroke: "border/default", w: 358 });
    if (s[0] === "Loading") {
      for (const w of [310, 240, 280]) { const r = rect("skeleton", w, 16, "bg/surface-muted", "sm"); c.appendChild(r); }
      const card = rect("skeleton card", 310, 72, "bg/surface-muted", "md"); c.appendChild(card);
      c.appendChild(await tx(s[2], "Body/M", "text/tertiary"));
    } else {
      c.appendChild(iconTile(s[1], 56, s[0] === "Error" ? "status/expired/bg" : "brand/subtle", s[0] === "Error" ? "status/expired/fg" : "icon/brand", "full"));
      add(c, [await tx(s[2], "Mobile/H3", "text/primary", { align: "CENTER" })]);
      const d = await tx(s[3], "Body/M", "text/secondary", { align: "CENTER" }); c.appendChild(d); fillW(d);
      const b = inst("Button", { Style: s[4], State: "Default" }); b.setProperties({ [KEYS["Button.Label"]]: s[5] }); c.appendChild(b);
    }
    sb.push(c);
  }
  makeSet("State Block", sb, bX, 3, "Khối trạng thái rỗng/đang tải/lỗi cho danh sách.");
  fitSection(sec); return sec.s;
}

// ---------------------------------------------------------------------
// 6. ĐIỀU HƯỚNG & LỚP PHỦ
// ---------------------------------------------------------------------
async function buildNav(x) {
  const sec = await section("DS · 7 Component – Điều hướng & Lớp phủ", "Điều hướng & lớp phủ",
    "Thành phần điều hướng theo IA Bước 5 (Member: 5 tab với Check-in ở giữa; Trainer: 4 tab; Web: sidebar nhóm) và các lớp phủ: Modal (gồm Lưu ý an toàn AI – NFR-04), Bottom sheet đổi bài (UC-PLAN-10), bảng Admin và màn kết quả Kiosk (UC-CHK-01).", x);

  // ---- Nav item
  const bN = await block(sec.c, "Nav Item (mobile)", "Một ô trên thanh điều hướng dưới: icon 24 + nhãn 11 px, vùng chạm 64×56. Active: nền viên thuốc cam nhạt sau icon, icon và nhãn màu cam đậm + chữ đậm (không chỉ đổi màu).");
  const ni = [];
  for (const st of ["Inactive", "Active"]) {
    const on = st === "Active";
    const c = comp("State=" + st, "VERTICAL", { gap: 4, py: 6, align: "CENTER", w: 72 });
    const pill = af("pill", "HORIZONTAL", { radius: "full", align: "CENTER", justify: "CENTER", fill: on ? "brand/subtle" : null });
    pill.primaryAxisSizingMode = "FIXED"; pill.counterAxisSizingMode = "FIXED"; pill.resize(56, 30);
    pill.appendChild(ic("home", on ? "icon/brand" : "icon/default", 24));
    const lb = await tx("Trang chủ", on ? "Label/Nav-Active" : "Label/Nav", on ? "text/brand" : "text/secondary", { name: "label" });
    add(c, [pill, lb]);
    ni.push(c);
  }
  const niSet = makeSet("Nav Item", ni, bN, 2, "Ô điều hướng dưới. Đổi icon bằng Instance swap.");
  textProp(niSet, "Label", "Trang chủ", "label");
  swapProp(niSet, "Icon", "home", "icon");

  // ---- Bottom nav member
  const bBN = await block(sec.c, "Bottom Nav / Member", "5 đích theo IA: Trang chủ · Lịch tập · Check-in (nút tròn nổi ở giữa – hành động tần suất cao nhất khi đến phòng) · Cơ thể · Tài khoản. Biến thể theo tab đang mở.");
  const TABS = [["Home", "home", "Trang chủ"], ["Schedule", "calendar", "Lịch tập"], ["Body", "body", "Cơ thể"], ["Account", "user", "Tài khoản"]];
  const bns = [];
  for (const act of TABS) {
    const c = comp("Active=" + act[0], "HORIZONTAL", { px: 8, py: 8, align: "CENTER", justify: "SPACE_BETWEEN", fill: "bg/surface", w: 390 });
    c.strokes = [paint("border/default")]; c.strokeWeight = 1; c.strokeTopWeight = 1; c.strokeBottomWeight = 0; c.strokeLeftWeight = 0; c.strokeRightWeight = 0;
    const items = [];
    for (let i = 0; i < TABS.length; i++) {
      const t = TABS[i];
      const n = inst("Nav Item", { State: t[0] === act[0] ? "Active" : "Inactive" });
      n.setProperties({ [KEYS["Nav Item.Label"]]: t[2], [KEYS["Nav Item.Icon"]]: ICON[t[1]].id });
      const iconInst = n.findOne((m) => m.type === "INSTANCE" && m.name === "icon");
      if (iconInst) recolor(iconInst, t[0] === act[0] ? "icon/brand" : "icon/default");
      items.push(n);
      if (i === 1) {
        const ck = af("Check-in", "VERTICAL", { gap: 4, align: "CENTER", w: 72 });
        const btn = af("fab", "HORIZONTAL", { radius: "full", align: "CENTER", justify: "CENTER", fill: "brand/primary" });
        btn.primaryAxisSizingMode = "FIXED"; btn.counterAxisSizingMode = "FIXED"; btn.resize(56, 56);
        btn.appendChild(ic("qr-scan", "text/on-brand", 26)); await eff(btn, "Elevation/2 – Raised");
        add(ck, [btn, await tx("Check-in", "Label/Nav", "text/primary")]);
        items.push(ck);
      }
    }
    add(c, items);
    bns.push(c);
  }
  makeSet("Bottom Nav/Member", bns, bBN, 1, "Thanh điều hướng dưới của Hội viên.");

  // ---- Bottom nav trainer
  const bTN = await block(sec.c, "Bottom Nav / Trainer", "4 đích cho PT trên điện thoại: Hôm nay · Học viên · Lịch hẹn · Tin nhắn. Không có nút Check-in giữa vì PT không check-in như hội viên.");
  const TT = [["Today", "dashboard", "Hôm nay"], ["Clients", "users", "Học viên"], ["Appointments", "calendar", "Lịch hẹn"], ["Messages", "message", "Tin nhắn"]];
  const tns = [];
  for (const act of TT) {
    const c = comp("Active=" + act[0], "HORIZONTAL", { px: 16, py: 8, align: "CENTER", justify: "SPACE_BETWEEN", fill: "bg/surface", w: 390 });
    c.strokes = [paint("border/default")]; c.strokeWeight = 1; c.strokeTopWeight = 1; c.strokeBottomWeight = 0; c.strokeLeftWeight = 0; c.strokeRightWeight = 0;
    for (const t of TT) {
      const n = inst("Nav Item", { State: t[0] === act[0] ? "Active" : "Inactive" });
      n.setProperties({ [KEYS["Nav Item.Label"]]: t[2], [KEYS["Nav Item.Icon"]]: ICON[t[1]].id });
      const iconInst = n.findOne((m) => m.type === "INSTANCE" && m.name === "icon");
      if (iconInst) recolor(iconInst, t[0] === act[0] ? "icon/brand" : "icon/default");
      c.appendChild(n);
    }
    tns.push(c);
  }
  makeSet("Bottom Nav/Trainer", tns, bTN, 1, "Thanh điều hướng dưới của Huấn luyện viên.");

  // ---- Top app bar
  const bA = await block(sec.c, "Top App Bar (mobile)", "Root: lời chào + chuông thông báo (có chấm khi có tin mới) – dùng ở 4 tab gốc. Detail: nút quay lại 48×48 + tiêu đề + hành động phụ – dùng ở màn con.");
  const ab = [];
  for (const tp of ["Root", "Detail"]) {
    const c = comp("Type=" + tp, "HORIZONTAL", { gap: 8, px: tp === "Root" ? 20 : 8, py: 8, align: "CENTER", justify: "SPACE_BETWEEN", fill: "bg/canvas", w: 390 });
    fixH(c, 64); c.primaryAxisSizingMode = "FIXED";
    const iconBtn = (name) => { const b = af("icon button", "HORIZONTAL", { radius: "full", align: "CENTER", justify: "CENTER" }); b.primaryAxisSizingMode = "FIXED"; b.counterAxisSizingMode = "FIXED"; b.resize(48, 48); b.appendChild(ic(name, "icon/default", 24)); return b; };
    if (tp === "Root") {
      const g = af("greeting", "VERTICAL", { gap: 0 });
      add(g, [await tx("Thứ Tư, 16/12", "Caption", "text/tertiary"), await tx("Chào buổi sáng, Hà", "Mobile/H2", "text/primary", { name: "title" })]);
      const bell = iconBtn("bell"); const d = circle("unread", 8, "brand/primary"); bell.appendChild(d); d.layoutPositioning = "ABSOLUTE"; d.x = 30; d.y = 10;
      add(c, [g, bell]);
    } else {
      const t = await tx("Chi tiết buổi tập", "Mobile/H3", "text/primary", { name: "title", align: "CENTER" });
      add(c, [iconBtn("chevron-left"), t, iconBtn("info")]); grow(t);
    }
    ab.push(c);
  }
  makeSet("Top App Bar", ab, bA, 1, "Thanh tiêu đề mobile. Sửa tiêu đề trực tiếp trên instance.");

  // ---- Side nav item (web)
  const bSN = await block(sec.c, "Side Nav Item (web)", "Mục menu Web Admin/Trainer Portal, cao 44 px. Active: nền cam nhạt + vạch cam 3 px bên trái + chữ đậm. Hover chỉ có trên Web.");
  const sn = [];
  for (const st of ["Default", "Hover", "Active"]) {
    const on = st === "Active";
    const c = comp("State=" + st, "HORIZONTAL", { gap: 12, px: 12, py: 10, radius: "md", align: "CENTER", fill: on ? "brand/subtle" : (st === "Hover" ? "bg/surface-muted" : null), w: 248 });
    fixH(c, 44); c.primaryAxisSizingMode = "FIXED";
    const lb = await tx("Hội viên", on ? "Body/M-Strong" : "Body/M", on ? "text/primary" : "text/secondary", { name: "label" });
    add(c, [ic("users", on ? "icon/brand" : "icon/default", 20), lb]); grow(lb);
    if (on) { const bar = rect("indicator", 3, 24, "brand/primary", "full"); c.appendChild(bar); bar.layoutPositioning = "ABSOLUTE"; bar.x = 0; bar.y = 10; }
    sn.push(c);
  }
  const snSet = makeSet("Side Nav Item", sn, bSN, 3, "Mục menu bên trái Web.");
  textProp(snSet, "Label", "Hội viên", "label"); swapProp(snSet, "Icon", "users", "icon");

  // ---- Table row
  const bR = await block(sec.c, "Table Row (Web Admin)", "Dòng bảng Quản lý hội viên (ADM). Header · Default · Hover. Cột trạng thái dùng Status Badge; cột “Lần tập gần nhất” phục vụ lọc hội viên vắng mặt (G-UX1).");
  const COLS = [["Hội viên", 300], ["Gói tập", 200], ["Trạng thái", 180], ["Hết hạn", 140], ["Lần tập gần nhất", 160], ["", 60]];
  const tr = [];
  for (const tp of ["Header", "Default", "Hover"]) {
    const c = comp("Type=" + tp, "HORIZONTAL", { px: 16, align: "CENTER", fill: tp === "Header" ? "bg/surface-muted" : (tp === "Hover" ? "bg/canvas" : "bg/surface"), w: 1072 });
    fixH(c, tp === "Header" ? 44 : 64); c.primaryAxisSizingMode = "FIXED";
    c.strokes = [paint("border/default")]; c.strokeWeight = 1; c.strokeTopWeight = 0; c.strokeLeftWeight = 0; c.strokeRightWeight = 0; c.strokeBottomWeight = 1;
    for (let i = 0; i < COLS.length; i++) {
      const cell = af("col " + (i + 1), "HORIZONTAL", { gap: 12, align: "CENTER", w: COLS[i][1] });
      if (tp === "Header") { if (COLS[i][0]) cell.appendChild(await tx(COLS[i][0], "Body/M-Strong", "text/secondary")); }
      else if (i === 0) {
        const av = af("avatar", "HORIZONTAL", { radius: "full", align: "CENTER", justify: "CENTER", fill: "brand/subtle" }); av.primaryAxisSizingMode = "FIXED"; av.counterAxisSizingMode = "FIXED"; av.resize(36, 36);
        av.appendChild(await tx("TH", "Label/Badge", "text/brand"));
        const nm = af("name", "VERTICAL", { gap: 0 });
        add(nm, [await tx("Nguyễn Thu Hà", "Body/M-Strong", "text/primary"), await tx("0912 345 678", "Caption", "text/tertiary")]);
        add(cell, [av, nm]);
      }
      else if (i === 1) cell.appendChild(await tx("3 tháng · Không giới hạn", "Body/M", "text/primary"));
      else if (i === 2) cell.appendChild(inst("Status Badge", { Status: "Expiring" }));
      else if (i === 3) cell.appendChild(await tx("21/12/2026", "Body/M", "text/primary"));
      else if (i === 4) cell.appendChild(await tx("9 ngày trước", "Body/M", "status/pending/fg"));
      else cell.appendChild(ic("chevron-right", "icon/default", 20));
      c.appendChild(cell);
    }
    tr.push(c);
  }
  makeSet("Table Row", tr, bR, 1, "Dòng bảng dữ liệu Web.");

  // ---- Modal
  const bD = await block(sec.c, "Modal / Dialog", "Confirm: hành động không hoàn tác – nút nguy hiểm nêu rõ hành động (“Huỷ buổi hẹn”), nút an toàn là lựa chọn còn lại. AI Disclaimer (NFR-04): hiện trước khi áp dụng kế hoạch AI lần đầu; yêu cầu tick xác nhận; có lối thoát “Nhờ PT xem trước”.");
  const md = [];
  for (const tp of ["Confirm", "AI Disclaimer"]) {
    const c = comp("Type=" + tp, "VERTICAL", { gap: 16, px: 24, py: 24, radius: "xl", fill: "bg/surface", w: 342 });
    await eff(c, "Elevation/3 – Overlay");
    if (tp === "Confirm") {
      add(c, [await tx("Huỷ buổi hẹn với PT?", "Mobile/H2", "text/primary")]);
      const b = await tx("Buổi 18:00 thứ Năm (19/12) sẽ bị huỷ và PT Minh sẽ nhận được thông báo. Bạn có thể đặt lại sau.", "Body/M", "text/secondary"); c.appendChild(b); fillW(b);
      const row = af("actions", "HORIZONTAL", { gap: 12 });
      const k = inst("Button", { Style: "Secondary", State: "Default" }); k.setProperties({ [KEYS["Button.Label"]]: "Giữ lịch" });
      const d = inst("Button", { Style: "Danger", State: "Default" }); d.setProperties({ [KEYS["Button.Label"]]: "Huỷ buổi hẹn" });
      add(row, [k, d]); c.appendChild(row); fillW(row); grow(k); grow(d);
    } else {
      c.appendChild(iconTile("info", 48, "status/upcoming/bg", "status/upcoming/fg", "full"));
      add(c, [await tx("Lưu ý an toàn trước khi áp dụng", "Mobile/H2", "text/primary")]);
      const b = await tx("Kế hoạch này do AI gợi ý dựa trên mục tiêu và chỉ số bạn cung cấp. Nó không thay thế tư vấn của bác sĩ hay huấn luyện viên. Hãy dừng tập và nghỉ ngơi nếu thấy đau, chóng mặt hoặc khó thở.", "Body/M", "text/secondary"); c.appendChild(b); fillW(b);
      const ck = af("confirm", "HORIZONTAL", { gap: 12, align: "CENTER" });
      const box = af("checkbox", "HORIZONTAL", { radius: "sm", align: "CENTER", justify: "CENTER", fill: "brand/primary" }); box.primaryAxisSizingMode = "FIXED"; box.counterAxisSizingMode = "FIXED"; box.resize(24, 24);
      box.appendChild(ic("check", "text/on-brand", 16));
      add(ck, [box, await tx("Tôi đã đọc và hiểu lưu ý này", "Body/M-Strong", "text/primary")]); c.appendChild(ck);
      const a = inst("Button", { Style: "Primary", State: "Default" }); a.setProperties({ [KEYS["Button.Label"]]: "Áp dụng kế hoạch" });
      const g = inst("Button", { Style: "Ghost", State: "Default" }); g.setProperties({ [KEYS["Button.Label"]]: "Nhờ PT xem trước" });
      add(c, [a, g]); fillW(a); fillW(g);
    }
    md.push(c);
  }
  makeSet("Modal", md, bD, 2, "Hộp thoại xác nhận và Lưu ý an toàn AI.");

  // ---- Bottom sheet swap exercise
  const bBS = await block(sec.c, "Bottom Sheet / Swap Exercise", "Đổi bài trong buổi (UC-PLAN-10): mở ngay tại thẻ bài tập, chỉ hiện 3 bài thay thế cùng nhóm cơ (giảm lựa chọn → giảm tải nhận thức), giữ nguyên số hiệp/lần, 1 nút xác nhận ở vùng ngón cái.");
  const bs = comp("Bottom Sheet/Swap Exercise", "VERTICAL", { gap: 16, px: 20, py: 12, radius: "xl", topOnly: true, fill: "bg/surface", w: 390 });
  await eff(bs, "Elevation/3 – Overlay");
  const grab = af("grabber row", "HORIZONTAL", { justify: "CENTER" }); grab.appendChild(rect("grabber", 36, 4, "border/strong", "full"));
  const hdr = af("header", "VERTICAL", { gap: 4 });
  add(hdr, [await tx("Đổi bài tập", "Mobile/H2", "text/primary"), await tx("Thay cho: Squat với tạ đòn · cùng nhóm Đùi trước, Mông", "Body/M", "text/secondary")]);
  add(bs, [grab, hdr]); fillW(grab);
  const OPTS = [["Bulgarian split squat", "Tạ đơn · Phù hợp khi máy squat đang bận", true], ["Leg press", "Máy · Dễ kiểm soát tư thế", false], ["Goblet squat", "Tạ đơn · Nhẹ hơn, tập trung kỹ thuật", false]];
  for (const o of OPTS) {
    const row = af(o[0], "HORIZONTAL", { gap: 12, px: 12, py: 12, radius: "md", align: "CENTER", fill: o[2] ? "brand/subtle" : "bg/surface", stroke: o[2] ? "brand/primary" : "border/default" });
    const inf = af("info", "VERTICAL", { gap: 2 });
    add(inf, [await tx(o[0], "Body/L-Strong", "text/primary"), await tx(o[1], "Caption", "text/secondary")]);
    const radio = af("radio", "HORIZONTAL", { radius: "full", align: "CENTER", justify: "CENTER", stroke: o[2] ? "brand/primary" : "border/strong", sw: 2 }); radio.primaryAxisSizingMode = "FIXED"; radio.counterAxisSizingMode = "FIXED"; radio.resize(22, 22);
    if (o[2]) radio.appendChild(circle("dot", 10, "brand/primary"));
    add(row, [iconTile("dumbbell", 44, "bg/surface-muted", "icon/default"), inf, radio]); grow(inf);
    bs.appendChild(row); fillW(row);
  }
  const nt = await tx("Số hiệp, số lần và thời gian nghỉ được giữ nguyên.", "Caption", "text/tertiary"); bs.appendChild(nt); fillW(nt);
  const cf = inst("Button", { Style: "Primary", State: "Default" }); cf.setProperties({ [KEYS["Button.Label"]]: "Đổi sang bài này" }); bs.appendChild(cf); fillW(cf);
  bBS.appendChild(bs); SETS["Bottom Sheet/Swap Exercise"] = bs; bs.description = "Bottom sheet đổi bài trong buổi – UC-PLAN-10.";

  // ---- Kiosk result
  const bKR = await block(sec.c, "Kiosk Check-in Result", "Kết quả check-in khuôn mặt (UC-CHK-01, phản hồi < 2 giây – NFR-01). Success: chào tên + thông tin gói, tự quay lại sau 3 giây. Expired: nói rõ ngày hết hạn và việc cần làm, không dùng từ “bị từ chối”. Not recognized: hướng dẫn đứng lại hoặc chuyển sang quét QR (UC-CHK-02).");
  const KR = [["Success", "kiosk/success", "check", "Chào mừng, Thu Hà!", "Check-in lúc 18:02 · Gói 3 tháng còn 56 ngày", null, "Tự quay lại màn hình chính sau 3 giây"],
    ["Expired", "kiosk/warning", "alert-triangle", "Gói tập đã hết hạn", "Gói của bạn hết hạn ngày 01/12/2026. Lễ tân sẽ hỗ trợ gia hạn ngay tại quầy.", "Secondary", ""],
    ["Not recognized", "kiosk/error", "face-scan", "Chưa nhận diện được", "Hãy đứng thẳng, nhìn vào camera và bỏ khẩu trang/kính râm. Hoặc dùng mã QR trong ứng dụng.", "Primary", ""]];
  const kr = [];
  for (const k of KR) {
    const c = comp("Result=" + k[0], "VERTICAL", { gap: 24, px: 48, py: 48, radius: "xl", align: "CENTER", fill: "kiosk/surface", w: 720 });
    const ring = af("status", "HORIZONTAL", { radius: "full", align: "CENTER", justify: "CENTER", fill: k[1] }); ring.primaryAxisSizingMode = "FIXED"; ring.counterAxisSizingMode = "FIXED"; ring.resize(120, 120);
    ring.appendChild(ic(k[2], "kiosk/bg", 60));
    c.appendChild(ring);
    const t = await tx(k[3], "Kiosk/Title", "kiosk/text-primary", { align: "CENTER" }); c.appendChild(t);
    const b = await tx(k[4], "Kiosk/Body", "kiosk/text-secondary", { align: "CENTER" }); c.appendChild(b); fillW(b);
    if (k[5]) c.appendChild(inst("Button/Kiosk", { Style: k[5] }));
    if (k[6]) c.appendChild(await tx(k[6], "Body/L", "kiosk/text-secondary"));
    kr.push(c);
  }
  const krSet = makeSet("Kiosk Check-in Result", kr, bKR, 3, "Màn hình kết quả check-in trên Kiosk.");
  krSet.fills = [paint("kiosk/bg")];
  fitSection(sec); return sec.s;
}

// ---------------------------------------------------------------------
// 7. MAIN
// ---------------------------------------------------------------------
async function main() {
  const fonts = [[BV, "Regular"], [BV, "Medium"], [BV, "SemiBold"], [BV, "Bold"], [BC, "SemiBold"], [BC, "Bold"], ["Inter", "Regular"]];
  for (const f of fonts) {
    try { await figma.loadFontAsync({ family: f[0], style: f[1] }); }
    catch (e) { figma.closePlugin("Không tải được font " + f[0] + " " + f[1] + ". Hãy bật Google Fonts trong Figma rồi chạy lại."); return; }
  }
  await ensureFoundations();

  let page = figma.root.children.find((p) => p.name === "01 Design System");
  if (!page) { page = figma.root.children[0]; page.name = "01 Design System"; }
  await figma.setCurrentPageAsync(page);
  for (const n of page.children.slice()) if (n.type === "SECTION" && n.name.indexOf("DS · ") === 0) n.remove();

  const steps = [["Nguyên tắc", buildCover], ["Màu", buildColor], ["Chữ", buildType], ["Khoảng cách", buildSpacing], ["Icon", buildIcons],
    ["Component cơ bản", buildBasics], ["Component nội dung", buildContent], ["Điều hướng & lớp phủ", buildNav]];
  let x = 0; const built = [];
  for (const s of steps) {
    try {
      figma.notify("Đang dựng: " + s[0] + "…", { timeout: 1500 });
      const node = await s[1](x);
      x = node.x + node.width + 200; built.push(node);
    } catch (e) {
      ERR.push(s[0] + ": " + (e && e.message ? e.message : String(e)));
      if (s[0] === "Icon") break; // component phụ thuộc icon
    }
  }
  if (built.length) figma.viewport.scrollAndZoomIntoView(built.slice(0, 1));
  const msg = ERR.length ? ("Xong một phần. Lỗi: " + ERR.join(" | ")) : ("Đã dựng xong Design System: " + built.length + " section, " + Object.keys(SETS).length + " component, " + Object.keys(ICON).length + " icon.");
  figma.closePlugin(msg);
}
main().catch((e) => figma.closePlugin("Lỗi: " + (e && e.message ? e.message : String(e))));
