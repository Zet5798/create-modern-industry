// Exposed primary circuit materials, portals, vessels and charges.
// Called by items.cjs so the barrel colors and piping labels stay in sync.
module.exports = ({icon, bucket, lip, valve, ramps, png, textures}) => {
    const path = require('node:path');
    const ramp = hex => hex.split(' ').map(value => parseInt(value, 16));
    ramps.melt = ramp('3a1720 701e29 aa3026 d95228 ef7532 ffa450 ffc778 ffe2aa');
    ramps.plasma = ramp('4a1f22 9c4022 d67826 f8a330 ffce4c ffe777 fff6b5 ffffee');
    ramps.vent = ramp('201831 453054 71477f 9766ac b68bcd d3a6e2 ecd2f8 fff2ff');
    ramps.supercrit = ramp('4a3a18 7a5f24 ad8834 dbb44c f2d46e ffeb99 fff6cc fffff2');
    ramps.crit_salt = ramp('5e2c14 964d1c cc7e28 f0b03a ffd460 ffec9c fff8cc ffffff');
    ramps.hp_steam = ramp('2a3d4a 456173 67899e 8db2c7 b4d2e0 d5e8f0 ebf4f8 ffffff');
    ramps.heavy_water = ramp('0c1f3a 15365e 215287 3071b0 4e93cf 7ab7e6 aad4f2 e6f4ff');
    ramps.helium3 = ramp('113033 1a5054 27767a 3aa0a3 64c4c4 98e0dc cbf2ef f2ffff');
    ramps.irrad_salt = ramp('3a2216 6b3a1d a15b29 cf843c eaa95e f7cc8a fde6b8 fffff0');
    ramps.irrad_ash = ramp('281a24 743536 af482f ef742d fca841 ffd56b fff8a2 ffffe5');
    ramps.fused_cry = ramp('231838 402a63 634092 8c5dbf b67ee0 d8a6f5 f0d1ff fff5ff');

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

    // Deep glass sight window with a brass collar. Chevrons count steam
    // stages, while helium has a single diamond and a separate control wheel.
    const pressure = [
        '.....AAAAAA', '....AHGFFEDA', '.....00EC00', '...005ADB4300',
        '..076665544430', '.07541222212320', '.0F0ghffffed0D0', '.0B0743333320B0'
    ];
    const flask = [
        '......0000', '..AA.0HGFDA', '.AHGA0DBCA0AA', '..AB0023210GDA',
        '...0GFEEDDCA0', '..074322222330', '..0H0ghffed0E0', '..0D06554320B0'
    ];
    const sealed = [
        '..0F0gedddc0C0','..060fddddc030','..050eddddc020','..040eddddc020',
        '..030dccccc010','..0G0baaaab0C0','...0765544320','....00000000'
    ];
    function canister(id, label, material, lid, mark) {
        const rows = [...lid, ...sealed];
        mark.forEach((line,i) => {
            const row = rows[8+i];
            rows[8+i] = row.slice(0,5) + line + row.slice(11);
        });
        icon(id+'_bucket',label,rows,'steel',material,'brass');
    }
    canister('pressurized_steam','PRESSURIZED STEAM','hp_steam',pressure,
        ['hfdddc','feaadc','faeeac','gedddc','edcccb']);
    canister('supercritical_steam','SUPERCRITICAL STEAM','supercrit',pressure,
        ['hfaafc','gaeeac','gfaafc','faeeac','edcccb']);
    canister('helium_3','HELIUM 3','helium3',flask,
        ['hgddec','gdaadc','gabhae','fcaadc','edcccb']);
    const linedLip = [
        '', '....00000000', '...0fdhgfecb0', '..0HGGFFFFEDB0',
        '.0G1cdeefedc1D0', '.0FfhhggggffeC0', '.0D5eddddcba4C0', '.0B1766655431B0'
    ];
    bucket('critical_molten_salt','CRITICAL SALT','crit_salt',linedLip,['.x.','x#x','xxx']);
    bucket('heavy_water','HEAVY WATER','heavy_water',lip,['.#.','##.','###']);

    // Cleaved salt, friable carbon with trapped embers, and twinned prisms.
    icon('irradiated_salt','IRRADIATED SALT',[
        '', '......000', '.....0hgf00', '....0ghgffe0', '....0fgeedb0',
        '..000efeddc0.00', '.0hgf0ddcca00gf0', '.0gfe0ba00c0fec0',
        '.0efd00hgfa0ecc0', '..0ca0ggedb0ca0', '.00b0hfeddcb00',
        '0hg0c0edcdc0ef0', '0ec0bc0ccbb0ca0', '.00.0ba0000.00','.....00'
    ], 'steel', 'irrad_salt', 'brass');
    icon('irradiated_ash','IRRADIATED ASH',[
        '', '', '..........0', '.....00..0e0', '....0540..0',
        '...04322000', '...032d01330', '.0044e0125430',
        '.053321432c200', '043c121210b3300','031221c01221120',
        '0b012100de1100', '.001b3110000', '...00100..0','......0'
    ], 'iron', 'irrad_ash', 'brass');
    icon('fused_salt_crystal','FUSED CRYSTAL',[
        '........00', '.......0hg0', '......0hgfe0', '.....0hgfed0',
        '...0.0ffged0', '..0g00dgfec0.0', '..0hfe0geec00g0',
        '..0gfd0hfec0hfc0', '...0ef0ged0gfd0', '...0df0ged0eec0',
        '....0e0fd0dec0', '..0gf0cdb0cb0', '...0d0baabb0', '....0cbbba0',
        '.....00000'
    ], 'steel', 'fused_cry', 'brass');
    // Open frame and energized insert share the same two side coils.
    const cage = [
        '.....000000', '....0GFEEDC0','....02765410','...0HGFEEDCB0',
        '..043221112330','.0G5000000003D0','.0E40......02C0','.0D30......02B0',
        '.0D30......02B0','.0E40......02C0','.0F5000000003D0','..043211112330',
        '...0HGFEEDCB0','....06544310','.....000000'
    ];
    icon('incomplete_catalytic_capsule','CATALYTIC FRAME',cage, 'steel','helium3','brass');
    icon('catalytic_fusion_capsule','CATALYTIC CAPSULE',[
        '.....000000','....0GFEEDC0','...0076544200','..0HGGFEEDDCB0',
        '..06aafhhdaa30','.0G5achhhfdc3D0','0F63chgeefge22C0','0C43agdhhgdd22B0',
        '0C43aechhgdb22B0','0D53begeefec22B0','.0G5abegffcb3C0',
        '..06aaceedbb20','..0HGGFEEDDCB0','...0065543200','....0GFEEDC0','.....000000'
    ], 'steel','helium3','brass');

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
        molten_salt:ramps.melt, superheated_molten_salt:ramps.plasma,
        vent_gas:ramps.vent
    }))for(const flow of [false,true]){
        paint('fluid/'+fluid+(flow?'_flow':'_still'),(x,y)=>{
            const a=x*Math.PI/8, b=y*Math.PI/8;
            const wave=flow? Math.sin(3*a+Math.sin(b))+Math.sin(5*a-b)
                : Math.sin(2*a+b+Math.cos(2*b))+Math.cos(a-3*b+Math.sin(a));
            const band=Math.floor((wave+2)*1.45);
            return palette[Math.min(7,band+(fluid==='superheated_molten_salt'?2:1))];
        });
    }

    require('./thermal-fluids.cjs')({ramps, textures, png});
    require('./thermal-art.cjs')({paint, ramps, sheet(name, pixels) {
        png(path.join(textures, '..', 'block', name + '_connected.png'), 128, 128, pixels);
    }});
};
