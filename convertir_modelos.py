# Convierte los .bbmodel de la carpeta modelos/ al formato que lee GeoModel
import json,base64,io,sys,os
from PIL import Image
R='src/main/resources/assets/qumara/'
def num(v):
    try: return float(v or 0)
    except ValueError: print('  expresion ignorada:',v); return 0.0
def convert(src,out,anim_prefix='animation.flor_carnivora.'):
    d=json.load(open(src,encoding='utf-8'))
    els={e['uuid']:e for e in d['elements']}; groups={g['uuid']:g for g in d.get('groups',[])}
    tex=d['textures'][0]; tw=tex.get('uv_width') or d['resolution']['width']; th=tex.get('uv_height') or d['resolution']['height']
    bones=[{'n':'__root','o':[0,0,0],'r':[0,0,0],'p':-1,'c':[]}]; ids={}
    def cube(e):
        if e.get('export') is False or e.get('visibility') is False: return None
        i=e.get('inflate',0)
        uv=[]
        for f in ['north','east','south','west','up','down']:
            fc=e['faces'].get(f)
            uv.append(None if not fc or fc.get('texture') is None else fc['uv']+[fc.get('rotation',0)])
        return {'f':[v-i for v in e['from']],'t':[v+i for v in e['to']],'o':e.get('origin',[0,0,0]),'r':e.get('rotation',[0,0,0]),'uv':uv}
    def walk(nodes,parent):
        for n in nodes:
            if isinstance(n,str):
                c=cube(els[n])
                if c: bones[parent]['c'].append(c)
            else:
                g={**groups.get(n['uuid'],{}),**{k:v for k,v in n.items() if k!='children'}}
                ids[g['uuid']]=len(bones)
                bones.append({'n':g['name'],'o':g.get('origin',[0,0,0]),'r':g.get('rotation',[0,0,0]),'p':parent,'c':[]})
                walk(n['children'],len(bones)-1)
    walk(d['outliner'],0)
    anims={}
    for a in d.get('animations',[]):
        tracks={}
        for uid,an in a.get('animators',{}).items():
            if uid not in ids: continue
            ch={}
            for k in sorted(an.get('keyframes',[]),key=lambda k:k['time']):
                c=k['channel']; p=k['data_points'][0]; x,y,z=(num(p.get(q)) for q in 'xyz')
                # Blockbench invierte X/Y en rotacion y X en posicion al animar
                if c=='rotation': x,y=-x,-y
                if c=='position': x=-x
                ch.setdefault(c,[]).append([k['time'],x,y,z,1 if k.get('interpolation')=='catmullrom' else 0])
            tracks[str(ids[uid])]=ch
        anims[a['name'].replace(anim_prefix,'')]={'len':a['length'],'loop':a['loop']=='loop','bones':tracks}
    json.dump({'tw':tw,'th':th,'bones':bones,'anims':anims},open(R+'geo/'+out+'.json','w'),separators=(',',':'))
    Image.open(io.BytesIO(base64.b64decode(tex['source'].split(',')[1]))).save(R+'textures/entity/'+out+'.png')
    print(out,len(bones),'huesos',list(anims))
M='modelos/'
convert(M+'flor_carnivora.bbmodel','qumara'); convert(M+'flor_carnivora.bbmodel','bulbo')
convert(M+'FlorQumaral.bbmodel','bulba'); convert(M+'PimpolloQumara.bbmodel','pimpollo')
convert(M+'BombaPimpolloFloral.bbmodel','floral'); convert(M+'BombaPimpolloFloral.bbmodel','bomba')
convert(M+'zombieazalea.bbmodel','azalea')

# El .bbmodel de la Bulba solo trae la forma cerrada: separa las cuatro paredes en petalos
P=R+'geo/bulba.json'; d=json.load(open(P)); bud=d['bones'][1]; keep=[]; petals={k:[] for k in 'nsew'}
for c in bud['c']:
    x=(c['f'][0]+c['t'][0])/2; z=(c['f'][2]+c['t'][2])/2
    if c['t'][1]<=3: keep.append(c)
    elif abs(x)>abs(z): petals['e' if x>0 else 'w'].append(c)
    else: petals['s' if z>0 else 'n'].append(c)
bud['c']=keep; op={}; cl={}
for k,piv,axis,sg in [('n',[0,4,-18],1,-1),('s',[0,4,18],1,1),('e',[18,4,0],3,-1),('w',[-18,4,0],3,1)]:
    i=str(len(d['bones'])); d['bones'].append({'n':'petalo_'+k,'o':piv,'r':[0,0,0],'p':1,'c':petals[k]})
    def key(t,a): v=[t,0,0,0,1]; v[axis]=sg*a; return v
    op[i]={'rotation':[key(0,0),key(.8,76)]}; cl[i]={'rotation':[key(0,76),key(1.2,0)]}
d['anims']={'open':{'len':.8,'loop':False,'bones':op},'close':{'len':1.2,'loop':False,'bones':cl}}
json.dump(d,open(P,'w'),separators=(',',':'))

# El zombie ya recibe los brazos al frente desde GeoRenderer
P=R+'geo/azalea.json'; d=json.load(open(P))
for b in d['bones']:
    if b['n'] in ('left_arm','right_arm'): b['r']=[0,0,0]
json.dump(d,open(P,'w'),separators=(',',':'))

# La cabeza del zombie venia mirando hacia atras: se gira 180 grados
P=R+'geo/azalea.json'; d=json.load(open(P))
for i,b in enumerate(d['bones']):
    if b['n']=='head':
        d['bones'].append({'n':'head_giro','o':b['o'],'r':[0,180,0],'p':i,'c':b['c']}); b['c']=[]; break
json.dump(d,open(P,'w'),separators=(',',':'))
