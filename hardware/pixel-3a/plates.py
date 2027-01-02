from pathlib import Path
import struct, collections, math, zipfile, xml.etree.ElementTree as ET
root=Path(__file__).resolve().parent
(root/'3MF').mkdir(exist_ok=True)
def read(p):
    data=p.read_bytes()
    fcount,=struct.unpack_from('<I',data,80)
    assert len(data)==84+50*fcount
    vs={}; tris=[]; e=collections.Counter();vol=0
    for f in struct.iter_unpack('<12fH',data[84:]):
        a,b,c=f[3:6],f[6:9],f[9:12]
        idx=[vs.setdefault(k,len(vs)) for k in (a,b,c)]
        assert len(set(idx))==3
        tris.append(idx)
        for k in range(3):e[(idx[k-1],idx[k])]+=1
        vol+=sum(a[k]*(b[k-2]*c[k-1]-b[k-1]*c[k-2]) for k in range(3))/6
    pts=list(vs)
    bd=[(min(k),max(k)) for k in zip(*pts)]
    bad=sum(1 for (i,j),n in e.items() if n!=1 or e[(j,i)]!=1)
    print(p.name,len(tris),len(pts), 'volume',round(vol,1),'bbox',[[round(x,4) for x in v] for v in bd], 'edge errors',bad)
    assert vol>0 and not bad
    return pts,tris,bd
def fmt(x):return ('%.7f'%x).rstrip('0').rstrip('.') if abs(x)>0.0000001 else '0'
def generate(n,title,layout,stls):
    main=['<?xml version="1.0" encoding="UTF-8"?>','<model unit="millimeter" xml:lang="it-IT" xmlns="http://schemas.microsoft.com/3dmanufacturing/core/2015/02">','<metadata name="Title">'+title+'</metadata>',
          '<metadata name="Designer">Maurizio Mangione AKA Granze</metadata>',
          '<metadata name="Copyright">Copyright (c) 2027 Maurizio Mangione AKA Granze</metadata>',
          '<metadata name="LicenseTerms">Geometry CC BY 4.0. DotDock logo reserved. https://creativecommons.org/licenses/by/4.0/</metadata>',
          '<resources>']
    build=[]
    boxes=[]
    for i,(piece,x,y) in enumerate(layout,1):
        p=stls[piece]
        pts,tr,bd=read(p)
        dx=x-sum(bd[0])*0.5;dy=y-sum(bd[1])*0.5;dz=-bd[2][0]
        x0,x1=bd[0][0]+dx,bd[0][1]+dx
        y0,y1=bd[1][0]+dy,bd[1][1]+dy
        assert min(x0,y0,180-x1,180-y1)>=2.6
        assert all(max(x0-b,a-x1,y0-d,c-y1)>5 for a,b,c,d in boxes)
        boxes.append((x0,x1,y0,y1))
        main.append(f'<object id="{i}" type="model" name="{p.stem}"><mesh><vertices>')
        main.extend('<vertex x="%s" y="%s" z="%s"/>'%(fmt(u),fmt(v),fmt(w)) for u,v,w in pts)
        main.append('</vertices><triangles>')
        main.extend('<triangle v1="%d" v2="%d" v3="%d"/>'%tuple(t) for t in tr)
        main.append('</triangles></mesh></object>')
        build.append(f'<item objectid="{i}" transform="1 0 0 0 1 0 0 0 1 {fmt(dx)} {fmt(dy)} {fmt(dz)}"/>')
    main+=['</resources><build>']+build+['</build></model>']
    path=root/'3MF'/f'{n}.3mf'
    with zipfile.ZipFile(path,'w',compression=zipfile.ZIP_DEFLATED) as z:
        z.writestr('[Content_Types].xml','<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="model" ContentType="application/vnd.ms-package.3dmanufacturing-3dmodel+xml"/></Types>')
        z.writestr('_rels/.rels','<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Target="/3D/3dmodel.model" Id="rel0" Type="http://schemas.microsoft.com/3dmanufacturing/2013/01/3dmodel"/></Relationships>')
        z.writestr('3D/3dmodel.model','\n'.join(main))
    with zipfile.ZipFile(path) as z:
        for name in z.namelist():ET.fromstring(z.read(name))
    print(path,boxes)
if __name__=='__main__':
    st={p.stem:p for p in (root/'STL').glob('*.stl')}
    generate('00-Fit','DotDock - Pixel 3a 0.25 mm',[('00_Fit',90,90)],st)
    generate('00-Provino-USB','DotDock - prova USB e innesti',[('00A_Prova_frontale',60,90),('00B_Prova_retro',120,90)],st)
    generate('01-Frontale','DotDock - cornice Pixel 3a',[('01_Frontale',90,90)],st)
    generate('02-Retro','DotDock - retro ventilato Pixel 3a',[('02_Retro',90,90)],st)
