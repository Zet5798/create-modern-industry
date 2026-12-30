// Foundry inventory art. Run "node tools/items.cjs" with Node 22+.
// Each grid cell is one Minecraft texel. Dots are transparent. The three ramps
// 0-7, a-h, A-H run from outline to highlight. Light comes from upper left.
'use strict';
const fs = require('node:fs');
const path = require('node:path');
const zlib = require('node:zlib');
const assert = require('node:assert/strict');

const root = path.resolve(__dirname, '..');
const textures = path.join(root, 'src/main/resources/assets/modernindustry/textures/item');
const sheet = path.join(root, 'docs/foundry/items.png');
const ramps = {
    steel:   '1b1e2a 363d4e 536074 768696 9daebb bdd1d3 e6eff0 fffff5',
    iron:    '25273a 485068 6e7c93 95a4b8 bbc9d9 dbe7ee f0f7ff ffffff',
    copper:  '41222a 74372e 9d4731 c5653d e9844f f6a76c ffcd93 fff0cd',
    brass:   '392029 6f3a24 9f5929 c88332 e8ae46 f6cf6a ffe99f fff7ce',
    enamel:  '10222c 173b42 1c575a 246f72 39948a 67bfa6 99e0bc d5ffe1',
    crystal: '192f48 336897 549dc6 80c6e1 a7e1ef c9f1fb e8fbff ffffff',
    salt:    '424056 64647d 9694a9 b4b9cd cfdaeb eaf1f8 fff8ea ffffff',
    hydrogen:'1d2b58 344b89 527dbe 74a6e9 9eceff badfff dcf3ff ffffff',
    oxygen:  '082839 05506c 077799 04abc8 16dbec 63f3fe adfbff ecffff',
    chlorine:'2f301b 575c1e 808922 afc72d d7ea46 e6ff75 f2ffa3 feffd9',
    steam:   '503729 856049 b38f70 d9bf9f f4dfb9 fff2d6 fff9e7 ffffff',
    spent:   '1d283c 334362 4b6885 648a9d 82aab9 a3cbd1 d0e6e3 eaf7ed',
    caustic: '173531 215b46 3e855c 73b574 9dda89 c6ef9a e3ffbe f4ffe2',
    sulfate: '111c4b 182f8f 214dc7 2f70f1 469cff 65caff a2e8ff e4fcff',
    volatile:'441424 802027 bf351e e75c16 ff8b0d ffc635 ffeb82 fff7c8',
    fuel:    '0b2d32 07564f 087a61 06a273 1ccc89 54eead 97ffca d9fff3'
};
for (const name in ramps) ramps[name] = ramps[name].split(' ').map(hex => parseInt(hex, 16));

const icons = [];
function icon(id, label, rows, ...materials) {
    const keys = '01234567abcdefghABCDEFGH';
    const values = materials.flatMap(m => ramps[m]);
    const pixels = Array(256).fill(null);
    assert(rows.length <= 16, id);
    for (const [y, row] of rows.entries()) {
        assert(row.length <= 16, id + ' row ' + y + ': ' + row);
        for (let x = 0; x < row.length; x++) {
            if (row[x] === '.') continue;
            const rgb = values[keys.indexOf(row[x])];
            assert(Number.isInteger(rgb), id + ' pixel ' + x + ',' + y);
            pixels[y * 16 + x] = rgb;
        }
    }
    icons.push({id, label, pixels});
}

// Cut halite crystals with short, square faces and loose grains at the base.
icon('salt', 'SALT', [
    '',
    '......0000',
    '.....076670',
    '....0765770.00',
    '...07577430.70',
    '...05775430',
    '...0444433100',
    '..000344306760',
    '.0767002305750',
    '.0575300067430',
    '.04453067743100',
    '0072305675420740',
    '075011445321310',
    '.0000122221110',
    '......0000000'
], 'salt');

// The blank is unpainted metal with a broached square through-hole.
icon('gear_blank', 'GEAR BLANK', [
    '......0000',
    '......0760',
    '..000.0650.000',
    '..076064460450',
    '..065544333430',
    '...6541661240',
    '0005415004104000',
    '0764300..0024540',
    '0653200..0023230',
    '0124312003122110',
    '.00034122132000',
    '..075433333310',
    '..054023320210',
    '..011003300010',
    '...00.0210.00',
    '......0000'
], 'steel');

// Copper windings sit inside two steel cheeks and brass contact pins.
icon('industrial_component', 'COMPONENT', [
    '',
    '.........0000',
    '.......0056660',
    '.....0075432410',
    '...007763ab0320',
    '..07663agfea020',
    '.0653agdecfb20',
    '.053agedeeba10',
    '.043aedaeba10',
    '.03Adaaaba20',
    '.02GFCba320',
    '.0AGFC2310',
    '.AGEBA100',
    '..AB00',
    '...0'
], 'steel', 'copper', 'brass');

// Both assembly stages retain the same octagonal cradle. The unfinished
// housing is open at the right, with a bare copper coil and connector pins.
icon('incomplete_industry_core', 'INCOMPLETE CORE', [
    '',
    '.....aaaaaa',
    '....ahggfedaa',
    '...aga0000accA',
    '..afa057621aBA',
    '.aga05abbba1AEBA',
    '.af04ahgfea001A',
    '.ae04agbfda0',
    '.ae03aebeca00AA',
    '.ad02acbcba1AEBA',
    '.aca01aaa015BA',
    '..aca05324100',
    '...aba0000ab0',
    '....aabbbba0',
    '......aaaa'
], 'steel', 'copper', 'brass');
icon('industry_core', 'INDUSTRY CORE', [
    '......0000',
    '....00766600',
    '...0766555540',
    '..076aaddaa540',
    '.075aefccfda540',
    '.06afdaAAabda40',
    '065aebAHEAbca430',
    '064acAHEEDBba330',
    '054acAGEDCBba330',
    '054adaADCAbca320',
    '.04adbaAAabca20',
    '.043acdbbdba320',
    '..032aabba3210',
    '...0322222210',
    '....00111100',
    '......0000'
], 'brass', 'enamel', 'crystal');

// The canister leaves room below the body for the live Minecraft fill bar.
icon('fuel_canister', 'FUEL CANISTER', [
    '.......000000',
    '..AAA.06554430',
    '.AHGEA04...030',
    '.AFDCA03000030',
    '..ABC0fefeeca0',
    '.0hgfeededdbb0',
    '.0feccbbbcbaa0',
    '.0edcbgcgca050',
    '.0edccegcca030',
    '.0edcbgcgca050',
    '.0dcdbbbcca020',
    '.0dcbbbbbbabb0',
    '.0544444333220',
    '..00000000000'
], 'steel', 'enamel', 'brass');

// A common tapered bucket and brass pivots. A valve and pressure collar seal
// the gas buckets. The open pails show their liquid meniscus above the rim.
// The glyphs are punched into an enamel label and readable without hue.
const valve = [
    '.....AAAAAA',
    '....AHGFFEDA',
    '.....AAECAA',
    '...0001CB1000',
    '..065766555430',
    '.07443322333220',
    '.0G5hgfffeed4D0',
    '.0C2333222221B0'
];
const lip = [
    '',
    '',
    '....00000000',
    '..007665544300',
    '.0741bcdddcb130',
    '.06cgghffeffdb0',
    '.0G5ddefddfc4D0',
    '.0C2677666541B0'
];
const pail = [
    '..05feeeeedc20',
    '..07gedddddb20',
    '..06fedddddb20',
    '..05fedddddb10',
    '...04eddddc20',
    '...0743222210',
    '...0544443210',
    '....00000000'
];
function bucket(name, label, material, top, mark) {
    const grid = top.concat(pail).map(row => row.split(''));
    for (let y = 0; y < 3; y++) {
        assert(mark[y].length === 3);
        for (let x = 0; x < 3; x++) {
            const c = mark[y][x];
            if (c === '#') grid[y + 9][x + 6] = 'h';
            else if (c === 'x') grid[y + 9][x + 6] = 'a';
        }
    }
    icon(name + '_bucket', label, grid.map(row => row.join('')), 'steel', material, 'brass');
}

bucket('hydrogen','HYDROGEN','hydrogen',valve,['x.x','xxx','x.x']);
bucket('oxygen','OXYGEN','oxygen',valve,['xxx','x.x','xxx']);
bucket('chlorine','CHLORINE','chlorine',valve,['x.x','.x.','x.x']);
bucket('steam','STEAM','steam',valve,['.x.','xxx','x.x']);
bucket('spent_steam','SPENT STEAM','spent',valve,['#.#','###','.#.']);
bucket('caustic_solution','CAUSTIC SOLUTION','caustic',lip,['.x.','xxx','.x.']);
bucket('copper_sulfate_solution','COPPER SULFATE','sulfate',lip,['.#.','#.#','.#.']);
bucket('volatile_electrolyte','VOLATILE ELECTROLYTE','volatile',lip,['..#','###','#..']);
bucket('synthetic_fuel','SYNTHETIC FUEL','fuel',lip,['.#.','###','###']);

// Tiny unfiltered RGBA PNG writer. The 16px sprites and their inspection
// board are generated from the same grids, without scaling the source files.
function uint(value) {
    const buf = Buffer.alloc(4);
    buf.writeUInt32BE(value);
    return buf;
}
function chunk(type, data) {
    const block = Buffer.concat([Buffer.from(type), data]);
    return Buffer.concat([uint(data.length), block, uint(zlib.crc32(block))]);
}
function png(file, width, height, pixels) {
    const stride = 4 * width + 1;
    const rows = Buffer.alloc(height * stride);
    pixels.forEach((rgb, i) => {
        if (rgb === null) return;
        const dest = Math.floor(i / width) * stride + (i % width) * 4 + 1;
        rows.writeUInt32BE(rgb * 256 + 255, dest);
    });
    const ihdr = Buffer.concat([uint(width), uint(height), Buffer.from([8,6,0,0,0])]);
    fs.mkdirSync(path.dirname(file), {recursive: true});
    fs.writeFileSync(file, Buffer.concat([
        Buffer.from('89504e470d0a1a0a', 'hex'), chunk('IHDR', ihdr),
        chunk('IDAT', zlib.deflateSync(rows, {level: 9})), chunk('IEND', Buffer.alloc(0))
    ]));
}
require('./pacer-sprites.cjs')({icon, bucket, lip, valve, ramps, png, textures});
assert.equal(icons.length, 33);
assert.equal(new Set(icons.map(icon => JSON.stringify(icon.pixels))).size, icons.length);
for (const {id, pixels} of icons) {
    assert(pixels.some(c => c === null) && pixels.filter(c => c !== null).length > 45);
    png(path.join(textures, id + '.png'), 16, 16, pixels);
}

// A small bitmap alphabet keeps the inspection board independent of host fonts.
// Each two-digit value is a column of seven pixels, top pixel in the low bit.
const glyphs = {
    A:'7e0909097e', B:'7f49494936', C:'3e41414122', D:'7f4141221c', E:'7f49494941',
    F:'7f09090901', G:'3e4141497a', H:'7f0808087f', I:'00417f4100', J:'204040403f',
    K:'7f08142241', L:'7f40404040', M:'7f020c027f', N:'7f0408107f', O:'3e4141413e',
    P:'7f09090906', Q:'3e4151215e', R:'7f09192946', S:'4649494931', T:'01017f0101',
    U:'3f4040403f', V:'1f2040201f', W:'7f2018207f', X:'6314081463', Y:'0304780403',
    Z:'6151494543', ' ':'0000000000', '/':'6010080403',
    0:'3e4141413e', 1:'00427f4000', 2:'6251494946', 3:'2241494936', 4:'1814127f10',
    5:'2745454539', 6:'3e49494932', 7:'0161190503', 8:'3649494936', 9:'264949493e'
};

// Group by purpose rather than relying on registration order.
const groups = [
    ['WORKSHOP', 'salt gear_blank industrial_component incomplete_industry_core industry_core fuel_canister'],
    ['GAS BUCKETS', 'hydrogen_bucket oxygen_bucket chlorine_bucket steam_bucket spent_steam_bucket'],
    ['LIQUID BUCKETS', 'caustic_solution_bucket copper_sulfate_solution_bucket volatile_electrolyte_bucket synthetic_fuel_bucket'],
    ['PACER / ASSEMBLY', 'incomplete_pulse_charge standard_pulse_charge incomplete_fusion_capsule high_yield_fusion_capsule salt_dome_probe'],
    ['PACER / PRIMARY CIRCUIT', 'molten_salt_bucket superheated_molten_salt_bucket critical_molten_salt_bucket vent_gas_bucket'],
    ['PACER / PRESSURE AND RECOVERY', 'pressurized_steam_bucket supercritical_steam_bucket heavy_water_bucket helium_3_bucket'],
    ['PACER / CATALYSIS', 'irradiated_salt irradiated_ash fused_salt_crystal incomplete_catalytic_capsule catalytic_fusion_capsule']
];
assert.deepEqual(groups.flatMap(([, ids]) => ids.split(' ')).sort(), icons.map(i => i.id).sort());
const width = 1200, height = 104 + 235 * groups.length;
const board = Array(width * height).fill(0x19232b);
const cream = 0xffebcc, bronze = 0xf6b96d, teal = 0x78d6ca, line = 0x41555d;
function rect(x, y, w, h, color) {
    for (let v = y; v < y + h; v++)
        board.fill(color, v * width + x, v * width + x + w);
}
function text(label, x, y, scale, color, alignment = 'left') {
    const size = (label.length * 6 - 1) * scale;
    if (alignment === 'center') x -= Math.floor(size / 2);
    if (alignment === 'right') x -= size;
    for (const chr of label) {
        const glyph = glyphs[chr];
        for (let u = 0; u < 5; u++) {
            const column = parseInt(glyph.slice(2 * u, 2 * u + 2), 16);
            for (let v = 0; v < 7; v++) {
                if (column & (1 << v)) rect(x + u * scale, y + v * scale, scale, scale, color);
            }
        }
        x += 6 * scale;
    }
}

text('FOUNDRY', 40, 30, 5, cream);
text('/ 2027', 280, 30, 5, bronze);
text(`INVENTORY   /   ${icons.length} ITEMS   /   16 X 16 PX`, width - 40, 45, 2, cream, 'right');
for (const [row, [heading, ids]] of groups.entries()) {
    const top = 104 + row * 235;
    const group = ids.split(' ').map(id => icons.find(icon => icon.id === id));
    text('0' + (row + 1), 40, top, 2, bronze);
    text(heading, 86, top, 2, teal);
    const start = 100 + heading.length * 12;
    rect(start, top + 6, width - start - 40, 2, line);
    for (const [i, sprite] of group.entries()) {
        const cx = Math.round(width / 2 + (2 * i + 1 - group.length) * (520 / group.length));
        // Eightfold nearest-neighbor enlargement, with a quiet steel backdrop.
        rect(cx - 76, top + 28, 152, 144, 0x26343e);
        for (let n = 0; n < 256; n++) {
            const rgb = sprite.pixels[n];
            if (rgb !== null) rect(cx - 64 + (n % 16) * 8, top + 36 + (n >> 4) * 8, 8, 8, rgb);
        }
        text(sprite.label, cx, top + 182, 2, 0xd2dddf, 'center');
    }
}
png(sheet, width, height, board);
console.log('Wrote ' + icons.length + ' Foundry item textures and docs/foundry/items.png');
