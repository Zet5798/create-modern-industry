// Rebuild the eleven complete 1.21.1 StructureTemplates used by PACER Ponder.
// Every occupied point belongs to the source structure, including high ports,
// so Ponder's bounds, camera pivot and layer selections match the instructions.
const fs = require('node:fs');
const {gzipSync} = require('node:zlib');
const assert = require('node:assert/strict');

function number(i, bytes=4) {
    const b=Buffer.alloc(bytes);
    if(i<0) b.writeIntBE(i,0,bytes);
    else b.writeUIntBE(i,0,bytes);
    return b;
}
const join = (...parts) => Buffer.concat(parts);
const string = s => join(number(Buffer.byteLength(s),2),Buffer.from(s));
const tag = (name, type, data) => join(number(type,1),string(name),data);
const record = (...entries) => join(...entries,number(0,1));
const list = (name, type, entries) => tag(name,9,join(number(type,1),number(entries.length),...entries));
const vec = (name, xyz) => list(name,3,xyz.map(n=>number(n)));
const frequency = (key,id) => tag(key,10,record(tag('id',8,string(id)),tag('count',3,number(1))));

const only = process.argv.slice(2);
function template(name,width,height,layout,depth=width) {
    if (only.length && !only.includes(name)) return;
    const blocks=[], palette=[], ids=new Map(), locations=new Set();
    function place(x,y,z,id,properties={},data=null) {
        assert(Math.min(x,y,z)>=0 && x<width && z<depth && y<height);
        assert(!locations.has([x,y,z].join()), 'double placement at '+[x,y,z]);
        locations.add([x,y,z].join());
        const key=JSON.stringify({id,properties});
        if(!ids.has(key)) {
            const props=Object.entries(properties).map(([k,v])=>tag(k,8,string(String(v))));
            ids.set(key,palette.length);
            palette.push(record(tag('Name',8,string(id.includes(':')?id:'modernindustry:'+id)),
                tag('Properties',10,record(...props))));
        }
        const nbt=data ? tag('nbt',10,record(tag('id',8,string(id)),...data)) : Buffer.alloc(0);
        blocks.push(record(vec('pos',[x,y,z]),tag('state',3,number(ids.get(key))),nbt));
    }
    for(let x=0;x<width;x++)for(let z=0;z<depth;z++)place(x,0,z,'create:andesite_casing');
    layout(place);
    const raw=tag('',10,record(tag('DataVersion',3,number(3955)),vec('size',[width,height,depth]),
        list('blocks',10,blocks),list('palette',10,palette),list('entities',10,[])));
    fs.writeFileSync('src/main/resources/assets/modernindustry/ponder/'+name+'.nbt', gzipSync(raw,{level:9}));
    console.log(name,blocks.length,'blocks,',palette.length,'states');
}

// Solution mining starts with solid salt. The animation opens the front and
// dissolves the same radius-three sphere as CavityValidator.minedCell.
function saltDeposit(place) {
    for(let x=1;x<=7;x++)for(let y=1;y<=7;y++)for(let z=1;z<=7;z++)
        if(x!==4||y!==7||z!==4)place(x,y,z,'rock_salt');
    for(let y=7;y<=14;y++)place(4,y,4,'borehole_casing',{windowed:true});
    place(4,15,4,'cavity_dissolver',{axis:'x'});
}

template('pacer_cavity',9,16,place=>{
    saltDeposit(place);
    place(5,15,4,'create:shaft',{axis:'x'});
    place(6,15,4,'create:cogwheel',{axis:'x'});
});

function surfaceRow(place,x,y,z) {
    for(let h=1;h<y;h++)place(x,h,z,'borehole_casing',{windowed:true});
    place(x,y,z,'wellhead_flange');
    place(x,y+1,z,'drop_breech');
    place(x,y,z+1,'blast_valve');
    place(x,y,z-1,'pacer_console',{facing:'north'});
    place(x,y,z-2,'gas_scrubber',{facing:'south'});
    place(x-1,y,z-2,'create:shaft',{axis:'x'});
}

template('pacer_dome',11,10,place=>{
    for(let x=0;x<=10;x++)for(let z=0;z<=10;z++){
        const roof=9-Math.max(0,Math.abs(x-5)-2);
        for(let y=1;y<=roof;y++) {
            if(x===5&&z===5&&y===1)continue;
            const side=x===0||x===10;
            const end=z===0||z===10;
            if(y===1)place(x,y,z,'minecraft:stone_bricks');
            else if(y===roof||side||end) {
                // Keep pass-through openings clear for the side steam pipe, scrubber shaft, and closed door.
                if(x===10&&z===6&&y===3)continue;
                if(x===0&&z===3&&y===3)continue;
                if(x===10&&z===4&&(y===2||y===3))continue;
                const frame=end&&(y===roof||side)||side&&y===roof;
                place(x,y,z,frame?'create:industrial_iron_block':'create:framed_glass');
            }
        }
    }
    surfaceRow(place,5,3,5);
    place(5,5,5,'create:chute',{facing:'down',shape:'normal'});
    place(3,2,5,'pressure_relief_valve',{facing:'north',venting:false});
    place(5,2,6,'create:fluid_pipe',{up:true,east:true});
    place(6,2,6,'create:mechanical_pump',{facing:'east'});
    place(7,2,6,'create:fluid_pipe',{west:true,up:true});
    place(7,3,6,'create:fluid_pipe',{down:true,east:true});
    place(8,3,6,'heat_exchanger',{facing:'east'});
    // Sealed penetrations: steam pipe, scrubber drive shaft, and closed Iron Door.
    place(9,3,6,'create:fluid_pipe',{west:true,east:true});
    place(10,3,6,'create:fluid_pipe',{west:true,east:true});
    for(let x=0;x<=3;x++)place(x,3,3,'create:shaft',{axis:'x'});
    place(10,2,4,'minecraft:iron_door',{facing:'west',half:'lower',hinge:'left',open:false,powered:false});
    place(10,3,4,'minecraft:iron_door',{facing:'west',half:'upper',hinge:'left',open:false,powered:false});
    place(4,3,5,'create:display_link',{facing:'west'});
});

// Dedicated mini-scene templates for core PACER v2 components (registered first on each block).
template('cavity_dissolver',9,17,place=>{
    saltDeposit(place);
    place(3,15,4,'create:shaft',{axis:'x'});
    place(2,15,4,'create:cogwheel',{axis:'x'});
    place(4,16,4,'create:fluid_pipe',{down:true,east:true});
    place(5,16,4,'create:mechanical_pump',{facing:'west'});
    place(6,16,4,'create:fluid_tank');
    place(4,15,3,'create:andesite_funnel',{facing:'north',extracting:true,powered:false});
    place(4,14,3,'minecraft:hopper',{facing:'down',enabled:true});
    place(4,13,3,'minecraft:barrel',{facing:'north',open:false});
});

template('drop_breech',5,7,place=>{
    for(let x=0;x<5;x++)for(let z=0;z<5;z++)place(x,1,z,'minecraft:stone');
    // Reveal the linked assembly only after the standalone warning.
    for(let y=2;y<=3;y++)place(2,y,2,'borehole_casing',{windowed:true});
    place(2,4,2,'wellhead_flange');
    place(2,4,1,'pacer_console',{facing:'north'});
    place(2,4,3,'blast_valve');
    place(2,5,2,'drop_breech');
    place(2,6,2,'create:chute',{facing:'down',shape:'normal'});
    place(1,5,2,'minecraft:stone_button',{face:'wall',facing:'west'});
});

template('pressure_relief_valve',7,7,place=>{
    for(let x=0;x<=4;x++)for(let z=0;z<=4;z++)place(x,1,z,'minecraft:stone_bricks');
    for(let x=0;x<=4;x++)for(let z=0;z<=4;z++)for(let y=2;y<=5;y++){
        const back=z===4, side=x===0||x===4, roof=y===5;
        if(!back&&!side&&!roof)continue;
        if(x===0&&z===2&&y===2)continue;
        const frame=(back&&(side||roof))||(side&&roof);
        place(x,y,z,frame?'create:industrial_iron_block':'create:framed_glass');
    }
    place(2,2,2,'pressure_relief_valve',{facing:'north',venting:false});
    place(1,2,3,'pacer_console',{facing:'north'});
    place(1,2,2,'gas_scrubber',{facing:'south'});
    place(0,2,2,'create:shaft',{axis:'x'});
    for(let y=2;y<=4;y++)place(5,y,2,'mega_turbine_casing');
});

// Two parallel turbines exhaust into a continuous three-block condenser.
// The west side returns water up to the exchanger's side port.
template('pacer_power',9,6,place=>{
    const pump=(x,y,z,facing)=>place(x,y,z,'create:mechanical_pump',{facing});
    place(4,3,4,'heat_exchanger',{facing:'north'});
    place(4,3,6,'create:fluid_tank');
    pump(4,3,5,'north');
    place(2,3,4,'create:fluid_tank');
    pump(3,3,4,'east');
    pump(4,2,4,'down');
    place(4,1,4,'create:fluid_tank');
    pump(4,3,3,'north');
    place(4,3,2,'create:fluid_pipe',{south:true,west:true,east:true});
    for(const x of [3,5]){
        place(x,3,2,'industrial_turbine',{facing:'north'});
        pump(x,2,2,'down');
        place(x,1,3,'create:encased_fan',{facing:'north'});
    }
    for(let x=3;x<=5;x++)place(x,1,2,'reaction_vat',{north:true,south:true,east:x===5,west:x===3});
    place(2,1,2,'create:fluid_pipe',{east:true,south:true});
    place(2,1,3,'create:fluid_pipe',{north:true,south:true});
    place(2,1,4,'create:fluid_pipe',{north:true,up:true});
    pump(2,2,4,'up');
    place(6,1,2,'create:display_link',{facing:'east'});
    place(1,2,6,'pacer_console',{facing:'north'});
    place(1,2,5,'gas_scrubber',{facing:'south'});
    place(2,2,5,'create:shaft',{axis:'x'});
    pump(1,3,5,'up');
    place(1,4,5,'create:fluid_tank');
    place(5,3,5,'create:cogwheel',{axis:'z'});
    place(6,3,5,'create:cogwheel',{axis:'z'});
    for(let z=2;z<=4;z++)place(6,3,z,'create:shaft',{axis:'z'});
    place(6,3,1,'create:hand_crank',{facing:'north'});
});

template('pacer_mega',9,9,place=>{
    place(4,5,2,'mega_turbine',{facing:'north'});
    for(let x=2;x<=6;x++)for(let y=3;y<=7;y++)
        if(x===2||x===6||y===3||y===7)place(x,y,2,'mega_turbine_casing');
    place(4,5,1,'mega_turbine_shaft',{axis:'z'});
    place(4,5,0,'create:shaft',{axis:'z'});
    for(let y of [8,2])place(4,y,2,'create:mechanical_pump',{facing:'down'});
    place(4,1,2,'create:fluid_tank');
    place(3,1,2,'create:stockpile_switch',{target:'wall',facing:'east',level:5});
},5);

template('pacer_manual',9,6,place=>{
    surfaceRow(place,4,3,4);
    place(4,5,4,'minecraft:stone_button',{face:'floor',facing:'north'});
    place(4,2,2,'minecraft:stone_button',{face:'ceiling',facing:'north'});
    place(4,2,5,'create:fluid_valve',{facing:'north',axis_along_first:true,enabled:true});
    place(4,1,5,'create:mechanical_pump',{facing:'down'});
    place(3,2,5,'create:gearshift',{axis:'x'});
    place(2,2,5,'create:shaft',{axis:'x'});
    for (const [x,y,z,receiver] of [[4,3,1,false],[3,2,4,true]]) {
        place(x,y,z,'create:redstone_link',{facing:'north',receiver,powered:false},[
            tag('Transmitter',1,number(receiver?0:1,1)),
            frequency('FrequencyFirst','modernindustry:rock_salt'),
            frequency('FrequencyLast','minecraft:brick')
        ]);
    }
});

// Surface hardware. Reserve plate height 1 for the downward-facing returns.
template('flash_exchanger',7,6,place=>{
    for(let x=3;x<=5;x++)for(let y=2;y<=3;y++)
        place(x,y,3,'flash_exchanger',{facing:'north'});
    place(2,2,3,'create:mechanical_pump',{facing:'east'});
    place(1,2,3,'create:fluid_tank');
    place(4,3,4,'create:mechanical_pump',{facing:'north'});
    place(4,3,5,'create:fluid_tank');
    place(4,1,3,'create:mechanical_pump',{facing:'down'});
    place(5,3,2,'create:mechanical_pump',{facing:'north'});
    // Three isolated samples, ordered from left to right in Ponder.
    for(const x of [5,3,1])place(x,3,1,'create:fluid_tank');
});

template('thermal_accumulator',7,7,place=>{
    for(let y=2;y<=4;y++)place(3,y,3,'thermal_accumulator');
    place(3,5,3,'create:mechanical_pump',{facing:'down'});
    place(3,6,3,'create:fluid_tank');
    place(3,1,3,'create:mechanical_pump',{facing:'down'});
    place(4,3,3,'create:mechanical_pump',{facing:'west'});
    place(5,3,3,'create:fluid_tank');
    place(3,2,2,'create:mechanical_pump',{facing:'north'});
    place(3,2,1,'create:fluid_tank');
    place(4,2,3,'create:threshold_switch',{facing:'east'});
});

template('pacer_byproducts',7,5,place=>{
    place(3,1,2,'minecraft:barrel',{facing:'north',open:false});
    place(3,2,2,'minecraft:hopper',{facing:'down',enabled:true});
    place(3,3,2,'sump_drain');
    place(1,3,4,'gas_scrubber',{facing:'south'});
    place(0,3,4,'create:shaft',{axis:'x'});
    place(1,2,4,'create:mechanical_pump',{facing:'down'});
    place(1,1,4,'create:fluid_tank');
    for(const [x,id] of [[3,'centrifuge'],[5,'electrorefining_cell']]){
        place(x,1,4,'create:basin');
        place(x,3,4,id,{facing:'north',axis:'x'});
    }
    place(4,3,4,'create:shaft',{axis:'x'});
    place(3,1,1,'create:depot');
});
