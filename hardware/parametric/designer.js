'use strict';
const byId=id=>document.getElementById(id);
const form=byId('settings'), statusEl=byId('status'), drawing=byId('drawing');
const fields=[...form.querySelectorAll('input[type=number],select')];
const margins=[...byId('margins').querySelectorAll('input')];
const config=()=>Object.fromEntries(fields.map(e=>[e.id,e.type==='number'||e.id==='bed_size'?Number(e.value):e.value]));
const fmt=x=>String(+x.toFixed(2));
const added=['button_layout','button_height','top_start','top_end','bottom_start','bottom_end','side_mark'];
const defaultValue=field=>field.type==='number'?field.defaultValue:field.options[0].value;
let view='front', busy=false, active=null, badLink=false;
function rect(x,y,w,h,r,fill,attr=''){
  return '<rect x="'+(x-w/2)+'" y="'+(y-h/2)+'" width="'+w+'" height="'+h+'" rx="'+r+'" fill="'+fill+'" '+attr+'/>';
}
// Match the OpenSCAD pocket and guide calculations. Both views use screen coordinates.
function pockets(p) {
 const L=p.phone_length,r=p.phone_radius;
 const preset=L===151.3&&p.phone_width===70.1&&p.phone_thickness===8.2&&r===9&&
   p.usb_side==='Right'&&p.buttons==='Top'&&p.button_layout==='Auto';
 const dir=p.usb_side==='Right'?1:-1,center=dir*(-4.7-p.elbow_extra/2);
 const depth=p.gap_width+p.button_height+.45;
 const cuts=[];
 for (const edge of ['Top','Bottom']){
   if(p.buttons!=='Both'&&p.buttons!==edge)continue;
   const measured=p.button_layout==='Measured',key=edge.toLowerCase();
   const start=measured?p[key+'_start']:preset?38.35:r+4;
   const end=measured?p[key+'_end']:preset?88.35:L-r-4;
   if(start>=end||start<r+3||end>L-r-3)
     return {error:edge+' buttons must start and end between '+fmt(r+3)+' and '+fmt(L-r-3)+' mm, with the start before the end.'};
   cuts.push({edge,x:center+(start+end-L)/2,width:end-start+2,sign:edge==='Top'?-1:1});
 }
 const near=cuts.some(q=>Math.abs(Math.abs(q.x)-(L/2-23.65))<q.width/2+8+p.guide_gap+.8-.0001);
 const shift=near?Math.max(0,depth+1.2-(3.75-1.85-p.guide_gap)):0;
 return {cuts,depth,shift};
}
function draw(p,layout) {
 const rear=view==='back',inside=view==='inside';
 const {cuts,depth,shift}=layout;
 const L=p.phone_length,h=p.phone_width,e=p.elbow_extra,W=L+22.7+e,H=h+21.9+2*shift;
 const pixel=L===151.3&&h===70.1&&p.phone_thickness===8.2;
 if (p.window_mode==='Auto') {
   const edges=pixel?[8.95,2.15,1.75,1.75]:[1.5,1.5,1.5,1.5];
   margins.forEach((field,i)=>{p[field.id]=edges[i];field.value=edges[i]});
 }
 const ww=L-p.usb_lip-p.far_lip,wh=h-p.top_lip-p.bottom_lip;
 const sw=46+e,dir=p.usb_side==='Right'?1:-1,d=rear?-dir:dir;
 const c=-4.7-e/2,j=c+L/2+5.05+e,k=L/2-23.65, x=d*(c+(p.far_lip-p.usb_lip)/2),y=(p.top_lip-p.bottom_lip)/2;
 const sample=p.part.includes('Test')||p.part==='Sample';
 const sampleLine=d*(W/2-sw);
 const offset=rear?-50*Math.tan(12*Math.PI/180):0;
 const dimX=W/2+10,dimY=-H/2-10,fill='#1a2028';
 drawing.setAttribute('aria-label',(rear?'Rear':inside?'Inside of front frame':'Front')+' schematic of a '+fmt(W)+' by '+fmt(H)+' mm case');
 drawing.setAttribute('viewBox',[-W/2-24,-H/2-24,W+48,H+46].join(' '));
 let svg='<defs><linearGradient id="frame" x1="0" x2="0.7" y1="0" y2="1"><stop stop-color="'+(rear?'#aab3b0':'#fffefa')+'"/><stop offset="1" stop-color="'+(rear?'#808b8c':'#f3efe8')+'"/></linearGradient><clipPath id="crop">'+rect(0,0,W,H,14,'white')+'</clipPath></defs>';
 svg+=rect(0,3,W,H,14,rear?'#697578':'#b0b4ab')+rect(0,0,W,H,14,'url(#frame)','stroke="#13202125" stroke-width=".28"');
 if(inside){
   // Transparent view through the front, so left stays left when taking measurements.
   svg+=rect(d*c,0,L+2*p.gap_length,h+2*p.gap_width,p.phone_radius-.6,'#b4cabb');
   svg+=rect(d*(c-L/2+.35),0,9,47,3,'#b4cabb');
   svg+=rect(d*(j-e/2),0,17+e,50,3,'#b4cabb');
   svg+=rect(d*(j+1.4-e/2),-p.port_y,14.2+e,16.6,1.8,'#94b1a3');
   for(const sign of [-1,1])for(let i=0;i<4;i++)
     svg+=rect(d*(j-4+3.6*i),sign*16.5,1.85,(i===0||i===3)?8:12,.9,'#e5f0e8');
   svg+=rect(x,y,ww,wh,p.phone_radius-1.4,'#e5f0e8','stroke="#89ad9b" stroke-width=".25"');
   for(const a of [-1,1])for(const b of [-1,1])
     svg+=rect(a*k,b*(h/2+3.75+shift),16+2*p.guide_gap,3.7+2*p.guide_gap,.3,'#788881');
   for(const q of cuts){
     const y=q.sign*(h/2+(depth-1)/2);
     svg+=rect(q.x,y,q.width,depth+1,.45,'#21614d','class="pocket"');
     svg+='<path class="dim" d="M'+q.x+' '+(q.sign*(h/2-1))+'v'+(-q.sign*7)+'"/>';
     svg+='<text x="'+q.x+'" y="'+(q.sign*(h/2-13)+1.8)+'" style="font-size:4.7px">'+fmt(q.width)+' mm</text>';
   }
   svg+='<text x="'+d*c+'" y="1.8" style="fill:#648473;font-weight:400;font-size:4.6px">Screen</text>';
 }else if(!rear){
   svg+=rect(x,y,ww,wh,p.phone_radius-1.4,'#0e1016');
   svg+='<text x="'+x+'" y="'+(y+wh*.213)+'" style="fill:#faf7f1;font-weight:300;font-size:'+Math.min(wh*.68,ww*.322)+'px;letter-spacing:-.06em">07:32</text>';
   for(let s of [-1,1]) {
     for(let i=0;i<4;i++)svg+=rect(d*(j-4+3.6*i),s*16.5,1.85,(i===0||i===3)?8:12,.9,fill);
   }
   svg+=rect(d*c,0,L,h,p.phone_radius,'none','stroke="#5c8d7c" stroke-dasharray="2 1.5" stroke-width=".5"');
 }else{
   const n=Math.floor((k-11.325)/4.8);
   for(let i=-n;i<=n;i++)svg+=rect(i*4.8,0,2.65,Math.min(48,h-22.1)-2.7*Math.pow(Math.max(0,Math.abs(i)-n+3),2),1.3,fill);
   svg+=rect(d*(j-1),-p.port_y-offset,18.6,16.8,3.5,fill);
   for(const a of [-1,1])for(const b of [-1,1])
     svg+=rect(a*k,b*(h/2-9.55-p.pad_shift)-offset,14,10,1.5,'#caffea30','stroke="#daf9e9" stroke-dasharray="1.5 1" stroke-width=".45"');
 }
 if(sample)svg+='<g clip-path="url(#crop)">'+rect(d*(W-sw)/2,0,sw,H,0,'#83cea52b')+'<line class="dim" x1="'+sampleLine+'" x2="'+sampleLine+'" y1="'+(-H/2)+'" y2="'+(H/2)+'" stroke-dasharray="2 1" style="stroke:#397a60;stroke-width:.7"/></g>';
 svg+='<path class="dim" d="M'+(-W/2)+' '+dimY+'h'+W+'m0 -2v4 M'+(-W/2)+' '+(dimY-2)+'v4 M'+dimX+' '+(-H/2)+'v'+H+'m-2 0h4 M'+(dimX-2)+' '+(-H/2)+'h4"/>';
 svg+='<text y="'+(dimY-3)+'">'+fmt(W)+' mm</text><text transform="translate('+(dimX+7)+' 0)rotate(-90)">'+fmt(H)+' mm</text>';
 svg+='<text y="'+(H/2+14)+'" x="'+(d*(W/2-21))+'">USB-C</text><path class="dim" d="M'+(d*(W/2-21))+' '+(H/2+5)+'v3"/>';
 drawing.innerHTML=svg;
 byId('tag').textContent=pixel?'Pixel 3a size':'Custom phone';
 byId('caption').textContent=(rear?'Rear view · Dashed pads inside':'Front view · Dashed phone outline')+(sample?' · Tinted sample':'');
 byId('extent').textContent=fmt(W)+' mm';byId('sample').textContent=fmt(sw)+' mm';byId('window-size').textContent=fmt(ww)+' × '+fmt(wh);
 byId('seat').textContent='Seat size '+fmt(L+2*p.gap_length)+' × '+fmt(h+2*p.gap_width)+' mm.';
 const gauge=p.part==='Gauge';
 const fit=W+6<=p.bed_size+.001;
 byId('note').classList.toggle('warn',!fit);
 byId('note').textContent=fit?'Fits the '+p.bed_size+' mm plate with '+fmt((p.bed_size-W)/2)+' mm on each side. Check the sample before printing both shells.':'Full parts need a '+fmt(W+6)+' mm plate with 3 mm margins. Select a larger plate. You can still print the USB samples here.';
 byId('front').setAttribute('aria-pressed',view==='front');
 byId('inside').setAttribute('aria-pressed',inside);
 byId('back').setAttribute('aria-pressed',rear);
 if(gauge){
   byId('caption').textContent='Full case shown · Fit frame checks both axes without a cable';
   if(fit)byId('note').textContent='Fit frame · '+fmt(p.gap_length)+' mm per end and '+fmt(p.gap_width)+' mm per long edge. Place flat, test without a cable and never force the phone.';
   else byId('note').textContent+=' The thin frame needs '+fmt(L+14.8)+' mm.';
 }
 if(inside)byId('caption').textContent=(cuts.length?'Green · Button pockets':'No button pockets')+' · Viewed through the screen';
 if(rear)byId('caption').textContent='Rear view · '+(p.side_mark==='Plain'?'Plain side':'Recessed logo on the right side')+(sample?' · Tinted sample':'');
 byId('pocket-info').textContent=cuts.map(q=>q.edge+' pocket · '+fmt(q.width)+' mm long').join(' / ');
 byId('guide-info').textContent=shift?'Guides move out by '+fmt(shift)+' mm per side to clear the buttons. Print both halves with these settings.':'Use the same settings for both halves. The guides slide apart, so hold both pieces when lifting.';
 const phase=gauge?0:sample?1:2;
 document.querySelectorAll('.order li').forEach((item,i)=>{
   if(i===phase)item.setAttribute('aria-current','step');
   else item.removeAttribute('aria-current');
 });
 if(fit||sample||(gauge && L+14.8<=p.bed_size+.001))return '';
 const required=gauge?L+14.8:W+6;
 const partName=byId('part').selectedOptions[0].textContent;
 return partName+' needs '+fmt(required)+' mm including margins. Your plate is '+p.bed_size+' mm. Choose a larger plate or select a USB sample.';
}

// Keep settings in the fragment so they stay out of HTTP requests. Store all
// the fields, even the defaults, so a saved design survives a preset change.
function settingsHash(){
 return '#'+new URLSearchParams({v:'2',...active,view});
}
function setHash(hash){
 if(location.hash===hash)return;
 try{history.replaceState(history.state,'',location.href.split('#')[0]+hash)}
 catch{ /* Copy still works in browsers that limit history updates. */ }
}
function readHash(){
 if(!location.hash)return true;
 const values=new URLSearchParams(location.hash.slice(1));
 const old=values.get('v')==='1';
 const expected=old?fields.filter(f=>!added.includes(f.id)):fields;
 if((!old&&values.get('v')!=='2')||!(old?['front','back']:['front','inside','back']).includes(values.get('view'))||
    [...values].length!==expected.length+2)return false;
 // Validate the entire link before changing any of the user's measurements.
 for(const field of expected){
   const value=values.get(field.id);
   if(!value)return false;
   const test=field.cloneNode(true);
   test.disabled=false;
   test.value=value;
   if(!test.value||!test.validity.valid)return false;
 }
 for(const field of fields)field.value=values.get(field.id)??defaultValue(field);
 view=values.get('view');
 return true;
}
function restore(){
 if(!location.hash){
   for(const field of fields)field.value=defaultValue(field);
   view=new URLSearchParams(location.search).get('view')==='inside'?'inside':'front';
 }
 badLink=!readHash();
 update();
}
window.addEventListener('hashchange',restore);
byId('share').onclick=async()=>{
 if(!active)return;
 const hash=settingsHash();
 setHash(hash);
 const url=location.href.split('#')[0]+hash;
 const message=byId('share-status');
 try{
   await navigator.clipboard.writeText(url);
   if(active && settingsHash()===hash)message.textContent='Link copied. Open it to restore these settings.';
 }catch{
   if(!active||settingsHash()!==hash)return;
   byId('copy-fallback').hidden=false;
   byId('settings-url').value=url;
   byId('settings-url').select();
   message.textContent='Select and copy the link below.';
 }
};
function update(event){
 statusEl.textContent='';
 byId('share-status').textContent='';
 byId('copy-fallback').hidden=true;
 if(event?.type==='input')badLink=false;
 if(event?.target===byId('part'))view=byId('part').value.endsWith('Back')?'back':'front';
 if(event?.target===byId('buttons')||event?.target?.closest('#pockets'))view='inside';
 const edge=byId('buttons').value;
 byId('pockets').hidden=edge==='None';
 byId('measured').hidden=byId('button_layout').value!=='Measured';
 byId('auto-info').hidden=!byId('measured').hidden;
 byId('top-pair').hidden=edge==='Bottom';
 byId('bottom-pair').hidden=edge==='Top';
 for(const f of fields)if(f.closest('[hidden]')&&!f.validity.valid)f.value=defaultValue(f);
 const p=config();
 byId('margins').hidden=p.window_mode==='Auto';
 const invalid=fields.find(f=>!f.validity.valid && !f.closest('[hidden]'));
 const layout=invalid?{}:pockets(p);
 byId('pocket-error').textContent=layout.error||'';
 if(invalid || layout.error) {
   byId('pocket-info').textContent='';
   byId('guide-info').textContent='';
 }
 if(layout.error){
   byId('pockets').open=true;
   byId('note').textContent=layout.error+' The drawing shows the last valid size.';
   byId('note').classList.add('warn');
 }
 let reason=invalid?'':layout.error||draw(p,layout);
 if(invalid){
   const label=invalid.parentElement.firstChild.textContent;
   reason=label+' must be between '+invalid.min+' and '+invalid.max+' mm in steps of '+Number(invalid.step)+' mm.';
   byId('note').textContent=reason+' The drawing shows the last valid size.';
   byId('note').classList.add('warn');
 }
 byId('link-warning').hidden=!badLink;
 if(badLink){
   reason='Could not load this settings link. Check your measurements or reset to Pixel 3a before printing.';
   byId('link-warning').textContent=reason;
 }
 byId('warning').textContent=reason;
 byId('warning').hidden=!reason;
 active=invalid||layout.error||badLink?null:p;
 byId('make').disabled=byId('stl').disabled=busy||!!reason;
 byId('share').disabled=byId('code').disabled=busy||!active;
 if(active && event)setHash(settingsHash());
}
form.addEventListener('input',update);
form.addEventListener('submit',e=>e.preventDefault());
form.addEventListener('reset',()=>{
 view='front';badLink=false;
 const url=new URL(location.href);url.searchParams.delete('view');url.hash='';
 try{history.replaceState(history.state,'',url)}catch{setHash('')}
 setTimeout(update,0);
});
for(const id of ['front','inside','back'])byId(id).onclick=event=>{view=id;update(event)};
byId('pockets').addEventListener('toggle',event=>{
 if(byId('pockets').open&&view!=='inside'&&!badLink){view='inside';update(event)}
});
function source(p){
 return byId('cad').textContent.replace(/^([a-z_]+) = [^;]+;/gm,(s,key)=>Object.hasOwn(p,key)?key+' = '+JSON.stringify(p[key])+';':s);
}
function download(file,data){
 const a=document.createElement('a');a.href=URL.createObjectURL(new Blob([data],{type:'application/octet-stream'}));
 a.download=file;document.body.append(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(a.href),30000);
}
function name(p){return 'DotDock-Closed-'+p.phone_length+'x'+p.phone_width+'x'+p.phone_thickness+'-'+p.gap_length+'-'+p.gap_width+'-'+p.part}
byId('code').onclick=()=>download(name(active)+'.scad',source(active));
restore();
// Three XML members in a stored ZIP. Keep the two coupons as separate objects.
function zip(files){
 const locals=[],index=[],enc=new TextEncoder();
 const block=(...numbers)=>{
   const a=[];
   for (let [value,n] of numbers)for(let i=0;i<n;i++,value>>>=8)a.push(value&255);
   return new Uint8Array(a);
 };
 let offset=0,size=0;
 for(const [key,item] of Object.entries(files)){
   const fn=enc.encode(key),data=enc.encode(item);
   let crc=-1;
   for(const v of data){crc^=v;for(let i=0;i<8;i++)crc=(crc>>>1)^((crc&1)?0xedb88320:0)}
   const base=block([20,2],[0,2],[0,2],[0,2],[33,2],[~crc,4],[data.length,4],[data.length,4],[fn.length,2],[0,2]);
   const a=block([0x04034b50,4]),b=block([0x02014b50,4],[20,2]),c=block([0,2],[0,2],[0,2],[0,4],[offset,4]);
   locals.push(a,base,fn,data);index.push(b,base,c,fn);
   offset+=a.length+base.length+fn.length+data.length;size+=b.length+base.length+c.length+fn.length;
 }
 const n=Object.keys(files).length;
 return new Blob([...locals,...index,block([0x06054b50,4],[0,4],[n,2],[n,2],[size,4],[offset,4],[0,2])]);
}
function model(bytes,p){
 const v=new DataView(bytes.buffer,bytes.byteOffset,bytes.byteLength),n=v.getUint32(80,true);
 if(!n || bytes.byteLength!==84+50*n)throw Error('Invalid STL');
 const objects=Array.from({length:p.part==='Sample'?2:1},()=>({vertices:[],tris:[],ids:new Map()}));
 let x0=Infinity,x1=-Infinity,y0=Infinity,y1=-Infinity;
 for(let i=0;i<n;i++){
   let k=96+i*50;
   const o=objects[p.part==='Sample' && v.getFloat32(k,true)>0?1:0];
   const tri=[];
   for(let j=0;j<3;j++,k+=12){
     const x=v.getFloat32(k,true),y=v.getFloat32(k+4,true),z=v.getFloat32(k+8,true);
     x0=Math.min(x,x0);x1=Math.max(x,x1);y0=Math.min(y,y0);y1=Math.max(y,y1);
     const id=[x,y,z].join();
     if(!o.ids.has(id)){
       o.ids.set(id,o.vertices.length);
       o.vertices.push('<vertex x="'+x+'" y="'+y+'" z="'+z+'"/>');
     }
     tri.push(o.ids.get(id));
   }
   if(new Set(tri).size!==3)throw Error('Degenerate face');
   o.tris.push('<triangle v1="'+tri[0]+'" v2="'+tri[1]+'" v3="'+tri[2]+'"/>');
 }
 const transform='1 0 0 0 1 0 0 0 1 '+((p.bed_size-x0-x1)/2)+' '+((p.bed_size-y0-y1)/2)+' 0';
 const parts=objects.map((o,i)=>'<object type="model" id="'+(i+1)+'" name="DotDock '+(objects.length===2?(i?'Back sample':'Front sample'):p.part)+'"><mesh><vertices>'+o.vertices.join('')+'</vertices><triangles>'+o.tris.join('')+'</triangles></mesh></object>');
 const build=objects.map((_,i)=>'<item objectid="'+(i+1)+'" transform="'+transform+'"/>');
 return zip({
  '[Content_Types].xml':'<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="model" ContentType="application/vnd.ms-package.3dmanufacturing-3dmodel+xml"/></Types>',
  '_rels/.rels':'<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Target="/3D/3dmodel.model" Id="rel0" Type="http://schemas.microsoft.com/3dmanufacturing/2013/01/3dmodel"/></Relationships>',
  '3D/3dmodel.model':'<model unit="millimeter" xml:lang="en-US" xmlns="http://schemas.microsoft.com/3dmanufacturing/core/2015/02"><metadata name="Title">'+name(p)+'</metadata><metadata name="Designer">Maurizio Mangione AKA Granze</metadata><metadata name="LicenseTerms">Geometry CC BY 4.0. DotDock logo reserved. https://creativecommons.org/licenses/by/4.0/</metadata><resources>'+parts.join('')+'</resources><build>'+build.join('')+'</build></model>'
 });
}
let engineBlob;
async function render(src) {
 if(!engineBlob){
   statusEl.textContent='Loading OpenSCAD from jsDelivr…';
   const resp=await fetch('https://cdn.jsdelivr.net/npm/openscad-wasm@0.0.4/openscad.js',{integrity:'sha256-EpqGHDrMEHDqiNiAb6PB8ob8Wmy5bZJS/W5PJ6iAeas=',credentials:'omit',referrerPolicy:'no-referrer',signal:AbortSignal.timeout(60000)});
   if(!resp.ok)throw Error('Unable to load renderer');
   engineBlob=new Blob([await resp.arrayBuffer()],{type:'text/javascript'});
 }
 statusEl.textContent='Building your part…';
 function workerTask(){
   onmessage=async e=>{
     try {
       const {createOpenSCAD}=await import(URL.createObjectURL(e.data.engine));
       const cad=(await createOpenSCAD({print:()=>{},printErr:()=>{}})).getInstance();
       cad.FS.writeFile('/input.scad',e.data.source);
       const rc=cad.callMain(['/input.scad','--backend=Manifold','--export-format','binstl','-o','/part.stl']);
       if(rc)throw Error('OpenSCAD failed');
       const bytes=cad.FS.readFile('/part.stl');
       postMessage({bytes},[bytes.buffer]);
     } catch(error) {postMessage({error:String(error)})}
   }
 }
 const entry=URL.createObjectURL(new Blob(['('+workerTask.toString()+')()'],{type:'text/javascript'}));
 const worker=new Worker(entry);
 let timer;
 try {
  return await new Promise((resolve,reject)=>{
    timer=setTimeout(()=>reject(Error('Timeout')),75000);
    worker.onmessage=e=>e.data.error?reject(Error(e.data.error)):resolve(e.data.bytes);
    worker.onerror=e=>reject(Error(e.message));
    worker.postMessage({engine:engineBlob,source:src});
  });
 }finally{clearTimeout(timer);worker.terminate();URL.revokeObjectURL(entry)}
}
async function build(format){
 if(busy||!active)return;
 const p={...active};
 busy=true;update();statusEl.className='';
 form.setAttribute('aria-busy','true');
 for(const field of fields)field.disabled=true;
 form.querySelector('[type=reset]').disabled=true;
 try {
   const bytes=await render(source(p));
   const file=name(p)+'.'+format;
   const out=format==='3mf'?model(bytes,p):bytes;
   download(file,out);statusEl.textContent=file+' ready.';
 }catch(error){
   console.error(error.stack || String(error));statusEl.className='error';statusEl.textContent='Export failed. Check your connection or save the SCAD file and render it in OpenSCAD.';
 }finally{
   for(const field of fields)field.disabled=false;
   form.querySelector('[type=reset]').disabled=false;
   form.removeAttribute('aria-busy');
   const msg=statusEl.textContent;busy=false;update();statusEl.textContent=msg;
 }
}
byId('make').onclick=()=>build('3mf');
byId('stl').onclick=()=>build('stl');
