"""The Work wallpapers. blender -b --factory-startup -P work.py -- NAME OUT.png WIDTH SAMPLES
Quiet, photographic scenes: few colors, real materials, one clear light. The upper half carries the picture, the lower half stays calm for icons."""
import sys,os;sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from lw import *
import numpy as np
A=sys.argv[sys.argv.index("--")+1:];NAME,OUT,W,SPP=A[0],A[1],int(A[2]),int(A[3]);H=W*20//9
TAU=math.tau

def start(seed=1,look="AgX - Medium High Contrast",exposure=0.0,bounces=8):
    s=reset(W,H,SPP,seed);s.view_settings.view_transform="AgX";s.view_settings.look=look;s.view_settings.exposure=exposure;s.cycles.max_bounces=bounces;s.cycles.adaptive_threshold=.015;return s
def world(stops,strength=1.0):return sky(stops,strength)
def grid(name,X,Y,Z,material,smooth=True):
    ny,nx=X.shape;co=np.stack([X,Y,Z],-1).reshape(-1,3).astype(np.float32);i=np.arange(ny*nx).reshape(ny,nx)
    q=np.stack([i[:-1,:-1],i[:-1,1:],i[1:,1:],i[1:,:-1]],-1).reshape(-1,4)
    me=bpy.data.meshes.new(name);me.vertices.add(len(co));me.vertices.foreach_set("co",co.ravel());me.loops.add(q.size);me.loops.foreach_set("vertex_index",q.ravel().astype(np.int32))
    me.polygons.add(len(q));me.polygons.foreach_set("loop_start",np.arange(0,q.size,4,dtype=np.int32));me.update(calc_edges=True);me.validate()
    if smooth:me.shade_smooth()
    o=bpy.data.objects.new(name,me);bpy.context.collection.objects.link(o);me.materials.append(material);return o
def pn(x,y,seed=0):
    """Gradient noise for whole arrays, about -1 to 1."""
    r=np.random.RandomState(seed);p=r.permutation(512);p=np.concatenate([p,p]);g=r.rand(512)*TAU;gx,gy=np.cos(g),np.sin(g)
    xi=np.floor(x).astype(int);yi=np.floor(y).astype(int);xf=x-xi;yf=y-yi;u=xf**3*(xf*(xf*6-15)+10);v=yf**3*(yf*(yf*6-15)+10);xi&=511;yi&=511
    def c(i,j):k=p[(p[(xi+i)&511]+yi+j)&511];return gx[k]*(xf-i)+gy[k]*(yf-j)
    a=c(0,0)+(c(1,0)-c(0,0))*u;b=c(0,1)+(c(1,1)-c(0,1))*u;return (a+(b-a)*v)*1.5
def nodes(m):return m.node_tree,m.node_tree.nodes.new,m.node_tree.links.new,m.node_tree.nodes["Principled BSDF"]
def grain(m,scale=400,strength=.05,dist=.01,detail=3,coord="Object"):
    nt,N,L,b=nodes(m);t=N("ShaderNodeTexCoord");n=N("ShaderNodeTexNoise");n.inputs["Scale"].default_value=scale;n.inputs["Detail"].default_value=detail;L(t.outputs[coord],n.inputs["Vector"])
    bu=N("ShaderNodeBump");bu.inputs["Strength"].default_value=strength;bu.inputs["Distance"].default_value=dist;L(n.outputs["Fac"],bu.inputs["Height"]);L(bu.outputs[0],b.inputs["Normal"]);return m
def mix(a,b,t):
    ca,cb=[Vector([int(c[p:p+2],16) for p in (1,3,5)]) for c in (a,b)];return "#%02X%02X%02X"%tuple(int(round(v)) for v in ca.lerp(cb,t))
def scale_color(stops,t):
    for (p,a),(q,b) in zip(stops,stops[1:]):
        if t<=q:return mix(a,b,(t-p)/(q-p))
    return stops[-1][1]

def satin():
    """Heavy satin in midnight blue, one warm light across its folds."""
    start(3,exposure=.55)
    world([(0,"#0A1022"),(1,"#101A36")],.25)
    x=np.linspace(-6,6,900);z=np.linspace(-10,10,1500);X,Z=np.meshgrid(x,z);th=math.radians(28)
    a=X*math.cos(th)-Z*math.sin(th);b=X*math.sin(th)+Z*math.cos(th)
    a=a+1.15*np.sin(.33*b+.5)+.42*np.sin(.71*b+2.0)+.9*pn(a*.16+4,b*.13,3)+.22*pn(a*.5,b*.32+9,5)
    f=lambda q,e:1-np.sqrt(np.sin(q)**2+e)
    amp=.65+.45*pn(a*.12,b*.16+3,8)
    h=1.55*amp*f(a*.78+.3,.05)+.50*(.6+.6*pn(a*.3,b*.2,12))*f(a*1.75+.5*np.sin(b*.4),.045)+.10*f(a*4.1+1.2*np.sin(b*.3+1),.10)*(.5+.5*pn(a*.4,b*.3+5,14))
    m=mat("Satin","#16306A",.36,metal=.30,sheen=.8);b_=m.node_tree.nodes["Principled BSDF"];b_.inputs["Sheen Tint"].default_value=hexc("#8FB0FF");b_.inputs["Sheen Roughness"].default_value=.35;b_.inputs["Specular IOR Level"].default_value=.8
    grid("Silk",X,-h,Z,m)
    light("AREA",(-7,-3.2,8.5),(0,0,1.5),1500,3.2,"#FFD9AE");light("AREA",(8,-5,-3),(0,0,-2),620,5,"#5E8BFF");light("AREA",(5,-2.4,9),(1,0,4),260,2,"#FFE9D0");light("AREA",(-7,-3.0,-7),(0,0,-4),420,3,"#E7C3A4")
    camera((0,-21,0),(0,0,0),lens=58);finish(OUT,.05,1.2,.6)

def pages():
    """Leaves of thin paper open like a book in soft daylight."""
    start(5,look="AgX - Base Contrast",exposure=.35)
    world([(0,"#33456F"),(.5,"#22315A"),(1,"#141F40")],.75)
    n=44;stops=[(0,"#101B3E"),(.22,"#24407E"),(.45,"#5F84BE"),(.68,"#C3CFE2"),(.86,"#F1E6D8"),(1,"#E7B98E")]
    s=np.linspace(-1,1,260);r=np.linspace(0,1,150);R,S=np.meshgrid(r,s)
    for k in range(n):
        t=k/(n-1);phi=math.radians(-62+168*t);L_=9.4-1.8*abs(t-.55)
        ang=phi+(.95-1.5*t)*R**1.5*.8+.30*S*(1-.3*t);rad=R*L_
        X=3.0-rad*np.cos(ang)*.92+.55*S;Y=5.2*S+rad*.18*np.sin(ang*1.3);Z=-3.9+rad*np.sin(ang)+.9*S*S+.10*np.sin(S*3+k*.2)*R
        c=scale_color(stops,t);m=mat(f"Leaf{k}",c,.62,sss=.0);nt,N,L,b=nodes(m);tr=N("ShaderNodeBsdfTranslucent");tr.inputs[0].default_value=hexc(mix(c,"#FFE2C2",.25));mx=N("ShaderNodeMixShader");mx.inputs[0].default_value=.34
        out=nt.nodes["Material Output"];L(b.outputs[0],mx.inputs[1]);L(tr.outputs[0],mx.inputs[2]);L(mx.outputs[0],out.inputs[0])
        o=grid(f"Leaf{k}",X,Y,Z,m);q=o.modifiers.new("s","SOLIDIFY");q.thickness=.018
    light("AREA",(-7,-7,9),(0,0,0),1500,3.5,"#FFF1DF");light("AREA",(6,7,6),(0,0,0),1300,5,"#BCD0FF")
    camera((0,-19,2.2),(0,0,-.2),lens=48);finish(OUT,.04,1.6,.6)

def evening_glass():
    """Ribbed glass in front of an evening glow."""
    start(15,exposure=.15,bounces=12)
    world([(0,"#0A1022"),(1,"#0A1022")],.2)
    m=bpy.data.materials.new("Glow");m.use_nodes=True;nt=m.node_tree;nt.nodes.clear();N=nt.nodes.new;L=nt.links.new;out=N("ShaderNodeOutputMaterial");e=N("ShaderNodeEmission");L(e.outputs[0],out.inputs[0]);tc=N("ShaderNodeTexCoord");col=None
    for (cx,cz,rx,rz,c,p,st) in ((0,-1,30,30,"#0B1636",.4,1.0),(-.9,3.2,4.6,4.6,"#FF9C56",1.5,1.15),(1.5,1.3,4.0,4.6,"#D8476F",1.5,.75),(2.7,5.8,4.6,4.0,"#4468D8",1.3,.75),(-2.5,-3.8,5.0,4.4,"#23489E",1.3,.75)):
        mp=N("ShaderNodeMapping");mp.inputs["Location"].default_value=(-cx/rx,-cz/rz,0);mp.inputs["Scale"].default_value=(1/rx,1/rz,1);L(tc.outputs["Object"],mp.inputs[0]);g=N("ShaderNodeTexGradient");g.gradient_type="SPHERICAL";L(mp.outputs[0],g.inputs[0]);pw=N("ShaderNodeMath");pw.operation="POWER";pw.inputs[1].default_value=p;L(g.outputs["Fac"],pw.inputs[0]);k=N("ShaderNodeMath");k.operation="MULTIPLY";k.inputs[1].default_value=st;L(pw.outputs[0],k.inputs[0])
        mx=N("ShaderNodeMix");mx.data_type="RGBA";mx.blend_type="ADD";mx.inputs[7].default_value=hexc(c);mx.clamp_factor=False;L(k.outputs[0],mx.inputs[0])
        if col:L(col,mx.inputs[6])
        else:mx.inputs[6].default_value=(0,0,0,1)
        col=mx.outputs[2]
    L(col,e.inputs[0]);e.inputs[1].default_value=1.25;bpy.ops.mesh.primitive_plane_add(size=60,location=(0,2.6,0),rotation=(math.pi/2,0,0));bpy.context.object.data.materials.append(m)
    w=.62;x=np.linspace(-6.2,6.2,2401);q=((x/w)%1)*2-1;prof=.30*np.sqrt(np.clip(1-(q*.96)**2,0,1));z=np.array([-12,-4,4,12.0]);X,Z=np.meshgrid(x,z)
    g=mat("Ribbed","#F2F6FF",.045,trans=1,ior=1.46);o=grid("Front",X,-np.repeat(prof[None,:],4,0),Z,g);bk=grid("Rear",X[:,::-1],np.full_like(X,.16),Z,g)
    camera((0,-22,0),(0,0,0),lens=60);finish(OUT,.06,1.1,.6)

# ---------------- business and productivity ----------------
def prof(start,*segs):
    """An outline for turning on a lathe: (radius, height, bulge). A bulge above 0 rounds outward."""
    p=[start]
    for g in segs:
        r,z=g[:2];b=g[2] if len(g)>2 else 0;r0,z0=p[-1]
        if not b:p.append((r,z));continue
        dr,dz=r-r0,z-z0
        for k in range(1,13):t=k/12;h=4*b*t*(1-t)*.5;p.append((r0+dr*t+dz*h,z0+dz*t-dr*h))
    return p
def lathe(name,pts,material,seg=160,angle=32,loc=(0,0,0)):
    P=np.array(pts,float);P[:,0]=np.maximum(P[:,0],1e-4);a=np.linspace(0,TAU,seg+1);R=P[:,0][:,None];o=grid(name,R*np.cos(a)[None,:],R*np.sin(a)[None,:],np.repeat(P[:,1][:,None],seg+1,1),material)
    bm=__import__("bmesh").new();bm.from_mesh(o.data);__import__("bmesh").ops.remove_doubles(bm,verts=bm.verts,dist=2e-4);bm.to_mesh(o.data);bm.free();o.data.shade_smooth();o.data.set_sharp_from_angle(angle=math.radians(angle));o.location=loc;return o
def slab(name,w,h,t,material,loc=(0,0,0),rz=0,r=.1,bevel=.03):
    """A flat board lying on the table, with rounded corners."""
    k=min(r,w*.49,h*.49);o=flat(name,[fillet([(-w/2,-h/2),(w/2,-h/2),(w/2,h/2),(-w/2,h/2)],k,10)],t,min(bevel,t*.45),material,4);o.location=(loc[0],loc[1],loc[2]+t/2);o.rotation_euler=(0,0,rz);return o
def wood(name,dark,light_,scale=1.0,rough=.42,coat=.15,rot=0):
    m=mat(name,dark,rough,coat=coat);nt,N,L,b=nodes(m);t=N("ShaderNodeTexCoord");mp=N("ShaderNodeMapping");mp.inputs["Scale"].default_value=(1.5*scale,.085*scale,1);mp.inputs["Rotation"].default_value=(0,0,rot);L(t.outputs["Object"],mp.inputs[0])
    n=N("ShaderNodeTexNoise");n.inputs["Scale"].default_value=1.0;n.inputs["Detail"].default_value=7;n.inputs["Roughness"].default_value=.58;n.inputs["Distortion"].default_value=.7;L(mp.outputs[0],n.inputs["Vector"])
    mp2=N("ShaderNodeMapping");mp2.inputs["Scale"].default_value=(26*scale,.55*scale,1);mp2.inputs["Rotation"].default_value=(0,0,rot);L(t.outputs["Object"],mp2.inputs[0]);f=N("ShaderNodeTexNoise");f.inputs["Scale"].default_value=1;f.inputs["Detail"].default_value=4;L(mp2.outputs[0],f.inputs["Vector"])
    ad=N("ShaderNodeMath");ad.operation="MULTIPLY_ADD";ad.inputs[1].default_value=.32;L(f.outputs["Fac"],ad.inputs[0]);L(n.outputs["Fac"],ad.inputs[2]);r=ramp(nt,[(0,dark),(.50,dark),(.66,mix(dark,light_,.55)),(.86,light_),(1,mix(dark,light_,.7))],"LINEAR");L(ad.outputs[0],r.inputs[0]);L(r.outputs[0],b.inputs["Base Color"])
    bu=N("ShaderNodeBump");bu.inputs["Strength"].default_value=.10;bu.inputs["Distance"].default_value=.01;L(f.outputs["Fac"],bu.inputs["Height"]);L(bu.outputs[0],b.inputs["Normal"]);return m
def orient(objs,origin,z,up):
    from mathutils import Matrix
    bpy.context.view_layer.update()
    z=Vector(z).normalized();x=Vector(up).cross(z).normalized();y=z.cross(x);M=Matrix((x,y,z)).transposed().to_4x4();M.translation=Vector(origin)
    for o in objs:o.matrix_world=M@o.matrix_world
BRASS=lambda n="Brass",r=.22:mat(n,"#D9A765",r,metal=1)

def pen_parts(length=11.5):
    lac=mat("Lacquer","#0A0D16",.12,coat=1);g=mat("Gold","#E2AE68",.17,metal=1);dk=mat("Slit","#050505",.6);ps=[]
    z=np.linspace(0,2.0,90);v=np.linspace(-1,1,41);V,Z=np.meshgrid(v,z);zs=np.linspace(-.3,2.3,521);ws=np.interp(zs,[-.3,0,.25,.5,.75,.95,1.10,1.22,1.42,1.62,2.3],[.020,.022,.095,.20,.325,.42,.455,.435,.345,.285,.265]);kr=np.hanning(61);ws=np.convolve(np.pad(ws,30,"edge"),kr/kr.sum(),"valid");w=np.interp(Z,zs,ws);R=.62;a=V*w/R;nib=grid("Nib",R*np.sin(a),R*np.cos(a)-R+.36-.10*(1-Z/2.0)**2,Z,g);q=nib.modifiers.new("s","SOLIDIFY");q.thickness=.03;q.offset=0;ps.append(nib)
    s=slab("SlitLine",.014,1.15,.012,dk,r=.004,bevel=.002);s.data.transform(__import__("mathutils").Matrix.Rotation(-math.pi/2,4,"X"));s.location=(0,0,0)
    # The slit follows the top of the nib.
    zz=np.linspace(.06,1.22,40);sv=np.array([-.013,.013]);SV,SZ=np.meshgrid(sv,zz);bpy.data.objects.remove(s);ps.append(grid("Slit",SV,.36-.10*(1-SZ/2.0)**2+.019+0*SV,SZ,dk))
    bpy.ops.mesh.primitive_cylinder_add(vertices=40,radius=.062,depth=.02,location=(0,.36-.10*(1-1.27/2)**2+.008,1.27),rotation=(math.pi/2,0,0));h=bpy.context.object;h.data.materials.append(dk);ps.append(h)
    ps.append(lathe("Feed",prof((0,.35),(.10,.6),(.24,1.5),(.27,2.2),(0,2.2)),lac,48));ps[-1].location=(0,.06,0)
    ps.append(lathe("Grip",prof((0,1.70),(.40,1.70),(.455,1.78,.4),(.48,3.7,-.07),(0,3.7)),lac))
    ps.append(lathe("Ring1",prof((0,3.68),(.49,3.68),(.51,3.76,.6),(.49,3.84),(0,3.84)),g));ps.append(lathe("Barrel",prof((0,3.84),(.52,3.84),(.57,3.92,.4),(.60,6.2,.04),(.52,length-.6,.05),(.42,length-.12,.12),(0,length,.25)),lac));ps.append(lathe("Ring2",prof((0,length-1.6),(.553,length-1.6),(.575,length-1.55,.6),(.550,length-1.50),(0,length-1.5)),g));return ps

def signature():
    """A fountain pen has just drawn one long line."""
    start(51,exposure=.30)
    world([(0,"#8C9CC4"),(1,"#5E73A8")],.30)
    pm=grain(mat("Sheet","#D9CDBD",.92),180,.22,.004,4);bpy.ops.mesh.primitive_plane_add(size=80);bpy.context.object.data.materials.append(pm)
    t=np.linspace(0,1,1400);tip=np.array([.35,.15]);n=6.0;ph=t*n*TAU;amp=1.15*(1-t)**.45*(.60+.40*np.sin(t*7+.6)**2)+.02
    x=-5.4+(tip[0]+5.4)*t+amp*.75*np.sin(ph)*np.clip(t*9,0,1);y=2.4-(2.4-tip[1])*t+amp*1.05*(1-np.cos(ph))*np.clip(t*9,0,1);x=x-(x[-1]-tip[0])*t**6;y=y-(y[-1]-tip[1])*t**6
    dx,dy=np.gradient(x),np.gradient(y);k=np.hypot(dx,dy);wd=.026+.040*np.clip(-dy/k,0,1);nx,ny=-dy/k,dx/k;S=np.array([-1.0,1.0]);X=x[:,None]+nx[:,None]*wd[:,None]*S;Y=y[:,None]+ny[:,None]*wd[:,None]*S;grid("Ink",X,Y,np.full_like(X,.004),mat("InkM","#0B1636",.35))
    ps=pen_parts()
    for o in ps:o.location.y-=.262
    orient(ps,(tip[0],tip[1],.012),(.50,.70,.42),(-.2,-.5,1))
    light("AREA",(-9,7,8),(0,2,0),1500,2.6,"#FFD9B0");light("AREA",(9,10,7),(0,3,0),520,5,"#9DB6FF");light("AREA",(-3,16,9),(0,4,0),420,3,"#FFF0DE");light("AREA",(-2,-3,14),(0,1,0),260,3,"#FFF4E6")
    camera((-.6,-11.5,15.5),(.15,1.35,.3),lens=58,fstop=2.2,focus=19.9);finish(OUT,.05,1.3,.5)

def on_time():
    """A blue watch dial, brushed like sun rays."""
    start(53,exposure=.25)
    world([(0,"#0E1630"),(.6,"#1A2850"),(1,"#5C78B8")],.7)
    cx,cy,R=1.35,2.7,6.0;blue=mat("Rays","#0E2F78",.30,metal=1);nt,N,L,b=nodes(blue);b.inputs["Anisotropic"].default_value=.88;tg=N("ShaderNodeTangent");tg.direction_type="RADIAL";tg.axis="Z";L(tg.outputs[0],b.inputs["Tangent"])
    t=N("ShaderNodeTexCoord");s=N("ShaderNodeSeparateXYZ");L(t.outputs["Object"],s.inputs[0]);at=N("ShaderNodeMath");at.operation="ARCTAN2";L(s.outputs[1],at.inputs[0]);L(s.outputs[0],at.inputs[1]);cb=N("ShaderNodeCombineXYZ");L(at.outputs[0],cb.inputs[0]);n=N("ShaderNodeTexNoise");n.inputs["Scale"].default_value=95;n.inputs["Detail"].default_value=3;L(cb.outputs[0],n.inputs["Vector"]);mr=N("ShaderNodeMapRange");mr.inputs[3].default_value=.24;mr.inputs[4].default_value=.40;L(n.outputs["Fac"],mr.inputs[0]);L(mr.outputs[0],b.inputs["Roughness"])
    g=mat("Applied","#F0B874",.24,metal=1);w=mat("Print","#DDE4F2",.6);dk=mat("Deep","#0A1C4A",.35,metal=.8)
    lathe("Plate",prof((0,0),(R,0),(R,-.2)),blue,256,loc=(cx,cy,0))
    lathe("Rehaut",prof((R-.02,-.02),(R+.02,.02),(R+.50,.62,-.10),(R+.55,.66,.4),(R+.95,.72,.2),(R+1.05,.60,.4),(R+1.1,-.4)),mat("Case","#E8AE6C",.20,metal=1),256,loc=(cx,cy,0))
    for i in range(60):
        a=math.pi/2-i*TAU/60;big=i%5==0;ln=.30 if big else .16;r=R-.30;o=slab("Tick",ln,.040 if big else .018,.006,w,(cx+math.cos(a)*(r-ln/2+.12),cy+math.sin(a)*(r-ln/2+.12),.002),a,.004,.001)
    for i in range(12):
        if i==6:continue
        a=math.pi/2-i*TAU/12;n_=2 if i==0 else 1;ln=1.05 if i%3==0 else .82
        for k in range(n_):
            off=(k-(n_-1)/2)*.26;r=R-.95-ln/2;slab("Index",ln,.17,.17,g,(cx+math.cos(a)*r-math.sin(a)*off,cy+math.sin(a)*r+math.cos(a)*off,.01),a,.02,.055)
    # Small seconds at six.
    sx,sy,sr=cx,cy-3.15,1.42;lathe("Sub",prof((0,.012),(sr-.10,.012),(sr-.06,.03,.5),(sr,.03),(sr+.03,.004,.5)),blue,200,loc=(sx,sy,0));lathe("SubRing",prof((sr-.02,.02),(sr+.01,.05,.6),(sr+.05,.02,.6)),g,200,loc=(sx,sy,0))
    for i in range(60):a=i*TAU/60;ln=.17 if i%15==0 else .10 if i%5==0 else .06;slab("St",ln,.016,.004,w,(sx+math.cos(a)*(sr-.16-ln/2),sy+math.sin(a)*(sr-.16-ln/2),.03),a,.003,.001)
    def hand(ox,oy,a,length,width,z,tail=.0,th=.07):
        """A faceted hand: a ridge along its middle catches the light on one side."""
        vs=[(-tail,0,z+th*.5),(length*.10,width/2,z),(length*.10,-width/2,z),(length,0,z),(length*.10,0,z+th)];me=bpy.data.meshes.new("Hand");me.from_pydata(vs,[],[(0,4,1),(0,2,4),(1,4,3),(2,3,4)]);o=bpy.data.objects.new("Hand",me);bpy.context.collection.objects.link(o);me.materials.append(g);o.location=(ox,oy,0);o.rotation_euler=(0,0,a)
    hand(cx,cy,math.pi/2-math.radians(304.5),3.15,.46,.30,.5,.10);hand(cx,cy,math.pi/2-math.radians(54),4.75,.38,.44,.5,.10);hand(sx,sy,math.radians(215),1.12,.07,.10,.32,.03)
    lathe("Hub",prof((0,.62),(.14,.60,.2),(.20,.54,.4),(.20,.2),(0,.2)),g,96,loc=(cx,cy,0));lathe("Hub2",prof((0,.17),(.07,.15,.3),(.07,.03)),g,64,loc=(sx,sy,0))
    light("AREA",(-7,9,13),(cx,cy,0),1500,3.0,"#FFE2C2");light("AREA",(9,-6,14),(cx,cy,0),900,3.4,"#8FB2FF");light("AREA",(-10,-7,9),(0,-2,0),380,3,"#DCE6FF");light("AREA",(5,15,17),(cx,cy,0),1500,9,"#FFD9AE")
    camera((-.5,-6.5,27),(.1,.05,0),lens=70,fstop=2.0,focus=28.2);finish(OUT,.08,1.3,.5)

def morning_desk():
    """A quiet desk in the morning: notebook, pen and coffee."""
    start(55,look="AgX - Medium High Contrast",exposure=.45)
    world([(0,"#AFC0E4"),(1,"#7E96C8")],.26)
    bpy.ops.mesh.primitive_plane_add(size=60);bpy.context.object.data.materials.append(wood("Walnut","#22150F","#64442F",.55,.40,.2))
    pad=grain(mat("Leather","#16233F",.55,coat=.05),34,.30,.012,6);slab("Pad",7.6,9.4,.07,pad,(.55,-4.6,0),0,.35,.03)
    cv=grain(mat("Cover","#17305A",.80,sheen=.2),60,.35,.008,3);pg=mat("Block","#E9E0D0",.9);nx,ny,nr=-.95,2.75,math.radians(9)
    slab("Pages",2.98,4.22,.26,pg,(nx+.02,ny,.05),nr,.10,.01);slab("Cover",3.10,4.40,.06,cv,(nx,ny,.31),nr,.16,.025);slab("Back",3.10,4.40,.05,cv,(nx,ny,0),nr,.16,.02)
    bx=1.18;slab("Band",.13,4.42,.012,mat("BandM","#C99458",.7),(nx+bx*math.cos(nr),ny+bx*math.sin(nr),.37),nr,.01,.004)
    ps=pen_parts(8.6)
    for o in ps:
        if o.name.startswith(("Nib","Slit","Feed","Cyl")):o.hide_render=True
    lac=bpy.data.materials["Lacquer"];g=bpy.data.materials["Gold"];cap=[lathe("Cap",prof((0,-.9),(.30,-.86,.2),(.50,-.4,.15),(.60,3.7,.03),(.60,3.9),(0,3.9)),lac),lathe("CapRing",prof((0,3.35),(.60,3.35),(.625,3.5,.4),(.60,3.65),(0,3.65)),g)];c=slab("Clip",.25,2.9,.09,g,(0,0,0),0,.12,.04);c.data.transform(__import__("mathutils").Matrix.Rotation(math.pi/2,4,"X"));c.location=(0,.74,.95)
    al=[o for o in ps if not o.hide_render]+cap+[c]
    from mathutils import Matrix
    bpy.context.view_layer.update()
    for o in al:o.matrix_world=Matrix.Scale(.40,4)@Matrix.Translation((0,0,.9))@o.matrix_world
    orient(al,(1.08,-.42,.24),(.24,1,0),(-.22,0,1))
    ce=mat("Ceramic","#EFEAE2",.22,coat=.6);qx,qy=1.72,5.25
    lathe("Saucer",prof((0,.06),(.62,.06),(1.45,.24,-.12),(1.50,.29,.5),(1.44,.31,.4),(.66,.13,.12),(0,.12)),ce,loc=(qx,qy,0));lathe("Cup",prof((0,.13),(.50,.13),(.56,.20,.4),(.93,1.02,.16),(.95,1.10,.6),(.90,1.09,.5),(.84,.86,-.05),(0,.84)),ce,loc=(qx,qy,0))
    cf=mat("Coffee","#1C0D07",.08,coat=.5);nt,N,L,b=nodes(cf);lw_=N("ShaderNodeTexCoord");gr=N("ShaderNodeTexGradient");gr.gradient_type="SPHERICAL";L(lw_.outputs["Object"],gr.inputs[0]);r=ramp(nt,[(0,"#B0703A"),(.13,"#7A4420"),(.24,"#23110A"),(1,"#180B06")]);L(gr.outputs["Fac"],r.inputs[0]);L(r.outputs[0],b.inputs["Base Color"]);lathe("CoffeeTop",prof((0,.0),(.86,.0)),cf,loc=(qx,qy,.90))
    bpy.ops.mesh.primitive_torus_add(major_radius=.30,minor_radius=.075,major_segments=64,minor_segments=20,location=(qx+.98,qy-.62,.66),rotation=(math.pi/2,0,math.radians(-34)));h=bpy.context.object;h.data.shade_smooth();h.data.materials.append(ce)
    # Window light: the sun falls through six panes.
    fr=mat("Gobo","#000000");D=Vector((-15,11,17));u=Vector((11,15,0)).normalized();vv=D.normalized().cross(u);c0=Vector((.2,2.6,0))+D
    def bar(a,b_,w_):
        p=c0+u*a[0]+vv*a[1];q=c0+u*b_[0]+vv*b_[1];bpy.ops.mesh.primitive_cube_add(size=1,location=(p+q)/2);o=bpy.context.object;o.scale=(w_,.05,(p-q).length);o.rotation_euler=(p-q).to_track_quat("Z","Y").to_euler();o.data.materials.append(fr);o.visible_camera=False
    for k in (-1.45,1.45):bar((k,-20),(k,20),.34)
    for k in (-2.6,2.6):bar((-20,k),(20,k),.34)
    for a,b_ in (((-14,-20),(-14,20)),((14,-20),(14,20))):bar(a,b_,20)
    bar((-30,-15.5),(30,-15.5),20)
    light("SUN",tuple(D),power=5.2,color="#FFD2A2",angle=.012);light("AREA",(8,-6,14),(0,0,0),260,8,"#9DB4F0")
    camera((0,-4.2,30),(0,-.05,0),lens=76);finish(OUT,.04,1.4,.5)

def high_rise():
    """Looking up between towers at the blue hour, some windows still lit."""
    start(57,exposure=.35)
    sky([(0,"#F3B48C"),(.10,"#D98FA0"),(.28,"#6C78BE"),(.55,"#294A9A"),(1,"#10265E")],.75)
    fin=mat("Fin","#3B4A70",.35,metal=.8);edge=mat("Edge","#8893B4",.35,metal=.8)
    def glassmat(seed,fw,fh,lit):
        m=mat(f"Curtain{seed}","#0C1A3C",.06,metal=.55);nt,N,L,b=nodes(m);b.inputs["Specular IOR Level"].default_value=1;t=N("ShaderNodeTexCoord");s=N("ShaderNodeSeparateXYZ");L(t.outputs["Object"],s.inputs[0])
        def cell(o,k):
            a=N("ShaderNodeMath");a.operation="DIVIDE";a.inputs[1].default_value=k;L(o,a.inputs[0]);f=N("ShaderNodeMath");f.operation="FLOOR";L(a.outputs[0],f.inputs[0]);return f.outputs[0]
        c=N("ShaderNodeCombineXYZ");ad=N("ShaderNodeMath");ad.operation="MULTIPLY_ADD";ad.inputs[1].default_value=37.0;L(cell(s.outputs[0],fw),ad.inputs[0]);L(cell(s.outputs[1],fw),ad.inputs[2]);L(ad.outputs[0],c.inputs[0]);L(cell(s.outputs[2],fh),c.inputs[1]);c.inputs[2].default_value=seed
        w=N("ShaderNodeTexWhiteNoise");L(c.outputs[0],w.inputs["Vector"]);c2=N("ShaderNodeCombineXYZ");L(cell(s.outputs[2],fh),c2.inputs[0]);c2.inputs[1].default_value=seed*3.1;w2=N("ShaderNodeTexWhiteNoise");L(c2.outputs[0],w2.inputs["Vector"])
        mm=N("ShaderNodeMath");mm.operation="MULTIPLY_ADD";mm.inputs[1].default_value=.55;L(w2.outputs["Value"],mm.inputs[0]);L(w.outputs["Value"],mm.inputs[2]);mr=N("ShaderNodeMapRange");mr.inputs[1].default_value=1.55-lit;mr.inputs[2].default_value=1.60-lit*.45;L(mm.outputs[0],mr.inputs[0]);st=N("ShaderNodeMath");st.operation="MULTIPLY";st.inputs[1].default_value=1.0;L(mr.outputs[0],st.inputs[0]);L(st.outputs[0],b.inputs["Emission Strength"]);b.inputs["Emission Color"].default_value=hexc("#FFC283");return m
    def tower(x,y,w,h,seed,rz,fw=1.5,fh=3.5,lit=.30):
        e=bpy.data.objects.new("Tower",None);bpy.context.collection.objects.link(e)
        def box(sx,sy,sz,loc,m):
            bpy.ops.mesh.primitive_cube_add(size=1,location=loc);o=bpy.context.object;o.data.transform(__import__("mathutils").Matrix.Diagonal((sx,sy,sz,1)));o.data.materials.append(m);o.parent=e
        box(w,w,h,(0,0,h/2),glassmat(seed,fw,fh,lit))
        for k in range(int(h/fh)+1):box(w+.22,w+.22,.42,(0,0,k*fh),fin)
        for k in range(int(w/fw)+1):
            p=-w/2+k*fw
            for q in (-1,1):box(.12,.34,h,(p,q*(w/2+.12),h/2),edge);box(.34,.12,h,(q*(w/2+.12),p,h/2),edge)
        e.location=(x,y,0);e.rotation_euler=(0,0,rz)
    tower(-17,8,18,118,3,math.radians(12));tower(19,20,18,150,7,math.radians(-22));tower(-3,64,21,190,11,math.radians(38),lit=.34)
    light("SUN",(-50,-30,16),power=1.6,color="#FFB184",angle=.05);light("SUN",(20,-30,60),power=.5,color="#8FAEFF",angle=.6)
    camera((1.5,-30,1.7),(1.0,24,64),lens=25);finish(OUT,.16,1.1,.6)

def growth():
    """Columns rise step by step, the last one in gold."""
    start(59,exposure=.30)
    world([(0,"#101A38"),(1,"#1B2A54")],.6)
    fl=grain(mat("FloorS","#141E3C",.16,coat=.6),2,.03,.03,6);bpy.ops.mesh.primitive_plane_add(size=300);bpy.context.object.data.materials.append(fl)
    bpy.ops.mesh.primitive_plane_add(size=120,location=(0,36,0),rotation=(math.pi/2,0,0));bpy.context.object.data.materials.append(mat("WallS","#1C2B58",.9));glowdisc((3.2,35,10),19,"#F2A878",.50,2.0);glowdisc((-7,34.8,4),20,"#3F66D8",.30,2.0)
    n=7;st=[(0,"#3A549A"),(.5,"#6A80B8"),(.83,"#A79AA6"),(1,"#E2AE68")]
    for i in range(n):
        t=i/(n-1);h=1.3+7.6*t**1.55;r=.47;x=-2.75+i*.98;y=9.2+i*1.25;m=mat(f"Col{i}",scale_color(st,t),.20 if i==n-1 else .30,metal=1);nt,N,L,b=nodes(m);b.inputs["Anisotropic"].default_value=.55
        a=np.linspace(0,TAU,481);fl_=1-.035*np.abs(np.sin(a*12))**.6;zz=np.array([0,.02,.05,h-.07,h-.03,h-.008,h,h]);rr=np.array([1,1,1,1,.985,.95,.90,0.0001]);o=grid(f"C{i}",(r*rr)[:,None]*np.cos(a)*fl_,(r*rr)[:,None]*np.sin(a)*fl_,np.repeat(zz[:,None],481,1),m);o.location=(x,y,.10);o.data.set_sharp_from_angle(angle=math.radians(40))
        lathe(f"Base{i}",prof((0,.10),(.60,.10),(.62,.06,.4),(.62,0)),m,loc=(x,y,0))
    light("AREA",(-9,1,11),(0,13,3),1900,3.2,"#FFDDB8");light("AREA",(10,6,8),(1,14,4),900,4,"#87A6FF");light("AREA",(4,30,13),(1,13,4),1500,5,"#FFB889").visible_glossy=False;light("AREA",(-3,-9,9),(-1,11,2),900,5,"#BFD0FF").visible_glossy=True
    camera((0,-10.5,4.4),(.15,13,3.55),lens=43,fstop=2.0,focus=24);finish(OUT,.12,1.2,.6)

def strategy():
    """A chess king, close, with the others behind it."""
    start(61,exposure=.30)
    world([(0,"#0C1226"),(1,"#182444")],.6)
    base=lambda s:[(1.9*s,0),(1.98*s,.34*s,.5),(1.72*s,.56*s,.2),(1.72*s,.68*s),(1.60*s,.80*s,.4),(1.22*s,1.22*s,-.25),(1.26*s,1.42*s,.6),(1.02*s,1.5*s)]
    kp=prof((0,0),*base(1),(.60,3.1,-.20),(.52,5.0,-.04),(.98,5.24,-.2),(1.02,5.42,.6),(.70,5.52),(.80,5.72,.6),(.58,5.86),(.98,7.35,-.10),(1.02,7.50,.6),(.62,7.86,.18),(.20,8.02,.12),(0,8.05))
    pp=prof((0,0),*base(.78),(.46,2.2,-.20),(.42,2.9,-.04),(.84,3.06,-.2),(.86,3.18,.6),(.46,3.28),(.40,3.36),*[(.80*math.sin(a),4.02-.80*math.cos(a)) for a in np.linspace(.52,math.pi,26)])
    bp=prof((0,0),*base(.88),(.50,2.8,-.20),(.44,4.1,-.04),(.86,4.3,-.2),(.88,4.44,.6),(.50,4.56),(.60,4.72,.6),(.44,4.84),(.72,5.45,.28),(.30,6.35,.22),(.16,6.42),(.20,6.62,.6),(0,6.76,.3))
    qp=prof((0,0),*base(.96),(.56,3.0,-.20),(.48,4.8,-.04),(.94,5.02,-.2),(.98,5.18,.6),(.66,5.28),(.54,5.44),(1.00,6.75,-.14),(.90,6.86,.4),(.52,6.98,.1),(.22,7.08),(.26,7.32,.6),(0,7.44,.3))
    gold=mat("KingM","#DDA662",.20,metal=1);blk=mat("BlackM","#0B1020",.16,coat=1);sil=mat("SilverM","#A9B3CC",.22,metal=1)
    lathe("King",kp,gold,220,40,(0,0,0))
    a_,b_=.13,.40;o=flat("Cross",[fillet([(-a_,-.52),(a_,-.52),(a_,-.03),(b_,-.03),(b_,.23),(a_,.23),(a_,.52),(-a_,.52),(-a_,.23),(-b_,.23),(-b_,-.03),(-a_,-.03)],[.05,.05,.03,.05,.05,.03,.05,.05,.03,.05,.05,.03],6)],.24,.045,gold,4);o.rotation_euler=(math.pi/2,0,0);o.location=(0,0,8.52)
    q=3.6
    for x,y,p,m in ((1,2,qp,blk),(-1,2,bp,blk),(-1,1,pp,blk),(2,3,bp,blk),(1,1,pp,blk),(0,3,pp,blk),(-2,3,pp,sil),(3,4,pp,sil),(0,5,qp,sil),(-2,5,bp,sil),(2,6,pp,sil),(-1,-1,pp,sil)):
        if (x,y)==(-1,-1) or (x,y)==(1,1):continue
        lathe("Piece",p,m,140,40,(x*q,y*q,0))
    m=mat("Board","#141C34",.12,coat=.8);nt,N,L,b=nodes(m);t=N("ShaderNodeTexCoord");mp=N("ShaderNodeMapping");mp.inputs["Location"].default_value=(q/2,q/2,.01);L(t.outputs["Object"],mp.inputs[0]);c=N("ShaderNodeTexChecker");c.inputs["Scale"].default_value=1/q;c.inputs[1].default_value=hexc("#0D1430");c.inputs[2].default_value=hexc("#5B4636");L(mp.outputs[0],c.inputs[0]);L(c.outputs[0],b.inputs["Base Color"]);bpy.ops.mesh.primitive_plane_add(size=240);bpy.context.object.data.materials.append(m)
    glowdisc((6,60,16),34,"#F2A070",.42,2.0);glowdisc((-16,58,12),34,"#3F66D8",.34,2.0)
    light("AREA",(-10,-6,14),(0,0,5),2100,3.0,"#FFE0BE");light("AREA",(10,3,9),(0,0,5),1300,4,"#86A6FF");light("AREA",(2,14,15),(0,2,5),900,4,"#FFC79C").visible_glossy=False;light("AREA",(-4,-16,10),(0,0,4),700,4,"#FFE6CC")
    camera((-1.0,-25,6.6),(-.05,0,3.15),lens=49,fstop=.75,focus=24.6);finish(OUT,.12,1.2,.6)

def gallery():
    """One large picture on a quiet gallery wall. The picture is the launcher's own Pages: make that one first, as pages.png beside this one."""
    start(63,exposure=.25,bounces=8)
    world([(0,"#C9D0E0"),(1,"#AEB9D2")],.10)
    wl=grain(mat("GalleryWall","#8E929F",.93),30,.10,.010,6);bpy.ops.mesh.primitive_plane_add(size=90,location=(0,20,20),rotation=(math.pi/2,0,0));bpy.context.object.data.materials.append(wl)
    bpy.ops.mesh.primitive_plane_add(size=120,location=(0,0,0));bpy.context.object.data.materials.append(wood("Oak","#4A3524","#94714C",.35,.34,.3))
    slab("Skirting",90,.5,.12,mat("Skirt","#8A8E9B",.8),(0,0,0),0,.02,.02).matrix_world=__import__("mathutils").Matrix.Translation((0,19.94,.25))@__import__("mathutils").Matrix.Rotation(math.pi/2,4,"X")
    pw,ph,pz=5.6,8.4,8.6;im=bpy.data.images.load(os.path.join(os.path.dirname(os.path.abspath(OUT)),"pages.png"));m=mat("Canvas","#FFFFFF",.55);nt,N,L,b=nodes(m);tx=N("ShaderNodeTexImage");tx.image=im;tc=N("ShaderNodeTexCoord");mp=N("ShaderNodeMapping");mp.inputs["Scale"].default_value=(1,.675,1);mp.inputs["Location"].default_value=(0,.20,0);L(tc.outputs["UV"],mp.inputs[0]);L(mp.outputs[0],tx.inputs["Vector"]);L(tx.outputs[0],b.inputs["Base Color"]);b.inputs["Emission Strength"].default_value=.10;L(tx.outputs[0],b.inputs["Emission Color"])
    bpy.ops.mesh.primitive_plane_add(size=1,location=(0,19.70,pz),rotation=(math.pi/2,0,0));o=bpy.context.object;o.scale=(pw,ph,1);o.data.materials.append(m)
    R=lambda w,h:[(-w/2,-h/2),(w/2,-h/2),(w/2,h/2),(-w/2,h/2)];f=flat("Frame",[R(pw+.34,ph+.34),R(pw+.04,ph+.04)[::-1]],.42,.02,mat("FrameM","#B98A52",.35,metal=.9),2);f.rotation_euler=(math.pi/2,0,0);f.location=(0,19.76,pz)
    st=wood("BenchW","#2A1B12","#5E3F28",.9,.38,.3,math.pi/2);slab("Bench",6.4,1.7,.26,st,(0,14.2,1.35),0,.12,.05)
    for x in (-2.5,2.5):slab("Leg",.16,1.4,1.35,BRASS("Leg",.3),(x,14.2,0),0,.03,.02)
    l=bpy.data.lights.new("Spot","SPOT");l.energy=9000;l.color=hexc("#FFE0BC")[:3];l.spot_size=math.radians(44);l.spot_blend=.85;l.shadow_soft_size=.35;s=bpy.data.objects.new("Spot",l);bpy.context.collection.objects.link(s);s.location=(0,8,20);s.rotation_euler=(Vector((0,20,7.6))-Vector((0,8,20))).to_track_quat("-Z","Y").to_euler()
    light("AREA",(-14,4,14),(0,16,2),1500,8,"#A9BEF5");light("AREA",(8,0,16),(0,14,0),260,6,"#FFE6CC")
    camera((0,-10,5.4),(0,20,6.3),lens=46);finish(OUT,.06,1.3,.5)


globals()[NAME]()
