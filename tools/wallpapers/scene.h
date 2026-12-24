#include <math.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <stdint.h>
typedef struct{float x,y;}v2; typedef struct{float x,y,z;}v3;
#define V2(a,b) ((v2){(a),(b)})
#define V3(a,b,c) ((v3){(a),(b),(c)})
static inline v3 add(v3 a,v3 b){return V3(a.x+b.x,a.y+b.y,a.z+b.z);} static inline v3 sub(v3 a,v3 b){return V3(a.x-b.x,a.y-b.y,a.z-b.z);}
static inline v3 mul(v3 a,float s){return V3(a.x*s,a.y*s,a.z*s);} static inline v3 mulv(v3 a,v3 b){return V3(a.x*b.x,a.y*b.y,a.z*b.z);}
static inline float dot(v3 a,v3 b){return a.x*b.x+a.y*b.y+a.z*b.z;} static inline float len(v3 a){return sqrtf(dot(a,a));}
static inline v3 norm(v3 a){return mul(a,1.f/(len(a)+1e-20f));} static inline v3 cross(v3 a,v3 b){return V3(a.y*b.z-a.z*b.y,a.z*b.x-a.x*b.z,a.x*b.y-a.y*b.x);}
static inline float clampf(float x,float a,float b){return x<a?a:x>b?b:x;} static inline float sat(float x){return clampf(x,0,1);}
static inline float mixf(float a,float b,float t){return a+(b-a)*t;} static inline v3 mix(v3 a,v3 b,float t){return V3(mixf(a.x,b.x,t),mixf(a.y,b.y,t),mixf(a.z,b.z,t));}
static inline float ss(float a,float b,float x){x=sat((x-a)/(b-a));return x*x*(3-2*x);} static inline float fr(float x){return x-floorf(x);}
static inline v3 reflectv(v3 d,v3 n){return sub(d,mul(n,2*dot(d,n)));}
static inline uint32_t h32(uint32_t x){x^=x>>16;x*=0x7feb352d;x^=x>>15;x*=0x846ca68b;x^=x>>16;return x;}
static inline float hi(int a,int b,int c){return h32((uint32_t)a*73856093u^(uint32_t)b*19349663u^(uint32_t)c*83492791u)*(1.f/4294967296.f);}
/* sRGB hex to linear */
static inline float lin(float c){return c<=.04045f?c/12.92f:powf((c+.055f)/1.055f,2.4f);}
static inline v3 H(uint32_t c){return V3(lin(((c>>16)&255)/255.f),lin(((c>>8)&255)/255.f),lin((c&255)/255.f));}
static inline float n2(float x,float y){int ix=(int)floorf(x),iy=(int)floorf(y);float fx=x-ix,fy=y-iy;float ux=fx*fx*fx*(fx*(fx*6-15)+10),uy=fy*fy*fy*(fy*(fy*6-15)+10);
 return mixf(mixf(hi(ix,iy,1),hi(ix+1,iy,1),ux),mixf(hi(ix,iy+1,1),hi(ix+1,iy+1,1),ux),uy);}
static inline float n3(v3 p){int ix=(int)floorf(p.x),iy=(int)floorf(p.y),iz=(int)floorf(p.z);float fx=p.x-ix,fy=p.y-iy,fz=p.z-iz;fx=fx*fx*(3-2*fx);fy=fy*fy*(3-2*fy);fz=fz*fz*(3-2*fz);
 float a=mixf(mixf(hi(ix,iy,iz),hi(ix+1,iy,iz),fx),mixf(hi(ix,iy+1,iz),hi(ix+1,iy+1,iz),fx),fy),b=mixf(mixf(hi(ix,iy,iz+1),hi(ix+1,iy,iz+1),fx),mixf(hi(ix,iy+1,iz+1),hi(ix+1,iy+1,iz+1),fx),fy);return mixf(a,b,fz);}
static inline float fbm2(float x,float y,int o){float s=0,a=.5f;for(int i=0;i<o;i++){s+=a*n2(x,y);float t=x*1.6f+y*1.2f+13.7f;y=-x*1.2f+y*1.6f+5.1f;x=t;a*=.5f;}return s;}
static inline float fbm3(v3 p,int o){float s=0,a=.5f;for(int i=0;i<o;i++){s+=a*n3(p);p=V3(p.y*1.62f+p.z*1.2f+3.1f,-p.x*1.62f+p.y*.72f+1.7f,-p.x*1.2f+p.z*1.62f+p.y*.2f+9.2f);a*=.5f;}return s;}
/* seeds a small per-sample random stream */
typedef struct{uint32_t s;}rng; static inline float rnd(rng*r){r->s=r->s*747796405u+2891336453u;return h32(r->s)*(1.f/4294967296.f);}
static inline v3 cosdir(v3 n,rng*r){float a=6.2831853f*rnd(r),z=2*rnd(r)-1,q=sqrtf(fmaxf(0,1-z*z));return norm(add(n,V3(q*cosf(a),q*sinf(a),z)));}
static inline v3 pal(const v3*c,int n,float t){t=sat(t)*(n-1);int i=(int)t;if(i>=n-1)return c[n-1];float f=t-i;return mix(c[i],c[i+1],f*f*(3-2*f));}
