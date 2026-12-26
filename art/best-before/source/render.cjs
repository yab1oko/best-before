// Best Before • orthographic renderer. Requires Node 22.2 or newer. No packages.
// From the mod directory: node art/best-before/source/render.cjs
const fs=require('node:fs'),path=require('node:path'),zlib=require('node:zlib');
const out=path.resolve(__dirname,'..');
const asset=path.resolve(out,'../../src/main/resources/assets/bestbefore');
const preview=process.argv.includes('--preview');
const dest=preview?path.resolve(out,'../../.scratch/bb-icons'):out;
const file=(dir,name)=>path.join(dest,dir,name);
const d=Math.PI/180;
function u32(v){const b=Buffer.alloc(4);b.writeUInt32BE(v);return b}
function chunk(type,data) {
 const b=Buffer.concat([Buffer.from(type),data]);
 return Buffer.concat([u32(data.length),b,u32(zlib.crc32(b))]);
}
function png(name,size,rgba){
 const rows=Buffer.alloc((4*size+1)*size);
 for(let y=0;y<size;y++)rows.set(rgba.subarray(y*4*size,(y+1)*4*size),1+y*(4*size+1));
 fs.mkdirSync(path.dirname(name),{recursive:true});
 fs.writeFileSync(name,Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),
 chunk('IHDR',Buffer.concat([u32(size),u32(size),Buffer.from([8,6,0,0,0])])),
 chunk('IDAT',zlib.deflateSync(rows,{level:8})),chunk('IEND',Buffer.alloc(0))]));
}
function texture(id){
 const bin=fs.readFileSync(path.join(asset,'textures',id.split(':')[1]+'.png'));
 const w=bin.readUInt32BE(16),h=bin.readUInt32BE(20),n=bin[25]===6?4:3;
 if(bin[24]!==8||![2,6].includes(bin[25])||bin[28])throw Error('Use RGB or RGBA8 for '+id);
 const data=[];
 for(let i=8;i<bin.length;){const count=bin.readUInt32BE(i);if(bin.toString('ascii',i+4,i+8)==='IDAT')data.push(bin.subarray(i+8,i+8+count));i+=12+count}
 const raw=zlib.inflateSync(Buffer.concat(data)), buf=Buffer.alloc(w*h*n),pix=new Uint32Array(w*h);
 for(let y=0,pos=0,k=0;y<h;y++){
  const mode=raw[pos++];
  for(let x=0;x<w*n;x++,k++){
   const a=x>=n?buf[k-n]:0,b=y?buf[k-w*n]:0,c=y&&x>=n?buf[k-w*n-n]:0;
   const pa=Math.abs(b-c),pb=Math.abs(a-c),pc=Math.abs(a+b-c-c);
   buf[k]=raw[pos++]+(mode===0?0:mode===1?a:mode===2?b:mode===3?(a+b)>>1:pa<=pb&&pa<=pc?a:pb<=pc?b:c);
  }
 }
 for(let i=0;i<w*h;i++)pix[i]=((n===3?255:buf[i*n+3])<<24)|(buf[i*n]<<16)|(buf[i*n+1]<<8)|buf[i*n+2];
 return {w,h,pix};
}
function loadModel(id){
 const json=f=>JSON.parse(fs.readFileSync(path.join(asset,'models/item',f+'.json'),'utf8'));
 const variant=json(id),base=variant.parent?json(variant.parent.split('/').pop()):variant;
 const mats=Object.fromEntries(Object.entries(variant.textures).map(([k,v])=>[k,texture(v)]));
 return base.elements.map(e=>{ const r=e.rotation;
  const spin=point=>{
   if(!r?.angle)return point;
   if(r.axis!=='x')throw Error('Unexpected axis');
   const [x,y,z]=point, [,oy,oz]=r.origin,a=r.angle*d;
   return [x,oy+Math.cos(a)*(y-oy)-Math.sin(a)*(z-oz),oz+Math.sin(a)*(y-oy)+Math.cos(a)*(z-oz)];
  };
  return {...e,mats,spin};
 });
}
const faceOrder={north:[5,4,0,1],south:[6,7,3,2],west:[4,6,2,0],east:[7,5,1,3],up:[4,5,7,6],down:[2,3,1,0]};
function corners(lo,hi){return Array.from({length:8},(_,i)=>[(i&1?hi:lo)[0],(i&4?hi:lo)[1],(i&2?hi:lo)[2]])}
const scaleRGB=(v,f)=>0xff000000|(Math.min(255,Math.round((v>>>16&255)*f))<<16)|(Math.min(255,Math.round((v>>>8&255)*f))<<8)|Math.min(255,Math.round((v&255)*f));
function render(name,quads,{yaw=29,elev=26,roll=0,fill=.91,size=2048,samples=2,background=null}={}){
 const N=preview?384:size, K=preview?3:samples, W=N*K;
 const pixels=new Uint32Array(W*W),depth=new Float32Array(W*W);depth.fill(-Infinity);
 const c=Math.cos(yaw*d),s=Math.sin(yaw*d),ca=Math.cos(elev*d),sa=Math.sin(elev*d),cr=Math.cos(roll*d),sr=Math.sin(roll*d);
 function project([x,y,z]){
  const u=-x*c+z*s,v=-(y*ca+sa*(z*c+x*s));
  return [u*cr-v*sr,v*cr+u*sr,sa*y-ca*(z*c+x*s)];
 }
 const visible=[];
 for(const q of quads) {
  const p=q.v.map(project);
  const a=p[0],u=p[1].map((e,i)=>e-a[i]),v=p[3].map((e,i)=>e-a[i]);
  if(u[0]*v[1]-u[1]*v[0]>1e-8)visible.push({...q,p});
 }
 const xs=visible.flatMap(q=>q.p.map(p=>p[0])),ys=visible.flatMap(q=>q.p.map(p=>p[1]));
 const x0=Math.min(...xs),x1=Math.max(...xs),y0=Math.min(...ys),y1=Math.max(...ys);
 const zoom=W*fill/Math.max(x1-x0,y1-y0);
 for(const q of visible){
  const pp=q.p.map(([x,y,z])=>[W/2+(x-(x0+x1)/2)*zoom,W/2+(y-(y0+y1)/2)*zoom,z]);
  const a=pp[0],u=pp[1].map((e,i)=>e-a[i]),v=pp[3].map((e,i)=>e-a[i]);
  const det=u[0]*v[1]-u[1]*v[0],X=pp.map(p=>p[0]),Y=pp.map(p=>p[1]);
  const left=Math.max(0,Math.floor(Math.min(...X))),right=Math.min(W,Math.ceil(Math.max(...X)));
  const top=Math.max(0,Math.floor(Math.min(...Y))),bottom=Math.min(W,Math.ceil(Math.max(...Y)));
  for(let y=top;y<bottom;y++)for(let x=left;x<right;x++){
   const i=y*W+x,xx=x+.5-a[0],yy=y+.5-a[1],ss=(xx*v[1]-yy*v[0])/det,tt=(yy*u[0]-xx*u[1])/det;
   if(ss< -1e-7||tt< -1e-7||ss>1.0000001||tt>1.0000001)continue;
   const z=a[2]+ss*u[2]+tt*v[2]+(q.bias||0);
   if(z<depth[i])continue;
   const rgb=q.map?q.map(ss,tt):q.rgb;
   if(!rgb)continue;
   depth[i]=z;pixels[i]=rgb|0xff000000;
  }
 }
 const rgba=Buffer.alloc(N*N*4);
 for(let y=0,k=0;y<N;y++)for(let x=0;x<N;x++,k+=4){
  let red=0,green=0,blue=0,alpha=0;
  for(let b=0;b<K;b++)for(let a=0;a<K;a++){
   let c=pixels[(y*K+b)*W+x*K+a];
   if(!c && background)c=background((x+(a+.5)/K)/N,(y+(b+.5)/K)/N);
   if(!c)continue;
   red+=c>>>16&255;green+=c>>>8&255;blue+=c&255;alpha++;
  }
  if(alpha){rgba[k]=Math.round(red/alpha);rgba[k+1]=Math.round(green/alpha);rgba[k+2]=Math.round(blue/alpha);rgba[k+3]=Math.round(alpha*255/(K*K))}
 }
 if(name)png(name,N,rgba);
 return rgba;
}
function item(id){
 const result=[];
 for(const {from,to,faces,spin,mats,rotation} of loadModel(id)){
  // The game separates the top and the printed lid by 0.015 units to avoid
  // z-fighting. In orthographic close-ups, seat it on the rim with a depth bias.
  const closed=from[1]===10.015&&to[1]===10.015;
  const cube=corners(from,to).map(spin);
  if(closed)for(const p of cube)p[1]=10;
  for(const [side,face] of Object.entries(faces)){
   const tex=mats[face.texture.substring(1)];
   const [x,y,ex,ey]=face.uv.map((v,i)=>v*(i%2?tex.h:tex.w)/16);
   const w=ex-x,h=ey-y;
   const inside=(from[2]===to[2]&&from[2]>8&&side==='north'&&!rotation?.angle)||(from[0]===to[0]&&from[0]>8&&side==='west');
   const light=inside?.79:rotation?.angle?1.32:side==='north'?1.11:side==='west'?.80:face.texture==='#particle'?1.04:1.45;
   const lit=tex.pix.map(v=>(v>>>24)<128?0:scaleRGB(v,light));
   result.push({bias:closed?.001:0,v:faceOrder[side].map(i=>cube[i]),map:(s,t)=>{
    const col=x+Math.min(w-1,Math.max(0,Math.floor(s*w))),row=y+Math.min(h-1,Math.max(0,Math.floor(t*h)));
    return lit[col+row*tex.w];
   }});
  }
 }
 return result;
}
function original(){
 for(const [id,yaw,elev] of [['can_spaghetti',30,26],['open_can_spaghetti',27,32],['can_beans',29,25],['open_can_beans',24,31]]){
  render(file('renders',id+'.png'),item(id),{yaw,elev});
 }
}

// Separate display prop for the brand artwork. Units are local to the icon scene.
function box(list,lo,hi,palette,transform=x=>x){
 const points=corners(lo,hi).map(transform);
 for(const side of ['north','west','up','east','south','down']){
  const value=palette[side]??palette.base;
  if(value!==undefined)list.push({v:faceOrder[side].map(i=>points[i]),...(typeof value==='function'?{map:value}:{rgb:value})});
 }
}
const inkFont={
 B:['111110','110011','110011','110011','111110','110011','110011','110011','111110'],
 E:['111111','110000','110000','110000','111110','110000','110000','110000','111111'],
 S:['011111','110000','110000','110000','011110','000011','000011','000011','111110'],
 T:['111111','001100','001100','001100','001100','001100','001100','001100','001100'],
 F:['111111','110000','110000','110000','111110','110000','110000','110000','110000'],
 O:['011110','110011','110011','110011','110011','110011','110011','110011','011110'],
 R:['111110','110011','110011','110011','111110','111100','110110','110011','110011'],
 '0':['01110','11011','11011','11011','11011','11011','01110'],
 '1':['0010','0110','0010','0010','0010','0010','0111'],
 '2':['11110','00011','00011','01110','11000','11000','11111'],
 '6':['01111','11000','11000','11110','11011','11011','01110'],
 '8':['01110','11011','11011','01110','11011','11011','01110'],
 '.':['00','00','00','00','00','00','11']
};
function typeRects(word,y,tracking=1){
 const runs=[],w=[...word].reduce((n,k)=>n+inkFont[k][0].length+tracking,-tracking);
 let x=(49-w)/2;
 for(const letter of word){
  const glyph=inkFont[letter];
  glyph.forEach((row,i)=>{for(const r of row.matchAll(/1+/g))runs.push([x+r.index,y+i-(r[0].length>=3?(y>26?.11:.32):0),r[0].length,r[0].length>=3?(y>26?1.22:1.64):1])});
  x+=glyph[0].length+tracking;
 }
 return runs;
}
function stampShape(dated=false){
 const h=dated?39:28;
 const lines=[[0,0,49,1.35],[0,h-1.35,49,1.35],[0,0,1.35,h],[47.65,0,1.35,h],
 [4,7.15,5,1.65],[40,7.15,5,1.65],...typeRects('BEST',4),...typeRects('BEFORE',15)];
 if(dated)lines.push([4,26,41,.85],...typeRects('12.08.26',28.5));
 return {h,lines};
}
function writeStamp(dated){
 const {h,lines}=stampShape(dated);
 const a=lines.map(r=>'M'+r[0]+' '+r[1]+'h'+r[2]+'v'+r[3]+'h-'+r[2]+'z').join('');
 const svg='<svg xmlns="http://www.w3.org/2000/svg" width="1470" height="'+h*30+'" viewBox="0 0 49 '+h+'"><title>Best Before</title><path fill="#9c302a" d="'+a+'"/></svg>';
 fs.mkdirSync(path.join(dest,'source'),{recursive:true});
 fs.writeFileSync(file('source',dated?'stamp-date.svg':'stamp.svg'),svg);
}
function stamped(paper,color,w,h,angle=0,dated=false,offset=0){
 const shape=stampShape(dated),S=8,H=shape.h*S,W=49*S,bits=new Uint8Array(W*H);
 for(const [x,y,a,b] of shape.lines){
  for(let row=Math.round(y*S);row<Math.round((y+b)*S);row++)bits.fill(1,row*W+Math.round(x*S),row*W+Math.round((x+a)*S));
 }
 const c=Math.cos(angle*d),s=Math.sin(angle*d);
 return (u,v)=>{
   const a=u-.5,b=v-.5-offset;
   const x=Math.floor(W*(.5+(a*c-b*s)/w)),y=Math.floor(H*(.5+(a*s+b*c)/h));
   if(x<0||x>=W||y<0||y>=H||!bits[x+y*W])return paper;
   const speck=Math.imul(x>>1,374761393)+Math.imul(y>>1,668265263);
   const p=Math.imul(speck^(speck>>>13),1274126177)>>>0;
   return p%139<2?paper:color;
 };
}
const white={north:0xdfdfe1,west:0xbcbcc2,east:0x9a9aa1,up:0xffffff,south:0xbabac1,down:0x95959c};
const trim={north:0xf9f9fa,west:0xd9d9df,up:0xffffff,base:0xc9c9cf};
function prop(style){
 const scene=[],open=['tomato','red','white','cubes'].includes(style),high=style==='gold',top=style==='teal';
 const h=top?3.5:high?7.8:open?5.8:6.25;
 const put=(lo,hi,material)=>box(scene,lo,hi,material);
 const body={...white};
 if(style==='red')body.north=stamped(0xf1edeb,0x972d26,.879,.705,3);
 if(style==='tomato'){
  const tomato=['......XX......','....XXXXXX....','.....XXX......','..XXX...XXXX..','.XXXXXXXXXXXX.','XXXXXXXXXXXXXX','XXXXXXXXXXXXXX','XXXXXXXXXXXXXX','XXXXXXXXXXXXXX','.XXXXXXXXXXXX.','..XXXXXXXXXX..','...XXX..XXX...'];
  body.north=(s,t)=>t<.055||t>.94?0xe9e9e9:tomato[Math.floor((t-.15)*12/.7)]?.[Math.floor((s-.19)*14/.62)]==='X'?0xfff9e9:0xba3f2a;
  body.west=(s,t)=>t<.055||t>.94?0xc0c0c6:0x903022;
 }
 if(high){
  const gold=stamped(0xffb52b,0x231e21,.862,.697,3);
  body.north=(s,t)=>t<.105||t>.895?0xf0f0f3:gold(s,(t-.105)/.79);
  body.west=(s,t)=>t<.105||t>.895?0xb7b8bf:0xd98b18;
 }
 // Flat walls and folded seams, deliberately limited to the greys of the mod family.
 put([-2.9,.26,-2.9],[2.9,h-.38,2.9],{...body,up:0x9b9ba0});
 put([-3,0,-3],[3,.405,3],trim);
 put([-2.93,h-.53,-2.93],[2.93,h-.28,2.93],{north:0xb4b3b8,west:0x9999a2,up:0xc8c8cd});
 if(open){
  const a=2.59;
  put([-3,h-.4,-3],[3,h,a*-1],trim);
  put([-3,h-.4,a],[3,h,3],{...trim,north:0x93929a});
  put([-3,h-.4,-a],[-a,h,a],{...trim,east:0xaaaab1});
  put([a,h-.4,-a],[3,h,a],{...trim,west:0x98989e});
  const plain=style==='white',red=style==='tomato';
  put([-a,h-.33,-a],[a,h-.29,a],{up:plain?0xa8a8ae:red?0x8c3324:0xad4720});
  const levels=[[.05,.60,.30,.04],[.56,.14,.53,.33],[.02,.76,.14,.71],[.39,.09,.43,.01]];
  for(let i=0;i<4;i++)for(let j=0;j<4;j++){
   const k=(i+2*j)%3, l=levels[i][j];
   const x=(j-1.5)*1.23+.085*Math.sin(16*j+i),z=(i-1.5)*1.23+.06*Math.cos(21*i+j),r=(k===2?.53:.49);
   const lit=plain?[0xf5f5f6,0xe0e0e4,0xffffff][k]:red?[0xff794a,0xe65a31,0xff8a59][k]:[0xff9834,0xffb443,0xed711f][k];
   const shade=plain?{up:lit,north:scaleRGB(lit,.87),west:scaleRGB(lit,.72)}:{up:lit,north:scaleRGB(lit,.79),west:scaleRGB(lit,.59)};
   const a=.18*Math.sin(i+3*j+.5);
   box(scene,[x-r,h-.3,z-r],[x+r,h-.24+l,z+r],shade,([a0,y,b0])=>[x+(a0-x)*Math.cos(a)-(b0-z)*Math.sin(a),y,z+(a0-x)*Math.sin(a)+(b0-z)*Math.cos(a)]);
  }
  // Lid in its own local frame. Layered steps form an embossed border, with no outline.
  const r=(red?8:15)*d;
  const flip=([x,y,z])=>[x,h+.07+y*Math.cos(r)-z*Math.sin(r),2.79+z*Math.cos(r)+y*Math.sin(r)];
  const lid=(lo,hi,mat)=>box(scene,lo,hi,mat,flip);
  function plate(inset,front,back,paint){
   const w=2.95-inset;
   const edges=[[-w,-w+.48,w-.98],[-w+.48,-w+.98,w-.48],[-w+.98,w-.98,w],[w-.98,w-.48,w-.48],[w-.48,w,w-.98]];
   for(const [y0,y1,hw] of edges)lid([-hw,2.95+y0,front],[hw,2.95+y1,back],paint);
  }
  plate(0,-.06,.27,{...trim,north:0xeeeeef});
  plate(.31,-.085,-.055,{north:0xadadb5,west:0xaaaab3,up:0xc5c5ce});
  const printed=stamped(0xdfdfe3,0x27232c,.995,.99,-2);
  const mid=2.95-.52;
  plate(.52,-.106,-.08,{north:0xdfdfe3,west:0xb8b8c2,up:0xfdfdfd});
  if(red)lid([-mid+.165,1.47,-.12],[mid-.165,4.43,-.11],{north:printed});
  for(const x of [-1.23,1.23])put([x-.43,h-.11,2.225],[x+.43,h+.68,3.06],white);
 } else {
  put([-3,h-.4,-3],[3,h,3],trim);
  const ink=stamped(0xe0e1e2,0x163f43,.897,.617,0,true,.129);
  put([-2.72,h,-2.72],[2.72,h+.038,2.72],{...white,up:top?(s,t)=>ink(1-s,1-t):0xe2e2e5});
  const band=top?0xaaaab1:0xb9b9bf;
  put([-.51,h+.04,1.72],[.51,h+.08,2.4],{up:band});
  for(const x of [-.67,.67])put([x-.15,h+.04,1.48],[x+.15,h+.24,2.58],trim);
  for(const z of [1.46,2.55])put([-.82,h+.04,z-.12],[.82,h+.24,z+.12],trim);
  put([-.27,h+.04,1.16],[.27,h+.14,1.44],{...white,up:0xbdbdc4});
  put([-.37,h+.08,1.45],[.37,h+.24,1.72],trim);
  put([-.16,h+.24,1.465],[.16,h+.27,1.66],{...white,up:0xa9a9b0});
 }
 return scene;
}
const motifs={
 drop:['....#....','....#....','...###...','...###...','..#####..','..#####..','.#######.','###..####','##..#####','##..#####','.#######.','..#####..'],
 bean:['......####.','.....######','....##..###','....###..##','...####...#','.#####...##','##########.','##.######..','##..###....','.####......'],
 bottle:['...####...','...####...','....##....','...####...','..######..','.########.','.##....##.','.##....##.','.##....##.','.########.','.########.','.########.'],
 tab:['.....####.','....######','...##...##','..##....##','.####..##.','..######..','.##.###...','##...##...','##..##....','#####.....','.###......'],
 can:['.#########.','###########','##.......##','.#########.','.#########.','.#########.','.#########.','.#########.','###########','.#########.'],
 fork:['#..#..#','#..#..#','#..#..#','#######','.#####.','..###..','..###..','..###..','..###..','..###..','..###..','..###..']
};
function pattern(bg,fg,a,b,n=4){
 return (x,y)=>{
  const i=Math.floor(x*n),j=Math.floor(y*n),tile=motifs[(i+j)%2?a:b];
  const u=Math.floor((x*n-i-.50)*17+tile[0].length/2),v=Math.floor((y*n-j-.50)*17+tile.length/2);
  return tile[v]?.[u]==='#'?fg:bg;
 };
}
function studio(){
 for(const [name,style,yaw,elev] of [['open-white','white',28,27],['closed-white','closed',31,28],['open-beans','cubes',25,27]]){
  render(file('renders',name+'.png'),prop(style),{yaw,elev,fill:.9});
 }
 const themes=[
 ['01-beans','red',21,24,0,.86,pattern(0x884a47,0xad706a,'drop','bean')],
 ['02-expiry','teal',-31,52,4,.851,pattern(0x255050,0x537a78,'tab','bottle')],
 ['03-label','gold',24,17,-16,.84,pattern(0x383865,0x626391,'fork','can')],
 ['04-lid','tomato',16,23,0,.87,pattern(0xb68232,0xd3a255,'can','can')]
 ];
 const tile=272,gap=6,side=tile*2+gap;
 const compare=Buffer.alloc(side*side*4);
 for(const [n,[name,style,yaw,elev,roll,fill,background]] of themes.entries()){
   if(!preview){
     const x0=n%2*(tile+gap), y0=(n>>1)*(tile+gap);
     const view=render(null,prop(style),{yaw,elev,roll,fill,background,size:tile,samples:5});
     for(let i=0;i<tile;i++)compare.set(view.subarray(i*tile*4,(i+1)*tile*4),((y0+i)*side+x0)*4);
   }
   if(!preview&&!process.argv.includes('--compare'))render(file('cutouts',name+'.png'),prop(style),{yaw,elev,roll,fill:.91,size:2048});
   if(!process.argv.includes('--compare'))render(file('icons',name+'.png'),prop(style),{yaw,elev,roll,fill,background,size:512,samples:6});
 }
 if(!preview)png(file("", "Preview.png"),side,compare);
 writeStamp(false);writeStamp(true);
}
if(!process.argv.includes("--compare"))original();
studio();
