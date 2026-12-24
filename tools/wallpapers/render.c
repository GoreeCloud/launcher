#include "scene.h"
/* Every scene maps (x,y) with x in -.5...5 and y up in units of the width, to linear light. */
/* ---- cloth ---- */
static float clothA(float x,float y){float a=.62f*x+.78f*y;float w=.55f*sinf(1.7f*y+1.1f)+.35f*sinf(2.9f*x-1.3f*y)+.9f*fbm2(x*1.1f+3,y*.9f,3);
 float t=a*5.2f+w*2.6f;float f=sinf(t)+.42f*sinf(2.05f*t+1.3f+1.7f*n2(x*1.3f,y*1.3f))+.13f*sinf(4.3f*t+2.1f*w);return f*.115f;}
static float clothB(float x,float y){float a=.93f*x-.36f*y;float w=.8f*sinf(1.15f*y+.4f)+.5f*sinf(1.9f*y+2.7f*x)+.7f*fbm2(x*.8f+11,y*.6f,3);
 float t=a*4.1f+w*2.2f;float s=sinf(t);float f=s*fabsf(s)*.9f+.33f*sinf(2.3f*t+w*3)+.08f*sinf(5.1f*t+4*w);return f*.13f;}
static v3 cloth(float x,float y,float(*h)(float,float),const v3*c,int nc,v3 spec,v3 rim,float gloss){
 float e=.0022f;float hc=h(x,y),hx=h(x+e,y)-hc,hy=h(x,y+e)-hc;v3 n=norm(V3(-hx/e,-hy/e,1));v3 l=norm(V3(-.55f,.62f,.62f)),l2=norm(V3(.8f,-.25f,.35f)),v=V3(0,0,1);
 float d=sat(dot(n,l)),d2=sat(dot(n,l2));v3 hv=norm(add(l,v));float s=powf(sat(dot(n,hv)),gloss),s2=powf(sat(dot(n,norm(add(l2,v)))),gloss*.6f);
 float occ=ss(-.17f,.12f,hc);v3 b=pal(c,nc,.5f+.36f*y+.25f*x+.9f*hc);
 v3 o=mul(b,.10f+.95f*d*(.35f+.65f*occ));o=add(o,mulv(rim,mul(b,.55f*d2)));o=add(o,mul(spec,s*.42f*occ));o=add(o,mul(rim,s2*.16f));
 float fres=powf(1-sat(n.z),2.2f);return add(o,mul(rim,.22f*fres));}
static v3 silk(float x,float y,rng*r){v3 c[]={H(0x5b1f4e),H(0xb83e62),H(0xf0876a),H(0xffc79a),H(0xf7a8a8)};return cloth(x,y,clothA,c,5,V3(1,.86f,.74f),V3(1,.55f,.62f),26);}
static v3 graphite(float x,float y,rng*r){v3 c[]={H(0x0c1016),H(0x1b2530),H(0x2f3f50),H(0x3e5468),H(0x1a232e)};return cloth(x,y,clothB,c,5,V3(.70f,.82f,.95f),V3(.28f,.55f,.85f),34);}
/* ---- dunes ---- */
static float duneH(float x,float z){float w=1.5f*fbm2(x*.16f+4,z*.10f+1,3);float u=z*.17f+.55f*sinf(x*.27f+z*.06f+.8f)+w;float f=fr(u);float k=.72f;float a=f<k?f/k:(1-f)/(1-k);a=a*a*(3-2*a)*.55f+a*.45f;
 float amp=1.25f+1.5f*n2(floorf(u)*3.1f+x*.08f,2.7f);return a*amp+.34f*fbm2(x*.4f,z*.4f,3)+.16f*sinf(x*.9f+z*.7f+2*fbm2(x*.3f,z*.3f,2));}
static v3 dunes(float x,float y,rng*r){v3 ro=V3(-1.2f,3.75f,0),rd=norm(V3(x*.80f,y*.80f-.30f,1));v3 l=norm(V3(-.90f,.235f,.50f));
 v3 top=H(0x24476f),mid=H(0xe58f6d),low=H(0xffd9a0);float h=rd.y;v3 sky=mix(low,mid,ss(-.02f,.17f,h));sky=mix(sky,top,ss(.10f,.62f,h));float g=powf(sat(dot(rd,l)),7);sky=add(sky,mul(V3(1,.62f,.30f),g*.75f));
 float t=.6f,dt;int hit=0;for(int i=0;i<420&&t<90;i++){v3 p=add(ro,mul(rd,t));float d=p.y-duneH(p.x,p.z);if(d<.0008f*t){hit=1;break;}dt=fmaxf(d*.36f,.002f*t);t+=dt;}
 if(!hit)return sky;v3 p=add(ro,mul(rd,t));float e=.004f*t+.002f;v3 n=norm(V3(duneH(p.x-e,p.z)-duneH(p.x+e,p.z),2*e,duneH(p.x,p.z-e)-duneH(p.x,p.z+e)));
 float rp=sinf((p.x*.8f+p.z*1.5f+1.6f*fbm2(p.x*.7f,p.z*.7f,3))*26.f)*exp2f(-t*.17f);n=norm(add(n,V3(.13f*rp,0,.20f*rp)));
 float sh=1;float s=.06f;for(int i=0;i<60;i++){v3 q=add(p,mul(l,s));float d=q.y-duneH(q.x,q.z);sh=fminf(sh,12*d/s);if(sh<0)break;s+=fmaxf(d*.6f,.05f);if(s>14)break;}sh=ss(0,1,sat(sh));
 float d=sat(dot(n,l));v3 sand=mix(H(0xc26a3c),H(0xe39a5c),fbm2(p.x*.5f,p.z*.5f,3));v3 o=mulv(sand,add(mul(V3(3.1f,1.85f,.98f),d*sh),mul(V3(.17f,.17f,.36f),.55f+.45f*n.y)));
 o=add(o,mulv(sand,mul(V3(1,.5f,.3f),.10f*sat(dot(n,norm(V3(.6f,.2f,-.4f)))))));float f=1-expf(-t*t*.00075f);v3 haze=mix(H(0xf3b083),low,sat(dot(rd,l)));return mix(o,haze,sat(f));}
/* ---- ridges ---- */
static float rdg(float x,int o,int s){float v=0,a=.5f,f=1;for(int i=0;i<o;i++){float n=n2(x*f+s*17.3f+i*9.1f,s*3.7f+i*1.9f);n=1-fabsf(2*n-1);v+=a*n*n;a*=.52f;f*=2.03f;}return v;}
static v3 ridges(float x,float y,v3 s0,v3 s1,v3 s2,v3 far,v3 near,v3 fog,v2 sun,v3 sunc,int seed,float sunr){
 v3 c=mix(s2,s1,ss(-.25f,.34f,y));c=mix(c,s0,ss(.18f,1.05f,y));float d=hypotf(x-sun.x,y-sun.y);c=add(c,mul(sunc,.55f*expf(-d*4.2f)+.20f*expf(-d*1.5f)));
 c=mix(c,mul(sunc,1.5f),ss(sunr+.0025f,sunr-.0025f,d));float cl=fbm2(x*1.6f+3,y*7.5f+seed,5);c=mix(c,mix(s2,sunc,.35f),.38f*ss(.50f,.78f,cl)*ss(.95f,.1f,y)*ss(sunr*.8f,sunr*1.5f,d));
 int L=8;for(int i=0;i<L;i++){float t=i/(float)(L-1);float base=.10f-1.02f*powf(t,1.12f);float amp=mixf(.42f,.36f,t);float fq=mixf(1.5f,1.15f,t);
  float hgt=base+amp*(rdg(x*fq+i*3.77f,i<5?7:5,seed+i*5)-.34f);if(i>=5){float tr=0;float fx=x*mixf(120,46,(i-5)/2.f);float k=floorf(fx);for(int j=-1;j<=1;j++){float ph=hi((int)k+j,i,seed),hh=(.35f+.65f*hi((int)k+j,i,seed+9));float dx=fabsf(fx-(k+j+.5f+.4f*(ph-.5f)));float sp=hh*(1-dx*1.45f);sp+=.05f*sinf(sp*60)*(dx<.6f);tr=fmaxf(tr,sp);}hgt+=tr*mixf(.022f,.062f,(i-5)/2.f);}
  float a=ss(-.0012f,.0012f,hgt-y);if(a<=0)continue;v3 m=mix(far,near,powf(t,.85f));float depth=hgt-y;float e=.004f;float sl=(rdg((x+e)*fq+i*3.77f,5,seed+i*5)-rdg((x-e)*fq+i*3.77f,5,seed+i*5));
  float tex=fbm2(x*26+i*5,y*20+i*9,4);if(i<5){float lit=sat(.5f-sl*22*(sun.x>x?-1:1));m=mix(m,mix(m,sunc,.42f),lit*.55f*ss(.42f,.60f,tex)*expf(-depth*7));}
  float fg=(1-expf(-depth*mixf(4.4f,2.2f,t)))*mixf(.80f,.05f,powf(t,.95f));fg*=.70f+.55f*fbm2(x*1.5f+i*3.1f,depth*3.5f+x*.4f+i*3,4);m=mix(m,mix(fog,sunc,.30f*expf(-hypotf(x-sun.x,.5f*(y-sun.y))*3)),sat(fg));c=mix(c,m,a);}
 return c;}
static v3 alpine(float x,float y,rng*r){return ridges(x,y,H(0x26468a),H(0xb58bb8),H(0xffb58a),H(0x6f7fc0),H(0x0c1a33),H(0xf2b7a6),V2(.15f,.33f),H(0xffd29a),4,.043f);}
/* ---- aurora ---- */
static v3 auroraSky(float x,float y){v3 c=mix(H(0x0d2f45),H(0x040a1c),ss(-.15f,.95f,y));float k=0;
 for(int i=0;i<3;i++){float sc=i==0?260:i==1?150:80;float gx=floorf(x*sc),gy=floorf(y*sc);float h=hi((int)gx,(int)gy,77+i);if(h>(i==2?.992f:.990f)){float cx=(gx+.2f+.6f*hi((int)gx,(int)gy,5))/sc,cy=(gy+.2f+.6f*hi((int)gx,(int)gy,6))/sc;float d=hypotf(x-cx,y-cy)*sc;k+=expf(-d*d*26)*(.25f+1.2f*hi((int)gx,(int)gy,8));}}
 c=add(c,mul(V3(.8f,.9f,1),k*ss(-.05f,.35f,y)));
 for(int i=0;i<44;i++){float z=i/44.f;float px=x*(1.0f+z*1.5f);float curve=.10f+.30f*(px*.55f)+.13f*sinf(px*2.6f+1.9f+z*1.5f)+.055f*sinf(px*6.1f-z*3.1f)+.52f*z*z+.16f*(fbm2(px*2.2f+z*2.2f,z*2,4)-.45f);float h=y-curve;if(h<-.03f)continue;
  float ray=.35f+.65f*powf(fbm2(px*17+z*31,z*9+.15f*h,4)*1.7f,2.2f);float I=ss(-.03f,.012f,h)*expf(-h*mixf(3.4f,5.2f,z))*ray*(.35f+.65f*n2(px*1.7f+3,z*5));
  v3 col=mix(H(0x35f0a0),H(0x2bb5d8),ss(.03f,.24f,h));col=mix(col,H(0xa04fe0),ss(.16f,.46f,h));c=add(c,mul(col,I*.066f));}
 return c;}
static v3 aurora(float x,float y,rng*r){float hz=-.40f;int water=y<hz;float yy=y;float xx=x;if(water){float d=hz-y;float w=fbm2(x*(26-12*d),y*85/(1+2.0f*d),3)-.45f;yy=hz+d*1.02f+w*.10f*(.25f+d);xx=x+w*.035f*d;}
 v3 c=auroraSky(xx,yy);float m1=hz+.07f+.40f*(rdg(xx*1.05f+2.35f,7,31)-.22f),m2=hz+.018f+.15f*(rdg(xx*2.0f+7,6,12)-.16f);
 float a=ss(-.0015f,.0015f,m1-yy);if(a>0){float e=.004f;float sl=rdg((xx+e)*1.05f+2.35f,5,31)-rdg((xx-e)*1.05f+2.35f,5,31);float sn=ss(.40f,.60f,fbm2(xx*11+yy*13,yy*17-xx*6,6)+.50f*(yy-hz)+sl*1.2f);float gy=yy-hz;float rl=fbm2(xx*9+gy*7,gy*11-xx*3,5)-fbm2((xx+.012f)*9+gy*7,gy*11-(xx+.012f)*3,5);float shd=sat(.38f-sl*4+rl*7);v3 m=mix(H(0x07131f),mix(H(0x16394a),H(0x6fb7ad),shd),sn*.62f);m=mix(m,H(0x14465a),.55f*ss(.14f,0,yy-hz));c=mix(c,m,a);}
 a=ss(-.0015f,.0015f,m2-yy);c=mix(c,mix(H(0x020810),H(0x0b2c38),ss(.05f,0,yy-hz)*.7f),a);
 if(water){float d=hz-y;c=mul(c,.66f*expf(-d*.42f)+.10f);c=add(c,mul(H(0x0a2b3a),.10f));}
 float fogb=expf(-fabsf(y-hz)*38);return add(c,mul(H(0x2f9d93),fogb*.17f));}
/* ---- ocean ---- */
static float wave(float x,float z,int o){float h=0,a=.21f,f=.36f,dx=.8f,dz=.6f;for(int i=0;i<o;i++){float ph=(x*dx+z*dz)*f+1.9f*n2(x*f*.5f+i*7,z*f*.5f);float s=.5f+.5f*sinf(ph);s=1-powf(1-s,.72f);h+=a*1.7f*s;a*=.50f;f*=1.78f;float t=dx*.55f-dz*.835f;dz=dx*.835f+dz*.55f;dx=t;}return h;}
static v3 seaSky(v3 d){float h=d.y;v3 l=norm(V3(.10f,.085f,1));v3 c=mix(H(0xffb27a),H(0xd9708a),ss(0,.20f,h));c=mix(c,H(0x4c4f93),ss(.12f,.50f,h));c=mix(c,H(0x161d4e),ss(.38f,1.0f,h));
 float m=sat(dot(d,l));c=add(c,mul(V3(1,.55f,.25f),powf(m,28)*.8f+powf(m,6)*.16f));c=add(c,mul(V3(1.6f,1.15f,.7f),ss(.99915f,.99945f,m)));
 float cl=fbm2(d.x/(fabsf(d.y)+.10f)*1.1f+5,1.6f/(fabsf(d.y)+.10f),5);return mix(c,mix(H(0xff9d84),H(0x8a5a9a),ss(.05f,.4f,h)),.55f*ss(.46f,.74f,cl)*ss(.02f,.10f,h)*ss(.75f,.3f,h));}
static v3 ocean(float x,float y,rng*r){v3 ro=V3(0,1.75f,0),rd=norm(V3(x*.95f,y*.95f+.05f,1.15f));if(rd.y>-.001f)return seaSky(V3(rd.x,fmaxf(rd.y,0),rd.z));
 float t=(1.75f-.75f)/-rd.y;for(int i=0;i<90;i++){v3 p=add(ro,mul(rd,t));float d=p.y-wave(p.x,p.z,4);if(d<.0006f*t)break;t+=d*.5f;if(t>260)break;}
 if(t>260)t=260;v3 p=add(ro,mul(rd,t));float e=.0016f*t+.003f;int o=t<9?10:t<30?8:6;v3 n=norm(V3(wave(p.x-e,p.z,o)-wave(p.x+e,p.z,o),2*e,wave(p.x,p.z-e,o)-wave(p.x,p.z+e,o)));n=norm(mix(n,V3(0,1,0),ss(8,120,t)*.82f));
 float f=.02f+.98f*powf(1-sat(-dot(rd,n)),5);v3 rf=reflectv(rd,n);rf.y=fabsf(rf.y);v3 c=mul(seaSky(norm(rf)),1);v3 deep=mix(H(0x0b1c44),H(0x1c6f86),sat(p.y*.85f));v3 l=norm(V3(.10f,.12f,1));
 deep=add(deep,mul(H(0x2ba3a0),.40f*powf(sat(p.y*1.4f),2)*sat(dot(l,rd))));v3 q=mix(deep,c,sat(f*1.05f));float s=powf(sat(dot(rf,l)),240);q=add(q,mul(V3(1.5f,1,.6f),s*1.6f));return mix(q,H(0xf39d7c),1-expf(-t*.0045f));}
/* ---- bloom ---- */
static v3 bloom(float x,float y,rng*r){v2 c0=V2(.16f,-.30f);float px=x-c0.x,py=y-c0.y;v3 o=mix(H(0x47204f),H(0xb8506e),ss(1.1f,-1.1f,y));o=mix(o,H(0xf2a07b),.35f*expf(-hypotf(px,py)*1.2f));
 int R=11;for(int k=0;k<R;k++){float t=k/(float)(R-1);int P=k<4?9:k<8?8:6;float L=mixf(1.42f,.15f,powf(t,.86f)),W=mixf(.40f,.095f,powf(t,.8f));float off=k*.71f;
  for(int j=0;j<P;j++){float a=6.2831853f*(j+.18f*(hi(j,k,3)-.5f))/P+off;float ca=cosf(a),sa=sinf(a);float u=px*ca+py*sa,v=-px*sa+py*ca;v+=.10f*L*sinf(u/L*2.4f+j*1.9f)*(u/L);if(u<-.10f*L)continue;float s=u/L;
   float w=W*sqrtf(sat(s*1.05f+.06f))*sqrtf(sat(1.02f-powf(sat(s),5)));w*=1+.035f*sinf(s*11+j)+.02f*sinf(s*29+j*3);float d=w-fabsf(v);d=fminf(d,(L-u)*1.4f);
   float shd=ss(-.115f*mixf(1.25f,.5f,t),0,d+.004f);if(d<0){o=mul(o,1-.40f*shd*shd);}
   float m=ss(-.0012f,.0012f,d);if(m<=0)continue;float q=v/(w+1e-4f);v3 b=mix(H(0xb52d5b),H(0xf4877d),ss(0,.75f,s));b=mix(b,H(0xffdcc2),ss(.55f,1.0f,s)*.85f);b=mix(b,H(0xffc58c),t*.32f);
   float vein=.5f+.5f*sinf(q*34+3*n2(s*6,j+k*9));vein=.93f+.07f*vein;float lit=.66f+.34f*sat(.55f+.65f*(q*(-sa*.6f+ca*.5f)*-1)+.25f*sinf(a+.6f));float cup=mixf(.42f,1.06f,ss(0,.55f,s));float edge=ss(.035f,0,d);
   v3 col=mul(b,lit*cup*vein*1.05f);col=add(col,mul(V3(1,.80f,.70f),.20f*edge));o=mix(o,col,m);}}
 float d=hypotf(px,py);o=mix(o,H(0x7d1f45),ss(.055f,.02f,d));for(int i=0;i<70;i++){float a=i*2.39996f,rr=.0105f*sqrtf((float)i);float q=hypotf(px-rr*cosf(a),py-rr*sinf(a));float m=ss(.0068f,.0050f,q);o=mix(o,mix(H(0xffb84d),H(0xfff0b8),ss(.006f,0,hypotf(px-rr*cosf(a)+.002f,py-rr*sinf(a)-.002f))),m);}
 return o;}
/* ---- clouds ---- */
static float cden(v3 p,float cover){float b=fbm3(mul(p,.34f),3);float h=p.y;float top=ss(1.45f,.1f,h),bot=ss(-1.2f,-.2f,h);float d=b-cover+.34f*(top-1);if(d<-.12f)return 0;d+=.30f*(fbm3(mul(p,1.35f),4)-.47f);return sat(d*2.6f)*bot;}
#define CV (night?.375f:.335f)
static v3 clouds(float x,float y,rng*r,int night){v3 ro=V3(3.2f,2.15f,0),rd=norm(V3(x*.98f,y*.92f-.10f,1));v3 l=night?norm(V3(.10f,.44f,1)):norm(V3(-.62f,.24f,.80f));float h=rd.y;v3 c;
 if(night){c=mix(H(0x27406f),H(0x0b1536),ss(-.05f,.45f,h));c=mix(c,H(0x050a1e),ss(.35f,.95f,h));
  for(int i=0;i<2;i++){float sc=i?120:230;float gx=floorf(x*sc),gy=floorf(y*sc);if(y>.02f&&hi((int)gx,(int)gy,40+i)>.9945f){float d=hypotf(x*sc-gx-.5f,y*sc-gy-.5f);c=add(c,mul(V3(.8f,.88f,1),expf(-d*d*18)*(.2f+.9f*hi((int)gx,(int)gy,2))));}}
  float mx=x-.105f,my=y-.535f,R=.165f;float d=hypotf(mx,my);c=add(c,mul(H(0x9db8f0),.34f*expf(-fmaxf(0,d-R)*4.2f)));if(d<R*1.02f){float z=sqrtf(fmaxf(0,1-d*d/(R*R)));v3 n=V3(mx/R,my/R,z);float mar=ss(.42f,.60f,fbm3(add(mul(n,1.9f),V3(4,2,7)),5));float cr=0;
   for(int k=1;k<4;k++){float f=3.2f*k*k*.8f+2;v3 q=mul(n,f);float best=9;int bi=(int)floorf(q.x),bj=(int)floorf(q.y),bk=(int)floorf(q.z);for(int a=-1;a<2;a++)for(int b=-1;b<2;b++)for(int e=-1;e<2;e++){v3 cc=V3(bi+a+hi(bi+a,bj+b,bk+e),bj+b+hi(bi+a,bj+b,bk+e+91),bk+e+hi(bi+a,bj+b,bk+e+57));best=fminf(best,len(sub(q,cc)));}cr+=(ss(.34f,.22f,best)*-.5f+ss(.10f,0,fabsf(best-.33f)))/(k+.6f);}
   v3 m=mix(H(0xf4f0e4),H(0x9aa3b4),mar*.75f);m=mul(m,.94f+.13f*cr);m=mul(m,.50f+.62f*powf(z,.38f));c=mix(c,m,ss(R+.0016f,R-.0016f,d));}
 }else{c=mix(H(0xffc48a),H(0xf0808a),ss(-.04f,.13f,h));c=mix(c,H(0x7a70c0),ss(.09f,.38f,h));c=mix(c,H(0x243f8c),ss(.32f,.90f,h));c=mix(c,H(0x4a4f96),ss(-.01f,-.16f,h));float m=sat(dot(rd,l));c=add(c,mul(V3(1,.62f,.30f),.65f*powf(m,18)+.28f*powf(m,4)));}
 if(rd.y>.20f&&!night&&0)return c;float t0,t1;float yt=1.45f,yb=-1.2f;if(fabsf(rd.y)<1e-3f)rd.y=-1e-3f;float a=(yt-ro.y)/rd.y,b=(yb-ro.y)/rd.y;t0=fminf(a,b);t1=fmaxf(a,b);if(t1<0)return c;t0=fmaxf(t0,.2f);t1=fminf(t1,46);if(t0>=t1)return c;
 v3 sunc=night?V3(.95f,1.12f,1.55f):V3(4.6f,2.35f,1.15f),amb=night?H(0x1c2b57):H(0x5a5a9c),hz=night?H(0x31507f):H(0xffa98a);float T=1;v3 o=V3(0,0,0);float t=t0+rnd(r)*.12f;float mu=dot(rd,l);float ph=(night?.30f:.36f)+.95f*powf(sat(mu),7)+.18f*sat(mu);
 for(int i=0;i<230&&t<t1&&T>.012f;i++){v3 p=add(ro,mul(rd,t));float d=cden(p,CV);float dt=.055f+.016f*t;if(d>.004f){float od=0;for(int k=1;k<7;k++)od+=cden(add(p,mul(l,.13f*k*k*.62f)),CV)*.13f*(k*1.24f);float s=expf(-od*2.6f)*.86f+.14f*expf(-od*.55f);float pw=1-expf(-d*6);
   v3 e=add(mul(sunc,s*ph*(.35f+.65f*pw)*1.25f),mul(amb,.45f+.55f*ss(-.8f,1.2f,p.y)));float fg=1-expf(-t*t*.0009f);e=mix(e,hz,fg);float al=1-expf(-d*dt*3.4f);o=add(o,mul(e,al*T));T*=1-al;}t+=dt;}
 return add(o,mul(c,T));}
static v3 cloudDay(float x,float y,rng*r){return clouds(x,y,r,0);} static v3 moon(float x,float y,rng*r){return clouds(x,y,r,1);}
/* ---- marble ink ---- */
static float inkf(float x,float y,float*q1,float*q2){float a=fbm2(x*1.25f+1.7f,y*1.05f+9.2f,4),b=fbm2(x*1.25f+8.3f,y*1.05f+2.8f,4);float c=fbm2(x*1.1f+3.4f*a+1.2f,y*1.1f+3.4f*b+4.1f,5),d=fbm2(x*1.1f+3.4f*a+6.3f,y*1.1f+3.4f*b+.7f,5);*q1=c;*q2=b;return fbm2(x*1.0f+3.1f*c,y*1.0f+3.1f*d,6);}
static v3 ink(float x,float y,rng*r){float a,b;float f=inkf(x,y,&a,&b);float e=.0016f,p,q;float fx=inkf(x+e,y,&p,&q)-f,fy=inkf(x,y+e,&p,&q)-f;v3 c[]={H(0x08223a),H(0x0f5d73),H(0x2bb3a6),H(0xf6e3b5),H(0xf58a5b),H(0xb93a63)};v3 o=pal(c,6,ss(.22f,.74f,f)*.82f+.18f*ss(.3f,.7f,b));o=mix(o,H(0x0a1a35),.62f*ss(.52f,.68f,a));o=mix(o,H(0xffd9a0),.55f*ss(.03f,0,fabsf(a-.50f)));
 v3 n=norm(V3(-fx/e*.16f,-fy/e*.16f,1));v3 l=norm(V3(-.5f,.6f,.7f));float d=.52f+.62f*sat(dot(n,l));o=mul(o,d);return add(o,mul(V3(1,.97f,.9f),.30f*powf(sat(dot(n,norm(add(l,V3(0,0,1))))),46)));}
/* ---- bubbles ---- */
static v3 benv(v3 d){float y=d.y;v3 c=mix(H(0xffb08a),H(0xd9689a),ss(-1,-.15f,y));c=mix(c,H(0x6a62cf),ss(-.35f,.40f,y));c=mix(c,H(0x1f3c9c),ss(.2f,.95f,y));float s=ss(.86f,.97f,dot(d,norm(V3(-.55f,.62f,.55f))));c=add(c,mul(V3(1,.95f,.9f),1.8f*s));float s2=ss(.90f,.99f,dot(d,norm(V3(.75f,-.1f,.6f))));return add(c,mul(V3(.55f,.85f,1),.8f*s2));}
static v3 bubbles(float x,float y,rng*r){static const float B[13][4]={{-.20f,.44f,.0f,.285f},{.30f,.02f,.35f,.235f},{-.26f,-.30f,-.2f,.165f},{.12f,-.62f,.1f,.31f},{.33f,.70f,.5f,.15f},{-.36f,-.86f,.3f,.17f},{.05f,.93f,.2f,.115f},{-.40f,.02f,.6f,.085f},{.04f,-.14f,-.3f,.060f},{.40f,-.30f,.0f,.052f},{-.08f,-.98f,-.2f,.060f},{.21f,.36f,-.2f,.042f},{-.42f,.86f,.4f,.062f}};
 v3 c=mix(H(0xf2a08e),H(0xb95aa8),ss(-1.15f,-.2f,y+.25f*x));c=mix(c,H(0x5159c4),ss(-.45f,.45f,y+.25f*x));c=mix(c,H(0x1b2f80),ss(.25f,1.15f,y));c=add(c,mul(H(0xffc7a0),.30f*expf(-hypotf(x+.35f,y+.55f)*2.2f)));
 for(int pass=0;pass<13;pass++){/* far to near */int o=-1;static __thread int ord[13];if(pass==0){for(int i=0;i<13;i++)ord[i]=i;for(int i=0;i<13;i++)for(int j=i+1;j<13;j++)if(B[ord[j]][2]>B[ord[i]][2]){int t=ord[i];ord[i]=ord[j];ord[j]=t;}}o=ord[pass];
  float bx=x-B[o][0],by=y-B[o][1],R=B[o][3];float d=hypotf(bx,by);c=mul(c,1-.20f*ss(R*1.55f,R*.7f,hypotf(bx+.02f,by+.07f))*(d>R?1:0));if(d>=R*1.01f)continue;float z=sqrtf(fmaxf(1e-5f,1-d*d/(R*R)));v3 n=V3(bx/R,by/R,z);float f=.04f+.96f*powf(1-z,3.4f);
  v3 rf=benv(reflectv(V3(0,0,-1),n));v3 rd=V3(n.x*-.62f,n.y*-.62f-.05f,.72f);v3 tr=mix(benv(norm(rd)),c,.58f);tr=mulv(tr,mix(V3(1,1,1),V3(.90f,.96f,1.05f),.6f));float th=2.4f*(1-z)+.9f*fbm2(n.x*2+o,n.y*2,4)+.5f*n.y;v3 ir=V3(.5f+.5f*cosf(6.283f*(th)),.5f+.5f*cosf(6.283f*(th+.33f)),.5f+.5f*cosf(6.283f*(th+.67f)));
  v3 q=add(mul(tr,1-f),mul(rf,f));q=add(q,mul(ir,.17f*powf(1-z,1.3f)+.03f));v3 l=norm(V3(-.5f,.62f,.60f));float s=powf(sat(dot(n,l)),260)*2.6f+powf(sat(dot(n,l)),30)*.20f;q=add(q,V3(s,s,s));float s3=powf(sat(dot(n,norm(V3(.45f,-.62f,.55f)))),16);q=add(q,mul(H(0xffc9b0),.38f*s3));
  c=mix(c,q,ss(R*1.004f,R*.996f,d));}
 return c;}
/* ================= Work ================= */
static v3 arcs(float x,float y,rng*r){v2 c=V2(.98f,-1.02f);float d=hypotf(x-c.x,(y-c.y));v3 a[]={H(0x050b1c),H(0x0b1f4a),H(0x15408c),H(0x2f74d6),H(0x7cc2f5),H(0xe6f4ff)};v3 o=mix(H(0x040814),H(0x0a1836),ss(1.1f,-1.1f,y));
 float R0=2.52f;int N=9;for(int i=0;i<N;i++){float t=i/(float)(N-1);float R=R0-.235f*i-.012f*i*i;v2 q=V2(c.x-.035f*i,c.y+.055f*i);float e=hypotf(x-q.x,y-q.y);float ang=atan2f(y-q.y,q.x-x);float in=R-e;if(in<0){float s=expf(in*11);o=mul(o,1-.52f*s);continue;}
  float sw=.5f+.5f*sinf(ang*2.1f+i*.62f-1.5f);float g=expf(-in*5.4f);v3 b=pal(a,6,.06f+.50f*t*sw+.34f*g*sw);v3 col=mul(b,.52f+.60f*g);float ed=expf(-in*120);col=add(col,mul(H(0xa9d6ff),.55f*ed*(.15f+sw)));o=mix(o,col,ss(0,.0022f,in));}
 return o;}
static v3 glow(float x,float y){v3 o=mix(H(0x080a18),H(0x101a38),ss(1,-1,y));struct{float x,y,s;uint32_t c;float k;}g[]={{-.34f,.62f,.42f,0x3b5bff,1.0f},{.42f,.26f,.36f,0x19c2d8,.85f},{-.10f,-.10f,.30f,0x7a3cf0,.9f},{.36f,-.52f,.40f,0xff6f4a,.95f},{-.42f,-.86f,.46f,0xe8367c,.8f},{.10f,1.10f,.40f,0x0f3fae,.8f}};
 for(int i=0;i<6;i++){float d=hypotf(x-g[i].x,(y-g[i].y)*.86f)/g[i].s;o=add(o,mul(H(g[i].c),g[i].k*expf(-d*d*1.35f)));}return o;}
static v3 fluted(float x,float y,rng*r){float N=13;float u=(x+.5f)*N;float k=floorf(u),f=u-k-.5f;float nx=f*2;float z=sqrtf(fmaxf(.02f,1-nx*nx*.94f));float off=nx/z*.055f;off=clampf(off,-.17f,.17f);v3 o=V3(0,0,0);for(int i=0;i<7;i++){float j=(i-3)/3.f;o=add(o,glow((k+.5f)/N-.5f-off*2.0f+j*.012f,y+.012f*nx*nx+j*.03f));}o=mul(o,1/7.f);
 float sh=.50f+.50f*powf(z,.8f);o=mul(o,sh);float s=expf(-powf((nx+.60f)/.075f,2));float s2=expf(-powf((nx-.80f)/.045f,2));o=add(o,mul(add(mul(o,1.3f),V3(.10f,.12f,.16f)),s*.55f));o=add(o,mul(add(o,V3(.05f,.06f,.09f)),s2*.30f));o=mul(o,1-.62f*ss(.93f,1.0f,fabsf(nx)));return o;}
/* arcade, path-lit SDF */
static float box(v3 p,v3 b){v3 q=V3(fabsf(p.x)-b.x,fabsf(p.y)-b.y,fabsf(p.z)-b.z);return fminf(fmaxf(q.x,fmaxf(q.y,q.z)),0)+len(V3(fmaxf(q.x,0),fmaxf(q.y,0),fmaxf(q.z,0)));}
static float arc(v3 p){float fl=p.y;float cz=2.3f;float z=p.z;float id=clampf(roundf(z/cz),0,9);float pz=z-id*cz;float wall=fabsf(pz)-.26f;float px=p.x,py=p.y;float hole=py>2.35f?hypotf(px,py-2.35f)-1.12f:fabsf(px)-1.12f;float a=fmaxf(wall,-hole);a=fmaxf(a,p.y-5.6f);
 /* side wall with openings on the left */float side=fabsf(p.x-2.75f)-.18f;float sl=fabsf(p.x+2.75f)-.18f;float oz=z-(roundf((z-cz*.5f)/cz)*cz+cz*.5f);float op=p.y>2.1f?hypotf(oz,p.y-2.1f)-.62f:fabsf(oz)-.62f;op=p.y>3.2f?hypotf(oz,p.y-3.2f)-.78f:fabsf(oz)-.78f;sl=fmaxf(fmaxf(sl,p.y-5.4f),-op);side=fmaxf(side,p.y-5.4f);float roof=fmaxf(fabsf(p.y-5.2f)-.2f,fabsf(p.x)-2.95f);return fminf(fminf(fl,a),fminf(fminf(side,sl),roof));}
static int trace(v3 o,v3 d,float mx,float*t){float s=.01f;for(int i=0;i<190;i++){float h=arc(add(o,mul(d,s)));if(h<.0009f*(1+s)){*t=s;return 1;}s+=h*.93f;if(s>mx)break;}*t=mx;return 0;}
static v3 arcade(float x,float y,rng*r){v3 ro=V3(.28f,1.62f,-3.1f),rd=norm(V3(x*1.06f-.035f,y*1.06f+.30f,1.35f));v3 l=norm(V3(-1.0f,1.02f,.30f));v3 thr=V3(1,1,1),o=V3(0,0,0);v3 p=ro,d=rd;float t1=0;
 for(int b=0;b<4;b++){float t;if(!trace(p,d,46,&t)){v3 s=mix(H(0xffbf85),H(0x4a86d8),ss(-.05f,.35f,d.y));o=add(o,mulv(thr,mul(s,b==0?1.05f:1.35f)));break;}if(b==0)t1=t;p=add(p,mul(d,t));float e=.0015f;v3 n=norm(V3(arc(add(p,V3(e,0,0)))-arc(add(p,V3(-e,0,0))),arc(add(p,V3(0,e,0)))-arc(add(p,V3(0,-e,0))),arc(add(p,V3(0,0,e)))-arc(add(p,V3(0,0,-e)))));
  v3 alb=p.y<.02f?mul(H(0x8f98a6),.86f+.12f*fbm2(p.x*2.1f,p.z*2.1f,4)):mul(H(0xb9c6da),.92f+.10f*fbm2(p.x*3+p.z*2,p.y*3,4));p=add(p,mul(n,.004f));thr=mulv(thr,alb);v3 lj=norm(add(l,mul(V3(rnd(r)-.5f,rnd(r)-.5f,rnd(r)-.5f),.030f)));float nl=dot(n,lj),q;if(nl>0&&!trace(p,lj,30,&q))o=add(o,mulv(thr,mul(V3(12.5f,7.2f,3.4f),nl)));
  if(p.y<.02f&&rnd(r)<.16f){v3 rf=reflectv(d,n);d=norm(add(rf,mul(V3(rnd(r)-.5f,rnd(r)-.5f,rnd(r)-.5f),.10f)));thr=mul(thr,1.5f);}else d=cosdir(n,r);}
 float f=1-expf(-t1*.030f);return mix(o,mix(H(0x9fb4cf),H(0xffd6ae),.42f),sat(f)*.62f);}
/* parametric fins */
#define FN 21.f
static float finz(float k,float y){float u=k/FN;return .30f+.20f*sinf(y*2.3f+u*4.2f+.4f)+.11f*sinf(y*4.6f-u*6.5f+1.7f)+.05f*sinf(y*8.5f+u*9);}
static int finIn(v3 p){float u=p.x*FN;float k=floorf(u),f=u-k;if(p.z<0)return 1;if(f>.46f)return 0;return p.z<finz(k,p.y);}
static int finT(v3 o,v3 d,float mx,float*T,v3*N){float st=.0042f,pt=0;for(float t=0;t<mx;pt=t,t+=st){v3 p=add(o,mul(d,t));if(p.z>.72f&&d.z>=0)break;if(!finIn(p))continue;float a=pt,b=t;for(int i=0;i<9;i++){float m=.5f*(a+b);if(finIn(add(o,mul(d,m))))b=m;else a=m;}*T=a;p=add(o,mul(d,b));v3 q=add(o,mul(d,a));if(p.z<=0)*N=V3(0,0,1);else{float k=floorf(p.x*FN);if(floorf(q.x*FN)!=k||q.x*FN-k>.46f)*N=V3(d.x>0?-1:1,0,0);else{float e=.002f;*N=norm(V3(0,(finz(k,p.y-e)-finz(k,p.y+e))/(2*e),1));}}return 1;}*T=mx;return 0;}
static v3 louver(float x,float y,rng*r){v3 o=V3(x*.80f+.62f,y*.80f+.18f,2.1f);v3 d=norm(V3(-.30f+x*.16f,-.10f+y*.12f,-1));float s0=(o.z-.72f)/-d.z;o=add(o,mul(d,s0));float t;v3 n;if(!finT(o,d,3,&t,&n))return V3(0,0,0);v3 p=add(o,mul(d,t));v3 q=add(p,mul(n,.0015f));v3 l=norm(add(V3(.66f,.52f,.62f),mul(V3(rnd(r)-.5f,rnd(r)-.5f,rnd(r)-.5f),.07f)));float nl=sat(dot(n,l)),tt;v3 nn;float sh=nl>0?!finT(q,l,1.6f,&tt,&nn):0;float ao=!finT(q,cosdir(n,r),.5f,&tt,&nn);
 float g=ss(-.75f,1.1f,p.y);v3 b=mix(H(0x23345c),H(0x3f7ea6),g);b=mix(b,H(0xe8b48c),.28f*ss(.6f,1.2f,p.y));float gr=.94f+.10f*n2(p.x*40,p.y*260);v3 c=mulv(mul(b,gr),add(mul(V3(4.4f,3.2f,2.2f),nl*sh),mul(V3(.42f,.66f,1.10f),.85f*ao+.05f)));return c;}
/* studio spheres */
#define NS 17
static const float SP[NS][5]={{-.24f,-.66f,.05f,.30f,0},{.27f,-.80f,-.10f,.19f,1},{.24f,-.36f,.22f,.235f,2},{-.30f,-.13f,.30f,.20f,3},{.03f,-.96f,-.28f,.10f,4},{-.05f,-.37f,-.10f,.082f,4},{.42f,-.58f,-.22f,.066f,0},{-.42f,-.98f,-.22f,.085f,2},{.09f,-.03f,.32f,.105f,1},{.36f,-.02f,.38f,.125f,0},{-.12f,.13f,.42f,.10f,2},{-.42f,-.36f,-.12f,.060f,1},{.17f,-.58f,-.30f,.052f,3},{.20f,.18f,.46f,.075f,3},{-.36f,.13f,.5f,.075f,4},{.44f,-1.02f,.05f,.13f,3},{-.13f,-1.03f,-.10f,.055f,1}};
static int sph(v3 o,v3 d,float*T,int*id){float b=1e9f;*id=-1;for(int i=0;i<NS;i++){v3 c=V3(SP[i][0],SP[i][1],SP[i][2]);v3 q=sub(o,c);float B=dot(q,d),C=dot(q,q)-SP[i][3]*SP[i][3];float D=B*B-C;if(D<0)continue;float t=-B-sqrtf(D);if(t<1e-4f)t=-B+sqrtf(D);if(t>1e-4f&&t<b){b=t;*id=i;}}if(d.z>1e-4f){float t=(.62f-o.z)/d.z;if(t>1e-4f&&t<b){b=t;*id=100;}}*T=b;return*id>=0;}
static v3 spheres(float x,float y,rng*r){v3 o=V3(x,y,-3),d=V3(0,0,1);v3 thr=V3(1,1,1),L=V3(0,0,0);v3 cl[]={H(0x274a7c),H(0xf0843e),H(0xdfe5ec),H(0x5f86b8),H(0x16202e)};
 for(int b=0;b<4;b++){float t;int id;if(!sph(o,d,&t,&id)){L=add(L,mulv(thr,mul(mix(H(0x8fa3bd),H(0xf2f5fa),sat(d.y*.5f+.5f)),.75f)));break;}v3 p=add(o,mul(d,t));v3 n,a;float gl=0;if(id==100){n=V3(0,0,-1);a=mix(H(0x54657c),H(0xb4c1d0),ss(-1.1f,1.0f,p.y));}else{n=norm(sub(p,V3(SP[id][0],SP[id][1],SP[id][2])));a=cl[(int)SP[id][4]];gl=.05f;}
  p=add(p,mul(n,3e-4f));float f=gl+(gl>0?.6f*powf(1-sat(-dot(d,n)),5):0);if(rnd(r)<f){v3 q=reflectv(d,n);d=norm(add(q,mul(V3(rnd(r)-.5f,rnd(r)-.5f,rnd(r)-.5f),.16f)));o=p;continue;}thr=mulv(thr,a);
  v3 lp=V3(-1.25f+.75f*rnd(r),1.45f+.75f*rnd(r),-1.95f);v3 q=sub(lp,p);float D=len(q);q=mul(q,1/D);float nl=dot(n,q);if(nl>0){float tt;int ii;sph(p,q,&tt,&ii);if(tt>D)L=add(L,mulv(thr,mul(V3(1.0f,.95f,.88f),nl*7.4f/(D*D))));}o=p;d=cosdir(n,r);}
 return L;}
/* contour paper */
static float topo(float x,float y){return fbm2(x*1.35f+2.3f,y*1.05f+7.7f,3)*1.02f+.06f*sinf(3*x+2*y)-.115f*y;}
static v3 contour(float x,float y,rng*r){v3 a[]={H(0x061224),H(0x0b2947),H(0x10507a),H(0x1f8199),H(0x67b9b4),H(0xe3efe0)};float h=topo(x,y);int N=13;float lo=.20f,st=.058f;int k=(int)floorf((h-lo)/st);k=k<0?0:k>N?N:k;v3 o=pal(a,6,k/(float)N);float sh=0;for(int s=1;s<=14;s++){float q=s*.0052f;float hh=topo(x-.62f*q,y+.78f*q);float need=lo+st*(k+1);int kk=(int)floorf((hh-lo)/st);if(kk>k){float w=(kk-k)*.030f;float v=ss(w*1.7f,w*.15f,q);if(v>sh)sh=v;}(void)need;}
 o=mul(o,1-.60f*sh);float e=.0016f;float g=hypotf(topo(x+e,y)-h,topo(x,y+e)-h)/e;float in=((h-lo)-st*k)/(g+.02f);if(k>0&&k<N)o=add(o,mul(mix(o,V3(1,1,1),.55f),.34f*expf(-in*330)));float gr=.975f+.05f*n2(x*640,y*640);return mul(o,gr*(.94f+.10f*n2(x*3+k*7,y*3)));}
/* nebula */
static v3 nebula(float x,float y,rng*r){float a=fbm2(x*1.5f+4,y*1.5f+1,5),b=fbm2(x*1.5f+9+1.6f*a,y*1.5f+6,5);float f=fbm2(x*1.7f+2.6f*a,y*1.7f+2.6f*b,7),g=fbm2(x*2.6f+2*b+20,y*2.6f+2*a,7);float band=expf(-powf((y*.62f+x*.95f+.05f)*1.25f,2));v3 o=mix(H(0x03050f),H(0x070d22),ss(-1,1,y));
 o=add(o,mul(H(0x1c49a8),band*1.25f*ss(.36f,.76f,f)));o=add(o,mul(H(0x8a3bd0),band*1.05f*powf(ss(.40f,.80f,g),1.4f)));o=add(o,mul(H(0xff7a52),band*1.35f*powf(ss(.52f,.80f,f*.55f+g*.5f),2)));o=add(o,mul(H(0xcfe6ff),.55f*band*powf(ss(.58f,.84f,f),3)));
 float dust=ss(.46f,.66f,fbm2(x*2.4f+3*b,y*2.4f+31+2*a,7));o=mul(o,1-.80f*dust*band);
 for(int i=0;i<4;i++){float sc=i==0?420:i==1?230:i==2?95:22;float gx=floorf(x*sc),gy=floorf(y*sc);for(int u=-1;u<2;u++)for(int v=-1;v<2;v++){int X=(int)gx+u,Y=(int)gy+v;float th=i==0?.972f-.03f*band:i==1?.983f:i==2?.982f:.972f;if(hi(X,Y,60+i)<th)continue;float cx=X+.2f+.6f*hi(X,Y,5),cy=Y+.2f+.6f*hi(X,Y,6);float d=hypotf(x*sc-cx,y*sc-cy);float k=powf(hi(X,Y,8),2.2f);v3 col=mix(H(0x9fc0ff),H(0xffd6a8),hi(X,Y,9));float I=expf(-d*d*(i==3?190:i==2?34:13))*(.15f+1.5f*k)*(1-.7f*dust*(i<2));if(i==3){float gd=hypotf(x*sc-cx,y*sc-cy);I=I*1.6f+.10f*expf(-gd*6.5f)*k;float sx=fabsf(x*sc-cx),sy=fabsf(y*sc-cy);I+=.45f*k*(expf(-sx*90)*expf(-sy*5.5f)+expf(-sy*90)*expf(-sx*5.5f));}o=add(o,mul(col,I));}}
 return o;}
/* basalt columns */
static float hexd(float x,float y){x=fabsf(x);y=fabsf(y);return fmaxf(x*.8660254f+y*.5f,y);}
static void hexc(float x,float z,float*lx,float*lz,int*a,int*b){float sx=1.7320508f,sz=1.f;float ax=x-sx*roundf(x/sx),az=z-sz*roundf(z/sz)*1.f;float bx=x-sx*.5f,bz=z-.5f;float cx=bx-sx*roundf(bx/sx),cz=bz-roundf(bz);if(ax*ax+az*az<cx*cx+cz*cz){*lx=ax;*lz=az;*a=(int)roundf(x/sx)*2;*b=(int)roundf(z)*2;}else{*lx=cx;*lz=cz;*a=(int)roundf(bx/sx)*2+1;*b=(int)roundf(bz)*2+1;}}
static float bh(int a,int b){float x=a*.866f,z=b*.5f;return 2.6f*powf(fbm2(x*.17f+5,z*.17f+2,3)*1.55f,2.1f)+.55f*hi(a,b,3);}
static int basaltIn(v3 p,int*A,int*B,float*e,float*lx,float*lz){hexc(p.x,p.z,lx,lz,A,B);*e=hexd(*lx,*lz);float h=bh(*A,*B);float bv=.468f-*e;float top=h-(bv<.03f?(.03f-bv)*.9f:0);return p.y<-.6f||(*e<.468f&&p.y<top);}
static int basaltT(v3 o,v3 d,float mx,float*T,v3*N,int*A,int*B){float t=0,st=.022f,e,lx,lz;if(d.y<0&&o.y>4.4f)t=(o.y-4.4f)/-d.y;float pt=t;for(;t<mx;pt=t,t+=st){v3 p=add(o,mul(d,t));if(p.y>4.4f&&d.y>=0)break;if(!basaltIn(p,A,B,&e,&lx,&lz))continue;float a=pt,b=t;for(int i=0;i<9;i++){float m=.5f*(a+b);if(basaltIn(add(o,mul(d,m)),A,B,&e,&lx,&lz))b=m;else a=m;}p=add(o,mul(d,b));basaltIn(p,A,B,&e,&lx,&lz);*T=a;float h=bh(*A,*B);float gx=hexd(lx+.001f,lz)-hexd(lx-.001f,lz),gz=hexd(lx,lz+.001f)-hexd(lx,lz-.001f);v3 s=norm(V3(gx,0,gz));if(p.y<-.59f)*N=V3(0,1,0);else if(p.y>h-.006f&&.468f-e>=.03f)*N=V3(0,1,0);else if(p.y>h-.032f&&.468f-e<.031f&&.468f-e>.002f)*N=norm(add(s,V3(0,1.1f,0)));else*N=s;return 1;}*T=mx;return 0;}
static v3 basalt(float x,float y,rng*r){v3 ro=V3(.4f,15.5f,-1.2f);v3 f=norm(V3(0,-1,.20f)),rt=V3(1,0,0),up=cross(f,rt);v3 d=norm(add(add(mul(rt,x*.60f),mul(up,y*.60f)),f));float t;v3 n;int a,b;if(!basaltT(ro,d,60,&t,&n,&a,&b))return H(0x05070c);if(t<=0)return H(0x05070c);v3 p=add(ro,mul(d,t));v3 l=norm(V3(-.72f,.62f,.34f));v3 q=add(p,mul(n,.006f));float nl=sat(dot(n,l));float sh=0;if(nl>0){float tt;v3 nn;int aa,bb;v3 lj=norm(add(l,mul(V3(rnd(r)-.5f,rnd(r)-.5f,rnd(r)-.5f),.10f)));sh=!basaltT(q,lj,16,&tt,&nn,&aa,&bb);}
 float ao=0;{float tt;v3 nn;int aa,bb;v3 dd=cosdir(n,r);ao=!basaltT(q,dd,3.2f,&tt,&nn,&aa,&bb);}float tone=.55f+.6f*hi(a,b,12);v3 al=mul(mix(H(0x2c3a4b),H(0x55677b),fbm2(p.x*3,p.z*3+p.y*2,4)),tone);v3 o=mulv(al,add(mul(V3(5.0f,3.6f,2.5f),nl*sh),mul(V3(.34f,.58f,1.05f),.80f*ao)));
 v3 hh=norm(sub(l,d));o=add(o,mul(V3(1,.78f,.55f),.55f*sh*powf(sat(dot(n,hh)),50)));if(hi(a,b,44)>.972f&&n.y>.5f)o=mix(o,H(0xff9a4a),.80f);float dep=ss(1.2f,-.2f,p.y);return mix(o,H(0x07101d),.60f*dep);}
/* particle field */
static float fieldh(float u,float v){return .52f*sinf(u*.72f+.5f*v+.6f)*cosf(v*.46f-.3f)+.30f*sinf(u*1.35f-v*.9f+2)+.16f*sinf(2.3f*u+1.7f*v);}
static float*PF=0;static int PW,PHH;
static void particles_init(int W,int Ht){PW=W;PHH=Ht;PF=calloc((size_t)W*Ht*3,sizeof(float));int NU=190,NV=330;for(int j=NV-1;j>=0;j--)for(int i=0;i<NU;i++){float u=(i-NU/2+.5f*(j&1))*.082f,v=j*.070f;float h=fieldh(u,v+1);float X=u,Y=h*.95f-1.55f,Z=v+2.1f;float px=X/Z*1.05f,py=Y/Z*1.05f+.12f;float sx=(px+.5f)*W,sy=(.5f*Ht/(float)W-py)*W;float foc=5.8f;float coc=fabsf(Z-foc)/Z*.0085f+.00115f;float rad=coc*W;float k=ss(-.85f,.95f,h);v3 c=mix(H(0x1a3fbf),H(0x20b8d6),k);c=mix(c,H(0xeafcff),ss(.72f,1,k));float I=.00000135f*W*W*(.35f+2.1f*k*k)*expf(-v*.055f)/(rad*rad)*4.6f;if(I>3)I=3;int x0=(int)floorf(sx-rad-2),x1=(int)ceilf(sx+rad+2),y0=(int)floorf(sy-rad-2),y1=(int)ceilf(sy+rad+2);for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){if(x<0||y<0||x>=W||y>=Ht)continue;float d=hypotf(x+.5f-sx,y+.5f-sy);float m=ss(rad+.7f,rad-.7f,d);if(m<=0)continue;float*q=PF+3*((size_t)y*W+x);q[0]+=c.x*I*m;q[1]+=c.y*I*m;q[2]+=c.z*I*m;}}}
static v3 particles(float x,float y,rng*r){v3 o=mix(H(0x050a1a),H(0x0c1e44),ss(1.1f,-.2f,y));o=mix(o,H(0x040814),ss(-.1f,-1.1f,y));o=add(o,mul(H(0x1b58b8),.30f*expf(-powf((y+.06f)*3.6f,2))));int px=(int)((x+.5f)*PW),py=(int)((.5f*PHH/(float)PW-y)*PW);px=px<0?0:px>=PW?PW-1:px;py=py<0?0:py>=PHH?PHH-1:py;float*q=PF+3*((size_t)py*PW+px);return add(o,V3(q[0],q[1],q[2]));}
typedef v3(*scene)(float,float,rng*);
static const struct{const char*n;scene f;int spp;float ex;}S[]={{"silk",silk,4,1.05f},{"dunes",dunes,4,.92f},{"alpine",alpine,4,.95f},{"aurora",aurora,4,1.25f},{"ocean",ocean,6,.95f},{"bloom",bloom,4,.92f},{"clouds",cloudDay,2,.86f},{"ink",ink,4,1.0f},{"moon",moon,3,1.12f},{"bubbles",bubbles,4,1.0f},
 {"graphite",graphite,4,1.25f},{"arcs",arcs,4,1.1f},{"fluted",fluted,4,1.0f},{"arcade",arcade,150,.95f},{"louver",louver,20,.95f},{"spheres",spheres,64,.80f},{"contour",contour,4,1.0f},{"nebula",nebula,4,1.15f},{"basalt",basalt,24,1.05f},{"particles",particles,2,1.1f}};
static float aces(float x){return sat(x*(2.51f*x+.03f)/(x*(2.43f*x+.59f)+.14f));}
int main(int c,char**v){int W=atoi(v[2]),Ht=atoi(v[3]);float sq=c>4?atof(v[4]):1;for(size_t k=0;k<sizeof S/sizeof*S;k++){if(strcmp(v[1],S[k].n)&&strcmp(v[1],"all"))continue;if(!strcmp(S[k].n,"particles"))particles_init(W,Ht);int n=(int)fmaxf(1,S[k].spp*sq);uint8_t*o=malloc((size_t)W*Ht*3);
#pragma omp parallel for schedule(dynamic,4)
 for(int j=0;j<Ht;j++)for(int i=0;i<W;i++){rng r={h32((uint32_t)(j*7919+i)*2654435761u+k)};v3 a=V3(0,0,0);int g=(int)ceilf(sqrtf(n));int m=0;for(int s=0;s<n;s++,m++){float ox=n==1?.5f:((s%g)+rnd(&r))/g,oy=n==1?.5f:((s/g)+rnd(&r))/(ceilf(n/(float)g));v3 q=S[k].f((i+ox)/W-.5f,(.5f*Ht-(j+oy))/W,&r);float mx=fmaxf(q.x,fmaxf(q.y,q.z));if(mx>12)q=mul(q,12/mx);if(!(mx==mx))q=V3(0,0,0);a=add(a,q);}a=mul(a,S[k].ex/m);
  float e[3]={aces(a.x*.72f),aces(a.y*.72f),aces(a.z*.72f)};for(int q=0;q<3;q++){float t=e[q]<=.0031308f?12.92f*e[q]:1.055f*powf(e[q],1/2.4f)-.055f;float d=(rnd(&r)+rnd(&r)-1)*1.1f;o[3*((size_t)j*W+i)+q]=(uint8_t)clampf(t*255+d+.5f,0,255);}}
 char f[256];sprintf(f,"%s.ppm",S[k].n);FILE*F=fopen(f,"wb");fprintf(F,"P6\n%d %d\n255\n",W,Ht);fwrite(o,3,(size_t)W*Ht,F);fclose(F);free(o);fprintf(stderr,"%s\n",S[k].n);}return 0;}
