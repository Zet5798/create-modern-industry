// Exposed primary circuit materials, portals, vessels and charges.
// Called by items.cjs so the barrel colors and piping labels stay in sync.
module.exports = ({icon, bucket, lip, valve, ramps, png, textures}) => {
    const path = require('node:path');
    const ramp = hex => hex.split(' ').map(value => parseInt(value, 16));
    ramps.melt = ramp('3a1720 701e29 aa3026 d95228 ef7532 ffa450 ffc778 ffe2aa');
    ramps.plasma = ramp('4a1f22 9c4022 d67826 f8a330 ffce4c ffe777 fff6b5 ffffee');
    ramps.vent = ramp('201831 453054 71477f 9766ac b68bcd d3a6e2 ecd2f8 fff2ff');

    // The primary charge has a single glowing band. The high-yield capsule
    // has an extra pair of shock collars, rounded tips and a violet core.
    icon('incomplete_pulse_charge','CHARGE SHELL',[
        '', '', '.....000000', '...0055432200', '...0730111030', '...0544333320',
        '...0111222210', '...0G5....4D0', '...0F4....3C0', '...0E4....3C0',
        '...0E311112B0', '...0544333320', '...0766655430', '....03222210', '.....000000'
    ], 'steel', 'enamel', 'brass');
    icon('standard_pulse_charge','PULSE CHARGE',[
        '......0000', '.....0GGED0', '....00544300', '...0076665300', '...0754433320',
        '...0GHHGFEEC0', '...0122222210', '...0bhgfedca0', '...0bgfhedca0',
        '...0112222110', '...06HGFEEDC0', '...0654433320', '...0766655430',
        '....03222210', '.....0EDDC0', '......0000'
    ], 'steel', 'melt', 'brass');
    icon('incomplete_fusion_capsule','CAPSULE FRAME',[
        '', '', '....00000000', '...0HGFEEDCB0', '...0D221112B0', '..00C344332C00',
        '..0630....0230', '..0420....0140', '..0320....0130', '..0430....0230',
        '..00G212211D00', '...0F766553C0', '...0E433222C0', '....0EDDDCB0', '.....000000'
    ], 'steel', 'enamel', 'brass');
    icon('high_yield_fusion_capsule','FUSION CAPSULE',[
        '......0000', '.....0hgfd0', '....00654300', '...0HGGFEDCB0', '...0E665443B0',
        '..00G211112D00', '.06H0cfhhfc0F30', '.04F0efhhge0D20', '.03D0effgge0C20',
        '.02C0bdffeb0C10', '..00G312213D00', '...0HGGFEDCB0', '...0E554332B0',
        '....00332200', '.....0efdc0', '......0000'
    ], 'steel', 'vent', 'brass');
    bucket('molten_salt','MOLTEN SALT','melt',lip,['#.#','.#.','###']);
    bucket('superheated_molten_salt','SUPERHEATED SALT','plasma',lip,['.x.','xxx','x.x']);
    bucket('vent_gas','VENT GAS','vent',valve,['xxx','x.x','.x.']);

    // v2.0 Salt Dome Probe: symmetric brass-bezeled seismic compass with warm pink-salt crystal core.
    ramps.rose_salt = ramp('3a1b24 683040 9c4d5e c97482 e39fa6 f2c3c6 fce3e2 fffff8');
    icon('salt_dome_probe','SALT DOME PROBE',[
        '.....00000',
        '...00HGGGD00',
        '..0H544344D0',
        '..0G4aeeeaC0',
        '.0G4aefhfeaC0',
        '.0F3afhhfaB0',
        '.0E3aefhfeaB0',
        '.0D2acfeecaB0',
        '..0C223322B0',
        '..00B1111B00',
        '....065430',
        '....054320',
        '.....0430',
        '.....0320',
        '......00',
        '......00'
    ], 'steel', 'rose_salt', 'brass');

    function paint(id, color) {
        const pixels = Array.from({length:256}, (_,i) => color(i%16, i>>4));
        if (!pixels.every(c => c===null || Number.isInteger(c))) throw Error('Bad texel on '+id);
        png(path.join(textures,'..',id+'.png'), 16, 16, pixels);
    }
    const {steel,brass,enamel,salt,iron,copper} = ramps;
    const gradient = ramp('242332 403546 664950 975e55 c07f65 dfa082 f3c7ac fff2df');
    paint('block/rock_salt',(x,y) => {
        // Interlocking crystals. Steps and occasional ferric inclusions run
        // through the block instead of outlining every edge with mortar.
        const level = Math.floor(y / 4);
        const u=(x + [2,0,1,3][level]) % 4;
        const v=(y + (x%5===1 ? 1 : 0))%4;
        const vein=((x - (y>>1)+16)%16);
        const r=(x*73+y*37+(x*y*59))%31;
        const face=((x+2*level)>>2)+level*3;
        const tone=(u===0 ? -1 : v===0 ? 1 : 0) + (r<4?1:r>27?-1:0);
        if(vein<=1 && r<17)return gradient[r%3+4];
        if(face%4===0)return gradient[Math.min(7,6+tone)];
        return salt[4+tone+(face%3===0?1:0)];
    });
    require('./pacer-ctm.cjs').generate(path.join(textures,'..','block'));
    // Opposing sine bands tile at 16 px. Narrow vertical streaks on the
    // flowing variant preserve the direction of falling liquid.
    for(const [fluid,palette] of Object.entries({
        molten_salt:ramps.melt, superheated_molten_salt:ramps.plasma, vent_gas:ramps.vent
    }))for(const flow of [false,true]){
        paint('fluid/'+fluid+(flow?'_flow':'_still'),(x,y)=>{
            const a=x*Math.PI/8, b=y*Math.PI/8;
            const wave=flow? Math.sin(3*a+Math.sin(b))+Math.sin(5*a-b)
                : Math.sin(2*a+b+Math.cos(2*b))+Math.cos(a-3*b+Math.sin(a));
            const band=Math.floor((wave+2)*1.45);
            return palette[Math.min(7,band+(fluid==='superheated_molten_salt'?2:1))];
        });
    }
};
