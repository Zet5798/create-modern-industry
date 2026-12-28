// Rebuild the four complete 1.21.1 StructureTemplates used by PACER Ponder.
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
const intArray = (name, xyz) => tag(name,11,join(number(xyz.length),...xyz.map(n=>number(n))));
const point = (type,mode,offset) => record(tag('Type',8,string('create:'+type)),
    tag('Mode',8,string(mode)),intArray('Pos',offset));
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

template('pacer_cavity',9,11,place=>{
    let shell=0, backing=0;
    for(let x=1;x<8;x++)for(let z=1;z<8;z++)for(let y=2;y<=8;y++){
        const edge=x===1||x===7||z===1||z===7;
        if(!edge && y!==2 && y!==8)continue;
        shell++;
        if(x===4&&z===4)place(x,y,z,y===2?'sump_drain':'drop_breech');
        else if(x===2&&y===4&&z===1)place(x,y,z,'pacer_console',{facing:'north'});
        else if(x===7&&y===7&&z===4)place(x,y,z,'spray_nozzle',{facing:'west'});
        else if(x===4&&y===7&&z===7)place(x,y,z,'spray_nozzle',{facing:'north'});
        else{
            const window=y>=4&&y<=6&&((x===1&&z>=3&&z<=5)||(z===1&&x>=3&&x<=5));
            place(x,y,z,window?'armored_viewport':'cavity_liner',{assembled:false});
            const loader=y===8 && x===2 && [2,4,5].includes(z);
            if(!loader && (!edge || y>=3&&y<=7&&(x===7&&z>1&&z<7||z===7&&x>1&&x<7))) {
                place(x+(x===7), y+(y===8)-(y===2),z+(z===7),'rock_salt');
                backing++;
            }
        }
    }
    assert(shell===218 && backing===93);
    place(4,1,4,'blast_valve');
    // Same geometry as the working charge loader. Positions in arm NBT are relative.
    place(4,9,4,'create:chute',{facing:'down',shape:'normal'});
    place(2,9,2,'create:depot');
    place(2,9,4,'create:mechanical_arm',{ceiling:false},[
        tag('Phase',8,string('SEARCH_INPUTS')),
        list('InteractionPoints',10,[point('depot','TAKE',[0,0,-2]),point('chute','DEPOSIT',[2,0,0])])
    ]);
    place(2,9,5,'create:cogwheel',{axis:'y'});
    place(2,10,5,'create:creative_motor',{facing:'down'});
});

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
    for(let x of [3,5]){
        place(x,3,2,'industrial_turbine',{facing:'north'});
        pump(x,2,2,'down');
        place(x,1,2,'reaction_vat');
        place(x,1,3,'create:encased_fan',{facing:'north'});
    }
    place(1,2,6,'pacer_console',{facing:'north'});
    place(1,2,5,'gas_scrubber',{facing:'south'});
    place(2,2,5,'create:creative_motor',{facing:'west'});
    pump(1,3,5,'up');
    place(1,4,5,'create:fluid_tank');
    place(1,5,5,'create:fluid_tank');
    place(0,2,5,'create:display_link',{facing:'west'});
    place(1,1,5,'minecraft:stone_button',{face:'ceiling',facing:'north'});
    // A second cutaway shows the bottom of the chamber with the optional drive.
    place(6,4,5,'sump_drain');
    place(6,3,5,'blast_valve');
    place(6,2,5,'create:fluid_valve',{facing:'north',axis_along_first:true,enabled:true});
    pump(6,1,5,'down');
    place(5,2,5,'create:gearshift',{axis:'x'});
    place(4,2,5,'create:creative_motor',{facing:'east'});
    for (const [x, receiver] of [[1,false],[5,true]]) {
        place(x,2,4,'create:redstone_link',{facing:'north',receiver,powered:false},[
            tag('Transmitter',1,number(receiver?0:1,1)),
            frequency('FrequencyFirst','modernindustry:rock_salt'),
            frequency('FrequencyLast','minecraft:copper_ingot')
        ]);
    }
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

template('pacer_manual',7,6,place=>{
    const pump=(x,y,z,facing)=>place(x,y,z,'create:mechanical_pump',{facing});
    place(1,3,0,'drop_breech');
    place(1,4,0,'minecraft:stone_button',{face:'floor',facing:'north'});
    place(1,2,4,'pacer_console',{facing:'north'});
    place(1,2,3,'gas_scrubber',{facing:'south'});
    place(0,2,3,'create:creative_motor',{facing:'east'});
    place(1,1,3,'minecraft:stone_button',{face:'ceiling',facing:'north'});
    place(5,4,3,'sump_drain');
    place(5,3,3,'blast_valve');
    place(5,2,3,'create:fluid_valve',{facing:'north',axis_along_first:true,enabled:true});
    pump(5,1,3,'down');
    place(4,2,3,'create:gearshift',{axis:'x'});
    place(3,2,3,'create:creative_motor',{facing:'east'});
    for (const [x, receiver] of [[1,false],[4,true]]) {
        place(x,2,2,'create:redstone_link',{facing:'north',receiver,powered:false},[
            tag('Transmitter',1,number(receiver?0:1,1)),
            frequency('FrequencyFirst','modernindustry:rock_salt'),
            frequency('FrequencyLast','minecraft:copper_ingot')
        ]);
    }
});
