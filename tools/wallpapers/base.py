"""Shared parts of the wallpapers: scene, materials and surfaces made from numbers."""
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
def wood(name,dark,light_,scale=1.0,rough=.42,coat=.15,rot=0):
    m=mat(name,dark,rough,coat=coat);nt,N,L,b=nodes(m);t=N("ShaderNodeTexCoord");mp=N("ShaderNodeMapping");mp.inputs["Scale"].default_value=(1.5*scale,.085*scale,1);mp.inputs["Rotation"].default_value=(0,0,rot);L(t.outputs["Object"],mp.inputs[0])
    n=N("ShaderNodeTexNoise");n.inputs["Scale"].default_value=1.0;n.inputs["Detail"].default_value=7;n.inputs["Roughness"].default_value=.58;n.inputs["Distortion"].default_value=.7;L(mp.outputs[0],n.inputs["Vector"])
    mp2=N("ShaderNodeMapping");mp2.inputs["Scale"].default_value=(26*scale,.55*scale,1);mp2.inputs["Rotation"].default_value=(0,0,rot);L(t.outputs["Object"],mp2.inputs[0]);f=N("ShaderNodeTexNoise");f.inputs["Scale"].default_value=1;f.inputs["Detail"].default_value=4;L(mp2.outputs[0],f.inputs["Vector"])
    ad=N("ShaderNodeMath");ad.operation="MULTIPLY_ADD";ad.inputs[1].default_value=.32;L(f.outputs["Fac"],ad.inputs[0]);L(n.outputs["Fac"],ad.inputs[2]);r=ramp(nt,[(0,dark),(.50,dark),(.66,mix(dark,light_,.55)),(.86,light_),(1,mix(dark,light_,.7))],"LINEAR");L(ad.outputs[0],r.inputs[0]);L(r.outputs[0],b.inputs["Base Color"])
    bu=N("ShaderNodeBump");bu.inputs["Strength"].default_value=.10;bu.inputs["Distance"].default_value=.01;L(f.outputs["Fac"],bu.inputs["Height"]);L(bu.outputs[0],b.inputs["Normal"]);return m
