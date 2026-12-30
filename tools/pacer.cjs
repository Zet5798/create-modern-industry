// PACER hardware. North faces the service side. The two movable shutters
// are half leaves, mirrored about the bore by the client renderer.
module.exports = ({begin, box, rawBox, ensureTile, rims, stud, gauge, rot, bearings, flank}) => {
    const ring = (axis,r,t,a,b,m) => rims(axis,[8,8,8],r,t,a,b,m);
    function plate(m,y,h,opening,faces={}) {
        for(const x of [0,16-opening]) box(m,x,y,0,x+opening,y+h,16,faces);
        for(const z of [0,16-opening]) box(m,opening,y,z,16-opening,y+h,z+opening,faces);
    }
    function feet(y){
        for(const x of [1,14])for(const z of [1,14])stud(x,y,z,'steel');
    }

    begin('drop_breech');
    plate('iron',1,12,4,{north:'iron.bolts',south:'iron.bolts',west:'iron.beam',east:'iron.beam'});
    plate('teal',13,2,4,{north:'brass.hazard',south:'brass.hazard'});
    plate('steel',0,1,3.8);
    ring('y',6.9,1.35,15,16,'brass');
    ring('y',5.55,1.32,14.95,15.65,'black');
    feet(15);
    begin('drop_breech_hatch');
    box('pewter',4.01,1.32,4,8,2.4,12,{down:'pewter.beam',up:'pewter.grate'});
    box('brass.hazard',6.7,.45,4.2,7.99,1.32,11.8);
    box('teal',4.06,.65,6,6.7,1.32,10);

    begin('sump_drain');
    box('iron',0,2,0,16,14,16,{north:'iron.bolts',south:'iron.bolts',east:'iron.bolts',west:'iron.bolts'});
    box('black',.1,14,.1,15.9,14.18,15.9);
    ring('y',7,1.35,14.12,16,'copper');
    for(let i=-2;i<=2;i++){
        const w=Math.abs(i)===2?3.9:5.72;
        box('steel',7.46+i*2.15,14.2,8-w,8.54+i*2.15,15.75,8+w,{up:'steel.flute'});
    }
    feet(14.5);
    box('brass',3,1,3,13,2,13,{down:'brass.bolts'});
    box('fire',5,0,5,11,1,11,{down:'fire.port'});

    begin('spray_nozzle');
    box('pewter',0,0,3.4,16,16,14,{north:'teal.bolts',south:'iron.bolts'});
    box('copper',3,3,14,13,13,15,{south:'copper.bolts'});
    box('red',5,5,15,11,11,16,{south:'red.port'});
    box('iron',2,3,1.55,14,13,3.4,{north:'black.vent'});
    for(const x of [2.4,6.4,10.4]) {
        box('brass',x,4,.63,x+3.2,11.8,1.55,{north:'brass.flute'});
        box('copper',x+.27,2.85,.1,x+2.93,5.64,1.65,{north:'fire.port',down:'fire.port'});
    }
    for(const x of [1,14])for(const y of [1,14])stud(x,y,2.4);

    begin('blast_valve');
    for(const y of [0,14])box('copper',3,y,3,13,y+2,13,{up:'brass.port',down:'brass.port'});
    for(const y of [2,9.3]) {
        box('iron',2,y,2,14,y+4.7,14,{west:'teal.bolts',east:'teal.bolts',north:'teal.bolts',south:'teal.bolts'});
        box('copper',4.5,y+.48,1.45,11.5,y+4.05,2,{north:'brass.flute'});
    }
    for(const x of [0,13]){
        box('black',x,3,1,x+3,13,15,{north:'iron.beam',south:'iron.beam'});
        box('brass',x+.32,6.25,.5,x+2.68,9.75,15.5,{north:'brass.hazard',south:'brass.hazard'});
    }
    box('steel',1.8,7.46,12,14.2,8.54,13);
    begin('blast_valve_gate');
    box('steel',4.6,6.8,1.84,8,9.2,12.5,{north:'red.lamp',south:'brass.hazard'});
    box('red',5.01,6.98,1.28,7.99,9.02,1.84,{north:'red.lamp'});

    begin('pacer_console');
    box('iron',0,0,4,16,16,16,{south:'iron.vent',west:'teal.bolts',east:'teal.bolts',up:'teal.bolts'});
    box('teal',.3,.3,2.5,15.7,15.7,4.1,{north:'teal.bolts'});
    box('black',1.4,7,2,14.6,14.5,2.5);
    gauge(11,10.75,.7,6);
    box('black',1,1,.4,15,6.5,3);
    box('copper',1.25,4.44,.15,14.75,6.4,.4,{north:'brass.hazard'});
    box('enamel',1.5,1.3,0,7,4,.4,{north:'jade.vent'});
    for(let i=0;i<3;i++)box(['steel','brass','red'][i],8+i*2.07,1.58,0,9.78+i*2.07,3.6,.4);
    // Lamp is mounted in the left half of the black upper fascia by the BE.
    for(const y of [1.4,13.55])for(const x of [.55,14.45])stud(x,y,1.55,'steel');

    for(const high of [false,true]){
        begin('pacer_charge_'+(high?'high_yield':'standard'));
        const fill=high?'violet':'fire';
        box('iron',6,3,6,10,13,10);
        box(fill,5.65,6,5.65,10.35,10,10.35,
            {north:fill+'.lamp',south:fill+'.lamp',west:fill+'.lamp',east:fill+'.lamp'});
        for(const y of [4.5,10])box('brass',5.32,y,5.32,10.68,y+1.5,10.68,{up:'brass.port'});
        if(high)for(const y of [2,12])box('brass',6.5,y,6.5,9.5,y+2,9.5);
        for(const x of [5.15,10.17])for(const z of [5.15,10.17])
            box(high?'brass':'steel',x,5,z,x+.68,11,z+.68);
    }

    begin('heat_exchanger');
    box('black',2,2,3,14,14,13,{north:'iron.vent',south:'iron.vent'});
    for(const y of [1,12.5])box('teal',1,y,1,15,y+2.5,15,{north:'teal.bolts',south:'teal.bolts',up:'teal.bolts'});
    // Twin exposed tube banks share a return elbow. White = steam, red =
    // inlet salt, blue = water. The lower copper neck takes the return.
    for(const x of [1.52,3.85,10.2,12.53])for(const z of [1.27,12.76]){
        box('copper',x,3.5,z,x+1.93,12.5,z+1.97,{north:'copper.flute',south:'copper.flute'});
        for(const y of [4,11.04])box('brass',x-.15,y,z-.15,x+2.08,y+.96,z+2.12);
    }
    for(const y of [0,15])box(y?'white':'copper',5,y,5,11,y+1,11,{down:'copper.port',up:'white.port'});
    box('white',5,5,.25,11,11,3.65,{north:'white.port'});
    box('fire',5,5,12.35,11,11,16,{south:'fire.port'});
    flank(0,'blue');flank(1,'blue');

    begin('gas_scrubber');
    box('enamel',2,1.15,1.65,14,13.5,12.25,{north:'enamel.bolts',up:'teal.bolts'});
    box('iron',1.5,0,1.5,14.5,1.15,13,{up:'iron.bolts'});
    box('black',3,3,1,13,13,1.7,{north:'iron.vent'});
    box('copper',5,5,0,11,11,1,{north:'copper.port'});
    for(let x of [2,11])box('copper',x,13.5,5,x+3,14.68,11,{up:'copper.flute'});
    box('brass',4.75,13.5,4.75,11.25,16,11.25,{up:'brass.port'});
    box('black',2.4,2.4,12.25,13.6,13.6,12.7);
    ring('z',6.65,1.44,12.32,15.4,'teal');
    ring('z',6.47,.84,15.4,16,'brass');
    bearings();
    begin('scrubber_fan');
    for(let angle of [0,45]){
        const R=angle?rot('z',45,8,8,8):null;
        box('steel',3.04,7.21,12.89,12.96,8.79,14.5-angle*.002,{},R);
        box('copper',7.21,3.04,12.85,8.79,12.96,14.62-angle*.002,{},R);
    }
    box('brass',6.29,6.29,12.77,9.71,9.71,15.46,{south:'brass.port'});

    // Reserve the exact atlas tile IDs generated by the original Mega Turbine definitions so all 94 mill_*.png
    // sheets remain byte-identical while emitting the upgraded 5x5x1 shroud, hub, shaft, and 12-blade rotor.
    for (const [k,w,h] of [
        ['black.bolts',16,16],['iron.port',16,16],['iron',10,16],['white.port',16,10],['sky.port',16,10],
        ['teal',6,2],['teal',6,6],['teal',2,6],['brass',6,1],['brass',2,1],['brass',6,2],['brass',1,6],['brass',2,6],['brass',1,2],
        ['brass.port',5,5],['brass',5,5],['brass',6,5],['brass',5,6],['iron.bolts',3,3],['pewter',3,3],['pewter',5,3],['pewter',3,5],['brass',1,1],
        ['steel.port',3,3],['iron',16,3],['iron',3,16],['enamel',6,2],['enamel',2,2],['enamel',2,6],['copper',2,5],['copper',5,2],['steel',4,2],['steel',2,2],
        ['copper.flute',5,2],['copper',5,2],['copper',4,2],['copper',5,4],['brass',3,2],['brass',4,2],['brass',3,4],
        ['steel',2,5],['steel',4,5],['steel',2,4],['brass',2,3],['brass',4,3],['brass',2,4],
        ['brass.port',6,6],['brass',7,6],['brass',6,7],
    ]) ensureTile(k,w,h);

    begin('mega_turbine', true);
    // Heavy central bearing hub so all 12 blades radiate cleanly from the center.
    rawBox(3,3,2,13,13,14,null,'black.hub_12_12','iron.port_16_16','iron_10_16','iron_10_16','iron_10_16','iron_10_16');
    rawBox(2,2,0.5,14,14,2.5,null,'iron.port_5_5','black.hub_12_12','steel.port_3_3','steel.port_3_3','steel.port_3_3','steel.port_3_3');
    rawBox(2,2,13.5,14,14,15.5,null,'black.hub_12_12','black.bolts_16_16','steel.port_3_3','steel.port_3_3','steel.port_3_3','steel.port_3_3');
    rawBox(4.5,4.5,0,11.5,11.5,16,null,'brass.port_6_6','brass.port_6_6','copper_7_7','copper_7_7','copper_7_7','copper_7_7');

    begin('mega_turbine_shroud', true);
    // 3x3 octagonal copper/brass shroud (bounds strictly inside [-16..32]) + 4 corner gussets.
    const diag=rot('z',45,8,8,8);
    const span=[28.2,31.8,-15.8,-12.2];
    for(let pass=0;pass<2;pass++){
        const tilt=pass===0?null:diag, z0=pass===0?2.8:2.9, z1=pass===0?13.2:13.1;
        rawBox(-2,span[0],z0,18,span[1],z1,tilt,'copper_7_7','copper_7_7','copper_7_7','copper_7_7','copper.bolts_6_6','copper.bolts_6_6');
        rawBox(-2,span[2],z0,18,span[3],z1,tilt,'copper_7_7','copper_7_7','copper_7_7','copper_7_7','copper.bolts_6_6','copper.bolts_6_6');
        rawBox(span[2],-2,z0,span[3],18,z1,tilt,'copper_7_7','copper_7_7','copper.bolts_6_6','copper.bolts_6_6','copper_7_7','copper_7_7');
        rawBox(span[0],-2,z0,span[1],18,z1,tilt,'copper_7_7','copper_7_7','copper.bolts_6_6','copper.bolts_6_6','copper_7_7','copper_7_7');
        for(const bz0 of [2,12.6]){
            const bz1=bz0+1.4;
            rawBox(-1.6,27.6,bz0,17.6,29,bz1,tilt,'brass_6_6','brass_6_6','brass_4_4','brass_4_4','brass_6_6','brass_6_6');
            rawBox(-1.6,-13,bz0,17.6,-11.6,bz1,tilt,'brass_6_6','brass_6_6','brass_4_4','brass_4_4','brass_6_6','brass_6_6');
            rawBox(-13,-1.6,bz0,-11.6,17.6,bz1,tilt,'brass_6_6','brass_6_6','brass_6_6','brass_6_6','brass_4_4','brass_4_4');
            rawBox(27.6,-1.6,bz0,29,17.6,bz1,tilt,'brass_6_6','brass_6_6','brass_6_6','brass_6_6','brass_4_4','brass_4_4');
        }
    }
    for(const sx of [0,1])for(const sy of [0,1]){
        const cx0=sx===0?-16:23, cx1=sx===0?-7:32, cy0=sy===0?-16:23, cy1=sy===0?-7:32;
        rawBox(cx0,cy0,4,cx1,cy1,12,null,'black.bolts_16_16','black.bolts_16_16','black_6_6','black_6_6','black_6_6','black_6_6');
        const bx0=sx===0?-12.5:23.5, bx1=sx===0?-7.5:28.5, by0=sy===0?-12.5:23.5, by1=sy===0?-7.5:28.5;
        rawBox(bx0,by0,3,bx1,by1,13,null,'iron_6_6','iron_6_6','iron_6_6','iron_6_6','iron_6_6','iron_6_6');
    }

    // A hollow truss housing exposes the inlet and exhaust manifolds of
    // the front casing pair. The lower copy is flipped about the shaft.
    begin('mega_manifold');
    box('copper',5,0,5,11,15,11,{west:'copper.flute',east:'copper.flute'});
    for(const y of [2,11])box('brass',4.4,y,4.4,11.6,y+2,11.6);
    box('steel',4,15,4,12,16,12,{up:'steel.port'});
    box('black',5.51,5,1.55,10.49,11,5,{north:'white.vent'});

    begin('mega_turbine_shaft', true);
    // Thickened 10x10 steel shaft core with 14x14 flanged collars matching the 5x5x1 Mega Turbine hub.
    rawBox(3,3,0,13,13,16,null,'iron.port_16_16','iron.port_16_16','iron_10_16','iron_10_16','iron_10_16','iron_10_16');
    rawBox(1,1,0.2,15,15,2.7,null,'black.bolts_16_16','black.hub_12_12','steel.port_3_3','steel.port_3_3','steel.port_3_3','steel.port_3_3');
    rawBox(1,1,13.3,15,15,15.8,null,'black.hub_12_12','black.bolts_16_16','steel.port_3_3','steel.port_3_3','steel.port_3_3','steel.port_3_3');
    rawBox(4.5,4.5,0,11.5,11.5,16,null,'brass.port_6_6','brass.port_6_6','brass_6_6','brass_6_6','brass_6_6','brass_6_6');
    rawBox(6.2,1.5,2.7,9.8,14.5,13.3,null,'steel_4_2','steel_4_2','copper_7_7','copper_7_7','steel_4_2','steel_4_2');
    rawBox(1.5,6.2,2.7,14.5,9.8,13.3,null,'steel_4_2','steel_4_2','steel_4_2','steel_4_2','copper_7_7','copper_7_7');

    // 4 radial copper/brass/steel blades (rendered 3x at 0, 30, 60 deg = 12 blades; tip r=19.2 px clears 20.0 px inner lip).
    begin('mega_turbine_rotor', true);
    rawBox(12.5,6,5.2,27.2,10,10.8,null,'copper_7_7','copper_7_7','copper_6_6','copper_6_6','copper.bolts_6_6','copper.bolts_6_6');
    rawBox(22.8,5.7,4.9,26.8,10.3,11.1,null,'brass_6_6','brass_6_6','brass_4_4','brass_4_4','brass_6_6','brass_6_6');
    rawBox(12.5,7.2,4.5,20.5,8.8,11.5,null,'black_6_6','black_6_6','black_6_6','black_6_6','black_6_6','black_6_6');
    rawBox(-11.2,6,5.2,3.5,10,10.8,null,'copper_7_7','copper_7_7','copper_6_6','copper_6_6','copper.bolts_6_6','copper.bolts_6_6');
    rawBox(-10.8,5.7,4.9,-6.8,10.3,11.1,null,'brass_6_6','brass_6_6','brass_4_4','brass_4_4','brass_6_6','brass_6_6');
    rawBox(-4.5,7.2,4.5,3.5,8.8,11.5,null,'black_6_6','black_6_6','black_6_6','black_6_6','black_6_6','black_6_6');
    rawBox(6,12.5,5.2,10,27.2,10.8,null,'copper_7_7','copper_7_7','copper.bolts_6_6','copper.bolts_6_6','copper_6_6','copper_6_6');
    rawBox(5.7,22.8,4.9,10.3,26.8,11.1,null,'brass_6_6','brass_6_6','brass_6_6','brass_6_6','brass_4_4','brass_4_4');
    rawBox(7.2,12.5,4.5,8.8,20.5,11.5,null,'black_6_6','black_6_6','black_6_6','black_6_6','black_6_6','black_6_6');
    rawBox(6,-11.2,5.2,10,3.5,10.8,null,'copper_7_7','copper_7_7','copper.bolts_6_6','copper.bolts_6_6','copper_6_6','copper_6_6');
    rawBox(5.7,-10.8,4.9,10.3,-6.8,11.1,null,'brass_6_6','brass_6_6','brass_6_6','brass_6_6','brass_4_4','brass_4_4');
    rawBox(7.2,-4.5,4.5,8.8,3.5,11.5,null,'black_6_6','black_6_6','black_6_6','black_6_6','black_6_6','black_6_6');
};
