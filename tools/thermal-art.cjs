// The same 16x16 projection is used by the shell, raised ribs and pipe collars
// in ThermalModels. Pipe mouths stay dark even when no fluid is available.
module.exports = ({paint, ramps, sheet}) => {
    const {steel, iron, brass, copper, enamel, heavy_water, melt, plasma} = ramps;
    paint('block/catalytic_jacket', (x,y) => {
        const d = Math.min(y,15-y);
        const u = Math.min(x,15-x);
        if (d === 4 || d === 5) return brass[u < 6 ? 2 : d === 4 ? 5 : 3];
        if (d < 4) return d === 2 ? enamel[2] : ramps.helium3[4];
        return ramps.helium3[u === 6 ? 3 : d === 7 ? 7 : 5];
    });
    const dark = 0x141923;
    const ceramic = [0x292432,0x514138,0x877557,0xb9a382,0xe4cca5,0xffefce,0xfffaed];
    const steam = [0x233141,0x40556a,0x7d99a0,0xabc0bc,0xd4e3d6,0xfff1cc,0xfffef0];

    // Small paired arrows either point at the socket (feed) or away (draw).
    function socket(x, y, color, feed, trim) {
        const a = Math.abs(x - 7.5), b = Math.abs(y - 7.5);
        const radial = Math.max(a, b), sum = a + b;
        const lit = x + y < 15;
        if (b >= 4.5 && b <= 5.5 && a <= 1.5)
            return (a === .5) === ((b === 4.5) === feed) ? color[6] : dark;
        if (radial > 3.5 || sum > 5) return;
        if (radial === 3.5 || sum === 5) return trim[lit ? 5 : 2];
        if (radial === 2.5 || sum === 4) return color[lit ? 5 : 3];
        if (sum === 3) return iron[1];
        return y === 9 ? color[2] : (y === 6 ? iron[2] : dark);
    }

    function face(name, type, color, feed) {
        const cell = name === 'thermal_accumulator';
        const cap = type === 'top' || type === 'bottom';
        const panel = (x, y) => {
            const u = Math.min(x,15-x), v = Math.min(y,15-y);
            const d = Math.min(u,v), light = x+y<15;
            // The dark posts frame an insulated, stepped pressure drum.
            if (cell) {
                if (d===0) return dark;
                if (u===1 && v===1) return brass[4];
                if (v===1) return copper[y===1?4:2];
                if (u===1) return iron[x===1?2:1];
                if (!cap && v===2) return copper[y===2?5:3];
                if (!cap && v===3) return u===3 ? brass[5] : copper[1];
                if (cap && d===2) return u+v<6 ? iron[2] : copper[3];
                if (cap && d===3 && u+v<8) return brass[1];
                if (u>=5 && v>=5 && u+v>=11) {
                    if (u+v===11 || u===5 || v===5) return iron[light?3:1];
                    if (u===6 || v===6) return color[light?5:3];
                    return dark;
                }
                // Paired in/out marks engraved in the ivory insulation.
                if (u>=6 && (v===4 || v===5))
                    return (u===7) === ((v===5)===feed) ? copper[1] : ceramic[5];
                if (u===2) return ceramic[x===2?3:1];
                if (u===3) return ceramic[x===3?5:2];
                if (u===4) return ceramic[x===4?6:3];
                if (u+v===10) return dark;
                return ceramic[light?5:4];
            }
            if (d===0) return x===0 || y===0 ? iron[2] : dark;
            if (u===1 && v===1) return brass[5];
            if (v===1) return u===2 ? iron[1] : enamel[y===1?4:2];
            if (u===1) return iron[x===1?4:2];
            const port = socket(x, y, color, feed, brass);
            if (port !== undefined) return port;
            if (cap) {
                if (d===2) return enamel[light ? 2 : 1];
                if (u===3 && v===3) return steel[5];
                if (u===3 || v===3) return enamel[light?4:3];
                return (u+v===8) ? dark : iron[2];
            }
            // Twin bright drawn-copper tubes in a shadowed tube bank.
            if (u <= 3) {
                if (v===2 || v===5) return iron[v===2?2:1];
                if (v===3) return brass[u===2?5:3];
                if (v===4) return copper[2];
                return copper[x%2===0 ? 5 : 2];
            }
            if (v===2) return dark;
            if (v===3) return enamel[y===3?4:2];
            if (u===4 && v===4) return steel[5];
            return enamel[light ? 2 : 1];
        };
        // Extend the cladding through interior edges. Retain the sockets and
        // stepped relief, and put fasteners only where two outer rails meet.
        const id = name + '_' + type;
        const {base, sheet: atlas} = require('./pacer-ctm.cjs').buildSheet((c,x,y) => {
            const u = Math.min(x,15-x), v = Math.min(y,15-y);
            const across = x < 8 ? c.left : c.right;
            const along = y < 8 ? c.up : c.down;
            const corner = y < 8 ? (x < 8 ? c.topLeft : c.topRight)
                                 : (x < 8 ? c.bottomLeft : c.bottomRight);
            if (u < 2 && v < 2 && across && along && !corner)
                return u === 1 && v === 1 ? brass[5] : iron[1];
            // The four quadrants of a shared joint form one brass tie bolt.
            if (u < 2 && v < 2 && across && along && corner) {
                if (u + v === 2) return cell ? ceramic[4] : enamel[3];
                if (u + v === 1) return cell ? copper[2] : enamel[1];
                return brass[y > 8 ? 5 : 3];
            }
            if (u < 2 && !across) return panel(x, v < 2 && along ? 7 : y);
            if (v < 2 && !along) return panel(u < 2 && across ? 7 : x, y);
            if (u < 2 && across) {
                if (cell && !cap && (v === 2 || v === 3)) return panel(5,y);
                return cell ? ceramic[4] : enamel[3];
            }
            if (v < 2 && along) {
                if (!cell && !cap && u < 4) return panel(x,7);
                if (cell && !cap && u >= 5 && v === 0) return ceramic[y < 8 ? 3 : 5];
                return cell ? ceramic[4] : enamel[3];
            }
            if (cell && across && u <= 4 && v >= 4) return ceramic[4];
            return panel(x,y);
        });
        paint('block/' + id, (x,y) => base[16*y+x]);
        sheet(id, atlas);
    }

    // Five UV rows, 0..4 lit ceramic inserts at the existing heat tiers.
    const lights = [dark, 0xe97743, 0xffad44, 0xffdf71, 0xfffece];
    paint('block/casing_heat', (x,y) => {
        const tier = Math.floor(y / 3), row = y % 3;
        if (tier > 4) return dark;
        if (x < 2 || x >= 14) return brass[row === 0 ? 5 : row === 1 ? 3 : 1];
        if (row !== 1 || (x-2)%3===0) return dark;
        return Math.floor((x-2)/3) < tier ? lights[tier] : iron[2];
    });
    paint('block/thermal_recess', (x,y) => iron[(x+y)%8===0 ? 2 : 1]);
    face('flash_exchanger','front',steam,false);
    face('flash_exchanger','top',steam,false);
    face('flash_exchanger','side',heavy_water,true);
    face('flash_exchanger','back',plasma,true);
    face('flash_exchanger','bottom',melt,false);
    face('thermal_accumulator','front',plasma,false);
    face('thermal_accumulator','side',melt,true);
    face('thermal_accumulator','top',plasma,true);
    face('thermal_accumulator','bottom',melt,false);
};
