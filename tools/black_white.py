import os,re,json,shutil
from PIL import Image
import sys
S=sys.argv[1]+'/assets/minecraft/'; R='src/main/resources/resourcepacks/'
TOOL=re.compile(r'sword|pickaxe|_axe|shovel|_hoe|mace|bow|trident|spear|shears|flint_and_steel|fishing_rod|brush|shield')
def meta(n):
    os.makedirs(R+n,exist_ok=True); shutil.copy(R+'small_shield/pack.mcmeta',R+n)
    p=R+n+'/pack.mcmeta'; m=json.load(open(p)); m['pack']['description']='NIGHT INFERNO '+n.replace('_',' '); json.dump(m,open(p,'w'))
    return R+n+'/assets/minecraft/'
out=meta('black_white'); n=0
for d in ['block','item','entity','environment','colormap','painting','particle']:
    for root,_,files in os.walk(S+'textures/'+d):
        for f in files:
            src=root+'/'+f; rel=os.path.relpath(src,S)
            if not f.endswith('.png') or re.search(r'entity/(player|equipment)/',rel): continue
            if d in('item','entity') and TOOL.search(rel[9:]): continue
            os.makedirs(os.path.dirname(out+rel),exist_ok=True)
            Image.open(src).convert('RGBA').convert('LA').convert('RGBA').save(out+rel,optimize=True); n+=1
            if os.path.exists(src+'.mcmeta'): shutil.copy(src+'.mcmeta',out+rel+'.mcmeta')
print(n,'textures')
