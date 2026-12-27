"""Beaches and earth: the nature wallpapers. blender -b --factory-startup -P nature.py -- NAME OUT.png WIDTH SAMPLES
Photographic scenes made in code: real materials, one clear light, few colors. The lower half stays calm for icons."""
import sys,os;sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from base import *
from mathutils import Matrix
def smooth(a,b,x):t=np.clip((x-a)/(b-a),0,1);return t*t*(3-2*t)
def rgb(h):return np.array(hexc(h)[:3])
def fade(stops,t):
    """Colors along t for whole arrays. stops: (place, color)."""
    p=np.array([s[0] for s in stops]);c=np.array([rgb(s[1]) for s in stops]);return np.stack([np.interp(t,p,c[:,i]) for i in range(3)],-1)
def over(a,b,m):return a+(b-a)*m[...,None]
def fbm(x,y,seed=0,n=5,gain=.5,lac=2.03):
    v=0;a=1;s=0
    for k in range(n):v=v+a*pn(x*lac**k+k*7.3,y*lac**k+k*3.1,seed+k);s+=a;a*=gain
    return v/s
def cells(x,y,seed=0):
    """Distances to the nearest and second nearest of scattered points."""
    r=np.random.RandomState(seed);T=64;px=r.rand(T,T);py=r.rand(T,T);xi=np.floor(x).astype(int);yi=np.floor(y).astype(int);a=np.full(x.shape,9.0);b=np.full(x.shape,9.0)
    for i in (-1,0,1):
        for j in (-1,0,1):
            cx=xi+i;cy=yi+j;d=np.hypot(cx+px[cx%T,cy%T]-x,cy+py[cx%T,cy%T]-y);b=np.where(d<a,a,np.minimum(b,d));a=np.minimum(a,d)
    return a,b
def painted(name,rough=.8,coat=0,spec=.5,sss=0,metal=0):
    """A material that takes its color and its gloss from the surface itself."""
    m=mat(name,"#FFFFFF",rough,coat=coat,sss=sss,metal=metal);nt,N,L,b=nodes(m);c=N("ShaderNodeVertexColor");c.layer_name="Col";L(c.outputs[0],b.inputs["Base Color"]);r=N("ShaderNodeAttribute");r.attribute_name="Gloss";L(r.outputs["Fac"],b.inputs["Roughness"]);b.inputs["Specular IOR Level"].default_value=spec;return m
def paint(o,col,gloss):
    me=o.data;n=len(me.vertices);c=np.ones((n,4),np.float32);c[:,:3]=np.clip(col.reshape(-1,3),0,1);a=me.color_attributes.new("Col","FLOAT_COLOR","POINT");a.data.foreach_set("color",c.ravel())
    g=me.attributes.new("Gloss","FLOAT","POINT");g.data.foreach_set("value",np.broadcast_to(np.asarray(gloss,np.float32),col.shape[:-1]).ravel().astype(np.float32));return o
def ground(name,X,Y,Z,col,gloss,m=None):return paint(grid(name,X,Y,Z,m or painted(name+"M")),col,gloss)
def persp(x0,x1,y0,y1,nx,ny,p=2.2,spread=1.0):
    """A field that is finer near the camera and wider far away."""
    t=np.linspace(0,1,ny)**p;y=y0+(y1-y0)*t;w=1+spread*t;u=np.linspace(0,1,nx);X=(x0+(x1-x0)*u)[None,:]*w[:,None];return X,np.repeat(y[:,None],nx,1)
def sandgrain(m,strength=.25,scale=900):
    nt,N,L,b=nodes(m);t=N("ShaderNodeTexCoord");n=N("ShaderNodeTexNoise");n.inputs["Scale"].default_value=scale;n.inputs["Detail"].default_value=2;L(t.outputs["Object"],n.inputs["Vector"]);bu=N("ShaderNodeBump");bu.inputs["Strength"].default_value=strength;bu.inputs["Distance"].default_value=.01;L(n.outputs["Fac"],bu.inputs["Height"]);L(bu.outputs[0],b.inputs["Normal"]);return m
def sun(d,power=4,color="#FFE2BC",angle=.01):return light("SUN",d,power=power,color=color,angle=angle)
DRY="#D9BE94";WET="#8C6A48"

# ---------------- beaches ----------------
def lace(X,Y,d,seed):
    """Foam: thick at its front, a net of bubbles behind it."""
    a,b=cells(X*1.5+.5*fbm(X,Y,seed),Y*1.5+.5*fbm(X+9,Y,seed+3),seed);c,e=cells(X*4.2,Y*4.2,seed+1);net=np.clip(1-(b-a)/.17,0,1)*.8+np.clip(1-(e-c)/.16,0,1)*.55
    front=smooth(-.02,.05,d)*(1-smooth(.12,.42,d));tail=smooth(0,.1,d)*(1-smooth(.3,1.9,d));return np.clip(front+net*tail*1.15,0,1)
def shoreline():
    """Straight down on a beach: clear water, the last thin wave, warm sand."""
    start(71,look="AgX - Medium High Contrast",exposure=.62)
    world([(0,"#BFD8EE"),(1,"#8FB6E0")],.55)
    x=np.linspace(-6,6,1100);y=np.linspace(-12.5,12.5,2200);X,Y=np.meshgrid(x,y)
    s=X*.86-Y*.40-.2+.95*np.sin(Y*.36+.6)+.55*fbm(X*.20,Y*.20,4)+.16*fbm(X*1.1,Y*1.1,8,3)   # above 0: sand
    d=-s;deep=np.clip(d,0,None)
    col=fade([(0,"#B9D9C9"),(.35,"#8FD3C8"),(1.4,"#4FBFC2"),(3.2,"#1E97AE"),(6,"#0F6C93"),(9,"#0B4C78")],deep+.45*fbm(X*.33,Y*.33,12))
    a,b=cells(X*.95+.8*fbm(X*.7,Y*.7,2),Y*.95+.8*fbm(X*.7+5,Y*.7,6),5);c=np.clip(1-(b-a)/.13,0,1)**2*smooth(.5,2.2,d)*(1-smooth(4,8,d));col=over(col,np.broadcast_to(rgb("#D8FFF4"),col.shape),c*.34)
    sand=over(np.broadcast_to(rgb("#A98359"),col.shape),np.broadcast_to(rgb("#DFC49B"),col.shape),smooth(.75,1.75,s+.18*fbm(X*.8,Y*.8,3)));sand=sand*(1+.10*fbm(X*2.2,Y*2.2,21)[...,None]);w=smooth(-.05,.03,d);col=over(sand,col,w)
    f=lace(X,Y,d,31);f2=lace(X,Y,d-2.3-.5*fbm(X*.3+4,Y*.3,41),33)*.85*smooth(-.3,.5,fbm(X*.16,Y*.16+3,44)+.25);f3=lace(X,Y,d-5.2-.6*fbm(X*.25+4,Y*.25,46),36)*.7*smooth(-.1,.5,fbm(X*.13+9,Y*.13,47)+.1);F=np.clip(f+f2+f3,0,1);col=over(col,np.broadcast_to(rgb("#FFFFFF"),col.shape),F)
    Z=.10*F+np.where(d<0,.05*fbm(X*1.3,Y*1.3,50)+.02*fbm(X*6,Y*6,51,3)+.05*smooth(0,3,s),.05*fbm(X*1.2,Y*.9,52)+.02*fbm(X*5,Y*4,53,3))
    gl=np.where(d>0,.12+.6*F,.35+.55*smooth(.5,1.5,s));m=sandgrain(painted("Shore",spec=.4),.10,300);ground("Shore",X,Y,Z,col,gl,m)
    sun((-9,5,9),4.4,"#FFE8C8",.02);camera((0,0,34),(0,.001,0),lens=54);finish(OUT,.05,1.3,.5)
def lagoon():
    """Sandbars under shallow water, seen from a plane."""
    start(73,look="AgX - Medium High Contrast",exposure=.45)
    world([(0,"#BFD8EE"),(1,"#9CC0E6")],.6)
    x=np.linspace(-6,6,1100);y=np.linspace(-12.5,12.5,2200);X,Y=np.meshgrid(x,y);qx=1.6*fbm(X*.13,Y*.10,3,2);qy=1.6*fbm(X*.12+7,Y*.10,9,2)
    u=X*.80+Y*.40+2.4*qx;h=.55*np.sin(u*.80+qy*1.5+.6)+.34*np.sin(u*1.75-1.3*qy+1)+.13*np.sin(u*3.6+2.2*qx+X*.5)+.16*fbm(X*.55,Y*.55,14,4)+.05*fbm(X*2.2,Y*2.2,15,3);h=h+.34-.42*smooth(0,11,Y);h=h+.09*np.sin(h*9.5)
    comb=.035*np.sin(u*15+5*qy+1.5*fbm(X*.8,Y*.8,18,2))*smooth(.1,.5,h)*(1-smooth(.80,.95,h));t=h+comb
    col=fade([(-.9,"#04325A"),(-.45,"#07507E"),(-.12,"#0E7C9C"),(.12,"#26A5B3"),(.34,"#6CCBC4"),(.55,"#B4E2D0"),(.70,"#E6E3C0"),(.82,"#EFD9AE"),(1.2,"#E2C08E")],t)
    foam=(1-smooth(.0,.018,np.abs(h-.80)))*smooth(-.2,.4,fbm(X*.5,Y*.5,24));col=over(col,np.broadcast_to(rgb("#FFFFFF"),col.shape),foam*.8)
    dry=smooth(.78,.84,h);Z=.16*dry*(h-.78)+np.where(h<.8,.012*fbm(X*1.3,Y*1.3,30,3),.010*fbm(X*3,Y*3,33,3))
    ground("Lagoon",X,Y,Z,col,.09+.8*dry,painted("LagoonM",spec=.30));sun((-9,8,10),3.8,"#FFEFD6",.02);camera((0,0,34),(0,.001,0),lens=54);finish(OUT,.05,1.3,.5)
def sea(y0,y1,seed,amp=.16,near="#1C6F86",far_="#2E5E86",foam=True,swell=1.0,x=26,p=2.0,rows=1500):
    X,Y=persp(-1,1,y0,y1,1300,rows,p,0);X=X*(5.5+.62*(Y-y0));ph=Y*1.05+1.3*fbm(X*.10,Y*.05,seed)+.25*np.sin(X*.23);cr=(np.sin(ph)*.5+.5)**3
    fadeh=1/(1+Y/60);Z=swell*amp*cr*(1+.5*fbm(X*.14,Y*.1,seed+2))*fadeh+amp*.42*fbm(X*.7,Y*1.5,seed+4)*fadeh+amp*.12*fbm(X*2.6,Y*5,seed+6,3)*fadeh
    col=over(np.broadcast_to(rgb(near),X.shape+(3,)),np.broadcast_to(rgb(far_),X.shape+(3,)),smooth(2,60,Y));return X,Y,Z,col,cr
def golden():
    """The sun goes down over the sea, and the wet sand keeps its light."""
    start(75,exposure=.35);sky([(0,"#FFC27C"),(.05,"#FFA76C"),(.14,"#F18477"),(.30,"#B86D98"),(.55,"#6A63A8"),(1,"#33407F")],1.0)
    X,Y=persp(-4,4,-3.5,16,1000,1100,1.6,2.6);edge=6.4+1.1*np.sin(X*.33+.4)+.6*fbm(X*.35,X*0+2,5);s=edge-Y+.25*fbm(X*.9,Y*.9,7)
    wet=1-smooth(2.6,6.2,s+.5*fbm(X*.25,Y*.25,9));rip=np.sin(Y*7+2.4*fbm(X*.8,Y*.5,15)+.6*X)*.5+.5
    Z=.012*rip*(1-wet)+.03*fbm(X*.7,Y*.7,12)*(1-.7*wet)+.05*smooth(0,6,s);col=over(np.broadcast_to(rgb("#C79C72"),X.shape+(3,)),np.broadcast_to(rgb("#5E4336"),X.shape+(3,)),wet)*(1+.10*fbm(X*3,Y*3,18)[...,None])
    d=-s;f=lace(X*.9,Y*.9,d+.35,61);col=over(col,np.broadcast_to(rgb("#FFF4EA"),col.shape),f);Z=Z+.03*f
    ground("Sand",X,Y,Z,col,np.clip(.75-.68*wet+.5*f,.05,.9),sandgrain(painted("SandM",spec=.6),.08,500))
    X,Y,Z,col,cr=sea(6.0,900,81,.20,"#2A6276","#7A5F7E");s2=Y-(6.4+1.1*np.sin(X*.33+.4));f=smooth(.80,.97,cr+.12*fbm(X*.8,Y*.5,3))*(1-smooth(14,30,Y))*smooth(-.1,.35,fbm(X*.10,Y*.05,91)+.12);a,b=cells(X*1.2,Y*1.6,8);f=np.clip(f*(1.25-.8*np.clip((b-a)/.4,0,1)),0,1)
    ground("Sea",X,Y,Z-.02-.25*(1-smooth(-.6,.6,s2)),over(col,np.broadcast_to(rgb("#FFF1E6"),col.shape),f),.07+.6*f,painted("SeaM",spec=.8))
    sundisc((3.5,520,30),17,7,"#FFF6DC","#FFD79A");glowdisc((3.5,519,30),150,"#FF9E58",.55,2.4);sun((10,520,60),2.6,"#FFB27A",.03)
    camera((0,-7.2,2.0),(.3,30,5.6),lens=30);finish(OUT,.10,1.2,.7)
def frond(length,n,material,seed,width=.10,droop=.35):
    """One palm leaf as thin blades on both sides of its stem."""
    r=random.Random(seed);vs=[];fs=[]
    for i in range(n):
        t=(i+.5)/n;x=length*t;z=-droop*length*t*t;ln=length*.40*math.sin(math.pi*min(1,t*.86+.12))**.8
        for q in (-1,1):
            a=math.radians(58-26*t+r.uniform(-4,4));k=len(vs);dx,dy=math.cos(a)*ln,math.sin(a)*ln*q;w=width*(1-.4*t);dz=-.28*ln
            for u,wd in ((0,.35),(.35,1),(.75,.7),(1,.02)):vs+=[(x+dx*u-wd*w*.5,dy*u,z+dz*u*u),(x+dx*u+wd*w*.5,dy*u,z+dz*u*u)]
            fs+=[(k+2*j,k+2*j+1,k+2*j+3,k+2*j+2) for j in range(3)]
    me=bpy.data.meshes.new("Frond");me.from_pydata(vs,[],fs);o=bpy.data.objects.new("Frond",me);bpy.context.collection.objects.link(o);me.materials.append(material);return o
def palm_shade():
    """The shadow of a palm on fine sand, late in the morning."""
    start(77,look="AgX - Medium High Contrast",exposure=.45);world([(0,"#BCD3F2"),(1,"#8FB2E6")],.55)
    x=np.linspace(-6,6,1100);y=np.linspace(-12.5,12.5,2200);X,Y=np.meshgrid(x,y);w=1.2*fbm(X*.22,Y*.16,3)+.35*fbm(X*.8,Y*.6,5)
    ph=(Y*.94+X*.34)*4.6+5.0*w;r_=np.abs(np.sin(ph*.5))**.8;am=.5+.5*smooth(-.4,.5,fbm(X*.18,Y*.15,8));Z=.075*(1-r_)*am+.35*fbm(X*.09,Y*.09,11)+.02*fbm(X*3,Y*3,13)
    col=over(np.broadcast_to(rgb("#E3CBA4"),X.shape+(3,)),np.broadcast_to(rgb("#CDAF84"),X.shape+(3,)),smooth(-.5,.6,fbm(X*.4,Y*.4,17)))*(1+.07*fbm(X*9,Y*9,19,3)[...,None]);ground("Sand",X,Y,Z,col,.95,sandgrain(painted("SandM",spec=.2),.22,420))
    D=Vector((-5,8,13)).normalized();g=mat("Leaf","#2F5A32",.6)
    for i,(cx,cy,rot,L_,h) in enumerate(((-6.6,8.6,-34,13.0,5),(-6.2,1.8,-14,9.5,6),(-1.5,14.5,-74,10.5,6))):
        o=frond(L_,27,g,i,.36,.05);o.rotation_euler=(math.radians(16),math.radians(-4),math.radians(rot));o.location=Vector((cx,cy,0))+D*h/D.z;o.visible_camera=False
        bpy.ops.mesh.primitive_cylinder_add(vertices=8,radius=.07,depth=L_,location=(L_/2,0,-.02),rotation=(0,math.pi/2,0));q=bpy.context.object;q.data.materials.append(g);q.parent=o;q.visible_camera=False
    sun(D*20,5.0,"#FFE4BE",.012);camera((0,0,34),(0,.001,0),lens=54);finish(OUT,.03,1.4,.5)
def shell():
    """A nautilus on the sand."""
    start(79,exposure=.40);world([(0,"#C9D6EE"),(1,"#93A9D4")],.45)
    X,Y=np.meshgrid(np.linspace(-9,9,900),np.linspace(-14,14,1400));Z=.10*fbm(X*.35,Y*.35,3)+.05*(1-np.abs(np.sin(Y*1.7+X*.5+2.2*fbm(X*.25,Y*.2,6))))+.012*fbm(X*4,Y*4,9);col=np.broadcast_to(rgb("#D8BC94"),X.shape+(3,))*(1+.08*fbm(X*2,Y*2,11)[...,None]);ground("Sand",X,Y,Z,col,.95,sandgrain(painted("SandM",spec=.2),.30,260))
    turns=2.65;b=.178;th=np.linspace(-turns*TAU,0,1500);ph=np.linspace(-math.pi,math.pi,160);T,PH=np.meshgrid(th,ph,indexing="ij");R=np.exp(b*T);k=.505;cx=R*(1-k*.98)
    rad=R*k;px=(cx+rad*np.cos(PH));U=px*np.cos(T);V=px*np.sin(T);W_=rad*.92*np.sin(PH);S_=3.1
    ribs=.5+.5*np.sin(T*17+3.0*np.cos(PH)*0+2.2*(np.abs(PH)/math.pi)**2*3);outer=smooth(.15,.95,np.cos(PH));zig=smooth(.35,.65,ribs+.18*fbm(T*3,PH*2,4))*smooth(-3.0*TAU/2.9,-.9,-np.abs(T+1.9)-.4)
    zig=smooth(.42,.62,ribs+.15*fbm(T*3,PH*2,4))*(1-smooth(-2.6,-1.2,T));cl=over(np.broadcast_to(rgb("#F4E9DA"),T.shape+(3,)),np.broadcast_to(rgb("#9A4B25"),T.shape+(3,)),zig*.85*smooth(-.9,.3,np.cos(PH)));m=painted("Nacre",coat=.8,spec=.6,sss=.0)
    o=ground("Nautilus",U*S_,V*S_,W_*S_,cl,.28,m);o.location=(.35,2.6,1.05);o.rotation_euler=(math.radians(-14),math.radians(10),math.radians(-70))
    inn=mat("Pearl","#F3DCD6",.12,coat=1,metal=.25);q=o.modifiers.new("s","SOLIDIFY");q.thickness=.07;q.offset=-1
    light("AREA",(-10,8,11),(0,2,0),2600,2.4,"#FFDCB2");light("AREA",(10,-6,9),(0,0,0),700,6,"#A9C2FF");camera((0,-9,20),(.1,.75,.4),lens=62,fstop=2.4,focus=21.0);finish(OUT,.05,1.3,.5)
def stone(name,size,loc,seed,colors,rough=.55,rot=0,speck=1.0,coat=0):
    t=np.linspace(0,math.pi,150);p=np.linspace(0,TAU,260);T,P_=np.meshgrid(t,p,indexing="ij");x=np.sin(T)*np.cos(P_);y=np.sin(T)*np.sin(P_);z=np.cos(T);sg=lambda v,e:np.sign(v)*np.abs(v)**e
    n=1+.09*fbm(x*1.1+seed,y*1.1+z*1.3,seed,3);X=sg(x,.92)*n;Y=sg(y,.92)*n;Z=sg(z,.80)*n
    a=fbm(x*3+seed*3,y*3+z*2.4,seed+20);s=fbm(x*26,y*26+z*21,seed+30,3);v=np.clip(1-np.abs(fbm(x*1.4+4,y*1.4+z*1.9,seed+40,4))/.022,0,1)
    c=over(np.broadcast_to(rgb(colors[0]),x.shape+(3,)),np.broadcast_to(rgb(colors[1]),x.shape+(3,)),smooth(-.35,.4,a));c=c*(1+.28*speck*np.clip(s,-1,1)[...,None]);c=over(c,np.broadcast_to(rgb(colors[2]),c.shape),v*.65)
    o=ground(name,X*size[0],Y*size[1],Z*size[2],c,rough,painted(name+"M",coat=coat));o.location=loc;o.rotation_euler=(0,0,rot);return o
def balance():
    """Five smooth stones, one on the other, where the waves end."""
    start(81,exposure=.35);sky([(0,"#FFD9AE"),(.06,"#FBC0A0"),(.18,"#D9A3B2"),(.40,"#9AA3CC"),(1,"#5A78B4")],.95)
    X,Y=persp(-4,4,-4,14,900,900,1.4,2.5);wet=.75+.25*smooth(-.3,.3,fbm(X*.4,Y*.4,4));Z=.025*fbm(X*.8,Y*.8,6)+.004*np.sin(Y*9+2*fbm(X,Y*.6,8));col=np.broadcast_to(rgb("#6B5141"),X.shape+(3,))*(1+.12*fbm(X*3,Y*3,9)[...,None]);ground("Wet",X,Y,Z,col,np.clip(.62-.55*wet,.05,1),sandgrain(painted("WetM",spec=.6),.05,500))
    X,Y,Z,col,cr=sea(11,900,85,.16,"#5B8C9C","#8790A8");ground("Sea",X,Y,Z-.02,col,.08,painted("SeaM",spec=.8));z=0
    for i,(w,d,h,c,ro) in enumerate(((1.62,1.30,.46,("#57585E","#3E4046","#C9C4BC"),.2),(1.18,1.0,.36,("#B7A894","#94826E","#EFE6D8"),.9),(.98,.80,.33,("#4B5563","#343C48","#D9D4CB"),2.2),(.66,.60,.27,("#C98F6B","#A86E50","#F1DCC8"),.4),(.42,.40,.22,("#E8E2D6","#CFC6B6","#FFFFFF"),1.0))):
        stone(f"Stone{i}",(w,d,h),((-.04,.06,-.05,.05,.0)[i]+.2,3.2,z+h*.96),i+3,c,.5,ro);z+=h*1.86
    for i,(x,y,s) in enumerate(((-2.0,2.2,.22),(-1.55,1.6,.13),(2.5,4.4,.26),(1.9,1.2,.11))):stone(f"P{i}",(s,s*.8,s*.5),(x,y,s*.4),i+20,("#6D6A68","#4B4A4C","#D9D4CB"),.4,i)
    light("AREA",(-7,1,5),(0,3,1.5),700,2.6,"#FFC79A");light("AREA",(7,-3,6),(0,3,1),260,5,"#B4C8FF");camera((0,-8.2,2.3),(.15,3.2,2.15),lens=44,fstop=1.4,focus=11.4);finish(OUT,.08,1.3,.6)
def sea_glass():
    """Glass that the sea has made round, on wet sand."""
    start(83,exposure=.55,bounces=14);world([(0,"#CFE0F2"),(1,"#9DB9E0")],.55)
    X,Y=np.meshgrid(np.linspace(-7,7,1000),np.linspace(-13,13,1700));Z=.10*fbm(X*.3,Y*.3,3)+.02*fbm(X*2.4,Y*2.4,5);w=smooth(-.3,.4,fbm(X*.25,Y*.25,7)-(Y-1)*.05);col=over(np.broadcast_to(rgb("#CDB089"),X.shape+(3,)),np.broadcast_to(rgb("#94724F"),X.shape+(3,)),w)*(1+.10*fbm(X*5,Y*5,9,3)[...,None]);ground("Sand",X,Y,Z,col,.95-.45*w,sandgrain(painted("SandM",spec=.4),.30,300))
    r=random.Random(11);cs=["#3FC7B4","#2FA6C9","#A6E6D0","#4F8FDC","#F0FAF5","#6FCF8F","#E0A04A","#BFE9EE"];ps=[]
    for i in range(1500):
        x=r.uniform(-4.6,4.6);y=r.triangular(-3.5,10.5,5.5);s=r.uniform(.36,1.0)
        if all(math.hypot(x-a,y-b)>(s+c)*.98 for a,b,c in ps):ps.append((x,y,s))
        if len(ps)>=38:break
    for i,(x,y,s) in enumerate(ps):
        n=r.choice((3,4,4,5));a0=r.uniform(0,TAU);pts=[(math.cos(a0+k*TAU/n+r.uniform(-.22,.22))*s*r.uniform(.85,1.05),math.sin(a0+k*TAU/n+r.uniform(-.22,.22))*s*r.uniform(.75,1.0)) for k in range(n)];c=cs[i%len(cs)]
        g=mat(f"G{i}",c,.26,trans=1,ior=1.45);nt,N,L,b=nodes(g);v=N("ShaderNodeVolumeAbsorption");v.inputs[0].default_value=hexc(c);v.inputs[1].default_value=.55;L(v.outputs[0],nt.nodes["Material Output"].inputs["Volume"]);b.inputs["Base Color"].default_value=hexc(mix(c,"#FFFFFF",.72));b.inputs["Emission Color"].default_value=hexc(c);b.inputs["Emission Strength"].default_value=.16;tr=N("ShaderNodeBsdfTranslucent");tr.inputs[0].default_value=hexc(mix(c,"#FFFFFF",.35));mx=N("ShaderNodeMixShader");mx.inputs[0].default_value=.45;o_=nt.nodes["Material Output"];L(b.outputs[0],mx.inputs[1]);L(tr.outputs[0],mx.inputs[2]);L(mx.outputs[0],o_.inputs[0]);grain(g,14,.10,.02,4)
        o=flat("Glass",[fillet(pts,s*.42,12)],.34*s**.5,.15*s**.5,g,8);o.location=(x,y,.19*s**.5+.05);o.rotation_euler=(r.uniform(-.10,.10),r.uniform(-.10,.10),0)
    sun((-8,10,8),4.6,"#FFE2B8",.03);light("AREA",(6,-8,10),(0,0,0),500,6,"#BFD2FF");camera((0,-6,30),(0,.2,0),lens=74,fstop=2.8,focus=30.4);finish(OUT,.07,1.2,.5)
def moonlit():
    """Night at the sea: the moon and its road on the water."""
    start(85,exposure=.55);sky([(0,"#4A6A96"),(.06,"#38568A"),(.2,"#1F3768"),(.5,"#0F1F46"),(1,"#081230")],.55,stars=14,starscale=300)
    X,Y,Z,col,cr=sea(-3,900,95,.20,"#0D3049","#1B3A60",p=2.2);ground("Sea",X,Y,Z,col,.10,painted("SeaM",spec=.9))
    ridge(420,-1,26,"#2A4470","#1B3058",4,900,.8,.006,1.6);sundisc((-14,600,165),19,5.5,"#FFFFFF","#F3EEDD");glowdisc((-14,599,165),150,"#A9C4F2",.32,2.4);light("SUN",(-14,600,165),power=1.5,color="#DCE8FF",angle=.05)
    for i,(x,y,s) in enumerate(((3.6,9.5,1.5),(5.2,12,2.2),(2.3,8.2,.55),(-5.4,15,1.2))):stone(f"R{i}",(s*1.3,s,s*.55),(x,y,.0),i+9,("#1A2130","#0F1420","#2A3448"),.28,i*1.3,.8,coat=.4)
    camera((0,-7,2.6),(0,30,9.4),lens=30);finish(OUT,.14,1.1,.7)
def first_sail():
    """A small boat on still, clear water in the morning."""
    start(87,look="AgX - Medium High Contrast",exposure=.50);sky([(0,"#FFE9CF"),(.05,"#F7DCCB"),(.16,"#CFDDE6"),(.40,"#8DBBDD"),(1,"#3E7FBE")],1.0)
    X,Y,Z,col,cr=sea(-4,900,99,.075,"#1FA0AC","#5FA6BE",swell=.5,p=2.2);t=smooth(0,14,Y+2*fbm(X*.12,Y*.12,3));col=over(np.broadcast_to(rgb("#7FD6C8"),col.shape),col,t);ground("Sea",X,Y,Z,col,.05,painted("SeaM",spec=.7))
    ridge(500,-1,34,"#C6CFDA","#9DB2C8",7,1100,.7,.005,1.5);ridge(380,-1,20,"#A9BCCB","#7D9AB3",9,1000,.8,.007,1.9)
    e=bpy.data.objects.new("Boat",None);bpy.context.collection.objects.link(e);u=np.linspace(-1,1,90);v=np.linspace(-1,1,40);U,V=np.meshgrid(u,v,indexing="ij");w=.44*(1-np.abs(U)**2.6)**.7*(1-.12*(U<0));xx=U*1.55+.12*(1-V*V)*0;yy=w*V;zz=-.36*(1-V**2)**.8*(1-np.abs(U)**4)+.20*np.abs(U)**3*(U>0)+.06;P_=[grid("Hull",xx,yy,zz,mat("HullM","#F6F1E7",.25,coat=.6))];dk=grid("Deck",xx,yy*.94,zz*0+.05+.20*np.abs(U)**3*(U>0),wood("DeckM","#6B4326","#B98452",3,.4));P_.append(dk)
    bpy.ops.mesh.primitive_cylinder_add(vertices=20,radius=.022,depth=3.5,location=(.18,0,1.8));m=bpy.context.object;m.data.materials.append(mat("Mast","#C89A66",.4));P_.append(m);sm=mat("Sail","#FFF8EC",.8);nt,N,L,b=nodes(sm);tr=N("ShaderNodeBsdfTranslucent");tr.inputs[0].default_value=hexc("#FFE9CC");mx=N("ShaderNodeMixShader");mx.inputs[0].default_value=.4;L(b.outputs[0],mx.inputs[1]);L(tr.outputs[0],mx.inputs[2]);L(mx.outputs[0],nt.nodes["Material Output"].inputs[0])
    h=np.linspace(0,1,60);q=np.linspace(0,1,40);H_,Q=np.meshgrid(h,q,indexing="ij")
    P_.append(grid("Main",.15-1.45*Q*(1-H_)**.85,.26*np.sin(math.pi*Q)*(1-H_)**.6,.42+3.0*H_,sm));P_.append(grid("Jib",.24+1.12*Q*(1-H_)+0*H_,.22*np.sin(math.pi*Q)*(1-H_)**.6,.34+.22*Q*(1-H_)+2.5*H_,sm))
    for o in P_:o.parent=e
    e.location=(-.55,11.5,.10);e.scale=(1.15,)*3;e.rotation_euler=(math.radians(4),0,math.radians(24));sun((-60,30,34),3.6,"#FFE0B4",.02);camera((0,-6.5,3.3),(0,14,3.9),lens=36);finish(OUT,.07,1.3,.6)
def blades(n,xr,yr,zf,h,seed,cols,lean=(.35,.1),width=.010):
    r=np.random.RandomState(seed);k=6;t=np.linspace(0,1,k);x=r.uniform(*xr,n);y=r.uniform(*yr,n);z=zf(x,y);hh=h*r.uniform(.6,1.15,n);a=r.uniform(-.5,.5,n)+lean[0];b=r.uniform(-.35,.35,n)+lean[1];ang=r.uniform(0,TAU,n)
    X=x[:,None]+hh[:,None]*a[:,None]*t**2;Y=y[:,None]+hh[:,None]*b[:,None]*t**2;Z=z[:,None]+hh[:,None]*(t-.18*t**3);w=width*(1-t**2.2)*(.35+.65*np.minimum(1,t*3))*hh[:,None]/h;dx,dy=np.cos(ang)[:,None]*w,np.sin(ang)[:,None]*w
    co=np.stack([np.stack([X-dx,Y-dy,Z],-1),np.stack([X+dx,Y+dy,Z],-1)],2).reshape(-1,3).astype(np.float32);base=(np.arange(n)*k*2)[:,None]+np.arange(k-1)[None]*2;q=np.stack([base,base+1,base+3,base+2],-1).reshape(-1,4)
    me=bpy.data.meshes.new("Grass");me.vertices.add(len(co));me.vertices.foreach_set("co",co.ravel());me.loops.add(q.size);me.loops.foreach_set("vertex_index",q.ravel().astype(np.int32));me.polygons.add(len(q));me.polygons.foreach_set("loop_start",np.arange(0,q.size,4,dtype=np.int32));me.update(calc_edges=True);me.shade_smooth();o=bpy.data.objects.new("Grass",me);bpy.context.collection.objects.link(o)
    c=fade([(0,cols[0]),(.5,cols[1]),(1,cols[2])],np.repeat(np.tile(t,(n,1))[:,:,None],2,2)*.75+.25*r.rand(n)[:,None,None]);m=painted("GrassM",spec=.3);me.materials.append(m);paint(o,c,.6);return o
def dune_grass():
    """Through the dunes to the sea."""
    start(89,exposure=.42);sky([(0,"#FFE3BF"),(.06,"#F8CFB4"),(.18,"#D3C3CE"),(.42,"#93B2D8"),(1,"#4C83C0")],1.0)
    def hz(x,y):return 1.9*np.exp(-((x+4.2-.10*y)/2.5)**2)*smooth(-6,3,y)*(1-smooth(9,17,y))+2.3*np.exp(-((x-4.6-.05*y)/2.3)**2)*smooth(-4,6,y)*(1-smooth(11,19,y))+.35*fbm(x*.22,y*.22,3)-.035*np.clip(y-6,0,40)
    X,Y=persp(-4,4,-6,34,1100,1500,1.5,3.2);p=(Y*.9+X*.45)*5+4*fbm(X*.3,Y*.25,6);Z=hz(X,Y)+.028*(1-np.abs(np.sin(p*.5)))*(1-smooth(8,22,Y))+.012*fbm(X*3,Y*3,8);col=np.broadcast_to(rgb("#DDBE92"),X.shape+(3,))*(1+.07*fbm(X*2,Y*2,10)[...,None]);ground("Dune",X,Y,Z,col,.95,sandgrain(painted("DuneM",spec=.2),.18,300))
    X,Y,Z,col,cr=sea(22,900,103,.16,"#3E97AC","#7FA6BE",swell=1.0);f=smooth(.8,.97,cr+.1*fbm(X*.5,Y*.4,4))*(1-smooth(30,48,Y));ground("Sea",X,Y,Z-.62,over(col,np.broadcast_to(rgb("#FFFFFF"),col.shape),f),.10+.6*f,painted("SeaM",spec=.7))
    C=("#6B6A35","#A99C52","#E3CB86")
    blades(21000,(-7.5,-2.9),(-1,12),hz,1.2,3,C,(-.35,.05));blades(20000,(2.9,8.4),(-.5,14),hz,1.2,5,C,(-.35,.05));blades(1500,(-3.0,-1.7),(1,9),hz,.8,7,C,(-.4,.0));blades(1100,(1.9,3.0),(3,10),hz,.8,8,C,(-.4,.0))
    sun((26,-6,13),4.6,"#FFD6A8",.02);camera((0,-8.5,2.7),(.1,14,2.7),lens=34);finish(OUT,.06,1.3,.6)

# ---------------- earth ----------------
def dunes():
    """Desert dunes in the last sun."""
    start(101,exposure=.30);sky([(0,"#FBD3A6"),(.07,"#F2B690"),(.20,"#D2948E"),(.45,"#8D84A8"),(1,"#4A5C92")],.85)
    X,Y=persp(-1,1,-6,240,1500,2100,2.1,0);X=X*(7+.62*(Y+6));Z=np.zeros(X.shape)
    # crest as x along y: place, bend, height, width toward the wind, width of the lee, where along y it stands
    for x0,s_,b,f_,ph,h,ww,wl,yc,yw in ((4.6,-.16,2.6,.16,2.4,2.5,12,2.6,12,24),(-6,.55,5.0,.075,.6,6.2,22,5.0,44,30),(20,-.20,6,.062,2.0,8.0,28,6.5,76,38),(-26,.30,8,.045,2.5,12.5,40,10,112,50),(50,-.12,9,.040,.7,15,46,12,150,60),(-74,.2,9,.03,.7,19,62,16,190,75)):
        c=x0+s_*(Y-yc)+b*np.sin(Y*f_+ph);n=X-c;e=np.exp(-((Y-yc)/yw)**2)*(1+.16*np.sin(Y*f_*1.7+ph*3));w=np.where(n<0,-n/ww,n/wl);Z=np.maximum(Z,h*e*np.clip(1-w,0,1)**np.where(n<0,1.45,1.15))
    Z=Z+.5*fbm(X*.06,Y*.06,12,2)*(1+Y*.01);p=(X*.75+Y*.65)*3.4+2.6*fbm(X*.16,Y*.16,14,2);near=1-smooth(6,30,Y);Z=Z+.050*(1-np.abs(np.sin(p*.5)))**1.2*near*(.35+.65*smooth(-.4,.3,fbm(X*.12,Y*.12,16,2)))
    col=over(np.broadcast_to(rgb("#C8713C"),X.shape+(3,)),np.broadcast_to(rgb("#E39D60"),X.shape+(3,)),smooth(0,9,Z+1.5*fbm(X*.05,Y*.05,17,2)));ground("Dunes",X,Y,Z,col,.95,painted("DunesM",spec=.12))
    ridge(330,-2,30,"#C39492","#A5838F",5,900,.8,.006,1.6);sun((-60,26,15),6.2,"#FFBF85",.010);camera((0,-10,4.4),(0,30,6.0),lens=33);finish(OUT,.05,1.4,.6)
def canyon():
    """Light falls into a canyon of flowing sandstone."""
    start(103,exposure=.55,bounces=12);world([(0,"#FFD9B0"),(1,"#FFE7CC")],.35)
    z=np.linspace(-9,11,1500);s=np.linspace(0,1,1000);S_,Z=np.meshgrid(s,z)
    for side in (-1,1):
        Y=-3+22*S_;a=Z*.42+side*1.3;bx=1.55*np.sin(a+Y*.32)+.95*np.sin(a*1.9+Y*.21+2)+1.1*fbm(Z*.17+side*5,Y*.12,3);gap=1.45+.10*(Z+2)*.5+.85*fbm(Z*.12+side*9,Y*.16,7);X=side*np.clip(gap,.35,9)+bx*.62+1.6*np.sin(Y*.23+.4)
        str_=Z*1.0+.42*Y*.35+1.2*fbm(Y*.10,Z*.10,9)+side;fine=np.sin(str_*13)*.5+.5;X=X+side*(.045*fine+.02*fbm(Y*2,Z*14,11,3))
        t=.5+.5*np.sin(str_*2.1+1.5*np.sin(str_*.7));col=fade([(0,"#8E3B22"),(.35,"#C2592F"),(.65,"#E08A4E"),(1,"#F2BE86")],t*.8+.2*fine);ground(f"Wall{side}",X,Y,Z,col,.9,painted(f"Wall{side}M",spec=.2))
    bpy.ops.mesh.primitive_plane_add(size=60,location=(0,8,-5.2));bpy.context.object.data.materials.append(mat("Floor","#C98452",.95));bpy.ops.mesh.primitive_plane_add(size=60,location=(0,19.5,0),rotation=(math.pi/2,0,0));bpy.context.object.data.materials.append(mat("End","#B4552C",.95))
    light("AREA",(.6,9,13),(0,8.5,-4),5200,3.0,"#FFE3BC");light("AREA",(-1,1,13),(0,3,0),1500,3,"#FFC892");light("AREA",(0,-8,3),(0,5,1),160,5,"#A9B4FF");camera((.3,-10.5,-1.6),(.35,8,2.4),lens=36);finish(OUT,.10,1.2,.7)
def terracotta():
    """Clay vessels in the afternoon sun."""
    start(105,exposure=.40);world([(0,"#D8C6B4"),(1,"#B9B4BC")],.35)
    wall=grain(mat("Plaster","#D9A27C",.95),1.6,.22,.06,9);bpy.ops.mesh.primitive_plane_add(size=80,location=(0,3.2,0),rotation=(math.pi/2,0,0));bpy.context.object.data.materials.append(wall);bpy.ops.mesh.primitive_plane_add(size=80);bpy.context.object.data.materials.append(grain(mat("Shelf","#C98A63",.95),2.2,.18,.05,8))
    def clay(n,c,d):
        m=grain(mat(n,c,.85),3,.10,.03,8);nt,N,L,b=nodes(m);t=N("ShaderNodeTexCoord");q=N("ShaderNodeTexNoise");q.inputs["Scale"].default_value=1.4;q.inputs["Detail"].default_value=6;L(t.outputs["Object"],q.inputs["Vector"]);r=ramp(nt,[(.3,d),(.7,c)]);L(q.outputs["Fac"],r.inputs[0]);L(r.outputs[0],b.inputs["Base Color"]);return m
    lathe("Tall",prof((0,0),(.62,0),(.70,.06,.4),(1.12,1.9,.10),(.92,3.2,.16),(.34,3.95,-.16),(.30,4.5,-.03),(.46,4.78,-.12),(.42,4.80),(.25,4.5,.06),(.25,3.9),(0,3.9)),clay("Clay1","#B5532E","#8E3D22"),loc=(-.75,.6,0))
    lathe("Bowl",prof((0,0),(.55,0),(.62,.05,.4),(1.22,.95,.20),(1.26,1.02,.6),(1.18,1.02,.4),(.58,.14,-.18),(0,.12)),clay("Clay2","#E3C7A0","#CDA97D"),loc=(1.25,-.5,0));lathe("Round",prof((0,0),(.45,0),(.95,.62,.24),(.62,1.42,.22),(.26,1.55,-.2),(.30,1.74,-.1),(.22,1.74),(.20,1.5),(0,1.5)),clay("Clay3","#4E4A3C","#383528"),loc=(1.55,1.5,0))
    sm=mat("Stem","#8B7A4C",.8);r=random.Random(3)
    for i in range(9):
        a=r.uniform(-.5,.5);b=r.uniform(-.25,.25);p=[Vector((-.75+a*.12*k*k*.35,.6+b*.12*k*k*.3,4.2+k*.62)) for k in range(6)]
        for u,v in zip(p,p[1:]):bpy.ops.mesh.primitive_cylinder_add(vertices=8,radius=.016,depth=(v-u).length*1.04,location=(u+v)/2,rotation=(v-u).to_track_quat("Z","Y").to_euler());bpy.context.object.data.materials.append(sm)
        o=blades(170,(0,.05),(0,.05),lambda x,y:np.linspace(0,1.35,len(x)),.34,i,("#B99C62","#D9BE86","#F0DDB4"),(.0,.0),.010);o.location=p[3];o.rotation_euler=(p[5]-p[3]).to_track_quat("Z","Y").to_euler()
    gb=mat("Gobo","#000000");D=Vector((-11,-9,10))
    for x in (-3.4,3.9):bpy.ops.mesh.primitive_cube_add(size=1,location=D*.7+Vector((x,-x*.8,1.5)));o=bpy.context.object;o.scale=(3.6,.1,22);o.rotation_euler=(0,0,math.radians(-39));o.data.materials.append(gb);o.visible_camera=False
    sun(D,5.0,"#FFD2A0",.012);light("AREA",(7,-9,6),(0,0,2),300,6,"#C9CFFF");camera((0,-15,3.4),(.1,.6,3.15),lens=50);finish(OUT,.05,1.4,.5)
def olive_shade():
    """An arch in a clay wall, and the shadow of an olive tree."""
    start(107,exposure=.42);world([(0,"#DCCDBF"),(1,"#B5BFD2")],.42)
    pl=grain(mat("Clay","#E2C3A0",.95),1.2,.25,.06,9);arch=[(-1.75,-6)]+[(-1.75+0,2.4)]+[(1.75*math.cos(a),2.4+1.75*math.sin(a)) for a in np.linspace(math.pi,0,60)][1:-1]+[(1.75,2.4),(1.75,-6)];o=flat("Wall",[[(-14,-8),(14,-8),(14,18),(-14,18)],[(x+.9,y+1.0) for x,y in arch][::-1]],.9,.03,pl,3);o.rotation_euler=(math.pi/2,0,0)
    bpy.ops.mesh.primitive_plane_add(size=60,location=(0,3.4,0),rotation=(math.pi/2,0,0));bpy.context.object.data.materials.append(grain(mat("Inner","#C2714A",.95),1.4,.22,.06,9));bpy.ops.mesh.primitive_plane_add(size=60,location=(0,0,-5.0));bpy.context.object.data.materials.append(grain(mat("Ground","#CBA47E",.95),2,.2,.05,8))
    r=random.Random(8);D=Vector((-9,-13,10)).normalized();lf=mat("LeafO","#5E6B45",.6);vs=[];fs=[]
    def leaf(p,d,s):
        d=d.normalized();n=Vector((r.gauss(0,1),r.gauss(0,1),r.gauss(0,1)));w=d.cross(n).normalized()*s*.13;k=len(vs);vs.extend([p,p+d*s*.35+w,p+d*s*.75+w*.8,p+d*s,p+d*s*.75-w*.8,p+d*s*.35-w]);fs.append(tuple(range(k,k+6)))
    for b in range(17):
        p=Vector((-6.6+r.uniform(-1,1),0,5.6+r.uniform(-2.2,5)));d=Vector((1,0,r.uniform(-.55,.35)))
        for k in range(26):
            p=p+d.normalized()*.24;d=d+Vector((0,r.uniform(-.1,.1),r.uniform(-.13,.10)))
            for q in (-1,1):leaf(p+D*7,d+Vector((0,r.uniform(-.6,.6),q*r.uniform(.6,1.2))),r.uniform(.42,.72))
    me=bpy.data.meshes.new("Leaves");me.from_pydata(vs,[],fs);o=bpy.data.objects.new("Leaves",me);bpy.context.collection.objects.link(o);me.materials.append(lf);o.visible_camera=False
    sun(D*20,4.6,"#FFDDB2",.016);camera((0,-19,2.0),(0,0,1.9),lens=52);finish(OUT,.04,1.4,.5)
def agate():
    """A cut and polished agate in warm earth colors."""
    start(109,exposure=.30);world([(0,"#D6D2D0"),(1,"#A8AEC0")],.6)
    X,Y=np.meshgrid(np.linspace(-6,6,1200),np.linspace(-12.5,12.5,2400));qx=1.6*fbm(X*.16,Y*.13,3);qy=1.9*fbm(X*.15+6,Y*.13,8);r1=np.hypot((X-1.7+qx)*1.05,(Y-3.4+qy)*.80);r=r1+.55*fbm(X*.35,Y*.35,12,4)+.10*fbm(X*1.6,Y*1.6,14)
    rs=np.random.RandomState(4);n=70;ed=np.cumsum(rs.uniform(.05,.42,n)**1.25);pal=["#F3E4CF","#D9A878","#B4633A","#7C3A24","#E9C9A0","#A65A38","#4B261C","#CFA27A","#F7EBDD","#8C4A2E","#C9835A","#5C3226"];idx=np.clip(np.searchsorted(ed,r-1.0),0,n);cc=np.array([rgb(pal[(i*5+i//3)%12]) for i in range(n+1)]);col=cc[idx]
    e0=np.concatenate([[0],ed,[99]]);edge=np.abs((r-1.0)-e0[np.clip(idx,0,n)]);col=col*(.86+.14*smooth(0,.05,edge))[...,None]*(1+.06*np.sin(r*34)+.05*fbm(X*2,Y*2,18))[...,None]
    core=1-smooth(.92,1.0,r);a,b=cells(X*3.4,Y*3.4,6);cr=fade([(0,"#F9F1E8"),(.5,"#E4C7AE"),(1,"#B98A6A")],np.clip(a*1.2+.3*fbm(X*2,Y*2,20),0,1));col=over(col,cr,core)
    Z=-.45*core*(.4+a);g=np.where(core>.5,.10,.09);gold=(1-smooth(.0,.05,np.abs(r-.97)));col=over(col,np.broadcast_to(rgb("#E3B06A"),col.shape),gold);ground("Agate",X,Y,Z,col,g,painted("AgateM",coat=.6,spec=.5))
    light("AREA",(-9,9,10),(0,2,0),1700,5,"#FFE2C0");light("AREA",(8,-7,12),(0,0,0),900,7,"#C3D0FF");camera((0,-3,34),(0,.1,0),lens=54);finish(OUT,.05,1.3,.5)
def zen():
    """Three stones in raked sand."""
    start(111,exposure=.42);world([(0,"#D9D3CC"),(1,"#A9B2C4")],.45)
    X,Y=np.meshgrid(np.linspace(-6,6,1300),np.linspace(-13,13,2600));st=[(1.35,4.1,1.5,1.05),(-1.55,-.6,.95,.75),(-.2,8.2,.55,.45)];ds=[np.hypot((X-x)/a,(Y-y)/b)*math.sqrt(a*b) for x,y,a,b in st];k=[math.sqrt(a*b) for *_,a,b in st];base=(X*.24+Y+.55*np.sin(X*.55+.5));p=base*TAU/.42;near=np.full(X.shape,9.0);near2=np.full(X.shape,9.0)
    for d,q in zip(ds,k):
        e=d-q;m=e<1.75*q**.6+.35;p=np.where(m&(e<near),e*TAU/.42,p);near=np.minimum(near,e);near2=np.minimum(np.abs(near2),np.abs(e-1.75*q**.6-.35))
    Z=.085*(.5+.5*np.sin(p))**.8+.03*fbm(X*.4,Y*.4,5)+.003*fbm(X*5,Y*5,7,3)-.05*(1-smooth(.0,.07,np.abs(near2)));col=np.broadcast_to(rgb("#D8C7AE"),X.shape+(3,))*(1+.06*fbm(X*3,Y*3,9)[...,None]);ground("Rake",X,Y,Z,col,.95,sandgrain(painted("RakeM",spec=.2),.30,300))
    for i,((x,y,a,b),c) in enumerate(zip(st,(("#4A4744","#2F2E2E","#8C857B"),("#7B6A58","#5B4D40","#C9B79E"),("#3B3F3A","#292C29","#7F8478")))):stone(f"Z{i}",(a,b,.55*k[i]),(x,y,.28*k[i]),i+31,c,.6,.3*i)
    sun((-12,7,6.5),5.0,"#FFD9AC",.014);camera((0,-9,30),(0,.35,0),lens=66);finish(OUT,.04,1.4,.5)
def forest_mist():
    """Pine ridges in the morning mist."""
    start(113,exposure=.55,look="AgX - Medium High Contrast");sky([(0,"#F4DDBE"),(.10,"#EBD0B4"),(.25,"#C9C6BC"),(.5,"#94ABB0"),(1,"#5C8090")],1.0)
    cols=[("#D9CDB6","#B9BCA9"),("#BCC2AE","#8FA392"),("#93A892","#64846F"),("#6B8A70","#3E644E"),("#47694F","#234534"),("#24402F","#12291E")]
    def pines(y,base,h,c,seed,n,th):
        r=random.Random(seed);vs=[];fs=[];zf=lambda x:base+h*(.5+.9*noise.noise(Vector((x*.020*60/max(40,y)*2+seed*5,seed,0)))+.3*noise.noise(Vector((x*.07*60/max(40,y)*2,seed+4,0))));wd=y*.75
        for i in range(n):
            x=r.uniform(-wd,wd);z=zf(x)-th*.2;t=th*r.uniform(.55,1.15);k=len(vs);vs+=[(x-t*.012,y-.1,z),(x+t*.012,y-.1,z),(x,y-.1,z+t)];fs.append((k,k+1,k+2))
            for j in range(9):
                f=j/9;w=t*.21*(1-f)**.9*r.uniform(.8,1.15);a=z+t*(.10+.86*f);k=len(vs);vs+=[(x-w,y-.1,a-t*.035),(x,y-.1,a+t*.13),(x+w*r.uniform(.8,1.1),y-.1,a-t*.035),(x,y-.1,a+t*.02)];fs.append((k,k+1,k+2,k+3))
        me=bpy.data.meshes.new("Pines");me.from_pydata(vs,[],fs);o=bpy.data.objects.new("Pines",me);bpy.context.collection.objects.link(o)
        xs=np.linspace(-wd,wd,300);me2=bpy.data.meshes.new("Hill");zz=[zf(x) for x in xs];me2.from_pydata([(x,y,z) for x,z in zip(xs,zz)]+[(x,y,-60) for x in xs],[],[(i,i+1,301+i,300+i) for i in range(299)]);o2=bpy.data.objects.new("Hill",me2);bpy.context.collection.objects.link(o2)
        m=bpy.data.materials.new("M");m.use_nodes=True;nt=m.node_tree;nt.nodes.clear();out=nt.nodes.new("ShaderNodeOutputMaterial");e=nt.nodes.new("ShaderNodeEmission");g=nt.nodes.new("ShaderNodeNewGeometry");s=nt.nodes.new("ShaderNodeSeparateXYZ");mr=nt.nodes.new("ShaderNodeMapRange");mr.inputs[1].default_value=base-h*.8;mr.inputs[2].default_value=base+h*1.1;nt.links.new(g.outputs["Position"],s.inputs[0]);nt.links.new(s.outputs["Z"],mr.inputs[0]);rr=ramp(nt,[(0,c[0]),(1,c[1])]);nt.links.new(mr.outputs[0],rr.inputs[0]);nt.links.new(rr.outputs[0],e.inputs[0]);nt.links.new(e.outputs[0],out.inputs[0]);me.materials.append(m);me2.materials.append(m)
    for i,(y,b,h,n,th) in enumerate(((330,58,42,900,9),(230,30,30,900,9.5),(160,12,20,800,9.5),(105,0,13,600,9.5),(66,-7,8,380,9.5),(38,-10,4.6,190,9.0))):pines(y,b,h,cols[i],i+3,n,th)
    sundisc((36,700,235),20,1.5,"#FFF6E2","#FFE8C4");glowdisc((36,699,235),240,"#FFD9A0",.40,2.2);camera((0,-10,2),(0,60,7.5),lens=33);finish(OUT,.12,1.0,.7)
def rings():
    """The years of an old tree."""
    start(115,exposure=.35);world([(0,"#D8D2C8"),(1,"#A9AFBC")],.45)
    X,Y=np.meshgrid(np.linspace(-6,6,1300),np.linspace(-13,13,2600));cx,cy=2.0,4.2;dx=X-cx;dy=Y-cy;an=np.arctan2(dy,dx);r=np.hypot(dx*1.05,dy)*(1+.05*np.sin(an*2+.6)+.035*np.sin(an*3+2))+.22*fbm(X*.35,Y*.35,3)+.05*fbm(X*1.4,Y*1.4,5);rs=np.random.RandomState(7);ed=np.cumsum(rs.uniform(.07,.26,140));i=np.clip(np.searchsorted(ed,r),0,139);e0=np.concatenate([[0],ed]);w=(r-e0[i])/(e0[i+1]-e0[i]);late=w**3.2
    t=smooth(0,14,r);c1=over(np.broadcast_to(rgb("#9A5E34"),X.shape+(3,)),np.broadcast_to(rgb("#D9A66E"),X.shape+(3,)),smooth(3,11,r+.5*fbm(X*.3,Y*.3,9)));c2=c1*.42;col=over(c1,c2,late*.85);ray=np.clip(fbm(an*40,r*.35,11,3),0,1);col=col*(1+.12*fbm(X*7,Y*7,13,3)-.16*ray)[...,None]
    ck=np.zeros(X.shape)
    for a0,l0,wd in ((-2.05,7.5,.085),(.35,5.2,.06),(1.9,3.6,.05),(-.75,9.5,.05),(2.8,2.6,.04)):
        da=np.angle(np.exp(1j*(an-a0-.10*fbm(r*.8,r*0+a0,17))));ck=np.maximum(ck,(1-smooth(.5,1.0,np.abs(da)*r/(wd*np.clip(1-r/l0,0.02,1)+.004)))*(r<l0)*(r>.12))
    col=over(col,np.broadcast_to(rgb("#1E100A"),col.shape),ck);Z=-.20*ck-.035*late+.02*fbm(X*4,Y*4,19);ground("Rings",X,Y,Z,col,.42+.4*ck,painted("RingsM",coat=.12,spec=.4));light("AREA",(-10,9,6),(0,2,0),1900,3,"#FFD9AE");light("AREA",(8,-8,12),(0,-2,0),500,6,"#BFCBF0");camera((0,-2.5,34),(0,.1,0),lens=54);finish(OUT,.04,1.4,.5)
def clay_steps():
    """Warm walls, an arch and steps under a clear sky."""
    start(117,exposure=.38);sky([(0,"#CFE0EA"),(.2,"#A9CBE0"),(.5,"#6FA6CE"),(1,"#3E7DB4")],.85)
    def pl(n,c):return grain(mat(n,c,.95),.9,.20,.08,9)
    a=pl("A","#C9683F");b=pl("B","#DE9468");c=pl("C","#EDC39B");d=pl("D","#A94F2E")
    def box(w,dp,h,loc,m,rz=0):bpy.ops.mesh.primitive_cube_add(size=1,location=(loc[0],loc[1],loc[2]+h/2));o=bpy.context.object;o.scale=(w,dp,h);o.rotation_euler=(0,0,rz);o.data.materials.append(m);q=o.modifiers.new("b","BEVEL");q.width=.02;q.segments=2;return o
    bpy.ops.mesh.primitive_plane_add(size=200);bpy.context.object.data.materials.append(c)
    def archwall(w,h,hole,loc,m,t=1.0):
        hw,hh,hx=hole;pts=[(hx-hw,-.5),(hx-hw,hh)]+[(hx+hw*math.cos(q),hh+hw*math.sin(q)) for q in np.linspace(math.pi,0,48)][1:-1]+[(hx+hw,hh),(hx+hw,-.5)];o=flat("Arch",[[(-w/2,-.6),(w/2,-.6),(w/2,h),(-w/2,h)],pts[::-1]],t,.02,m,2);o.rotation_euler=(math.pi/2,0,0);o.location=loc
    archwall(9,9.5,(1.35,4.0,.7),(.4,9,0),b,1.4);box(4.6,5,13.5,(-5.2,12,0),a);box(3.4,8,7.2,(5.7,6.5,0),d);box(12,1,14,(2,17,0),c)
    for i in range(9):box(3.2,.62,.34*(i+1),(1.1,3.9+i*.62,0),c)
    box(1.1,7.5,1.2,(-1.3,5.4,0),a);bpy.ops.mesh.primitive_uv_sphere_add(segments=96,ring_count=48,radius=.62,location=(-3.0,3.6,.62));o=bpy.context.object;o.data.shade_smooth();o.data.materials.append(c)
    sun((-16,-15,19),4.8,"#FFDDB0",.010);camera((-1.0,-13,3.6),(.25,8,4.6),lens=37);finish(OUT,.04,1.5,.5)
def strata():
    """Layers of earth, cut like paper."""
    start(119,exposure=.40);world([(0,"#D8D3CF"),(1,"#AEB6C6")],.5)
    cs=["#F1E2CB","#E6C59A","#D99A62","#C2693C","#97452A","#6A3323","#55573E","#7F8560","#B4AE86","#3A3F33"];n=len(cs)
    for i,c in enumerate(cs):
        t=i/(n-1);x=np.linspace(-9,9,900);y=8.6-19*t+1.35*np.sin(x*.42+i*.9)+.75*np.sin(x*.95-i*1.7+1)+.5*fbm(x*.3+i*4,x*0+i,5);m=grain(mat(f"L{i}",c,.9),40,.12,.01,4);o=flat(f"Layer{i}",[[(a,b) for a,b in zip(x,y)]+[(9,-22),(-9,-22)]],.22,.035,m,3);o.location=(0,0,i*.62)
    bpy.ops.mesh.primitive_plane_add(size=60,location=(0,0,-.5));bpy.context.object.data.materials.append(mat("Back","#F7EEDF",.95));sun((-7,13,9),4.2,"#FFE4C0",.05);camera((0,-1.5,34),(0,0,0),lens=54);finish(OUT,.03,1.5,.5)

if __name__=="__main__":globals()[NAME]()
