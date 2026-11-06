const NS = "bblib";
const FONT = { family: "Inter", style: "Regular" };
const BOLD = { family: "Inter", style: "Bold" };
const TITLE_BAR = 12;
const HEADER = 12;
const TAB_STRIP = 14;

const DEFAULT_SIZES = {
  panel: [100, 60], scroll: [120, 80], window: [200, 120], tabs: [160, 100], form: [200, 80],
  label: [60, 10], text: [120, 20], section: [100, 12], button: [60, 14], checkbox: [80, 12],
  slider: [100, 14], cycle: [70, 14], dropdown: [90, 14], textfield: [100, 14], intfield: [60, 14],
  decimalfield: [60, 14], textarea: [120, 40], idfield: [120, 14], separator: [100, 3], spacer: [8, 8],
  image: [16, 16], item: [18, 18], progress: [60, 8]
};
const DEFAULT_LAYOUT = { panel: "absolute", scroll: "vertical", window: "vertical" };
const CONTAINERS = new Set(["panel", "scroll", "window", "tabs", "form"]);
const TEXT_TYPES = new Set(["label", "text", "section"]);

const COLORS = {
  window: 0x16191c, panel: 0x1b1f23, inset: 0x0e1113, header: 0x12403c, borderOut: 0x9ba3a9,
  borderSoft: 0x454c52, text: 0xe4e9ec, dim: 0x8c969c, accent: 0x35f1d7, button: 0x2a3036, black: 0x000000
};

figma.showUI(__html__, { width: 380, height: 430 });

figma.ui.onmessage = async (msg) => {
  if (msg.type !== "create") return;
  try {
    const frame = await create(msg.json, msg.scale);
    figma.ui.postMessage({ type: "done", message: "Created " + frame.name });
  } catch (e) {
    figma.ui.postMessage({ type: "error", message: String((e && e.message) || e) });
  }
};

async function create(text, scale) {
  let doc;
  try {
    doc = JSON.parse(text);
  } catch (e) {
    throw new Error("That is not JSON. Use File > Copy layout JSON in the editor.");
  }
  if (!doc || typeof doc.root !== "object") throw new Error("That JSON has no root widget.");
  await figma.loadFontAsync(FONT);
  await figma.loadFontAsync(BOLD);
  const ctx = { s: scale };
  const rootSize = hasSize(doc.root) ? sizeOf(doc.root) : [doc.width || 240, doc.height || 160];
  const frame = build(doc.root, ctx, rootSize);
  frame.setSharedPluginData(NS, "document", JSON.stringify({ name: doc.name, width: doc.width, height: doc.height }));
  const center = figma.viewport.center;
  frame.x = Math.round(center.x - frame.width / 2);
  frame.y = Math.round(center.y - frame.height / 2);
  figma.currentPage.appendChild(frame);
  figma.currentPage.selection = [frame];
  figma.viewport.scrollAndZoomIntoView([frame]);
  return frame;
}

function props(node) {
  return node.props || {};
}

function layoutOf(node) {
  return node.layout || {};
}

function hasSize(node) {
  const p = props(node);
  return p.w !== undefined || p.h !== undefined;
}

function sizeOf(node) {
  const p = props(node);
  const l = layoutOf(node);
  const d = DEFAULT_SIZES[node.type] || [60, 14];
  const w = p.w !== undefined ? p.w : l.width !== undefined && l.width >= 0 ? l.width : d[0];
  const h = p.h !== undefined ? p.h : l.height !== undefined && l.height >= 0 ? l.height : d[1];
  return [Math.max(1, w), Math.max(1, h)];
}

function rgb(hex) {
  return { r: ((hex >> 16) & 255) / 255, g: ((hex >> 8) & 255) / 255, b: (hex & 255) / 255 };
}

function solid(hex) {
  return [{ type: "SOLID", color: rgb(hex) }];
}

function parseColor(text, fallback) {
  if (typeof text !== "string") return fallback;
  const m = text.trim().match(/^#?([0-9a-fA-F]{6})([0-9a-fA-F]{2})?$/);
  if (!m) return fallback;
  return parseInt(m[2] ? text.trim().replace("#", "").substring(2) : m[1], 16);
}

function nameOf(node) {
  return node.id ? node.type + "#" + node.id : node.type;
}

function store(target, node) {
  const copy = { type: node.type };
  if (node.id) copy.id = node.id;
  if (node.props && Object.keys(node.props).length) copy.props = node.props;
  if (node.layout && Object.keys(node.layout).length) copy.layout = node.layout;
  target.setSharedPluginData(NS, "node", JSON.stringify(copy));
}

function helper(target) {
  target.setSharedPluginData(NS, "helper", "1");
  return target;
}

function plainFrame(w, h) {
  const f = figma.createFrame();
  f.resize(Math.max(1, w), Math.max(1, h));
  f.fills = [];
  f.clipsContent = false;
  return f;
}

function rect(x, y, w, h, color) {
  const r = figma.createRectangle();
  r.resize(Math.max(0.01, w), Math.max(0.01, h));
  r.x = x;
  r.y = y;
  r.fills = solid(color);
  return r;
}

function textNode(ctx, characters, color, bold) {
  const t = figma.createText();
  t.fontName = bold ? BOLD : FONT;
  t.fontSize = 8 * ctx.s;
  t.characters = characters === undefined || characters === null || characters === "" ? " " : String(characters);
  t.fills = solid(color);
  t.textAutoResize = "WIDTH_AND_HEIGHT";
  return t;
}

function build(node, ctx, forcedSize) {
  const size = forcedSize || sizeOf(node);
  let result;
  if (TEXT_TYPES.has(node.type)) {
    result = buildText(node, ctx, size);
  } else if (CONTAINERS.has(node.type)) {
    result = buildContainer(node, ctx, size);
  } else {
    result = buildLeaf(node, ctx, size);
  }
  result.name = nameOf(node);
  store(result, node);
  return result;
}

function buildText(node, ctx, size) {
  const p = props(node);
  const style = p.style || (node.type === "section" ? "header" : "normal");
  const color = parseColor(p.color, style === "dim" ? COLORS.dim : COLORS.text);
  const t = textNode(ctx, p.text !== undefined ? p.text : node.type === "section" ? "Section" : "Label", color, style === "title" || style === "header");
  if (node.type === "text") {
    t.resize(size[0] * ctx.s, t.height);
    t.textAutoResize = "HEIGHT";
  } else if (hasSize(node)) {
    t.textAutoResize = "NONE";
    t.resize(size[0] * ctx.s, size[1] * ctx.s);
  }
  if (p.align === "center") t.textAlignHorizontal = "CENTER";
  if (p.align === "end") t.textAlignHorizontal = "RIGHT";
  return t;
}

function chromeOf(node) {
  const p = props(node);
  if (node.type === "window") return "window";
  return p.chrome || "none";
}

function insetOf(chrome) {
  return chrome === "window" ? 2 : chrome === "panel" || chrome === "inset" ? 1 : 0;
}

function buildContainer(node, ctx, size) {
  const s = ctx.s;
  const p = props(node);
  const f = plainFrame(size[0] * s, size[1] * s);
  f.clipsContent = true;
  const chrome = chromeOf(node);
  if (chrome === "window") {
    f.fills = solid(COLORS.window);
    f.strokes = solid(COLORS.borderOut);
    f.strokeWeight = s;
  } else if (chrome === "panel") {
    f.fills = solid(COLORS.panel);
    f.strokes = solid(COLORS.borderSoft);
    f.strokeWeight = s;
  } else if (chrome === "inset") {
    f.fills = solid(COLORS.inset);
    f.strokes = solid(COLORS.black);
    f.strokeWeight = s;
  }
  const inset = insetOf(chrome);
  const padding = p.padding || 0;
  let top = inset + padding;
  const decorations = [];
  if (node.type === "window") {
    decorations.push(helper(rect(inset * s, inset * s, (size[0] - inset * 2) * s, TITLE_BAR * s, COLORS.header)));
    const title = helper(textNode(ctx, p.title !== undefined ? p.title : "Window", COLORS.text, false));
    title.name = "title";
    title.x = (inset + 4) * s;
    title.y = (inset + 2) * s;
    decorations.push(title);
    top += TITLE_BAR;
  }
  if (p.header) {
    decorations.push(helper(rect(inset * s, (top - padding) * s, (size[0] - inset * 2) * s, HEADER * s, COLORS.header)));
    const header = helper(textNode(ctx, p.header, COLORS.text, false));
    header.x = (inset + 4) * s;
    header.y = (top - padding + 2) * s;
    decorations.push(header);
    top += HEADER;
  }
  const side = inset + padding;
  const layout = node.type === "form" || node.type === "tabs" ? "vertical" : p.layout || DEFAULT_LAYOUT[node.type] || "absolute";
  const gap = node.type === "form" ? (p.gap !== undefined ? p.gap : 4) : node.type === "tabs" ? 0 : p.gap || 0;
  const children = node.children || [];

  if (layout === "vertical" || layout === "horizontal" || layout === "flow" || layout === "grid" || layout === "table") {
    f.layoutMode = layout === "vertical" ? "VERTICAL" : "HORIZONTAL";
    if (layout === "flow" || layout === "grid" || layout === "table") {
      f.layoutWrap = "WRAP";
      f.counterAxisSpacing = gap * s;
    }
    f.primaryAxisSizingMode = "FIXED";
    f.counterAxisSizingMode = "FIXED";
    f.resize(size[0] * s, size[1] * s);
    f.itemSpacing = gap * s;
    f.paddingLeft = side * s;
    f.paddingRight = side * s;
    f.paddingTop = top * s;
    f.paddingBottom = side * s;
    if (p.mainAlign === "center") f.primaryAxisAlignItems = "CENTER";
    if (p.mainAlign === "end") f.primaryAxisAlignItems = "MAX";
    if (p.crossAlign === "center") f.counterAxisAlignItems = "CENTER";
    if (p.crossAlign === "end") f.counterAxisAlignItems = "MAX";
    f.setSharedPluginData(NS, "mode", f.layoutMode + (f.layoutWrap === "WRAP" ? "_WRAP" : ""));
    for (const d of decorations) {
      f.appendChild(d);
      d.layoutPositioning = "ABSOLUTE";
    }
    if (node.type === "tabs") {
      addTabStrip(f, children, ctx);
    }
    const contentW = size[0] - side * 2;
    const contentH = size[1] - top - side;
    children.forEach((child, index) => addLinearChild(f, node, child, index, ctx, layout, contentW, contentH, gap));
  } else {
    f.layoutMode = "NONE";
    f.setSharedPluginData(NS, "mode", "NONE");
    f.setSharedPluginData(NS, "originX", String(side));
    f.setSharedPluginData(NS, "originY", String(top));
    for (const d of decorations) f.appendChild(d);
    const contentW = size[0] - side * 2;
    const contentH = size[1] - top - side;
    for (const child of children) {
      const c = build(child, ctx);
      f.appendChild(c);
      const cp = props(child);
      const cs = sizeOf(child);
      let x = cp.x || 0;
      let y = cp.y || 0;
      if (layout === "anchor") {
        const l = layoutOf(child);
        const anchor = l.anchor || "top_left";
        const baseX = anchor.endsWith("right") ? contentW - cs[0] : anchor.endsWith("center") ? Math.floor((contentW - cs[0]) / 2) : 0;
        const baseY = anchor.startsWith("bottom") ? contentH - cs[1] : anchor.startsWith("center") ? Math.floor((contentH - cs[1]) / 2) : 0;
        x = baseX + (l.offsetX || 0);
        y = baseY + (l.offsetY || 0);
      }
      c.x = (side + x) * s;
      c.y = (top + y) * s;
    }
  }
  return f;
}

function addTabStrip(f, pages, ctx) {
  const s = ctx.s;
  const strip = helper(plainFrame(10, TAB_STRIP * s));
  strip.name = "tabs";
  strip.layoutMode = "HORIZONTAL";
  strip.itemSpacing = 2 * s;
  strip.counterAxisAlignItems = "CENTER";
  strip.paddingLeft = 2 * s;
  strip.fills = solid(COLORS.panel);
  pages.forEach((page, index) => {
    const title = layoutOf(page).tab || page.id || "Tab " + (index + 1);
    const t = helper(textNode(ctx, title, index === 0 ? COLORS.accent : COLORS.dim, false));
    strip.appendChild(t);
  });
  f.appendChild(strip);
  strip.layoutSizingHorizontal = "FILL";
  strip.layoutSizingVertical = "FIXED";
}

function addLinearChild(f, parent, child, index, ctx, layout, contentW, contentH, gap) {
  const s = ctx.s;
  const parentProps = props(parent);
  const l = layoutOf(child);
  if (parent.type === "form") {
    if (child.type !== "section" && l.label !== undefined) {
      const row = helper(plainFrame(10, 10));
      row.name = "row";
      row.layoutMode = "HORIZONTAL";
      row.itemSpacing = 4 * s;
      row.counterAxisAlignItems = "CENTER";
      row.primaryAxisSizingMode = "FIXED";
      row.counterAxisSizingMode = "AUTO";
      const label = helper(textNode(ctx, l.label, COLORS.dim, false));
      label.textAutoResize = "HEIGHT";
      const labelWidth = parentProps.labelWidth > 0 ? parentProps.labelWidth : 60;
      label.resize(labelWidth * s, label.height);
      row.appendChild(label);
      const c = build(child, ctx, [sizeOf(child)[0], l.height > 0 ? l.height : 14]);
      row.appendChild(c);
      c.layoutSizingHorizontal = "FILL";
      f.appendChild(row);
      row.layoutSizingHorizontal = "FILL";
    } else {
      const c = build(child, ctx, [sizeOf(child)[0], l.height > 0 ? l.height : sizeOf(child)[1]]);
      f.appendChild(c);
      c.layoutSizingHorizontal = "FILL";
    }
    return;
  }
  if (parent.type === "tabs") {
    const c = build(child, ctx, [contentW, Math.max(1, contentH - TAB_STRIP)]);
    f.appendChild(c);
    c.layoutSizingHorizontal = "FILL";
    c.layoutSizingVertical = "FILL";
    c.visible = index === 0;
    return;
  }
  let forced;
  if (layout === "grid") {
    const columns = Math.max(1, parentProps.columns || 2);
    const rows = Math.max(1, parentProps.rows || 1);
    const cw = parentProps.cellWidth > 0 ? parentProps.cellWidth : Math.floor((contentW - gap * (columns - 1)) / columns);
    const ch = parentProps.cellHeight > 0 ? parentProps.cellHeight : Math.floor((contentH - gap * (rows - 1)) / rows);
    forced = [cw, ch];
  }
  const c = build(child, ctx, forced);
  f.appendChild(c);
  if (layout !== "vertical" && layout !== "horizontal") return;
  const vertical = layout === "vertical";
  const isText = c.type === "TEXT";
  if (l.weight > 0) {
    if (vertical) c.layoutSizingVertical = "FILL";
    else c.layoutSizingHorizontal = "FILL";
  } else if (isText && (vertical ? l.height === undefined : l.width === undefined)) {
    if (vertical) c.layoutSizingVertical = "HUG";
    else c.layoutSizingHorizontal = "HUG";
  }
  if (l.fill || parentProps.fillCross) {
    if (vertical) c.layoutSizingHorizontal = "FILL";
    else c.layoutSizingVertical = "FILL";
  }
}

function buildLeaf(node, ctx, size) {
  const s = ctx.s;
  const p = props(node);
  const w = size[0] * s;
  const h = size[1] * s;
  const f = plainFrame(w, h);
  f.clipsContent = true;
  const centered = (t) => {
    t.x = Math.round((w - t.width) / 2);
    t.y = Math.round((h - t.height) / 2);
  };
  const leftAligned = (t, pad) => {
    t.x = pad * s;
    t.y = Math.round((h - t.height) / 2);
  };
  switch (node.type) {
    case "button":
    case "cycle":
    case "dropdown": {
      f.fills = solid(COLORS.button);
      f.strokes = solid(COLORS.borderSoft);
      f.strokeWeight = s;
      const isButton = node.type === "button";
      const value = isButton ? (p.label !== undefined ? p.label : "Button") : p.value || (p.options && p.options[0]) || "Option";
      const t = textNode(ctx, value, COLORS.text, false);
      t.name = isButton ? "label" : p.value ? "value" : "option";
      f.appendChild(t);
      centered(t);
      break;
    }
    case "checkbox": {
      const box = rect(0, Math.round((h - 9 * s) / 2), 9 * s, 9 * s, COLORS.inset);
      box.strokes = solid(COLORS.borderSoft);
      box.strokeWeight = s;
      f.appendChild(box);
      if (p.checked) f.appendChild(rect(2 * s, box.y + 2 * s, 5 * s, 5 * s, COLORS.accent));
      const t = textNode(ctx, p.label !== undefined ? p.label : "Checkbox", COLORS.text, false);
      t.name = "label";
      f.appendChild(t);
      leftAligned(t, 12);
      break;
    }
    case "textfield":
    case "intfield":
    case "decimalfield":
    case "idfield":
    case "textarea": {
      f.fills = solid(COLORS.inset);
      f.strokes = solid(COLORS.borderSoft);
      f.strokeWeight = s;
      const hintKey = node.type === "textarea" ? "placeholder" : "hint";
      const hasValue = p.value !== undefined && p.value !== "";
      const text = hasValue ? p.value : p[hintKey];
      if (text !== undefined && text !== "") {
        const t = textNode(ctx, text, hasValue ? COLORS.text : COLORS.dim, false);
        t.name = hasValue ? "value" : hintKey;
        f.appendChild(t);
        if (node.type === "textarea") {
          t.x = 3 * s;
          t.y = 3 * s;
        } else {
          leftAligned(t, 3);
        }
      }
      break;
    }
    case "slider": {
      const min = p.min !== undefined ? p.min : 0;
      const max = p.max !== undefined ? p.max : 1;
      const value = p.value !== undefined ? p.value : min;
      const fraction = max > min ? Math.min(1, Math.max(0, (value - min) / (max - min))) : 0;
      f.fills = solid(COLORS.inset);
      f.strokes = solid(COLORS.borderSoft);
      f.strokeWeight = s;
      f.appendChild(rect(Math.round(fraction * (w - 4 * s)), 0, 4 * s, h, COLORS.accent));
      if (p.label) {
        const t = textNode(ctx, p.label, COLORS.text, false);
        t.name = "label";
        f.appendChild(t);
        centered(t);
      }
      break;
    }
    case "separator": {
      const vertical = p.axis === "vertical";
      f.appendChild(vertical ? rect(Math.round(w / 2), 0, s, h, COLORS.borderSoft) : rect(0, Math.round(h / 2), w, s, COLORS.borderSoft));
      break;
    }
    case "spacer": {
      f.strokes = solid(COLORS.borderSoft);
      f.strokeWeight = 1;
      f.dashPattern = [2, 2];
      break;
    }
    case "progress": {
      const value = p.value !== undefined ? p.value : 0.5;
      f.fills = solid(COLORS.inset);
      f.strokes = solid(COLORS.borderSoft);
      f.strokeWeight = s;
      if (p.vertical) {
        const fill = Math.round(h * Math.min(1, Math.max(0, value)));
        f.appendChild(rect(0, h - fill, w, fill, COLORS.accent));
      } else {
        f.appendChild(rect(0, 0, Math.round(w * Math.min(1, Math.max(0, value))), h, COLORS.accent));
      }
      break;
    }
    case "item":
    case "image": {
      const key = node.type === "item" ? "item" : "sprite";
      f.fills = solid(node.type === "item" ? COLORS.inset : 0x333a40);
      f.strokes = solid(COLORS.borderSoft);
      f.strokeWeight = s;
      if (p[key]) {
        const t = textNode(ctx, p[key], COLORS.dim, false);
        t.fontSize = Math.max(4, 3 * s);
        t.name = key;
        f.appendChild(t);
        t.x = s;
        t.y = s;
      }
      break;
    }
    default: {
      f.fills = solid(COLORS.panel);
      f.strokes = solid(COLORS.borderSoft);
      f.strokeWeight = s;
      const t = textNode(ctx, node.type, COLORS.dim, false);
      f.appendChild(t);
      centered(t);
    }
  }
  return f;
}
