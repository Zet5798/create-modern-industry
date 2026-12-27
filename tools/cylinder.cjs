// One radial cylinder. Its local +Y points away from the crankcase.
// The moving piston is rendered by the hub, with a stroke of four pixels.
module.exports = ({begin, box}) => {
  begin('engine_cylinder');
  const end = (size, y1, y2, mat, detail) => {
    const inset = (16 - size) / 2;
    box(mat, inset, y1, inset, 16-inset, y2, 16-inset, {up:detail||mat});
  };
  end(14, 0, 1.6, 'iron.bolts', 'teal.bolts');
  end(12, 1.6, 2.45, 'copper');
  end(7, 2.45, 3.25, 'black', 'brass.port');
  for(const x of [2,12.5])for(const z of [2,12.5]){
    box('steel',x,2.4,z,x+1.5,10.6,z+1.5);
    box('brass',x-.28,2.4,z-.28,x+1.78,3.54,z+1.78);
    box('brass',x-.28,9.3,z-.28,x+1.78,10.6,z+1.78);
  }
  end(13,10.5,11.25,'iron');
  end(11,11.25,13.7,'black');
  for (const y of [11.5,12.5]) end(14,y,y+.55,'copper');
  end(14,13.5,15,'teal.bolts','teal.bolts');
  end(10,15,15.75,'brass','iron.vent');
  for(const x of [2,12.5])for(const z of [2,12.5])
    box('steel',x,15,z,x+1.5,15.7,z+1.5);
  // A fixed collar bridges the hub's inset casing to each installed cylinder.
  begin('engine_mount');
  end(7,12.85,15.2,'black');
  end(8,13.2,14.2,'copper');
  end(9,14.9,16,'brass.flute');
  begin('engine_piston');
  end(3,0,5.6,'steel');
  end(6,5.4,6.1,'iron');
  end(8,6.1,7.2,'brass.flute');
  end(8.35,7.2,7.72,'copper');
  end(7.5,7.72,8.35,'black','iron.hub');
};
