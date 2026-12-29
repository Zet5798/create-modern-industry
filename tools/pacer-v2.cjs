// Foundry 2027 v2.0 PACER source art (standalone generator so existing
// FoundryModels.java and the custom [-16..32] 5x5x1 Mega Turbine are untouched).
// Run with Node 22+ from project root, then run `./gradlew runData --offline`.
const fs = require('node:fs'), z = require('node:zlib');
const dirs = ['north', 'south', 'west', 'east', 'up', 'down'];
const colors = {
  iron: '161820 272a34 3a3f4b 555d68 707a81 959d9e c2c7ba',
  black: '0f1119 161922 232730 2f3540 454851 636975 909799',
  pewter: '262533 424450 636975 858d90 aab4ae cecec0 e8e6d3',
  steel: '202634 363e4e 626f7d 889aa0 b8c7c4 e3ebe1 fffaea',
  red: '421d1c 672f24 97422b c45532 e0824f f0ac6d ffda96',
  copper: '391f23 6c3427 9b5235 be6e46 dc8f5e f5b576 ffd99a',
  brass: '3c241e 674020 95602b c28e40 e0b55c f6d680 fff1b6',
  teal: '10252b 183840 205458 2b7371 4c9389 79b29d b0d4b8',
  enamel: '132128 203337 2a4548 375858 547472 779488 a5b6a0',
  white: '433637 786352 a78f72 cfb998 e9d6ad f7eac5 fffbe1',
  jade: '0b2f36 115254 167f78 2eb797 66dcad a3f5c2 e8ffe1',
  sky: '172738 1f4562 32769a 64adc5 94d4e4 c5ede8 fffdea',
  fire: '450f17 852320 c53d1e f27726 ffad3b ffda67 fff6b5',
  blue: '161a3d 143b69 206895 339fce 6cddf9 a2f5ff f4ffff',
  violet: '201831 453054 71477f 9766ac b68bcd ecd2f8 fff2ff',
};
for (const [m, c] of Object.entries(colors)) colors[m] = c.split(' ').map(v => parseInt(v, 16));

const boards = {}, tiles = {};
let model;
function begin(id) { model = boards[id] = []; }
function box(mat, x, y, z0, X, Y, Z, faces = {}, rot = null) {
  if (Math.min(x, y, z0) < 0 || Math.max(X, Y, Z) > 16) throw Error(mat + ' extends outside the block');
  const dims = [X - x, Y - y, Z - z0];
  if (Math.min(...dims) <= 0 || Math.max(...dims) > 16) throw Error(mat + ' ' + dims);
  const el = { from: [x, y, z0], to: [X, Y, Z], faces: {} };
  if (rot) el.rotation = rot;
  for (let i = 0; i < 6; i++) {
    const dir = dirs[i], key = faces[dir] || mat;
    const w = Math.min(16, Math.max(1, Math.round(dims[i === 2 || i === 3 ? 2 : 0])));
    const h = Math.min(16, Math.max(1, Math.round(dims[i < 4 ? 1 : 2])));
    const id = key + '_' + w + '_' + h;
    tiles[id] ??= { w, h, key, id };
    el.faces[dir] = id;
  }
  model.push(el);
}
const rot = (axis, angle, ...origin) => ({ axis, angle, origin });
function bearing(x) {
  const pos = x ? 16 : 0, dir = x ? 'east' : 'west', sign = x ? -1 : 1;
  const sleeve = (m, d, t, w, face) =>
    box(m, Math.min(pos + sign * d, pos + sign * (d + t)), 8 - w / 2, 8 - w / 2,
      Math.max(pos + sign * d, pos + sign * (d + t)), 8 + w / 2, 8 + w / 2, { [dir]: face });
  sleeve('iron', 1.25, 2.25, 8, 'iron.bolts');
  sleeve('brass', 0.5, 0.75, 6, 'brass.port');
  sleeve('black', 0.15, 0.35, 5, 'black.port');
}
function bearings() { bearing(0); bearing(1); }
function stud(x, y, z0, m = 'brass') { box(m, x, y, z0, x + 1, y + 1, z0 + 1); }
function rims(axis, mid, r, thick, a, b, m) {
  const half = r * Math.tan(Math.PI / 8);
  for (const i of [-1, 1]) for (const tilt of [0, 45]) for (const side of [0, 1]) {
    const A = i * r, B = i * (r - thick);
    const lo = Math.min(A, B), hi = Math.max(A, B);
    const u = side ? [lo, hi] : [-half, half], v = side ? [-half, half] : [lo, hi];
    const [x, y, z0] = mid;
    const pts = axis === 'z'
      ? [x + u[0], y + v[0], a, x + u[1], y + v[1], b]
      : [x + u[0], a, z0 + v[0], x + u[1], b, z0 + v[1]];
    if (tilt) { pts[axis === 'z' ? 2 : 1] += 0.02; pts[axis === 'z' ? 5 : 4] -= 0.02; }
    box(m, ...pts, {}, tilt ? rot(axis, 45, x, y, z0) : null);
  }
}
function gauge(x, y, z0, w = 5) {
  box('black', x - w / 2 - 0.4, y - w / 2 - 0.4, z0 + 0.55, x + w / 2 + 0.4, y + w / 2 + 0.4, z0 + 1.5);
  box('brass', x - w / 2, y - w / 2, z0, x + w / 2, y + w / 2, z0 + 0.55, { north: 'white.dial' });
}
const ring = (axis, r, t, a, b, m) => rims(axis, [8, 8, 8], r, t, a, b, m);
function plate(m, y, h, opening, faces = {}) {
  for (const x of [0, 16 - opening]) box(m, x, y, 0, x + opening, y + h, 16, faces);
  for (const z0 of [0, 16 - opening]) box(m, opening, y, z0, 16 - opening, y + h, z0 + opening, faces);
}
function feet(y) {
  for (const x of [1, 14]) for (const z0 of [1, 14]) stud(x, y, z0, 'steel');
}

// --- Borehole Casing (solid & windowed, raw & assembled) ---
for (const windowed of [false, true]) {
  for (const assembled of [false, true]) {
    const name = 'borehole_casing' + (windowed ? '_windowed' : '') + (assembled ? '_assembled' : '');
    begin(name);
    const band = assembled ? 'brass' : 'teal';
    const bandFace = assembled ? 'brass.hazard' : 'teal.bolts';
    plate('steel', 0, 1.5, 3, { up: 'iron.bolts', down: 'iron.bolts' });
    plate(band, 14.5, 1.5, 3, { north: bandFace, south: bandFace, east: bandFace, west: bandFace });
    if (windowed) {
      for (const x of [0, 13.2]) for (const z0 of [0, 13.2])
        box('iron', x, 1.5, z0, x + 2.8, 14.5, z0 + 2.8,
          { north: 'iron.beam', south: 'iron.beam', east: 'iron.beam', west: 'iron.beam' });
      box('sky.glass', 2.8, 1.6, 1.4, 13.2, 14.4, 2.2);
      box('sky.glass', 2.8, 1.6, 13.8, 13.2, 14.4, 14.6);
      box('sky.glass', 1.4, 1.6, 2.8, 2.2, 14.4, 13.2);
      box('sky.glass', 13.8, 1.6, 2.8, 14.6, 14.4, 13.2);
      box('copper', 2.5, 1.5, 2.5, 3.6, 14.5, 3.6, { north: 'copper.flute', west: 'copper.flute' });
      box('violet', 12.4, 1.5, 12.4, 13.5, 14.5, 13.5, { south: 'violet.tube', east: 'violet.tube' });
      if (assembled) {
        for (const x of [0.6, 14.4]) for (const z0 of [0.6, 14.4])
          box('brass', x, 7.2, z0, x + 1, 8.8, z0 + 1);
      }
    } else {
      // Recessed iron riser core (inset 0.6 px on all 4 sides) so the bolted corner
      // flanges and 4 color-coded fluid circuit channels stand proud with zero z-fighting.
      for (const x of [0, 13.4]) for (const z0 of [0, 13.4])
        box('iron', x, 1.5, z0, x + 2.6, 14.5, z0 + 2.6,
          { north: 'iron.beam', south: 'iron.beam', east: 'iron.beam', west: 'iron.beam' });
      box('iron', 2.6, 1.5, 0.7, 13.4, 14.5, 2.8, { north: 'iron.bolts' });
      box('iron', 2.6, 1.5, 13.2, 13.4, 14.5, 15.3, { south: 'iron.bolts' });
      box('iron', 0.7, 1.5, 2.6, 2.8, 14.5, 13.4, { west: 'iron.bolts' });
      box('iron', 13.2, 1.5, 2.6, 15.3, 14.5, 13.4, { east: 'iron.bolts' });
      const mid = assembled ? 'brass' : 'pewter';
      const midFace = assembled ? 'brass.hazard' : 'pewter.bolts';
      plate(mid, 7, 2, 2.3, { north: midFace, south: midFace, east: midFace, west: midFace });
      // Proud color-coded vertical circuit conduits (fire=cold salt, white=hot salt, violet=gas, copper=aux).
      box('fire', 6.4, 1.6, 0.0, 9.6, 6.9, 0.9, { north: 'fire.port' });
      box('fire', 6.4, 9.1, 0.0, 9.6, 14.4, 0.9, { north: 'fire.port' });
      box('white', 6.4, 1.6, 15.1, 9.6, 6.9, 16.0, { south: 'white.port' });
      box('white', 6.4, 9.1, 15.1, 9.6, 14.4, 16.0, { south: 'white.port' });
      box('violet', 0.0, 1.6, 6.4, 0.9, 6.9, 9.6, { west: 'violet.tube' });
      box('violet', 0.0, 9.1, 6.4, 0.9, 14.4, 9.6, { west: 'violet.tube' });
      box('copper', 15.1, 1.6, 6.4, 16.0, 6.9, 9.6, { east: 'copper.flute' });
      box('copper', 15.1, 9.1, 6.4, 16.0, 14.4, 9.6, { east: 'copper.flute' });
    }
  }
}

// --- Wellhead Flange (raw & assembled) ---
for (const assembled of [false, true]) {
  begin('wellhead_flange' + (assembled ? '_assembled' : ''));
  plate('iron', 0, 3, 3.5, { north: 'iron.bolts', south: 'iron.bolts', east: 'iron.bolts', west: 'iron.bolts' });
  // Inset teal manifold body (1..15) so the 4 bolted horizontal flanges stand proud with zero z-fighting.
  for (const x of [1, 12.2]) for (const z0 of [1, 12.2])
    box('teal', x, 3, z0, x + 2.8, 13, z0 + 2.8, { north: 'teal.bolts', south: 'teal.bolts', east: 'teal.bolts', west: 'teal.bolts' });
  box('teal', 3.8, 3, 1.0, 12.2, 13, 3.8, { north: 'teal.bolts' });
  box('teal', 3.8, 3, 12.2, 12.2, 13, 15.0, { south: 'teal.bolts' });
  box('teal', 1.0, 3, 3.8, 3.8, 13, 12.2, { west: 'teal.bolts' });
  box('teal', 12.2, 3, 3.8, 15.0, 13, 12.2, { east: 'teal.bolts' });
  plate(assembled ? 'brass' : 'steel', 13, 2, 3.8, {
    north: assembled ? 'brass.hazard' : 'steel.flute',
    south: assembled ? 'brass.hazard' : 'steel.flute',
    east: assembled ? 'brass.hazard' : 'steel.flute',
    west: assembled ? 'brass.hazard' : 'steel.flute'
  });
  ring('y', 6.9, 1.35, 15, 16, 'brass');
  ring('y', 5.55, 1.2, 14.3, 15.65, 'black');
  feet(15);
  box('copper', 4.5, 4.5, 0, 11.5, 11.5, 1.1, { north: 'fire.port' });
  box('brass', 4.5, 4.5, 14.9, 11.5, 11.5, 16, { south: 'white.port' });
  box('enamel', 0, 4.5, 4.5, 1.1, 11.5, 11.5, { west: 'violet.port' });
  box('copper', 14.9, 4.5, 4.5, 16, 11.5, 11.5, { east: 'brass.port' });
}

// --- Cavity Dissolver (+ rotating drill partial) ---
begin('cavity_dissolver');
plate('iron', 0, 2.5, 3.8, { north: 'iron.bolts', south: 'iron.bolts', east: 'iron.bolts', west: 'iron.bolts' });
box('brass.hazard', 3.5, 0.2, 0.2, 12.5, 2.1, 1.2);
for (const x of [1, 12.5]) for (const z0 of [1, 12.5]) {
  box('teal', x, 2.5, z0, x + 2.5, 10.5, z0 + 2.5, { north: 'teal.bolts', south: 'teal.bolts' });
  box('brass', x + 0.3, 14.5, z0 + 0.3, x + 2.2, 15.4, z0 + 2.2);
}
box('enamel', 1.2, 10, 1.2, 14.8, 14.5, 14.8, { north: 'enamel.bolts', south: 'enamel.bolts', up: 'teal.bolts' });
box('copper', 5, 14.5, 5, 11, 15.4, 11, { up: 'copper.bolts' });
box('blue', 5.6, 15.4, 5.6, 10.4, 16, 10.4, { up: 'blue.port' });
gauge(8, 12.2, 0.15, 5);
box('brass', 4.5, 5.2, 13.4, 11.5, 9.6, 16, { south: 'brass.port' });
bearings();

begin('cavity_dissolver_drill');
box('steel.flute', 6.6, 0.2, 6.6, 9.4, 15.4, 9.4, { up: 'iron', down: 'iron' });
box('brass', 5.2, 7.6, 5.2, 10.8, 9.4, 10.8, { up: 'brass.port', down: 'brass.port' });
for (const angle of [0, 45]) {
  const R = angle ? rot('y', 45, 8, 8, 8) : null;
  box('copper', 2.4, 2.2 + angle * 0.004, 7.1, 13.6, 4.4 + angle * 0.004, 8.9, { north: 'copper.flute' }, R);
  box('brass', 7.1, 1.8 + angle * 0.004, 2.4, 8.9, 4.8 + angle * 0.004, 13.6, {}, R);
}

// --- Pressure Relief Valve (idle & venting) ---
for (const venting of [false, true]) {
  begin('pressure_relief_valve' + (venting ? '_venting' : ''));
  box('iron', 2, 0, 2, 14, 2.5, 14, { north: 'iron.bolts', south: 'iron.bolts', east: 'iron.bolts', west: 'iron.bolts' });
  box('copper', 4.5, 2.5, 4.5, 11.5, 6, 11.5, { north: 'copper.flute', south: 'copper.flute', east: 'copper.flute', west: 'copper.flute' });
  box('teal', 3, 6, 3, 13, 11.5, 13, { north: 'teal.bolts', south: 'teal.bolts', east: 'teal.bolts', west: 'teal.bolts' });
  for (const x of [1, 13]) {
    box('steel', x, 6.5, 6, x + 2, 12.2, 10, { north: 'steel.flute', south: 'steel.flute' });
    box('brass', x, 12.2, 5.8, x + 2, 13.2, 10.2);
  }
  box('black', 5.2, 7, 2.1, 10.8, 10.5, 3);
  const lampMat = venting ? 'violet' : 'red';
  box(lampMat, 6, 7.6, 1.45, 10, 9.9, 2.1, { north: lampMat + '.lamp' });
  ring('y', 5.4, 1.35, 11.5, 14.5, venting ? 'violet' : 'brass');
  ring('y', 6.1, 1.1, 14.5, 16, venting ? 'brass' : 'black');
}

// Sliding poppet. The spindle stays seated in the throat at full lift.
begin('pressure_relief_poppet');
box('steel', 6.75, 9.5, 6.75, 9.25, 14, 9.25, { north: 'steel.flute', south: 'steel.flute' });
box('violet', 5.5, 13.5, 5.5, 10.5, 15, 10.5, { north: 'violet.lamp', south: 'violet.lamp' });
box('brass', 5, 15, 5, 11, 15.9, 11, { up: 'brass.bolts' });

function pixel({ w, h, key }, x, y) {
  const [metal, pattern] = key.split('.'), p = colors[metal], q = colors.iron;
  const L = Math.min(x, w - 1 - x), T = Math.min(y, h - 1 - y), D = Math.min(L, T);
  const a = x === 0, b = y === 0, c = x === w - 1, d = y === h - 1;
  const r = (x * 67 + y * 41 + (x >> 1) * 89 + (y >> 1) * 27 + 13 * w + 31 * h) % 103;
  const tint = r < 9 ? 1 : r > 94 ? -1 : 0;
  const shine = metal === 'brass' || metal === 'copper' || metal === 'steel';
  let v = (a || b) ? (b ? 5 : 4) : (c || d) ? (d ? 1 : 2) : 3 + tint;
  if (Math.min(w, h) <= 2) v = h >= w ? (a ? 4 : 2) : (b ? 4 : 2);
  if (w === 1 && h === 1) v = 4;
  if (shine && w >= 5 && h >= 4 && D > 0 && x === 2) v = 4;
  if (h > 4 && w > 4 && L === 0 && T === 0) v = 1;
  if (pattern === 'glass') return (x === 1 && y === 1 || x === 2 && y === 1 || x === 1 && y === 2 || x === w - 2 && y === h - 2) ? p[6] : -1;
  if (pattern === 'flute') v = w > 3 ? [1, 5, 3, 2, 4, 1][x % 6] : [3, 5, 2][x % 3];
  if (pattern === 'hazard') return ((x + y) % 4 < 2 ? q[b ? 2 : 1] : colors.brass[b ? 5 : 3]);
  if (pattern === 'tube') return p[L === 0 ? (a ? 4 : 1) : y === 1 ? 6 : y === 2 ? 3 : 4];
  if (pattern === 'lamp') return p[D === 0 ? (a || b ? 3 : 1) : (x === 1 && y === 1 ? 6 : 4)];
  if (pattern === 'bolts' || pattern === 'beam') {
    if (pattern === 'beam' && w === 16 && h === 2 && L < 2) return colors.brass[3];
    if (w > 3 && h > 3 && L === 1 && T === 1) return q[1];
    if (w > 4 && h > 4 && L === 1 && T === 2) return p[5];
    if (w > 4 && h > 4 && D >= 2 && y === h - 2) return p[2];
    if (pattern === 'beam' && (x === 1 || x === w - 2)) return q[b ? 5 : 1];
  }
  if (pattern === 'port' || pattern === 'hub') {
    if (L === 0 && T === 0) return q[2];
    if (!D) return p[b || a ? 5 : 2];
    if (D === 1 && w > 5) return colors.brass[b || x === 1 || y === 1 ? 4 : 2];
    return q[D > 1 && pattern === 'hub' ? 3 : 0];
  }
  if (pattern === 'dial') {
    const lines = w === 6 ? ['.gggg.', 'gwwwwg', 'gwwrwg', 'gwrrwg', 'gkkkkg', '.gggg.'] : ['.ggg.', 'gwwrg', 'gwrwg', 'gwkwg', '.ggg.'];
    return ({ '.': q[1], g: colors.brass[y < 2 ? 5 : 3], w: p[5], r: colors.red[3], k: q[0] })[lines[y][x]];
  }
  return p[v];
}

function png(w, h, arr) {
  const n = i => { const b = Buffer.alloc(4); b.writeUInt32BE(i >>> 0); return b; };
  const chunk = (s, data) => { const a = Buffer.concat([Buffer.from(s), data]); return Buffer.concat([n(data.length), a, n(z.crc32(a))]); };
  const scan = Buffer.alloc((4 * w + 1) * h);
  for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
    const c = arr[y * w + x];
    scan.writeUInt32BE(c < 0 ? 0 : ((c * 256 + 255) >>> 0), y * (4 * w + 1) + 1 + x * 4);
  }
  return Buffer.concat([Buffer.from('89504e470d0a1a0a', 'hex'),
    chunk('IHDR', Buffer.concat([n(w), n(h), Buffer.from([8, 6, 0, 0, 0])])),
    chunk('IDAT', z.deflateSync(scan)), chunk('IEND', Buffer.alloc(0))]);
}

const atlas = [];
function place(tile) {
  const { w, h } = tile;
  for (let a = 0; ; a++) {
    if (!atlas[a]) atlas[a] = { pix: new Array(256).fill(-2), id: 'pacer_v2_' + String(a).padStart(2, '0') };
    const { pix, id } = atlas[a];
    for (let y = 0; y <= 16 - h; y++) trial: for (let x = 0; x <= 16 - w; x++) {
      for (let v = 0; v < h; v++) for (let u = 0; u < w; u++) if (pix[(y + v) * 16 + x + u] !== -2) continue trial;
      for (let v = 0; v < h; v++) for (let u = 0; u < w; u++) pix[(y + v) * 16 + x + u] = pixel(tile, u, v);
      tile.atlas = id; tile.uv = [x, y, x + w, y + h]; return;
    }
  }
}
Object.values(tiles).sort((a, b) => b.w * b.h - a.w * a.h).forEach(place);

const texDir = 'src/main/resources/assets/modernindustry/textures/block/foundry/';
fs.mkdirSync(texDir, { recursive: true });
for (const old of fs.readdirSync(texDir)) {
  if (old.startsWith('pacer_v2_')) fs.unlinkSync(texDir + old);
}
for (const a of atlas) fs.writeFileSync(texDir + a.id + '.png', png(16, 16, a.pix.map(v => v === -2 ? 0x2d3138 : v)));
console.log(Object.keys(boards).length, 'v2 models', atlas.length, 'pacer_v2 sheets', Object.keys(tiles).length, 'UV islands');

const f = n => Number(n.toFixed(5)) + 'f';
const fmt = nums => nums.map(f).join(', ');
const tileId = k => k.toUpperCase().replaceAll('.', '_');
const method = id => id.replace(/_([a-z])/g, (_, c) => c.toUpperCase());
const code = [`package com.zet.modernindustry.datagen;

// Generated by tools/pacer-v2.cjs. Keeps FoundryModels.java and custom 5x5x1 Mega Turbine untouched.
import com.zet.modernindustry.ModernIndustry;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.generators.ModelBuilder;

final class PacerV2Models {
    private PacerV2Models() {}

    private record Tile(String sheet, int u, int v, int width, int height) {}
    private record Rotation(Direction.Axis axis, float angle, float x, float y, float z) {}

    private static void box(ModelBuilder<?> model, float x, float y, float z, float x2, float y2, float z2,
            Rotation tilt, Tile north, Tile south, Tile west, Tile east, Tile up, Tile down) {
        var part = model.element().from(x, y, z).to(x2, y2, z2);
        if (tilt != null)
            part.rotation().axis(tilt.axis).angle(tilt.angle).origin(tilt.x, tilt.y, tilt.z).end();
        for (Direction side : Direction.values()) {
            Tile tile = switch (side) {
                case NORTH -> north;
                case SOUTH -> south;
                case WEST -> west;
                case EAST -> east;
                case UP -> up;
                case DOWN -> down;
            };
            model.texture(tile.sheet, ModernIndustry.asResource("block/foundry/" + tile.sheet));
            part.face(side).texture("#" + tile.sheet)
                    .uvs(tile.u, tile.v, tile.u + tile.width, tile.v + tile.height).end();
        }
        part.end();
    }

    static void build(String name, ModelBuilder<?> model) {
        switch (name) {`];
for (const id of Object.keys(boards))
  code.push('            case "' + id + '" -> ' + method(id) + '(model);');
code.push('            default -> throw new IllegalArgumentException("Unknown PACER v2 model " + name);', '        }', '    }', '');
for (const [k, t] of Object.entries(tiles))
  code.push('    private static final Tile ' + tileId(k) + ' = new Tile("' + t.atlas + '", ' + [t.uv[0], t.uv[1], t.w, t.h].join(', ') + ');');
for (const [id, els] of Object.entries(boards)) {
  code.push('', '    private static void ' + method(id) + '(ModelBuilder<?> b) {');
  for (const el of els) {
    const r = el.rotation;
    const tilt = r ? 'new Rotation(Direction.Axis.' + r.axis.toUpperCase() + ', ' + f(r.angle) + ', ' + fmt(r.origin) + ')' : 'null';
    code.push('        box(b, ' + fmt([...el.from, ...el.to]) + ', ' + tilt + ',');
    code.push('                ' + dirs.map(d => tileId(el.faces[d])).join(', ') + ');');
  }
  code.push('    }');
}
code.push('}', '');
fs.writeFileSync('src/main/java/com/zet/modernindustry/datagen/PacerV2Models.java', code.join('\n'));
