// Standalone Foundry 2027 Connected Textures (CTM) generator for:
//   - cavity_liner (+ _assembled) — seamless bulkhead steel plates
//   - armored_viewport (+ _assembled) — continuous merged armored glass wall
//   - mega_turbine_casing — copper rails with brass center saddles
// Uses Create's exact AllCTTypes.OMNIDIRECTIONAL (8x8 = 128x128) tile index
// formula extracted from AllCTTypes$4.getTextureIndex bytecode.
// Run with: node tools/pacer-ctm.cjs
const fs = require('node:fs');
const path = require('node:path');
const zlib = require('node:zlib');
const assert = require('node:assert/strict');

const ramp = hex => hex.split(' ').map(v => parseInt(v, 16));
const PALETTE = {
    steel:  ramp('202634 363e4e 586573 748692 98a9ad c5d2ce e3ebe1 f4f7ee'),
    brass:  ramp('3c241e 674020 95602b c28e40 e0b55c f6d680 fff1b6 fffbe0'),
    copper: ramp('391f23 6c3427 9b5235 be6e46 dc8f5e f5b576 ffd99a fff0cc'),
    iron:   ramp('161820 272a34 3a3f4b 555d68 707a81 959d9e c2c7ba e4e6dd'),
    glass:  ramp('283a44 4b6d7c 81a9b8 bcdbe0 e2f3f5 f5fcfc'),
};

function omniIndex(c) {
    let x = 0, y = 0;
    const missing = (c.up ? 0 : 1) + (c.down ? 0 : 1) + (c.left ? 0 : 1) + (c.right ? 0 : 1);
    if (c.up) x += 1;
    if (c.down) x += 2;
    if (c.left) y += 1;
    if (c.right) y += 2;
    if (missing === 0) {
        if (c.topRight) x += 1;
        if (c.topLeft) x += 2;
        if (c.bottomRight) y += 2;
        if (c.bottomLeft) y += 1;
    }
    if (missing === 1) {
        if (!c.right && (c.topLeft || c.bottomLeft)) {
            y = 4; x = -1 + (c.bottomLeft ? 1 : 0) + (c.topLeft ? 2 : 0);
        }
        if (!c.left && (c.topRight || c.bottomRight)) {
            y = 5; x = -1 + (c.bottomRight ? 1 : 0) + (c.topRight ? 2 : 0);
        }
        if (!c.down && (c.topLeft || c.topRight)) {
            y = 6; x = -1 + (c.topLeft ? 1 : 0) + (c.topRight ? 2 : 0);
        }
        if (!c.up && (c.bottomLeft || c.bottomRight)) {
            y = 7; x = -1 + (c.bottomLeft ? 1 : 0) + (c.bottomRight ? 2 : 0);
        }
    }
    if (missing === 2) {
        if ((c.up && c.left && c.topLeft) || (c.down && c.left && c.bottomLeft)
                || (c.up && c.right && c.topRight) || (c.down && c.right && c.bottomRight)) {
            x += 3;
        }
    }
    return x + 8 * y;
}

function uint(v) { const b = Buffer.alloc(4); b.writeUInt32BE(v >>> 0); return b; }
function chunk(type, data) {
    const blk = Buffer.concat([Buffer.from(type), data]);
    return Buffer.concat([uint(data.length), blk, uint(zlib.crc32(blk))]);
}
function writePng(file, w, h, pixels) {
    const stride = 4 * w + 1;
    const rows = Buffer.alloc(h * stride);
    for (let i = 0; i < pixels.length; i++) {
        const rgb = pixels[i];
        if (rgb === null || rgb < 0) continue;
        const off = Math.floor(i / w) * stride + (i % w) * 4 + 1;
        rows.writeUInt32BE(((rgb * 256) + 255) >>> 0, off);
    }
    const ihdr = Buffer.concat([uint(w), uint(h), Buffer.from([8, 6, 0, 0, 0])]);
    fs.mkdirSync(path.dirname(file), { recursive: true });
    fs.writeFileSync(file, Buffer.concat([
        Buffer.from('89504e470d0a1a0a', 'hex'),
        chunk('IHDR', ihdr),
        chunk('IDAT', zlib.deflateSync(rows, { level: 9 })),
        chunk('IEND', Buffer.alloc(0)),
    ]));
}

// Treat the whole connected surface as one panel. The same distance field
// wraps a bevel around the outside, an inside corner, or a one-block hole.
function edge(c, x, y) {
    const u = Math.min(x, 15 - x), v = Math.min(y, 15 - y);
    const west = x < 8, north = y < 8;
    const side = west ? c.left : c.right;
    const end = north ? c.up : c.down;
    const diagonal = north ? (west ? c.topLeft : c.topRight)
                           : (west ? c.bottomLeft : c.bottomRight);
    if (side && end) {
        if (diagonal) return { d: 16 };
        // At a reentrant corner the farthest axis owns the visible rail.
        return { d: Math.max(u, v), lit: u > v ? west : north, inside: true };
    }
    const vertical = end || (!side && u < v);
    return {
        d: vertical ? u : v,
        lit: vertical ? west : north,
        along: vertical ? v : u,
        corner: !side && !end
    };
}

const { iron, steel, brass, copper, glass } = PALETTE;
const enamel = ramp('0f2026 162f34 204447 2a5959 38706c 54918a 88b5a2 bee2c9');
const plate = ramp('192331 2e3948 445363 607181 788997 90a3b0 afc1c6 dae6dc');

// Drawn highlight bands instead of independent noise on every plate.
// The quiet center is shared across the tile boundaries in a large wall.
function brushed(x, y, locked) {
    const base = locked ? 0x285454 : 0x627485;
    const shine = locked ? 0x305e5d : 0x697b8c;
    const shade = locked ? 0x234e50 : 0x5b6d7f;
    if ((y === 4 && x >= 4 && x < 9) || (y === 5 && x >= 9 && x < 11)) return shine;
    if ((y === 10 && x >= 8 && x < 12) || (y === 11 && x >= 5 && x < 8)) return shade;
    return base;
}

function panel(c, x, y, locked, window, turbine = false) {
    const { d, lit, along, corner, inside } = edge(c, x, y);
    const metal = locked ? enamel : plate;
    const trim = turbine ? copper : brass;
    // Cast corner ears with an inset fastener. Never put a bolt on a tile seam.
    if (corner && d <= 3 && along <= 3) {
        if (d === 0) return iron[0];
        if (d === 2 && along === 2) return locked ? brass[6] : steel[6];
        if (d === 2 && along === 3) return iron[1];
        if (d === 3) return iron[2];
        return locked ? trim[lit ? 4 : 2] : plate[lit ? 5 : 2];
    }
    if (d === 0) return iron[0];
    if (d === 1) return metal[lit ? 5 : 2];
    if (d === 2) return locked ? trim[lit ? 5 : 3] : plate[lit ? 3 : 1];
    if (d === 3) return window ? iron[1] : metal[lit ? 1 : 4];
    // Taper the inside of a corner, without lighting up every pane in a pool.
    if (inside && d === 4 && (x === y || x + y === 15)) return metal[2];
    if (!window) return brushed(x, y, locked);
    if (corner && d === 4 && along === 4) return metal[2];
    if (corner && d + along === 11 && d >= 4)
        return x < 8 && y < 8 ? glass[4] : x >= 8 && y >= 8 ? glass[2] : null;
    if (corner && d === 5 && along === 5 && x < 8 && y < 8) return glass[2];
    return null;
}

const paintLinerPixel = (c, x, y, locked) => panel(c, x, y, locked, false);
const paintViewportPixel = (c, x, y, locked) => panel(c, x, y, locked, true);

function isElbow(c) {
    if (c.up === c.down || c.left === c.right) return false;
    return c.up ? !(c.left ? c.topLeft : c.topRight)
                : !(c.left ? c.bottomLeft : c.bottomRight);
}

function paintCasingPixel(c, x, y) {
    // Tie the inner rim to the outer frame only on an actual 90-degree
    // elbow. A filled corner (the diagonal present) is a sheet, not a rim.
    if (isElbow(c)) {
        const u = c.left ? 15 - x : x, v = c.up ? 15 - y : y;
        const across = u - v;
        if (u + v >= 7 && u + v <= 24 && Math.abs(across) <= 3) {
            const bolt = Math.max(Math.abs(x - 7.5), Math.abs(y - 7.5));
            if (bolt < 1) return y < 8 ? brass[6] : brass[3];
            if (bolt < 2) return iron[0];
            if (Math.abs(across) === 3) return iron[0];
            if (across === 0) return copper[3];
            return (across > 0) === c.down ? copper[5] : copper[1];
        }
    }
    const { d, along } = edge(c, x, y);
    // Small brass saddles on each casing make the sixteen blocks countable
    // and mark their centers for the top feed and bottom exhaust fittings.
    if (along >= 5 && d <= 3) {
        if (along === 5 || d === 0) return iron[0];
        if (d === 1) return brass[5];
        if (d === 2) return along === 6 ? brass[3] : iron[2];
        return brass[2];
    }
    return panel(c, x, y, true, true, true);
}

function buildSheet(painter, locked) {
    const sheet = new Array(128 * 128).fill(null);
    const seen = new Map();
    const bools = [false, true];
    for (const up of bools) for (const down of bools) for (const left of bools) for (const right of bools)
    for (const tl of bools) for (const tr of bools) for (const bl of bools) for (const br of bools) {
        const ctx = { up, down, left, right, topLeft: tl, topRight: tr, bottomLeft: bl, bottomRight: br };
        const idx = omniIndex(ctx);
        assert(idx >= 0 && idx < 64, 'bad idx ' + idx);
        const tile = new Array(256);
        for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++)
            tile[y * 16 + x] = painter(ctx, x, y, locked);
        assert(tile.every(px => px === null || (Number.isInteger(px) && px >= 0 && px <= 0xffffff)));
        if (painter === paintCasingPixel)
            assert.equal(tile[8 * 16 + 8] !== null, isElbow(ctx), 'only elbows get a brace');
        if (seen.has(idx)) {
            assert.deepEqual(tile, seen.get(idx), 'inconsistent pixels for CT tile ' + idx);
            continue;
        }
        seen.set(idx, tile);
        const tx = (idx % 8) * 16;
        const ty = Math.floor(idx / 8) * 16;
        for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++)
            sheet[(ty + y) * 128 + (tx + x)] = tile[y * 16 + x];
    }
    assert.equal(seen.size, 47, 'expected all 47 reachable Create tiles');
    for (const tile of seen.values()) {
        if (painter === paintLinerPixel) assert(!tile.includes(null), 'opaque liner cannot have holes');
        if (painter === paintViewportPixel) assert.equal(tile[8 * 16 + 8], null, 'glass must stay clear');
    }
    const base = seen.get(0);
    assert(base && base.length === 256, 'missing tile 0');
    return { base, sheet, tileCount: seen.size };
}

function generate(texturesDir) {
    const defs = [
        ['cavity_liner', paintLinerPixel, false],
        ['cavity_liner_assembled', paintLinerPixel, true],
        ['armored_viewport', paintViewportPixel, false],
        ['armored_viewport_assembled', paintViewportPixel, true],
        ['mega_turbine_casing', paintCasingPixel, true],
    ];
    for (const [name, fn, locked] of defs) {
        const { base, sheet, tileCount } = buildSheet(fn, locked);
        writePng(path.join(texturesDir, name + '.png'), 16, 16, base);
        writePng(path.join(texturesDir, name + '_connected.png'), 128, 128, sheet);
        console.log(`Wrote ${name}.png (16x16) + ${name}_connected.png (128x128, ${tileCount} tiles)`);
    }
}

if (require.main === module) {
    // Sanity-check key Create AllCTTypes.OMNIDIRECTIONAL tile indices (verified vs brass_casing_connected.png).
    assert.equal(omniIndex({ up: false, down: false, left: false, right: false, topLeft: false, topRight: false, bottomLeft: false, bottomRight: false }), 0);
    assert.equal(omniIndex({ up: true, down: false, left: true, right: false, topLeft: false, topRight: false, bottomLeft: false, bottomRight: false }), 9);
    assert.equal(omniIndex({ up: true, down: false, left: true, right: false, topLeft: true, topRight: false, bottomLeft: false, bottomRight: false }), 12);
    assert.equal(omniIndex({ up: false, down: true, left: false, right: true, topLeft: false, topRight: false, bottomLeft: false, bottomRight: false }), 18);
    assert.equal(omniIndex({ up: false, down: true, left: false, right: true, topLeft: false, topRight: false, bottomLeft: false, bottomRight: true }), 21);
    assert.equal(omniIndex({ up: true, down: true, left: true, right: true, topLeft: true, topRight: true, bottomLeft: true, bottomRight: true }), 54);
    generate('src/main/resources/assets/modernindustry/textures/block');
} else {
    module.exports = { generate, buildSheet };
}
