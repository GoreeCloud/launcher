"""The launcher's own wallpapers. blender -b -P scenes.py -- NAME OUT.png WIDTH SAMPLES"""
import sys,os;sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from lw import *
A=sys.argv[sys.argv.index("--")+1:];NAME,OUT,W,SPP=A[0],A[1],int(A[2]),int(A[3]);H=W*20//9

SUNSET=[(0,"#FFB46E"),(.05,"#FF8C7A"),(.16,"#E85C92"),(.34,"#8C4BCB"),(.6,"#4132A0"),(1,"#201C66")]
DUSK=[(0,"#E07A9C"),(.06,"#A855B0"),(.2,"#4F3CAC"),(.45,"#25267A"),(1,"#0F133F")]
NIGHT=[(0,"#2A4CA6"),(.07,"#1C2F80"),(.25,"#111B52"),(1,"#060A24")]
MORNING=[(0,"#FFE3B8"),(.08,"#FFC3A6"),(.22,"#F0A2C4"),(.45,"#8FA0EE"),(1,"#4668D8")]
DAY=[(0,"#CFEFFF"),(.12,"#9AD8FA"),(.4,"#5AAEF2"),(1,"#2A6FD6")]
WORK=[(0,"#1B2A6E"),(.12,"#121C50"),(.4,"#0B1238"),(1,"#050818")]
white=lambda n="White",e=0:mat(n,"#F7F6FF",.35,coat=.5,emit=e,emitc="#E8E4FF")

# ---------------- Personal ----------------
def homeward():
    """The scene inside the icon, large: sunset, violet hills, water and three floating app tiles."""
    reset(W,H,SPP);sky(SUNSET,1.0)
    sundisc((0,190,12.5),13.5,2.0);glowdisc((0,189,13),75,"#FF9C5C",.75,2.4)
    ridge(170,-1,38,"#C06FB8","#7F55C2",seed=3,freq=.013);ridge(140,-1,25,"#8E55B8","#5F41AE",seed=8,freq=.017);ridge(112,-1,14,"#6843A6","#432F92",seed=5,freq=.024)
    water(700,color="#0B7FA0",scale=.55,height=.17,stretch=(1,2.4),far=90)
    for x,y,k,sz,rz in ((-2.3,13.6,"amber",3.0,.62),(2.5,16.2,"rose",3.0,.9),(.3,8.4,"pale",3.3,.76)):tile(sz,.36,tilemat(k),(x,y,.42),(random.uniform(-.03,.03),random.uniform(-.04,.04),rz))
    light("AREA",(-12,-4,16),(0,10,0),1500,14,"#D9D2FF");light("AREA",(6,30,14),(0,10,0),900,10,"#FFB57A")
    camera((0,-9,7.2),(0,20,3.9),lens=37);finish(OUT,.22,1.3,.7)

def open_home():
    """A tall home frame stands in still water at dusk. Behind it the day is still warm."""
    reset(W,H,SPP);sky(DUSK,.95,stars=7)
    water(700,color="#1A2470",scale=.5,height=.09,stretch=(1,2.4),far=70,rough=.03)
    f=homeframe(3.1,.17,.42,white());f.location=(0,14,3.0)
    v=homesolid(3.1,.02,gradmat("View",[(0,"#FFC97E"),(.40,"#FFB061"),(.55,"#FF7F78"),(.78,"#EA5B97"),(1,"#6D49DC")],"Y",.9,emit=.95),inset=.10,name="View",bevel=.004);v.location=(0,14.25,3.0)
    sundisc((0,14.1,2.1),1.12,1.9);glowdisc((0,14.05,2.1),2.8,"#FFB56B",.5,2.0)
    for y,b,h,c,t,sd in ((14.02,-.1,2.9,"#C868AE","#7F4CBE",4),(13.98,-.1,1.9,"#8A4FB0","#5337A4",9)):ridge(y,b,h,c,t,seed=sd,width=5.5,freq=.42,steps=260,bottom=0)
    light("AREA",(0,13.2,2.8),(0,2,0),500,4.5,"#FFB070");light("AREA",(-7,-3,10),(0,14,3),2600,9,"#CFC9FF")
    for x,y,k,sz,rz in ((-1.5,7.6,"amber",1.05,.5),(1.7,6.6,"rose",1.15,1.0),(.05,4.4,"pale",1.25,.72)):tile(sz,.36,tilemat(k),(x,y,.16),(0,0,rz))
    camera((0,-8,3.9),(0,14,3.55),lens=43);finish(OUT,.25,1.3,.75)

def aurora():
    """The home on its own small island, under the northern lights."""
    reset(W,H,SPP,seed=11);sky(NIGHT,.9,stars=14)
    def curtain(y,xs,z0,h,lo,hi,st,seed,wob):
        n=420;vs=[];fs=[]
        for i in range(n+1):
            t=i/n;x=xs[0]+(xs[1]-xs[0])*t;yy=y+wob*noise.noise(Vector((t*3.1,seed,0)))*2;zz=z0+h*.30*noise.noise(Vector((t*2.3,seed+7,0)));hh=h*(.75+.5*noise.noise(Vector((t*9,seed+3,0))))
            vs+=[(x,yy,zz),(x+wob*.05,yy,zz+hh)]
            if i<n:fs.append((2*i,2*i+2,2*i+3,2*i+1))
        me=bpy.data.meshes.new("Aur");me.from_pydata(vs,[],fs);uv=me.uv_layers.new(name="UVMap")
        for l in me.loops:k=l.vertex_index;uv.data[l.index].uv=((k//2)/n,k%2)
        o=bpy.data.objects.new("Aur",me);bpy.context.collection.objects.link(o);m=bpy.data.materials.new("Aur");m.use_nodes=True;nt=m.node_tree;nt.nodes.clear();N=nt.nodes.new;L=nt.links.new
        out=N("ShaderNodeOutputMaterial");e=N("ShaderNodeEmission");tr=N("ShaderNodeBsdfTransparent");ad=N("ShaderNodeAddShader");t=N("ShaderNodeTexCoord");sp=N("ShaderNodeSeparateXYZ");L(t.outputs["UV"],sp.inputs[0])
        r=ramp(nt,[(0,lo),(.35,lo),(.8,hi),(1,hi)]);L(sp.outputs[1],r.inputs[0]);a=ramp(nt,[(0,"#000000"),(.07,"#FFFFFF"),(.30,"#8A8A8A"),(1,"#000000")]);L(sp.outputs[1],a.inputs[0])
        mp=N("ShaderNodeMapping");mp.inputs["Scale"].default_value=(46,.35,1);L(t.outputs["UV"],mp.inputs[0]);n1=N("ShaderNodeTexNoise");n1.inputs["Scale"].default_value=1;n1.inputs["Detail"].default_value=3;L(mp.outputs[0],n1.inputs["Vector"])
        mr=N("ShaderNodeMapRange");mr.inputs[1].default_value=.30;mr.inputs[2].default_value=.74;mr.inputs[3].default_value=.18;L(n1.outputs["Fac"],mr.inputs[0]);e1=ramp(nt,[(0,"#000000"),(.12,"#FFFFFF"),(.88,"#FFFFFF"),(1,"#000000")]);L(sp.outputs[0],e1.inputs[0])
        def mul(a_,b_):
            q=N("ShaderNodeMath");q.operation="MULTIPLY"
            for i,v in enumerate((a_,b_)):
                if isinstance(v,(int,float)):q.inputs[i].default_value=v
                else:L(v,q.inputs[i])
            return q.outputs[0]
        L(mul(mul(mul(a.outputs[0],mr.outputs[0]),e1.outputs[0]),st),e.inputs[1]);L(r.outputs[0],e.inputs[0]);L(e.outputs[0],ad.inputs[0]);L(tr.outputs[0],ad.inputs[1]);L(ad.outputs[0],out.inputs[0]);me.materials.append(m)
    curtain(150,(-62,58),34,66,"#2BE0A6","#6B5BFF",1.25,3,16);curtain(165,(-34,86),50,74,"#22C8D8","#B04BE8",.95,8,20);curtain(135,(-92,14),26,40,"#2BE0A6","#3B82F6",.7,14,12)
    ridge(120,-1,30,"#243A8C","#16246A",seed=12,freq=.015);ridge(95,-1,15,"#182A70","#0F1B50",seed=21,freq=.022)
    water(700,color="#0C2468",scale=.5,height=.045,stretch=(1,2.4),far=60,rough=.03)
    tile(5.6,.16,gradmat("Shore",[(0,"#2A3F8C"),(1,"#5E7FD0")],"Z",.8),(0,15.5,.18),(0,0,.6));tile(5.0,.12,gradmat("Moss",[(0,"#1D5C74"),(1,"#2F8E86")],"Z",.85),(0,15.5,.72),(0,0,.6))
    lamp=mat("Lamp","#FFB04A",.5,emit=5,emitc="#FF9E35");house(1.35,mat("Body5","#6D5BE8",.6),white("Roof5"),lamp,(-.35,15.4,.95),.34);light("POINT",(-.9,12.7,2.0),power=70,size=.4,color="#FFA84E")
    pine=gradmat("Pine3",[(0,"#12305E"),(1,"#2E6C8C")],"Z",.85)
    for x,y,h in ((1.75,15.6,2.7),(2.3,14.7,1.8),(-2.15,16.2,2.3),(1.1,17.2,2.2)):
        for q in range(3):bpy.ops.mesh.primitive_cone_add(vertices=24,radius1=h*(.28-.07*q),radius2=.03,depth=h*.46,location=(x,y,1.0+h*(.28+.24*q)));bpy.context.object.data.materials.append(pine);bpy.context.object.data.shade_smooth()
    light("AREA",(-10,-4,14),(0,15,2),1500,9,"#9FB6FF");light("AREA",(4,40,30),(0,15,0),1500,16,"#4BE0C0")
    camera((0,-8,4.6),(0,18,6.4),lens=36);finish(OUT,.4,1.1,.65)

def cloud_home():
    """A small white home above the clouds in the morning."""
    reset(W,H,SPP,seed=5);sky(MORNING,1.05)
    far=mat("CF","#FFE2E6",.95,sss=.3,emit=.12,emitc="#FFC6D6");near=mat("CN","#FFF0F4",.95,sss=.4,emit=.03,emitc="#D8C8FF");deep=mat("CD","#C39BE2",.95,sss=.3);low=mat("CL","#8F6CCB",.95,sss=.3)
    puffs("Isle",[(0,14,2.0,1.9),(-1.9,14.2,1.7,1.35),(1.9,13.9,1.65,1.45),(-3.2,14.4,1.3,.95),(3.3,14.3,1.35,1.0),(.6,13.0,1.5,1.3),(-1.0,13.1,1.35,1.15),(1.2,14.8,2.1,1.3)],near,.10,10)
    house(1.3,mat("Body","#7A66F0",.5),white("Roof"),mat("Lamp","#FFB04A",.5,emit=2.6,emitc="#FFA63D"),(0,14,3.35),.32)
    puffs("Sea1",cloudbank(70,(-24,24),(30,70),-5.5,(3.2,6.4),3),far,.5,8);puffs("Sea2",cloudbank(46,(-10,10),(12,26),-4.6,(1.5,2.9),8),deep,.26,8);puffs("Sea3",cloudbank(30,(-7,7),(4,11),-4.6,(1.3,2.3),21),low,.22,8)
    puffs("H1",[(-5.2,34,12.5,1.5),(-3.8,34,12.2,1.1),(-6.7,34,12.1,1.0)],far,.16,8);puffs("H2",[(6.2,40,17.5,1.6),(7.8,40,17.2,1.2),(4.6,40,17.1,1.0)],far,.16,8)
    for x,y,z,k,sz in ((-2.7,12.5,6.5,"amber",.95),(2.7,13.2,7.7,"rose",.9),(-1.2,16,10.4,"violet",1.0)):tile(sz,.36,tilemat(k),(x,y,z),(.75,random.uniform(-.3,.3),random.uniform(.2,.9)))
    light("SUN",(40,-20,34),power=3.0,color="#FFD9AE",angle=.18);light("AREA",(-14,2,10),(0,14,3),900,12,"#BFC8FF")
    camera((0,-9,5.6),(0,14,4.6),lens=42);finish(OUT,.12,1.6,.7)

def islands():
    """App tiles as small green islands in the sky."""
    reset(W,H,SPP,seed=6);sky(DAY,1.0)
    grass=gradmat("Grass",[(0,"#2F9E5B"),(1,"#7EDB7B")],"Z",.85);earth=gradmat("Earth",[(0,"#5B3FA8"),(.6,"#8A5BC2"),(1,"#C98A6A")],"Z",.8);leaf=mat("Leaf","#3DBB73",.8);leaf2=mat("Leaf2","#FF8FA8",.8);tr=mat("Trunk","#7A4B32",.8)
    lampm=mat("Lamp","#FFB04A",.5,emit=2.2,emitc="#FFA63D")
    def isle(x,y,z,s,rz,home=False,trees=3,pink=False):
        g=tile(s,.16,grass,(x,y,z),(0,0,rz));e=tile(s*.97,.44,earth,(x,y,z-s*.27),(0,0,rz),bevel=.42)
        if home:house(s*.20,mat("Body2","#F2688F",.5),white("Roof2"),lampm,(x,y+s*.05,z+s*.07),.35)
        rnd=random.Random(x+y)
        for i in range(trees):
            a=rz+rnd.uniform(0,6.28);d=s*rnd.uniform(.28,.38);tree(x+d*math.cos(a),y+d*math.sin(a),z+s*.07,s*rnd.uniform(.20,.32),leaf2 if pink and i%2 else leaf,tr)
    isle(.2,13,2.0,4.6,.72,True,5,True);isle(-3.5,20,7.6,3.0,.4,False,3);isle(4.2,24,10.6,3.2,1.0,True,3,True);isle(3.4,12,-2.4,2.2,.5,False,2,True);isle(-3.6,15,-3.6,2.8,.95,False,3);isle(-6.5,42,19,4,.6,False,3)
    cl=mat("Cl","#FFFFFF",.95,sss=.3,emit=.18,emitc="#DCEBFF")
    for b,v in (([(-7,40,3,2.4),(-4.4,40,2.4,1.8),(-9.6,40,2.4,1.7)],.2),([(8,46,14,2.4),(10.6,46,13.4,1.8),(5.6,46,13.4,1.6)],.2),([(5,30,-6,3),(8,30,-6.6,2.3),(1.6,30,-6.6,2.2)],.24),([(-9,34,-10,3.4),(-5,34,-10.6,2.6),(-13,34,-10.8,2.6)],.26)):puffs("c",b,cl,v,8)
    light("SUN",(-30,-30,46),power=3.4,color="#FFF0D6",angle=.10)
    camera((0,-12,7.2),(0,14,3.0),lens=43);finish(OUT,.06,1.8,.6)

def stepping():
    """A path of tiles leads across the water to the home at the edge of the light."""
    reset(W,H,SPP,seed=3);sky([(0,"#FFD39A"),(.05,"#FFA98A"),(.16,"#F07FA6"),(.36,"#A06BDA"),(.65,"#5B4EC6"),(1,"#2F2C8C")],1.0)
    glowdisc((0,150,14),70,"#FFC27A",.8,2.2);sundisc((0,170,17),12.5,2.0)
    ridge(140,-1,18,"#C27BC4","#8E60C8",seed=14,freq=.02);water(700,color="#1788A8",scale=.6,height=.11,stretch=(1,2.2),far=80)
    f=homeframe(4.6,.17,.42,white("Goal",.12));f.location=(0,38,4.5);light("AREA",(0,20,9),(0,38,5),1500,7,"#FFE9DA")
    ks=["pale","amber","pale","rose","pale","violet","pale","amber","pale","pale"]
    for i in range(10):
        y=2.6+i*3.7+i*i*.06;x=1.55*math.sin(i*.78+.5)*(1-i/12);tile(2.15,.34,tilemat(ks[i]),(x,y,.2),(0,0,.785+random.uniform(-.12,.12)))
    light("AREA",(-10,-6,14),(0,8,0),1700,12,"#E2DAFF");light("AREA",(0,40,12),(0,10,0),900,8,"#FFB57A")
    camera((0,-6.5,6.2),(0,24,2.7),lens=36);finish(OUT,.2,1.4,.7)

def village():
    """Homes with their lights on, among soft hills after sunset."""
    reset(W,H,SPP,seed=8);sky([(0,"#FFB08A"),(.07,"#F47F9A"),(.2,"#A45FC8"),(.42,"#4C3FAE"),(1,"#1B1A5C")],1.0,stars=5)
    sundisc((-10,200,33),9,1.8);ridge(170,0,62,"#C27CC2","#8A5AC4",seed=2,freq=.012);ridge(140,0,42,"#9A5FBC","#6845AC",seed=6,freq=.016)
    lamp=mat("Lamp","#FFB04A",.5,emit=2.6,emitc="#FFA63D");body=mat("Body3","#FFFFFF",.55);roof=white("Roof3");roofs=[mat("RA","#F2688F",.5),mat("RB","#6D5BE8",.5),mat("RC","#FFB35C",.5)]
    # One rolling valley that climbs toward the mountains.
    nx,ny=200,200;vs=[];zf=lambda x,y:-1.5+.155*y+2.7*noise.noise(Vector((x*.055+3,y*.055,2)))+.9*noise.noise(Vector((x*.13,y*.13+5,7)))
    for j in range(ny+1):
        y=-6+120*(j/ny)**1.5
        for i in range(nx+1):vs.append(((-.5+i/nx)*(46+y*1.0),y,zf((-.5+i/nx)*(46+y*1.0),y)))
    me=bpy.data.meshes.new("Valley");me.from_pydata(vs,[],[(j*(nx+1)+i,j*(nx+1)+i+1,(j+1)*(nx+1)+i+1,(j+1)*(nx+1)+i) for j in range(ny) for i in range(nx)]);o=bpy.data.objects.new("Valley",me);bpy.context.collection.objects.link(o);me.shade_smooth()
    m=gradmat("ValleyM",[(0,"#2E8C7E"),(.22,"#3C7FA0"),(.5,"#5A62B8"),(1,"#8E60BE")],"Y",.9);me.materials.append(m)
    pines=[mat("PinA","#1F6A6E",.85),mat("PinB","#2E5490",.85),mat("PinC","#4A4AA0",.85)];rnd=random.Random(9);placed=[]
    def free(x,y,r):return all((x-a)**2+(y-b)**2>(r+c)**2 for a,b,c in placed)
    for y,x in ((9,-1.7),(12.5,2.0),(17,-3.2),(20,.6),(23,5.0),(28,-5.6),(31,-1.0),(34,4.2),(41,-7.5),(43,1.6),(47,8.2),(56,-3.4),(60,5.6),(70,-9),(74,1)):
        z=zf(x,y);sc=1.0+y*.006;house(sc,body,roofs[rnd.randrange(3)] if rnd.random()<.75 else roof,lamp,(x,y,z-.12),rnd.uniform(-.45,.45));placed.append((x,y,1.5))
    for k in range(260):
        y=rnd.uniform(3,85);x=rnd.uniform(-.36,.36)*(y+13);h=rnd.uniform(1.2,2.5)
        if not free(x,y,.55) or any(b-7<y<b and abs(x-a*(y+13)/(b+13))<1.35 for a,b,c in placed if c>1):continue
        placed.append((x,y,.45));p=pines[0 if y<26 else 1 if y<50 else 2]
        for q in range(2):bpy.ops.mesh.primitive_cone_add(vertices=18,radius1=h*(.27-.07*q),radius2=.02,depth=h*.62,location=(x,y,zf(x,y)+h*(.31+.32*q)));bpy.context.object.data.materials.append(p);bpy.context.object.data.shade_smooth()
    light("SUN",(-26,70,30),power=1.6,color="#FFA98C",angle=.25);light("AREA",(-14,-8,24),(0,24,0),6500,16,"#C6BAFF")
    camera((0,-13,9.0),(0,30,8.0),lens=38);finish(OUT,.3,1.3,.6)

def tide():
    """Looking straight down: tiles drift over clear water beside a beach."""
    reset(W,H,SPP,seed=2);sky([(0,"#BFE6FF"),(1,"#EAF7FF")],.55)
    bpy.ops.mesh.primitive_plane_add(size=40);o=bpy.context.object;m=bpy.data.materials.new("Shore");m.use_nodes=True;nt=m.node_tree;b=nt.nodes["Principled BSDF"];N=nt.nodes.new;L=nt.links.new
    t=N("ShaderNodeTexCoord");s=N("ShaderNodeSeparateXYZ");L(t.outputs["Object"],s.inputs[0]);n1=N("ShaderNodeTexNoise");n1.inputs["Scale"].default_value=.22;n1.inputs["Detail"].default_value=3;L(t.outputs["Object"],n1.inputs["Vector"])
    def mth(op,a,b_=None):
        k=N("ShaderNodeMath");k.operation=op
        for i,v in enumerate((a,b_)):
            if v is None:continue
            if isinstance(v,(int,float)):k.inputs[i].default_value=v
            else:L(v,k.inputs[i])
        return k.outputs[0]
    # distance from a slanted, wavy shoreline: low is deep water, high is dry sand
    d=mth("ADD",mth("ADD",mth("MULTIPLY",s.outputs[0],.62),mth("MULTIPLY",s.outputs[1],-.30)),mth("MULTIPLY",mth("SUBTRACT",n1.outputs["Fac"],.5),5.2));d=mth("ADD",d,.7)
    f=N("ShaderNodeMapRange");f.inputs[1].default_value=-6.5;f.inputs[2].default_value=4.5;L(d,f.inputs[0])
    r=ramp(nt,[(0,"#0A5FA0"),(.26,"#128FBC"),(.46,"#2CC0CC"),(.555,"#86E6DC"),(.575,"#FFFFFF"),(.595,"#E9D3A6"),(.64,"#F0DDB4"),(1,"#F7E9C8")],"LINEAR");L(f.outputs[0],r.inputs[0])
    w=N("ShaderNodeTexVoronoi");w.feature="SMOOTH_F1";w.inputs["Scale"].default_value=1.15;w.inputs["Smoothness"].default_value=.35;n2=N("ShaderNodeTexNoise");n2.inputs["Scale"].default_value=.9;L(t.outputs["Object"],n2.inputs["Vector"]);vm=N("ShaderNodeVectorMath");vm.operation="MULTIPLY_ADD";vm.inputs[1].default_value=(1.1,1.1,1.1);L(n2.outputs["Color"],vm.inputs[0]);L(t.outputs["Object"],vm.inputs[2]);L(vm.outputs[0],w.inputs["Vector"])
    ca=mth("POWER",w.outputs["Distance"],4.0);wet=N("ShaderNodeMapRange");wet.inputs[1].default_value=.60;wet.inputs[2].default_value=.40;L(f.outputs[0],wet.inputs[0]);ca=mth("MULTIPLY",mth("MULTIPLY",ca,.9),wet.outputs[0])
    mx=N("ShaderNodeMix");mx.data_type="RGBA";mx.blend_type="ADD";mx.inputs[7].default_value=hexc("#9FEFFF");L(ca,mx.inputs[0]);L(r.outputs[0],mx.inputs[6]);L(mx.outputs[2],b.inputs["Base Color"])
    ro=N("ShaderNodeMapRange");ro.inputs[1].default_value=.55;ro.inputs[2].default_value=.60;ro.inputs[3].default_value=.16;ro.inputs[4].default_value=.95;L(f.outputs[0],ro.inputs[0]);L(ro.outputs[0],b.inputs["Roughness"])
    n3=N("ShaderNodeTexNoise");n3.inputs["Scale"].default_value=1.6;n3.inputs["Detail"].default_value=4;L(t.outputs["Object"],n3.inputs["Vector"]);bu=N("ShaderNodeBump");bu.inputs["Strength"].default_value=.16;bu.inputs["Distance"].default_value=.3;L(n3.outputs["Fac"],bu.inputs["Height"]);L(bu.outputs[0],b.inputs["Normal"]);o.data.materials.append(m)
    for x,y,k,sz,rz in ((-1.9,3.9,"amber",1.75,.35),(.15,1.5,"rose",1.75,-.22),(-2.0,-.6,"pale",1.75,.16),(.2,-3.6,"violet",1.75,.5),(-2.1,-5.6,"amber",1.75,-.3),(1.2,5.9,"pale",1.6,-.4)):tile(sz,.34,tilemat(k),(x,y,.55),(0,0,rz))
    light("SUN",(-9,7,13),power=4.2,color="#FFF3DC",angle=.05);camera((0,0,26),(0,0.001,0),lens=60);finish(OUT,.05,1.8,.5)

def snow():
    """The home after the first snow, with its lights on."""
    reset(W,H,SPP,seed=13);sky([(0,"#8FA8F0"),(.08,"#6C7FE0"),(.25,"#3F4DB4"),(.5,"#232C80"),(1,"#10164A")],.95,stars=9)
    ridge(140,-3,64,"#8C9CEC","#6172D0",seed=16,freq=.012);ridge(100,-3,34,"#6B7BD8","#4757B8",seed=17,freq=.018)
    sn=mat("Snow","#F3F6FF",.8,sss=.25);zf=hillmesh(0,70,90,3.0,-1.2,"#F3F6FF",41,f=.05)
    bpy.data.objects["Hill"].data.materials[0]=sn;lamp=mat("Lamp","#FFB04A",.5,emit=5,emitc="#FF9E35")
    x,y=.3,15;z=zf(x,y)-.15;house(1.75,mat("Body4","#6D5BE8",.6),white("Roof4"),lamp,(x,y,z),.38)
    light("POINT",(x-.5,y-3.0,z+1.6),power=170,size=.5,color="#FFA84E")
    pine=gradmat("Pine2",[(0,"#1D3B7E"),(.55,"#3C62B4"),(1,"#EAF1FF")],"Z",.85);rnd=random.Random(3)
    for k in range(34):
        yy=rnd.uniform(10,58);xx=rnd.uniform(-.40,.40)*(yy+12)
        if abs(xx-x)<2.7 and yy<19:continue
        h=rnd.uniform(2.4,4.8)
        for q in range(3):
            bpy.ops.mesh.primitive_cone_add(vertices=24,radius1=h*(.30-.075*q),radius2=.03,depth=h*.48,location=(xx,yy,zf(xx,yy)+h*(.30+.25*q)));bpy.context.object.data.materials.append(pine);bpy.context.object.data.shade_smooth()
    fl=mat("Flake","#FFFFFF",.6,emit=1.1)
    for k in range(230):
        yy=rnd.uniform(-2,30);xx=rnd.uniform(-.3,.3)*(yy+11);zz=rnd.uniform(-1,.95*(yy+10));bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=2,radius=rnd.uniform(.02,.055),location=(xx,yy,zz));bpy.context.object.data.materials.append(fl)
    light("AREA",(-12,2,18),(0,16,0),3000,12,"#A9B8FF")
    camera((0,-10,4.4),(0,16,4.6),lens=42,fstop=1.6,focus=25);finish(OUT,.45,1.3,.65)

def balloons():
    """Morning flight: balloons carry app tiles over the valley."""
    reset(W,H,SPP,seed=15);sky([(0,"#FFE0A8"),(.07,"#FFBE94"),(.2,"#F59AAE"),(.42,"#A99BEA"),(1,"#5A74DC")],1.0)
    glowdisc((-26,160,16),60,"#FFD28A",.7,2.0);ridge(170,-6,52,"#E8A2B4","#BC82C6",seed=22,freq=.012);ridge(130,-6,36,"#C583BE","#9466C0",seed=23,freq=.016);ridge(90,-6,20,"#8E60B6","#6549AC",seed=24,freq=.022);ridge(60,-6,10,"#6A4CAE","#4C3CA0",seed=25,freq=.035);ridge(42,-9,8,"#4A3C9E","#3A3390",seed=26,freq=.06,width=200);ridge(30,-17,7,"#38328C","#2C2A7C",seed=27,freq=.08,width=160)
    def balloon(x,y,z,r,a,b_,k):
        ma=bpy.data.materials.new("Ball");ma.use_nodes=True;nt=ma.node_tree;b=nt.nodes["Principled BSDF"];b.inputs["Roughness"].default_value=.5;t=nt.nodes.new("ShaderNodeTexCoord");g=nt.nodes.new("ShaderNodeTexGradient");g.gradient_type="RADIAL";nt.links.new(t.outputs["Object"],g.inputs[0]);mu=nt.nodes.new("ShaderNodeMath");mu.operation="MULTIPLY";mu.inputs[1].default_value=8;nt.links.new(g.outputs[0],mu.inputs[0]);fr=nt.nodes.new("ShaderNodeMath");fr.operation="FRACT";nt.links.new(mu.outputs[0],fr.inputs[0]);gt=nt.nodes.new("ShaderNodeMath");gt.operation="GREATER_THAN";gt.inputs[1].default_value=.5;nt.links.new(fr.outputs[0],gt.inputs[0]);mx=nt.nodes.new("ShaderNodeMix");mx.data_type="RGBA";mx.inputs[6].default_value=hexc(a);mx.inputs[7].default_value=hexc(b_);nt.links.new(gt.outputs[0],mx.inputs[0]);nt.links.new(mx.outputs[2],b.inputs["Base Color"])
        bpy.ops.mesh.primitive_uv_sphere_add(segments=64,ring_count=40,radius=1);o=bpy.context.object
        for v in o.data.vertices:
            if v.co.z<0:q=-v.co.z;f=(1-q*q)**.5 if q<1 else 0;tgt=max(.16,1-.86*q**1.25);v.co.x*=tgt/max(f,1e-3) if f>1e-3 else 0;v.co.y*=tgt/max(f,1e-3) if f>1e-3 else 0;v.co.z*=1.28
        o.scale=(r,)*3;o.location=(x,y,z);o.data.shade_smooth();o.data.materials.append(ma)
        rope=mat("Rope","#5B3FA8",.7)
        for sx in(-1,1):
            for sy in(-1,1):
                p=Vector((x+sx*r*.13,y+sy*r*.13,z-r*1.24));q=Vector((x+sx*r*.2,y+sy*r*.2,z-r*1.78));bpy.ops.mesh.primitive_cylinder_add(radius=r*.012,depth=(p-q).length,location=(p+q)/2);c=bpy.context.object;c.rotation_euler=(p-q).to_track_quat("Z","Y").to_euler();c.data.materials.append(rope)
        tile(r*.62,.40,tilemat(k),(x,y,z-r*1.9),(0,0,.5))
    balloon(-.7,13,6.4,2.35,"#F2688F","#FFE9DC","pale");balloon(3.6,24,12.6,2.3,"#FFB35C","#FFF4DE","amber");balloon(-5.0,30,15.8,2.2,"#6D5BE8","#EDE8FF","violet");balloon(4.0,17,2.2,1.4,"#2BA6B8","#E8FFFD","pale");balloon(-7,52,14.0,2.4,"#FF8E8C","#FFF1E2","rose");balloon(9.5,66,27.5,2.6,"#7A6BFF","#FFE9DC","violet")
    light("SUN",(-34,-14,22),power=3.2,color="#FFDDB0",angle=.12);light("AREA",(12,-4,8),(0,14,5),900,10,"#B8BEFF")
    camera((0,-11,5.2),(0,14,5.9),lens=42);finish(OUT,.10,1.6,.6)

# ---------------- Work ----------------
def corridor():
    """One home after another, each edge lit, leading into the light."""
    reset(W,H,SPP,seed=4);sky([(0,"#0A1236"),(1,"#050817")],.6)
    dark=mat("Dark","#16246A",.22,metal=.5,coat=.6);n=17
    for i in range(n):
        y=6.5+i*3.1;o=homeframe(3.0,.13,.42,dark,name=f"H{i}");o.location=(0,y,3.0);t=i/(n-1);stops=["#18C9E6","#2C86FF","#5B4BFF","#9A4BFF","#FF5C9C"];q=t*4;k=min(3,int(q));fr=q-k
        ca,cb=[Vector([int(stops[j][p:p+2],16) for p in (1,3,5)]) for j in (k,k+1)];cc=ca.lerp(cb,fr);hx="#%02X%02X%02X"%tuple(int(v) for v in cc)
        l=flat("Edge",[homeline(3.0,.13),homeline(3.0,.146)[::-1]],.16,.004,mat(f"Edge{i}","#000000",emit=3.2-.9*t,emitc=hx),2);l.rotation_euler=(math.pi/2,0,0);l.location=(0,y-.55,3.0)
    e=homesolid(3.0,.02,mat("End","#000000",emit=1.6,emitc="#FFB79A"),inset=.13,bevel=.004);e.location=(0,6.5+n*3.1,3.0)
    bpy.ops.mesh.primitive_plane_add(size=300,location=(0,60,-.02));bpy.context.object.data.materials.append(mat("Floor","#0D1850",.10,metal=.2,coat=1))
    camera((0,-7.0,3.7),(0,14,3.15),lens=39);finish(OUT,.45,.8,.7)

def tilefield():
    """A dark sea of app tiles rolls over a floor of light."""
    reset(W,H,SPP,seed=7);sky([(0,"#1C2A7C"),(.10,"#121B56"),(.4,"#0A1138"),(1,"#050820")],.9,stars=6)
    bpy.ops.mesh.primitive_plane_add(size=120,location=(0,48,-1.0));o=bpy.context.object;m=gradmat("Lightfloor",[(0,"#0FB4DA"),(.16,"#1590F0"),(.30,"#5B4BFF"),(.48,"#C043D8"),(.75,"#FF6A7E"),(1,"#FF9A5E")],"Y",.8,emit=1.55);o.data.materials.append(m)
    base=mat("Glass","#17266E",.24,metal=.25,coat=.9);hi=mat("Glass2","#1F338C",.24,metal=.2,coat=.9);P=[tile(1.02,.55,base,bevel=.30),tile(1.02,.55,hi,bevel=.30)]
    for p in P:p.location=(0,0,-500)
    for i in range(-24,25):
        for j in range(-4,62):
            x,y=i*1.16,j*1.16
            if abs(x)>.44*(y+12):continue
            z=.62*math.sin(x*.34+y*.23)+.5*math.sin(y*.19-x*.17+1.2)+.10*random.random();o=bpy.data.objects.new("T",P[random.random()<.3].data);o.location=(x,y,z);bpy.context.collection.objects.link(o)
    light("AREA",(-14,34,20),(0,14,0),5200,14,"#A9C0FF");light("AREA",(14,-2,12),(0,10,0),900,10,"#C7A2FF")
    camera((0,-9.5,8.6),(0,17,-.6),lens=37,fstop=2.8,focus=19);finish(OUT,.5,.9,.65)

def glass():
    """Large sheets of frosted glass in the shape of an app tile, over slow color."""
    reset(W,H,SPP,seed=9);sky([(0,"#16226A"),(1,"#0A1030")],.7)
    bpy.ops.mesh.primitive_plane_add(size=80,location=(0,17,0),rotation=(math.pi/2,0,0));bpy.context.object.data.materials.append(gradmat("Back",[(0,"#0B1240"),(.5,"#14205E"),(1,"#0B1240")],"Y",.8,emit=.35))
    for x,z,r,lo,hi in ((-2.8,4.2,2.6,"#0A7FB4","#22D3E6"),(3.0,.3,2.8,"#3423B8","#8B6BFF"),(-1.4,-5.0,2.5,"#B01F6A","#FF7FA6"),(3.4,7.4,1.7,"#E8702A","#FFC26B")):
        bpy.ops.mesh.primitive_uv_sphere_add(segments=64,ring_count=32,radius=r,location=(x,13,z));o=bpy.context.object;o.data.shade_smooth();o.data.materials.append(gradmat("Orb"+lo,[(0,lo),(1,hi)],"Z",.35,emit=.75,coat=.4))
    g=mat("Sheet","#EEF2FF",.30,trans=1,ior=1.25,coat=.8)
    for x,y,z,sz,a in ((-1.4,8.0,3.7,5.0,.30),(1.5,5.8,-.5,5.4,-.16),(-1.1,3.6,-4.9,4.8,.22)):tile(sz,.10,g,(x,y,z),(math.pi/2,a,0),r=.28,bevel=.45)
    light("AREA",(-6,-4,9),(0,6,0),900,4,"#DDE6FF");light("AREA",(7,-2,-3),(0,6,0),420,3,"#8FB4FF")
    camera((0,-13,0),(0,6,0),lens=50);finish(OUT,.10,1.5,.7)

def skyline():
    """A night city built from app tiles, mirrored in the water."""
    reset(W,H,SPP,seed=17);sky([(0,"#4B4FD0"),(.06,"#3438A4"),(.2,"#1B2068"),(.5,"#0C1140"),(1,"#050820")],1.0,stars=8)
    water(500,color="#0B1650",scale=.7,height=.06,stretch=(1,2.4),far=70,rough=.05)
    body=[mat(f"B{i}",c,.30,metal=.2,coat=.6) for i,c in enumerate(("#1A2A74","#22348A","#2A3FA2"))];glow=[mat(f"G{i}","#000000",emit=e,emitc=c) for i,(c,e) in enumerate((("#19C4E0",1.7),("#FF9A2E",1.8),("#7A5BFF",1.8),("#F0447E",1.6)))]
    PB=[[tile(1,.30,b) for b in body],[tile(.94,.05,g,bevel=.4) for g in glow]]
    for l in PB:
        for p in l:p.location=(0,0,-500)
    rnd=random.Random(4)
    def tower(x,y,w,n):
        c=rnd.randrange(4);h=.30*w
        for k in range(n):
            o=bpy.data.objects.new("F",PB[0][rnd.randrange(3)].data);o.scale=(w,)*3;o.location=(x,y,.2+k*h*1.22);o.rotation_euler=(0,0,.785);bpy.context.collection.objects.link(o)
            if rnd.random()<.62:g=bpy.data.objects.new("L",PB[1][c if rnd.random()<.8 else rnd.randrange(4)].data);g.scale=(w,)*3;g.location=(x,y,.2+(k+.5)*h*1.22);g.rotation_euler=(0,0,.785);bpy.context.collection.objects.link(g)
    for row,(y,k,mn,mx) in enumerate(((22,6,3,8),(27,7,7,15),(33,8,12,24),(41,9,9,20))):
        for i in range(k):
            x=(i-(k-1)/2)*(2.5+.35*row)+rnd.uniform(-.3,.3);centre=1-abs(i-(k-1)/2)/(k/2);tower(x,y+rnd.uniform(-1,1),rnd.uniform(1.5,2.1)+.15*row,int(mn+(mx-mn)*(.35+.65*centre)*rnd.uniform(.7,1)))
    light("AREA",(-20,2,24),(0,30,6),6500,16,"#8FA8FF");light("AREA",(22,20,10),(0,30,6),2600,10,"#C08BFF")
    camera((0,-12,4.6),(0,28,8.2),lens=40);finish(OUT,.5,.8,.65)

def ascent():
    """A winding staircase of app tiles climbs through the night to a home with its lights on."""
    reset(W,H,SPP,seed=19);sky([(0,"#2A3FB0"),(.10,"#1A2678"),(.35,"#0E1548"),(1,"#050820")],1.0,stars=14)
    n=30;cols=["#0FA9D0","#2C7BFF","#5B4BFF","#9A4BFF","#F0447E","#FF9A2E"];cy=17
    for i in range(n):
        t=i/(n-1);a=-1.25+t*math.tau*1.72;R=3.05-.75*t;x=R*math.cos(a);y=cy+R*math.sin(a);z=-7.6+t*13.4;q=t*5;k=min(4,int(q));f=q-k
        ca,cb=[Vector([int(cols[j][p:p+2],16) for p in (1,3,5)]) for j in (k,k+1)];hx="#%02X%02X%02X"%tuple(int(v) for v in ca.lerp(cb,f))
        tile(1.95,.20,mat(f"S{i}",hx,.30,coat=.8,emit=.16),(x,y,z),(0,0,a),bevel=.4)
    a=-1.25+math.tau*1.72+.55;hx,hy,hz=.0,cy,6.35;tile(3.0,.16,mat("Top","#EEF1FF",.3,coat=.6,emit=.05),(hx,hy,hz),(0,0,.5),bevel=.4)
    lamp=mat("Lamp","#FFB04A",.5,emit=4,emitc="#FF9E35");house(1.0,mat("Body6","#F2688F",.5),white("Roof6",.12),lamp,(hx,hy,hz+.24),.30);light("POINT",(hx-.4,hy-2.0,hz+1.0),power=110,size=.4,color="#FFB05A")
    glowdisc((0,24,8.0),13,"#8B5BF0",.35,2.4)
    cl=mat("NightCloud","#3A4CB0",.95,sss=.3,emit=.10,emitc="#4B5FD8");puffs("nc",cloudbank(60,(-16,16),(14,40),-12.4,(2.4,4.6),12),cl,.34,8)
    light("AREA",(-10,1,14),(0,cy,1),3600,8,"#E9EDFF");light("AREA",(10,8,-4),(0,cy,-2),1500,8,"#7F8BFF")
    camera((0,-15,5.0),(0,cy,2.55),lens=43);finish(OUT,.28,1.1,.65)

def orbit():
    """App tiles circle a glowing home."""
    reset(W,H,SPP,seed=23);sky([(0,"#1D2C86"),(.4,"#0E174E"),(1,"#050820")],.9,stars=14);tilt=math.radians(30)
    e=bpy.data.objects.new("System",None);bpy.context.collection.objects.link(e);e.location=(0,16,1.6);e.rotation_euler=(tilt,math.radians(-20),0)
    h=homesolid(1.75,.9,gradmat("Core",[(0,"#FFB35C"),(.5,"#F2688F"),(1,"#7A5BF0")],"Y",.4,emit=.62,coat=.7),inset=.12,bevel=.10);h.location=(0,16,1.6);f=homeframe(1.75,.13,.95,white("OF",.10));f.location=(0,16,1.6)
    glowdisc((0,18.5,1.6),16,"#C04B9A",.42,3.2)
    ks=["teal","amber","violet","rose","pale"];rnd=random.Random(8)
    for j,(R,m,s_) in enumerate(((3.5,6,1.05),(5.5,9,1.25),(8.0,12,1.5))):
        bpy.ops.mesh.primitive_torus_add(major_radius=R,minor_radius=.022,major_segments=256,minor_segments=8);r=bpy.context.object;r.parent=e;r.data.materials.append(mat(f"Ring{j}","#000000",emit=1.4,emitc=["#19C4E0","#6B6BFF","#F0447E"][j]))
        for i in range(m):
            a=i/m*math.tau+j*.7+.35+rnd.uniform(-.08,.08);o=tile(s_,.34,tilemat(ks[(i+2*j)%5],.25,.8,emit=.10),(R*math.cos(a),R*math.sin(a),0),(rnd.uniform(-.3,.3),rnd.uniform(-.3,.3),a));o.parent=e
    light("AREA",(-8,-2,13),(0,16,1),3200,8,"#F0F2FF");light("AREA",(9,4,-7),(0,16,0),1300,7,"#8B7BFF");camera((0,-13,3.4),(0,16,1.9),lens=41);finish(OUT,.3,1.1,.65)

def links():
    """Tiles on dark glass, joined by paths of light."""
    reset(W,H,SPP,seed=29);sky([(0,"#1C2B74"),(.5,"#0D1544"),(1,"#060A24")],.8)
    bpy.ops.mesh.primitive_plane_add(size=200);bpy.context.object.data.materials.append(mat("Floor2","#0E1A58",.16,metal=.15,coat=1))
    g=1.9;rnd=random.Random(12);nodes={}
    for i in range(-5,6):
        for j in range(-6,18):
            if rnd.random()<.40:nodes[(i,j)]=rnd.choice(["teal","violet","night","night","night","rose","amber"])
    body={k:tilemat(k,.24,.8,emit=.10) for k in set(nodes.values())}
    for (i,j),k in nodes.items():tile(1.12,.36,body[k],(i*g,j*g,.24))
    cols=[("#19C4E0",2.0),("#6B5BFF",2.2),("#F0447E",1.8),("#FF9A2E",1.8)];ms=[mat(f"P{i}","#000000",emit=e,emitc=c) for i,(c,e) in enumerate(cols)]
    def bar(a,b,m):
        cx,cy=(a[0]+b[0])/2,(a[1]+b[1])/2;bpy.ops.mesh.primitive_cube_add(size=1,location=(cx,cy,.03));o=bpy.context.object;o.scale=(abs(a[0]-b[0])+.05,abs(a[1]-b[1])+.05,.035);o.data.materials.append(m)
    ks=list(nodes)
    for a in ks:
        near=sorted((b for b in ks if b!=a),key=lambda b:abs(b[0]-a[0])+abs(b[1]-a[1]))[:2];m=ms[rnd.randrange(4)]
        for b in near[:1+(rnd.random()<.5)]:p,q=(a[0]*g,a[1]*g),(b[0]*g,b[1]*g);bar(p,(q[0],p[1]),m);bar((q[0],p[1]),q,m)
    light("AREA",(-12,16,14),(0,8,0),2400,10,"#A9BEFF");light("AREA",(12,-4,12),(0,8,0),900,9,"#C7A2FF")
    camera((0,-10,17),(0,7.4,0),lens=50,fstop=2.4,focus=22);bpy.context.scene.camera.rotation_euler.rotate_axis("Z",math.radians(26));finish(OUT,.45,.8,.6)

def layers():
    """Five floating layers, one above the other, with light between them."""
    reset(W,H,SPP,seed=31);sky([(0,"#0A1040"),(.10,"#0B1244"),(1,"#101A5C")],.8)
    cs=[("#0E1A58","#19C4E0"),("#15236C","#2C86FF"),("#1C2B80","#6B5BFF"),("#263494","#C04BE0"),("#EEF1FF","#FF7A8E")]
    for i,(c,l) in enumerate(cs):
        z=-4.6+i*2.35;tile(5.4,.11,mat(f"L{i}",c,.24,metal=.1 if i<4 else 0,coat=.9),(0,14,z),(0,0,.785),r=.26,bevel=.45)
        if i<4:tile(5.0,.02,mat(f"E{i}","#000000",emit=1.5,emitc=l),(0,14,z+.42),(0,0,.785),r=.26,bevel=.4)
    for (u,v),k in zip(((-1,-1),(0,-1),(1,-1),(-1,0),(1,0),(-1,1),(0,1),(1,1),(0,0)),("amber","rose","teal","violet","amber","teal","violet","rose","pale")):
        c,s_=math.cos(.785),math.sin(.785);x,y=u*1.45,v*1.45;tile(1.02,.34,tilemat(k,.28,.7),(x*c-y*s_,14+x*s_+y*c,-4.6+4*2.35+.52),(0,0,.785))
    bpy.ops.mesh.primitive_plane_add(size=200,location=(0,0,-7.4));bpy.context.object.data.materials.append(mat("Floor3","#0A1242",.18,metal=.2,coat=1))
    light("AREA",(-9,0,15),(0,14,2),2600,8,"#E4EAFF");light("AREA",(10,6,4),(0,14,0),900,7,"#8B7BFF")
    camera((0,-14,15.5),(0,14,-.1),lens=47);finish(OUT,.35,.9,.6)

def relief():
    """A calm wall of app tiles at different depths, one home among them."""
    reset(W,H,SPP,seed=37);sky([(0,"#26379A"),(1,"#141D5C")],.55)
    ms=[mat(f"W{i}",c,.55,coat=.25) for i,c in enumerate(("#2A3A98","#2E41A8","#3449B8","#3B32A0","#2A4FB0"))];P=[tile(1.9,.5,m,bevel=.35,r=.27) for m in ms]
    for p in P:p.location=(0,0,-500)
    rnd=random.Random(6)
    for i in range(-3,4):
        for j in range(-5,6):
            if (i,j)==(0,1):continue
            o=bpy.data.objects.new("T",P[rnd.randrange(5)].data);o.location=(i*2.06,8+rnd.choice([0,.18,.42,.7,1.0]),j*2.06);o.rotation_euler=(math.pi/2,0,0);bpy.context.collection.objects.link(o)
    t=tile(1.9,.5,gradmat("Hero",[(0,"#FF9A4E"),(.5,"#F2688F"),(1,"#8B5BF0")],"Y",.4,coat=.6),(0,7.75,2.06),(math.pi/2,0,0),r=.27,bevel=.35)
    f=homeframe(.56,.17,.20,white("RF"));f.location=(0,7.2,2.02)
    bpy.ops.mesh.primitive_plane_add(size=60,location=(0,9.6,0),rotation=(math.pi/2,0,0));bpy.context.object.data.materials.append(mat("WB","#141E66",.8))
    light("AREA",(-10,-2,12),(0,8,0),2300,3.4,"#E9ECFF");light("AREA",(10,0,-10),(0,8,0),500,9,"#8B7BFF")
    camera((0,-16,0),(0,8,0),lens=56);finish(OUT,.05,1.8,.5)

def liftoff():
    """App tiles lift off above the curve of a night planet."""
    reset(W,H,SPP,seed=41);sky([(0,"#1C2E8C"),(.12,"#121C5C"),(.4,"#0A1138"),(1,"#040716")],.9,stars=14)
    bpy.ops.mesh.primitive_uv_sphere_add(segments=256,ring_count=128,radius=60,location=(0,70,-66));p=bpy.context.object;p.data.shade_smooth();p.data.materials.append(mat("Planet","#101C66",.45,coat=.3))
    bpy.ops.mesh.primitive_uv_sphere_add(segments=256,ring_count=128,radius=61.6,location=(0,71.5,-66));a=bpy.context.object;a.data.shade_smooth();m=bpy.data.materials.new("Air");m.use_nodes=True;nt=m.node_tree;nt.nodes.clear();N=nt.nodes.new;L=nt.links.new
    out=N("ShaderNodeOutputMaterial");ad=N("ShaderNodeAddShader");tr=N("ShaderNodeBsdfTransparent");e=N("ShaderNodeEmission");lw_=N("ShaderNodeLayerWeight");lw_.inputs[0].default_value=.5;r=ramp(nt,[(0,"#000000"),(.70,"#0A1E70"),(.90,"#2C86FF"),(.965,"#38D6E8"),(1,"#000000")],"LINEAR");L(lw_.outputs["Facing"],r.inputs[0]);L(r.outputs[0],e.inputs[0]);e.inputs[1].default_value=.75;L(e.outputs[0],ad.inputs[0]);L(tr.outputs[0],ad.inputs[1]);L(ad.outputs[0],out.inputs[0]);a.data.materials.append(m);a.visible_shadow=False
    def trail(x,y,z,w,length,c1,c2,st):
        bpy.ops.mesh.primitive_plane_add(size=1,location=(x,y+.05,z-length/2),rotation=(math.pi/2,0,0));o=bpy.context.object;o.scale=(w,length,1);m=bpy.data.materials.new("Tr");m.use_nodes=True;nt=m.node_tree;nt.nodes.clear();N=nt.nodes.new;L=nt.links.new
        out=N("ShaderNodeOutputMaterial");ad=N("ShaderNodeAddShader");tr=N("ShaderNodeBsdfTransparent");e=N("ShaderNodeEmission");t=N("ShaderNodeTexCoord");sp=N("ShaderNodeSeparateXYZ");L(t.outputs["Generated"],sp.inputs[0]);r=ramp(nt,[(0,c2),(.62,c1),(.93,c1),(1,"#FFE9C8")]);L(sp.outputs[1],r.inputs[0])
        across=ramp(nt,[(0,"#000000"),(.28,"#3C3C3C"),(.5,"#FFFFFF"),(.72,"#3C3C3C"),(1,"#000000")]);L(sp.outputs[0],across.inputs[0]);along=ramp(nt,[(0,"#000000"),(.35,"#1C1C1C"),(.8,"#8A8A8A"),(1,"#FFFFFF")]);L(sp.outputs[1],along.inputs[0]);q=N("ShaderNodeMath");q.operation="MULTIPLY";L(across.outputs[0],q.inputs[0]);L(along.outputs[0],q.inputs[1]);q2=N("ShaderNodeMath");q2.operation="MULTIPLY";q2.inputs[1].default_value=st;L(q.outputs[0],q2.inputs[0]);L(q2.outputs[0],e.inputs[1]);L(r.outputs[0],e.inputs[0]);L(e.outputs[0],ad.inputs[0]);L(tr.outputs[0],ad.inputs[1]);L(ad.outputs[0],out.inputs[0]);o.data.materials.append(m);o.visible_shadow=False
    for x,y,z,sz,k,c1,c2,ln in ((-.2,13,6.1,1.9,"pale","#8B7BFF","#2C4BFF",13),(-2.7,16,3.4,1.6,"amber","#FF9A2E","#F0447E",11),(2.6,15,2.2,1.6,"rose","#F0447E","#7A3BE0",10),(3.6,24,11.4,1.7,"teal","#19C4E0","#2C6BFF",17),(-4.2,27,13.0,1.7,"violet","#8B6BFF","#3B4BFF",18)):
        tile(sz,.34,tilemat(k,.28,.8,emit=.06),(x,y,z),(math.radians(62),0,random.uniform(-.12,.12)),bevel=.32);trail(x,y+.3,z-sz*.30,sz*.80,ln,c1,c2,1.7)
        light("POINT",(x,y-.2,z-1.0),power=60,size=.4,color=c1)
    light("AREA",(-9,0,16),(0,14,5),1700,8,"#E2E8FF");camera((0,-9,5.0),(0,14,4.6),lens=39);finish(OUT,.45,1.0,.65)

PERSONAL=["homeward","open_home","aurora","cloud_home","islands","stepping","village","tide","snow","balloons"]
WORKSET=["corridor","tilefield","glass","skyline","ascent","orbit","links","layers","relief","liftoff"]
globals()[NAME]()
