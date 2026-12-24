#include "scene.h"
/* Every scene maps (x,y) with x in -.5...5 and y up in units of the width, to linear light. */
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
/* light painted into a buffer: soft discs in screen units */
static float*PF=0;static int PW,PHH;
static void pf_new(int W,int Ht){free(PF);PW=W;PHH=Ht;PF=calloc((size_t)W*Ht*3,sizeof(float));}
static void disc(float x,float y,float rad,v3 c,float I){float sx=(x+.5f)*PW,sy=(.5f*PHH/(float)PW-y)*PW,R=rad*PW;if(R<.6f){I*=R*R/.36f;R=.6f;}int x0=(int)floorf(sx-R-2),x1=(int)ceilf(sx+R+2),y0=(int)floorf(sy-R-2),y1=(int)ceilf(sy+R+2);if(x0<0)x0=0;if(y0<0)y0=0;if(x1>=PW)x1=PW-1;if(y1>=PHH)y1=PHH-1;for(int b=y0;b<=y1;b++)for(int a=x0;a<=x1;a++){float d=hypotf(a+.5f-sx,b+.5f-sy);float m=ss(R+.7f,R-.7f,d);if(m<=0)continue;float*q=PF+3*((size_t)b*PW+a);q[0]+=c.x*I*m;q[1]+=c.y*I*m;q[2]+=c.z*I*m;}}
static v3 pf(float x,float y){int px=(int)((x+.5f)*PW),py=(int)((.5f*PHH/(float)PW-y)*PW);px=px<0?0:px>=PW?PW-1:px;py=py<0?0:py>=PHH?PHH-1:py;float*q=PF+3*((size_t)py*PW+px);return V3(q[0],q[1],q[2]);}
/* ================= Technology ================= */
#include "nature.h"
#include "tech.h"
/* hexagon tiles */
static float hexd(float x,float y){x=fabsf(x);y=fabsf(y);return fmaxf(x*.8660254f+y*.5f,y);}
static void hexc(float x,float z,float*lx,float*lz,int*a,int*b){float sx=1.7320508f,sz=1.f;float ax=x-sx*roundf(x/sx),az=z-sz*roundf(z/sz)*1.f;float bx=x-sx*.5f,bz=z-.5f;float cx=bx-sx*roundf(bx/sx),cz=bz-roundf(bz);if(ax*ax+az*az<cx*cx+cz*cz){*lx=ax;*lz=az;*a=(int)roundf(x/sx)*2;*b=(int)roundf(z)*2;}else{*lx=cx;*lz=cz;*a=(int)roundf(bx/sx)*2+1;*b=(int)roundf(bz)*2+1;}}
static float bh(int a,int b){float x=a*.866f,z=b*.5f;return 2.6f*powf(fbm2(x*.17f+5,z*.17f+2,3)*1.55f,2.1f)+.55f*hi(a,b,3);}
static int basaltIn(v3 p,int*A,int*B,float*e,float*lx,float*lz){hexc(p.x,p.z,lx,lz,A,B);*e=hexd(*lx,*lz);float h=bh(*A,*B);float bv=.468f-*e;float top=h-(bv<.03f?(.03f-bv)*.9f:0);return p.y<-.6f||(*e<.468f&&p.y<top);}
static int basaltT(v3 o,v3 d,float mx,float*T,v3*N,int*A,int*B){float t=0,st=.022f,e,lx,lz;if(d.y<0&&o.y>4.4f)t=(o.y-4.4f)/-d.y;float pt=t;for(;t<mx;pt=t,t+=st){v3 p=add(o,mul(d,t));if(p.y>4.4f&&d.y>=0)break;if(!basaltIn(p,A,B,&e,&lx,&lz))continue;float a=pt,b=t;for(int i=0;i<9;i++){float m=.5f*(a+b);if(basaltIn(add(o,mul(d,m)),A,B,&e,&lx,&lz))b=m;else a=m;}p=add(o,mul(d,b));basaltIn(p,A,B,&e,&lx,&lz);*T=a;float h=bh(*A,*B);float gx=hexd(lx+.001f,lz)-hexd(lx-.001f,lz),gz=hexd(lx,lz+.001f)-hexd(lx,lz-.001f);v3 s=norm(V3(gx,0,gz));if(p.y<-.59f)*N=V3(0,1,0);else if(p.y>h-.006f&&.468f-e>=.03f)*N=V3(0,1,0);else if(p.y>h-.032f&&.468f-e<.031f&&.468f-e>.002f)*N=norm(add(s,V3(0,1.1f,0)));else*N=s;return 1;}*T=mx;return 0;}
#include "hex.h"
/* particle field */
static float fieldh(float u,float v){return .52f*sinf(u*.72f+.5f*v+.6f)*cosf(v*.46f-.3f)+.30f*sinf(u*1.35f-v*.9f+2)+.16f*sinf(2.3f*u+1.7f*v);}
static void particles_init(int W,int Ht){pf_new(W,Ht);int NU=190,NV=330;for(int j=NV-1;j>=0;j--)for(int i=0;i<NU;i++){float u=(i-NU/2+.5f*(j&1))*.082f,v=j*.070f;float h=fieldh(u,v+1);float X=u,Y=h*.95f-1.55f,Z=v+2.1f;float px=X/Z*1.05f,py=Y/Z*1.05f+.12f;float sx=(px+.5f)*W,sy=(.5f*Ht/(float)W-py)*W;float foc=5.8f;float coc=fabsf(Z-foc)/Z*.0085f+.00115f;float rad=coc*W;float k=ss(-.85f,.95f,h);v3 c=mix(H(0x1a3fbf),H(0x20b8d6),k);c=mix(c,H(0xeafcff),ss(.72f,1,k));float I=.00000135f*W*W*(.35f+2.1f*k*k)*expf(-v*.055f)/(rad*rad)*4.6f;if(I>3)I=3;int x0=(int)floorf(sx-rad-2),x1=(int)ceilf(sx+rad+2),y0=(int)floorf(sy-rad-2),y1=(int)ceilf(sy+rad+2);for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){if(x<0||y<0||x>=W||y>=Ht)continue;float d=hypotf(x+.5f-sx,y+.5f-sy);float m=ss(rad+.7f,rad-.7f,d);if(m<=0)continue;float*q=PF+3*((size_t)y*W+x);q[0]+=c.x*I*m;q[1]+=c.y*I*m;q[2]+=c.z*I*m;}}}
static v3 particles(float x,float y,rng*r){v3 o=mix(H(0x050a1a),H(0x0c1e44),ss(1.1f,-.2f,y));o=mix(o,H(0x040814),ss(-.1f,-1.1f,y));o=add(o,mul(H(0x1b58b8),.30f*expf(-powf((y+.06f)*3.6f,2))));int px=(int)((x+.5f)*PW),py=(int)((.5f*PHH/(float)PW-y)*PW);px=px<0?0:px>=PW?PW-1:px;py=py<0?0:py>=PHH?PHH-1:py;float*q=PF+3*((size_t)py*PW+px);return add(o,V3(q[0],q[1],q[2]));}
typedef v3(*scene)(float,float,rng*);
static const struct{const char*n;scene f;int spp;float ex,bloom;void(*init)(int,int);}S[]={
 {"ocean",ocean,6,.95f,0,0},{"alpine",alpine,4,.95f,0,0},{"dunes",dunes,4,.92f,0,0},{"aurora",aurora,4,1.25f,0,0},{"clouds",cloudDay,2,.86f,0,0},{"moon",moon,3,1.12f,0,0},{"bloom",bloom,4,.92f,0,0},
 {"pines",pines,4,1.0f,.10f,0},{"leaf",leaf,6,1.0f,.05f,0},{"deepsea",deepsea,4,1.05f,.12f,deepsea_init},
 {"particles",particles,2,1.1f,.10f,particles_init},{"circuit",circuit,14,1.15f,.22f,board_init},{"wafer",wafer,8,1.0f,.08f,0},{"datahall",datahall,24,1.1f,.20f,0},{"fiber",fiber,2,1.1f,.22f,fiber_init},
 {"globe",globe,4,1.1f,.20f,globe_init},{"city",city,10,1.15f,.20f,0},{"processor",processor,6,1.1f,.22f,0},{"hexcore",hexcore,20,1.1f,.20f,0},{"lens",lens,6,1.0f,.08f,0}};
static float aces(float x){return sat(x*(2.51f*x+.03f)/(x*(2.43f*x+.59f)+.14f));}
/* wide soft glow: blur of a quarter-size copy at three widths */
static void blur1(float*a,int w,int h,int R){float*b=malloc(sizeof(float)*w*h*3);for(int p=0;p<3;p++){
 for(int y=0;y<h;y++)for(int k=0;k<3;k++){float s=0;for(int x=-R;x<=R;x++)s+=a[3*(y*w+(x<0?0:x>=w?w-1:x))+k];for(int x=0;x<w;x++){b[3*(y*w+x)+k]=s/(2*R+1);int q=x+R+1,z=x-R;s+=a[3*(y*w+(q>=w?w-1:q))+k]-a[3*(y*w+(z<0?0:z))+k];}}
 for(int x=0;x<w;x++)for(int k=0;k<3;k++){float s=0;for(int y=-R;y<=R;y++)s+=b[3*((y<0?0:y>=h?h-1:y)*w+x)+k];for(int y=0;y<h;y++){a[3*(y*w+x)+k]=s/(2*R+1);int q=y+R+1,z=y-R;s+=b[3*((q>=h?h-1:q)*w+x)+k]-b[3*((z<0?0:z)*w+x)+k];}}}free(b);}
static void glowpass(float*f,int W,int Ht,float amt){int w=(W+3)/4,h=(Ht+3)/4;float R[3]={W*.0022f,W*.0075f,W*.024f};float*o=calloc((size_t)w*h*3,4);for(int q=0;q<3;q++){float*a=calloc((size_t)w*h*3,4);for(int y=0;y<h;y++)for(int x=0;x<w;x++)for(int k=0;k<3;k++){float s=0;int n=0;for(int j=0;j<4;j++)for(int i=0;i<4;i++){int X=4*x+i,Y=4*y+j;if(X<W&&Y<Ht){float v=f[3*((size_t)Y*W+X)+k];s+=v>6?6:v;n++;}}a[3*(y*w+x)+k]=n?s/n:0;}
  int r=(int)ceilf(R[q]*.5f);blur1(a,w,h,r<1?1:r);for(int i=0;i<w*h*3;i++)o[i]+=a[i];free(a);}
 for(int y=0;y<Ht;y++)for(int x=0;x<W;x++){float u=(x+.5f)/4-.5f,v=(y+.5f)/4-.5f;int X=(int)floorf(u),Y=(int)floorf(v);float fx=u-X,fy=v-Y;for(int k=0;k<3;k++){float s=0;for(int j=0;j<2;j++)for(int i=0;i<2;i++){int a=X+i,b=Y+j;a=a<0?0:a>=w?w-1:a;b=b<0?0:b>=h?h-1:b;s+=o[3*(b*w+a)+k]*(i?fx:1-fx)*(j?fy:1-fy);}f[3*((size_t)y*W+x)+k]+=amt*s;}}free(o);}
int main(int c,char**v){if(c<4){fprintf(stderr,"render SCENE|all WIDTH HEIGHT [samples]\n");return 2;}int W=atoi(v[2]),Ht=atoi(v[3]);float sq=c>4?atof(v[4]):1;for(size_t k=0;k<sizeof S/sizeof*S;k++){if(strcmp(v[1],S[k].n)&&strcmp(v[1],"all"))continue;if(S[k].init)S[k].init(W,Ht);int n=(int)fmaxf(1,S[k].spp*sq);uint8_t*o=malloc((size_t)W*Ht*3);float*F0=malloc(sizeof(float)*W*Ht*3);
#pragma omp parallel for schedule(dynamic,4)
 for(int j=0;j<Ht;j++)for(int i=0;i<W;i++){rng r={h32((uint32_t)(j*7919+i)*2654435761u+k)};v3 a=V3(0,0,0);int g=(int)ceilf(sqrtf(n));int m=0;for(int s=0;s<n;s++,m++){float ox=n==1?.5f:((s%g)+rnd(&r))/g,oy=n==1?.5f:((s/g)+rnd(&r))/(ceilf(n/(float)g));v3 q=S[k].f((i+ox)/W-.5f,(.5f*Ht-(j+oy))/W,&r);float mx=fmaxf(q.x,fmaxf(q.y,q.z));if(mx>12)q=mul(q,12/mx);if(!(mx==mx))q=V3(0,0,0);a=add(a,q);}a=mul(a,S[k].ex/m);float*z=F0+3*((size_t)j*W+i);z[0]=a.x;z[1]=a.y;z[2]=a.z;}
 if(S[k].bloom>0)glowpass(F0,W,Ht,S[k].bloom);
 for(int j=0;j<Ht;j++)for(int i=0;i<W;i++){rng r={h32((uint32_t)(j*7919+i)*2654435761u+k+99)};float*z=F0+3*((size_t)j*W+i);for(int q=0;q<3;q++){float e=aces(z[q]*.72f);float t=e<=.0031308f?12.92f*e:1.055f*powf(e,1/2.4f)-.055f;float d=(rnd(&r)+rnd(&r)-1)*1.1f;o[3*((size_t)j*W+i)+q]=(uint8_t)clampf(t*255+d+.5f,0,255);}}
 char f[256];sprintf(f,"%s.ppm",S[k].n);FILE*F=fopen(f,"wb");fprintf(F,"P6\n%d %d\n255\n",W,Ht);fwrite(o,3,(size_t)W*Ht,F);fclose(F);free(o);free(F0);fprintf(stderr,"%s\n",S[k].n);}return 0;}
