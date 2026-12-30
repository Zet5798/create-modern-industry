// Native atlas animation. Integer frequencies make the last frame blend
// back into frame zero and keep adjacent Create tank faces seamless.
const fs = require('node:fs');
const path = require('node:path');
const assert = require('node:assert/strict');

module.exports = ({ramps, textures, png}) => {
    const {sin, cos, PI} = Math;
    const fluids = [
        ['critical_molten_salt', ramps.crit_salt, 4, (x,y,t) => {
            const vein = sin(2*x + .75*cos(2*y-t)) + cos(2*y + .7*sin(x+t));
            return 3 + 2.4*Math.abs(vein);
        }],
        ['heavy_water', ramps.heavy_water, 5, (x,y,t) =>
            3.2 + sin(3*y + sin(x+t)) + .7*cos(2*x+y-t) + .6*sin(4*y+x+t)],
        ['supercritical_steam', ramps.supercrit, 3, (x,y,t) =>
            5 + 1.4*cos(2*x+y+t+.8*sin(y-t)) + .8*sin(x-3*y-t)],
        ['pressurized_steam', ramps.hp_steam, 4, (x,y,t) =>
            4.3 + 1.2*sin(2*y + .9*sin(2*x+t)) + .65*cos(x-y+t)],
        ['helium_3', ramps.helium3, 5, (x,y,t) =>
            4.4 + 1.1*cos(2*x+y+t) + .65*sin(2*y-x+t) + .5*cos(x+3*y-t)]
    ];
    for (const [name, palette, speed, wave] of fluids) for (const flow of [false,true]) {
        const pixels = [], frames = 8;
        for (let frame=0; frame<frames; frame++) {
            const phase = 2*PI*frame/frames;
            for (let y=0; y<16; y++) for (let x=0; x<16; x++) {
                const u = x*PI/8, v = y*PI/8;
                const value = flow ? wave(u, v-phase, phase)*.7 + 1.3 + .8*sin(4*u+sin(v-phase))
                                   : wave(u, v, phase);
                pixels.push(palette[Math.max(0, Math.min(7, Math.round(value)))]);
            }
        }
        assert(pixels.every(Number.isInteger) && pixels.length === 256*frames);
        const file = path.join(textures,'..','fluid',name+(flow?'_flow':'_still')+'.png');
        png(file,16,16*frames,pixels);
        fs.writeFileSync(file+'.mcmeta', JSON.stringify({animation:{frametime:speed,interpolate:true}},null,2)+'\n');
    }
};
