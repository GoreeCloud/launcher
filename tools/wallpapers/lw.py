"""Launcher World: shared parts for the launcher's own wallpapers. Everything is built from the launcher icon:
the home, the sunset, the water and the floating app tiles. Runs in Blender 4.5 LTS (Cycles, processor only)."""
import bpy,math,random,sys
from mathutils import Vector,noise

def hexc(h,a=1.0):
    h=h.lstrip("#");v=[int(h[i:i+2],16)/255 for i in (0,2,4)]
    return tuple(x/12.92 if x<=.04045 else ((x+.055)/1.055)**2.4 for x in v)+(a,)
# The launcher icon's own colors.
C=dict(violet="#6D5BE8",rose="#F0719B",amber="#FFC36B",sun="#FFF1C4",hill="#5B3FA8",sea="#2BA6B8",deep="#0C4A73",
       night="#15204F",indigo="#3B2A8C",warm="#FFB35C",pink="#F2688F",pale="#EEF1FF",white="#FFFFFF",ink="#0A1030",cyan="#38D6E8",blue="#3B82F6")

def reset(w=360,h=800,spp=48,seed=1):
    bpy.ops.wm.read_factory_settings(use_empty=True);s=bpy.context.scene
    s.render.engine="CYCLES";s.cycles.device="CPU";s.cycles.samples=spp;s.cycles.use_adaptive_sampling=True;s.cycles.adaptive_threshold=.02
    s.cycles.use_denoising=True;s.cycles.denoiser="OPENIMAGEDENOISE";s.cycles.max_bounces=8;s.cycles.transparent_max_bounces=16;s.cycles.seed=seed
    s.cycles.caustics_reflective=False;s.cycles.caustics_refractive=False;s.cycles.sample_clamp_indirect=6
    s.render.resolution_x=w;s.render.resolution_y=h;s.render.resolution_percentage=100;s.render.image_settings.file_format="PNG"
    s.view_settings.view_transform="Khronos PBR Neutral";s.view_settings.look="None"
    random.seed(seed);return s

def mat(name,color="#FFFFFF",rough=.45,metal=0,emit=0,emitc=None,coat=0,trans=0,ior=1.45,sheen=0,sss=0,alpha=1):
    m=bpy.data.materials.new(name);m.use_nodes=True;b=m.node_tree.nodes["Principled BSDF"]
    b.inputs["Base Color"].default_value=hexc(color);b.inputs["Roughness"].default_value=rough;b.inputs["Metallic"].default_value=metal
    b.inputs["Coat Weight"].default_value=coat;b.inputs["Coat Roughness"].default_value=.08;b.inputs["Transmission Weight"].default_value=trans;b.inputs["IOR"].default_value=ior
    b.inputs["Sheen Weight"].default_value=sheen;b.inputs["Subsurface Weight"].default_value=sss;b.inputs["Alpha"].default_value=alpha
    if sss:b.inputs["Subsurface Radius"].default_value=(.6,.35,.3);b.inputs["Subsurface Scale"].default_value=.25
    if emit:b.inputs["Emission Color"].default_value=hexc(emitc or color);b.inputs["Emission Strength"].default_value=emit
    return m

def ramp(nt,stops,interp="EASE"):
    r=nt.nodes.new("ShaderNodeValToRGB");r.color_ramp.interpolation=interp;e=r.color_ramp.elements
    while len(e)>1:e.remove(e[-1])
    e[0].position=stops[0][0];e[0].color=hexc(stops[0][1])
    for p,c in stops[1:]:x=e.new(p);x.color=hexc(c)
    return r
def gradmat(name,stops,axis="Z",rough=.5,emit=0,coat=0,coord="Generated",sss=0,light=1.0):
    """A color that changes along an object, like the tiles and the sky of the icon."""
    m=mat(name,rough=rough,coat=coat,sss=sss);nt=m.node_tree;t=nt.nodes.new("ShaderNodeTexCoord");s=nt.nodes.new("ShaderNodeSeparateXYZ");r=ramp(nt,stops)
    nt.links.new(t.outputs[coord],s.inputs[0]);nt.links.new(s.outputs[axis],r.inputs[0]);b=nt.nodes["Principled BSDF"];nt.links.new(r.outputs[0],b.inputs["Base Color"])
    if emit:nt.links.new(r.outputs[0],b.inputs["Emission Color"]);b.inputs["Emission Strength"].default_value=emit
    return m

def sky(stops,strength=1.0,stars=0,starscale=420):
    """A sky painted by height above the horizon: 0 is the horizon, 1 is straight up."""
    w=bpy.data.worlds.new("Sky");bpy.context.scene.world=w;w.use_nodes=True;nt=w.node_tree;bg=nt.nodes["Background"]
    t=nt.nodes.new("ShaderNodeTexCoord");s=nt.nodes.new("ShaderNodeSeparateXYZ");r=ramp(nt,stops,"B_SPLINE")
    nt.links.new(t.outputs["Generated"],s.inputs[0]);nt.links.new(s.outputs["Z"],r.inputs[0]);out=r.outputs[0]
    if stars:
        v=nt.nodes.new("ShaderNodeTexVoronoi");v.inputs["Scale"].default_value=starscale;nt.links.new(t.outputs["Generated"],v.inputs["Vector"])
        k=nt.nodes.new("ShaderNodeMapRange");k.inputs[1].default_value=.0;k.inputs[2].default_value=.055;k.inputs[3].default_value=1;k.inputs[4].default_value=0;nt.links.new(v.outputs["Distance"],k.inputs[0])
        wn=nt.nodes.new("ShaderNodeTexWhiteNoise");nt.links.new(v.outputs["Color"],wn.inputs["Vector"]);p=nt.nodes.new("ShaderNodeMath");p.operation="POWER";p.inputs[1].default_value=9;nt.links.new(wn.outputs["Value"],p.inputs[0])
        up=nt.nodes.new("ShaderNodeMapRange");up.inputs[1].default_value=.05;up.inputs[2].default_value=.35;nt.links.new(s.outputs["Z"],up.inputs[0])
        a=nt.nodes.new("ShaderNodeMath");a.operation="MULTIPLY";nt.links.new(k.outputs[0],a.inputs[0]);nt.links.new(p.outputs[0],a.inputs[1])
        b2=nt.nodes.new("ShaderNodeMath");b2.operation="MULTIPLY";nt.links.new(a.outputs[0],b2.inputs[0]);nt.links.new(up.outputs[0],b2.inputs[1])
        g=nt.nodes.new("ShaderNodeMath");g.operation="MULTIPLY";g.inputs[1].default_value=stars;nt.links.new(b2.outputs[0],g.inputs[0])
        mx=nt.nodes.new("ShaderNodeMix");mx.data_type="RGBA";mx.blend_type="ADD";mx.inputs[0].default_value=1;nt.links.new(out,mx.inputs[6]);cb=nt.nodes.new("ShaderNodeCombineColor")
        for i in range(3):nt.links.new(g.outputs[0],cb.inputs[i])
        nt.links.new(cb.outputs[0],mx.inputs[7]);out=mx.outputs[2]
    nt.links.new(out,bg.inputs[0]);bg.inputs[1].default_value=strength;return w

def camera(loc,look,lens=50,fstop=None,focus=None,shift=0):
    c=bpy.data.cameras.new("Cam");o=bpy.data.objects.new("Cam",c);bpy.context.collection.objects.link(o);o.location=loc
    o.rotation_euler=(Vector(look)-Vector(loc)).to_track_quat("-Z","Y").to_euler();c.lens=lens;c.sensor_fit="VERTICAL";c.sensor_height=36;c.clip_end=5000;c.shift_y=shift
    if fstop:c.dof.use_dof=True;c.dof.aperture_fstop=fstop;c.dof.focus_distance=focus or (Vector(look)-Vector(loc)).length
    bpy.context.scene.camera=o;return o
def light(kind,loc,look=(0,0,0),power=500,size=4,color="#FFFFFF",angle=None):
    l=bpy.data.lights.new(kind,kind);l.energy=power;l.color=hexc(color)[:3]
    if kind=="AREA":l.size=size
    if kind=="SUN":l.angle=angle if angle is not None else .05
    if kind=="POINT":l.shadow_soft_size=size
    o=bpy.data.objects.new(kind,l);o.location=loc;o.rotation_euler=(Vector(look)-Vector(loc)).to_track_quat("-Z","Y").to_euler();bpy.context.collection.objects.link(o);o.visible_camera=False;return o

# ---------- shapes ----------
def fillet(points,radius,steps=14):
    """Round the corners of a polygon. radius may be one number or one for each corner."""
    n=len(points);out=[]
    for i,p in enumerate(points):
        r=radius[i] if hasattr(radius,"__len__") else radius
        p=Vector(p);a=(Vector(points[i-1])-p);b=(Vector(points[(i+1)%n])-p);la,lb=a.length,b.length;a.normalize();b.normalize()
        ang=math.acos(max(-1,min(1,a.dot(b))));d=min(r/math.tan(ang/2),la*.49,lb*.49);r2=d*math.tan(ang/2)
        c=p+(a+b).normalized()*(r2/math.sin(ang/2));s,e=p+a*d-c,p+b*d-c;t=math.atan2(s.y,s.x);u=math.atan2(e.y,e.x)-t
        while u>math.pi:u-=2*math.pi
        while u<-math.pi:u+=2*math.pi
        out+=[(c.x+r2*math.cos(t+u*k/steps),c.y+r2*math.sin(t+u*k/steps)) for k in range(steps+1)]
    return out
def flat(name,outlines,depth,bevel,material,res=5):
    """A 2D outline (the second one is a hole) made solid with a soft edge; stands in the XZ plane."""
    cu=bpy.data.curves.new(name,"CURVE");cu.dimensions="2D";cu.fill_mode="BOTH";cu.extrude=depth/2-bevel;cu.bevel_depth=bevel;cu.bevel_resolution=res;cu.offset=-bevel;cu.resolution_u=1
    for pts in outlines:
        sp=cu.splines.new("POLY");sp.points.add(len(pts)-1);sp.use_cyclic_u=True
        for q,(x,y) in zip(sp.points,pts):q.co=(x,y,0,1)
    o=bpy.data.objects.new(name,cu);bpy.context.collection.objects.link(o);o.data.materials.append(material)
    dg=bpy.context.evaluated_depsgraph_get();me=bpy.data.meshes.new_from_object(o.evaluated_get(dg));bpy.data.objects.remove(o)
    ob=bpy.data.objects.new(name,me);bpy.context.collection.objects.link(ob);me.validate();me.shade_smooth();ob.cycles.shadow_terminator_offset=.3;ob.cycles.shadow_terminator_geometry_offset=.3
    if not me.materials:me.materials.append(material)
    m=ob.modifiers.new("n","WEIGHTED_NORMAL");m.keep_sharp=True
    return ob
# The home of the icon, in units where its width is 2: walls, eaves and roof as drawn there.
HOME=[(-1,-1.0),(1,-1.0),(1,.34),(0,1.12),(-1,.34)];HOMER=[.30,.30,.16,.18,.16]
def homeline(scale=1,inset=0):
    pts=[Vector(p) for p in HOME]
    if inset:
        out=[];n=len(pts)
        for i in range(n):
            a=(pts[i]-pts[i-1]).normalized();b=(pts[(i+1)%n]-pts[i]).normalized();na=Vector((-a.y,a.x));nb=Vector((-b.y,b.x));k=(na+nb).normalized();out.append(pts[i]+k*(inset/max(.2,k.dot(na))))
        pts=out
    return [(x*scale,y*scale) for x,y in fillet(pts,[max(.04,r-inset*.9) for r in HOMER])]
def homeframe(scale=1,line=.14,depth=.3,material=None,name="Home"):
    o=flat(name,[homeline(scale),homeline(scale,line)[::-1]],depth*scale,.045*scale,material);o.rotation_euler=(math.pi/2,0,0);return o
def homesolid(scale=1,depth=1,material=None,inset=0,name="HomeSolid",bevel=.05):
    o=flat(name,[homeline(scale,inset)],depth*scale,bevel*scale,material);o.rotation_euler=(math.pi/2,0,0);return o
def squircle(w,r=.30,steps=16):
    h=w/2;return fillet([(-h,-h),(h,-h),(h,h),(-h,h)],r*w,steps)
def tile(size=1,thick=.32,material=None,loc=(0,0,0),rot=(0,0,0),r=.30,name="Tile",bevel=.24):
    """An app tile, lying flat."""
    o=flat(name,[squircle(size,r)],thick*size,min(bevel*thick,thick*.48)*size,material,6);o.location=loc;o.rotation_euler=rot;return o

TILES=dict(amber=[(0,"#E8862F"),(.45,"#FFAE55"),(1,"#FFD884")],rose=[(0,"#B03562"),(.45,"#F25A86"),(1,"#FFA6BD")],pale=[(0,"#98A2D6"),(.45,"#DDE3FF"),(1,"#FFFFFF")],
           violet=[(0,"#3B2A8C"),(.45,"#6D5BE8"),(1,"#A79BFF")],teal=[(0,"#0C5A73"),(.45,"#2BA6B8"),(1,"#7FE3EA")],night=[(0,"#0B1233"),(.5,"#1B2A66"),(1,"#3A4FA3")])
def tilemat(kind,rough=.32,coat=.5,emit=0,sss=.12):
    n="tile-"+kind+str(emit);return bpy.data.materials.get(n) or gradmat(n,TILES[kind],"Z",rough,emit,coat,sss=sss)

def water(size=600,loc=(0,0,0),color="#0E6E8C",rough=.04,scale=1.0,height=.12,detail=4,stretch=(1,1),far=60):
    """Calm water. Ripples fade with distance so the horizon stays quiet."""
    bpy.ops.mesh.primitive_plane_add(size=size,location=loc);o=bpy.context.object;m=mat("Water",color,rough,ior=1.33);nt=m.node_tree;b=nt.nodes["Principled BSDF"]
    b.inputs["Specular IOR Level"].default_value=.9
    t=nt.nodes.new("ShaderNodeTexCoord");mp=nt.nodes.new("ShaderNodeMapping");mp.inputs["Scale"].default_value=(stretch[0]*scale,stretch[1]*scale,1);nt.links.new(t.outputs["Object"],mp.inputs[0])
    n=nt.nodes.new("ShaderNodeTexNoise");n.inputs["Scale"].default_value=1.0;n.inputs["Detail"].default_value=detail;n.inputs["Roughness"].default_value=.42;n.inputs["Distortion"].default_value=.6;nt.links.new(mp.outputs[0],n.inputs["Vector"])
    cd=nt.nodes.new("ShaderNodeCameraData");mr=nt.nodes.new("ShaderNodeMapRange");mr.inputs[1].default_value=4;mr.inputs[2].default_value=far;mr.inputs[3].default_value=1;mr.inputs[4].default_value=.08;nt.links.new(cd.outputs["View Distance"],mr.inputs[0])
    bu=nt.nodes.new("ShaderNodeBump");bu.inputs["Distance"].default_value=height;nt.links.new(n.outputs["Fac"],bu.inputs["Height"]);nt.links.new(mr.outputs[0],bu.inputs["Strength"]);nt.links.new(bu.outputs[0],b.inputs["Normal"])
    o.data.materials.append(m);return o

def ridge(y,base,height,color,top=None,seed=0,width=400,rough=1.0,freq=.02,peak=1.7,steps=520,haze=1.0,bottom=-30):
    """A range of hills as a soft painted layer, lighter at its foot like the mist in the icon."""
    pts=[]
    for i in range(steps+1):
        x=-width/2+width*i/steps;v=0;a=1;f=freq;s=0
        for k in range(6):v+=a*noise.noise(Vector((x*f+seed*17.3,seed*3.1+k*9,0)));s+=a;a*=.5*rough;f*=2.03
        pts.append((x,base+height*max(0,(v/s*.9+.5))**peak))
    vs=[(x,y,z) for x,z in pts]+[(x,y,bottom) for x,_ in pts];n=len(pts);fs=[(i,i+1,n+i+1,n+i) for i in range(n-1)]
    me=bpy.data.meshes.new("Ridge");me.from_pydata(vs,[],fs);o=bpy.data.objects.new("Ridge",me);bpy.context.collection.objects.link(o)
    m=bpy.data.materials.new("Ridge");m.use_nodes=True;nt=m.node_tree;nt.nodes.clear();out=nt.nodes.new("ShaderNodeOutputMaterial");e=nt.nodes.new("ShaderNodeEmission")
    g=nt.nodes.new("ShaderNodeNewGeometry");sp=nt.nodes.new("ShaderNodeSeparateXYZ");mr=nt.nodes.new("ShaderNodeMapRange");mr.inputs[1].default_value=base;mr.inputs[2].default_value=base+height*.75
    nt.links.new(g.outputs["Position"],sp.inputs[0]);nt.links.new(sp.outputs["Z"],mr.inputs[0]);r=ramp(nt,[(0,color),(1,top or color)],"EASE");nt.links.new(mr.outputs[0],r.inputs[0]);nt.links.new(r.outputs[0],e.inputs[0]);e.inputs[1].default_value=haze;nt.links.new(e.outputs[0],out.inputs[0])
    me.materials.append(m);return o

def sundisc(loc,radius,strength=6,top="#FFF9E6",low="#FFD98A"):
    bpy.ops.mesh.primitive_circle_add(vertices=160,radius=radius,fill_type="NGON",location=loc,rotation=(math.pi/2,0,0));o=bpy.context.object
    m=bpy.data.materials.new("Sun");m.use_nodes=True;nt=m.node_tree;nt.nodes.clear();out=nt.nodes.new("ShaderNodeOutputMaterial");e=nt.nodes.new("ShaderNodeEmission");t=nt.nodes.new("ShaderNodeTexCoord");s=nt.nodes.new("ShaderNodeSeparateXYZ")
    r=ramp(nt,[(0,low),(1,top)]);nt.links.new(t.outputs["Generated"],s.inputs[0]);nt.links.new(s.outputs["Y"],r.inputs[0]);nt.links.new(r.outputs[0],e.inputs[0]);e.inputs[1].default_value=strength;nt.links.new(e.outputs[0],out.inputs[0]);o.data.materials.append(m);return o
def glowdisc(loc,radius,color,strength=1.0,power=2.2,rot=(math.pi/2,0,0)):
    """Soft light around something bright, painted on a see-through disc."""
    bpy.ops.mesh.primitive_plane_add(size=2*radius,location=loc,rotation=rot);o=bpy.context.object
    m=bpy.data.materials.new("Glow");m.use_nodes=True;nt=m.node_tree;nt.nodes.clear();out=nt.nodes.new("ShaderNodeOutputMaterial");e=nt.nodes.new("ShaderNodeEmission");tr=nt.nodes.new("ShaderNodeBsdfTransparent");ad=nt.nodes.new("ShaderNodeAddShader")
    t=nt.nodes.new("ShaderNodeTexCoord");g=nt.nodes.new("ShaderNodeTexGradient");g.gradient_type="SPHERICAL";mp=nt.nodes.new("ShaderNodeMapping");mp.inputs["Scale"].default_value=(1/radius,1/radius,1);nt.links.new(t.outputs["Object"],mp.inputs[0]);nt.links.new(mp.outputs[0],g.inputs[0])
    p=nt.nodes.new("ShaderNodeMath");p.operation="POWER";p.inputs[1].default_value=power;nt.links.new(g.outputs["Fac"],p.inputs[0]);k=nt.nodes.new("ShaderNodeMath");k.operation="MULTIPLY";k.inputs[1].default_value=strength;nt.links.new(p.outputs[0],k.inputs[0])
    e.inputs[0].default_value=hexc(color);nt.links.new(k.outputs[0],e.inputs[1]);nt.links.new(e.outputs[0],ad.inputs[0]);nt.links.new(tr.outputs[0],ad.inputs[1]);nt.links.new(ad.outputs[0],out.inputs[0]);o.data.materials.append(m)
    o.visible_shadow=False;o.visible_diffuse=False;return o

def puffs(name,balls,material,voxel=.12,soft=8,bump=0,loc=(0,0,0)):
    """A cloud: many balls melted into one soft shape."""
    bpy.ops.object.select_all(action="DESELECT");obs=[]
    for x,y,z,r in balls:
        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=3,radius=r,location=(x,y,z));obs.append(bpy.context.object)
    for o in obs:o.select_set(True)
    bpy.context.view_layer.objects.active=obs[0];bpy.ops.object.join();o=bpy.context.object;o.name=name
    bpy.ops.object.transform_apply(location=True)
    m=o.modifiers.new("r","REMESH");m.mode="VOXEL";m.voxel_size=voxel;m.use_smooth_shade=True;k=o.modifiers.new("s","SMOOTH");k.factor=.8;k.iterations=soft
    if bump:
        t=bpy.data.textures.new("c","CLOUDS");t.noise_scale=bump*4;d=o.modifiers.new("d","DISPLACE");d.texture=t;d.strength=bump;d.mid_level=.5
    o.data.materials.clear();o.data.materials.append(material);o.location=loc;return o
def cloudbank(n,xr,yr,z,rr,seed,flat_=.45):
    """Balls for a wide, flat-bottomed bank of cloud."""
    rnd=random.Random(seed);b=[]
    for _ in range(n):
        x=rnd.uniform(*xr);y=rnd.uniform(*yr);r=rnd.uniform(*rr);b.append((x,y,z+r*flat_*rnd.uniform(-.3,1),r))
    return b
def cloudmat(name="Cloud",color="#FFF4F4",emit=.0,emitc="#C9B8FF"):
    return mat(name,color,.9,sss=.35,emit=emit,emitc=emitc)
def house(scale,body,roofc,window,loc=(0,0,0),rot=0,depth=1.5):
    """The home of the icon as a small building with a lit window and door."""
    e=bpy.data.objects.new("House",None);bpy.context.collection.objects.link(e);parts=[]
    b=homesolid(1,depth,body,inset=.10,bevel=.03);parts.append(b)
    # The white outline of the icon becomes the roof and walls that stand out in front.
    f=homeframe(1,.13,depth*1.16,roofc);parts.append(f)
    w=flat("Window",[squircle(.42,.26)],.05,.01,window,2);w.rotation_euler=(math.pi/2,0,0);w.location=(0,-depth/2-.015,.18);parts.append(w)
    d=flat("Door",[fillet([(-.19,-.88),(.19,-.88),(.19,-.30),(-.19,-.30)],[.02,.02,.16,.16])],.05,.01,window,2);d.rotation_euler=(math.pi/2,0,0);d.location=(0,-depth/2-.015,0);parts.append(d)
    for o in parts:o.parent=e
    e.scale=(scale,)*3;e.location=(loc[0],loc[1],loc[2]+scale);e.rotation_euler=(0,0,rot);return e
def tree(x,y,z,h,material,trunk):
    bpy.ops.mesh.primitive_cylinder_add(vertices=10,radius=h*.05,depth=h*.4,location=(x,y,z+h*.2));bpy.context.object.data.materials.append(trunk)
    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=3,radius=h*.32,location=(x,y,z+h*.62));o=bpy.context.object;o.scale=(1,1,1.25);o.data.materials.append(material);o.data.shade_smooth()
def hillmesh(y0,y1,width,amp,base,color,seed,rough=.95,nx=160,ny=60,f=.05,top=None):
    """Rolling ground with real light and shadow."""
    vs=[];zf=lambda x,y:base+amp*(noise.noise(Vector((x*f+seed*9,y*f,seed)))+.35*noise.noise(Vector((x*f*2.3+seed,y*f*2.3,seed+5))))
    for j in range(ny+1):
        for i in range(nx+1):x=-width/2+width*i/nx;y=y0+(y1-y0)*j/ny;vs.append((x,y,zf(x,y)))
    fs=[(j*(nx+1)+i,j*(nx+1)+i+1,(j+1)*(nx+1)+i+1,(j+1)*(nx+1)+i) for j in range(ny) for i in range(nx)]
    me=bpy.data.meshes.new("Hill");me.from_pydata(vs,[],fs);o=bpy.data.objects.new("Hill",me);bpy.context.collection.objects.link(o);me.shade_smooth();me.materials.append(gradmat("Hill"+str(seed),[(0,color),(1,top or color)],"Z",rough));return zf
def finish(path,bloom=.0,threshold=1.0,size=.6,vignette=.0):
    s=bpy.context.scene
    if bloom:
        s.use_nodes=True;nt=s.node_tree;nt.nodes.clear();rl=nt.nodes.new("CompositorNodeRLayers");g=nt.nodes.new("CompositorNodeGlare");g.glare_type="BLOOM";g.quality="HIGH"
        g.inputs["Threshold"].default_value=threshold;g.inputs["Strength"].default_value=bloom;g.inputs["Size"].default_value=size
        c=nt.nodes.new("CompositorNodeComposite");nt.links.new(rl.outputs[0],g.inputs[0]);nt.links.new(g.outputs[0],c.inputs[0])
    s.render.filepath=path;bpy.ops.render.render(write_still=True)
