// Generate docs/schematics/pacer-max.nbt — a self-powered maximum-output PACER v2 plant.
//
// Default ModConfig maximums (zero config changes, zero Creative Motors):
//   - 15x15x15 Cavity Liner shell (13x13x13 hollow, scale = 2.0x)
//   - 100% Rock Salt backing on face-1 walls (minus 2 cold-salt nozzle penetrations -> 99.8% >= 60%, 1.35x)
//   - 96 Borehole Casing rings including ceiling ring (depth = 96 -> efficiency = 1.65x cap)
//   - High-Yield Fusion Capsule (2.5x) -> 27,000 mB hot salt / 200-tick pulse (2,700 mB/s = 135 mB/tick)
//   - 27 Primary Heat Exchangers inside a sealed Containment Dome -> 8,910 mB/s (445.5 mB/tick) steam
//   - 55 Mega Steam Turbines (5x6 Tier 1 + 5x5 Tier 2) @ 64 RPM -> 3,604,480 SU (440.0 mB/tick)
//   - 22 Industrial Turbines (2x11 back deck) @ 32 RPM            ->    56,320 SU (  5.5 mB/tick)
//   - Gross Output: 3,660,800 SU (100.0% steam utilization)
//   - 24-block Reaction Vat condenser (8x3) + 20 Encased Fans @ 64 RPM over Packed Ice -> 10,000 mB/s
//   - Black-start Fuel Engine (1,024 SU @ 32 RPM) + Industrial #0 -> Mega #0 (Bus A) -> Mega #1 (Bus B)
//
// Run: node tools/pacer-max.cjs

const fs = require('node:fs');
const path = require('node:path');
const { gzipSync } = require('node:zlib');
const assert = require('node:assert/strict');

// ---------- NBT writer (matches tools/pacer-ponder.cjs & Create schematics) ----------
function num(i, bytes = 4) {
    const b = Buffer.alloc(bytes);
    if (i < 0) b.writeIntBE(i, 0, bytes);
    else b.writeUIntBE(i, 0, bytes);
    return b;
}
const join = (...parts) => Buffer.concat(parts);
const str = s => join(num(Buffer.byteLength(s), 2), Buffer.from(s));
const tag = (name, type, data) => join(num(type, 1), str(name), data);
const compound = (...entries) => join(...entries, num(0, 1));
const list = (name, type, entries) => tag(name, 9, join(num(type, 1), num(entries.length), ...entries));
const vec = (name, xyz) => list(name, 3, xyz.map(n => num(n)));
const itemStackTag = (key, id) => tag(key, 10, compound(tag('id', 8, str(id)), tag('count', 3, num(1))));

const DIRS = {
    east:  [ 1,  0,  0],
    west:  [-1,  0,  0],
    up:    [ 0,  1,  0],
    down:  [ 0, -1,  0],
    south: [ 0,  0,  1],
    north: [ 0,  0, -1],
};
const OPP = { east: 'west', west: 'east', up: 'down', down: 'up', south: 'north', north: 'south' };
const DIR_AXIS = { east: 'x', west: 'x', up: 'y', down: 'y', south: 'z', north: 'z' };

// ---------- World canvas ----------
const W = 29; // x: 0..28, center = 14
const H = 132; // y: 0..131
const D = 62; // z: 0..61
const CX = 14;
const CZ = 14;

const grid = new Map(); // "x,y,z" -> { id, props, nbt }
const keyOf = (x, y, z) => `${x},${y},${z}`;
const parseKey = k => k.split(',').map(Number);

function inBounds(x, y, z) {
    return x >= 0 && x < W && y >= 0 && y < H && z >= 0 && z < D;
}
function get(x, y, z) {
    return grid.get(keyOf(x, y, z)) || null;
}
function clear(x, y, z) {
    grid.delete(keyOf(x, y, z));
}
function place(x, y, z, id, props = {}, nbt = null, allowReplace = false) {
    assert(inBounds(x, y, z), `out of bounds: ${x},${y},${z} for ${id}`);
    const fullId = id.includes(':') ? id : `modernindustry:${id}`;
    const k = keyOf(x, y, z);
    if (!allowReplace && grid.has(k)) {
        const cur = grid.get(k);
        throw new Error(`double placement at ${k}: existing=${cur.id} ${JSON.stringify(cur.props)}, new=${fullId} ${JSON.stringify(props)}`);
    }
    const strProps = {};
    for (const [pk, pv] of Object.entries(props)) strProps[pk] = String(pv);
    grid.set(k, { id: fullId, props: strProps, nbt });
}
function placeIfEmpty(x, y, z, id, props = {}, nbt = null) {
    if (!get(x, y, z)) place(x, y, z, id, props, nbt);
}

// ---------- Pipe builder (explicit connections, zero unintended merges) ----------
const pipeMeta = new Map(); // key -> { encased, dirs: Set<dir>, net: string }

function addPipeConn(x, y, z, dir, encased = false, net = '') {
    const k = keyOf(x, y, z);
    let m = pipeMeta.get(k);
    if (!m) {
        assert(!get(x, y, z), `pipe collision at ${k} with ${get(x, y, z)?.id}`);
        m = { encased, dirs: new Set(), net };
        pipeMeta.set(k, m);
        place(x, y, z, encased ? 'create:encased_fluid_pipe' : 'create:fluid_pipe', {});
    } else {
        if (encased) m.encased = true;
        if (net && m.net && m.net !== net) {
            throw new Error(`fluid network collision at ${k}: ${m.net} vs ${net}`);
        }
        if (net) m.net = net;
    }
    if (dir) m.dirs.add(dir);
}

function pipe(x, y, z, dirs, encased = false, net = '') {
    for (const d of dirs) addPipeConn(x, y, z, d, encased, net);
}

function pipeSeg(p1, p2, encased = false, net = '') {
    const [x1, y1, z1] = p1;
    const [x2, y2, z2] = p2;
    const dx = Math.sign(x2 - x1), dy = Math.sign(y2 - y1), dz = Math.sign(z2 - z1);
    const axes = (dx !== 0) + (dy !== 0) + (dz !== 0);
    assert(axes <= 1, `pipeSeg must be axis-aligned: ${p1} -> ${p2}`);
    if (axes === 0) return;
    let dir;
    if (dx === 1) dir = 'east';
    else if (dx === -1) dir = 'west';
    else if (dy === 1) dir = 'up';
    else if (dy === -1) dir = 'down';
    else if (dz === 1) dir = 'south';
    else dir = 'north';
    let [x, y, z] = [x1, y1, z1];
    while (true) {
        const atEnd = x === x2 && y === y2 && z === z2;
        const atStart = x === x1 && y === y1 && z === z1;
        const dirs = [];
        if (!atStart) dirs.push(OPP[dir]);
        if (!atEnd) dirs.push(dir);
        pipe(x, y, z, dirs, encased, net);
        if (atEnd) break;
        x += dx; y += dy; z += dz;
    }
}

function flushPipes() {
    for (const [k, m] of pipeMeta) {
        const [x, y, z] = parseKey(k);
        const props = {};
        for (const d of Object.keys(DIRS)) props[d] = m.dirs.has(d);
        if (!m.encased) props.waterlogged = false;
        place(x, y, z, m.encased ? 'create:encased_fluid_pipe' : 'create:fluid_pipe', props, null, true);
    }
}

function pump(x, y, z, facing, net = '') {
    place(x, y, z, 'create:mechanical_pump', { facing, waterlogged: false });
    pipeMeta.delete(keyOf(x, y, z));
    pumps.push({ x, y, z, facing, net });
}
const pumps = [];

function linkNbt(transmitter, secondItem) {
    return join(
        tag('Transmitter', 1, num(transmitter ? 1 : 0, 1)),
        itemStackTag('FrequencyFirst', 'modernindustry:rock_salt'),
        itemStackTag('FrequencyLast', secondItem),
    );
}

// =========================================================================
// 1. UNDERGROUND CAVITY (15x15x15 lined + 17x17x17 Rock Salt) & 96-RING SHAFT
// =========================================================================
// Cavity shell: x=7..21, y=1..15, z=7..21  (hollow x=8..20, y=2..14, z=8..20)
// Rock Salt:    x=6..22, y=0..16, z=6..22  (1 block outside every shell face)
for (let x = 6; x <= 22; x++) {
    for (let y = 0; y <= 16; y++) {
        for (let z = 6; z <= 22; z++) {
            const onOuter = x === 6 || x === 22 || y === 0 || y === 16 || z === 6 || z === 22;
            if (onOuter) {
                if (x === CX && z === CZ && y === 16) continue; // borehole passes through
                place(x, y, z, 'rock_salt');
                continue;
            }
            const onShell = x === 7 || x === 21 || y === 1 || y === 15 || z === 7 || z === 21;
            if (!onShell) continue;
            // Small centered 3x3 observation windows on the 4 walls (still 100% Rock Salt backed)
            const inMidY = y >= 7 && y <= 9;
            const onSideWindow = inMidY && ((x === 7 || x === 21) && z >= 13 && z <= 15 || (z === 7 || z === 21) && x >= 13 && x <= 15);
            place(x, y, z, onSideWindow ? 'armored_viewport' : 'cavity_liner', { assembled: false });
        }
    }
}
// Sump drain & inward spray nozzles
place(CX, 1, CZ, 'sump_drain', {}, null, true);
place(7, 14, CZ, 'spray_nozzle', { facing: 'east' }, null, true);
place(21, 14, CZ, 'spray_nozzle', { facing: 'west' }, null, true);

// 96 Borehole Casing rings: y = 15..110 (inclusive; y=15 is ceiling ring)
for (let y = 15; y <= 110; y++) {
    const windowed = y >= 17 && y <= 108 && (y % 4 === 0);
    place(CX, y, CZ, 'borehole_casing', { assembled: false, windowed }, null, y === 15);
}

// =========================================================================
// 2. SURFACE WELLHEAD, CONSOLE, SCRUBBER, BLAST VALVE, LINK & RELIEF VALVES
// =========================================================================
place(CX, 111, CZ, 'wellhead_flange', { assembled: false });
place(CX, 112, CZ, 'drop_breech');
place(CX, 111, CZ - 1, 'pacer_console', { facing: 'north' }); // (14,111,13)
place(CX, 111, CZ - 2, 'gas_scrubber', { facing: 'south' });  // (14,111,12) — sits in dome north wall!
place(CX, 111, CZ + 1, 'blast_valve');                        // (14,111,15)

// Reversible Create Fluid Valve below Blast Valve + Gearshift + paired Redstone Links (Rock Salt + Gold Ingot)
place(CX, 110, CZ + 1, 'create:fluid_valve', {
    facing: 'north', axis_along_first: true, enabled: false, waterlogged: false,
});
place(CX - 1, 110, CZ + 1, 'create:gearshift', { axis: 'x', powered: false });
place(CX - 1, 110, CZ, 'create:redstone_link', { facing: 'north', receiver: true, powered: false },
    linkNbt(false, 'minecraft:gold_ingot'));
// Seal the 2-block pocket around the floor-level Gearshift & Redstone Link receiver so the dome stays airtight.
placeIfEmpty(CX - 1, 109, CZ + 1, 'minecraft:stone_bricks');
placeIfEmpty(CX - 1, 109, CZ, 'minecraft:stone_bricks');
placeIfEmpty(CX - 2, 110, CZ, 'minecraft:stone_bricks');
placeIfEmpty(CX - 1, 110, CZ - 1, 'minecraft:stone_bricks');
placeIfEmpty(CX, 109, CZ, 'minecraft:stone_bricks');
place(CX, 111, CZ - 3, 'create:redstone_link', { facing: 'north', receiver: false, powered: false },
    linkNbt(true, 'minecraft:gold_ingot'));

// Vent Gas recovery tank on top of the dome roof, fed by a vertical sealed pipe from Gas Scrubber (14,111,12)
pipe(CX, 112, CZ - 2, ['down', 'up'], true, 'vent_gas');
pipe(CX, 113, CZ - 2, ['down', 'up'], true, 'vent_gas');
pipe(CX, 114, CZ - 2, ['down', 'up'], true, 'vent_gas');
pipe(CX, 115, CZ - 2, ['down', 'up'], true, 'vent_gas');
place(CX, 116, CZ - 2, 'create:fluid_tank', { shape: 'window', top: true, bottom: true });
place(CX, 117, CZ - 2, 'create:fluid_tank', { shape: 'window', top: true, bottom: true });

// =========================================================================
// 3. BUFFER FLUID TANKS (below dome floor y=110 & turbine hall)
// =========================================================================
function tankBox(x1, y1, z1, x2, y2, z2) {
    for (let x = x1; x <= x2; x++)
        for (let y = y1; y <= y2; y++)
            for (let z = z1; z <= z2; z++)
                place(x, y, z, 'create:fluid_tank', { shape: 'window', top: true, bottom: true });
}

// HotSaltTank (2x2x3 = 96,000 mB) — under west half of dome
tankBox(10, 107, 14, 11, 109, 15);
// ColdSaltTank (2x2x3 = 96,000 mB) — under east half of dome
tankBox(17, 107, 14, 18, 109, 15);
// SteamTank tower (3x3x18 = 1,296,000 mB) — z=27..29, centered x=13..15, y=109..126
tankBox(13, 109, 27, 15, 126, 29);
// ExhaustTank tower (3x3x13 = 936,000 mB) — z=48..50, centered x=13..15, y=109..121
tankBox(13, 109, 48, 15, 121, 50);
// WaterTank hub (2x2x3 = 96,000 mB) — z=26..27, west side x=6..7, y=106..108 (feeds HX water pumps)
tankBox(6, 106, 26, 7, 108, 27);
// WaterTank south collector (2x2x2 = 64,000 mB) — right under vat south edge, x=14..15, z=54..55, y=106..107
// Wait: vat is at z=53..55, y=111! Put WaterTank_S at x=12..13, z=53..54, y=106..107? No, keep clear of exhaust!
// Put WaterTank_S at x=15..16, z=53..54, y=106..107 (4 pipes return west/north cleanly).

// =========================================================================
// 4. CONTAINMENT DOME & 27 PRIMARY HEAT EXCHANGERS (3 rows x 9)
// =========================================================================
// Dome floor y=110, roof y=115 (stepped up to 116 over central spine? keep flat 115 for tiny clean air volume!)
// Walls: x=5..21, z=12..25 -> interior x=6..20 (15), z=13..24 (12), y=111..114 (4) -> max 720 air blocks (<< 2048)!
const DOME_X1 = 5, DOME_X2 = 21, DOME_Z1 = 10, DOME_Z2 = 25, DOME_Y1 = 110, DOME_Y2 = 115;

// Place 27 Heat Exchangers first so dome walls/floor know what's occupied
const HX_X = [7, 8, 10, 11, 13, 14, 16, 17, 19];
const W_X = [6, 9, 12, 15, 18];
const HX_Z = [17, 20, 23];

for (const rz of HX_Z) {
    for (const x of HX_X) {
        place(x, 111, rz, 'heat_exchanger', { facing: 'south' });
    }
}

// 2 Pressure Relief Valves on dome west & east walls
place(DOME_X1, 112, CZ, 'pressure_relief_valve', { facing: 'west', venting: false });
place(DOME_X2, 112, CZ, 'pressure_relief_valve', { facing: 'east', venting: false });

// --- 4a. Hot Salt Extraction: BlastValve.DOWN + Wellhead.WEST + Wellhead.EAST -> HotSaltTank ---
// BlastValve.DOWN -> FluidValve (14,110,15) -> Pump (14,109,15) facing down -> pipe to HotSaltTank (11,108,15)
pump(14, 109, 15, 'down', 'hot_salt');
pipe(14, 108, 15, ['up', 'west'], true, 'hot_salt');
pipeSeg([13, 108, 15], [12, 108, 15], true, 'hot_salt');
addPipeConn(13, 108, 15, 'east', true, 'hot_salt');
addPipeConn(12, 108, 15, 'west', true, 'hot_salt'); // into HotSaltTank (11,108,15)

// Wellhead.WEST (14,111,14) -> Pump (13,111,14) facing west -> (12,111,14) -> (11,111,14) -> (11,110,14) -> HotSaltTank (11,109,14)
pump(13, 111, 14, 'west', 'hot_salt');
pipe(12, 111, 14, ['east', 'west'], true, 'hot_salt');
pipe(11, 111, 14, ['east', 'down'], true, 'hot_salt');
pipe(11, 110, 14, ['up', 'down'], true, 'hot_salt'); // seals dome floor y=110

// Wellhead.EAST (14,111,14) -> Pump (15,111,14) facing east -> (16,111,14) -> (16,110..106,14) -> z=15 -> x=11 -> HotSaltTank (11,107,15)!
pump(15, 111, 14, 'east', 'hot_salt');
pipe(16, 111, 14, ['west', 'down'], true, 'hot_salt');
pipeSeg([16, 110, 14], [16, 106, 14], true, 'hot_salt');
addPipeConn(16, 110, 14, 'up', true, 'hot_salt');
addPipeConn(16, 106, 14, 'south', true, 'hot_salt');
pipe(16, 106, 15, ['north', 'west'], true, 'hot_salt');
pipeSeg([15, 106, 15], [11, 106, 15], true, 'hot_salt');
addPipeConn(15, 106, 15, 'east', true, 'hot_salt');
addPipeConn(11, 106, 15, 'up', true, 'hot_salt'); // straight up into HotSaltTank bottom (11,107,15)!

// --- 4b. Hot Salt Distribution: HotSaltTank -> 3 HX rows (z=17, 20, 23, y=111) ---
// Single encased spine at x=10, y=108 running south from HotSaltTank (10,108,15) to z=23?
// Wait: put 3 pumps at (10,108,17), (10,108,20), (10,108,23) all fed from HotSaltTank? No, no series pumps!
// Put a 1x1x1 pipe-splitter manifold from HotSaltTank directly:
//   - Row 0 (z=17): pump at (10,108,16) facing south -> (10,108,17) -> up to (10,111,17) -> HX row 0 manifold
//   - Row 1 (z=20): pump at (11,107,16) facing south -> (11,107,17..20) -> up to (11,111,20) -> HX row 1 manifold
//   - Row 2 (z=23): pump at (10,107,16) facing south -> (10,107,17..23) -> up to (10,111,23) -> HX row 2 manifold
// Wait: check collision at (10,107,17)! Move Row 0 pump to y=109!
//   - Row 0 (z=17): HotSaltTank (10,109,15) -> Pump (10,109,16) south -> (10,109,17) -> UP (10,110..111,17)
//   - Row 1 (z=20): HotSaltTank (11,109,15) -> Pump (11,109,16) south -> (11,109,17..20) -> UP (11,110..111,20)
//   - Row 2 (z=23): HotSaltTank (11,107,15) -> Pump (11,107,16) south -> (11,107,17..23) -> UP (11,108..111,23)
// Wait: (11,110,17) and (11,109,17) — keep Row 1 at x=11, y=109 and Row 2 at x=11, y=107, rising at x=11 vs x=13!
// Even cleaner: Row 0 rises at x=10, Row 1 rises at x=11, Row 2 rises at x=13 (y=107 runs x=11..13 at z=23, completely clear!).
const HOT_FEED_X = [10, 11, 13];
const HOT_FEED_Y = [109, 108, 107];
for (let r = 0; r < 3; r++) {
    const rz = HX_Z[r];
    const hz = rz - 1;
    const fx = HOT_FEED_X[r];
    const fy = HOT_FEED_Y[r];
    // Horizontal HX hot salt manifold at y=111, z=hz, x=7..19
    for (let x = 7; x <= 19; x++) {
        const dirs = [];
        if (x > 7) dirs.push('west');
        if (x < 19) dirs.push('east');
        if (HX_X.includes(x)) dirs.push('south');
        if (x === fx) dirs.push('down');
        pipe(x, 111, hz, dirs, true, `hot_row_${r}`);
    }
    // Vertical riser from (fx, fy, hz) up to (fx, 110, hz)
    pipeSeg([fx, fy + 1, hz], [fx, 110, hz], true, `hot_row_${r}`);
    addPipeConn(fx, 110, hz, 'up', true, `hot_row_${r}`);
    addPipeConn(fx, fy + 1, hz, 'down', true, `hot_row_${r}`);
    if (fy + 1 === 110) pipe(fx, 110, hz, ['up', 'down'], true, `hot_row_${r}`);
    // Connect HotSaltTank (10..11, 107..109, 15) to pump at (fx, fy, 16)
    if (r === 0) {
        // rz=17 -> hz=16: pump directly at (10,109,16) pushes up via (10,110,16) into (10,111,16)!
        pipeMeta.delete(keyOf(10, 110, 16)); clear(10, 110, 16);
        pump(10, 109, 16, 'south', 'hot_row_0');
        // No, push straight south into a small stub? Move hot_row_0 pump to (10, 110, 16) facing up?
        // Actually put hot_row_0 tank tap at (10, 109, 15) -> south to (10, 109, 16) -> pump (10,110,16) facing up!
        pumps.pop(); clear(10, 109, 16);
        pipe(10, 109, 16, ['north', 'up'], true, 'hot_row_0');
        pump(10, 110, 16, 'up', 'hot_row_0');
    } else if (r === 1) {
        // rz=20 -> hz=19
        pump(11, 108, 16, 'south', 'hot_row_1');
        pipeSeg([11, 108, 17], [11, 108, 19], true, 'hot_row_1');
        addPipeConn(11, 108, 17, 'north', true, 'hot_row_1');
        addPipeConn(11, 108, 19, 'up', true, 'hot_row_1');
    } else {
        // rz=23 -> hz=22 (relay tank at (13,107,22) keeps push distance <= 10 blocks!)
        pump(11, 107, 16, 'south', 'hot_row_2');
        pipeSeg([11, 107, 17], [11, 107, 22], true, 'hot_row_2');
        addPipeConn(11, 107, 17, 'north', true, 'hot_row_2');
        addPipeConn(11, 107, 22, 'east', true, 'hot_row_2');
        pipe(12, 107, 22, ['west', 'east'], true, 'hot_row_2');
        place(13, 107, 22, 'create:fluid_tank', { shape: 'window', top: true, bottom: true });
        pipeMeta.delete(keyOf(13, 108, 22)); clear(13, 108, 22);
        pump(13, 108, 22, 'up', 'hot_row_2b');
    }
}

// --- 4c. Cold Salt Return: 3 HX rows (y=110, z=rz) -> ColdSaltTank (17..18, 107..109, 14..15) ---
const COLD_PUMP_Y = [109, 108, 107];
for (let r = 0; r < 3; r++) {
    const rz = HX_Z[r];
    const py = COLD_PUMP_Y[r];
    const px = r === 0 ? 17 : r === 1 ? 13 : 14; // r=1 taps x=13, r=2 taps x=14 (clear of hot_row_2 tank at (13,107,22)!)
    // Horizontal manifold at y=110 (seals dome floor!), z=rz, x=7..19
    for (let x = 7; x <= 19; x++) {
        const dirs = [];
        if (x > 7) dirs.push('west');
        if (x < 19) dirs.push('east');
        if (HX_X.includes(x)) dirs.push('up');
        if (x === px) dirs.push('down');
        pipe(x, 110, rz, dirs, true, `cold_row_${r}`);
    }
    if (py < 109) {
        pipeSeg([px, 109, rz], [px, py + 1, rz], true, `cold_row_${r}`);
        addPipeConn(px, 109, rz, 'up', true, `cold_row_${r}`);
        addPipeConn(px, py + 1, rz, 'down', true, `cold_row_${r}`);
    }
    pipe(px, py, rz, ['up', 'north'], true, `cold_row_${r}`);
    if (rz - 1 > 16) {
        pipeSeg([px, py, rz - 1], [px, py, 17], true, `cold_row_${r}`);
        addPipeConn(px, py, rz - 1, 'south', true, `cold_row_${r}`);
        addPipeConn(px, py, 17, 'north', true, `cold_row_${r}`);
    }
    if (r === 0) {
        pump(17, py, 16, 'north', `cold_row_${r}`);
    } else {
        // r=1 pump at z=18, r=2 pump at z=19 so EVERY cold_row pull & push leg stays <= 15 blocks!
        const pz = r === 1 ? 18 : 19;
        pipeMeta.delete(keyOf(px, py, pz)); clear(px, py, pz);
        pump(px, py, pz, 'north', `cold_row_${r}`);
        if (pz === 19) pipe(px, py, 18, ['south', 'north'], true, `cold_row_${r}`);
        pipe(px, py, 17, ['south', 'north'], true, `cold_row_${r}`);
        pipe(px, py, 16, ['south', 'east'], true, `cold_row_${r}`);
        for (let cx2 = px + 1; cx2 <= 16; cx2++) pipe(cx2, py, 16, ['west', 'east'], true, `cold_row_${r}`);
        pipe(17, py, 16, ['west', 'north'], true, `cold_row_${r}`);
    }
}

// --- 4d. Cold Salt Vertical Shaft Drop Risers (x=4 West, x=24 East -> Spray Nozzles at y=14) ---
const RELAY_TANKS_Y = [108, 94, 80, 66, 52, 38, 24];
// Connect ColdSaltTank (17..18, 108, 14) -> East relay tank (24,108,14) and West relay tank (4,108,14)
// East: (19,108,14) -> pump (19) east -> (20..23,108,14) -> tank (24,108,14)
pump(19, 108, 14, 'east', 'cold_east_top');
pipeSeg([20, 108, 14], [23, 108, 14], true, 'cold_east_top');
addPipeConn(20, 108, 14, 'west', true, 'cold_east_top');
addPipeConn(23, 108, 14, 'east', true, 'cold_east_top');

// West: ColdSaltTank (17,108,13) -> north to z=13 -> west along y=108, z=13 to x=4 -> south to (4,108,14)!
// Wait: check collision along y=108, z=13: Borehole casing is at (14,108,14) — z=13 is completely empty!
// Distance: 17->4 = 13 blocks + 1 = 14 <= 16!
pipe(17, 108, 13, ['south', 'west'], true, 'cold_west_top');
pump(16, 108, 13, 'west', 'cold_west_top');
pipeSeg([15, 108, 13], [4, 108, 13], true, 'cold_west_top');
addPipeConn(15, 108, 13, 'east', true, 'cold_west_top');
addPipeConn(4, 108, 13, 'south', true, 'cold_west_top');

for (const side of ['west', 'east']) {
    const rx = side === 'west' ? 4 : 24;
    const inward = side === 'west' ? 'east' : 'west';
    for (let i = 0; i < RELAY_TANKS_Y.length; i++) {
        const ty = RELAY_TANKS_Y[i];
        place(rx, ty, CZ, 'create:fluid_tank', { shape: 'window', top: true, bottom: true });
        pump(rx, ty - 1, CZ, 'down', `cold_${side}_${i}`);
        if (i < RELAY_TANKS_Y.length - 1) {
            const nextTy = RELAY_TANKS_Y[i + 1];
            pipeSeg([rx, ty - 2, CZ], [rx, nextTy + 1, CZ], true, `cold_${side}_${i}`);
            addPipeConn(rx, ty - 2, CZ, 'up', true, `cold_${side}_${i}`);
            addPipeConn(rx, nextTy + 1, CZ, 'down', true, `cold_${side}_${i}`);
        } else {
            // Final leg down to y=14, then elbow through 1 Rock Salt block straight into Spray Nozzle!
            pipeSeg([rx, ty - 2, CZ], [rx, 15, CZ], true, `cold_${side}_${i}`);
            addPipeConn(rx, ty - 2, CZ, 'up', true, `cold_${side}_${i}`);
            addPipeConn(rx, 15, CZ, 'down', true, `cold_${side}_${i}`);
            pipe(rx, 14, CZ, ['up', inward], true, `cold_${side}_${i}`);
            const dx = side === 'west' ? 1 : -1;
            pipe(rx + dx, 14, CZ, ['west', 'east'], true, `cold_${side}_${i}`);
            // Replace exactly 1 Rock Salt backing block (at x=6 or x=22, y=14, z=14)
            clear(rx + 2 * dx, 14, CZ);
            pipe(rx + 2 * dx, 14, CZ, ['west', 'east'], true, `cold_${side}_${i}`);
        }
    }
}

// --- 4e. Water Feed to 27 HX (2 pumps @ 256 RPM per row from WaterTank x=6..7, y=106..108, z=26..27) ---
// Each HX row r has W_X = [6, 9, 12, 15, 18] feeding HX sides at (x, 111, rz).
// Put feeder stub at (wx, 111, rz+1) connecting NORTH & DOWN, dropping to y=109!
// Wait: for row 2 (rz=24), rz+1=25 is the dome south wall — fluid_pipe is pass-through! Clean!
// At y=109, split row into LEFT [6, 9, 12] (5 HX = 82.5 mB/tick) and RIGHT [15, 18] (4 HX = 66 mB/tick).
// Left pump pulls from WaterTank west side (x=6 -> z=rz+1); Right pump pulls from WaterTank (7,106..108,26) via x=18 (no: distance!).
// Check distance from WaterTank (6..7, 26..27) to row 0 (z=19): 26-19 = 7 blocks!
// Put WaterTank pipe risers at x=6 (Left) and x=7 (Right) at y=106 -> Wait: Right needs x=18 (11 blocks east) -> 11 + 7 = 18 > 16!
// So put RIGHT pipe straight to a 1-block booster/split OR put a pump at (18, 108, 26) -> Wait: just move WaterTank_N RIGHT to x=18..19, z=26..27!
// No! Put WaterPipe at y=106 from WaterTank (7,106,26) to x=18 (11 blocks) -> Wait, put pump RIGHT AT (12, 106, 26) (pull 5, push 6 -> 11 <= 16!) into a small 1x1x3 WaterRight tank at (18, 106..108, 26)!
// Even simpler: use 2 pumps from WaterTank_W? No — 1x1x3 WaterTank_E at (18, 106..108, 26) fed by 2x 256 RPM return pipes (or just put WaterTank_L at x=6..7 and WaterTank_R at x=18..19, each receiving 2 of the 4 return lines!!).
// YES!! 2 water return lines go straight up the WEST side (x=2,3) into WaterTank_L, and 2 go straight up the EAST side (x=25,26) into WaterTank_R!!
// Zero crossing, symmetric, EVERY pipe <= 11 blocks, 4 x 128 = 512 mB/tick >> 445.5 mB/tick!!
clear(6, 106, 26); clear(6, 107, 26); clear(6, 108, 26);
clear(7, 106, 26); clear(7, 107, 26); clear(7, 108, 26);
clear(6, 106, 27); clear(6, 107, 27); clear(6, 108, 27);
clear(7, 106, 27); clear(7, 107, 27); clear(7, 108, 27);
tankBox(6, 103, 26, 7, 108, 27);   // WaterTank_L (192,000 mB, y=103..108!)
tankBox(18, 103, 26, 19, 108, 27); // WaterTank_R (192,000 mB, y=103..108!)

for (let r = 0; r < 3; r++) {
    const rz = HX_Z[r];
    const wz = rz + 1; // 18, 21, 24
    const fy = 103 + r; // feeder at y=103, 104, 105 (pull <= 12 blocks!)
    // Water stubs at (wx, 111, rz) and (wx, 111, wz)
    for (const wx of W_X) {
        const dirs = ['south'];
        if (HX_X.includes(wx - 1)) dirs.push('west');
        if (HX_X.includes(wx + 1)) dirs.push('east');
        pipe(wx, 111, rz, dirs, true, wx <= 12 ? `water_l_${r}` : `water_r_${r}`);
        pipe(wx, 111, wz, ['north', 'down'], true, wx <= 12 ? `water_l_${r}` : `water_r_${r}`);
    }
    // LEFT manifold [6, 9, 12] at y=109, z=wz -> pump at (6, 108, wz) facing UP keeps both legs <= 12!
    for (const wx of [6, 9, 12]) {
        pipe(wx, 110, wz, ['up', 'down'], true, `water_l_${r}`);
        const hdirs = ['up'];
        if (wx > 6) hdirs.push('west');
        if (wx < 12) hdirs.push('east');
        if (wx === 6) hdirs.push('down');
        pipe(wx, 109, wz, hdirs, true, `water_l_${r}`);
    }
    pipeSeg([7, 109, wz], [8, 109, wz], true, `water_l_${r}`);
    addPipeConn(7, 109, wz, 'west', true, `water_l_${r}`);
    addPipeConn(8, 109, wz, 'east', true, `water_l_${r}`);
    pipeSeg([10, 109, wz], [11, 109, wz], true, `water_l_${r}`);
    addPipeConn(10, 109, wz, 'west', true, `water_l_${r}`);
    addPipeConn(11, 109, wz, 'east', true, `water_l_${r}`);
    pump(6, 108, wz, 'up', `water_l_${r}`);
    pipeSeg([6, 107, wz], [6, fy + 1, wz], true, `water_l_${r}`);
    addPipeConn(6, 107, wz, 'up', true, `water_l_${r}`);
    addPipeConn(6, fy + 1, wz, 'down', true, `water_l_${r}`);
    pipe(6, fy, wz, ['up', 'south'], true, `water_l_${r}`);
    if (wz + 1 <= 25) {
        pipeSeg([6, fy, wz + 1], [6, fy, 25], true, `water_l_${r}`);
        addPipeConn(6, fy, wz + 1, 'north', true, `water_l_${r}`);
        addPipeConn(6, fy, 25, 'south', true, `water_l_${r}`);
    }

    // RIGHT manifold [15, 18] at y=109, z=wz -> pump at (18, 108, wz) facing UP keeps both legs <= 12!
    for (const wx of [15, 18]) {
        pipe(wx, 110, wz, ['up', 'down'], true, `water_r_${r}`);
        const hdirs = ['up'];
        if (wx === 18) hdirs.push('west', 'down');
        if (wx === 15) hdirs.push('east');
        pipe(wx, 109, wz, hdirs, true, `water_r_${r}`);
    }
    pipeSeg([16, 109, wz], [17, 109, wz], true, `water_r_${r}`);
    addPipeConn(16, 109, wz, 'west', true, `water_r_${r}`);
    addPipeConn(17, 109, wz, 'east', true, `water_r_${r}`);
    pump(18, 108, wz, 'up', `water_r_${r}`);
    pipeSeg([18, 107, wz], [18, fy + 1, wz], true, `water_r_${r}`);
    addPipeConn(18, 107, wz, 'up', true, `water_r_${r}`);
    addPipeConn(18, fy + 1, wz, 'down', true, `water_r_${r}`);
    pipe(18, fy, wz, ['up', 'south'], true, `water_r_${r}`);
    if (wz + 1 <= 25) {
        pipeSeg([18, fy, wz + 1], [18, fy, 25], true, `water_r_${r}`);
        addPipeConn(18, fy, wz + 1, 'north', true, `water_r_${r}`);
        addPipeConn(18, fy, 25, 'south', true, `water_r_${r}`);
    }
}

// --- 4f. Steam Export from 27 HX (y=112, z=rz -> 2 pumps @ 256 RPM per row -> SteamTank 13..15, 109..126, 27..29) ---
// Left half: HX [7, 8, 10, 11] (4 HX = 66 mB/tick) -> pump at x=11, y=112+r? Even cleaner: all run at y=112..114!
// Wait: row 0=112, row 1=113, row 2=114! That way ZERO horizontal crossings!
for (let r = 0; r < 3; r++) {
    const rz = HX_Z[r];
    const sy = 112 + r; // 112, 113, 114
    const lx = r === 0 ? 11 : r === 1 ? 10 : 12; // unused — keep clean: all run straight to SteamTank (13..15, z=27)!
    // Wait: LEFT collector: x=7..11 at y=112 -> rises to y=sy+1 (113, 114, 115)?
    // Even simpler: collect at y=112, pump SOUTH at x=13 (left: 4 HX) and x=15 (right: 5 HX) at y=112+r!
    // Left HX (r===0: [7,8,10] = 49.5 mB/tick -> fits 128 RPM starter pump; r===1,2: [7,8,10,11] = 66 mB/tick)
    const lEnd = r === 0 ? 10 : 11;
    const lex = r === 0 ? 10 : r === 1 ? 10 : 11;
    for (let x = 7; x <= lEnd; x++) {
        const dirs = [];
        if (x > 7) dirs.push('west');
        if (x < lEnd) dirs.push('east');
        if (HX_X.includes(x)) dirs.push('down');
        if (x === lex) dirs.push('up');
        pipe(x, 112, rz, dirs, true, `steam_l_${r}`);
    }
    if (r === 0) {
        // rz=17 -> pump at (12,112,23) keeps pull<=14, push<=4!
        pipe(10, 113, 17, ['down', 'south'], true, 'steam_l_0');
        pipe(10, 113, 18, ['north', 'east'], true, 'steam_l_0');
        pipe(11, 113, 18, ['west', 'east'], true, 'steam_l_0');
        pipe(12, 113, 18, ['west', 'down'], true, 'steam_l_0');
        pipe(12, 112, 18, ['up', 'south'], true, 'steam_l_0');
        pipeSeg([12, 112, 19], [12, 112, 22], true, 'steam_l_0');
        addPipeConn(12, 112, 19, 'north', true, 'steam_l_0');
        addPipeConn(12, 112, 22, 'south', true, 'steam_l_0');
        pump(12, 112, 23, 'south', 'steam_l_0');
        pipeSeg([12, 112, 24], [12, 112, 26], true, 'steam_l_0');
        addPipeConn(12, 112, 24, 'north', true, 'steam_l_0');
        addPipeConn(12, 112, 26, 'south', true, 'steam_l_0');
        pipe(12, 112, 27, ['north', 'east'], true, 'steam_l_0');
    } else if (r === 1) {
        // rz=20
        pipe(10, 113, 20, ['down', 'south'], true, 'steam_l_1');
        pipeSeg([10, 113, 21], [10, 113, 27], true, 'steam_l_1');
        addPipeConn(10, 113, 21, 'north', true, 'steam_l_1');
        addPipeConn(10, 113, 27, 'east', true, 'steam_l_1');
        pipe(11, 113, 27, ['west', 'east'], true, 'steam_l_1');
        pump(12, 113, 27, 'east', 'steam_l_1');
    } else {
        // rz=23
        pipe(11, 113, 23, ['down', 'up'], true, 'steam_l_2');
        pipe(11, 114, 23, ['down', 'south'], true, 'steam_l_2');
        pipe(11, 114, 24, ['north', 'south'], true, 'steam_l_2');
        pipe(11, 114, 25, ['north', 'east'], true, 'steam_l_2');
        pipe(12, 114, 25, ['west', 'east'], true, 'steam_l_2');
        pipe(13, 114, 25, ['west', 'south'], true, 'steam_l_2');
        pump(13, 114, 26, 'south', 'steam_l_2');
    }
    // Right HX (r===0: [11,13,14,16,17,19] = 99 mB/tick; r===1,2: [13,14,16,17,19] = 82.5 mB/tick) at y=112
    const rStart = r === 0 ? 11 : 13;
    const rex = r === 0 ? 16 : r === 1 ? 15 : 14;
    for (let x = rStart; x <= 19; x++) {
        const dirs = [];
        if (x > rStart) dirs.push('west');
        if (x < 19) dirs.push('east');
        if (HX_X.includes(x)) dirs.push('down');
        if (x === rex) dirs.push('up');
        pipe(x, 112, rz, dirs, true, `steam_r_${r}`);
    }
    if (r === 0) {
        // rz=17 -> pump at (16,114,21) keeps pull<=14, push<=8!
        pipe(16, 113, 17, ['down', 'up'], true, 'steam_r_0');
        pipe(16, 114, 17, ['down', 'south'], true, 'steam_r_0');
        pipeSeg([16, 114, 18], [16, 114, 20], true, 'steam_r_0');
        addPipeConn(16, 114, 18, 'north', true, 'steam_r_0');
        addPipeConn(16, 114, 20, 'south', true, 'steam_r_0');
        pump(16, 114, 21, 'south', 'steam_r_0');
        pipeSeg([16, 114, 22], [16, 114, 28], true, 'steam_r_0');
        addPipeConn(16, 114, 22, 'north', true, 'steam_r_0');
        addPipeConn(16, 114, 28, 'east', true, 'steam_r_0');
        pipe(17, 114, 28, ['west', 'south'], true, 'steam_r_0');
        pipe(17, 114, 29, ['north', 'west'], true, 'steam_r_0');
        pipe(16, 114, 29, ['east', 'west'], true, 'steam_r_0');
    } else if (r === 1) {
        // rz=20
        pipe(15, 113, 20, ['down', 'south'], true, 'steam_r_1');
        pipeSeg([15, 113, 21], [15, 113, 25], true, 'steam_r_1');
        addPipeConn(15, 113, 21, 'north', true, 'steam_r_1');
        addPipeConn(15, 113, 25, 'south', true, 'steam_r_1');
        pump(15, 113, 26, 'south', 'steam_r_1');
    } else {
        // rz=23 — pump placed at z=25 so it sits clear of steam_l_2 (13,114,26) and steam_r_1 (15,113,26)!
        pipe(14, 113, 23, ['down', 'up'], true, 'steam_r_2');
        pipe(14, 114, 23, ['down', 'south'], true, 'steam_r_2');
        pipe(14, 114, 24, ['north', 'south'], true, 'steam_r_2');
        pump(14, 114, 25, 'south', 'steam_r_2');
        pipe(14, 114, 26, ['north', 'south'], true, 'steam_r_2');
    }
}

// --- Fill Containment Dome floor/walls/roof (industrial_iron_block / framed_glass / stone_bricks) ---
for (let x = DOME_X1; x <= DOME_X2; x++) {
    for (let z = DOME_Z1; z <= DOME_Z2; z++) {
        // Floor y=110
        placeIfEmpty(x, DOME_Y1, z, 'minecraft:stone_bricks');
        // Roof y=115
        const isEdge = x === DOME_X1 || x === DOME_X2 || z === DOME_Z1 || z === DOME_Z2;
        placeIfEmpty(x, DOME_Y2, z, isEdge ? 'create:industrial_iron_block' : 'create:framed_glass');
        // Walls y=111..114
        if (isEdge) {
            for (let y = DOME_Y1 + 1; y < DOME_Y2; y++) {
                const frame = (x === DOME_X1 || x === DOME_X2) && (z === DOME_Z1 || z === DOME_Z2) || y === DOME_Y1 + 1;
                placeIfEmpty(x, y, z, frame ? 'create:industrial_iron_block' : 'create:framed_glass');
            }
        }
    }
}

// =========================================================================
// 5. 2-TIER MEGA STEAM TURBINE CATHEDRAL (55 MEGA + 22 INDUSTRIAL TURBINES)
// =========================================================================
const MEGA_COLS = [6, 10, 14, 18, 22]; // 5 columns sharing vertical side casings (x=4..24)
const MEGA_T1_Z = [31, 34, 37, 40, 43, 46]; // 30 turbines @ y=115 (casings 113..117, steam 118, exhaust 112)
const MEGA_T2_Z = [31, 34, 37, 40, 43];     // 25 turbines @ y=123 (casings 121..125, steam 126, exhaust 120)

function buildMegaTier(cy, zs, tierIdx) {
    for (const z of zs) {
        // Shared outer casings x=4..24
        for (let i = 0; i < MEGA_COLS.length; i++) {
            const cx = MEGA_COLS[i];
            for (let dx = -2; dx <= 2; dx++) {
                for (let dy = -2; dy <= 2; dy++) {
                    if (Math.abs(dx) === 2 || Math.abs(dy) === 2) {
                        placeIfEmpty(cx + dx, cy + dy, z, 'mega_turbine_casing');
                    }
                }
            }
            place(cx, cy, z, 'mega_turbine', { facing: 'north' });
            place(cx, cy, z - 1, 'mega_turbine_shaft', { axis: 'z' });
        }
    }
    const steamY = cy + 3;
    const exhY = cy - 3;
    // Per-column Steam manifold (fed from SteamTank 13..15, y=109..126, z=27..29 via pump at z=34)
    // Branch from SteamTank north/south face z=29 at y=steamY+1!
    for (let i = 0; i < MEGA_COLS.length; i++) {
        const cx = MEGA_COLS[i];
        const sNet = `mega_s_${tierIdx}_${i}`;
        const eNet = `mega_e_${tierIdx}_${i}`;
        // Column steam line along z=31..lastZ at y=steamY
        const zEnd = zs[zs.length - 1];
        for (let z = 30; z <= zEnd; z++) {
            const dirs = [];
            if (z > 30) dirs.push('north');
            if (z < zEnd) dirs.push('south');
            if (zs.includes(z)) dirs.push('down');
            if (z === 30) dirs.push('up');
            pipe(cx, steamY, z, dirs, true, sNet);
        }
        // Feed from SteamTank (13..15, steamY+1, 29) -> branch header at y=steamY+1, z=30
        if (cx === 14) {
            pump(14, steamY + 1, 30, 'down', sNet);
            pipeMeta.get(keyOf(14, steamY + 1, 30))?.dirs;
        } else {
            // Pull from SteamTank face (13 for west cols 6,10; 15 for east cols 18,22)
            // Keep x separated on z=30? Use y=steamY+1 (col 10,18) and y=steamY+2 (col 6,22) so ZERO overlap!
            const hy = (cx === 10 || cx === 18) ? steamY + 1 : steamY + 2;
            const tankX = cx < 14 ? 13 : 15;
            const stepX = cx < 14 ? -1 : 1;
            const outDir = cx < 14 ? 'west' : 'east';
            const inDir = OPP[outDir];
            if (hy === steamY + 2) pipe(cx, steamY + 1, 30, ['up', 'down'], true, sNet);
            pump(cx, hy, 30, 'down', sNet);
            // wait: pump facing down pulls from UP, not side! Instead put pump horizontal at hy!
            pumps.pop(); clear(cx, hy, 30);
            pipe(cx, hy, 30, [inDir, 'down'], true, sNet);
            const px = cx - stepX; // 1 block toward tank
            pump(px, hy, 30, outDir, sNet);
            // Connect px back to tankX at z=30 -> turn north at tankX? No, tank is at z=29!
            if (px - stepX !== tankX) {
                pipeSeg([px - stepX, hy, 30], [tankX, hy, 30], true, sNet);
                addPipeConn(px - stepX, hy, 30, outDir, true, sNet);
                addPipeConn(tankX, hy, 30, 'north', true, sNet);
            } else {
                // px is adjacent to tankX (e.g., cx=10 -> px=11 -> tankX=13!)
                pipe(tankX, hy, 30, [outDir, 'north'], true, sNet);
            }
            // Also fix pump facing for 10/18/6/22 if hy=steamY+2 -> tank at y=126 max!
            // If steamY=126 (Tier 2), hy=127/128 is ABOVE SteamTank (y=126)!
            // -> Instead pull from SteamTank at y=steamY (126) for Tier 2 using step y=126? Let's just raise SteamTank to y=128!
        }

        // Column exhaust line along z=31..zEnd+1 at y=exhY -> ExhaustTank (13..15, 109..121, 48..50)
        // Put exhaust pump pushing SOUTH at z=47 (Tier 1) or z=47 (Tier 2)!
        const ezEnd = zEnd;
        for (let z = 31; z <= 47; z++) {
            const dirs = [];
            if (z > 31) dirs.push('north');
            if (z < 47) dirs.push('south');
            if (zs.includes(z)) dirs.push('up');
            if (z === 47) dirs.push('south');
            pipe(cx, exhY, z, dirs, true, eNet);
        }
        if (cx === 14) {
            pump(14, exhY, 47, 'south', eNet); // replace pipe at (14, exhY, 47) — wait: fix!
        }
    }
}
// Actually let's rewrite SteamTank height to y=109..128 (20 high <= 32) and build Mega tiers super cleanly!
tankBox(13, 127, 27, 15, 128, 29);

function buildMegaTierClean(cy, zs, tierIdx) {
    for (const z of zs) {
        for (const cx of MEGA_COLS) {
            for (let dx = -2; dx <= 2; dx++) {
                for (let dy = -2; dy <= 2; dy++) {
                    if (Math.abs(dx) === 2 || Math.abs(dy) === 2) {
                        placeIfEmpty(cx + dx, cy + dy, z, 'mega_turbine_casing');
                    }
                }
            }
            place(cx, cy, z, 'mega_turbine', { facing: 'north' });
            place(cx, cy, z - 1, 'mega_turbine_shaft', { axis: 'z' });
        }
    }
    const steamY = cy + 3; // T1: 118, T2: 126
    const exhY = cy - 3;   // T1: 112, T2: 120
    const zEnd = zs[zs.length - 1];
    for (let i = 0; i < MEGA_COLS.length; i++) {
        const cx = MEGA_COLS[i];
        const sNet = `mega_s_${tierIdx}_${i}`;
        const sNetB = `mega_sb_${tierIdx}_${i}`;
        const eNet = `mega_e_${tierIdx}_${i}`;
        const eNetB = `mega_eb_${tierIdx}_${i}`;

        // Steam line split at midpoint z=38 (relay tank) + z=39 (pump) so every push/pull <= 8 blocks!
        for (let z = 31; z <= 37; z++) {
            const dirs = ['north', 'south'];
            if (zs.includes(z)) dirs.push('down');
            pipe(cx, steamY, z, dirs, true, sNet);
        }
        place(cx, steamY, 38, 'create:fluid_tank', { shape: 'window', top: true, bottom: true });
        pump(cx, steamY, 39, 'south', sNetB);
        for (let z = 40; z <= zEnd; z++) {
            const dirs = ['north'];
            if (z < zEnd) dirs.push('south');
            if (zs.includes(z)) dirs.push('down');
            pipe(cx, steamY, z, dirs, true, sNetB);
        }
        if (cx === 14) {
            pump(14, steamY, 30, 'south', sNet);
        } else {
            // Relay tank at (cx, steamY, 29) beside SteamTank (x=13..15, z=29); pump at (cx, steamY, 30) pushes south!
            const tankX = cx < 14 ? 13 : 15;
            const outDir = cx < 14 ? 'west' : 'east';
            const inDir = OPP[outDir];
            const dx = cx < 14 ? -1 : 1;
            const hy = (cx === 10 || cx === 18) ? steamY : steamY + 1;
            place(cx, steamY, 29, 'create:fluid_tank', { shape: 'window', top: true, bottom: true });
            pump(cx, steamY, 30, 'south', sNet);
            if (hy === steamY) {
                pump(tankX + dx, hy, 29, outDir, `mega_sf_${tierIdx}_${i}`);
                if (tankX + 2 * dx !== cx) {
                    pipeSeg([tankX + 2 * dx, hy, 29], [cx - dx, hy, 29], true, `mega_sf_${tierIdx}_${i}`);
                    addPipeConn(tankX + 2 * dx, hy, 29, inDir, true, `mega_sf_${tierIdx}_${i}`);
                    addPipeConn(cx - dx, hy, 29, outDir, true, `mega_sf_${tierIdx}_${i}`);
                }
            } else {
                pump(tankX + dx, hy, 29, outDir, `mega_sf_${tierIdx}_${i}`);
                pipeSeg([tankX + 2 * dx, hy, 29], [cx - dx, hy, 29], true, `mega_sf_${tierIdx}_${i}`);
                addPipeConn(tankX + 2 * dx, hy, 29, inDir, true, `mega_sf_${tierIdx}_${i}`);
                addPipeConn(cx - dx, hy, 29, outDir, true, `mega_sf_${tierIdx}_${i}`);
                pipe(cx, hy, 29, [inDir, 'down'], true, `mega_sf_${tierIdx}_${i}`);
            }
        }

        // Exhaust line split at midpoint z=38 (pump) + z=39 (relay tank) so every push/pull <= 8 blocks!
        const eRunEnd = tierIdx === 0 ? 46 : 46;
        for (let z = 31; z <= 37; z++) {
            const dirs = ['south'];
            if (z > 31) dirs.push('north');
            if (zs.includes(z)) dirs.push('up');
            pipe(cx, exhY, z, dirs, true, eNet);
        }
        pump(cx, exhY, 38, 'south', eNet);
        place(cx, exhY, 39, 'create:fluid_tank', { shape: 'window', top: true, bottom: true });
        for (let z = 40; z <= eRunEnd; z++) {
            const dirs = ['north'];
            if (z < eRunEnd) dirs.push('south');
            if (zs.includes(z)) dirs.push('up');
            if (z === eRunEnd) dirs.push('south');
            pipe(cx, exhY, z, dirs, true, eNetB);
        }
        pump(cx, exhY, 47, 'south', eNetB);
        if (cx !== 14) {
            // Relay tank at (cx, exhY, 48) beside ExhaustTank (x=13..15, z=48); pump pushes straight into ExhaustTank!
            const tankX = cx < 14 ? 13 : 15;
            const inDir = cx < 14 ? 'east' : 'west';
            const outDir = OPP[inDir];
            const dx = cx < 14 ? 1 : -1;
            const ey = (cx === 10 || cx === 18) ? exhY : exhY - 1;
            place(cx, exhY, 48, 'create:fluid_tank', { shape: 'window', top: true, bottom: true });
            if (ey === exhY) {
                pump(tankX - dx, ey, 48, inDir, `mega_ef_${tierIdx}_${i}`);
                if (cx + dx !== tankX - dx) {
                    pipeSeg([cx + dx, ey, 48], [tankX - 2 * dx, ey, 48], true, `mega_ef_${tierIdx}_${i}`);
                    addPipeConn(cx + dx, ey, 48, outDir, true, `mega_ef_${tierIdx}_${i}`);
                    addPipeConn(tankX - 2 * dx, ey, 48, inDir, true, `mega_ef_${tierIdx}_${i}`);
                }
            } else {
                pipe(cx, ey, 48, ['up', inDir], true, `mega_ef_${tierIdx}_${i}`);
                pipeSeg([cx + dx, ey, 48], [tankX - 2 * dx, ey, 48], true, `mega_ef_${tierIdx}_${i}`);
                addPipeConn(cx + dx, ey, 48, outDir, true, `mega_ef_${tierIdx}_${i}`);
                addPipeConn(tankX - 2 * dx, ey, 48, inDir, true, `mega_ef_${tierIdx}_${i}`);
                pump(tankX - dx, ey, 48, inDir, `mega_ef_${tierIdx}_${i}`);
            }
        }
    }
}

buildMegaTierClean(115, MEGA_T1_Z, 0); // 30 Mega Turbines (Tier 1)
buildMegaTierClean(123, MEGA_T2_Z, 1); // 25 Mega Turbines (Tier 2)

// --- 5b. 22 Industrial Turbines on Tier 2 Back Deck (2 rows of 11 at z=46, y=122 & y=125) ---
// Each row spans x=9..19 facing north (shaft at z=45).
// Steam on UP (y=123 for bot, y=126 for top -> fed from SteamTank via x=14 col 2 or dedicated pump!).
// Wait: col 2 Tier 2 exhaust line is at y=120, completely below y=121!
// Let's keep 22 Industrial Turbines: x=9..19, z=46, y=122 (11) & y=125 (11), facing north!
for (const iy of [122, 125]) {
    for (let x = 9; x <= 19; x++) {
        place(x, iy, 46, 'industrial_turbine', { facing: 'north' });
        place(x, iy, 45, 'create:shaft', { axis: 'z' });
    }
}
// Steam manifold for both Industrial rows (5.5 mB/tick total -> 1 pump @ 32 RPM = 16 mB/tick!).
// Tap straight off col 2 Tier 2 steam line (14, 126, 43) — remember Tier 2 col 2 only has 5 Mega (40 mB/tick)
// while its 128 RPM pump moves 64 mB/tick (24 mB/tick spare for the 5.5 mB/tick Industrial bank!!).
for (let x = 9; x <= 19; x++) {
    const d1 = ['down'];
    if (x > 9) d1.push('west');
    if (x < 19) d1.push('east');
    if (x === 14) d1.push('south');
    pipe(x, 123, 46, d1, true, 'ind_steam');

    const d2 = ['down'];
    if (x > 9) d2.push('west');
    if (x < 19) d2.push('east');
    if (x === 14) d2.push('north');
    pipe(x, 126, 46, d2, true, 'ind_steam');
}
// Relay tank at (14,126,44) + dedicated pump (14,126,45) so both Mega col 2 (dist 14) and all 22 Ind (dist 10) stay <= 16!
pipeMeta.get(keyOf(14, 126, 43)).dirs.add('south');
place(14, 126, 44, 'create:fluid_tank', { shape: 'window', top: true, bottom: true });
pump(14, 126, 45, 'south', 'ind_steam');
pipeMeta.get(keyOf(14, 126, 46)).dirs.add('south');
pipe(14, 126, 47, ['north', 'down'], true, 'ind_steam');
pipe(14, 125, 47, ['up', 'down'], true, 'ind_steam');
pipe(14, 124, 47, ['up', 'down'], true, 'ind_steam');
pipe(14, 123, 47, ['up', 'north'], true, 'ind_steam');

// Exhaust manifold for both Industrial rows (5.5 mB/tick -> into ExhaustTank top y=121, z=48!)
for (let x = 9; x <= 19; x++) {
    const d1 = ['up'];
    if (x > 9) d1.push('west');
    if (x < 19) d1.push('east');
    if (x === 13) d1.push('south');
    pipe(x, 121, 46, d1, true, 'ind_exh');

    const d2 = ['up'];
    if (x > 9) d2.push('west');
    if (x < 19) d2.push('east');
    if (x === 15) d2.push('south');
    pipe(x, 124, 46, d2, true, 'ind_exh');
}
// Bottom row exhaust (13,121,46) -> (13,121,47) -> ExhaustTank (13,121,48) (pump @ 32 RPM)
pump(13, 121, 47, 'south', 'ind_exh');
// Top row exhaust (15,124,46) -> (15,124,47) -> down through pump at (15,123,47) -> (15,121,47) -> ExhaustTank (15,121,48)!
pipe(15, 124, 47, ['north', 'down'], true, 'ind_exh');
pump(15, 123, 47, 'down', 'ind_exh');
pipe(15, 122, 47, ['up', 'down'], true, 'ind_exh');
pipe(15, 121, 47, ['up', 'south'], true, 'ind_exh');

// =========================================================================
// 6. CONDENSER POOL (24 Reaction Vats 8x3) + 20 ENCASED FANS OVER PACKED ICE
// =========================================================================
// Pool: x=10..17, z=54..56, y=111 (96,000 mB input + 96,000 mB output)
for (let x = 10; x <= 17; x++) {
    for (let z = 54; z <= 56; z++) {
        place(x, 111, z, 'reaction_vat', {
            north: z === 54, south: z === 56, west: x === 10, east: x === 17,
        });
    }
}
// 20 Encased Fans @ 64 RPM over Packed Ice -> 20 * 500 = 10,000 mB/s (500 mB/tick >> 445.5 mB/tick!)
// North: 8 fans at x=10..17, z=52, y=111, facing south (Packed Ice @ z=53, y=110; chain drive @ z=51)
// South: 8 fans at x=10..17, z=58, y=111, facing north (Packed Ice @ z=57, y=110; chain drive @ z=59)
// West:  2 fans at x=8, z=54..55, y=111, facing east     (Packed Ice @ x=9, y=110)
// East:  2 fans at x=19, z=54..55, y=111, facing west    (Packed Ice @ x=18, y=110)
for (let x = 10; x <= 17; x++) {
    place(x, 111, 52, 'create:encased_fan', { facing: 'south' });
    place(x, 110, 53, 'minecraft:packed_ice');
    place(x, 111, 58, 'create:encased_fan', { facing: 'north' });
    place(x, 110, 57, 'minecraft:packed_ice');
}
for (const z of [54, 55]) {
    place(8, 111, z, 'create:encased_fan', { facing: 'east' });
    place(9, 110, z, 'minecraft:packed_ice');
    place(19, 111, z, 'create:encased_fan', { facing: 'west' });
    place(18, 110, z, 'minecraft:packed_ice');
}

// ExhaustTank (13..15, 109..121, 48..50) -> 4 pumps @ 256 RPM (512 mB/tick) into Vat bottom!
for (const ex of [13, 14, 15]) {
    pump(ex, 109, 51, 'south', `exh_vat_${ex}`);
    pipeSeg([ex, 109, 52], [ex, 109, 54], true, `exh_vat_${ex}`);
    addPipeConn(ex, 109, 52, 'north', true, `exh_vat_${ex}`);
    addPipeConn(ex, 109, 54, 'up', true, `exh_vat_${ex}`);
    pipe(ex, 110, 54, ['down', 'up'], true, `exh_vat_${ex}`);
}
// 4th exhaust line from (13,109,49) west -> (12,109,49) -> south to z=54 -> up into Vat (12,111,54)!
pump(12, 109, 49, 'west', 'exh_vat_12');
pipe(11, 109, 49, ['east', 'south'], true, 'exh_vat_12');
pipeSeg([11, 109, 50], [11, 109, 54], true, 'exh_vat_12');
addPipeConn(11, 109, 50, 'north', true, 'exh_vat_12');
addPipeConn(11, 109, 54, 'up', true, 'exh_vat_12');
pipe(11, 110, 54, ['down', 'up'], true, 'exh_vat_12');

// Water return from Vat bottom (y=110) -> 4 parallel pipes @ 256 RPM (512 mB/tick) -> WaterTank_L/R
for (const side of ['west', 'east']) {
    const isW = side === 'west';
    const xs = isW ? [2, 3] : [25, 26];
    const vatXs = isW ? [10, 11] : [16, 17];
    const tankX = isW ? 6 : 19;
    const inDir = isW ? 'west' : 'east';
    const outDir = OPP[inDir];
    const step = isW ? 1 : -1;
    for (let k = 0; k < 2; k++) {
        const lx = xs[k];
        const ly = isW ? 108 - k : 107 + k;
        const vx = vatXs[k];
        const net1 = `wret_${side}_${k}_a`;
        const net2 = `wret_${side}_${k}_b`;
        pipe(vx, 110, 56, ['up', 'down'], true, net1);
        pipe(vx, 109, 56, ['up', 'down'], true, net1);
        if (ly < 108) pipe(vx, 108, 56, ['up', 'down'], true, net1);
        pipe(vx, ly, 56, ['up', inDir], true, net1);
        if (vx - step !== lx) {
            pipeSeg([vx - step, ly, 56], [lx, ly, 56], true, net1);
            addPipeConn(vx - step, ly, 56, outDir, true, net1);
        }
        pipeMeta.get(keyOf(lx, ly, 56)).dirs.add('north');
        pipeMeta.get(keyOf(lx, ly, 56)).dirs.delete(inDir);
        pump(lx, ly, 55, 'north', net1);
        pipeSeg([lx, ly, 54], [lx, ly, 41], true, net1);
        addPipeConn(lx, ly, 54, 'south', true, net1);
        addPipeConn(lx, ly, 41, 'north', true, net1);
        place(lx, ly, 40, 'create:fluid_tank', { shape: 'window', top: true, bottom: true });
        pipeSeg([lx, ly, 39], [lx, ly, 35], true, net2);
        addPipeConn(lx, ly, 39, 'south', true, net2);
        addPipeConn(lx, ly, 35, 'north', true, net2);
        pump(lx, ly, 34, 'north', net2);
        pipeSeg([lx, ly, 33], [lx, ly, 27], true, net2);
        addPipeConn(lx, ly, 33, 'south', true, net2);
        addPipeConn(lx, ly, 27, outDir, true, net2);
        pipeSeg([lx + step, ly, 27], [tankX - step, ly, 27], true, net2);
        addPipeConn(lx + step, ly, 27, inDir, true, net2);
        addPipeConn(tankX - step, ly, 27, outDir, true, net2);
    }
}

for (let x = 2; x <= 26; x++) {
    for (let z = 26; z <= 59; z++) {
        if (x >= 9 && x <= 18 && z >= 53 && z <= 57) continue;
        placeIfEmpty(x, 110, z, 'minecraft:polished_deepslate');
    }
}

// =========================================================================
// 8. KINETIC POWER NETWORKS (100% SELF-POWERED — ZERO CREATIVE MOTORS!)
// =========================================================================
// Exact Create rules enforced:
//   - shaft { axis }: connects along ±axis
//   - gearbox { axis }: connects along the 4 perpendicular directions (never ±axis)
//   - cogwheel { axis }: connects along ±axis; meshes laterally w/ same-axis cogwheel or pump
//   - large_cogwheel { axis }: connects along ±axis; meshes laterally w/ same-axis cogwheel (2:1)
//   - encased_chain_drive { axis, part, axis_along_first }: connects ±axis & along chain axis (same sign & RPM!)
// Every routed node tracks its (netGroup, rpm) so distinct networks or speeds NEVER collide.

const kinGroup = new Map(); // "x,y,z" -> groupName ("starter_32", "starter_128", "busA_64", ...)
const KIN_IDS = new Set([
    'create:shaft', 'create:gearbox', 'create:cogwheel', 'create:large_cogwheel',
    'create:encased_chain_drive', 'create:mechanical_pump', 'create:fluid_valve',
    'create:gearshift', 'create:encased_fan', 'modernindustry:gas_scrubber',
    'modernindustry:mega_turbine', 'modernindustry:mega_turbine_shaft',
    'modernindustry:industrial_turbine', 'modernindustry:fuel_engine',
]);
const PERP_DIRS = {
    x: ['up', 'down', 'north', 'south'],
    y: ['east', 'west', 'north', 'south'],
    z: ['east', 'west', 'up', 'down'],
};
const THIRD_AXIS = (a, b) => ['x', 'y', 'z'].find(c => c !== a && c !== b);
const POS_DIRS = { x: 'east', y: 'up', z: 'south' };
const NEG_DIRS = { x: 'west', y: 'down', z: 'north' };

function kinPlace(x, y, z, id, props, group, nbt = null) {
    place(x, y, z, id, props, nbt);
    kinGroup.set(keyOf(x, y, z), group);
}

// Protect all non-bus turbine shafts, ALL 55 Mega Turbine 3x3 clear air rings, and Industrial Turbine front shafts!
const reserved = new Set();
for (const z of MEGA_T1_Z) for (const cx of MEGA_COLS) {
    for (let dx = -1; dx <= 1; dx++) for (let dy = -1; dy <= 1; dy++) {
        if (dx === 0 && dy === 0) continue;
        reserved.add(keyOf(cx + dx, 115 + dy, z));
    }
    if (z === 31 && (cx === 14 || cx === 10)) continue; // Mega #0 (Bus A) & Mega #1 (Bus B)
    reserved.add(keyOf(cx, 115, z - 1));
    reserved.add(keyOf(cx, 115, z - 2));
}
for (const z of MEGA_T2_Z) for (const cx of MEGA_COLS) {
    for (let dx = -1; dx <= 1; dx++) for (let dy = -1; dy <= 1; dy++) {
        if (dx === 0 && dy === 0) continue;
        reserved.add(keyOf(cx + dx, 123 + dy, z));
    }
    reserved.add(keyOf(cx, 123, z - 1));
    reserved.add(keyOf(cx, 123, z - 2));
}
for (const iy of [122, 125]) for (let x = 9; x <= 19; x++) {
    if (iy === 122 && x === 9) continue; // Ind #0 (Starter permanent backup)
    reserved.add(keyOf(x, iy, 45));
    reserved.add(keyOf(x, iy, 44));
}
reserved.delete(keyOf(9, 122, 44));

// Also forbid placing shafts on dome walls/floor directly inside air-touching zones EXCEPT shafts (which ARE in DOME_PASS!).
// Wait: inside ContainmentDome, FluidValve/Gearshift pocket is already sealed. Never overwrite solid walls/machines/tanks!
function canOccupyKinetic(x, y, z) {
    if (!inBounds(x, y, z)) return false;
    if (y < 94 || y > 130) return false;
    const k = keyOf(x, y, z);
    if (reserved.has(k) || grid.has(k)) return false;
    // Never replace dome wall/roof/floor cells so we preserve the airtight seal check (shafts pass cleanly via open air or explicit walls)
    if (y === DOME_Y1 || y === DOME_Y2) {
        if (x >= DOME_X1 && x <= DOME_X2 && z >= DOME_Z1 && z <= DOME_Z2) return false;
    }
    if ((x === DOME_X1 || x === DOME_X2 || z === DOME_Z1 || z === DOME_Z2) && x >= DOME_X1 && x <= DOME_X2 && z >= DOME_Z1 && z <= DOME_Z2 && y >= DOME_Y1 && y <= DOME_Y2) {
        return false;
    }
    // Keep Vat air & Packed Ice clear!
    if (x >= 9 && x <= 18 && y >= 110 && y <= 113 && z >= 53 && z <= 57) return false;
    return true;
}

// Helper: does a kinetic block at (nx,ny,nz) connect toward direction d (facing away from (nx,ny,nz))?
function blockConnectsToward(b, d) {
    if (!b) return false;
    const ax = DIR_AXIS[d];
    if (b.id === 'create:shaft' || b.id === 'create:cogwheel' || b.id === 'create:large_cogwheel'
        || b.id === 'create:encased_chain_drive' || b.id === 'create:gearshift'
        || b.id === 'modernindustry:mega_turbine_shaft') {
        return b.props.axis === ax;
    }
    if (b.id === 'create:gearbox') return b.props.axis !== ax;
    if (b.id === 'create:fluid_valve') return b.props.axis_along_first === 'true' ? ax === 'x' : ax === 'z';
    if (b.id === 'create:encased_fan') return d === OPP[b.props.facing];
    if (b.id === 'modernindustry:gas_scrubber') return ax === 'x';
    if (b.id === 'modernindustry:mega_turbine' || b.id === 'modernindustry:industrial_turbine'
        || b.id === 'modernindustry:fuel_engine') return d === b.props.facing;
    return false;
}

// Check every routed branch avoids placing a shaft/gearbox touching ANY existing kinetic block (even same group!)
// except on the explicit spine tap at the goal.
function safeForGroup(x, y, z, group, blockId, axis, allowSet = new Set()) {
    const fake = { id: blockId, props: { axis } };
    for (const [d, [dx, dy, dz]] of Object.entries(DIRS)) {
        const nx = x + dx, ny = y + dy, nz = z + dz;
        const nk = keyOf(nx, ny, nz);
        if (allowSet.has(nk)) continue;
        const nb = get(nx, ny, nz);
        if (!nb || !KIN_IDS.has(nb.id)) continue;
        const aConn = blockConnectsToward(fake, d);
        const bConn = blockConnectsToward(nb, OPP[d]);
        if (aConn && bConn) return false;
    }
    return true;
}

// Wait: when routing through dome walls/floor, permit passing through stone_bricks/framed_glass/industrial_iron_block ONLY as shaft!
function canOccupyWithDomePass(x, y, z) {
    if (!inBounds(x, y, z)) return false;
    if (y < 94 || y > 130) return false;
    const k = keyOf(x, y, z);
    if (reserved.has(k)) return false;
    if (x >= 9 && x <= 18 && y >= 110 && y <= 113 && z >= 53 && z <= 57) return false;
    const cur = get(x, y, z);
    if (!cur) return true;
    // Allow shafts to punch cleanly through dome glass/stone/iron wall/floor/roof (create:shaft is in DOME_PASS!)
    if ((cur.id === 'create:framed_glass' || cur.id === 'minecraft:stone_bricks' || cur.id === 'create:industrial_iron_block' || cur.id === 'minecraft:polished_deepslate')
        && !(y === 110 && x === 14 && z === 14)) {
        return true;
    }
    return false;
}

// Min-heap A* router: finds shortest collision-free orthogonal shaft+gearbox path from `start`
// (entering on `startDir`) to ANY block in `targetSet` (which belongs to `group`!).
function routeToGroup(startX, startY, startZ, startAxis, group, targetPredicate, allowDomePunch = true, forbidden = new Set()) {
    // State: (x, y, z, outAxis) — wait, moving along direction d means entering cell on axis DIR_AXIS[d]
    // Cost: 1 per shaft step, 6 per gearbox turn, +2 for punching through dome glass/brick.
    const dist = new Map();
    const prev = new Map();
    const heap = [];
    const push = (cost, state) => {
        heap.push([cost, state]);
        let i = heap.length - 1;
        while (i > 0) {
            const p = (i - 1) >> 1;
            if (heap[p][0] <= heap[i][0]) break;
            [heap[p], heap[i]] = [heap[i], heap[p]];
            i = p;
        }
    };
    const pop = () => {
        const top = heap[0];
        const last = heap.pop();
        if (heap.length) {
            heap[0] = last;
            let i = 0;
            while (true) {
                let l = 2 * i + 1, r = 2 * i + 2, s = i;
                if (l < heap.length && heap[l][0] < heap[s][0]) s = l;
                if (r < heap.length && heap[r][0] < heap[s][0]) s = r;
                if (s === i) break;
                [heap[i], heap[s]] = [heap[s], heap[i]];
                i = s;
            }
        }
        return top;
    };

    // Precompute target coords of `group` for A* Manhattan heuristic (100x faster!)
    const goals = [];
    for (const [gk, gg] of kinGroup) {
        if (gg !== group) continue;
        const g = parseKey(gk);
        if (g[0] === startX && g[1] === startY && g[2] === startZ) continue;
        const gb = get(g[0], g[1], g[2]);
        if (gb && (gb.id === 'create:shaft' || gb.id === 'create:gearbox')) goals.push(g);
    }
    const heur = (x, y, z) => {
        let best = 1e9;
        for (let i = 0; i < goals.length; i++) {
            const g = goals[i];
            const d = Math.abs(x - g[0]) + Math.abs(y - g[1]) + Math.abs(z - g[2]);
            if (d < best) best = d;
        }
        return best === 1e9 ? 0 : best * 3;
    };

    // Start from the already-placed endpoint (startX, startY, startZ) with `startAxis`.
    const startKey = `${startX},${startY},${startZ},${startAxis}`;
    dist.set(startKey, 0);
    push(heur(startX, startY, startZ), [startX, startY, startZ, startAxis, 0]);

    let goalState = null;
    let steps = 0;
    while (heap.length && steps++ < 80000) {
        const [, [x, y, z, ax, cost]] = pop();
        const sk = `${x},${y},${z},${ax}`;
        if (cost !== dist.get(sk)) continue;

        // Check if we can step directly into a target block along `ax` (or turn via gearbox at (x,y,z)!)
        const isOrigin = x === startX && y === startY && z === startZ;
        const canTurnHere = !isOrigin && !get(x, y, z); // origin already has a block; turning needs a gearbox!
        for (const [d, [dx, dy, dz]] of Object.entries(DIRS)) {
            const na = DIR_AXIS[d];
            const turning = na !== ax;
            if (turning && !canTurnHere) continue;
            // Ensure turning gearbox wouldn't touch a foreign shaft on its other 2 perpendicular faces!
            const nx = x + dx, ny = y + dy, nz = z + dz;
            const nk = keyOf(nx, ny, nz);
            if (!inBounds(nx, ny, nz)) continue;

            if (nx === startX && ny === startY && nz === startZ) continue;
            if (targetPredicate(nx, ny, nz, d, na, group, keyOf(x, y, z))) {
                // Verify we can place gearbox at (x,y,z) if turning
                if (turning) {
                    const gax = THIRD_AXIS(ax, na);
                    if (!safeForGroup(x, y, z, group, 'create:gearbox', gax, new Set([nk]))) continue;
                }
                goalState = { prevSk: sk, x, y, z, ax, d, nx, ny, nz, na };
                break;
            }

            if (forbidden.has(nk)) continue;
            const occ = allowDomePunch ? canOccupyWithDomePass(nx, ny, nz) : canOccupyKinetic(nx, ny, nz);
            if (!occ) continue;
            const curN = get(nx, ny, nz);
            if (turning && curN) continue; // don't place a gearbox inside a dome wall!
            const stepId = 'create:shaft';
            const allow = (x === startX && y === startY && z === startZ) ? new Set([startKey]) : new Set();
            if (!safeForGroup(nx, ny, nz, group, stepId, na, new Set([keyOf(x, y, z)]))) continue;
            if (turning) {
                const gax = THIRD_AXIS(ax, na);
                const pInfo = prev.get(sk);
                const turnAllow = new Set([nk]);
                if (pInfo) turnAllow.add(keyOf(pInfo.x, pInfo.y, pInfo.z));
                else turnAllow.add(keyOf(startX, startY, startZ));
                if (!safeForGroup(x, y, z, group, 'create:gearbox', gax, turnAllow)) continue;
            }
            const nextCost = cost + 1 + (turning ? 6 : 0) + (curN ? 3 : 0);
            const nsk = `${nx},${ny},${nz},${na}`;
            if (nextCost < (dist.get(nsk) ?? Infinity)) {
                dist.set(nsk, nextCost);
                prev.set(nsk, { prevSk: sk, x, y, z, ax, d, turning });
                push(nextCost + heur(nx, ny, nz), [nx, ny, nz, na, nextCost]);
            }
        }
        if (goalState) break;
    }
    if (!goalState) throw new Error(`Route failed for ${group} from (${startX},${startY},${startZ}) axis=${startAxis}`);
    // Check whether adding the new route would create a cycle against itself or any existing block.
    // (For example, when a path turns right back next to an earlier cell of the same path.)
    const checkSet = new Set();
    const applyPlan = [];
    let curPlan = { x: goalState.x, y: goalState.y, z: goalState.z, outAx: goalState.na, prevSk: goalState.prevSk };
    applyPlan.push(curPlan);
    let pPlan = prev.get(goalState.prevSk);
    while (pPlan) {
        applyPlan.push({ x: pPlan.x, y: pPlan.y, z: pPlan.z, outAx: pPlan.turning ? DIR_AXIS[pPlan.d] : pPlan.ax, prevSk: pPlan.prevSk });
        pPlan = prev.get(pPlan.prevSk);
    }
    for (const s of applyPlan) {
        if (s.x === startX && s.y === startY && s.z === startZ) continue;
        checkSet.add(keyOf(s.x, s.y, s.z));
    }
    for (let i = 0; i < applyPlan.length; i++) {
        const s = applyPlan[i];
        if (s.x === startX && s.y === startY && s.z === startZ) continue;
        const inAx = i + 1 < applyPlan.length ? applyPlan[i + 1].outAx : startAxis;
        const fake = inAx !== s.outAx
            ? { id: 'create:gearbox', props: { axis: THIRD_AXIS(inAx, s.outAx) } }
            : { id: 'create:shaft', props: { axis: s.outAx } };
        const allowed = new Set();
        if (i === 0) allowed.add(keyOf(goalState.nx, goalState.ny, goalState.nz));
        else allowed.add(keyOf(applyPlan[i - 1].x, applyPlan[i - 1].y, applyPlan[i - 1].z));
        if (i + 1 < applyPlan.length) allowed.add(keyOf(applyPlan[i + 1].x, applyPlan[i + 1].y, applyPlan[i + 1].z));
        else allowed.add(keyOf(startX, startY, startZ));
        for (const [d2, [dx2, dy2, dz2]] of Object.entries(DIRS)) {
            const nk2 = keyOf(s.x + dx2, s.y + dy2, s.z + dz2);
            if (allowed.has(nk2)) continue;
            const nb2 = get(s.x + dx2, s.y + dy2, s.z + dz2);
            if (nb2 && KIN_IDS.has(nb2.id) && blockConnectsToward(fake, d2) && blockConnectsToward(nb2, OPP[d2])) {
                throw new Error(`Route self/adj collision for ${group} at ${s.x},${s.y},${s.z} -> ${nk2}`);
            }
        }
    }

    // Upgrade tapped spine shaft into a gearbox if entering perpendicularly (preserving Z continuity!)
    const gBlock = get(goalState.nx, goalState.ny, goalState.nz);
    if (gBlock && gBlock.id === 'create:shaft' && gBlock.props.axis !== goalState.na) {
        place(goalState.nx, goalState.ny, goalState.nz, 'create:gearbox', { axis: THIRD_AXIS(gBlock.props.axis, goalState.na) }, null, true);
        kinGroup.set(keyOf(goalState.nx, goalState.ny, goalState.nz), group);
    }
    console.log(`  routed ${group} (${startX},${startY},${startZ})->(${goalState.nx},${goalState.ny},${goalState.nz}) in ${steps} steps`);

    // Reconstruct & place shafts / gearboxes (only replacing empty or approved dome wall/floor blocks)
    const placed = [];
    const applyTurnOrShaft = (x, y, z, inAx, outAx) => {
        if (x === startX && y === startY && z === startZ) return;
        const cur = get(x, y, z);
        if (cur && cur.id === 'create:gearbox') return;
        if (cur && (cur.id === 'create:shaft')) {
            if (inAx !== outAx) {
                const gax = THIRD_AXIS(inAx, outAx);
                place(x, y, z, 'create:gearbox', { axis: gax }, null, true);
                kinGroup.set(keyOf(x, y, z), group);
            }
            return;
        }
        if (inAx !== outAx) {
            const gax = THIRD_AXIS(inAx, outAx);
            place(x, y, z, 'create:gearbox', { axis: gax }, null, Boolean(cur));
        } else {
            place(x, y, z, 'create:shaft', { axis: outAx, waterlogged: false }, null, Boolean(cur));
        }
        kinGroup.set(keyOf(x, y, z), group);
        spineCells.add(keyOf(x, y, z));
        placed.push([x, y, z]);
    };

    const stepsRev = applyPlan;
    for (let i = 0; i < stepsRev.length; i++) {
        const s = stepsRev[i];
        const inAx = i + 1 < stepsRev.length ? stepsRev[i + 1].outAx : startAxis;
        applyTurnOrShaft(s.x, s.y, s.z, inAx, s.outAx);
    }
    return placed;
}

// Allow tapping ANY dedicated spine shaft of `group` from a perpendicular side (upgrades shaft -> gearbox preserving Z!)
// Also guarantee pure tree: route branches never touch each other or cogwheels laterally!
const spineCells = new Set();
function registerSpine(x, y, z) { spineCells.add(keyOf(x, y, z)); }
for (let z = 14; z <= 32; z++) if (z !== 23 && z !== 22) registerSpine(12, 99, z);
registerSpine(10, 99, 24);
for (let z = 12; z <= 49; z++) if (z !== 30 && z !== 32 && z !== 46) registerSpine(27, 97, z);
for (let z = 44; z <= 49; z++) if (z !== 46) registerSpine(28, 96, z);
for (let z = 12; z <= 49; z++) if (z !== 32 && z !== 22) registerSpine(26, 96, z);
for (let z = 12; z <= 31; z++) if (z !== 22) registerSpine(25, 97, z);
for (let z = 12; z <= 59; z++) if (z !== 30 && z !== 32) registerSpine(1, 96, z);
for (let z = 12; z <= 56; z++) if (z !== 33) registerSpine(3, 96, z);

function onDomeBoundary(x, y, z) {
    if (x < DOME_X1 || x > DOME_X2 || y < DOME_Y1 || y > DOME_Y2 || z < DOME_Z1 || z > DOME_Z2) return false;
    return x === DOME_X1 || x === DOME_X2 || y === DOME_Y1 || y === DOME_Y2 || z === DOME_Z1 || z === DOME_Z2;
}
function tapGroupSpine(nx, ny, nz, d, na, group, fromKey) {
    const k = keyOf(nx, ny, nz);
    if (!spineCells.has(k) || kinGroup.get(k) !== group) return false;
    const b = get(nx, ny, nz);
    if (!b) return false;
    if (b.id === 'create:gearbox') return b.props.axis !== na;
    if (b.id === 'create:shaft') {
        if (b.props.axis === na) return true;
        if (onDomeBoundary(nx, ny, nz)) return false; // keep dome walls/floor strictly shaft-only!
        const gax = THIRD_AXIS(b.props.axis, na);
        const allow = new Set();
        if (fromKey) allow.add(fromKey);
        const [adx, ady, adz] = DIRS[POS_DIRS[b.props.axis]];
        allow.add(keyOf(nx + adx, ny + ady, nz + adz));
        allow.add(keyOf(nx - adx, ny - ady, nz - adz));
        return safeForGroup(nx, ny, nz, group, 'create:gearbox', gax, allow);
    }
    return false;
}

// --- 8a. Helper: place a cogwheel beside a pump (or stacked pump group!) ---
function pumpCog(x, y, z, axis, group) {
    kinPlace(x, y, z, 'create:cogwheel', { axis, waterlogged: false }, group);
}

// --- 8b. Place the 4 Encased Chain Drive rows for all 20 Condenser Encased Fans ---
for (let x = 10; x <= 17; x++) {
    const part = x === 10 ? 'start' : x === 17 ? 'end' : 'middle';
    kinPlace(x, 111, 51, 'create:encased_chain_drive', { axis: 'z', axis_along_first: true, part }, 'busB_64');
}
for (let x = 10; x <= 17; x++) {
    const part = x === 10 ? 'start' : x === 17 ? 'end' : 'middle';
    kinPlace(x, 111, 59, 'create:encased_chain_drive', { axis: 'z', axis_along_first: true, part }, 'busB_64');
}
for (const z of [54, 55]) {
    const part = z === 54 ? 'start' : 'end';
    kinPlace(7, 111, z, 'create:encased_chain_drive', { axis: 'x', axis_along_first: false, part }, 'busB_64');
}
for (const z of [54, 55]) {
    const part = z === 54 ? 'start' : 'end';
    kinPlace(20, 111, z, 'create:encased_chain_drive', { axis: 'x', axis_along_first: false, part }, 'busB_64');
}

// --- 8c. Place the 2 vertical Cold Salt Drop Shafts (x=4 & x=24, z=13, y=23..107) + 14 Cogwheels ---
for (const side of ['west', 'east']) {
    const rx = side === 'west' ? 4 : 24;
    for (let y = 23; y <= 107; y++) {
        if (RELAY_TANKS_Y.includes(y + 1)) {
            pumpCog(rx, y, 13, 'y', 'busB_256');
        } else {
            kinPlace(rx, y, 13, 'create:shaft', { axis: 'y', waterlogged: false }, 'busB_256');
        }
    }
}

// --- 8d. Place Bus Spines & Gear Ratio Sets on Clean Basement Decks (y=96..101) ---
// Helper: 2x speed-up or 1/2 step-down along Z-axis.
// In Create, large_cogwheel + cogwheel on the same axis mesh DIAGONALLY (|dx|=1, |dy|=1, dz=0).
function ratioPair(x, y, z, inGroup, outGroup, speedUp) {
    kinPlace(x, y, z, speedUp ? 'create:large_cogwheel' : 'create:cogwheel', { axis: 'z', waterlogged: false }, inGroup);
    kinPlace(x + 1, y + 1, z, speedUp ? 'create:cogwheel' : 'create:large_cogwheel', { axis: 'z', waterlogged: false }, outGroup);
}
function ratio4x(x, y, z, inGroup, midGroup, outGroup) {
    ratioPair(x, y, z, inGroup, midGroup, true);
    kinPlace(x + 1, y + 1, z + 1, 'create:large_cogwheel', { axis: 'z', waterlogged: false }, midGroup);
    kinPlace(x + 2, y, z + 1, 'create:cogwheel', { axis: 'z', waterlogged: false }, outGroup);
}

// --- STARTER BUS (Black-start Fuel Engine + 2 opposed Engine Cylinders = 3,584 SU @ 32 RPM, 66.6 s / bucket) ---
// Fuel Engine at (10, 99, 26) facing north -> cylinders on UP/DOWN (y=98,100)
kinPlace(10, 99, 26, 'modernindustry:fuel_engine', { facing: 'north' }, 'starter_32');
place(10, 100, 26, 'engine_cylinder', { facing: 'up' });
place(10, 98, 26, 'engine_cylinder', { facing: 'down' });
// 1:4 step-up -> starter_128 spine at x=12, y=99, z=14..32 (leave z=24..25 as open starter_32 shafts!)
// Invert once at (10,99,25) so after the tap gearbox at (10,99,24) -> ratio4x, starter_128 drives FluidValve FORWARD (+128)!
kinPlace(10, 99, 25, 'create:gearbox', { axis: 'y' }, 'starter_32');
kinPlace(10, 99, 24, 'create:gearbox', { axis: 'y' }, 'starter_32');
kinPlace(10, 99, 23, 'create:shaft', { axis: 'z', waterlogged: false }, 'starter_32');
ratio4x(10, 99, 22, 'starter_32', 'starter_64', 'starter_128');
for (let z = 14; z <= 32; z++) {
    if (z === 23) continue; // cogwheel already placed!
    kinPlace(12, 99, z, 'create:shaft', { axis: 'z', waterlogged: false }, 'starter_128');
}
// Mark FluidValve gearshift as starter_128
kinGroup.set(keyOf(14, 110, 15), 'starter_128');
kinGroup.set(keyOf(13, 110, 15), 'starter_128');

// --- BUS A (Mega #0 @ 14,115,31 -> 65,536 SU @ 64 RPM -> drop to y=114 -> east spine at x=27, y=97, z=12..49) ---
place(14, 115, 30, 'create:gearbox', { axis: 'x' }, null, true);
kinGroup.set(keyOf(14, 115, 30), 'busA_64');
kinGroup.set(keyOf(14, 115, 31), 'busA_64');
kinPlace(14, 114, 30, 'create:gearbox', { axis: 'z' }, 'busA_64');
for (let x = 15; x <= 26; x++) kinPlace(x, 114, 30, 'create:shaft', { axis: 'x', waterlogged: false }, 'busA_64');
kinPlace(27, 114, 30, 'create:gearbox', { axis: 'z' }, 'busA_64');
for (let y = 98; y <= 113; y++) kinPlace(27, y, 30, 'create:shaft', { axis: 'y', waterlogged: false }, 'busA_64');
kinPlace(27, 97, 30, 'create:gearbox', { axis: 'x' }, 'busA_64');
for (let z = 12; z <= 49; z++) {
    if (z === 30) continue;
    kinPlace(27, 97, z, 'create:shaft', { axis: 'z', waterlogged: false }, 'busA_64');
}
// Ratios off Bus A (x=27, y=97): alternating y=97 / y=96 so every large+small cog pair meshes diagonally!
place(27, 97, 46, 'create:cogwheel', { axis: 'z', waterlogged: false }, null, true);
kinGroup.set(keyOf(27, 97, 46), 'busA_64');
kinPlace(28, 96, 46, 'create:large_cogwheel', { axis: 'z', waterlogged: false }, 'busA_32');
for (let z = 44; z <= 49; z++) if (z !== 46) kinPlace(28, 96, z, 'create:shaft', { axis: 'z', waterlogged: false }, 'busA_32');
// Step up 64 -> 128 diagonally onto x=26, y=96 at z=32
place(27, 97, 32, 'create:large_cogwheel', { axis: 'z', waterlogged: false }, null, true);
kinPlace(26, 96, 32, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'busA_128');
for (let z = 12; z <= 49; z++) if (z !== 32) kinPlace(26, 96, z, 'create:shaft', { axis: 'z', waterlogged: false }, 'busA_128');
// Step up 128 -> 256 diagonally onto x=25, y=97 at z=22
place(26, 96, 22, 'create:large_cogwheel', { axis: 'z', waterlogged: false }, null, true);
kinPlace(25, 97, 22, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'busA_256');
for (let z = 12; z <= 31; z++) if (z !== 22) kinPlace(25, 97, z, 'create:shaft', { axis: 'z', waterlogged: false }, 'busA_256');

// --- BUS B (Mega #1 @ 10,115,31 -> 65,536 SU @ 64 RPM -> west spine at x=1, y=96, z=12..59) ---
place(10, 115, 30, 'create:gearbox', { axis: 'x' }, null, true);
kinGroup.set(keyOf(10, 115, 30), 'busB_64');
kinGroup.set(keyOf(10, 115, 31), 'busB_64');
// Flip busB_64 sign cleanly at takeoff (y=113,114 z=30) so all 4 fan rows (20/20 fans) push INTO the vat!
kinPlace(10, 114, 30, 'create:shaft', { axis: 'y', waterlogged: false }, 'busB_64');
kinPlace(10, 113, 30, 'create:gearbox', { axis: 'z' }, 'busB_64');
kinPlace(9, 113, 30, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'busB_64');
kinPlace(9, 112, 30, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'busB_64');
for (let x = 2; x <= 8; x++) kinPlace(x, 112, 30, 'create:shaft', { axis: 'x', waterlogged: false }, 'busB_64');
kinPlace(1, 112, 30, 'create:gearbox', { axis: 'z' }, 'busB_64');
for (let y = 97; y <= 111; y++) kinPlace(1, y, 30, 'create:shaft', { axis: 'y', waterlogged: false }, 'busB_64');
kinPlace(1, 96, 30, 'create:gearbox', { axis: 'x' }, 'busB_64');
for (let z = 12; z <= 59; z++) {
    if (z === 30) continue;
    kinPlace(1, 96, z, 'create:shaft', { axis: 'z', waterlogged: false }, 'busB_64');
}
// Step up 64 -> 128 (x=2, y=97, z=32) -> 256 (x=3, y=96, z=33) diagonally!
place(1, 96, 32, 'create:large_cogwheel', { axis: 'z', waterlogged: false }, null, true);
kinPlace(2, 97, 32, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'busB_128');
kinPlace(2, 97, 33, 'create:large_cogwheel', { axis: 'z', waterlogged: false }, 'busB_128');
kinPlace(3, 96, 33, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'busB_256');
for (let z = 12; z <= 56; z++) if (z !== 33) kinPlace(3, 96, z, 'create:shaft', { axis: 'z', waterlogged: false }, 'busB_256');

// Check whether (tx, ty, tz) is already kinetically powered from the bus source
// (e.g. via an adjacent meshing pump or cogwheel stack) so we never create a parallel loop!
function isPumpAlreadyPowered(tx, ty, tz, group) {
    const root = group.startsWith('starter') ? [10, 99, 26]
        : group.startsWith('busA') ? [14, 115, 31]
        : [10, 115, 31];
    const start = keyOf(...root);
    const goal = keyOf(tx, ty, tz);
    const seen = new Set([start]);
    const q = [start];
    while (q.length) {
        const u = q.shift();
        if (u === goal) return true;
        const [x, y, z] = parseKey(u);
        const b = get(x, y, z);
        if (!b) continue;
        for (const [d, [dx, dy, dz]] of Object.entries(DIRS)) {
            const nx = x + dx, ny = y + dy, nz = z + dz;
            const nk = keyOf(nx, ny, nz);
            if (seen.has(nk)) continue;
            const nb = get(nx, ny, nz);
            if (!nb) continue;
            let ok = blockConnectsToward(b, d) && blockConnectsToward(nb, OPP[d]);
            if (!ok) {
                const sA = b.id === 'create:cogwheel' || b.id === 'create:mechanical_pump';
                const sB = nb.id === 'create:cogwheel' || nb.id === 'create:mechanical_pump';
                if (sA && sB) {
                    const aA = b.id === 'create:mechanical_pump' ? DIR_AXIS[b.props.facing] : b.props.axis;
                    const aB = nb.id === 'create:mechanical_pump' ? DIR_AXIS[nb.props.facing] : nb.props.axis;
                    if (aA === aB && DIR_AXIS[d] !== aA) ok = true;
                }
            }
            if (ok) { seen.add(nk); q.push(nk); }
        }
        const lA = b.id === 'create:large_cogwheel';
        const sA2 = b.id === 'create:cogwheel' || b.id === 'create:mechanical_pump';
        if (lA || sA2) {
            const aA = b.id === 'create:mechanical_pump' ? DIR_AXIS[b.props.facing] : b.props.axis;
            for (const a of [-1, 1]) for (const c of [-1, 1]) {
                const dx = aA === 'x' ? 0 : a, dy = aA === 'y' ? 0 : (aA === 'x' ? a : c), dz = aA === 'z' ? 0 : c;
                const nk = keyOf(x + dx, y + dy, z + dz);
                if (seen.has(nk)) continue;
                const nb = get(x + dx, y + dy, z + dz);
                if (!nb) continue;
                const lB = nb.id === 'create:large_cogwheel';
                const sB2 = nb.id === 'create:cogwheel' || nb.id === 'create:mechanical_pump';
                if ((lA && sB2 && (nb.id === 'create:mechanical_pump' ? DIR_AXIS[nb.props.facing] : nb.props.axis) === aA)
                    || (sA2 && lB && nb.props.axis === aA)) {
                    seen.add(nk); q.push(nk);
                }
            }
        }
    }
    return false;
}

// Helper: route a pump to a target bus group by placing a cogwheel on the first free perpendicular side!
function wirePump(px, py, pz, facing, group, preferSide = null) {
    if (isPumpAlreadyPowered(px, py, pz, group)) {
        console.log(`  skip meshed ${group} (${px},${py},${pz})`);
        kinGroup.set(keyOf(px, py, pz), group);
        return;
    }
    const ax = DIR_AXIS[facing];
    kinGroup.set(keyOf(px, py, pz), group);
    const sides = PERP_DIRS[ax].slice();
    if (preferSide && sides.includes(preferSide)) {
        sides.splice(sides.indexOf(preferSide), 1);
        sides.unshift(preferSide);
    }
    let lastErr;
    for (const s of sides) {
        const [dx, dy, dz] = DIRS[s];
        const cx = px + dx, cy = py + dy, cz = pz + dz;
// Also allow wirePump to connect `steam_r_2` ONLY on a side that doesn't touch another cogwheel
        const cur = get(cx, cy, cz);
        const replaceable = cur && (cur.id === 'minecraft:stone_bricks' || cur.id === 'minecraft:polished_deepslate' || cur.id === 'create:framed_glass');
        if (cur && !replaceable) continue;
        // Skip placing a cogwheel if it would mesh into an unintended adjacent cogwheel/pump (orthogonal small-small or diagonal large-small)
        let cogConflict = false;
        for (const [sd, [dx2, dy2, dz2]] of Object.entries(DIRS)) {
            if (DIR_AXIS[sd] === ax) continue;
            const nx2 = cx + dx2, ny2 = cy + dy2, nz2 = cz + dz2;
            if (nx2 === px && ny2 === py && nz2 === pz) continue;
            const nb2 = get(nx2, ny2, nz2);
            if (nb2 && (nb2.id === 'create:cogwheel' || nb2.id === 'create:mechanical_pump')) {
                const nax2 = nb2.id === 'create:mechanical_pump' ? DIR_AXIS[nb2.props.facing] : nb2.props.axis;
                if (nax2 === ax) { cogConflict = true; break; }
            }
        }
        if (!cogConflict) {
            for (const a of [-1, 1]) for (const b2 of [-1, 1]) {
                const dx2 = ax === 'x' ? 0 : a;
                const dy2 = ax === 'y' ? 0 : (ax === 'x' ? a : b2);
                const dz2 = ax === 'z' ? 0 : b2;
                const nb2 = get(cx + dx2, cy + dy2, cz + dz2);
                if (nb2 && nb2.id === 'create:large_cogwheel' && nb2.props.axis === ax) {
                    cogConflict = true;
                    break;
                }
            }
        }
        if (cogConflict) continue;
        // Also skip placing a cogwheel if its axial shaft faces would collide with ANY existing kinetic block!
        if (!safeForGroup(cx, cy, cz, group, 'create:cogwheel', ax, new Set([keyOf(px, py, pz)]))) continue;
        // Try placing cogwheel at (cx, cy, cz) with axis=ax (cogwheel is in DOME_PASS!)
        place(cx, cy, cz, 'create:cogwheel', { axis: ax, waterlogged: false }, null, Boolean(cur));
        kinGroup.set(keyOf(cx, cy, cz), group);
        try {
            routeToGroup(cx, cy, cz, ax, group, tapGroupSpine, true);
            return;
        } catch (e) {
            lastErr = e;
            if (cur) place(cx, cy, cz, cur.id, cur.props, cur.nbt, true);
            else clear(cx, cy, cz);
            kinGroup.delete(keyOf(cx, cy, cz));
        }
    }
    throw new Error(`wirePump failed for (${px},${py},${pz}) [${facing}] -> ${group}: ${lastErr}`);
}

// --- 8e. Pre-place all grouped pump cogwheels BEFORE routing so no shaft crosses a cogwheel spot ---
// Cold row 0 (17,109,16) -> busA_256
pumpCog(18, 109, 16, 'z', 'busA_256');
kinGroup.set(keyOf(17, 109, 16), 'busA_256');

// Hot row 1/2 stacked at (11, 108..107, 16) -> 2 meshing cogwheels at x=12 (busA_256 = 128 mB/tick each!)
pumpCog(12, 108, 16, 'z', 'busA_256');
pumpCog(12, 107, 16, 'z', 'busA_256');
for (const y of [108, 107]) kinGroup.set(keyOf(11, y, 16), 'busA_256');

// Exhaust->Vat 13/14/15 grouped by meshing cogwheels at y=108, z=51
for (const x of [13, 14, 15]) {
    pumpCog(x, 108, 51, 'z', 'busB_256');
    kinGroup.set(keyOf(x, 109, 51), 'busB_256');
}

// 1. Starter pumps (128 RPM) + Ind #0 (32 RPM) + FluidValve Gearshift (128 RPM)
routeToGroup(13, 110, 15, 'x', 'starter_128', tapGroupSpine, true);
wirePump(14, 109, 15, 'down', 'starter_128', 'east');
wirePump(10, 110, 16, 'up', 'starter_128', 'west');
wirePump(12, 112, 23, 'south', 'starter_128', 'west');
wirePump(14, 118, 30, 'south', 'starter_128', 'west');
// Industrial #0 (9,122,46) facing north -> shaft (9,122,45) -> starter_32
kinGroup.set(keyOf(9, 122, 46), 'starter_32');
kinGroup.set(keyOf(9, 122, 45), 'starter_32');
routeToGroup(9, 122, 45, 'z', 'starter_32', tapGroupSpine, false);

// 2. Bus A: Gas Scrubber (64 RPM) + Ind exh/steam (32 RPM) + Mega (128 RPM) + Wellhead/Hot/Cold/Steam (256 RPM)
kinGroup.set(keyOf(14, 111, 12), 'busA_64');
routeToGroup(14, 111, 12, 'x', 'busA_64', tapGroupSpine, true);

wirePump(13, 121, 47, 'south', 'busA_32', 'west');
wirePump(15, 123, 47, 'down', 'busA_32', 'east');
wirePump(14, 126, 45, 'south', 'busA_32', 'west');

routeToGroup(18, 109, 16, 'z', 'busA_256', tapGroupSpine, true);
routeToGroup(12, 107, 16, 'z', 'busA_256', tapGroupSpine, true);
wirePump(13, 108, 22, 'up', 'busA_256');
wirePump(13, 108, 18, 'north', 'busA_256');
wirePump(14, 107, 19, 'north', 'busA_256');

// Mega Steam & Exhaust pumps (Bus A 128 RPM) — skip mega_s_0_2 (already on Starter!)
for (const p of pumps) {
    if (p.net.startsWith('mega_') && p.net !== 'mega_s_0_2') {
        wirePump(p.x, p.y, p.z, p.facing, 'busA_128');
    }
}

// Wellhead W/E + Remaining HX Steam pumps (Bus A 256 RPM)
for (const p of pumps) {
    if ((p.net === 'hot_salt' && p.y === 111) || (p.net.startsWith('steam_') && p.net !== 'steam_l_0')) {
        wirePump(p.x, p.y, p.z, p.facing, 'busA_256');
    }
}

// Connect ALL 4 fan chain-drive rows with deterministic sign -> assert fanWarnings === 0!
function fanDrive(x, y, z, axis, group, extraGearStep) {
    if (extraGearStep) {
        kinPlace(x, y, z, 'create:cogwheel', { axis, waterlogged: false }, group);
        kinPlace(x, y + 1, z, 'create:cogwheel', { axis, waterlogged: false }, group);
        routeToGroup(x, y + 1, z, axis, group, tapGroupSpine, false);
    } else {
        routeToGroup(x, y, z, axis, group, tapGroupSpine, false);
    }
}
// Flip North & South via a 2-gear pair from the opposite vertical side so sign inverts independently of route!
kinPlace(17, 111, 50, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'busB_64');
kinPlace(17, 112, 50, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'busB_64');
kinPlace(17, 113, 50, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'busB_64');
kinPlace(17, 114, 50, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'busB_64');
routeToGroup(17, 114, 50, 'z', 'busB_64', tapGroupSpine, false); // North fans (facing south -> +64)
kinPlace(17, 111, 60, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'busB_64');
kinPlace(17, 112, 60, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'busB_64');
kinPlace(17, 113, 60, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'busB_64');
kinPlace(17, 114, 60, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'busB_64');
routeToGroup(17, 114, 60, 'z', 'busB_64', tapGroupSpine, false); // South fans (facing north -> -64)
kinPlace(6, 111, 54, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'busB_64');
kinPlace(6, 112, 54, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'busB_64');
kinPlace(6, 113, 54, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'busB_64');
routeToGroup(6, 113, 54, 'x', 'busB_64', tapGroupSpine, false); // West fans (x=7, facing east -> +64)
kinPlace(21, 111, 54, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'busB_64');
kinPlace(21, 112, 54, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'busB_64');
kinPlace(21, 113, 54, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'busB_64');
routeToGroup(21, 113, 54, 'x', 'busB_64', tapGroupSpine, false); // East fans (x=20, facing west -> -64)

routeToGroup(13, 108, 51, 'z', 'busB_256', tapGroupSpine, false);
wirePump(12, 109, 49, 'west', 'busB_256', 'down');

// Water HX L/R pumps at (6/18, 108, 18/21/24) + Water Return + Cold Salt top pumps
for (const p of pumps) {
    if (p.net.startsWith('water_') || p.net.startsWith('wret_') || p.net === 'cold_east_top' || p.net === 'cold_west_top') {
        wirePump(p.x, p.y, p.z, p.facing, 'busB_256');
    }
}
// Route the 2 vertical Cold Salt drop shafts via a gearbox at y=105 (above/below the pipe at (4,108,13))!
place(4, 105, 13, 'create:gearbox', { axis: 'z' }, null, true);
kinGroup.set(keyOf(4, 105, 13), 'busB_256');
routeToGroup(4, 105, 13, 'x', 'busB_256', tapGroupSpine, false);
place(24, 105, 13, 'create:gearbox', { axis: 'z' }, null, true);
kinGroup.set(keyOf(24, 105, 13), 'busB_256');
routeToGroup(24, 105, 13, 'x', 'busB_256', tapGroupSpine, false);
for (const p of pumps) {
    if (/^cold_(west|east)_\d+$/.test(p.net)) kinGroup.set(keyOf(p.x, p.y, p.z), 'busB_256');
}

// =========================================================================
// 9. PIPE-RANGE, KINETIC, DOME & CAVITY AUDITS
// =========================================================================
flushPipes();

// Audit every single pipe & encased_fluid_pipe face for zero open ends / zero one-way mismatches / zero weird endpoints.
function auditPipes() {
    const validTargets = new Set([
        'create:fluid_tank', 'modernindustry:heat_exchanger', 'modernindustry:mega_turbine',
        'modernindustry:mega_turbine_casing', 'modernindustry:industrial_turbine',
        'modernindustry:reaction_vat', 'modernindustry:gas_scrubber',
        'modernindustry:wellhead_flange', 'modernindustry:blast_valve', 'modernindustry:spray_nozzle',
    ]);
    let issues = 0;
    for (const [k, b] of grid) {
        if (b.id !== 'create:encased_fluid_pipe' && b.id !== 'create:fluid_pipe') continue;
        const [x, y, z] = parseKey(k);
        for (const [d, [dx, dy, dz]] of Object.entries(DIRS)) {
            if (b.props[d] !== 'true') continue;
            const nb = get(x + dx, y + dy, z + dz);
            if (!nb) {
                console.log(`  PIPE OPEN END ${k} ${d} -> AIR`);
                issues++;
            } else if (nb.id === 'create:encased_fluid_pipe' || nb.id === 'create:fluid_pipe') {
                if (nb.props[OPP[d]] !== 'true') {
                    console.log(`  PIPE ONE-WAY ${k} ${d} -> ${x + dx},${y + dy},${z + dz} ${OPP[d]}=false`);
                    issues++;
                }
            } else if (nb.id === 'create:mechanical_pump') {
                if (nb.props.facing !== d && nb.props.facing !== OPP[d]) {
                    console.log(`  PIPE PUMP SIDE ${k} ${d} -> ${x + dx},${y + dy},${z + dz} facing=${nb.props.facing}`);
                    issues++;
                }
            } else if (nb.id === 'create:fluid_valve') {
                const pipeAx = nb.props.axis_along_first === 'true' ? 'y' : 'z'; // facing=north -> !first -> axes[1]=y
                if (DIR_AXIS[d] !== pipeAx) {
                    console.log(`  PIPE VALVE SIDE ${k} ${d} -> ${x + dx},${y + dy},${z + dz} pipeAx=${pipeAx}`);
                    issues++;
                }
            } else if (!validTargets.has(nb.id)) {
                console.log(`  PIPE WEIRD END ${k} ${d} -> ${nb.id}`);
                issues++;
            }
        }
    }
    console.log(`Pipe audit: issues=${issues}`);
    assert.equal(issues, 0, `${issues} pipe connection issue(s)!`);
}
auditPipes();

// Audit every pump's push and pull distance against Create's 16-block mechanicalPumpRange.
function auditPumpRange() {
    let over = 0;
    for (const p of pumps) {
        for (const side of [p.facing, OPP[p.facing]]) {
            const [dx, dy, dz] = DIRS[side];
            const q = [[p.x + dx, p.y + dy, p.z + dz, 1, OPP[side]]];
            const seen = new Set([keyOf(p.x, p.y, p.z), keyOf(p.x + dx, p.y + dy, p.z + dz)]);
            while (q.length) {
                const [x, y, z, d, inDir] = q.shift();
                const b = get(x, y, z);
                if (!b) continue;
                if (b.id === 'create:fluid_pipe' || b.id === 'create:encased_fluid_pipe') {
                    for (const [nd, [ndx, ndy, ndz]] of Object.entries(DIRS)) {
                        if (nd === inDir || b.props[nd] !== 'true') continue;
                        const nx = x + ndx, ny = y + ndy, nz = z + ndz, nk = keyOf(nx, ny, nz);
                        if (!seen.has(nk)) { seen.add(nk); q.push([nx, ny, nz, d + 1, OPP[nd]]); }
                    }
                } else if (b.id === 'create:fluid_valve') {
                    const pipeAx = b.props.axis_along_first === 'true' ? 'y' : 'z';
                    for (const [nd, [ndx, ndy, ndz]] of Object.entries(DIRS)) {
                        if (nd === inDir || DIR_AXIS[nd] !== pipeAx) continue;
                        const nx = x + ndx, ny = y + ndy, nz = z + ndz, nk = keyOf(nx, ny, nz);
                        if (!seen.has(nk)) { seen.add(nk); q.push([nx, ny, nz, d + 1, OPP[nd]]); }
                    }
                } else if (d > 16) {
                    console.log(`  PUMP OVER RANGE ${p.net} (${p.x},${p.y},${p.z}) ${side === p.facing ? 'push' : 'pull'} dist=${d} -> (${x},${y},${z}) ${b.id}`);
                    over++;
                }
            }
        }
    }
    console.log(`Pump range audit: over16=${over} (${pumps.length} pumps checked)`);
    assert.equal(over, 0, `${over} pump endpoint(s) exceed Create's 16-block range!`);
}
auditPumpRange();

// Verify every single pump was assigned to a kinetic group!
for (const p of pumps) {
    if (!kinGroup.has(keyOf(p.x, p.y, p.z))) {
        throw new Error(`Unpowered pump ${p.net} @ (${p.x},${p.y},${p.z})`);
    }
}

// Full Create kinetic propagator BFS (exact RotationPropagator.getAxisModifier!)
function auditKinetics() {
    const sources = [
        { pos: [10, 99, 26], speed: 32, bus: 'starter' },  // Fuel Engine (+4 cylinders = 2,048 SU)
        { pos: [14, 115, 31], speed: 64, bus: 'busA' },    // Mega #0 (65,536 SU)
        { pos: [10, 115, 31], speed: 64, bus: 'busB' },    // Mega #1 (65,536 SU)
    ];
    const speedMap = new Map();
    const busMap = new Map();

    const dirSign = d => (d === 'east' || d === 'up' || d === 'south') ? 1 : -1;
    function neighbors(x, y, z, b) {
        const out = [];
        for (const [d, [dx, dy, dz]] of Object.entries(DIRS)) {
            const nx = x + dx, ny = y + dy, nz = z + dz;
            const nb = get(nx, ny, nz);
            if (!nb) continue;
            // Axial connection
            if (blockConnectsToward(b, d) && blockConnectsToward(nb, OPP[d])) {
                let ratio = 1;
                if (b.id === 'create:gearbox') {
                    // Tracked during BFS using parent srcDir
                    out.push({ nx, ny, nz, d, kind: 'gearbox', ratio: 1 });
                    continue;
                }
                out.push({ nx, ny, nz, d, kind: 'axial', ratio });
                continue;
            }
            // Orthogonal lateral small cogwheel <-> small cogwheel / pump (Create ICogWheel.isSmallCog)
            const isSmallA = b.id === 'create:cogwheel' || b.id === 'create:mechanical_pump';
            const isSmallB = nb.id === 'create:cogwheel' || nb.id === 'create:mechanical_pump';
            if (isSmallA && isSmallB) {
                const axA = b.id === 'create:mechanical_pump' ? DIR_AXIS[b.props.facing] : b.props.axis;
                const axB = nb.id === 'create:mechanical_pump' ? DIR_AXIS[nb.props.facing] : nb.props.axis;
                if (axA === axB && DIR_AXIS[d] !== axA) {
                    out.push({ nx, ny, nz, d, kind: 'cog', ratio: -1 });
                }
            }
            // ChainDrive lateral connection
            if (b.id === 'create:encased_chain_drive' && nb.id === 'create:encased_chain_drive') {
                const cAxis = b => {
                    const ax = b.props.axis;
                    const first = b.props.axis_along_first === 'true';
                    if (ax === 'x') return first ? 'y' : 'z';
                    if (ax === 'y') return first ? 'x' : 'z';
                    return first ? 'x' : 'y';
                };
                if (cAxis(b) === cAxis(nb) && DIR_AXIS[d] === cAxis(b)) {
                    out.push({ nx, ny, nz, d, kind: 'chain', ratio: 1 });
                }
            }
        }
        // Diagonal large_cogwheel <-> small cogwheel / pump (Create RotationPropagator.isLargeToSmallCog!)
        const isLargeA = b.id === 'create:large_cogwheel';
        const isSmallA2 = b.id === 'create:cogwheel' || b.id === 'create:mechanical_pump';
        if (isLargeA || isSmallA2) {
            const axA = b.id === 'create:mechanical_pump' ? DIR_AXIS[b.props.facing] : b.props.axis;
            for (const a of [-1, 1]) for (const c of [-1, 1]) {
                const dx = axA === 'x' ? 0 : a;
                const dy = axA === 'y' ? 0 : (axA === 'x' ? a : c);
                const dz = axA === 'z' ? 0 : c;
                const nx = x + dx, ny = y + dy, nz = z + dz;
                const nb = get(nx, ny, nz);
                if (!nb) continue;
                const isLargeB = nb.id === 'create:large_cogwheel';
                const isSmallB2 = nb.id === 'create:cogwheel' || nb.id === 'create:mechanical_pump';
                if (isLargeA && isSmallB2) {
                    const axB = nb.id === 'create:mechanical_pump' ? DIR_AXIS[nb.props.facing] : nb.props.axis;
                    if (axB === axA) out.push({ nx, ny, nz, d: `diag_${dx}_${dy}_${dz}`, kind: 'cog', ratio: -2 });
                } else if (isSmallA2 && isLargeB && nb.props.axis === axA) {
                    out.push({ nx, ny, nz, d: `diag_${dx}_${dy}_${dz}`, kind: 'cog', ratio: -0.5 });
                }
            }
        }
        return out;
    }

    let loopSignWarnings = 0;
    for (const s of sources) {
        const sk = keyOf(...s.pos);
        speedMap.set(sk, s.speed);
        busMap.set(sk, s.bus);
        const q = [{ x: s.pos[0], y: s.pos[1], z: s.pos[2], srcDir: null }];
        let stress = 0;
        while (q.length) {
            const { x, y, z, srcDir } = q.shift();
            const k = keyOf(x, y, z);
            const b = get(x, y, z);
            const spd = speedMap.get(k);
            // Tally SU loads
            if (b.id === 'create:mechanical_pump') stress += 4 * Math.abs(spd);
            else if (b.id === 'create:encased_fan') stress += 2 * Math.abs(spd);
            else if (b.id === 'modernindustry:gas_scrubber') stress += 8 * Math.abs(spd);
            for (const e of neighbors(x, y, z, b)) {
                if (e.d === srcDir) continue;
                let ratio = e.ratio;
                if (e.kind === 'gearbox' && srcDir) {
                    if (DIR_AXIS[e.d] === DIR_AXIS[srcDir]) ratio = (e.d === srcDir) ? 1 : -1;
                    else ratio = (dirSign(e.d) === dirSign(srcDir)) ? -1 : 1;
                }
                const nextSpd = spd * ratio;
                const nk = keyOf(e.nx, e.ny, e.nz);
                if (speedMap.has(nk)) {
                    if (busMap.get(nk) !== s.bus) throw new Error(`Bus collision ${s.bus} vs ${busMap.get(nk)} at ${nk}`);
                    // Note: Create stores nominal `speed` per BE; back-edges onto a gearbox must match magnitude
                    // and agree after gearbox sign inversion.
                    const expectedAtParent = get(e.nx, e.ny, e.nz).id === 'create:gearbox' ? -speedMap.get(nk) : speedMap.get(nk);
                    if (Math.abs(Math.abs(speedMap.get(nk)) - Math.abs(nextSpd)) > 0.01) {
                        throw new Error(`Speed conflict at ${nk} (${get(e.nx, e.ny, e.nz).id}): ${speedMap.get(nk)} vs ${nextSpd} from (${x},${y},${z})`);
                    }
                    if (Math.abs(speedMap.get(nk) - nextSpd) > 0.01 && Math.abs(expectedAtParent - nextSpd) > 0.01) {
                        console.log(`  WARN possible loop sign at ${nk} (${get(e.nx, e.ny, e.nz).id}): ${speedMap.get(nk)} vs ${nextSpd} from (${x},${y},${z})`);
                        loopSignWarnings++;
                    }
                    continue;
                }
                speedMap.set(nk, nextSpd);
                busMap.set(nk, s.bus);
                const oppD = e.d.startsWith('diag_')
                    ? (() => { const [, dx, dy, dz] = e.d.split('_').map(Number); return `diag_${-dx}_${-dy}_${-dz}`; })()
                    : OPP[e.d];
                q.push({ x: e.nx, y: e.ny, z: e.nz, srcDir: oppD });
            }
        }
        const cap = s.bus === 'starter' ? 2048 : 65536;
        console.log(`Kinetic ${s.bus}: stress=${stress}/${cap} SU (${(100 * stress / cap).toFixed(1)}%)`);
        assert(stress <= cap, `${s.bus} overstressed: ${stress} > ${cap}`);
    }
    assert.equal(loopSignWarnings, 0, `${loopSignWarnings} kinetic loop sign conflict(s) detected!`);

    // Verify all 72 pumps, 20 fans, scrubber, gearshift, fluid_valve reached!
    for (const p of pumps) {
        const k = keyOf(p.x, p.y, p.z);
        assert(speedMap.has(k), `Pump ${p.net} @ ${k} unpowered!`);
        const spd = Math.abs(speedMap.get(k));
        let minRpm = 32;
        if (p.net === 'hot_salt' && p.y === 111) minRpm = 256;
        else if (p.net === 'hot_salt') minRpm = 128;
        else if (p.net.startsWith('hot_row_') || p.net.startsWith('cold_row_')) minRpm = 128;
        else if (p.net.startsWith('cold_')) minRpm = 256;
        else if (p.net.startsWith('water_') || p.net.startsWith('wret_') || p.net.startsWith('exh_vat_')) minRpm = 256;
        else if (p.net === 'steam_l_0') minRpm = 128;
        else if (p.net.startsWith('steam_')) minRpm = 256;
        else if (p.net.startsWith('mega_')) minRpm = 128;
        assert(spd >= minRpm, `Pump ${p.net} @ ${k} too slow: ${spd} < ${minRpm} RPM`);
    }
    assert(speedMap.has(keyOf(14, 111, 12)), 'Gas Scrubber unpowered');
    assert(speedMap.has(keyOf(14, 110, 15)), 'Fluid Valve unpowered');
    console.log(`  Key speeds: valve=${speedMap.get(keyOf(14, 110, 15))}, gs=${speedMap.get(keyOf(13, 110, 15))}, scrubber=${speedMap.get(keyOf(14, 111, 12))}, ind0=${speedMap.get(keyOf(9, 122, 46))}`);
    let fanWarnings = 0;
    for (const [k, b] of grid) {
        if (b.id !== 'create:encased_fan') continue;
        assert(speedMap.has(k), `Fan @ ${k} unpowered!`);
        const spd = speedMap.get(k);
        assert(Math.abs(spd) >= 64, `Fan @ ${k} too slow: ${spd}`);
        const pushing = (spd * dirSign(b.props.facing)) > 0;
        if (!pushing) {
            console.log(`  WARN Fan @ ${k} facing=${b.props.facing} speed=${spd} (PULLING instead of pushing!)`);
            fanWarnings++;
        }
    }
    console.log(`Kinetic audit OK: ${speedMap.size} connected blocks, ${pumps.length} pumps verified, fanWarnings=${fanWarnings}`);
    assert.equal(fanWarnings, 0, `${fanWarnings} condenser fans are pulling instead of pushing!`);
}
auditKinetics();

// =========================================================================
// 10. DOME FLOOD-FILL AUDIT (mirrors ContainmentDome.java exactly)
// =========================================================================
const DOME_SHELL = new Set([
    'modernindustry:cavity_liner', 'modernindustry:armored_viewport',
    'modernindustry:drop_breech', 'modernindustry:pacer_console',
    'modernindustry:pressure_relief_valve', 'minecraft:stone_bricks',
    'create:industrial_iron_block', 'create:framed_glass',
]);
const DOME_PASS = new Set([
    'create:fluid_pipe', 'create:encased_fluid_pipe', 'create:glass_fluid_pipe',
    'create:mechanical_pump', 'create:fluid_valve', 'create:shaft',
    'create:cogwheel', 'create:large_cogwheel', 'modernindustry:blast_valve',
    'modernindustry:pressure_relief_valve', 'modernindustry:gas_scrubber',
    'modernindustry:heat_exchanger', 'modernindustry:wellhead_flange',
    'modernindustry:borehole_casing',
]);

function auditDome() {
    const hatch = [CX, 112, CZ];
    const seen = new Set([keyOf(...hatch)]);
    const wall = new Set([keyOf(...hatch)]);
    const queue = [];
    for (const [dx, dy, dz] of Object.values(DIRS)) {
        const np = [hatch[0] + dx, hatch[1] + dy, hatch[2] + dz];
        seen.add(keyOf(...np));
        queue.push(np);
    }
    let air = 0;
    const hxs = new Set(), reliefs = new Set();
    let hasConsole = false, hasScrubber = false;
    while (queue.length) {
        const [x, y, z] = queue.shift();
        if (air > 2048) throw new Error(`DOME TOO LARGE / LEAK at ${x},${y},${z} (air=${air})`);
        const b = get(x, y, z);
        if (b && (DOME_SHELL.has(b.id) || DOME_PASS.has(b.id))) {
            wall.add(keyOf(x, y, z));
            if (b.id === 'modernindustry:pacer_console') hasConsole = true;
            if (b.id === 'modernindustry:gas_scrubber') hasScrubber = true;
            if (b.id === 'modernindustry:heat_exchanger') hxs.add(keyOf(x, y, z));
            if (b.id === 'modernindustry:pressure_relief_valve') reliefs.add(keyOf(x, y, z));
            continue;
        }
        air++;
        for (const [dx, dy, dz] of Object.values(DIRS)) {
            const np = [x + dx, y + dy, z + dz];
            const nk = keyOf(...np);
            if (!seen.has(nk)) { seen.add(nk); queue.push(np); }
        }
    }
    // Mirror ContainmentDome.java lines 118-127 (sandwiched exchangers between two penetrations)
    for (const wk of wall) {
        const [wx, wy, wz] = parseKey(wk);
        if (!DOME_PASS.has(get(wx, wy, wz)?.id)) continue;
        for (const [dx, dy, dz] of [[1, 0, 0], [0, 0, 1], [0, 1, 0]]) {
            if (!wall.has(keyOf(wx + 2 * dx, wy + 2 * dy, wz + 2 * dz))) continue;
            const mk = keyOf(wx + dx, wy + dy, wz + dz);
            if (!seen.has(mk) && get(wx + dx, wy + dy, wz + dz)?.id === 'modernindustry:heat_exchanger')
                hxs.add(mk);
        }
    }
    assert(hasConsole, 'dome missing console');
    assert(hasScrubber, 'dome missing scrubber');
    assert.equal(hxs.size, 27, `expected 27 HX in dome, got ${hxs.size}`);
    assert.equal(reliefs.size, 2, `expected 2 relief valves in dome, got ${reliefs.size}`);
    console.log(`Dome audit OK: airVolume=${air}/2048, exchangers=${hxs.size}, reliefs=${reliefs.size}`);
}
auditDome();

// Verify all 55 Mega Turbines have clear 3x3 interior air rings and complete 16-block casing frames.
function auditMegaRings() {
    let issues = 0;
    for (const [cy, zs] of [[115, MEGA_T1_Z], [123, MEGA_T2_Z]]) {
        for (const z of zs) for (const cx of MEGA_COLS) {
            for (let dx = -1; dx <= 1; dx++) for (let dy = -1; dy <= 1; dy++) {
                if (dx === 0 && dy === 0) continue;
                const b = get(cx + dx, cy + dy, z);
                if (b) { console.log(`  MEGA AIR RING BLOCKED (${cx},${cy},${z}) at (${cx + dx},${cy + dy},${z}): ${b.id}`); issues++; }
            }
            for (let dx = -2; dx <= 2; dx++) for (let dy = -2; dy <= 2; dy++) {
                if (Math.abs(dx) !== 2 && Math.abs(dy) !== 2) continue;
                const b = get(cx + dx, cy + dy, z);
                if (b?.id !== 'modernindustry:mega_turbine_casing') { console.log(`  MEGA CASING MISSING (${cx},${cy},${z}) at (${cx + dx},${cy + dy},${z})`); issues++; }
            }
        }
    }
    console.log(`Mega ring audit: issues=${issues} (55/55 checked)`);
    assert.equal(issues, 0, `${issues} Mega Turbine ring/casing issue(s)!`);
}
auditMegaRings();

// Check Cavity Rock Salt backing %
let eligible = 0, backed = 0;
for (let x = 7; x <= 21; x++) {
    for (let y = 1; y <= 15; y++) {
        for (let z = 7; z <= 21; z++) {
            const faces = (x === 7 || x === 21 ? 1 : 0) + (y === 1 || y === 15 ? 1 : 0) + (z === 7 || z === 21 ? 1 : 0);
            if (faces !== 1) continue;
            const b = get(x, y, z);
            if (b?.id === 'modernindustry:borehole_casing' || b?.id === 'modernindustry:sump_drain' || b?.id === 'modernindustry:spray_nozzle') continue;
            eligible++;
            const ox = x === 7 ? 6 : x === 21 ? 22 : x;
            const oy = y === 1 ? 0 : y === 15 ? 16 : y;
            const oz = z === 7 ? 6 : z === 21 ? 22 : z;
            if (get(ox, oy, oz)?.id === 'modernindustry:rock_salt') backed++;
        }
    }
}
console.log(`Cavity audit OK: backing=${backed}/${eligible} (${(100 * backed / eligible).toFixed(2)}%, need >= 60%)`);
assert(backed * 5 >= eligible * 3);

// Emit NBT
const palette = [];
const paletteIds = new Map();
const blocks = [];
for (const [k, b] of grid) {
    const [x, y, z] = parseKey(k);
    const pk = JSON.stringify({ id: b.id, props: b.props });
    if (!paletteIds.has(pk)) {
        paletteIds.set(pk, palette.length);
        const propEntries = Object.entries(b.props).map(([pn, pv]) => tag(pn, 8, str(pv)));
        palette.push(compound(
            tag('Name', 8, str(b.id)),
            tag('Properties', 10, compound(...propEntries)),
        ));
    }
    const nbtBuf = b.nbt ? tag('nbt', 10, compound(tag('id', 8, str(b.id)), b.nbt)) : Buffer.alloc(0);
    blocks.push(compound(vec('pos', [x, y, z]), tag('state', 3, num(paletteIds.get(pk))), nbtBuf));
}
const raw = tag('', 10, compound(
    tag('DataVersion', 3, num(3955)),
    vec('size', [W, H, D]),
    list('blocks', 10, blocks),
    list('palette', 10, palette),
    list('entities', 10, []),
));
const outPath = path.join('docs', 'schematics', 'pacer-max.nbt');
fs.writeFileSync(outPath, gzipSync(raw, { level: 9 }));
console.log(`Wrote ${outPath}: ${W}x${H}x${D}, ${blocks.length} blocks, ${palette.length} states, ${fs.statSync(outPath).size} B`);
