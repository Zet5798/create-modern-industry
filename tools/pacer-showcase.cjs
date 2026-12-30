// Generate docs/schematics/pacer-showcase.nbt — PACER 2.1 Showcase Campus (v3)
// Spacious, museum-grade, 100% self-powered CurseForge showcase featuring ALL PACER 2.1 systems:
//   - Center North (Dome 17x15x9 + 7x7x7 Rock Salt Cavity, 16-ring windowed borehole, HEAT_LEVEL 0..4):
//       * Residue Sump Drain -> Hopper -> Barrel directly underneath the cavern floor (cutaway visible!)
//       * Wellhead Flange, Drop Breech, PACER Console, Gas Scrubber (UP -> Vent Gas roof tank, DOWN -> He-3 tank!)
//       * Blast Valve + vertical Fluid Valve + Gearshift + paired Redstone Links + 2 Pressure Relief Valves
//       * Primary Heat Exchanger (locked SUPERCRITICAL_STEAM, continuous drain from superheated HotSaltTank)
//       * 3x2x1 Flash Exchanger bank (locked SUPERCRITICAL_STEAM, filtered CRITICAL_MOLTEN_SALT 1.5x from Wellhead.EAST!)
//   - Dome East Apron:
//       * 2x2x3 Thermal Accumulator (12 blocks, 720,000 heat-eq) + Create Threshold Switch
//       * 1-block Flash Exchanger (locked PRESSURIZED_STEAM) converting accumulator heat -> Pressurized Steam!
//   - Center South (Hero 3-Tier Compound Turbine Hall, zero Creative Motors):
//       * Mega Steam Turbine #0 (3-stage compound ring! 524,288 SU @ 64 RPM): SC steam -> Pressurized Steam
//       * Mega Steam Turbine #1 (1-stage, 131,072 SU @ 64 RPM): Pressurized Steam -> ordinary Steam
//       * Industrial Turbine #0 (2,560 SU @ 32 RPM, starter backup): Steam -> Spent Steam
//       * Auto-fueled Fuel Engine (2 opposed cylinders = 3,584 SU @ 32 RPM)
//       * 4x3 Reaction Vat #1 (Spent Steam -> Water, FROST) + 2x2 Reaction Vat #3 (excess Steam -> Water, FROST)
//   - West Wing: Stage 0 Cavity Dissolver diorama, 2x2 infinite Water pool, Brine & Water Electrolyzers,
//     SEETHING Volatile Electrolyte Mixer -> Vat #2 (FROST) -> SynFuelTank auto-feeding Engine & all 3 Burners.
//   - North-East Wing: 2x2 infinite Water pool, SEETHING 2x2x2 Create Steam Boiler + Whistle + Ind #1,
//     and SEETHING Steam Mixer still -> AuxSteamTank.
//   - South-East Wing (PACER 2.1 Phase 3 Byproducts & Helium-3 Wing):
//       * Centrifuge #1 (vent_gas + water -> helium_3 + H2 + 50% irradiated_ash)
//       * Centrifuge #2 (irradiated_salt + water -> salt + 20% fused_salt_crystal + heavy_water)
//       * Heavy Water Electrolyzer (heavy_water -> H2 + O2)
//       * Electrorefining Cell (irradiated_ash + caustic_solution -> nuggets + redstone)
//       * Helium-3 shielded Hydraulic Press (raw_iron + helium_3 -> 2 iron ingots)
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
// Minecraft BlockPos.asLong(x, y, z): ((x & 0x3FFFFFF) << 38) | ((z & 0x3FFFFFF) << 12) | (y & 0xFFF)
function packPos(x, y, z) {
    const bx = BigInt(x) & 0x3FFFFFFn;
    const bz = BigInt(z) & 0x3FFFFFFn;
    const by = BigInt(y) & 0xFFFn;
    return BigInt.asIntN(64, (bx << 38n) | (bz << 12n) | by);
}
function longTag(name, bigVal) {
    const b = Buffer.alloc(8);
    b.writeBigInt64BE(BigInt(bigVal), 0);
    return tag(name, 4, b);
}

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

function thresholdNbt(onAbove, offBelow, inverted = false) {
    return join(
        tag('OnAboveAmount', 3, num(onAbove)),
        tag('OffBelowAmount', 3, num(offBelow)),
        tag('Inverted', 1, num(inverted ? 1 : 0, 1)),
    );
}

function linkNbt(transmitter, secondItem, firstItem = 'modernindustry:rock_salt') {
    return join(
        tag('Transmitter', 1, num(transmitter ? 1 : 0, 1)),
        itemStackTag('FrequencyFirst', firstItem),
        itemStackTag('FrequencyLast', secondItem),
    );
}

function outputModeNbt(mode) {
    return tag('OutputMode', 8, str(mode));
}

function poolNbt(_ctrlX, _ctrlY, _ctrlZ, poolSize, extra = null) {
    // Omit absolute Controller coordinates so schematics auto-form pools cleanly at any world offset!
    const parts = [tag('PoolSize', 3, num(poolSize))];
    if (extra) parts.push(extra);
    return join(...parts);
}

function smartPipe(x, y, z, axis, bucketId) {
    const props = axis === 'y'
        ? { face: 'wall', facing: 'north', waterlogged: false }
        : axis === 'x'
            ? { face: 'floor', facing: 'east', waterlogged: false }
            : { face: 'floor', facing: 'north', waterlogged: false };
    place(x, y, z, 'create:smart_fluid_pipe', props, itemStackTag('Filter', bucketId));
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

// ---------- Canvas (shifted +4 X, +2 Y from v2, expanded East/South for 2.1 wings) ----------
const W = 55; // x: 0..54 (deck 2..52)
const H = 42; // y: 0..41 (deck y=24)
const D = 54; // z: 0..53 (deck 2..51)
const CX = 25;
const CZ = 13;
const DECK_Y = 24;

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
            if (c && (c.id === 'minecraft:polished_deepslate' || c.id === 'minecraft:stone_bricks'
                || c.id === 'create:industrial_iron_block' || c.id === 'create:framed_glass'
                || c.id === 'create:copper_casing')) clear(x, y, z);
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
// 0. SPACIOUS CAMPUS DECK (y=24, x=2..52, z=2..51)
// =========================================================================
for (let x = 2; x <= 52; x++) {
    for (let z = 2; z <= 51; z++) {
        const isRim = x === 2 || x === 52 || z === 2 || z === 51;
        const isBoulevard = x === 16 || x === 35 || z === 21 || z === 35;
        const id = isRim ? 'create:brass_casing' : isBoulevard ? 'create:copper_casing' : 'minecraft:polished_deepslate';
        place(x, DECK_Y, z, id);
    }
}
// Open cutaway shaft well under Dome North side so players see cavern + glowing heat_level + sump hopper!
for (let x = 20; x <= 30; x++) for (let z = 2; z <= 5; z++) clear(x, DECK_Y, z);

// =========================================================================
// 1. UNDERGROUND 7x7x7 ROCK SALT CAVITY (y=2..10, CX=25, CZ=13) + RESIDUE SUMP DRAIN HOPPER
// =========================================================================
for (let x = 21; x <= 29; x++) {
    for (let y = 2; y <= 10; y++) {
        for (let z = 9; z <= 17; z++) {
            const onOuter = x === 21 || x === 29 || y === 2 || y === 10 || z === 9 || z === 17;
            if (onOuter) {
                if (x === CX && z === CZ && y === 10) continue;
                const northCut = z === 9 && x >= 24 && x <= 26 && y >= 5 && y <= 7;
                const westCut = x === 21 && z >= 12 && z <= 14 && y >= 5 && y <= 7;
                if (northCut || westCut) continue;
                place(x, y, z, 'rock_salt');
                continue;
            }
            const onShell = x === 22 || x === 28 || y === 3 || y === 9 || z === 10 || z === 16;
            if (!onShell) continue;
            const win = (z === 10 || z === 16) && x >= 24 && x <= 26 && y >= 5 && y <= 7
                || (x === 22 || x === 28) && z >= 12 && z <= 14 && y >= 5 && y <= 7;
            place(x, y, z, win ? 'armored_viewport' : 'cavity_liner', { assembled: false, ...(win ? { heat_level: 0 } : {}) });
        }
    }
}
// Residue Sump Drain (keeps ID modernindustry:sump_drain) -> Hopper -> Barrel directly underneath!
place(CX, 3, CZ, 'sump_drain', {}, null, true);
place(CX, 2, CZ, 'minecraft:hopper', { facing: 'down', enabled: true }, null, true);
place(CX, 1, CZ, 'minecraft:barrel', { facing: 'up', open: false }, null, true);
place(22, 8, CZ, 'spray_nozzle', { facing: 'east' }, null, true);
place(28, 8, CZ, 'spray_nozzle', { facing: 'west' }, null, true);
for (let y = 9; y <= 24; y++) {
    const windowed = y >= 11 && y <= 23 && (y % 2 === 1);
    place(CX, y, CZ, 'borehole_casing', { assembled: false, windowed, heat_level: 0 }, null, true);
}
for (const px of [21, 29]) for (const pz of [9, 17]) {
    for (let y = 11; y <= 23; y++) place(px, y, pz, 'create:industrial_iron_block');
}

// =========================================================================
// 2. CONTAINMENT DOME ATRIUM (17x15x9, x=17..33, z=6..20, y=24..32)
// =========================================================================
const DOME_X1 = 17, DOME_X2 = 33, DOME_Z1 = 6, DOME_Z2 = 20, DOME_Y1 = 24, DOME_Y2 = 32;
for (let x = DOME_X1; x <= DOME_X2; x++) {
    for (let z = DOME_Z1; z <= DOME_Z2; z++) {
        if (x === CX && z === CZ) continue;
        place(x, DOME_Y1, z, (x === DOME_X1 || x === DOME_X2 || z === DOME_Z1 || z === DOME_Z2)
            ? 'minecraft:polished_deepslate' : 'minecraft:stone_bricks', {}, null, true);
    }
}
place(CX, 25, CZ, 'wellhead_flange', { assembled: false });
place(CX, 26, CZ, 'drop_breech');
place(CX, 25, CZ - 1, 'pacer_console', { facing: 'north' });
place(CX, 25, CZ - 2, 'gas_scrubber', { facing: 'south' });
place(CX, 25, CZ + 1, 'blast_valve');
place(CX, 24, CZ + 1, 'create:fluid_valve', { facing: 'north', axis_along_first: true, enabled: false, waterlogged: false }, null, true);
place(CX - 1, 24, CZ + 1, 'create:gearshift', { axis: 'x', powered: false }, null, true);
place(CX - 1, 24, CZ, 'create:redstone_link', { facing: 'north', receiver: true, powered: false }, linkNbt(false, 'minecraft:gold_ingot'), true);
placeIfEmpty(CX - 1, 23, CZ + 1, 'minecraft:stone_bricks');
placeIfEmpty(CX - 1, 23, CZ, 'minecraft:stone_bricks');
placeIfEmpty(CX - 2, 24, CZ, 'minecraft:stone_bricks');
placeIfEmpty(CX - 1, 24, CZ - 1, 'minecraft:stone_bricks');
placeIfEmpty(CX, 23, CZ, 'minecraft:stone_bricks');
place(CX, 25, CZ - 3, 'create:redstone_link', { facing: 'north', receiver: false, powered: false }, linkNbt(true, 'minecraft:gold_ingot'));

// Gas Scrubber UP -> roof VentGasTank (25, 34..35, 11)
pipeLine([[CX, 26, CZ - 2], [CX, 33, CZ - 2]], 'glass', 'vent_gas');
addPipeConn(CX, 26, CZ - 2, 'down', 'glass', 'vent_gas');
addPipeConn(CX, 33, CZ - 2, 'up', 'glass', 'vent_gas');
pump(CX, 26, CZ - 2, 'up', 'vent_gas');
tankBox(CX, 34, CZ - 2, CX, 35, CZ - 2);

// Gas Scrubber DOWN -> Helium-3 Tank (25, 20..22, 11) — strictly isolated from UP VENT_GAS!
clear(CX, 24, CZ - 2);
pump(CX, 24, CZ - 2, 'down', 'he3_scrub');
pipe(CX, 23, CZ - 2, ['up', 'down'], 'glass', 'he3_scrub');
tankBox(CX, 20, CZ - 2, CX, 22, CZ - 2);

place(DOME_X1, 27, CZ, 'pressure_relief_valve', { facing: 'west', venting: false });
place(DOME_X2, 27, CZ, 'pressure_relief_valve', { facing: 'east', venting: false });

// Walk-in Iron Door airlock on WEST dome wall (z=15)
place(DOME_X1, 25, 15, 'minecraft:iron_door', { facing: 'east', half: 'lower', hinge: 'left', open: false, powered: false });
place(DOME_X1, 26, 15, 'minecraft:iron_door', { facing: 'east', half: 'upper', hinge: 'left', open: false, powered: false });
place(DOME_X1 - 1, 26, 14, 'minecraft:stone_button', { face: 'wall', facing: 'west', powered: false });
place(DOME_X1 + 1, 26, 14, 'minecraft:stone_button', { face: 'wall', facing: 'east', powered: false });

// Primary Heat Exchanger (locked SUPERCRITICAL_STEAM) — continuous drain down to 0% heat!
place(20, 25, 17, 'heat_exchanger', { facing: 'south' }, outputModeNbt('SUPERCRITICAL_STEAM'));

// Flash Exchanger 3x2x1 multiblock (locked SUPERCRITICAL_STEAM) — critical_molten_salt 1.5x burst bank!
for (let x = 29; x <= 31; x++) for (let y = 25; y <= 26; y++) {
    place(x, y, 17, 'flash_exchanger', { facing: 'south' }, poolNbt(29, 25, 17, 6, outputModeNbt('SUPERCRITICAL_STEAM')));
}

// Under-floor salt buffers
tankBox(20, 21, 14, 21, 22, 15); // HotSaltTank (64,000 mB, strictly superheated_molten_salt!)
tankBox(29, 21, 14, 30, 22, 15); // ColdSaltTank (64,000 mB)

// Hot salt extraction: BlastValve.DOWN + Wellhead.WEST -> HotSaltTank (superheated_molten_salt)
pump(CX, 23, 14, 'down', 'hot_salt');
pipeLine([[CX, 22, 14], [22, 22, 14]], 'glass', 'hot_salt');
addPipeConn(CX, 22, 14, 'up', 'glass', 'hot_salt');
addPipeConn(22, 22, 14, 'west', 'glass', 'hot_salt');

pump(24, 25, 13, 'west', 'hot_salt_w');
clearAndPipeLine([[23, 25, 13], [21, 25, 13], [21, 23, 13], [21, 23, 14]], 'glass', 'hot_salt_w');
addPipeConn(23, 25, 13, 'east', 'glass', 'hot_salt_w');
addPipeConn(21, 23, 14, 'down', 'glass', 'hot_salt_w');

// Wellhead.EAST -> Smart Fluid Pipe (critical_molten_salt_bucket) -> Flash Exchanger (29,25,17) NORTH!
smartPipe(26, 25, 13, 'x', 'modernindustry:critical_molten_salt_bucket');
pump(27, 25, 13, 'east', 'crit_salt');
pipeLine([[28, 25, 13], [29, 25, 13], [29, 25, 16]], 'glass', 'crit_salt');
addPipeConn(28, 25, 13, 'west', 'glass', 'crit_salt');
addPipeConn(29, 25, 16, 'south', 'glass', 'crit_salt');

// HotSaltTank -> Primary Heat Exchanger (20,25,17) NORTH face
pipe(21, 22, 16, ['north', 'up'], 'glass', 'hot_hx');
pump(21, 23, 16, 'up', 'hot_hx');
clearAndPipeLine([[21, 24, 16], [21, 25, 16], [20, 25, 16]], 'glass', 'hot_hx');
addPipeConn(21, 24, 16, 'down', 'glass', 'hot_hx');
addPipeConn(20, 25, 16, 'south', 'glass', 'hot_hx');

// Cold salt return: BOTH Primary HX (20,25,17) DOWN & Flash Exchanger (30,25,17) DOWN -> ColdSaltTank (29..30,21..22,14..15)
clearAndPipeLine([[20, 24, 17], [20, 23, 17], [30, 23, 17], [30, 24, 17]], 'glass', 'cold_hx');
addPipeConn(20, 24, 17, 'up', 'glass', 'cold_hx');
addPipeConn(30, 24, 17, 'up', 'glass', 'cold_hx');
addPipeConn(30, 23, 17, 'north', 'glass', 'cold_hx');
pump(30, 23, 16, 'north', 'cold_hx');
pipe(30, 23, 15, ['south', 'down'], 'glass', 'cold_hx');

// Cold salt drop -> BOTH Spray Nozzles (28,8,13 west & 22,8,13 east), all legs <= 13 blocks!
clear(29, 8, 13); clear(21, 8, 13);
pump(31, 22, 14, 'east', 'cold_drop_a');
pipeLine([[32, 22, 14], [32, 22, 13], [32, 13, 13]], 'glass', 'cold_drop_a');
addPipeConn(32, 22, 14, 'west', 'glass', 'cold_drop_a');
addPipeConn(32, 13, 13, 'down', 'glass', 'cold_drop_a');
tankBox(32, 12, 13, 32, 12, 13);
pump(32, 11, 13, 'down', 'cold_drop_b');
pipeLine([[32, 10, 13], [32, 8, 13], [29, 8, 13]], 'glass', 'cold_drop_b');
addPipeConn(32, 10, 13, 'up', 'glass', 'cold_drop_b');
addPipeConn(29, 8, 13, 'west', 'glass', 'cold_drop_b');
pipeLine([[32, 8, 14], [32, 8, 18], [26, 8, 18]], 'glass', 'cold_drop_b');
addPipeConn(32, 8, 13, 'south', 'glass', 'cold_drop_b');
addPipeConn(32, 8, 14, 'north', 'glass', 'cold_drop_b');
addPipeConn(26, 8, 18, 'west', 'glass', 'cold_drop_b');
tankBox(25, 8, 18, 25, 8, 18);
pump(24, 8, 18, 'west', 'cold_drop_c');
pipeLine([[23, 8, 18], [20, 8, 18], [20, 8, 13], [21, 8, 13]], 'glass', 'cold_drop_c');
addPipeConn(23, 8, 18, 'east', 'glass', 'cold_drop_c');
addPipeConn(21, 8, 13, 'east', 'glass', 'cold_drop_c');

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
// 2b. DOME EAST APRON: 2x2x3 THERMAL ACCUMULATOR + HP FLASH EXCHANGER + THRESHOLD SWITCH
// =========================================================================
for (let x = 36; x <= 37; x++) for (let y = 25; y <= 27; y++) for (let z = 13; z <= 14; z++) {
    place(x, y, z, 'thermal_accumulator', {}, poolNbt(36, 25, 13, 12));
}
// Create Threshold Switch reading Core Heat % (0..100%) on Thermal Accumulator east face!
place(38, 25, 13, 'create:threshold_switch', { facing: 'west' });

// Superheated salt charge: HotSaltTank (21,21,14) under dome -> ThermalAccumulator UP (36,27,13)
pipe(21, 20, 14, ['up', 'down'], 'glass', 'acc_hot_a');
pipe(21, 19, 14, ['up', 'east'], 'glass', 'acc_hot_a');
pump(22, 19, 14, 'east', 'acc_hot_a');
pipeLine([[23, 19, 14], [34, 19, 14], [35, 19, 14]], 'glass', 'acc_hot_a');
addPipeConn(23, 19, 14, 'west', 'glass', 'acc_hot_a');
addPipeConn(35, 19, 14, 'up', 'glass', 'acc_hot_a');
tankBox(35, 20, 14, 35, 20, 14);
pipe(35, 21, 14, ['down', 'up'], 'glass', 'acc_hot_b');
pump(35, 22, 14, 'up', 'acc_hot_b');
clearAndPipeLine([[35, 23, 14], [35, 28, 14], [35, 28, 13], [36, 28, 13]], 'glass', 'acc_hot_b');
addPipeConn(35, 23, 14, 'down', 'glass', 'acc_hot_b');
addPipeConn(36, 28, 13, 'down', 'glass', 'acc_hot_b');

// Cold salt carrier loop: ColdSaltTank (30,21,14) -> ThermalAccumulator WEST (36,25,14)
pipe(30, 20, 14, ['up', 'east'], 'glass', 'acc_cold_in');
pump(31, 20, 14, 'east', 'acc_cold_in');
clearAndPipeLine([[32, 20, 14], [33, 20, 14], [33, 20, 12], [35, 20, 12], [35, 25, 12], [35, 25, 13]], 'glass', 'acc_cold_in');
addPipeConn(32, 20, 14, 'west', 'glass', 'acc_cold_in');
addPipeConn(35, 25, 13, 'east', 'glass', 'acc_cold_in'); // WEST face of (36,25,13)!

// ThermalAccumulator DOWN (36,25,13) -> cold molten_salt return to ColdSaltTank (30,22,15)
clear(36, 24, 13);
pipe(36, 24, 13, ['up', 'down'], 'glass', 'acc_cold_out');
pump(36, 23, 13, 'down', 'acc_cold_out');
pipeLine([[36, 22, 13], [36, 22, 15], [31, 22, 15]], 'glass', 'acc_cold_out');
addPipeConn(36, 22, 13, 'up', 'glass', 'acc_cold_out');
addPipeConn(31, 22, 15, 'west', 'glass', 'acc_cold_out');

// 1-block HP Flash Exchanger (locked PRESSURIZED_STEAM) fed by ThermalAccumulator SOUTH (36,25,14)!
place(36, 25, 17, 'flash_exchanger', { facing: 'south' }, poolNbt(36, 25, 17, 1, outputModeNbt('PRESSURIZED_STEAM')));
pump(36, 25, 15, 'south', 'acc_dis');
pipe(36, 25, 16, ['north', 'south'], 'glass', 'acc_dis');
// HP Flash Exchanger DOWN -> ColdSaltTank (30,21,15)
clear(36, 24, 17);
pipe(36, 24, 17, ['up', 'down'], 'glass', 'hp_cold');
pump(36, 23, 17, 'down', 'hp_cold');
pipeLine([[36, 22, 17], [36, 22, 16], [31, 22, 16], [31, 21, 16], [30, 21, 16]], 'glass', 'hp_cold');
addPipeConn(36, 22, 17, 'up', 'glass', 'hp_cold');
addPipeConn(30, 21, 16, 'north', 'glass', 'hp_cold');

// =========================================================================
// 3. CENTRAL BUFFER TANKS & WATER SUPPLY
// =========================================================================
// Central WaterTank (2x2x3 = 96,000 mB)
tankBox(13, 25, 17, 14, 27, 18);
// SupercriticalSteamTank (2x2x4 = 128,000 mB — > 6 MC days of 10 Presses!)
tankBox(24, 25, 23, 25, 28, 24);
// PressurizedSteamTank (2x2x3 = 96,000 mB) flush in deck between Mega #0 and Mega #1!
for (let x = 28; x <= 29; x++) for (let z = 34; z <= 35; z++) clear(x, DECK_Y, z);
tankBox(28, 22, 34, 29, 24, 35);
// SteamTank (2x2x3 = 96,000 mB) flush in deck behind Mega #1!
for (let x = 32; x <= 33; x++) for (let z = 34; z <= 35; z++) clear(x, DECK_Y, z);
tankBox(32, 22, 34, 33, 24, 35);
// ExhaustTank (2x2x3 = 96,000 mB) flush in deck between Ind #0 and Vat #1!
for (let x = 20; x <= 21; x++) for (let z = 34; z <= 35; z++) clear(x, DECK_Y, z);
tankBox(20, 22, 34, 21, 24, 35);

// Infinite 2x2 Water pool recessed flush in West Wing deck (x=8..9, z=14..15, y=23)
for (let x = 7; x <= 10; x++) for (let z = 13; z <= 16; z++) {
    place(x, 22, z, 'minecraft:stone_bricks');
    if (x === 7 || x === 10 || z === 13 || z === 16) place(x, 23, z, 'minecraft:stone_bricks');
    else { clear(x, 24, z); place(x, 23, z, 'minecraft:water', { level: 0 }); }
}
pipe(9, 24, 14, ['down', 'up'], 'glass', 'inf_water_main');
pump(9, 25, 14, 'up', 'inf_water_main');
pipeLine([[9, 26, 14], [13, 26, 14], [13, 26, 16]], 'glass', 'inf_water_main');
addPipeConn(9, 26, 14, 'down', 'glass', 'inf_water_main');
addPipeConn(13, 26, 16, 'south', 'glass', 'inf_water_main');

// Water -> Primary HX (20,25,17 west)
pump(15, 25, 17, 'east', 'water_hx_w');
clearAndPipeLine([[16, 25, 17], [19, 25, 17]], 'glass', 'water_hx_w');
addPipeConn(16, 25, 17, 'west', 'glass', 'water_hx_w');
addPipeConn(19, 25, 17, 'east', 'glass', 'water_hx_w');

// Water -> Flash Exchanger 3x2x1 (29,25,17 west) via relay tank at (21,23,18)
clear(14, 24, 18); pipe(14, 24, 18, ['up', 'down'], 'glass', 'water_fx_a');
pipe(14, 23, 18, ['up', 'east'], 'glass', 'water_fx_a');
pump(15, 23, 18, 'east', 'water_fx_a');
pipeLine([[16, 23, 18], [20, 23, 18]], 'glass', 'water_fx_a');
addPipeConn(16, 23, 18, 'west', 'glass', 'water_fx_a');
addPipeConn(20, 23, 18, 'east', 'glass', 'water_fx_a');
tankBox(21, 23, 18, 21, 23, 18);
pump(22, 23, 18, 'east', 'water_fx_b');
clearAndPipeLine([[23, 23, 18], [28, 23, 18], [28, 25, 18], [28, 25, 17]], 'glass', 'water_fx_b');
addPipeConn(23, 23, 18, 'west', 'glass', 'water_fx_b');
addPipeConn(28, 25, 17, 'east', 'glass', 'water_fx_b');

// Supercritical Steam -> Central SupercriticalSteamTank (24..25, 25..28, 23..24)
pump(20, 26, 17, 'up', 'sc_hx_w');
clearAndPipeLine([[20, 27, 17], [24, 27, 17], [24, 27, 22]], 'glass', 'sc_hx_w');
addPipeConn(20, 27, 17, 'down', 'glass', 'sc_hx_w');
addPipeConn(24, 27, 22, 'south', 'glass', 'sc_hx_w');

pump(30, 27, 17, 'up', 'sc_fx_e');
clearAndPipeLine([[30, 28, 17], [25, 28, 17], [25, 28, 22]], 'glass', 'sc_fx_e');
addPipeConn(30, 28, 17, 'down', 'glass', 'sc_fx_e');
addPipeConn(25, 28, 22, 'south', 'glass', 'sc_fx_e');

// =========================================================================
// 4. WEST WING: STAGE 0 DIORAMA + ELECTROLYZERS + SYNTHETIC FUEL AUTOMATION
// =========================================================================
for (let x = 9; x <= 11; x++) for (let z = 7; z <= 8; z++) place(x, 25, z, 'rock_salt');
place(10, 26, 7, 'borehole_casing', { assembled: false, windowed: true, heat_level: 0 });
place(10, 27, 7, 'borehole_casing', { assembled: false, windowed: true, heat_level: 0 });
place(10, 28, 7, 'cavity_dissolver', { axis: 'x' });
tankBox(8, 25, 7, 8, 26, 7);
pipeLine([[8, 27, 7], [8, 28, 7], [9, 28, 7]], 'glass', 'diorama_water');
addPipeConn(8, 27, 7, 'down', 'glass', 'diorama_water');
addPipeConn(9, 28, 7, 'east', 'glass', 'diorama_water');

// Brine Electrolyzer @ (10,27,21)
place(10, 25, 21, 'create:basin', { facing: 'down' });
place(10, 27, 21, 'electrolyzer', { facing: 'east', axis: 'z' });
place(11, 25, 21, 'minecraft:hopper', { facing: 'west', enabled: true });
place(11, 26, 21, 'minecraft:barrel', { facing: 'up', open: false }, barrelNbt('modernindustry:salt'));
pipe(8, 24, 15, ['down', 'up'], 'glass', 'inf_water_chem');
pump(8, 25, 15, 'up', 'inf_water_chem');
pipeLine([[8, 26, 15], [8, 26, 19], [10, 26, 19], [10, 26, 20], [10, 25, 20]], 'glass', 'inf_water_chem');
addPipeConn(8, 26, 15, 'down', 'glass', 'inf_water_chem');
addPipeConn(10, 25, 20, 'south', 'glass', 'inf_water_chem');
pipeLine([[9, 26, 20], [9, 26, 25], [9, 25, 25], [10, 25, 25]], 'glass', 'inf_water_chem');
addPipeConn(9, 26, 19, 'south', 'glass', 'inf_water_chem');
addPipeConn(9, 26, 20, 'north', 'glass', 'inf_water_chem');
addPipeConn(10, 25, 25, 'south', 'glass', 'inf_water_chem');

tankBox(8, 25, 21, 8, 27, 21);   // H2 #1
tankBox(13, 25, 21, 13, 27, 21); // Cl2
pump(9, 27, 21, 'west', 'h2_brine');
pump(11, 27, 21, 'east', 'cl2_brine');
pipe(12, 27, 21, ['west', 'east'], 'glass', 'cl2_brine');

// Water Electrolyzer @ (10,27,26)
place(10, 25, 26, 'create:basin', { facing: 'down' });
place(10, 27, 26, 'electrolyzer', { facing: 'east', axis: 'z' });
tankBox(8, 25, 26, 8, 27, 26);   // H2 #2
tankBox(13, 25, 26, 13, 27, 26); // O2
pump(9, 27, 26, 'west', 'h2_water');
pump(11, 27, 26, 'east', 'o2_water');
pipe(12, 27, 26, ['west', 'east'], 'glass', 'o2_water');
pump(8, 27, 22, 'south', 'h2_link');
pipeLine([[8, 27, 23], [8, 27, 25]], 'glass', 'h2_link');
addPipeConn(8, 27, 23, 'north', 'glass', 'h2_link');
addPipeConn(8, 27, 25, 'south', 'glass', 'h2_link');

// Volatile Electrolyte Heated Mixer @ (10,27,32)
place(10, 24, 32, 'fuel_burner', { blaze: 'none' }, null, true);
place(10, 25, 32, 'create:basin', { facing: 'down' });
place(10, 27, 32, 'create:mechanical_mixer', {});
place(11, 25, 32, 'minecraft:hopper', { facing: 'west', enabled: true });
place(11, 26, 32, 'minecraft:barrel', { facing: 'up', open: false }, barrelNbt('minecraft:coal'));
smartPipe(10, 25, 22, 'z', 'modernindustry:caustic_solution_bucket');
pump(10, 25, 23, 'south', 'caustic_line');
pipe(10, 25, 24, ['north', 'west'], 'glass', 'caustic_line');
pipe(9, 25, 24, ['east', 'down'], 'glass', 'caustic_line');
clearAndPipeLine([[9, 24, 24], [9, 24, 31], [9, 25, 31], [10, 25, 31]], 'glass', 'caustic_line');
addPipeConn(9, 24, 24, 'up', 'glass', 'caustic_line');
addPipeConn(10, 25, 31, 'south', 'glass', 'caustic_line');
pump(8, 25, 27, 'south', 'h2_mix');
pipeLine([[8, 25, 28], [8, 25, 32], [9, 25, 32]], 'glass', 'h2_mix');
addPipeConn(8, 25, 28, 'north', 'glass', 'h2_mix');
addPipeConn(9, 25, 32, 'east', 'glass', 'h2_mix');

// Reaction Vat #2 (Synthetic Fuel Condenser): 3x2 @ (9..11, 25, 37..38) + 1 FROST fan (10,25,40)
for (let x = 9; x <= 11; x++) for (let z = 37; z <= 38; z++) {
    place(x, 25, z, 'reaction_vat', { north: z === 37, south: z === 38, west: x === 9, east: x === 11 });
}
place(10, 25, 40, 'create:encased_fan', { facing: 'north' });
place(10, 24, 39, 'minecraft:packed_ice', {}, null, true);

smartPipe(10, 25, 33, 'z', 'modernindustry:volatile_electrolyte_bucket');
pump(10, 25, 34, 'south', 'vol_to_vat');
pipeLine([[10, 25, 35], [10, 25, 36]], 'glass', 'vol_to_vat');
addPipeConn(10, 25, 35, 'north', 'glass', 'vol_to_vat');
addPipeConn(10, 25, 36, 'south', 'glass', 'vol_to_vat');

tankBox(13, 25, 37, 14, 27, 38); // SynFuelTank (96,000 mB)
smartPipe(11, 26, 37, 'y', 'modernindustry:synthetic_fuel_bucket');
pipe(11, 27, 37, ['down', 'east'], 'glass', 'synfuel_out');
pump(12, 27, 37, 'east', 'synfuel_out');

clear(13, 24, 37);
pipe(13, 24, 37, ['up', 'down'], 'glass', 'syn_dist');
pipeLine([[13, 23, 37], [13, 23, 32], [10, 23, 32]], 'glass', 'syn_dist');
addPipeConn(13, 23, 37, 'up', 'glass', 'syn_dist');
addPipeConn(10, 23, 32, 'up', 'glass', 'syn_dist');
pump(11, 23, 32, 'west', 'syn_dist');

pump(14, 25, 36, 'north', 'syn_eng');
pipeLine([[14, 25, 35], [16, 25, 35], [16, 25, 32]], 'glass', 'syn_eng');
addPipeConn(14, 25, 35, 'south', 'glass', 'syn_eng');
addPipeConn(16, 25, 32, 'north', 'glass', 'syn_eng'); // into FuelEngine (16,25,31)

// O2 boost -> Volatile Mixer Fuel Burner (10,24,32)
clear(13, 24, 26); pipe(13, 24, 26, ['up', 'down'], 'glass', 'o2_mix');
pipe(13, 23, 26, ['up', 'south'], 'glass', 'o2_mix');
clearAndPipeLine([[13, 23, 27], [13, 23, 29], [9, 23, 29], [9, 23, 32], [9, 24, 32]], 'glass', 'o2_mix');
addPipeConn(13, 23, 27, 'north', 'glass', 'o2_mix');
addPipeConn(9, 24, 32, 'east', 'glass', 'o2_mix');
pump(9, 23, 31, 'south', 'o2_mix');

// O2 boost -> East Wing Fuel Burners (Boiler 42,24,20 & Steam Mixer 42,24,28)
pump(14, 25, 26, 'east', 'o2_east_a');
clearAndPipeLine([[15, 25, 26], [15, 22, 26], [24, 22, 26]], 'glass', 'o2_east_a');
addPipeConn(15, 25, 26, 'west', 'glass', 'o2_east_a');
addPipeConn(24, 22, 26, 'east', 'glass', 'o2_east_a');
tankBox(25, 22, 26, 25, 22, 26);
pump(26, 22, 26, 'east', 'o2_east_b');
pipeLine([[27, 22, 26], [39, 22, 26]], 'glass', 'o2_east_b');
addPipeConn(27, 22, 26, 'west', 'glass', 'o2_east_b');
addPipeConn(39, 22, 26, 'east', 'glass', 'o2_east_b');
tankBox(40, 22, 26, 40, 22, 26);
pump(40, 22, 25, 'north', 'o2_east_blr');
clearAndPipeLine([[40, 22, 24], [40, 22, 20], [40, 24, 20], [41, 24, 20]], 'glass', 'o2_east_blr');
addPipeConn(40, 22, 24, 'south', 'glass', 'o2_east_blr');
addPipeConn(41, 24, 20, 'east', 'glass', 'o2_east_blr');
pipe(40, 23, 26, ['down', 'south'], 'glass', 'o2_east_stm');
clearAndPipeLine([[40, 23, 28], [40, 24, 28], [41, 24, 28]], 'glass', 'o2_east_stm');
pump(40, 23, 27, 'south', 'o2_east_stm');
addPipeConn(40, 23, 28, 'north', 'glass', 'o2_east_stm');
addPipeConn(41, 24, 28, 'east', 'glass', 'o2_east_stm');

// =========================================================================
// 5. NORTH-EAST WING: SEETHING 2x2x2 STEAM BOILER + STEAM MIXER + EAST WATER POOL
// =========================================================================
place(42, 24, 20, 'fuel_burner', { blaze: 'none' }, null, true);
tankBox(41, 25, 19, 42, 26, 20);
place(41, 27, 19, 'create:steam_whistle', { facing: 'north', wall: false, size: 'medium', powered: false });
place(42, 25, 21, 'industrial_turbine', { facing: 'south' });
place(42, 25, 22, 'create:shaft', { axis: 'z', waterlogged: false });
place(42, 25, 23, 'create:speedometer', { axis: 'z' });
place(42, 25, 24, 'create:stressometer', { axis: 'z' });

place(42, 24, 28, 'fuel_burner', { blaze: 'none' }, null, true);
place(42, 25, 28, 'create:basin', { facing: 'down' });
place(42, 27, 28, 'create:mechanical_mixer', {});
tankBox(42, 25, 32, 42, 27, 32);
smartPipe(42, 25, 29, 'z', 'modernindustry:steam_bucket');
pump(42, 25, 30, 'south', 'aux_steam');
pipe(42, 25, 31, ['north', 'south'], 'glass', 'aux_steam');

// Dedicated 2x2 infinite Water pool on East Wing (45..46, 23, 20..21)
for (let x = 44; x <= 47; x++) for (let z = 19; z <= 22; z++) {
    place(x, 22, z, 'minecraft:stone_bricks');
    if (x === 44 || x === 47 || z === 19 || z === 22) place(x, 23, z, 'minecraft:stone_bricks');
    else { clear(x, 24, z); place(x, 23, z, 'minecraft:water', { level: 0 }); }
}
pipe(45, 24, 20, ['down', 'up'], 'glass', 'inf_water_e');
pump(45, 25, 20, 'up', 'inf_water_e');
pipeLine([[45, 26, 20], [43, 26, 20]], 'glass', 'inf_water_e');
addPipeConn(45, 26, 20, 'down', 'glass', 'inf_water_e');
addPipeConn(43, 26, 20, 'west', 'glass', 'inf_water_e');

pipe(45, 24, 21, ['down', 'up'], 'glass', 'inf_water_e2');
pump(45, 25, 21, 'up', 'inf_water_e2');
pipeLine([[45, 26, 21], [45, 26, 28], [43, 26, 28], [43, 25, 28]], 'glass', 'inf_water_e2');
addPipeConn(45, 26, 21, 'down', 'glass', 'inf_water_e2');
addPipeConn(43, 25, 28, 'west', 'glass', 'inf_water_e2');

// Water -> HP Flash Exchanger (36,25,17 east) from East Water Pool (46,23,20)!
pipe(46, 24, 20, ['down', 'up'], 'glass', 'inf_water_hpfx');
pump(46, 25, 20, 'up', 'inf_water_hpfx');
pipeLine([[46, 26, 20], [46, 26, 17], [37, 26, 17], [37, 25, 17]], 'glass', 'inf_water_hpfx');
addPipeConn(46, 26, 20, 'down', 'glass', 'inf_water_hpfx');
addPipeConn(37, 25, 17, 'west', 'glass', 'inf_water_hpfx');

// Pressurized Steam from HP Flash Exchanger (36,25,17) UP -> PressurizedSteamTank (29,24,34) via relay tank!
pump(36, 26, 17, 'up', 'hpfx_out_a');
pipeLine([[36, 27, 17], [36, 27, 26]], 'glass', 'hpfx_out_a');
addPipeConn(36, 27, 17, 'down', 'glass', 'hpfx_out_a');
addPipeConn(36, 27, 26, 'south', 'glass', 'hpfx_out_a');
tankBox(36, 27, 27, 36, 27, 27);
clearAndPipeLine([[36, 26, 27], [36, 21, 27], [36, 21, 30]], 'glass', 'hpfx_out_b');
addPipeConn(36, 26, 27, 'up', 'glass', 'hpfx_out_b');
addPipeConn(36, 21, 30, 'south', 'glass', 'hpfx_out_b');
pump(36, 21, 31, 'south', 'hpfx_out_b');
clearAndPipeLine([[36, 21, 32], [36, 21, 34], [29, 21, 34]], 'glass', 'hpfx_out_b');
addPipeConn(36, 21, 32, 'north', 'glass', 'hpfx_out_b');
addPipeConn(29, 21, 34, 'up', 'glass', 'hpfx_out_b');

// SynFuel -> East Wing Fuel Burners (42,24,28 & 42,24,20)
clear(14, 24, 38);
pipeLine([[14, 24, 38], [14, 21, 38], [25, 21, 38]], 'glass', 'syn_east_a');
addPipeConn(14, 24, 38, 'up', 'glass', 'syn_east_a');
addPipeConn(25, 21, 38, 'east', 'glass', 'syn_east_a');
tankBox(26, 21, 38, 26, 21, 38);
pump(16, 21, 38, 'east', 'syn_east_a');
pipeLine([[27, 21, 38], [39, 21, 38]], 'glass', 'syn_east_b');
addPipeConn(27, 21, 38, 'west', 'glass', 'syn_east_b');
addPipeConn(39, 21, 38, 'east', 'glass', 'syn_east_b');
pump(28, 21, 38, 'east', 'syn_east_b');
tankBox(40, 21, 38, 40, 21, 38);
pipeLine([[40, 22, 38], [40, 22, 28], [42, 22, 28], [42, 23, 28]], 'glass', 'syn_east_c');
addPipeConn(40, 22, 38, 'down', 'glass', 'syn_east_c');
addPipeConn(42, 23, 28, 'up', 'glass', 'syn_east_c');
pump(40, 22, 37, 'north', 'syn_east_c');
tankBox(42, 22, 27, 42, 22, 27);
addPipeConn(42, 22, 28, 'north', 'glass', 'syn_east_c');
pipeLine([[42, 22, 26], [42, 22, 20], [42, 23, 20]], 'glass', 'syn_east_d');
addPipeConn(42, 22, 26, 'south', 'glass', 'syn_east_d');
addPipeConn(42, 23, 20, 'up', 'glass', 'syn_east_d');
pump(42, 22, 25, 'north', 'syn_east_d');

// =========================================================================
// 6. CENTER SOUTH: HERO 3-TIER COMPOUND TURBINE HALL + CONDENSER POOLS
// =========================================================================
// 6a. Mega Steam Turbine #0 (3-stage compound! 524,288 SU @ 64 RPM, SC -> Pressurized Steam)
for (let s = 0; s < 3; s++) {
    const rz = 30 + s;
    for (let dx = -2; dx <= 2; dx++) for (let dy = -2; dy <= 2; dy++) {
        if (Math.abs(dx) === 2 || Math.abs(dy) === 2) place(25 + dx, 28 + dy, rz, 'mega_turbine_casing');
    }
    if (s === 0) place(25, 28, rz, 'mega_turbine', { facing: 'north' });
    else place(25, 28, rz, 'mega_turbine_shaft', { axis: 'z' });
}
place(25, 28, 29, 'mega_turbine_shaft', { axis: 'z' });

pipeLine([[25, 29, 24], [25, 31, 24], [25, 31, 28]], 'glass', 'mega0_steam');
addPipeConn(25, 29, 24, 'down', 'glass', 'mega0_steam');
addPipeConn(25, 31, 28, 'south', 'glass', 'mega0_steam');
pump(25, 31, 29, 'south', 'mega0_steam');
pipe(25, 31, 30, ['north', 'down'], 'glass', 'mega0_steam');

// Mega #0 DOWN (pressurized_steam!) -> PressurizedSteamTank (28..29, 22..24, 34..35)
pump(25, 25, 30, 'down', 'mega0_exh');
clearAndPipeLine([[25, 24, 30], [25, 24, 34], [27, 24, 34]], 'glass', 'mega0_exh');
addPipeConn(25, 24, 30, 'up', 'glass', 'mega0_exh');
addPipeConn(27, 24, 34, 'east', 'glass', 'mega0_exh');

// 6b. Mega Steam Turbine #1 (Stage 2, 131,072 SU @ 64 RPM, Pressurized Steam -> Steam) @ (33,28,30)
for (let dx = -2; dx <= 2; dx++) for (let dy = -2; dy <= 2; dy++) {
    if (Math.abs(dx) === 2 || Math.abs(dy) === 2) place(33 + dx, 28 + dy, 30, 'mega_turbine_casing');
}
place(33, 28, 30, 'mega_turbine', { facing: 'north' });
place(33, 28, 29, 'mega_turbine_shaft', { axis: 'z' });
// Intake UP (33,30,30) <- PressurizedSteamTank (29,24,34)
pipe(29, 25, 34, ['down', 'up'], 'glass', 'mega1_in');
pipeLine([[29, 26, 34], [29, 31, 34], [29, 31, 30], [32, 31, 30]], 'glass', 'mega1_in');
addPipeConn(29, 26, 34, 'down', 'glass', 'mega1_in');
addPipeConn(32, 31, 30, 'east', 'glass', 'mega1_in');
pipe(33, 31, 30, ['west', 'down'], 'glass', 'mega1_in');
pump(29, 31, 32, 'north', 'mega1_in');

// Mega #1 DOWN (ordinary steam!) -> SteamTank (32..33, 22..24, 34..35)
pump(33, 25, 30, 'down', 'mega1_exh');
clearAndPipeLine([[33, 24, 30], [33, 24, 33]], 'glass', 'mega1_exh');
addPipeConn(33, 24, 30, 'up', 'glass', 'mega1_exh');
addPipeConn(33, 24, 33, 'south', 'glass', 'mega1_exh');

// 6c. Ind #0 (West starter backup, 2,560 SU @ 32 RPM) @ (19,26,30) facing north
place(19, 26, 30, 'industrial_turbine', { facing: 'north' });
place(19, 26, 29, 'create:shaft', { axis: 'z', waterlogged: false });
// Feed Ind #0 ordinary steam from SteamTank (32,22,35) under-deck at y=20 -> relay tank (18,20..21,30) -> TOP (19,27,30)
pipeLine([[32, 21, 35], [32, 21, 37], [32, 20, 37], [26, 20, 37]], 'glass', 'ind_steam_0');
addPipeConn(32, 21, 35, 'up', 'glass', 'ind_steam_0');
addPipeConn(26, 20, 37, 'west', 'glass', 'ind_steam_0');
pump(25, 20, 37, 'west', 'ind_steam_0');
pipeLine([[24, 20, 37], [19, 20, 37], [19, 20, 31], [18, 20, 31]], 'glass', 'ind_steam_0');
addPipeConn(24, 20, 37, 'east', 'glass', 'ind_steam_0');
addPipeConn(18, 20, 31, 'north', 'glass', 'ind_steam_0');
tankBox(18, 20, 30, 18, 21, 30);
pipe(18, 22, 30, ['down', 'up'], 'glass', 'ind_steam_0b');
pump(18, 23, 30, 'up', 'ind_steam_0b');
clearAndPipeLine([[18, 24, 30], [18, 27, 30], [19, 27, 30]], 'glass', 'ind_steam_0b');
addPipeConn(18, 24, 30, 'down', 'glass', 'ind_steam_0b');
addPipeConn(19, 27, 30, 'down', 'glass', 'ind_steam_0b');

// Ind #0 DOWN (spent_steam!) -> ExhaustTank (20..21, 22..24, 34..35)
clear(19, 24, 30);
pipe(19, 25, 30, ['up', 'down'], 'glass', 'ind_exh_0');
pipe(19, 24, 30, ['up', 'down'], 'glass', 'ind_exh_0');
pipeLine([[19, 23, 30], [19, 23, 32]], 'glass', 'ind_exh_0');
addPipeConn(19, 23, 30, 'up', 'glass', 'ind_exh_0');
addPipeConn(19, 23, 32, 'south', 'glass', 'ind_exh_0');
pump(19, 23, 33, 'south', 'ind_exh_0');
pipe(19, 23, 34, ['north', 'east'], 'glass', 'ind_exh_0');

// 6d. Reaction Vat #1 (4x3, Spent Steam -> Water, FROST) @ (23..26, 25, 38..40) + 4 fans
for (let x = 23; x <= 26; x++) for (let z = 38; z <= 40; z++) {
    place(x, 25, z, 'reaction_vat', { north: z === 38, south: z === 40, west: x === 23, east: x === 26 });
}
place(21, 25, 39, 'create:encased_fan', { facing: 'east' });
place(22, 24, 39, 'minecraft:packed_ice', {}, null, true);
place(28, 25, 39, 'create:encased_fan', { facing: 'west' });
place(27, 24, 39, 'minecraft:packed_ice', {}, null, true);
for (const fx of [24, 25]) {
    place(fx, 25, 42, 'create:encased_fan', { facing: 'north' });
    place(fx, 24, 41, 'minecraft:packed_ice', {}, null, true);
}
pump(21, 23, 36, 'south', 'exh_vat');
clear(23, 24, 38);
pipeLine([[21, 23, 37], [23, 23, 37], [23, 23, 38], [23, 24, 38]], 'glass', 'exh_vat');
addPipeConn(21, 23, 37, 'north', 'glass', 'exh_vat');
addPipeConn(23, 24, 38, 'up', 'glass', 'exh_vat');

// Reaction Vat #3 (2x2, excess ordinary Steam -> Water, FROST) @ (32..33, 25, 38..39)
for (let x = 32; x <= 33; x++) for (let z = 38; z <= 39; z++) {
    place(x, 25, z, 'reaction_vat', { north: z === 38, south: z === 39, west: x === 32, east: x === 33 });
}
place(32, 25, 41, 'create:encased_fan', { facing: 'north' });
place(32, 24, 40, 'minecraft:packed_ice', {}, null, true);
pump(33, 23, 36, 'south', 'stm_vat3');
clear(33, 24, 38);
pipeLine([[33, 23, 37], [33, 23, 38], [33, 24, 38]], 'glass', 'stm_vat3');
addPipeConn(33, 23, 37, 'north', 'glass', 'stm_vat3');
addPipeConn(33, 24, 38, 'up', 'glass', 'stm_vat3');

// Water return from Vat #1 (24,25,38) -> Smart Fluid Pipe (water) -> Central WaterTank (13,25,18)
clear(24, 24, 38);
smartPipe(24, 24, 38, 'y', 'minecraft:water_bucket');
pipe(24, 23, 38, ['up', 'down'], 'glass', 'wret_a');
pipeLine([[24, 22, 38], [24, 22, 36], [18, 22, 36], [17, 22, 36]], 'glass', 'wret_a');
addPipeConn(24, 22, 38, 'up', 'glass', 'wret_a');
addPipeConn(17, 22, 36, 'up', 'glass', 'wret_a');
tankBox(17, 23, 36, 17, 23, 36);
pump(19, 22, 36, 'west', 'wret_a');
pump(17, 23, 35, 'north', 'wret_b');
pipeLine([[17, 23, 34], [17, 23, 24]], 'glass', 'wret_b');
addPipeConn(17, 23, 34, 'south', 'glass', 'wret_b');
addPipeConn(17, 23, 24, 'north', 'glass', 'wret_b');
tankBox(17, 23, 23, 17, 23, 23);
pump(16, 23, 23, 'west', 'wret_c');
pipeLine([[15, 23, 23], [14, 23, 23], [14, 23, 19], [13, 23, 19], [13, 23, 18]], 'glass', 'wret_c');
addPipeConn(15, 23, 23, 'east', 'glass', 'wret_c');
addPipeConn(13, 23, 18, 'up', 'glass', 'wret_c');
clear(13, 24, 18); pipe(13, 24, 18, ['down', 'up'], 'glass', 'wret_c');

// =========================================================================
// 7. SOUTH-EAST WING: PACER 2.1 PHASE 3 BYPRODUCTS & HELIUM-3 PROCESSING
// =========================================================================
// 7a. Centrifuge #1: vent_gas cracking (500 vent_gas + 250 water -> 75 he3 + 250 H2 + 50% irradiated_ash)
place(40, 25, 40, 'create:basin', { facing: 'down' });
place(40, 27, 40, 'centrifuge', { facing: 'north', axis: 'x' });
// Extract 50% irradiated_ash coproduct downward so Centrifuge #1 cannot stall on a full Basin item slot.
place(40, 24, 40, 'minecraft:hopper', { facing: 'down', enabled: true }, null, true);
place(40, 23, 40, 'minecraft:barrel', { facing: 'up', open: false }, null, true);
tankBox(43, 25, 40, 43, 27, 40); // He3Tank (24,000 mB)
tankBox(40, 25, 37, 40, 27, 37); // H2Tank_E (24,000 mB)
smartPipe(41, 25, 40, 'x', 'modernindustry:helium_3_bucket');
pump(42, 25, 40, 'east', 'he3_crack');
smartPipe(40, 25, 39, 'z', 'modernindustry:hydrogen_bucket');
pump(40, 25, 38, 'north', 'h2_crack');

// Vent gas pipe from Dome roof VentGasTank (25,34,11) -> east -> relay -> Centrifuge #1 Basin
pipe(26, 34, 11, ['west', 'east'], 'glass', 'vg_c1_a');
pump(27, 34, 11, 'east', 'vg_c1_a');
pipeLine([[28, 34, 11], [39, 34, 11]], 'glass', 'vg_c1_a');
addPipeConn(28, 34, 11, 'west', 'glass', 'vg_c1_a');
addPipeConn(39, 34, 11, 'down', 'glass', 'vg_c1_a');
tankBox(39, 33, 11, 39, 33, 11);
pump(39, 32, 11, 'down', 'vg_c1_b');
pipeLine([[39, 31, 11], [39, 31, 24]], 'glass', 'vg_c1_b');
addPipeConn(39, 31, 11, 'up', 'glass', 'vg_c1_b');
addPipeConn(39, 31, 24, 'south', 'glass', 'vg_c1_b');
tankBox(39, 31, 25, 39, 31, 25);
pump(39, 31, 26, 'south', 'vg_c1_c');
pipeLine([[39, 31, 27], [39, 31, 39]], 'glass', 'vg_c1_c');
addPipeConn(39, 31, 27, 'north', 'glass', 'vg_c1_c');
addPipeConn(39, 31, 39, 'south', 'glass', 'vg_c1_c');
tankBox(39, 31, 40, 39, 31, 40);
pump(39, 30, 40, 'down', 'vg_c1_d');
pipeLine([[39, 29, 40], [39, 25, 40]], 'glass', 'vg_c1_d');
addPipeConn(39, 29, 40, 'up', 'glass', 'vg_c1_d');
addPipeConn(39, 25, 40, 'east', 'glass', 'vg_c1_d');

// 7b. Centrifuge #2: irradiated_salt washing (1 irradiated_salt + 500 water -> 1 salt + 20% crystal + 250 heavy_water)
place(40, 25, 45, 'create:basin', { facing: 'down' });
place(40, 27, 45, 'centrifuge', { facing: 'north', axis: 'x' });
place(39, 25, 45, 'minecraft:hopper', { facing: 'east', enabled: true });
place(39, 26, 45, 'minecraft:barrel', { facing: 'up', open: false }, barrelNbt('modernindustry:irradiated_salt'));
tankBox(43, 25, 45, 43, 27, 45); // HeavyWaterTank (24,000 mB)
smartPipe(41, 25, 45, 'x', 'modernindustry:heavy_water_bucket');
pump(42, 25, 45, 'east', 'hw_out');

// Water feed from East Water Pool (46,23,21) via relay tank at (46,23,35) -> Centrifuge #1 (40,25,40) & #2 (40,25,45)
pipe(46, 24, 21, ['down', 'up'], 'glass', 'inf_water_p3a');
pipe(46, 25, 21, ['down', 'up'], 'glass', 'inf_water_p3a');
pipe(46, 26, 21, ['down', 'up'], 'glass', 'inf_water_p3a');
pipe(46, 27, 21, ['down', 'south'], 'glass', 'inf_water_p3a');
pump(46, 27, 22, 'south', 'inf_water_p3a');
pipeLine([[46, 27, 23], [46, 27, 34]], 'glass', 'inf_water_p3a');
addPipeConn(46, 27, 23, 'north', 'glass', 'inf_water_p3a');
addPipeConn(46, 27, 34, 'down', 'glass', 'inf_water_p3a');
tankBox(46, 26, 34, 46, 26, 34);
clear(46, 24, 34);
pipe(46, 25, 34, ['up', 'down'], 'glass', 'inf_water_p3b');
pipe(46, 24, 34, ['up', 'down'], 'glass', 'inf_water_p3b');
pump(46, 23, 34, 'south', 'inf_water_p3b');
// Wait — pump facing south connects north/south; fix cleanly at (46,23,34) -> pipe south!
pumps.pop(); clear(46, 23, 34);
clearAndPipeLine([[46, 23, 34], [46, 23, 38]], 'glass', 'inf_water_p3b');
addPipeConn(46, 23, 34, 'up', 'glass', 'inf_water_p3b');
addPipeConn(46, 23, 38, 'south', 'glass', 'inf_water_p3b');
pump(46, 23, 39, 'south', 'inf_water_p3b');
clearAndPipeLine([[46, 23, 40], [46, 23, 41], [40, 23, 41], [40, 24, 41], [40, 25, 41]], 'glass', 'inf_water_p3b');
addPipeConn(46, 23, 40, 'north', 'glass', 'inf_water_p3b');
addPipeConn(40, 25, 41, 'north', 'glass', 'inf_water_p3b');
clearAndPipeLine([[40, 23, 42], [40, 23, 44], [40, 24, 44], [40, 25, 44]], 'glass', 'inf_water_p3b');
addPipeConn(40, 23, 41, 'south', 'glass', 'inf_water_p3b');
addPipeConn(40, 23, 42, 'north', 'glass', 'inf_water_p3b');
addPipeConn(40, 25, 44, 'south', 'glass', 'inf_water_p3b');

// 7c. Heavy Water Electrolyzer @ (46,27,45) -> Basin (46,25,45) fed from HeavyWaterTank (43,25,45)
place(46, 25, 45, 'create:basin', { facing: 'down' });
place(46, 27, 45, 'electrolyzer', { facing: 'east', axis: 'z' });
pump(44, 25, 45, 'east', 'hw_elec');
pipe(45, 25, 45, ['west', 'east'], 'glass', 'hw_elec');
tankBox(48, 25, 45, 48, 27, 45); // O2 from heavy water
pump(47, 27, 45, 'east', 'hw_o2');

// 7d. Electrorefining Cell @ (46,27,40) -> Basin (46,25,40), stocked irradiated_ash Barrel!
place(46, 25, 40, 'create:basin', { facing: 'down' });
place(46, 27, 40, 'electrorefining_cell', { facing: 'north', axis: 'x' });
place(46, 25, 39, 'minecraft:hopper', { facing: 'south', enabled: true });
place(46, 26, 39, 'minecraft:barrel', { facing: 'up', open: false }, barrelNbt('modernindustry:irradiated_ash'));
tankBox(48, 25, 40, 48, 27, 40); // Caustic buffer tank (prime with caustic_solution)
pump(47, 25, 40, 'west', 'ash_caustic');

// 7e. Helium-3 shielded Hydraulic Press @ (50,27,42) -> Depot (50,25,42), raw_iron -> 2 iron ingots!
place(50, 25, 42, 'create:depot', {});
place(50, 27, 42, 'hydraulic_press', { facing: 'north', axis: 'x' });
place(50, 25, 41, 'minecraft:hopper', { facing: 'south', enabled: true });
place(50, 26, 41, 'minecraft:barrel', { facing: 'up', open: false }, barrelNbt('minecraft:raw_iron'));
// He-3 pipe from He3Tank (43,27,40) -> Hydraulic Press (50,27,42) north/west!
pump(44, 27, 40, 'east', 'he3_press');
pipeLine([[45, 27, 40], [45, 28, 40], [45, 28, 42], [49, 28, 42], [49, 27, 42]], 'glass', 'he3_press');
addPipeConn(45, 27, 40, 'west', 'glass', 'he3_press');
addPipeConn(49, 27, 42, 'east', 'glass', 'he3_press');

// =========================================================================
// 8. KINETIC NETWORKS (100% UNDER-DECK y=15..20, ZERO SHAFTS OUTSIDE RIM!)
// =========================================================================
const KIN_IDS = new Set([
    'create:shaft', 'create:gearbox', 'create:cogwheel', 'create:large_cogwheel',
    'create:encased_chain_drive', 'create:mechanical_pump', 'create:fluid_valve',
    'create:gearshift', 'create:clutch', 'create:encased_fan', 'create:speedometer', 'create:stressometer',
    'create:mechanical_mixer', 'modernindustry:electrolyzer', 'modernindustry:gas_scrubber',
    'modernindustry:mega_turbine', 'modernindustry:mega_turbine_shaft',
    'modernindustry:industrial_turbine', 'modernindustry:fuel_engine', 'modernindustry:cavity_dissolver',
    'modernindustry:centrifuge', 'modernindustry:electrorefining_cell', 'modernindustry:hydraulic_press',
]);
const kinGroup = new Map();
const spineCells = new Set();
const reserved = new Set();

// Protect Mega #0 (3 rings!) & Mega #1 interior 3x3 air rings, sightlines, sump cutaway, doors, water pools
for (let s = 0; s < 3; s++) for (let dx = -1; dx <= 1; dx++) for (let dy = -1; dy <= 1; dy++) {
    if (dx === 0 && dy === 0) continue;
    reserved.add(keyOf(25 + dx, 28 + dy, 30 + s));
}
for (let dx = -1; dx <= 1; dx++) for (let dy = -1; dy <= 1; dy++) {
    if (dx === 0 && dy === 0) continue;
    reserved.add(keyOf(33 + dx, 28 + dy, 30));
}
for (let x = 24; x <= 26; x++) for (let y = 25; y <= 28; y++) reserved.add(keyOf(x, y, 12));
for (let x = 8; x <= 12; x++) for (let z = 6; z <= 9; z++) for (let y = 25; y <= 29; y++) reserved.add(keyOf(x, y, z));
for (let x = 15; x <= 19; x++) for (let y = 25; y <= 27; y++) for (let z = 14; z <= 16; z++) reserved.add(keyOf(x, y, z));
for (let x = 7; x <= 10; x++) for (let z = 13; z <= 16; z++) for (let y = 22; y <= 24; y++) reserved.add(keyOf(x, y, z));
for (let x = 44; x <= 47; x++) for (let z = 19; z <= 22; z++) for (let y = 22; y <= 24; y++) reserved.add(keyOf(x, y, z));
for (let x = 23; x <= 27; x++) for (let y = 1; y <= 4; y++) for (let z = 11; z <= 15; z++) reserved.add(keyOf(x, y, z)); // sump hopper/barrel
// Protect 1-block open working gaps (y=26) below every overhead machine and Basin/Depot so shafts never clip through.
for (const [gx, gy, gz] of [
    [10, 26, 21], [10, 26, 26], [10, 26, 32], [42, 26, 28],
    [40, 26, 40], [40, 26, 45], [46, 26, 45], [46, 26, 40], [50, 26, 42],
]) reserved.add(keyOf(gx, gy, gz));
// Protect Centrifuge #1 ash extraction hopper/barrel and ColdSaltTank priority-return Threshold Switch + Link.
reserved.add(keyOf(40, 24, 40)); reserved.add(keyOf(40, 23, 40));
reserved.add(keyOf(28, 21, 14)); reserved.add(keyOf(27, 21, 14));

function kinPlace(x, y, z, id, props, group, allowReplace = false) {
    place(x, y, z, id, props, null, allowReplace);
    kinGroup.set(keyOf(x, y, z), group);
}

function blockConnectsToward(b, d) {
    if (!b) return false;
    const ax = DIR_AXIS[d];
    if (b.id === 'create:shaft' || b.id === 'create:cogwheel' || b.id === 'create:large_cogwheel'
        || b.id === 'create:encased_chain_drive' || b.id === 'create:gearshift' || b.id === 'create:clutch'
        || b.id === 'create:speedometer' || b.id === 'create:stressometer'
        || b.id === 'modernindustry:mega_turbine_shaft' || b.id === 'modernindustry:electrolyzer'
        || b.id === 'modernindustry:centrifuge' || b.id === 'modernindustry:electrorefining_cell'
        || b.id === 'modernindustry:hydraulic_press') return b.props.axis === ax;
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
    if (!inBounds(x, y, z) || x < 3 || x > 51 || z < 3 || z > 50 || y < 1 || y > 36) return false;
    if (reserved.has(keyOf(x, y, z))) return false;
    if (x >= 21 && x <= 29 && y >= 2 && y <= 10 && z >= 9 && z <= 17) return false;
    if (x >= 22 && x <= 27 && y >= 24 && y <= 27 && z >= 38 && z <= 41) return false; // vat #1 air & ice
    if (x >= 9 && x <= 11 && y >= 24 && y <= 27 && z >= 37 && z <= 39) return false;   // vat #2 air & ice
    if (x >= 32 && x <= 33 && y >= 24 && y <= 27 && z >= 38 && z <= 40) return false; // vat #3 air & ice
    const cur = get(x, y, z);
    if (!cur) return true;
    if (allowPunch && (cur.id === 'create:framed_glass' || cur.id === 'minecraft:stone_bricks'
        || cur.id === 'create:industrial_iron_block' || cur.id === 'minecraft:polished_deepslate'
        || cur.id === 'create:brass_casing' || cur.id === 'create:copper_casing')
        && !(y === DECK_Y && x === CX && z === CZ)) return true;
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
    while (heap.length && steps++ < 120000) {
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
            const nextCost = cost + 1 + (turning ? 6 : 0) + (curN ? 4 : 0) + (y > 23 ? 6 : 0);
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

// --- 8a. STARTER BUS (FuelEngine @ 16,25,31 + 2 opposed cylinders = 3,584 SU @ 32 RPM + Ind #0 = 2,560 SU) ---
kinPlace(16, 25, 31, 'modernindustry:fuel_engine', { facing: 'north' }, 'starter_32');
place(16, 26, 31, 'engine_cylinder', { facing: 'up' });
place(16, 24, 31, 'engine_cylinder', { facing: 'down' }, null, true);
kinPlace(16, 25, 30, 'create:gearbox', { axis: 'x' }, 'starter_32');
for (let y = 21; y <= 24; y++) kinPlace(16, y, 30, 'create:shaft', { axis: 'y', waterlogged: false }, 'starter_32', true);
kinPlace(16, 20, 30, 'create:gearbox', { axis: 'x' }, 'starter_32');
for (let z = 14; z <= 29; z++) { kinPlace(16, 20, z, 'create:shaft', { axis: 'z', waterlogged: false }, 'starter_32'); spineCells.add(keyOf(16, 20, z)); }
// Step up 32 -> 64 diagonally: (16,20,22) large -> (17,19,22) small
place(16, 20, 22, 'create:large_cogwheel', { axis: 'z', waterlogged: false }, null, true);
kinGroup.set(keyOf(16, 20, 22), 'starter_32'); spineCells.delete(keyOf(16, 20, 22));
kinPlace(17, 19, 22, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'starter_64');
for (let z = 13; z <= 31; z++) {
    if (z === 22) continue;
    kinPlace(17, 19, z, 'create:shaft', { axis: 'z', waterlogged: false }, 'starter_64');
    spineCells.add(keyOf(17, 19, z));
}
kinGroup.set(keyOf(25, 24, 14), 'starter_64');
kinGroup.set(keyOf(24, 24, 14), 'starter_64');
for (let x = 15; x <= 23; x++) kinPlace(x, 24, 14, 'create:shaft', { axis: 'x', waterlogged: false }, 'starter_64', true);
kinPlace(14, 24, 14, 'create:gearbox', { axis: 'z' }, 'starter_64', true);
for (let y = 21; y <= 23; y++) kinPlace(14, y, 14, 'create:shaft', { axis: 'y', waterlogged: false }, 'starter_64', true);
kinPlace(14, 20, 14, 'create:gearbox', { axis: 'z' }, 'starter_64', true);
kinPlace(15, 20, 14, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'starter_64', true);
kinPlace(15, 19, 14, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'starter_64', true);
kinPlace(16, 19, 14, 'create:shaft', { axis: 'x', waterlogged: false }, 'starter_64', true);
kinPlace(17, 19, 14, 'create:gearbox', { axis: 'y' }, 'starter_64', true);
wirePump(25, 23, 14, 'down', 'starter_64', 'east');   // hot_salt
wirePump(21, 23, 16, 'up', 'starter_64', 'west');     // hot_hx
wirePump(20, 26, 17, 'up', 'starter_64', 'west');     // sc_hx_w
wirePump(25, 31, 29, 'south', 'starter_64', 'west');  // mega0_steam
// The primary exchanger cannot make startup steam until both water pumps turn.
wirePump(15, 25, 17, 'east', 'starter_64'); // water_hx_w
wirePump(9, 25, 14, 'up', 'starter_64'); // inf_water_main

// Ind #0 (19,26,30) backup @ +32 RPM
kinGroup.set(keyOf(19, 26, 30), 'starter_32');
kinGroup.set(keyOf(19, 26, 29), 'starter_32');
kinPlace(16, 20, 28, 'create:gearbox', { axis: 'y' }, 'starter_32', true);
kinPlace(17, 20, 28, 'create:shaft', { axis: 'x', waterlogged: false }, 'starter_32', true);
kinPlace(18, 20, 28, 'create:shaft', { axis: 'x', waterlogged: false }, 'starter_32', true);
kinPlace(19, 20, 28, 'create:gearbox', { axis: 'z' }, 'starter_32', true);
for (let y = 21; y <= 23; y++) kinPlace(19, y, 28, 'create:shaft', { axis: 'y', waterlogged: false }, 'starter_32', true);
kinPlace(19, 24, 28, 'create:gearbox', { axis: 'z' }, 'starter_32', true);
kinPlace(18, 24, 28, 'create:gearbox', { axis: 'z' }, 'starter_32', true);
kinPlace(18, 25, 28, 'create:shaft', { axis: 'y', waterlogged: false }, 'starter_32', true);
kinPlace(18, 26, 28, 'create:gearbox', { axis: 'x' }, 'starter_32', true);
kinPlace(18, 26, 27, 'create:encased_chain_drive', { axis: 'z', axis_along_first: true, part: 'start' }, 'starter_32', true);
kinPlace(19, 26, 27, 'create:encased_chain_drive', { axis: 'z', axis_along_first: true, part: 'end' }, 'starter_32', true);
// Drive Ind #0 forward from (19,26,27) into (19,26,29):
kinPlace(19, 26, 28, 'create:shaft', { axis: 'z', waterlogged: false }, 'starter_32', true);

// --- 8b. MAIN BUS (Mega #0 3-stage @ 25,28,30 -> 524,288 SU @ 64 RPM, ALL under-deck y=16!) ---
kinGroup.set(keyOf(25, 28, 30), 'main_64');
kinGroup.set(keyOf(25, 28, 29), 'main_64');
kinPlace(25, 28, 28, 'create:gearbox', { axis: 'y' }, 'main_64');
kinPlace(26, 28, 28, 'create:speedometer', { axis: 'x' }, 'main_64');
kinPlace(27, 28, 28, 'create:stressometer', { axis: 'x' }, 'main_64');
for (let x = 28; x <= 33; x++) kinPlace(x, 28, 28, 'create:shaft', { axis: 'x', waterlogged: false }, 'main_64');
kinPlace(34, 28, 28, 'create:gearbox', { axis: 'z' }, 'main_64');
for (let y = 17; y <= 27; y++) kinPlace(34, y, 28, 'create:shaft', { axis: 'y', waterlogged: false }, 'main_64', true);
kinPlace(34, 16, 28, 'create:gearbox', { axis: 'x' }, 'main_64');
for (let z = 10; z <= 46; z++) {
    if (z === 28) continue;
    kinPlace(34, 16, z, 'create:shaft', { axis: 'z', waterlogged: false }, 'main_64');
    spineCells.add(keyOf(34, 16, z));
}
// Cross-beams under the campus at y=16
for (const cz of [21, 39, 45]) {
    kinPlace(34, 16, cz, 'create:gearbox', { axis: 'y' }, 'main_64', true);
    for (let x = 8; x <= 33; x++) { kinPlace(x, 16, cz, 'create:shaft', { axis: 'x', waterlogged: false }, 'main_64'); spineCells.add(keyOf(x, 16, cz)); }
    for (let x = 35; x <= 50; x++) { kinPlace(x, 16, cz, 'create:shaft', { axis: 'x', waterlogged: false }, 'main_64'); spineCells.add(keyOf(x, 16, cz)); }
}

// Gas Scrubber
kinGroup.set(keyOf(25, 25, 11), 'main_64');
routeToGroup(25, 25, 11, 'x', 'main_64', true);

// West Wing Electrolyzers & Mixers
kinGroup.set(keyOf(10, 27, 21), 'main_64');
routeToGroup(10, 27, 21, 'z', 'main_64', true);
kinGroup.set(keyOf(10, 27, 26), 'main_64');
routeToGroup(10, 27, 26, 'z', 'main_64', true);
kinGroup.set(keyOf(10, 27, 32), 'main_64');
kinPlace(9, 27, 32, 'create:cogwheel', { axis: 'y', waterlogged: false }, 'main_64');
routeToGroup(9, 27, 32, 'y', 'main_64', true);
kinGroup.set(keyOf(42, 27, 28), 'main_64');
kinPlace(43, 27, 28, 'create:cogwheel', { axis: 'y', waterlogged: false }, 'main_64');
routeToGroup(43, 27, 28, 'y', 'main_64', true);

// Phase 3 Byproduct Wing Machines
kinGroup.set(keyOf(40, 27, 40), 'main_64');
routeToGroup(40, 27, 40, 'x', 'main_64', true);
kinGroup.set(keyOf(40, 27, 45), 'main_64');
routeToGroup(40, 27, 45, 'x', 'main_64', true);
kinGroup.set(keyOf(46, 27, 45), 'main_64');
routeToGroup(46, 27, 45, 'z', 'main_64', true);
kinGroup.set(keyOf(46, 27, 40), 'main_64');
routeToGroup(46, 27, 40, 'x', 'main_64', true);
kinGroup.set(keyOf(50, 27, 42), 'main_64');
routeToGroup(50, 27, 42, 'x', 'main_64', true);

// Condenser fans (Vat #1 x4, Vat #2 x1, Vat #3 x1)
kinPlace(20, 25, 39, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'main_64');
kinPlace(20, 24, 39, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'main_64', true);
kinPlace(20, 23, 39, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'main_64', true);
kinPlace(19, 23, 39, 'create:gearbox', { axis: 'z' }, 'main_64', true);
routeToGroup(19, 23, 39, 'y', 'main_64', true);

kinPlace(29, 25, 39, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'main_64');
kinPlace(29, 24, 39, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'main_64', true);
kinPlace(29, 23, 39, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'main_64', true);
kinPlace(29, 22, 39, 'create:cogwheel', { axis: 'x', waterlogged: false }, 'main_64', true);
kinPlace(30, 22, 39, 'create:gearbox', { axis: 'z' }, 'main_64', true);
routeToGroup(30, 22, 39, 'y', 'main_64', true);

kinPlace(24, 25, 43, 'create:encased_chain_drive', { axis: 'z', axis_along_first: true, part: 'start' }, 'main_64');
kinPlace(25, 25, 43, 'create:encased_chain_drive', { axis: 'z', axis_along_first: true, part: 'end' }, 'main_64');
kinPlace(25, 25, 44, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'main_64');
kinPlace(25, 24, 44, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'main_64', true);
kinPlace(25, 23, 44, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'main_64', true);
kinPlace(25, 23, 45, 'create:gearbox', { axis: 'x' }, 'main_64', true);
routeToGroup(25, 23, 45, 'y', 'main_64', true);

kinPlace(10, 25, 41, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'main_64');
kinPlace(10, 24, 41, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'main_64', true);
kinPlace(10, 23, 41, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'main_64', true);
kinPlace(10, 22, 41, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'main_64', true);
kinPlace(10, 22, 42, 'create:gearbox', { axis: 'x' }, 'main_64', true);
routeToGroup(10, 22, 42, 'y', 'main_64', true);

kinPlace(32, 25, 42, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'main_64');
kinPlace(32, 24, 42, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'main_64', true);
kinPlace(32, 23, 42, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'main_64', true);
kinPlace(32, 22, 42, 'create:cogwheel', { axis: 'z', waterlogged: false }, 'main_64', true);
kinPlace(32, 22, 43, 'create:gearbox', { axis: 'x' }, 'main_64', true);
routeToGroup(32, 22, 43, 'y', 'main_64', true);

// Wire all remaining Main Bus pumps!
for (const p of pumps) {
    if (kinGroup.get(keyOf(p.x, p.y, p.z)) === 'starter_64') continue;
    wirePump(p.x, p.y, p.z, p.facing, 'main_64', p.net === 'acc_cold_in' ? 'down' : null);
}

// Priority cold-salt return: gate acc_cold_in (31,20,14) with a Create Clutch + inverted Threshold Switch on ColdSaltTank.
// Below 16,000 mB, acc_cold_in disengages so cold_drop_a returns salt to the Spray Nozzles / Console first; resumes above 32,000 mB.
place(28, 21, 14, 'create:threshold_switch', { facing: 'east' }, thresholdNbt(32000, 16000, true));
place(27, 21, 14, 'create:redstone_link', { facing: 'west', receiver: false, powered: false },
    linkNbt(true, 'modernindustry:molten_salt_bucket'));
{
    let placedClutch = false;
    for (const [d, [dx, dy, dz]] of Object.entries(DIRS)) {
        const cx = 31 + dx, cy = 20 + dy, cz = 14 + dz;
        const cb = get(cx, cy, cz);
        if (!cb || cb.id !== 'create:cogwheel' || cb.props.axis !== 'x') continue;
        for (const ad of ['west', 'east']) {
            const [ax, ay, az] = DIRS[ad];
            const sx = cx + ax, sy = cy + ay, sz = cz + az;
            const sb = get(sx, sy, sz);
            if (!sb || sb.id !== 'create:shaft' || sb.props.axis !== 'x') continue;
            for (const ld of ['north', 'south', 'down', 'up']) {
                const [lx, ly, lz] = DIRS[ld];
                if (!get(sx + lx, sy + ly, sz + lz)) {
                    place(sx, sy, sz, 'create:clutch', { axis: 'x', powered: false }, null, true);
                    place(sx + lx, sy + ly, sz + lz, 'create:redstone_link',
                        { facing: ld, receiver: true, powered: false },
                        linkNbt(false, 'modernindustry:molten_salt_bucket'));
                    console.log(`  priority return clutch @ (${sx},${sy},${sz}) <- link @ (${sx+lx},${sy+ly},${sz+lz})`);
                    placedClutch = true;
                    break;
                }
            }
            if (placedClutch) break;
        }
        if (placedClutch) break;
    }
    assert(placedClutch, 'Failed to place priority-return Clutch on acc_cold_in pump shaft');
}

// =========================================================================
// 9. FULL STATIC AUDITS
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
        'modernindustry:heat_exchanger', 'modernindustry:flash_exchanger', 'modernindustry:thermal_accumulator',
        'modernindustry:mega_turbine', 'modernindustry:mega_turbine_casing',
        'modernindustry:industrial_turbine', 'modernindustry:reaction_vat', 'modernindustry:gas_scrubber',
        'modernindustry:wellhead_flange', 'modernindustry:blast_valve', 'modernindustry:spray_nozzle',
        'modernindustry:cavity_dissolver', 'modernindustry:electrolyzer',
        'modernindustry:centrifuge', 'modernindustry:electrorefining_cell', 'modernindustry:hydraulic_press',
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
    const sources = [{ pos: [16, 25, 31], speed: 32, bus: 'starter' }, { pos: [25, 28, 30], speed: 64, bus: 'main' }];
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
            else if (b.id === 'modernindustry:centrifuge') stress += 16 * Math.abs(spd);
            else if (b.id === 'modernindustry:electrorefining_cell') stress += 24 * Math.abs(spd);
            else if (b.id === 'modernindustry:hydraulic_press') stress += 12 * Math.abs(spd);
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
        const cap = s.bus === 'starter' ? 3584 : 524288;
        console.log(`Kinetic ${s.bus}: stress=${stress}/${cap} SU (${(100 * stress / cap).toFixed(1)}%)`);
        assert(stress <= cap, `${s.bus} overstressed: ${stress} > ${cap}`);
    }
    assert.equal(warns, 0, `${warns} kinetic loop sign warnings!`);
    for (const p of pumps) assert(speedMap.has(keyOf(p.x, p.y, p.z)), `Pump ${p.net} unpowered @ ${p.x},${p.y},${p.z}`);
    for (const net of ['inf_water_main', 'water_hx_w', 'hot_salt', 'hot_hx', 'sc_hx_w', 'mega0_steam']) {
        const pump = pumps.find(p => p.net === net);
        assert(pump && busMap.get(keyOf(pump.x, pump.y, pump.z)) === 'starter', net + ' must start before the Mega Turbine');
    }
    for (const req of [[25,25,11,'scrubber'],[25,24,14,'valve'],[10,27,21,'brine_elec'],[10,27,26,'water_elec'],
        [10,27,32,'vol_mixer'],[42,27,28,'steam_mixer'],[40,27,40,'crack_centrifuge'],[40,27,45,'salt_centrifuge'],
        [46,27,45,'hw_elec'],[46,27,40,'ash_electrorefining'],[50,27,42,'he3_press']])
        assert(speedMap.has(keyOf(req[0], req[1], req[2])), `${req[3]} unpowered!`);
    console.log(`  Key speeds: valve=${speedMap.get(keyOf(25,24,14))}, gs=${speedMap.get(keyOf(24,24,14))}, scrubber=${speedMap.get(keyOf(25,25,11))}, ind0=${speedMap.get(keyOf(19,26,30))}`);
    assert.equal(speedMap.get(keyOf(25,24,14)), 64, 'Fluid Valve must spin +64');
    assert.equal(speedMap.get(keyOf(19,26,30)), 32, 'Ind #0 must spin +32 (same sign as FuelEngine)');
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
const DOME_PASS = new Set(['create:fluid_pipe','create:encased_fluid_pipe','create:glass_fluid_pipe','create:smart_fluid_pipe','create:mechanical_pump','create:fluid_valve','create:shaft','create:cogwheel','create:large_cogwheel','minecraft:iron_door','modernindustry:blast_valve','modernindustry:pressure_relief_valve','modernindustry:gas_scrubber','modernindustry:heat_exchanger','modernindustry:flash_exchanger','modernindustry:wellhead_flange','modernindustry:borehole_casing']);
(function auditDome() {
    const hatch = [CX, 26, CZ], seen = new Set([keyOf(...hatch)]), q = [];
    for (const [dx, dy, dz] of Object.values(DIRS)) { const np = [hatch[0]+dx, hatch[1]+dy, hatch[2]+dz]; seen.add(keyOf(...np)); q.push(np); }
    let air = 0, hasC = false, hasS = false; const hxs = new Set(), fxs = new Set(), reliefs = new Set();
    while (q.length) {
        const [x, y, z] = q.shift();
        if (air > 2048) throw new Error(`DOME LEAK at ${x},${y},${z}`);
        const b = get(x, y, z);
        if (b && (DOME_SHELL.has(b.id) || DOME_PASS.has(b.id))) {
            if (b.id === 'modernindustry:pacer_console') hasC = true;
            if (b.id === 'modernindustry:gas_scrubber') hasS = true;
            if (b.id === 'modernindustry:heat_exchanger') hxs.add(keyOf(x, y, z));
            if (b.id === 'modernindustry:flash_exchanger') fxs.add(keyOf(x, y, z));
            if (b.id === 'modernindustry:pressure_relief_valve') reliefs.add(keyOf(x, y, z));
            continue;
        }
        air++;
        for (const [dx, dy, dz] of Object.values(DIRS)) { const np = [x+dx, y+dy, z+dz], nk = keyOf(...np); if (!seen.has(nk)) { seen.add(nk); q.push(np); } }
    }
    assert(hasC && hasS, 'dome missing console or scrubber');
    assert.equal(hxs.size, 1, `expected 1 Primary HX in dome, got ${hxs.size}`);
    assert(fxs.size >= 1, 'dome missing Flash Exchanger');
    assert.equal(reliefs.size, 2, `expected 2 reliefs, got ${reliefs.size}`);
    console.log(`Dome audit OK: airVolume=${air}/2048, primaryHX=${hxs.size}, flashHX=${fxs.size}, reliefs=${reliefs.size}`);
})();

// Mega Turbine ring audits (Mega #0: 3 stages, Mega #1: 1 stage)
for (const [cx, cy, cz, stages] of [[25, 28, 30, 3], [33, 28, 30, 1]]) {
    for (let s = 0; s < stages; s++) {
        for (let dx = -2; dx <= 2; dx++) for (let dy = -2; dy <= 2; dy++) {
            if (dx === 0 && dy === 0) continue;
            const b = get(cx + dx, cy + dy, cz + s);
            if (Math.abs(dx) === 2 || Math.abs(dy) === 2) assert.equal(b?.id, 'modernindustry:mega_turbine_casing');
            else assert.equal(b, null, `Mega air ring blocked at ${cx+dx},${cy+dy},${cz+s}: ${b?.id}`);
        }
    }
}
console.log('Mega ring audit: OK (3-stage #0 + 1-stage #1 unobstructed)');

// Cavity Rock Salt backing audit
let eligible = 0, backed = 0;
for (let x = 22; x <= 28; x++) for (let y = 3; y <= 9; y++) for (let z = 10; z <= 16; z++) {
    const faces = (x === 22 || x === 28 ? 1 : 0) + (y === 3 || y === 9 ? 1 : 0) + (z === 10 || z === 16 ? 1 : 0);
    if (faces !== 1) continue;
    const b = get(x, y, z);
    if (b?.id === 'modernindustry:borehole_casing' || b?.id === 'modernindustry:sump_drain' || b?.id === 'modernindustry:spray_nozzle') continue;
    eligible++;
    if (get(x === 22 ? 21 : x === 28 ? 29 : x, y === 3 ? 2 : y === 9 ? 10 : y, z === 10 ? 9 : z === 16 ? 17 : z)?.id === 'modernindustry:rock_salt') backed++;
}
console.log(`Cavity audit OK: backing=${backed}/${eligible} (${(100 * backed / eligible).toFixed(1)}%, need >= 60%)`);
assert(backed * 5 >= eligible * 3);

// Overhead working-gap audit (1 clear block between overhead machine and Basin/Depot).
for (const [k, b] of grid) {
    if (!['modernindustry:centrifuge', 'modernindustry:electrolyzer', 'modernindustry:electrorefining_cell',
          'modernindustry:hydraulic_press', 'modernindustry:precision_assembler', 'create:mechanical_mixer'].includes(b.id)) continue;
    const [x, y, z] = parseKey(k);
    const gap = get(x, y - 1, z);
    assert(!gap, `Blocked overhead gap at (${x},${y-1},${z}) below ${b.id}: ${gap?.id}`);
}
assert.equal(get(40, 24, 40)?.id, 'minecraft:hopper', 'Centrifuge #1 missing ash hopper');
assert.equal(get(40, 23, 40)?.id, 'minecraft:barrel', 'Centrifuge #1 missing ash barrel');
assert.equal(get(28, 21, 14)?.id, 'create:threshold_switch', 'ColdSaltTank missing priority Threshold Switch');
console.log('Overhead gap & priority return audit OK');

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
