// Generate docs/schematics/pacer-showcase.nbt — a spacious, museum-grade, 100% self-powered
// CurseForge showcase campus featuring:
//   - Center North: 7x7x7 Rock Salt Cavity (87.7% backing, North/West Armored Viewport cutouts),
//     16-ring windowed Borehole, and massive 17x15x9 glass Containment Dome atrium with Iron Door airlock,
//     Wellhead Flange, Drop Breech, Console, Gas Scrubber + roof Vent Gas tank, Blast Valve,
//     Fluid Valve + Gearshift + paired Redstone Links, 2 Pressure Relief Valves, and 2 Heat Exchangers.
//   - West Wing: Stage 0 Cavity Dissolver diorama, 2x2 infinite Water pool, Brine Electrolyzer
//     (Salt + Water -> H2 + Cl2 + Caustic Solution), Water Electrolyzer (Water -> H2 + O2),
//     Fuel-Burner-heated Volatile Electrolyte Mixer, Reaction Vat #2 (Synthetic Fuel),
//     and Synthetic Fuel tank auto-feeding the Fuel Engine and all 3 Fuel Burners!
//   - East Wing: SEETHING Fuel-Burner 2x2x2 Create Steam Boiler + Steam Whistle + mounted Industrial Turbine,
//     plus a SEETHING Fuel-Burner Steam Mixer still (500 mB Water -> 500 mB Steam) + Aux Steam Tank.
//   - Center South: Unobstructed centerpiece Mega Steam Turbine (65,536 SU @ 64 RPM) + Speedometer/Stressometer,
//     West starter-backup Industrial Turbine, auto-fueled Fuel Engine (2 opposed cylinders), and
//     4x3 Reaction Vat #1 condenser pool with 4 Encased Fans over Packed Ice (FROST, 2,000 mB/s).
//   - All main/starter shafts tucked neatly under the y=22 campus deck (zero shafts poking past the rim!).
//
// Run: node tools/pacer-showcase.cjs

const fs = require('node:fs');
const path = require('node:path');
const { gzipSync } = require('node:zlib');
const assert = require('node:assert/strict');

// ---------- NBT writer ----------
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

function barrelNbt(itemId) {
    const slots = [];
    for (let s = 0; s < 27; s++) {
        slots.push(compound(
            tag('Slot', 1, num(s, 1)),
            tag('id', 8, str(itemId)),
            tag('count', 3, num(64)),
        ));
    }
    return list('Items', 10, slots);
}

function linkNbt(transmitter, secondItem) {
    return join(
        tag('Transmitter', 1, num(transmitter ? 1 : 0, 1)),
        itemStackTag('FrequencyFirst', 'modernindustry:rock_salt'),
        itemStackTag('FrequencyLast', secondItem),
    );
}

function smartPipe(x, y, z, axis, bucketId, net = '') {
    const props = axis === 'y'
        ? { face: 'wall', facing: 'north', waterlogged: false }
        : axis === 'x'
            ? { face: 'floor', facing: 'east', waterlogged: false }
            : { face: 'floor', facing: 'north', waterlogged: false };
    const nbt = itemStackTag('Filter', bucketId);
    place(x, y, z, 'create:smart_fluid_pipe', props, nbt);
    // Keep track in a dummy guard so nothing overwrites it
    void net;
}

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
const PERP_DIRS = { x: ['up', 'down', 'north', 'south'], y: ['east', 'west', 'north', 'south'], z: ['east', 'west', 'up', 'down'] };
const THIRD_AXIS = (a, b) => ['x', 'y', 'z'].find(c => c !== a && c !== b);
const POS_DIRS = { x: 'east', y: 'up', z: 'south' };
const dirSign = d => (d === 'east' || d === 'up' || d === 'south') ? 1 : -1;

// ---------- Canvas ----------
const W = 45; // x: 0..44 (deck 2..42)
const H = 38; // y: 0..37 (deck y=22)
const D = 50; // z: 0..49 (deck 2..47)
const CX = 21;
const CZ = 13;

const grid = new Map();
const keyOf = (x, y, z) => `${x},${y},${z}`;
const parseKey = k => k.split(',').map(Number);
const inBounds = (x, y, z) => x >= 0 && x < W && y >= 0 && y < H && z >= 0 && z < D;
const get = (x, y, z) => grid.get(keyOf(x, y, z)) || null;
const clear = (x, y, z) => grid.delete(keyOf(x, y, z));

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
const placeIfEmpty = (x, y, z, id, props = {}, nbt = null) => { if (!get(x, y, z)) place(x, y, z, id, props, nbt); };

// ---------- Pipe builder ----------
const pipeMeta = new Map();
const pumps = [];

function addPipeConn(x, y, z, dir, style = 'glass', net = '') {
    const k = keyOf(x, y, z);
    let m = pipeMeta.get(k);
    if (!m) {
        assert(!get(x, y, z), `pipe collision at ${k} with ${get(x, y, z)?.id}`);
        m = { style, dirs: new Set(), net };
        pipeMeta.set(k, m);
        place(x, y, z, style === 'encased' ? 'create:encased_fluid_pipe' : 'create:fluid_pipe', {});
    } else {
        if (style === 'encased') m.style = 'encased';
        if (net && m.net && m.net !== net) throw new Error(`fluid network collision at ${k}: ${m.net} vs ${net}`);
        if (net) m.net = net;
    }
    if (dir) m.dirs.add(dir);
}
const pipe = (x, y, z, dirs, style = 'glass', net = '') => { for (const d of dirs) addPipeConn(x, y, z, d, style, net); };

function pipeLine(pts, style = 'glass', net = '') {
    for (let i = 0; i < pts.length - 1; i++) {
        const [x1, y1, z1] = pts[i], [x2, y2, z2] = pts[i + 1];
        const dx = Math.sign(x2 - x1), dy = Math.sign(y2 - y1), dz = Math.sign(z2 - z1);
        assert((dx !== 0) + (dy !== 0) + (dz !== 0) === 1, `pipeLine segment not axis-aligned: ${pts[i]} -> ${pts[i + 1]}`);
        const dir = dx === 1 ? 'east' : dx === -1 ? 'west' : dy === 1 ? 'up' : dy === -1 ? 'down' : dz === 1 ? 'south' : 'north';
        let [x, y, z] = [x1, y1, z1];
        while (true) {
            if (!(x === x1 && y === y1 && z === z1)) addPipeConn(x, y, z, OPP[dir], style, net);
            if (!(x === x2 && y === y2 && z === z2)) addPipeConn(x, y, z, dir, style, net);
            if (x === x2 && y === y2 && z === z2) break;
            x += dx; y += dy; z += dz;
        }
    }
}

function flushPipes() {
    for (const [k, m] of pipeMeta) {
        const [x, y, z] = parseKey(k);
        const props = {};
        for (const d of Object.keys(DIRS)) props[d] = m.dirs.has(d);
        const openDirs = Array.from(m.dirs);
        const isStraight = openDirs.length === 2 && OPP[openDirs[0]] === openDirs[1];
        if (m.style === 'glass' && isStraight) {
            place(x, y, z, 'create:glass_fluid_pipe', { axis: DIR_AXIS[openDirs[0]], alt: false, waterlogged: false }, null, true);
        } else {
            place(x, y, z, 'create:encased_fluid_pipe', props, null, true);
        }
    }
}

function pump(x, y, z, facing, net = '') {
    if (pipeMeta.has(keyOf(x, y, z))) { pipeMeta.delete(keyOf(x, y, z)); clear(x, y, z); }
    else if (get(x, y, z)?.id === 'minecraft:polished_deepslate' || get(x, y, z)?.id === 'minecraft:stone_bricks') clear(x, y, z);
    place(x, y, z, 'create:mechanical_pump', { facing, waterlogged: false });
    pumps.push({ x, y, z, facing, net });
}

function clearAndPipeLine(pts, style, net) {
    for (let i = 0; i < pts.length - 1; i++) {
        const [x1, y1, z1] = pts[i], [x2, y2, z2] = pts[i + 1];
        const dx = Math.sign(x2 - x1), dy = Math.sign(y2 - y1), dz = Math.sign(z2 - z1);
        let [x, y, z] = [x1, y1, z1];
        while (true) {
            const c = get(x, y, z);
            if (c && (c.id === 'minecraft:polished_deepslate' || c.id === 'minecraft:stone_bricks' || c.id === 'create:industrial_iron_block' || c.id === 'create:framed_glass')) clear(x, y, z);
            if (x === x2 && y === y2 && z === z2) break;
            x += dx; y += dy; z += dz;
        }
    }
    pipeLine(pts, style, net);
}

function tankBox(x1, y1, z1, x2, y2, z2) {
    for (let x = x1; x <= x2; x++)
        for (let y = y1; y <= y2; y++)
            for (let z = z1; z <= z2; z++)
                place(x, y, z, 'create:fluid_tank', { shape: 'window', top: true, bottom: true });
}

// =========================================================================
// 0. SPACIOUS CAMPUS DECK (y=22, x=2..42, z=2..47) — polished deepslate + brass trim
// =========================================================================
for (let x = 2; x <= 42; x++) {
    for (let z = 2; z <= 47; z++) {
        const isRim = x === 2 || x === 42 || z === 2 || z === 47;
        const isBoulevard = x === 12 || x === 31 || z === 21 || z === 35;
        const id = isRim ? 'create:brass_casing' : isBoulevard ? 'create:copper_casing' : 'minecraft:polished_deepslate';
        place(x, 22, z, id);
    }
}
// Open cutaway shaft well under the Dome so you can look down from the front walkway to the 7x7x7 cavern!
for (let x = 16; x <= 26; x++) for (let z = 2; z <= 5; z++) clear(x, 22, z);

// =========================================================================
// 1. UNDERGROUND 7x7x7 ROCK SALT CAVITY & 16-RING WINDOWED BOREHOLE (CX=21, CZ=13)
// =========================================================================
for (let x = 17; x <= 25; x++) {
    for (let y = 0; y <= 8; y++) {
        for (let z = 9; z <= 17; z++) {
            const onOuter = x === 17 || x === 25 || y === 0 || y === 8 || z === 9 || z === 17;
            if (onOuter) {
                if (x === CX && z === CZ && y === 8) continue;
                const northCut = z === 9 && x >= 20 && x <= 22 && y >= 3 && y <= 5;
                const westCut = x === 17 && z >= 12 && z <= 14 && y >= 3 && y <= 5;
                if (northCut || westCut) continue;
                place(x, y, z, 'rock_salt');
                continue;
            }
            const onShell = x === 18 || x === 24 || y === 1 || y === 7 || z === 10 || z === 16;
            if (!onShell) continue;
            const win = (z === 10 || z === 16) && x >= 20 && x <= 22 && y >= 3 && y <= 5
                || (x === 18 || x === 24) && z >= 12 && z <= 14 && y >= 3 && y <= 5;
            place(x, y, z, win ? 'armored_viewport' : 'cavity_liner', { assembled: false });
        }
    }
}
place(CX, 1, CZ, 'sump_drain', {}, null, true);
place(18, 6, CZ, 'spray_nozzle', { facing: 'east' }, null, true);
place(24, 6, CZ, 'spray_nozzle', { facing: 'west' }, null, true);
for (let y = 7; y <= 22; y++) {
    const windowed = y >= 9 && y <= 21 && (y % 2 === 1);
    place(CX, y, CZ, 'borehole_casing', { assembled: false, windowed }, null, y >= 7);
}
for (const px of [17, 25]) for (const pz of [9, 17]) {
    for (let y = 9; y <= 21; y++) place(px, y, pz, 'create:industrial_iron_block');
}

// =========================================================================
// 2. SPACIOUS CONTAINMENT DOME ATRIUM (17x15x9, x=13..29, z=6..20, y=22..30)
// =========================================================================
const DOME_X1 = 13, DOME_X2 = 29, DOME_Z1 = 6, DOME_Z2 = 20, DOME_Y1 = 22, DOME_Y2 = 30;
// Clean stone_brick dome floor
for (let x = DOME_X1; x <= DOME_X2; x++) {
    for (let z = DOME_Z1; z <= DOME_Z2; z++) {
        if (x === CX && z === CZ) continue;
        place(x, DOME_Y1, z, (x === DOME_X1 || x === DOME_X2 || z === DOME_Z1 || z === DOME_Z2) ? 'minecraft:polished_deepslate' : 'minecraft:stone_bricks', {}, null, true);
    }
}
place(CX, 23, CZ, 'wellhead_flange', { assembled: false });
place(CX, 24, CZ, 'drop_breech');
place(CX, 23, CZ - 1, 'pacer_console', { facing: 'north' });
place(CX, 23, CZ - 2, 'gas_scrubber', { facing: 'south' });
place(CX, 23, CZ + 1, 'blast_valve');
place(CX, 22, CZ + 1, 'create:fluid_valve', { facing: 'north', axis_along_first: true, enabled: false, waterlogged: false }, null, true);
place(CX - 1, 22, CZ + 1, 'create:gearshift', { axis: 'x', powered: false }, null, true);
place(CX - 1, 22, CZ, 'create:redstone_link', { facing: 'north', receiver: true, powered: false }, linkNbt(false, 'minecraft:gold_ingot'), true);
placeIfEmpty(CX - 1, 21, CZ + 1, 'minecraft:stone_bricks');
placeIfEmpty(CX - 1, 21, CZ, 'minecraft:stone_bricks');
placeIfEmpty(CX - 2, 22, CZ, 'minecraft:stone_bricks');
placeIfEmpty(CX - 1, 22, CZ - 1, 'minecraft:stone_bricks');
placeIfEmpty(CX, 21, CZ, 'minecraft:stone_bricks');
place(CX, 23, CZ - 3, 'create:redstone_link', { facing: 'north', receiver: false, powered: false }, linkNbt(true, 'minecraft:gold_ingot'));

pipeLine([[CX, 24, CZ - 2], [CX, 31, CZ - 2]], 'glass', 'vent_gas');
addPipeConn(CX, 24, CZ - 2, 'down', 'glass', 'vent_gas');
addPipeConn(CX, 31, CZ - 2, 'up', 'glass', 'vent_gas');
tankBox(CX, 32, CZ - 2, CX, 33, CZ - 2);

place(DOME_X1, 25, CZ, 'pressure_relief_valve', { facing: 'west', venting: false });
place(DOME_X2, 25, CZ, 'pressure_relief_valve', { facing: 'east', venting: false });

// Walk-in Iron Door airlock on WEST dome wall (z=15)
place(DOME_X1, 23, 15, 'minecraft:iron_door', { facing: 'east', half: 'lower', hinge: 'left', open: false, powered: false });
place(DOME_X1, 24, 15, 'minecraft:iron_door', { facing: 'east', half: 'upper', hinge: 'left', open: false, powered: false });
place(DOME_X1 - 1, 24, 14, 'minecraft:stone_button', { face: 'wall', facing: 'west', powered: false });
place(DOME_X1 + 1, 24, 14, 'minecraft:stone_button', { face: 'wall', facing: 'east', powered: false });

// 2 spacious Primary Heat Exchangers inside the dome (9 blocks apart!)
place(16, 23, 17, 'heat_exchanger', { facing: 'south' });
place(26, 23, 17, 'heat_exchanger', { facing: 'south' });

// Under-floor salt buffers
tankBox(16, 19, 14, 17, 20, 15); // HotSaltTank (64,000 mB)
tankBox(25, 19, 14, 26, 20, 15); // ColdSaltTank (64,000 mB)

// Hot salt extraction: BlastValve.DOWN + Wellhead.WEST + Wellhead.EAST -> HotSaltTank
pump(21, 21, 14, 'down', 'hot_salt');
pipeLine([[21, 20, 14], [18, 20, 14]], 'glass', 'hot_salt');
addPipeConn(21, 20, 14, 'up', 'glass', 'hot_salt');
addPipeConn(18, 20, 14, 'west', 'glass', 'hot_salt');

pump(20, 23, 13, 'west', 'hot_salt_w');
clearAndPipeLine([[19, 23, 13], [17, 23, 13], [17, 21, 13], [17, 21, 14]], 'glass', 'hot_salt_w');
addPipeConn(19, 23, 13, 'east', 'glass', 'hot_salt_w');
addPipeConn(17, 21, 14, 'down', 'glass', 'hot_salt_w');

pump(22, 23, 13, 'east', 'hot_salt_e');
clearAndPipeLine([[23, 23, 13], [23, 19, 13], [23, 19, 12], [18, 19, 12], [18, 19, 14]], 'glass', 'hot_salt_e');
addPipeConn(23, 23, 13, 'west', 'glass', 'hot_salt_e');
addPipeConn(18, 19, 14, 'west', 'glass', 'hot_salt_e');

// Hot salt -> BOTH Heat Exchangers NORTH face (z=16, y=23)
pipe(17, 20, 16, ['north', 'up'], 'glass', 'hot_hx');
pump(17, 21, 16, 'up', 'hot_hx');
clearAndPipeLine([[17, 22, 16], [17, 23, 16], [16, 23, 16]], 'glass', 'hot_hx');
addPipeConn(17, 22, 16, 'down', 'glass', 'hot_hx');
addPipeConn(16, 23, 16, 'south', 'glass', 'hot_hx'); // HX West
pipeLine([[17, 23, 16], [26, 23, 16]], 'glass', 'hot_hx');
addPipeConn(17, 23, 16, 'east', 'glass', 'hot_hx');
addPipeConn(26, 23, 16, 'south', 'glass', 'hot_hx'); // HX East

// Cold salt return: BOTH HX bottom -> ColdSaltTank (25..26, 19..20, 14..15)
clearAndPipeLine([[16, 22, 17], [16, 21, 17], [26, 21, 17], [26, 22, 17]], 'glass', 'cold_hx');
addPipeConn(16, 22, 17, 'up', 'glass', 'cold_hx');
addPipeConn(26, 22, 17, 'up', 'glass', 'cold_hx');
addPipeConn(26, 21, 17, 'north', 'glass', 'cold_hx');
pump(26, 21, 16, 'north', 'cold_hx');
pipe(26, 21, 15, ['south', 'down'], 'glass', 'cold_hx');

// Cold salt drop to BOTH Spray Nozzles (24,6,13 west & 18,6,13 east), all legs <= 13 blocks!
clear(25, 6, 13); clear(17, 6, 13);
pump(27, 20, 14, 'east', 'cold_drop_a');
pipeLine([[28, 20, 14], [28, 20, 13], [28, 11, 13]], 'glass', 'cold_drop_a');
addPipeConn(28, 20, 14, 'west', 'glass', 'cold_drop_a');
addPipeConn(28, 11, 13, 'down', 'glass', 'cold_drop_a');
tankBox(28, 10, 13, 28, 10, 13);
pump(28, 9, 13, 'down', 'cold_drop_b');
pipeLine([[28, 8, 13], [28, 6, 13], [25, 6, 13]], 'glass', 'cold_drop_b');
addPipeConn(28, 8, 13, 'up', 'glass', 'cold_drop_b');
addPipeConn(25, 6, 13, 'west', 'glass', 'cold_drop_b');
pipeLine([[28, 6, 14], [28, 6, 18], [22, 6, 18]], 'glass', 'cold_drop_b');
addPipeConn(28, 6, 13, 'south', 'glass', 'cold_drop_b');
addPipeConn(28, 6, 14, 'north', 'glass', 'cold_drop_b');
addPipeConn(22, 6, 18, 'west', 'glass', 'cold_drop_b');
tankBox(21, 6, 18, 21, 6, 18);
pump(20, 6, 18, 'west', 'cold_drop_c');
pipeLine([[19, 6, 18], [16, 6, 18], [16, 6, 13], [17, 6, 13]], 'glass', 'cold_drop_c');
addPipeConn(19, 6, 18, 'east', 'glass', 'cold_drop_c');
addPipeConn(17, 6, 13, 'east', 'glass', 'cold_drop_c');

// Dome walls & skylight roof
for (let x = DOME_X1; x <= DOME_X2; x++) {
    for (let z = DOME_Z1; z <= DOME_Z2; z++) {
        const isEdge = x === DOME_X1 || x === DOME_X2 || z === DOME_Z1 || z === DOME_Z2;
        placeIfEmpty(x, DOME_Y2, z, isEdge ? 'create:brass_casing' : 'create:framed_glass');
        if (isEdge) {
            for (let y = DOME_Y1 + 1; y < DOME_Y2; y++) {
                const isCorner = (x === DOME_X1 || x === DOME_X2) && (z === DOME_Z1 || z === DOME_Z2);
                placeIfEmpty(x, y, z, (isCorner || y === DOME_Y1 + 1) ? 'create:industrial_iron_block' : 'create:framed_glass');
            }
        }
    }
}

// =========================================================================
// 3. CENTRAL BUFFER TANKS & WATER SUPPLY (infinite 2x2 pool!)
// =========================================================================
// Central WaterTank (2x2x3 = 96,000 mB) between Chemistry Wing & Dome West wall!
tankBox(9, 23, 17, 10, 25, 18); // y=23..25 sits right on deck y=22!
// SteamTank (2x2x4 = 128,000 mB) between Dome & Mega Turbine
tankBox(20, 23, 23, 21, 26, 24);
// ExhaustTank (2x2x3 = 96,000 mB) between Mega Turbine & Reaction Vat #1
for (let x = 20; x <= 21; x++) for (let z = 32; z <= 33; z++) clear(x, 22, z);
tankBox(20, 20, 32, 21, 22, 33);

// Infinite 2x2 Water pool recessed flush in the West Wing deck (x=4..5, z=14..15, y=21)
for (let x = 3; x <= 6; x++) for (let z = 13; z <= 16; z++) {
    place(x, 20, z, 'minecraft:stone_bricks');
    if (x === 3 || x === 6 || z === 13 || z === 16) place(x, 21, z, 'minecraft:stone_bricks');
    else { clear(x, 22, z); place(x, 21, z, 'minecraft:water', { level: 0 }); }
}
// Infinite Water Pump -> Central WaterTank (9,23,17)
pipe(5, 22, 14, ['down', 'up'], 'glass', 'inf_water_main');
pump(5, 23, 14, 'up', 'inf_water_main');
pipeLine([[5, 24, 14], [9, 24, 14], [9, 24, 16]], 'glass', 'inf_water_main');
addPipeConn(5, 24, 14, 'down', 'glass', 'inf_water_main');
addPipeConn(9, 24, 16, 'south', 'glass', 'inf_water_main');

// Water -> BOTH PACER Heat Exchangers (16,23,17 west & 26,23,17 west)
pump(11, 23, 17, 'east', 'water_hx_w');
clearAndPipeLine([[12, 23, 17], [15, 23, 17]], 'glass', 'water_hx_w');
addPipeConn(12, 23, 17, 'west', 'glass', 'water_hx_w');
addPipeConn(15, 23, 17, 'east', 'glass', 'water_hx_w');

clear(10, 22, 18); pipe(10, 22, 18, ['up', 'down'], 'glass', 'water_hx_e');
pipe(10, 21, 18, ['up', 'east'], 'glass', 'water_hx_e');
pump(11, 21, 18, 'east', 'water_hx_e');
pipeLine([[12, 21, 18], [16, 21, 18]], 'glass', 'water_hx_e');
addPipeConn(12, 21, 18, 'west', 'glass', 'water_hx_e');
addPipeConn(16, 21, 18, 'east', 'glass', 'water_hx_e');
// Relay tank at (17,21,18) keeps pull & push <= 11 blocks!
tankBox(17, 21, 18, 17, 21, 18);
pump(18, 21, 18, 'east', 'water_hx_eb');
clearAndPipeLine([[19, 21, 18], [25, 21, 18], [25, 23, 18], [25, 23, 17]], 'glass', 'water_hx_eb');
addPipeConn(19, 21, 18, 'west', 'glass', 'water_hx_eb');
addPipeConn(25, 23, 17, 'east', 'glass', 'water_hx_eb');

// Steam -> Central SteamTank (20..21, 23..26, 23..24) from BOTH Heat Exchangers
pump(16, 24, 17, 'up', 'steam_hx_w');
clearAndPipeLine([[16, 25, 17], [20, 25, 17], [20, 25, 22]], 'glass', 'steam_hx_w');
addPipeConn(16, 25, 17, 'down', 'glass', 'steam_hx_w');
addPipeConn(20, 25, 22, 'south', 'glass', 'steam_hx_w');

pump(26, 24, 17, 'up', 'steam_hx_e');
clearAndPipeLine([[26, 25, 17], [21, 25, 17], [21, 25, 22]], 'glass', 'steam_hx_e');
addPipeConn(26, 25, 17, 'down', 'glass', 'steam_hx_e');
addPipeConn(21, 25, 22, 'south', 'glass', 'steam_hx_e');

// =========================================================================
// 4. WEST WING: STAGE 0 DIORAMA + ELECTROLYZERS + SYNTHETIC FUEL AUTOMATION
// =========================================================================
// 4a. Stage 0 Solution Mining Diorama (x=4..8, z=6..9)
for (let x = 5; x <= 7; x++) for (let z = 7; z <= 8; z++) place(x, 23, z, 'rock_salt');
place(6, 24, 7, 'borehole_casing', { assembled: false, windowed: true });
place(6, 25, 7, 'borehole_casing', { assembled: false, windowed: true });
place(6, 26, 7, 'cavity_dissolver', { axis: 'x' });
tankBox(4, 23, 7, 4, 24, 7);
pipeLine([[4, 25, 7], [4, 26, 7], [5, 26, 7]], 'glass', 'diorama_water');
addPipeConn(4, 25, 7, 'down', 'glass', 'diorama_water');
addPipeConn(5, 26, 7, 'east', 'glass', 'diorama_water');

// 4b. Brine Electrolyzer (Salt + Water -> H2 + Cl2 + Caustic Solution) @ (6,25,21)
//     facing=east -> axis=z; Tank 0 (H2) = BACK(west)/LEFT(north), Tank 1 (Cl2) = FRONT(east)/RIGHT(south)
place(6, 23, 21, 'create:basin', { facing: 'down' });
place(6, 25, 21, 'electrolyzer', { facing: 'east', axis: 'z' });
// Stocked Salt Barrel + Hopper feeding Basin (6,23,21) from east side
place(7, 23, 21, 'minecraft:hopper', { facing: 'west', enabled: true });
place(7, 24, 21, 'minecraft:barrel', { facing: 'up', open: false }, barrelNbt('modernindustry:salt'));
// Infinite Water pump from pool (4,21,15) -> Brine Basin (6,23,21) & Water Basin (6,23,26) north sides
pipe(4, 22, 15, ['down', 'up'], 'glass', 'inf_water_chem');
pump(4, 23, 15, 'up', 'inf_water_chem');
pipeLine([[4, 24, 15], [4, 24, 19], [6, 24, 19], [6, 24, 20], [6, 23, 20]], 'glass', 'inf_water_chem');
addPipeConn(4, 24, 15, 'down', 'glass', 'inf_water_chem');
addPipeConn(6, 23, 20, 'south', 'glass', 'inf_water_chem'); // into Brine Basin north!
pipeLine([[5, 24, 20], [5, 24, 25], [5, 23, 25], [6, 23, 25]], 'glass', 'inf_water_chem');
addPipeConn(5, 24, 19, 'south', 'glass', 'inf_water_chem');
addPipeConn(5, 24, 20, 'north', 'glass', 'inf_water_chem');
addPipeConn(6, 23, 25, 'south', 'glass', 'inf_water_chem'); // into Water Basin north! (dist=14 <= 16)

// Hydrogen Tank (west side, x=4, z=21..26) & Chlorine Tank (9,23..25,21) & Oxygen Tank (9,23..25,26)
tankBox(4, 23, 21, 4, 25, 21); // H2 Tank #1 (brine)
tankBox(9, 23, 21, 9, 25, 21); // Cl2 Tank
pump(5, 25, 21, 'west', 'h2_brine'); // pulls H2 from Brine Electrolyzer WEST face into H2 Tank!
// Cl2 out of Brine Electrolyzer EAST face (7,25,21) -> Cl2 Tank (9,25,21)
pump(7, 25, 21, 'east', 'cl2_brine');
pipe(8, 25, 21, ['west', 'east'], 'glass', 'cl2_brine');

// 4c. Water Electrolyzer (Water -> H2 + O2, zero items needed forever!) @ (6,25,26)
place(6, 23, 26, 'create:basin', { facing: 'down' });
place(6, 25, 26, 'electrolyzer', { facing: 'east', axis: 'z' });
tankBox(4, 23, 26, 4, 25, 26); // H2 Tank #2 (water)
tankBox(9, 23, 26, 9, 25, 26); // O2 Tank
pump(5, 25, 26, 'west', 'h2_water'); // pulls H2 -> H2 Tank #2!
pump(7, 25, 26, 'east', 'o2_water'); // pulls O2 -> O2 Tank!
pipe(8, 25, 26, ['west', 'east'], 'glass', 'o2_water');

// Connect H2 Tank #1 (4,25,21) -> H2 Tank #2 (4,25,26)
pump(4, 25, 22, 'south', 'h2_link');
pipeLine([[4, 25, 23], [4, 25, 25]], 'glass', 'h2_link');
addPipeConn(4, 25, 23, 'north', 'glass', 'h2_link');
addPipeConn(4, 25, 25, 'south', 'glass', 'h2_link');

// 4d. Volatile Electrolyte Heated Mixer: Fuel Burner (6,22,32) + Basin (6,23,32) + Mechanical Mixer (6,25,32)
place(6, 22, 32, 'fuel_burner', { blaze: 'none' }, null, true);
place(6, 23, 32, 'create:basin', { facing: 'down' });
place(6, 25, 32, 'create:mechanical_mixer', {});
// Stocked Coal Barrel + Hopper feeding Mixer Basin (6,23,32) from east side
place(7, 23, 32, 'minecraft:hopper', { facing: 'west', enabled: true });
place(7, 24, 32, 'minecraft:barrel', { facing: 'up', open: false }, barrelNbt('minecraft:coal'));

// Caustic Solution: Brine Basin (6,23,21) SOUTH -> Smart Fluid Pipe (caustic_solution) -> pump -> Mixer Basin (6,23,32) north
smartPipe(6, 23, 22, 'z', 'modernindustry:caustic_solution_bucket', 'caustic_line');
pump(6, 23, 23, 'south', 'caustic_line');
pipe(6, 23, 24, ['north', 'west'], 'glass', 'caustic_line');
pipe(5, 23, 24, ['east', 'down'], 'glass', 'caustic_line');
clearAndPipeLine([[5, 22, 24], [5, 22, 31], [5, 23, 31], [6, 23, 31]], 'glass', 'caustic_line');
addPipeConn(5, 22, 24, 'up', 'glass', 'caustic_line');
addPipeConn(6, 23, 31, 'south', 'glass', 'caustic_line'); // into Mixer Basin north!

// Hydrogen: H2 Tank #2 (4,23,26) -> straight south into Mixer Basin (6,23,32) WEST face!
pump(4, 23, 27, 'south', 'h2_mix');
pipeLine([[4, 23, 28], [4, 23, 32], [5, 23, 32]], 'glass', 'h2_mix');
addPipeConn(4, 23, 28, 'north', 'glass', 'h2_mix');
addPipeConn(5, 23, 32, 'east', 'glass', 'h2_mix'); // into Mixer Basin west!

// 4e. Reaction Vat #2 (Synthetic Fuel Condenser): 3x2 at (5..7, 23, 37..38) + 1 Fan over Packed Ice (FROST)
for (let x = 5; x <= 7; x++) for (let z = 37; z <= 38; z++) {
    place(x, 23, z, 'reaction_vat', { north: z === 37, south: z === 38, west: x === 5, east: x === 7 });
}
place(3, 23, 37, 'create:encased_fan', { facing: 'east' });
place(4, 22, 37, 'minecraft:packed_ice', {}, null, true);

// Volatile Electrolyte: Mixer Basin (6,23,32) SOUTH -> Smart Fluid Pipe (volatile_electrolyte) -> pump -> Vat #2 (6,23,37) NORTH!
smartPipe(6, 23, 33, 'z', 'modernindustry:volatile_electrolyte_bucket', 'vol_to_vat');
pump(6, 23, 34, 'south', 'vol_to_vat');
pipeLine([[6, 23, 35], [6, 23, 36]], 'glass', 'vol_to_vat');
addPipeConn(6, 23, 35, 'north', 'glass', 'vol_to_vat');
addPipeConn(6, 23, 36, 'south', 'glass', 'vol_to_vat');

// Synthetic Fuel Buffer Tank (9..10, 23..25, 37..38) = 96,000 mB!
tankBox(9, 23, 37, 10, 25, 38);
// Smart Fluid Pipe riser (synthetic_fuel) out of Vat #2 (7,23,37) UP -> pump -> SynFuelTank (9,25,37)!
smartPipe(7, 24, 37, 'y', 'modernindustry:synthetic_fuel_bucket', 'synfuel_out');
pipe(7, 25, 37, ['down', 'east'], 'glass', 'synfuel_out');
pump(8, 25, 37, 'east', 'synfuel_out');

// SynFuel distribution -> Volatile Mixer Fuel Burner (6,22,32) bottom + Fuel Engine (12,23,31) south
clear(9, 22, 37);
pipe(9, 22, 37, ['up', 'down'], 'glass', 'syn_dist');
pipeLine([[9, 21, 37], [9, 21, 32], [6, 21, 32]], 'glass', 'syn_dist');
addPipeConn(9, 21, 37, 'up', 'glass', 'syn_dist');
addPipeConn(6, 21, 32, 'up', 'glass', 'syn_dist'); // into Volatile Mixer Fuel Burner bottom!
pump(7, 21, 32, 'west', 'syn_dist');

pump(10, 23, 36, 'north', 'syn_eng');
pipeLine([[10, 23, 35], [12, 23, 35], [12, 23, 32]], 'glass', 'syn_eng');
addPipeConn(10, 23, 35, 'south', 'glass', 'syn_eng');
addPipeConn(12, 23, 32, 'north', 'glass', 'syn_eng'); // into Fuel Engine (12,23,31) back!

// Oxygen boost -> Volatile Mixer Fuel Burner (6,22,32) west face (SEETHING!)
clear(9, 22, 26); pipe(9, 22, 26, ['up', 'down'], 'glass', 'o2_mix');
pipe(9, 21, 26, ['up', 'south'], 'glass', 'o2_mix');
clearAndPipeLine([[9, 21, 27], [9, 21, 29], [5, 21, 29], [5, 21, 32], [5, 22, 32]], 'glass', 'o2_mix');
addPipeConn(9, 21, 27, 'north', 'glass', 'o2_mix');
addPipeConn(5, 22, 32, 'east', 'glass', 'o2_mix'); // into Fuel Burner west!
pump(5, 21, 31, 'south', 'o2_mix');

// Oxygen boost -> East Wing Fuel Burners (Steam Mixer 36,22,28 & Boiler 36,22,20) for SEETHING flames everywhere!
pump(10, 23, 26, 'east', 'o2_east_a');
clearAndPipeLine([[11, 23, 26], [11, 20, 26], [20, 20, 26]], 'glass', 'o2_east_a');
addPipeConn(11, 23, 26, 'west', 'glass', 'o2_east_a');
addPipeConn(20, 20, 26, 'east', 'glass', 'o2_east_a');
tankBox(21, 20, 26, 21, 20, 26);
pump(22, 20, 26, 'east', 'o2_east_b');
pipeLine([[23, 20, 26], [33, 20, 26]], 'glass', 'o2_east_b');
addPipeConn(23, 20, 26, 'west', 'glass', 'o2_east_b');
addPipeConn(33, 20, 26, 'east', 'glass', 'o2_east_b');
tankBox(34, 20, 26, 34, 20, 26);
pump(34, 20, 25, 'north', 'o2_east_blr');
clearAndPipeLine([[34, 20, 24], [34, 20, 20], [34, 22, 20], [35, 22, 20]], 'glass', 'o2_east_blr');
addPipeConn(34, 20, 24, 'south', 'glass', 'o2_east_blr');
addPipeConn(35, 22, 20, 'east', 'glass', 'o2_east_blr'); // Boiler Fuel Burner west!
pipe(34, 21, 26, ['down', 'south'], 'glass', 'o2_east_stm');
clearAndPipeLine([[34, 21, 28], [34, 22, 28], [35, 22, 28]], 'glass', 'o2_east_stm');
pump(34, 21, 27, 'south', 'o2_east_stm');
addPipeConn(34, 21, 28, 'north', 'glass', 'o2_east_stm');
addPipeConn(35, 22, 28, 'east', 'glass', 'o2_east_stm'); // Steam Mixer Fuel Burner west!

// =========================================================================
// 5. EAST WING: SEETHING FUEL-BURNER 2x2x2 STEAM BOILER + STEAM MIXER STILL
// =========================================================================
// 5a. 2x2x2 Create Steam Boiler (35..36, 23..24, 19..20) + Fuel Burner (36,22,20) + Whistle + Industrial Turbine #1!
place(36, 22, 20, 'fuel_burner', { blaze: 'none' }, null, true);
tankBox(35, 23, 19, 36, 24, 20);
place(35, 25, 19, 'create:steam_whistle', { facing: 'north', wall: false, size: 'medium', powered: false });
// Mounted Industrial Turbine #1 on Boiler south face (36,23,21 facing south) + display gauges!
place(36, 23, 21, 'industrial_turbine', { facing: 'south' });
place(36, 23, 22, 'create:shaft', { axis: 'z', waterlogged: false });
place(36, 23, 23, 'create:speedometer', { axis: 'z' });
place(36, 23, 24, 'create:stressometer', { axis: 'z' });

// 5b. Steam Mixer Still (500 mB Water heated -> 500 mB Steam) @ (36,25,28)
place(36, 22, 28, 'fuel_burner', { blaze: 'none' }, null, true);
place(36, 23, 28, 'create:basin', { facing: 'down' });
place(36, 25, 28, 'create:mechanical_mixer', {});
// Aux Steam Tank (36, 23..25, 32) fed through Smart Fluid Pipe (steam)
tankBox(36, 23, 32, 36, 25, 32);
smartPipe(36, 23, 29, 'z', 'modernindustry:steam_bucket', 'aux_steam');
pump(36, 23, 30, 'south', 'aux_steam');
pipe(36, 23, 31, ['north', 'south'], 'glass', 'aux_steam');

// Feed Water to East Wing Boiler (35,23,19) & Steam Mixer Basin (36,23,28) from Central WaterTank (10,23,18)!
// Wait: distance x=10->35 = 25 -> put 1 neat relay tank at (32,21,18) & (34,21,28)!
// Actually use a dedicated infinite 2x2 Water Pool right beside the East Wing (39..40, 21, 20..21) — ZERO long cross-campus pipes!
for (let x = 38; x <= 41; x++) for (let z = 19; z <= 22; z++) {
    place(x, 20, z, 'minecraft:stone_bricks');
    if (x === 38 || x === 41 || z === 19 || z === 22) place(x, 21, z, 'minecraft:stone_bricks');
    else { clear(x, 22, z); place(x, 21, z, 'minecraft:water', { level: 0 }); }
}
pipe(39, 22, 20, ['down', 'up'], 'glass', 'inf_water_e');
pump(39, 23, 20, 'up', 'inf_water_e');
pipeLine([[39, 24, 20], [37, 24, 20]], 'glass', 'inf_water_e');
addPipeConn(39, 24, 20, 'down', 'glass', 'inf_water_e');
addPipeConn(37, 24, 20, 'west', 'glass', 'inf_water_e'); // straight into Boiler (36,24,20)!

pipe(39, 22, 21, ['down', 'up'], 'glass', 'inf_water_e2');
pump(39, 23, 21, 'up', 'inf_water_e2');
pipeLine([[39, 24, 21], [39, 24, 28], [37, 24, 28], [37, 23, 28]], 'glass', 'inf_water_e2');
addPipeConn(39, 24, 21, 'down', 'glass', 'inf_water_e2');
addPipeConn(37, 23, 28, 'west', 'glass', 'inf_water_e2'); // into Steam Mixer Basin (36,23,28)!

// Feed Synthetic Fuel from SynFuelTank (10,23,38) across under-deck y=19 -> East Relay Tank (34,19,28) -> BOTH East Fuel Burners!
clear(10, 22, 38); pipe(10, 22, 38, ['up', 'down'], 'glass', 'syn_east_a');
pipe(10, 21, 38, ['up', 'down'], 'glass', 'syn_east_a');
pipe(10, 20, 38, ['up', 'down'], 'glass', 'syn_east_a');
pipe(10, 19, 38, ['up', 'east'], 'glass', 'syn_east_a');
pipeLine([[11, 19, 38], [21, 19, 38]], 'glass', 'syn_east_a');
addPipeConn(11, 19, 38, 'west', 'glass', 'syn_east_a');
addPipeConn(21, 19, 38, 'east', 'glass', 'syn_east_a');
tankBox(22, 19, 38, 22, 19, 38);
pump(12, 19, 38, 'east', 'syn_east_a');
pipeLine([[23, 19, 38], [34, 19, 38]], 'glass', 'syn_east_b');
addPipeConn(23, 19, 38, 'west', 'glass', 'syn_east_b');
addPipeConn(34, 19, 38, 'east', 'glass', 'syn_east_b');
pump(24, 19, 38, 'east', 'syn_east_b');
tankBox(35, 19, 38, 35, 19, 38);
pipeLine([[35, 20, 38], [35, 20, 28], [36, 20, 28], [36, 21, 28]], 'glass', 'syn_east_c');
addPipeConn(35, 20, 38, 'down', 'glass', 'syn_east_c');
addPipeConn(36, 21, 28, 'up', 'glass', 'syn_east_c'); // Steam Mixer Fuel Burner bottom!
pump(35, 20, 37, 'north', 'syn_east_c');
// Continue SynFuel north from (36,21,28) -> (36,21,20) Boiler Fuel Burner bottom!
tankBox(36, 20, 27, 36, 20, 27); // small tap tank off (36,20,28) north face!
addPipeConn(36, 20, 28, 'north', 'glass', 'syn_east_c');
pipeLine([[36, 20, 26], [36, 20, 20], [36, 21, 20]], 'glass', 'syn_east_d');
addPipeConn(36, 20, 26, 'south', 'glass', 'syn_east_d');
addPipeConn(36, 21, 20, 'up', 'glass', 'syn_east_d'); // Boiler Fuel Burner bottom!
pump(36, 20, 25, 'north', 'syn_east_d');

// =========================================================================
// 6. CENTER SOUTH: HERO MEGA TURBINE + IND #0 + FUEL ENGINE + REACTION VAT #1
// =========================================================================
// Centerpiece Mega Steam Turbine @ (21,26,29) facing north (5x5x1 frame x=19..23, y=24..28)
for (let dx = -2; dx <= 2; dx++) for (let dy = -2; dy <= 2; dy++) {
    if (Math.abs(dx) === 2 || Math.abs(dy) === 2) place(21 + dx, 26 + dy, 29, 'mega_turbine_casing');
}
place(21, 26, 29, 'mega_turbine', { facing: 'north' });
place(21, 26, 28, 'mega_turbine_shaft', { axis: 'z' });

pipeLine([[21, 27, 24], [21, 29, 24], [21, 29, 27]], 'glass', 'mega_steam');
addPipeConn(21, 27, 24, 'down', 'glass', 'mega_steam');
addPipeConn(21, 29, 27, 'south', 'glass', 'mega_steam');
pump(21, 29, 28, 'south', 'mega_steam');
pipe(21, 29, 29, ['north', 'down'], 'glass', 'mega_steam');

pump(21, 23, 29, 'down', 'mega_exh');
clear(21, 22, 29); clear(21, 22, 30); clear(21, 22, 31);
pipeLine([[21, 22, 29], [21, 22, 31]], 'glass', 'mega_exh');
addPipeConn(21, 22, 29, 'up', 'glass', 'mega_exh');
addPipeConn(21, 22, 31, 'south', 'glass', 'mega_exh');

// Ind #0 (West starter backup) @ (15,24,29) facing north
place(15, 24, 29, 'industrial_turbine', { facing: 'north' });
place(15, 24, 28, 'create:shaft', { axis: 'z', waterlogged: false });
pump(19, 24, 24, 'west', 'ind_steam_0');
pipeLine([[18, 24, 24], [15, 24, 24], [15, 25, 24], [15, 25, 29]], 'glass', 'ind_steam_0');
addPipeConn(18, 24, 24, 'east', 'glass', 'ind_steam_0');
addPipeConn(15, 25, 29, 'down', 'glass', 'ind_steam_0');

clear(15, 22, 29);
pipe(15, 23, 29, ['up', 'down'], 'glass', 'ind_exh_0');
pipe(15, 22, 29, ['up', 'down'], 'glass', 'ind_exh_0');
pipeLine([[15, 21, 29], [15, 21, 32], [18, 21, 32]], 'glass', 'ind_exh_0');
addPipeConn(15, 21, 29, 'up', 'glass', 'ind_exh_0');
addPipeConn(18, 21, 32, 'east', 'glass', 'ind_exh_0');
pump(19, 21, 32, 'east', 'ind_exh_0');

// 4x3 Reaction Vat #1 Condenser Pool (19..22, 23, 36..38) + 4 Encased Fans over Packed Ice (FROST)
for (let x = 19; x <= 22; x++) for (let z = 36; z <= 38; z++) {
    place(x, 23, z, 'reaction_vat', { north: z === 36, south: z === 38, west: x === 19, east: x === 22 }, null, true);
}
place(17, 23, 37, 'create:encased_fan', { facing: 'east' });
place(18, 22, 37, 'minecraft:packed_ice', {}, null, true);
place(24, 23, 37, 'create:encased_fan', { facing: 'west' });
place(23, 22, 37, 'minecraft:packed_ice', {}, null, true);
for (const fx of [20, 21]) {
    place(fx, 23, 40, 'create:encased_fan', { facing: 'north' });
    place(fx, 22, 39, 'minecraft:packed_ice', {}, null, true);
}

pump(20, 21, 34, 'south', 'exh_vat');
clear(20, 22, 36);
pipeLine([[20, 21, 35], [20, 21, 36], [20, 22, 36]], 'glass', 'exh_vat');
addPipeConn(20, 21, 35, 'north', 'glass', 'exh_vat');
addPipeConn(20, 22, 36, 'up', 'glass', 'exh_vat');

// Water return from Vat #1 (19,23,36) -> Smart Fluid Pipe (water) -> Central WaterTank (9,23,18)!
clear(19, 22, 36);
smartPipe(19, 22, 36, 'y', 'minecraft:water_bucket', 'wret_a');
pipeLine([[19, 21, 36], [19, 21, 34], [14, 21, 34]], 'glass', 'wret_a');
addPipeConn(19, 21, 36, 'up', 'glass', 'wret_a');
addPipeConn(14, 21, 34, 'west', 'glass', 'wret_a');
tankBox(13, 21, 34, 13, 21, 34);
pump(15, 21, 34, 'west', 'wret_a');
pump(13, 21, 33, 'north', 'wret_b');
pipeLine([[13, 21, 32], [13, 21, 24]], 'glass', 'wret_b');
addPipeConn(13, 21, 32, 'south', 'glass', 'wret_b');
addPipeConn(13, 21, 24, 'north', 'glass', 'wret_b');
tankBox(13, 21, 23, 13, 21, 23);
pump(12, 21, 23, 'west', 'wret_c');
pipeLine([[11, 21, 23], [10, 21, 23], [10, 21, 19], [9, 21, 19], [9, 21, 18]], 'glass', 'wret_c');
addPipeConn(11, 21, 23, 'east', 'glass', 'wret_c');
addPipeConn(9, 21, 18, 'up', 'glass', 'wret_c');
clear(9, 22, 18); pipe(9, 22, 18, ['down', 'up'], 'glass', 'wret_c');

// =========================================================================
// 7. KINETIC NETWORKS (100% UNDER-DECK y=14..18, ZERO SHAFTS OUTSIDE RIM!)
// =========================================================================
const KIN_IDS = new Set([
    'create:shaft', 'create:gearbox', 'create:cogwheel', 'create:large_cogwheel',
    'create:encased_chain_drive', 'create:mechanical_pump', 'create:fluid_valve',
    'create:gearshift', 'create:encased_fan', 'create:speedometer', 'create:stressometer',
    'create:mechanical_mixer', 'modernindustry:electrolyzer', 'modernindustry:gas_scrubber',
    'modernindustry:mega_turbine', 'modernindustry:mega_turbine_shaft',
    'modernindustry:industrial_turbine', 'modernindustry:fuel_engine', 'modernindustry:cavity_dissolver',
]);
const kinGroup = new Map();
const spineCells = new Set();
const reserved = new Set();

// Protect Mega Turbine 3x3 air ring, Dome atrium front sightlines, Stage 0 diorama, doorway, and water pools
for (let dx = -1; dx <= 1; dx++) for (let dy = -1; dy <= 1; dy++) {
    if (dx === 0 && dy === 0) continue;
    reserved.add(keyOf(21 + dx, 26 + dy, 29));
}
for (let x = 20; x <= 22; x++) for (let y = 23; y <= 26; y++) reserved.add(keyOf(x, y, 12));
for (let x = 4; x <= 8; x++) for (let z = 6; z <= 9; z++) for (let y = 23; y <= 27; y++) reserved.add(keyOf(x, y, z));
for (let x = 11; x <= 15; x++) for (let y = 23; y <= 25; y++) for (let z = 14; z <= 16; z++) reserved.add(keyOf(x, y, z));
for (let x = 3; x <= 6; x++) for (let z = 13; z <= 16; z++) for (let y = 20; y <= 22; y++) reserved.add(keyOf(x, y, z));
for (let x = 38; x <= 41; x++) for (let z = 19; z <= 22; z++) for (let y = 20; y <= 22; y++) reserved.add(keyOf(x, y, z));

function kinPlace(x, y, z, id, props, group, allowReplace = false) {
    place(x, y, z, id, props, null, allowReplace);
    kinGroup.set(keyOf(x, y, z), group);
}

function blockConnectsToward(b, d) {
    if (!b) return false;
    const ax = DIR_AXIS[d];
    if (b.id === 'create:shaft' || b.id === 'create:cogwheel' || b.id === 'create:large_cogwheel'
        || b.id === 'create:encased_chain_drive' || b.id === 'create:gearshift'
        || b.id === 'create:speedometer' || b.id === 'create:stressometer'
        || b.id === 'modernindustry:mega_turbine_shaft' || b.id === 'modernindustry:electrolyzer') return b.props.axis === ax;
    if (b.id === 'create:gearbox') return b.props.axis !== ax;
    if (b.id === 'create:fluid_valve') return b.props.axis_along_first === 'true' ? ax === 'x' : ax === 'z';
    if (b.id === 'create:encased_fan') return d === OPP[b.props.facing];
    if (b.id === 'modernindustry:gas_scrubber') return ax === 'x';
    if (b.id === 'modernindustry:mega_turbine' || b.id === 'modernindustry:industrial_turbine'
        || b.id === 'modernindustry:fuel_engine') return d === b.props.facing;
    return false;
}

function safeForGroup(x, y, z, blockId, axis, allowSet = new Set()) {
    const fake = { id: blockId, props: { axis } };
    for (const [d, [dx, dy, dz]] of Object.entries(DIRS)) {
        const nk = keyOf(x + dx, y + dy, z + dz);
        if (allowSet.has(nk)) continue;
        const nb = get(x + dx, y + dy, z + dz);
        if (!nb || !KIN_IDS.has(nb.id)) continue;
        if (blockConnectsToward(fake, d) && blockConnectsToward(nb, OPP[d])) return false;
    }
    return true;
}

function onDomeBoundary(x, y, z) {
    if (x < DOME_X1 || x > DOME_X2 || y < DOME_Y1 || y > DOME_Y2 || z < DOME_Z1 || z > DOME_Z2) return false;
    return x === DOME_X1 || x === DOME_X2 || y === DOME_Y1 || y === DOME_Y2 || z === DOME_Z1 || z === DOME_Z2;
}

function canOccupy(x, y, z, allowPunch) {
    if (!inBounds(x, y, z) || x < 3 || x > 41 || z < 3 || z > 45 || y < 1 || y > 33) return false;
    if (reserved.has(keyOf(x, y, z))) return false;
    if (x >= 17 && x <= 25 && y >= 0 && y <= 8 && z >= 9 && z <= 17) return false; // rock salt cavern
    if (x >= 18 && x <= 23 && y >= 22 && y <= 25 && z >= 36 && z <= 39) return false; // vat #1 air & ice
    if (x >= 4 && x <= 7 && y >= 22 && y <= 25 && z >= 37 && z <= 38) return false; // vat #2 air & ice
    const cur = get(x, y, z);
    if (!cur) return true;
    if (allowPunch && (cur.id === 'create:framed_glass' || cur.id === 'minecraft:stone_bricks'
        || cur.id === 'create:industrial_iron_block' || cur.id === 'minecraft:polished_deepslate'
        || cur.id === 'create:brass_casing' || cur.id === 'create:copper_casing')
        && !(y === 22 && x === CX && z === CZ)) return true;
    return false;
}

function routeToGroup(startX, startY, startZ, startAxis, group, allowPunch = true) {
    const dist = new Map(), prev = new Map(), heap = [];
    const push = (c, s) => { heap.push([c, s]); let i = heap.length - 1; while (i > 0) { const p = (i - 1) >> 1; if (heap[p][0] <= heap[i][0]) break; [heap[p], heap[i]] = [heap[i], heap[p]]; i = p; } };
    const pop = () => { const top = heap[0], last = heap.pop(); if (heap.length) { heap[0] = last; let i = 0; while (true) { let l = 2 * i + 1, r = 2 * i + 2, s = i; if (l < heap.length && heap[l][0] < heap[s][0]) s = l; if (r < heap.length && heap[r][0] < heap[s][0]) s = r; if (s === i) break; [heap[i], heap[s]] = [heap[s], heap[i]]; i = s; } } return top; };
    const goals = [];
    for (const [gk, gg] of kinGroup) {
        if (gg !== group || !spineCells.has(gk)) continue;
        const g = parseKey(gk);
        if (g[0] === startX && g[1] === startY && g[2] === startZ) continue;
        const gb = get(g[0], g[1], g[2]);
        if (gb && (gb.id === 'create:shaft' || gb.id === 'create:gearbox')) goals.push(g);
    }
    const heur = (x, y, z) => { let best = 1e9; for (const g of goals) { const d = Math.abs(x - g[0]) + Math.abs(y - g[1]) + Math.abs(z - g[2]); if (d < best) best = d; } return best === 1e9 ? 0 : best * 3; };
    const startKey = `${startX},${startY},${startZ},${startAxis}`;
    dist.set(startKey, 0); push(heur(startX, startY, startZ), [startX, startY, startZ, startAxis, 0]);
    let goalState = null, steps = 0;
    while (heap.length && steps++ < 100000) {
        const [, [x, y, z, ax, cost]] = pop();
        const sk = `${x},${y},${z},${ax}`;
        if (cost !== dist.get(sk)) continue;
        const isOrigin = x === startX && y === startY && z === startZ;
        const canTurn = !isOrigin && !get(x, y, z);
        for (const [d, [dx, dy, dz]] of Object.entries(DIRS)) {
            const na = DIR_AXIS[d], turning = na !== ax;
            if (turning && !canTurn) continue;
            const nx = x + dx, ny = y + dy, nz = z + dz, nk = keyOf(nx, ny, nz);
            if (!inBounds(nx, ny, nz) || (nx === startX && ny === startY && nz === startZ)) continue;
            let selfHit = false;
            for (let anc = prev.get(sk); anc; anc = prev.get(anc.prevSk)) {
                if (anc.x === nx && anc.y === ny && anc.z === nz) { selfHit = true; break; }
            }
            if (selfHit) continue;
            const gb = get(nx, ny, nz);
            if (spineCells.has(nk) && kinGroup.get(nk) === group && gb) {
                let canTap = false;
                if (gb.id === 'create:gearbox') canTap = gb.props.axis !== na;
                else if (gb.id === 'create:shaft') {
                    if (gb.props.axis === na) canTap = true;
                    else if (!onDomeBoundary(nx, ny, nz)) {
                        const gax = THIRD_AXIS(gb.props.axis, na);
                        const allow = new Set([keyOf(x, y, z)]);
                        const [adx, ady, adz] = DIRS[POS_DIRS[gb.props.axis]];
                        allow.add(keyOf(nx + adx, ny + ady, nz + adz)); allow.add(keyOf(nx - adx, ny - ady, nz - adz));
                        canTap = safeForGroup(nx, ny, nz, 'create:gearbox', gax, allow);
                    }
                }
                if (canTap && (!turning || safeForGroup(x, y, z, 'create:gearbox', THIRD_AXIS(ax, na), new Set([nk])))) {
                    goalState = { prevSk: sk, x, y, z, ax, d, nx, ny, nz, na }; break;
                }
            }
            if (!canOccupy(nx, ny, nz, allowPunch)) continue;
            const curN = get(nx, ny, nz);
            if (turning && curN) continue;
            if (!safeForGroup(nx, ny, nz, 'create:shaft', na, new Set([keyOf(x, y, z)]))) continue;
            if (turning) {
                const pInfo = prev.get(sk);
                const tAllow = new Set([nk, pInfo ? keyOf(pInfo.x, pInfo.y, pInfo.z) : keyOf(startX, startY, startZ)]);
                if (!safeForGroup(x, y, z, 'create:gearbox', THIRD_AXIS(ax, na), tAllow)) continue;
            }
            const nextCost = cost + 1 + (turning ? 6 : 0) + (curN ? 4 : 0) + (y > 21 ? 6 : 0);
            const nsk = `${nx},${ny},${nz},${na}`;
            if (nextCost < (dist.get(nsk) ?? Infinity)) { dist.set(nsk, nextCost); prev.set(nsk, { prevSk: sk, x, y, z, ax, d, turning }); push(nextCost + heur(nx, ny, nz), [nx, ny, nz, na, nextCost]); }
        }
        if (goalState) break;
    }
    if (!goalState) throw new Error(`Route failed for ${group} from (${startX},${startY},${startZ}) axis=${startAxis}`);
    const plan = [{ x: goalState.x, y: goalState.y, z: goalState.z, outAx: goalState.na, prevSk: goalState.prevSk }];
    let p = prev.get(goalState.prevSk);
    while (p) { plan.push({ x: p.x, y: p.y, z: p.z, outAx: p.turning ? DIR_AXIS[p.d] : p.ax, prevSk: p.prevSk }); p = prev.get(p.prevSk); }
    for (let i = 0; i < plan.length; i++) {
        const s = plan[i]; if (s.x === startX && s.y === startY && s.z === startZ) continue;
        const inAx = i + 1 < plan.length ? plan[i + 1].outAx : startAxis;
        const fake = inAx !== s.outAx ? { id: 'create:gearbox', props: { axis: THIRD_AXIS(inAx, s.outAx) } } : { id: 'create:shaft', props: { axis: s.outAx } };
        const allowed = new Set([i === 0 ? keyOf(goalState.nx, goalState.ny, goalState.nz) : keyOf(plan[i - 1].x, plan[i - 1].y, plan[i - 1].z), i + 1 < plan.length ? keyOf(plan[i + 1].x, plan[i + 1].y, plan[i + 1].z) : keyOf(startX, startY, startZ)]);
        for (const [d2, [dx2, dy2, dz2]] of Object.entries(DIRS)) {
            const nk2 = keyOf(s.x + dx2, s.y + dy2, s.z + dz2);
            if (allowed.has(nk2)) continue;
            const nb2 = get(s.x + dx2, s.y + dy2, s.z + dz2);
            if (nb2 && KIN_IDS.has(nb2.id) && blockConnectsToward(fake, d2) && blockConnectsToward(nb2, OPP[d2])) throw new Error(`Route adj conflict ${group} at ${s.x},${s.y},${s.z} -> ${nk2}`);
        }
    }
    const gb = get(goalState.nx, goalState.ny, goalState.nz);
    if (gb && gb.id === 'create:shaft' && gb.props.axis !== goalState.na) {
        place(goalState.nx, goalState.ny, goalState.nz, 'create:gearbox', { axis: THIRD_AXIS(gb.props.axis, goalState.na) }, null, true);
        kinGroup.set(keyOf(goalState.nx, goalState.ny, goalState.nz), group);
    }
    for (let i = 0; i < plan.length; i++) {
        const s = plan[i]; if (s.x === startX && s.y === startY && s.z === startZ) continue;
        const inAx = i + 1 < plan.length ? plan[i + 1].outAx : startAxis;
        const cur = get(s.x, s.y, s.z);
        if (inAx !== s.outAx) place(s.x, s.y, s.z, 'create:gearbox', { axis: THIRD_AXIS(inAx, s.outAx) }, null, Boolean(cur));
        else place(s.x, s.y, s.z, 'create:shaft', { axis: s.outAx, waterlogged: false }, null, Boolean(cur));
        kinGroup.set(keyOf(s.x, s.y, s.z), group); spineCells.add(keyOf(s.x, s.y, s.z));
    }
    console.log(`  routed ${group} (${startX},${startY},${startZ})->(${goalState.nx},${goalState.ny},${goalState.nz}) in ${steps} steps`);
}

function wirePump(px, py, pz, facing, group, preferSide = null) {
    const ax = DIR_AXIS[facing];
    kinGroup.set(keyOf(px, py, pz), group);
    const sides = PERP_DIRS[ax].slice();
    if (preferSide && sides.includes(preferSide)) { sides.splice(sides.indexOf(preferSide), 1); sides.unshift(preferSide); }
    for (const s of sides) {
        const [dx, dy, dz] = DIRS[s];
        const cx = px + dx, cy = py + dy, cz = pz + dz;
        const cur = get(cx, cy, cz);
        const rep = cur && (cur.id === 'minecraft:stone_bricks' || cur.id === 'minecraft:polished_deepslate' || cur.id === 'create:framed_glass' || cur.id === 'create:copper_casing');
        if (cur && !rep) continue;
        if (!safeForGroup(cx, cy, cz, 'create:cogwheel', ax, new Set([keyOf(px, py, pz)]))) continue;
        let conflict = false;
        for (const [sd, [dx2, dy2, dz2]] of Object.entries(DIRS)) {
            if (DIR_AXIS[sd] === ax) continue;
            const nx2 = cx + dx2, ny2 = cy + dy2, nz2 = cz + dz2;
            if (nx2 === px && ny2 === py && nz2 === pz) continue;
            const nb2 = get(nx2, ny2, nz2);
            if (nb2 && (nb2.id === 'create:cogwheel' || nb2.id === 'create:mechanical_pump' || nb2.id === 'create:mechanical_mixer')) {
                const nax2 = nb2.id === 'create:mechanical_pump' ? DIR_AXIS[nb2.props.facing] : nb2.id === 'create:mechanical_mixer' ? 'y' : nb2.props.axis;
                if (nax2 === ax) { conflict = true; break; }
            }
        }
        if (conflict) continue;
        for (const a of [-1, 1]) for (const b2 of [-1, 1]) {
            const dx2 = ax === 'x' ? 0 : a, dy2 = ax === 'y' ? 0 : (ax === 'x' ? a : b2), dz2 = ax === 'z' ? 0 : b2;
            const nb2 = get(cx + dx2, cy + dy2, cz + dz2);
            if (nb2 && nb2.id === 'create:large_cogwheel' && nb2.props.axis === ax) conflict = true;
        }
        if (conflict) continue;
        place(cx, cy, cz, 'create:cogwheel', { axis: ax, waterlogged: false }, null, Boolean(cur));
        kinGroup.set(keyOf(cx, cy, cz), group);
        try { routeToGroup(cx, cy, cz, ax, group, true); return; }
        catch {
            if (cur) place(cx, cy, cz, cur.id, cur.props, cur.nbt, true); else clear(cx, cy, cz);
            kinGroup.delete(keyOf(cx, cy, cz));
        }
    }
    throw new Error(`wirePump failed (${px},${py},${pz}) [${facing}] -> ${group}`);
}

// --- 7a. STARTER BUS (Fuel Engine @ 12,23,31 + 2 opposed cylinders = 3,584 SU @ 32 RPM, auto-fed SynFuel!) ---
kinPlace(12, 23, 31, 'modernindustry:fuel_engine', { facing: 'north' }, 'starter_32');
place(12, 24, 31, 'engine_cylinder', { facing: 'up' });
place(12, 22, 31, 'engine_cylinder', { facing: 'down' }, null, true);
kinPlace(12, 23, 30, 'create:gearbox', { axis: 'x' }, 'starter_32');
for (let y = 19; y <= 22; y++) kinPlace(12, y, 30, 'create:shaft', { axis: 'y', waterlogged: false }, 'starter_32', true);
kinPlace(12, 18, 30, 'create:gearbox', { axis: 'x' }, 'starter_32');
for (let z = 14; z <= 29; z++) { kinPlace(12, 18, z, 'create:shaft', { axis: 'z', waterlogged: false }, 'starter_32'); spineCells.add(keyOf(12, 18, z)); }
// Step up 32 -> 64 diagonally: (12,18,22) large -> (13,17,22) small
place(12, 18, 22, 'create:large_cogwheel', { axis: 'z', waterlogged: false }, null, true);
kinGroup.set(keyOf(12, 18, 22), 'starter_32'); spineCells.delete(keyOf(12, 18, 22));
kinPlace(13, 17, 22, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'starter_64');
for (let z = 13; z <= 31; z++) {
    if (z === 22) continue;
    kinPlace(13, 17, z, 'create:shaft', { axis: 'z', waterlogged: false }, 'starter_64');
    spineCells.add(keyOf(13, 17, z));
}
kinGroup.set(keyOf(21, 22, 14), 'starter_64');
kinGroup.set(keyOf(20, 22, 14), 'starter_64');
for (let x = 11; x <= 19; x++) kinPlace(x, 22, 14, 'create:shaft', { axis: 'x', waterlogged: false }, 'starter_64', true);
kinPlace(10, 22, 14, 'create:gearbox', { axis: 'z' }, 'starter_64', true);
for (let y = 19; y <= 21; y++) kinPlace(10, y, 14, 'create:shaft', { axis: 'y', waterlogged: false }, 'starter_64', true);
kinPlace(10, 18, 14, 'create:gearbox', { axis: 'z' }, 'starter_64', true);
kinPlace(11, 18, 14, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'starter_64', true);
kinPlace(11, 17, 14, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'starter_64', true);
kinPlace(12, 17, 14, 'create:shaft', { axis: 'x', waterlogged: false }, 'starter_64', true);
kinPlace(13, 17, 14, 'create:gearbox', { axis: 'y' }, 'starter_64', true);
wirePump(21, 21, 14, 'down', 'starter_64', 'east');   // hot_salt
wirePump(17, 21, 16, 'up', 'starter_64', 'west');     // hot_hx
wirePump(16, 24, 17, 'up', 'starter_64', 'west');     // steam_hx_w
wirePump(21, 29, 28, 'south', 'starter_64', 'west');  // mega_steam
// Ind #0 (15,24,29) backup @ +32 RPM — exact explicit link matching FuelEngine (+32)!
kinGroup.set(keyOf(15, 24, 29), 'starter_32');
kinGroup.set(keyOf(15, 24, 28), 'starter_32');
kinPlace(12, 18, 28, 'create:gearbox', { axis: 'y' }, 'starter_32', true);
kinPlace(13, 18, 28, 'create:shaft', { axis: 'x', waterlogged: false }, 'starter_32', true);
kinPlace(14, 18, 28, 'create:shaft', { axis: 'x', waterlogged: false }, 'starter_32', true);
kinPlace(15, 18, 28, 'create:gearbox', { axis: 'z' }, 'starter_32', true);
for (let y = 19; y <= 21; y++) kinPlace(15, y, 28, 'create:shaft', { axis: 'y', waterlogged: false }, 'starter_32', true);
kinPlace(15, 22, 28, 'create:gearbox', { axis: 'z' }, 'starter_32', true);
kinPlace(14, 22, 28, 'create:gearbox', { axis: 'z' }, 'starter_32', true);
kinPlace(14, 23, 28, 'create:shaft', { axis: 'y', waterlogged: false }, 'starter_32', true);
kinPlace(14, 24, 28, 'create:gearbox', { axis: 'x' }, 'starter_32', true);
kinPlace(14, 24, 27, 'create:encased_chain_drive', { axis: 'z', axis_along_first: true, part: 'start' }, 'starter_32', true);
kinPlace(15, 24, 27, 'create:encased_chain_drive', { axis: 'z', axis_along_first: true, part: 'end' }, 'starter_32', true);

// --- 7b. MAIN BUS (Mega #0 @ 21,26,29 -> 65,536 SU @ 64 RPM, ALL under-deck y=15!) ---
kinGroup.set(keyOf(21, 26, 29), 'main_64');
kinGroup.set(keyOf(21, 26, 28), 'main_64');
kinPlace(21, 26, 27, 'create:gearbox', { axis: 'y' }, 'main_64');
kinPlace(22, 26, 27, 'create:speedometer', { axis: 'x' }, 'main_64');
kinPlace(23, 26, 27, 'create:stressometer', { axis: 'x' }, 'main_64');
for (let x = 24; x <= 29; x++) kinPlace(x, 26, 27, x === 25 ? 'create:gearbox' : 'create:shaft', x === 25 ? { axis: 'y' } : { axis: 'x', waterlogged: false }, 'main_64');
kinPlace(30, 26, 27, 'create:gearbox', { axis: 'z' }, 'main_64');
for (let y = 16; y <= 25; y++) kinPlace(30, y, 27, 'create:shaft', { axis: 'y', waterlogged: false }, 'main_64', true);
kinPlace(30, 15, 27, 'create:gearbox', { axis: 'x' }, 'main_64');
for (let z = 10; z <= 42; z++) {
    if (z === 27) continue;
    kinPlace(30, 15, z, 'create:shaft', { axis: 'z', waterlogged: false }, 'main_64');
    spineCells.add(keyOf(30, 15, z));
}
// Cross-beams under the campus at y=15 (keeps every route super short, clean, and inside x=4..38!)
kinPlace(30, 15, 39, 'create:gearbox', { axis: 'y' }, 'main_64', true);
for (let x = 4; x <= 29; x++) { kinPlace(x, 15, 39, 'create:shaft', { axis: 'x', waterlogged: false }, 'main_64'); spineCells.add(keyOf(x, 15, 39)); }
for (let x = 31; x <= 37; x++) { kinPlace(x, 15, 39, 'create:shaft', { axis: 'x', waterlogged: false }, 'main_64'); spineCells.add(keyOf(x, 15, 39)); }
kinPlace(30, 15, 21, 'create:gearbox', { axis: 'y' }, 'main_64', true);
for (let x = 4; x <= 29; x++) { kinPlace(x, 15, 21, 'create:shaft', { axis: 'x', waterlogged: false }, 'main_64'); spineCells.add(keyOf(x, 15, 21)); }

// Gas Scrubber
kinGroup.set(keyOf(21, 23, 11), 'main_64');
routeToGroup(21, 23, 11, 'x', 'main_64', true);

// 2 Electrolyzers (Brine @ 6,25,21 & Water @ 6,25,26, both axis=z)
kinGroup.set(keyOf(6, 25, 21), 'main_64');
routeToGroup(6, 25, 21, 'z', 'main_64', true);
kinGroup.set(keyOf(6, 25, 26), 'main_64');
routeToGroup(6, 25, 26, 'z', 'main_64', true);

// 2 Mechanical Mixers (axis=Y, driven laterally by small cogwheel!)
kinGroup.set(keyOf(6, 25, 32), 'main_64');
kinPlace(5, 25, 32, 'create:cogwheel', { axis: 'y', waterlogged: false }, 'main_64');
routeToGroup(5, 25, 32, 'y', 'main_64', true);

kinGroup.set(keyOf(36, 25, 28), 'main_64');
kinPlace(37, 25, 28, 'create:cogwheel', { axis: 'y', waterlogged: false }, 'main_64');
routeToGroup(37, 25, 28, 'y', 'main_64', true);

// Reaction Vat #1 fans (4 @ 64 RPM, FROST) + Reaction Vat #2 fan (1 @ 64 RPM, FROST)
kinPlace(16, 23, 37, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'main_64');
kinPlace(16, 22, 37, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'main_64', true);
kinPlace(16, 21, 37, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'main_64', true);
kinPlace(15, 21, 37, 'create:gearbox', { axis: 'z' }, 'main_64', true);
routeToGroup(15, 21, 37, 'y', 'main_64', true);

kinPlace(25, 23, 37, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'main_64');
kinPlace(25, 22, 37, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'main_64', true);
kinPlace(25, 21, 37, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'main_64', true);
kinPlace(26, 21, 37, 'create:gearbox', { axis: 'z' }, 'main_64', true);
routeToGroup(26, 21, 37, 'y', 'main_64', true);

kinPlace(20, 23, 41, 'create:encased_chain_drive', { axis: 'z', axis_along_first: true, part: 'start' }, 'main_64');
kinPlace(21, 23, 41, 'create:encased_chain_drive', { axis: 'z', axis_along_first: true, part: 'end' }, 'main_64');
kinPlace(21, 23, 42, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'main_64');
kinPlace(21, 22, 42, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'main_64', true);
kinPlace(21, 22, 43, 'create:gearbox', { axis: 'x' }, 'main_64', true);
routeToGroup(21, 22, 43, 'y', 'main_64', true);

// Reaction Vat #2 fan on SOUTH side (6,23,40 facing north over Packed Ice at (6,22,39)) — stays neatly inside deck rim!
clear(3, 23, 37);
clear(4, 22, 37); place(4, 22, 37, 'minecraft:polished_deepslate');
place(6, 23, 40, 'create:encased_fan', { facing: 'north' });
place(6, 22, 39, 'minecraft:packed_ice', {}, null, true);
kinPlace(6, 23, 41, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'main_64');
kinPlace(6, 22, 41, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'main_64', true);
kinPlace(6, 21, 41, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'main_64', true);
kinPlace(6, 21, 42, 'create:gearbox', { axis: 'x' }, 'main_64', true);
routeToGroup(6, 21, 42, 'y', 'main_64', true);

// Wire all remaining Main Bus pumps!
for (const p of pumps) {
    if (['hot_salt', 'hot_hx', 'steam_hx_w', 'mega_steam'].includes(p.net)) continue;
    wirePump(p.x, p.y, p.z, p.facing, 'main_64');
}

// =========================================================================
// 8. FULL STATIC AUDITS
// =========================================================================
flushPipes();

const pipeOpen = (b, d) => {
    if (!b) return false;
    if (b.id === 'create:encased_fluid_pipe' || b.id === 'create:fluid_pipe') return b.props[d] === 'true';
    if (b.id === 'create:glass_fluid_pipe') return b.props.axis === DIR_AXIS[d];
    if (b.id === 'create:smart_fluid_pipe') {
        const ax = b.props.face === 'wall' ? 'y' : (b.props.facing === 'east' || b.props.facing === 'west' ? 'x' : 'z');
        return ax === DIR_AXIS[d];
    }
    return false;
};

function auditPipes() {
    const valid = new Set([
        'create:fluid_tank', 'create:basin', 'minecraft:water',
        'modernindustry:heat_exchanger', 'modernindustry:mega_turbine', 'modernindustry:mega_turbine_casing',
        'modernindustry:industrial_turbine', 'modernindustry:reaction_vat', 'modernindustry:gas_scrubber',
        'modernindustry:wellhead_flange', 'modernindustry:blast_valve', 'modernindustry:spray_nozzle',
        'modernindustry:cavity_dissolver', 'modernindustry:electrolyzer',
        'modernindustry:fuel_engine', 'modernindustry:fuel_burner',
    ]);
    let issues = 0;
    for (const [k, b] of grid) {
        if (b.id !== 'create:encased_fluid_pipe' && b.id !== 'create:fluid_pipe' && b.id !== 'create:glass_fluid_pipe' && b.id !== 'create:smart_fluid_pipe') continue;
        const [x, y, z] = parseKey(k);
        for (const [d, [dx, dy, dz]] of Object.entries(DIRS)) {
            if (!pipeOpen(b, d)) continue;
            const nb = get(x + dx, y + dy, z + dz);
            if (!nb) { console.log(`  PIPE OPEN ${k} ${d} -> AIR`); issues++; }
            else if (nb.id === 'create:encased_fluid_pipe' || nb.id === 'create:fluid_pipe' || nb.id === 'create:glass_fluid_pipe' || nb.id === 'create:smart_fluid_pipe') {
                if (!pipeOpen(nb, OPP[d])) { console.log(`  PIPE ONE-WAY ${k} ${d} -> ${x + dx},${y + dy},${z + dz}`); issues++; }
            } else if (nb.id === 'create:mechanical_pump') {
                if (nb.props.facing !== d && nb.props.facing !== OPP[d]) { console.log(`  PIPE PUMP SIDE ${k} ${d}`); issues++; }
            } else if (nb.id === 'create:fluid_valve') {
                const pipeAx = nb.props.axis_along_first === 'true' ? 'y' : 'z';
                if (DIR_AXIS[d] !== pipeAx) { console.log(`  PIPE VALVE SIDE ${k} ${d}`); issues++; }
            } else if (!valid.has(nb.id)) { console.log(`  PIPE WEIRD ${k} ${d} -> ${nb.id}`); issues++; }
        }
    }
    console.log(`Pipe audit: issues=${issues}`);
    assert.equal(issues, 0, `${issues} pipe issue(s)!`);
}
auditPipes();

function auditPumpRange() {
    let over = 0;
    for (const p of pumps) {
        for (const side of [p.facing, OPP[p.facing]]) {
            const [dx, dy, dz] = DIRS[side];
            const q = [[p.x + dx, p.y + dy, p.z + dz, 1, OPP[side]]];
            const seen = new Set([keyOf(p.x, p.y, p.z), keyOf(p.x + dx, p.y + dy, p.z + dz)]);
            while (q.length) {
                const [x, y, z, d, inDir] = q.shift();
                const b = get(x, y, z); if (!b) continue;
                if (b.id === 'create:fluid_pipe' || b.id === 'create:encased_fluid_pipe' || b.id === 'create:glass_fluid_pipe' || b.id === 'create:smart_fluid_pipe') {
                    for (const [nd, [ndx, ndy, ndz]] of Object.entries(DIRS)) {
                        if (nd === inDir || !pipeOpen(b, nd)) continue;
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
                    console.log(`  OVER RANGE ${p.net} (${p.x},${p.y},${p.z}) dist=${d} -> (${x},${y},${z}) ${b.id}`); over++;
                }
            }
        }
    }
    console.log(`Pump range audit: over16=${over} (${pumps.length} pumps checked)`);
    assert.equal(over, 0, `${over} pump endpoint(s) > 16!`);
}
auditPumpRange();

function auditKinetics() {
    const sources = [{ pos: [12, 23, 31], speed: 32, bus: 'starter' }, { pos: [21, 26, 29], speed: 64, bus: 'main' }];
    const speedMap = new Map(), busMap = new Map();
    const neighbors = (x, y, z, b) => {
        const out = [];
        for (const [d, [dx, dy, dz]] of Object.entries(DIRS)) {
            const nx = x + dx, ny = y + dy, nz = z + dz, nb = get(nx, ny, nz); if (!nb) continue;
            if (blockConnectsToward(b, d) && blockConnectsToward(nb, OPP[d])) {
                out.push({ nx, ny, nz, d, kind: b.id === 'create:gearbox' ? 'gearbox' : 'axial', ratio: 1 }); continue;
            }
            const sA = b.id === 'create:cogwheel' || b.id === 'create:mechanical_pump' || b.id === 'create:mechanical_mixer';
            const sB = nb.id === 'create:cogwheel' || nb.id === 'create:mechanical_pump' || nb.id === 'create:mechanical_mixer';
            if (sA && sB) {
                const ax = q => q.id === 'create:mechanical_pump' ? DIR_AXIS[q.props.facing] : q.id === 'create:mechanical_mixer' ? 'y' : q.props.axis;
                if (ax(b) === ax(nb) && DIR_AXIS[d] !== ax(b)) out.push({ nx, ny, nz, d, kind: 'cog', ratio: -1 });
            }
            if (b.id === 'create:encased_chain_drive' && nb.id === 'create:encased_chain_drive') {
                const ca = q => q.props.axis === 'x' ? (q.props.axis_along_first === 'true' ? 'y' : 'z') : q.props.axis === 'y' ? (q.props.axis_along_first === 'true' ? 'x' : 'z') : (q.props.axis_along_first === 'true' ? 'x' : 'y');
                if (ca(b) === ca(nb) && DIR_AXIS[d] === ca(b)) out.push({ nx, ny, nz, d, kind: 'chain', ratio: 1 });
            }
        }
        const lA = b.id === 'create:large_cogwheel', sA2 = b.id === 'create:cogwheel' || b.id === 'create:mechanical_pump';
        if (lA || sA2) {
            const aA = b.id === 'create:mechanical_pump' ? DIR_AXIS[b.props.facing] : b.props.axis;
            for (const a of [-1, 1]) for (const c of [-1, 1]) {
                const dx = aA === 'x' ? 0 : a, dy = aA === 'y' ? 0 : (aA === 'x' ? a : c), dz = aA === 'z' ? 0 : c;
                const nb = get(x + dx, y + dy, z + dz); if (!nb) continue;
                const lB = nb.id === 'create:large_cogwheel', sB2 = nb.id === 'create:cogwheel' || nb.id === 'create:mechanical_pump';
                if (lA && sB2 && (nb.id === 'create:mechanical_pump' ? DIR_AXIS[nb.props.facing] : nb.props.axis) === aA) out.push({ nx: x + dx, ny: y + dy, nz: z + dz, d: `diag_${dx}_${dy}_${dz}`, kind: 'cog', ratio: -2 });
                else if (sA2 && lB && nb.props.axis === aA) out.push({ nx: x + dx, ny: y + dy, nz: z + dz, d: `diag_${dx}_${dy}_${dz}`, kind: 'cog', ratio: -0.5 });
            }
        }
        return out;
    };
    let warns = 0;
    for (const s of sources) {
        const sk = keyOf(...s.pos); speedMap.set(sk, s.speed); busMap.set(sk, s.bus);
        const q = [{ x: s.pos[0], y: s.pos[1], z: s.pos[2], srcDir: null }]; let stress = 0;
        while (q.length) {
            const { x, y, z, srcDir } = q.shift(), k = keyOf(x, y, z), b = get(x, y, z), spd = speedMap.get(k);
            if (b.id === 'create:mechanical_pump') stress += 4 * Math.abs(spd);
            else if (b.id === 'create:encased_fan') stress += 2 * Math.abs(spd);
            else if (b.id === 'create:mechanical_mixer') stress += 4 * Math.abs(spd);
            else if (b.id === 'modernindustry:gas_scrubber') stress += 8 * Math.abs(spd);
            else if (b.id === 'modernindustry:electrolyzer') stress += 32 * Math.abs(spd);
            for (const e of neighbors(x, y, z, b)) {
                if (e.d === srcDir) continue;
                let ratio = e.ratio;
                if (e.kind === 'gearbox' && srcDir) ratio = DIR_AXIS[e.d] === DIR_AXIS[srcDir] ? (e.d === srcDir ? 1 : -1) : (dirSign(e.d) === dirSign(srcDir) ? -1 : 1);
                const nextSpd = spd * ratio, nk = keyOf(e.nx, e.ny, e.nz);
                if (speedMap.has(nk)) {
                    if (busMap.get(nk) !== s.bus) throw new Error(`Bus collision ${s.bus} vs ${busMap.get(nk)} at ${nk}`);
                    const exp = get(e.nx, e.ny, e.nz).id === 'create:gearbox' ? -speedMap.get(nk) : speedMap.get(nk);
                    assert(Math.abs(Math.abs(speedMap.get(nk)) - Math.abs(nextSpd)) < 0.01, `Speed mismatch at ${nk}`);
                    if (Math.abs(speedMap.get(nk) - nextSpd) > 0.01 && Math.abs(exp - nextSpd) > 0.01) { console.log(`  WARN loop sign ${nk}`); warns++; }
                    continue;
                }
                speedMap.set(nk, nextSpd); busMap.set(nk, s.bus);
                const oppD = e.d.startsWith('diag_') ? (() => { const [, dx, dy, dz] = e.d.split('_').map(Number); return `diag_${-dx}_${-dy}_${-dz}`; })() : OPP[e.d];
                q.push({ x: e.nx, y: e.ny, z: e.nz, srcDir: oppD });
            }
        }
        const cap = s.bus === 'starter' ? 2560 : 65536;
        console.log(`Kinetic ${s.bus}: stress=${stress}/${cap} SU (${(100 * stress / cap).toFixed(1)}%)`);
        assert(stress <= cap, `${s.bus} overstressed: ${stress} > ${cap}`);
    }
    assert.equal(warns, 0, `${warns} kinetic loop sign warnings!`);
    for (const p of pumps) assert(speedMap.has(keyOf(p.x, p.y, p.z)), `Pump ${p.net} unpowered @ ${p.x},${p.y},${p.z}`);
    for (const req of [[21,23,11,'scrubber'],[21,22,14,'valve'],[6,25,21,'brine_elec'],[6,25,26,'water_elec'],[6,25,32,'vol_mixer'],[36,25,28,'steam_mixer']])
        assert(speedMap.has(keyOf(req[0], req[1], req[2])), `${req[3]} unpowered!`);
    console.log(`  Key speeds: valve=${speedMap.get(keyOf(21,22,14))}, gs=${speedMap.get(keyOf(20,22,14))}, scrubber=${speedMap.get(keyOf(21,23,11))}, ind0=${speedMap.get(keyOf(15,24,29))}`);
    assert.equal(speedMap.get(keyOf(21,22,14)), 64, 'Fluid Valve must spin +64');
    assert.equal(speedMap.get(keyOf(15,24,29)), 32, 'Ind #0 must spin +32 (same sign as FuelEngine)');
    let fanWarns = 0;
    for (const [k, b] of grid) {
        if (b.id !== 'create:encased_fan') continue;
        assert(speedMap.has(k), `Fan unpowered @ ${k}`);
        const spd = speedMap.get(k);
        if ((spd * dirSign(b.props.facing)) <= 0) { console.log(`  FAN PULLING @ ${k} facing=${b.props.facing} spd=${spd}`); fanWarns++; }
    }
    console.log(`Kinetic audit OK: ${speedMap.size} connected, ${pumps.length} pumps, fanWarnings=${fanWarns}`);
    assert.equal(fanWarns, 0, `${fanWarns} fan(s) pulling!`);
}
auditKinetics();

// Dome audit
const DOME_SHELL = new Set(['modernindustry:cavity_liner','modernindustry:armored_viewport','modernindustry:drop_breech','modernindustry:pacer_console','modernindustry:pressure_relief_valve','minecraft:stone_bricks','minecraft:polished_deepslate','create:brass_casing','create:copper_casing','create:industrial_iron_block','create:framed_glass']);
const DOME_PASS = new Set(['create:fluid_pipe','create:encased_fluid_pipe','create:glass_fluid_pipe','create:mechanical_pump','create:fluid_valve','create:shaft','create:cogwheel','create:large_cogwheel','minecraft:iron_door','modernindustry:blast_valve','modernindustry:pressure_relief_valve','modernindustry:gas_scrubber','modernindustry:heat_exchanger','modernindustry:wellhead_flange','modernindustry:borehole_casing']);
(function auditDome() {
    const hatch = [CX, 24, CZ], seen = new Set([keyOf(...hatch)]), wall = new Set([keyOf(...hatch)]), q = [];
    for (const [dx, dy, dz] of Object.values(DIRS)) { const np = [hatch[0]+dx, hatch[1]+dy, hatch[2]+dz]; seen.add(keyOf(...np)); q.push(np); }
    let air = 0, hasC = false, hasS = false; const hxs = new Set(), reliefs = new Set();
    while (q.length) {
        const [x, y, z] = q.shift();
        if (air > 2048) throw new Error(`DOME LEAK at ${x},${y},${z}`);
        const b = get(x, y, z);
        if (b && (DOME_SHELL.has(b.id) || DOME_PASS.has(b.id))) {
            wall.add(keyOf(x, y, z));
            if (b.id === 'modernindustry:pacer_console') hasC = true;
            if (b.id === 'modernindustry:gas_scrubber') hasS = true;
            if (b.id === 'modernindustry:heat_exchanger') hxs.add(keyOf(x, y, z));
            if (b.id === 'modernindustry:pressure_relief_valve') reliefs.add(keyOf(x, y, z));
            continue;
        }
        air++;
        for (const [dx, dy, dz] of Object.values(DIRS)) { const np = [x+dx, y+dy, z+dz], nk = keyOf(...np); if (!seen.has(nk)) { seen.add(nk); q.push(np); } }
    }
    assert(hasC && hasS, 'dome missing console or scrubber');
    assert.equal(hxs.size, 2, `expected 2 HX, got ${hxs.size}`);
    assert.equal(reliefs.size, 2, `expected 2 reliefs, got ${reliefs.size}`);
    console.log(`Dome audit OK: airVolume=${air}/2048, exchangers=${hxs.size}, reliefs=${reliefs.size}`);
})();

// Mega Turbine ring audit
for (let dx = -2; dx <= 2; dx++) for (let dy = -2; dy <= 2; dy++) {
    if (dx === 0 && dy === 0) continue;
    const b = get(21 + dx, 26 + dy, 29);
    if (Math.abs(dx) === 2 || Math.abs(dy) === 2) assert.equal(b?.id, 'modernindustry:mega_turbine_casing');
    else assert.equal(b, null, `Mega air ring blocked at ${21+dx},${26+dy},29: ${b?.id}`);
}
console.log('Mega ring audit: OK (1/1 unobstructed)');

// Cavity Rock Salt backing audit
let eligible = 0, backed = 0;
for (let x = 18; x <= 24; x++) for (let y = 1; y <= 7; y++) for (let z = 10; z <= 16; z++) {
    const faces = (x === 18 || x === 24 ? 1 : 0) + (y === 1 || y === 7 ? 1 : 0) + (z === 10 || z === 16 ? 1 : 0);
    if (faces !== 1) continue;
    const b = get(x, y, z);
    if (b?.id === 'modernindustry:borehole_casing' || b?.id === 'modernindustry:sump_drain' || b?.id === 'modernindustry:spray_nozzle') continue;
    eligible++;
    if (get(x === 18 ? 17 : x === 24 ? 25 : x, y === 1 ? 0 : y === 7 ? 8 : y, z === 10 ? 9 : z === 16 ? 17 : z)?.id === 'modernindustry:rock_salt') backed++;
}
console.log(`Cavity audit OK: backing=${backed}/${eligible} (${(100 * backed / eligible).toFixed(1)}%, need >= 60%)`);
assert(backed * 5 >= eligible * 3);

// Emit compressed NBT
const palette = [], paletteIds = new Map(), blocks = [];
for (const [k, b] of grid) {
    const [x, y, z] = parseKey(k);
    const pk = JSON.stringify({ id: b.id, props: b.props });
    if (!paletteIds.has(pk)) {
        paletteIds.set(pk, palette.length);
        const propEntries = Object.entries(b.props).map(([pn, pv]) => tag(pn, 8, str(pv)));
        palette.push(compound(tag('Name', 8, str(b.id)), tag('Properties', 10, compound(...propEntries))));
    }
    const nbtBuf = b.nbt ? tag('nbt', 10, compound(tag('id', 8, str(b.id)), b.nbt)) : Buffer.alloc(0);
    blocks.push(compound(vec('pos', [x, y, z]), tag('state', 3, num(paletteIds.get(pk))), nbtBuf));
}
const raw = tag('', 10, compound(tag('DataVersion', 3, num(3955)), vec('size', [W, H, D]), list('blocks', 10, blocks), list('palette', 10, palette), list('entities', 10, [])));
const outPath = path.join('docs', 'schematics', 'pacer-showcase.nbt');
fs.writeFileSync(outPath, gzipSync(raw, { level: 9 }));
console.log(`Wrote ${outPath}: ${W}x${H}x${D}, ${blocks.length} blocks, ${palette.length} states, ${fs.statSync(outPath).size} B`);
