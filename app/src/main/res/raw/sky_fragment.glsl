// The realistic sky, drawn for every pixel by the GPU (OpenGL ES 2). SkySurface.kt fills in the
// uniforms; SkyLook.kt says which values each weather has. p is the position on screen: x is 0 in the
// middle, y goes from 0 (bottom) to 1 (top).
precision highp float;
uniform vec2 R; uniform float T;
uniform vec2 O,W;  // when only a window of the screen is drawn: its bottom left corner and its size
uniform float S;   // how much it darkens behind the texts of the app
uniform vec3 top,hor,lit,sha,sunC,sunP;   // sunP: x, y, radius
uniform vec4 A;  // cover, sun, moon, stars
uniform vec4 B;  // rain, snow, hail, fog
uniform vec4 C;  // storm, frost, glass, overcast
float h1(vec2 p){vec3 q=fract(vec3(p.xyx)*.1031);q+=dot(q,q.yzx+33.33);return fract((q.x+q.y)*q.z);}
vec2 h2(vec2 p){return vec2(h1(p),h1(p+47.7));}
float ns(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*f*(f*(f*6.-15.)+10.);
 return mix(mix(h1(i),h1(i+vec2(1,0)),f.x),mix(h1(i+vec2(0,1)),h1(i+vec2(1,1)),f.x),f.y);}
const mat2 M=mat2(1.6,1.2,-1.2,1.6);
float fbm(vec2 p){float s=0.,a=.5;for(int i=0;i<6;i++){s+=a*ns(p);p=M*p+3.1;a*=.5;}return s;}
float fb3(vec2 p){float s=0.,a=.55;for(int i=0;i<3;i++){s+=a*ns(p);p=M*p+3.1;a*=.5;}return s;}
// Height of the cloud over a point of the sky plane
float cl(vec2 q){vec2 w=vec2(fb3(q*.8+T*.012),fb3(q*.8+9.-T*.01));return fbm(q+w*.9+vec2(T*.022,0.));}
// Lightning: straight pieces of several sizes, so it has angles and not waves
float jag(float y,float s){float i=floor(y);return mix(h1(vec2(i,s)),h1(vec2(i+1.,s)),y-i)-.5;}
float way(float y,float s){return jag(y*6.,s)*.13+jag(y*15.,s+1.)*.055+jag(y*37.,s+2.)*.024+jag(y*88.,s+3.)*.009;}
// Light of one channel at x distance v from it, given how steep it is there
float arc(float v,float slope,float w){float d=abs(v)/sqrt(1.+slope*slope);
 return smoothstep(w,w*.25,d)+.32*exp(-d/(w*2.6))+.07*exp(-d*24.);}
vec3 bolt(vec2 p,float id,float k){
 float x0=.03+.14*h1(vec2(id,3.)),s=id*11.+1.,y=p.y,h=.0012;
 float down=.86-k*7.;                                   // it opens its way from the cloud to the ground
 float m=x0+way(y,s)+(.8-y)*.1*(h1(vec2(id,8.))-.5);
 float on=smoothstep(.83,.77,y)*smoothstep(down-.02,down+.02,y);
 float l=on*arc(p.x-m,(way(y+h,s)-way(y-h,s))/(2.*h),mix(.0017,.0031,smoothstep(.2,.8,y)));
 float br=0.;
 for(int i=0;i<7;i++){float n=float(i),a=h1(vec2(id+n*7.,5.)),b=h1(vec2(id+n*3.,9.));
  float y0=.76-.075*n-.04*a,len=.07+.17*b*b+.03*a,t=(y0-y)/len;
  if(t<0.||t>1.)continue;
  float side=h1(vec2(id+n,21.))<.5?-1.:1.,sl=side*(.45+.75*a),bs=s+20.+n*5.;
  float bx=x0+way(y0,s)+(.8-y0)*.1*(h1(vec2(id,8.))-.5)+sl*(y0-y)+(way(y,bs)-way(y0,bs))*.75;
  float ds=(way(y+h,bs)-way(y-h,bs))/(2.*h)*.75-sl;
  br+=smoothstep(down-.02,down+.02,y)*arc(p.x-bx,ds,mix(.0021,.0009,t))*(1.-t*t)*(.75+.35*b);}
 br*=exp(-max(0.,k-.25)*3.);                                       // branches go out before the main channel
 float a=l+br;
 return vec3(.62,.66,1.)*a+vec3(.5,.45,.25)*smoothstep(.55,1.1,a);}
vec3 sky(vec2 p){
 float y=clamp(p.y,0.,1.);
 vec3 c=mix(hor,top,pow(smoothstep(.0,1.,y),.75));
 vec2 sd=p-sunP.xy;float r=length(sd);
 // stars and moon
 if(A.w>.01){vec2 g=p*46.;vec2 id=floor(g),o=h2(id)*.7+.15;float b=h1(id+7.);
  float s=smoothstep(.1*b+.03,0.,length(fract(g)-o))*step(.72,b)*(.55+.45*sin(T*(1.+2.*b)+b*90.));
  vec2 g2=p*100.;vec2 i2=floor(g2);s+=.35*smoothstep(.16,0.,length(fract(g2)-.5))*step(.93,h1(i2));
  float band=exp(-pow((p.x*.8+p.y-.95)*3.6,2.));
  c+=A.w*(s*vec3(.9,.95,1.)+band*fb3(p*7.)*vec3(.055,.06,.1));}
 if(A.z>.01){float R0=.068;vec2 m=sd/R0;float q=length(m);
  c+=A.z*vec3(.5,.6,.85)*(.16*exp(-r*7.)+.25*exp(-r*22.));
  if(q<1.05){float z=sqrt(max(0.,1.-q*q));vec3 n=vec3(m,z);
   float l=smoothstep(-.05,.6,dot(n,normalize(vec3(.75,.25,.55))));
   float mar=smoothstep(.4,.68,fbm(m*1.3+vec2(7.3,2.6)+.5*vec2(fb3(m*2.4),fb3(m*2.4+5.))))*.42+.16*fbm(m*7.+.4);
   c=mix(c,mix(c,vec3(1.,.97,.9)*(1.05-mar),.04+.96*l),smoothstep(1.02,.97,q)*A.z);}}
 // sun
 float glow=0.;
 if(A.y>.01){glow=A.y*(.55*exp(-r*5.)+.5*exp(-r*14.));
  c=1.-(1.-c)*(1.-min(sunC*glow,1.));c=mix(c,vec3(1.,.985,.94),A.y*smoothstep(sunP.z*1.9,sunP.z*.55,r));
  c=1.-(1.-c)*(1.-min(A.y*sunC*.024/(r+.03),1.));}
 // flash inside the clouds: rises and dies softly, once every 9 s
 float k=mod(T+5.,9.),id=floor((T+5.)/9.);float f=C.x*smoothstep(0.,.18,k)*exp(-max(0.,k-.18)*1.9);
 vec2 fp=vec2(.05,.74);
 // clouds on a plane seen from below, so they shrink towards the horizon
 float e=.42+max(p.y,-.2)*.9;float zs=mix(2.5,2.,C.w);vec2 q=vec2(p.x/e,-log(e)*1.75)*zs+vec2(3.,5.);
 float d=cl(q);
 vec2 ld=sd/(r+.2);
 vec2 q2=q-vec2(ld.x,-ld.y)*.13;
 float dl=cl(q2);
 float th=mix(.78,.28,A.x);
 float a=smoothstep(th,th+mix(.2,.3,C.w),d);
 float shade=clamp(.55+(d-dl)*3.2-(d-th)*mix(.9,.35,C.w),0.,1.);
 vec3 cc=mix(sha,lit,smoothstep(0.,1.,shade));
 cc=1.-(1.-cc)*(1.-min(sunC*glow*(1.-a*.55)*.8,1.));                         // light that leaks through thin edges
 cc+=A.z*vec3(.35,.42,.6)*exp(-r*6.)*(1.-a*.6);
 cc+=vec3(.6,.62,.86)*f*exp(-length((p-fp)*vec2(3.2,4.2)))*(.35+1.1*shade);
 cc=mix(cc,hor,(1.-smoothstep(.0,.42,p.y))*.65);
 c=mix(c,cc,a*mix(.95,1.,C.w)*smoothstep(-.1,.2,p.y));
 if(f>.004){vec3 b=bolt(p,id,k)*C.x*exp(-max(0.,k-.25)*2.6);c=1.-(1.-c)*(1.-min(b,1.));}
 // fog: sheets that slide over each other
 if(B.w>.01){float g1=fbm(vec2(p.x*1.6+T*.03,p.y*3.4-T*.006)),g2=fbm(vec2(p.x*2.6-T*.045,p.y*5.+7.));
  float g=smoothstep(.2,.8,g1*.6+g2*.4);
  c=mix(c,mix(sha,lit,g),B.w*clamp(.5+.55*g-.25*p.y,0.,.97));}
 return c;}
// Glass drops: xy bends the view, z how much of a drop there is
vec3 drops(vec2 p){vec3 o=vec3(0.);
 for(int i=0;i<2;i++){float n=i==0?17.:31.;vec2 g=p*n+float(i)*5.3,id=floor(g);vec2 h=h2(id+3.);
  float life=fract(T*.035+h1(id+9.));float s=(.1+.25*h.x*h.y)*smoothstep(0.,.08,life)*smoothstep(1.,.75,life);
  vec2 v=(fract(g)-.3-.4*h)*vec2(1.,.86);v.x+=(ns(g*3.)-.5)*.08;float l=length(v);
  if(h1(id+21.)<.42&&l<s)o=vec3(v/s,smoothstep(s,s*.8,l));}
 for(int i=0;i<2;i++){float n=i==0?6.:9.;float x=p.x*n+float(i)*.37,ix=floor(x);float h=h1(vec2(ix,float(i)+2.));
  float t=T*(.05+.05*h)+h*9.;float cyc=floor(t);t=fract(t);
  t=t+.055*sin(t*6.283*3.);                         // sticks and slips
  float yy=1.12-1.3*t;float cx=.5+(h1(vec2(ix,cyc))-.5)*.5+.09*sin(p.y*17.+h*30.)*.6;
  vec2 v=vec2((x-ix-cx)/n,(p.y-yy)*.8);float s=.0125+.007*h;float l=length(v);
  if(l<s)o=vec3(v/s,smoothstep(s,s*.8,l));
  else if(p.y>yy){float w=s*.55*exp(-(p.y-yy)*5.);float tr=smoothstep(w,w*.4,abs(v.x));
   float by=floor(p.y*70.);vec2 b=vec2(v.x,(fract(p.y*70.)-.5)/70.);float bs=.0045*h1(vec2(by,ix+cyc))*exp(-(p.y-yy)*2.5);
   if(length(b)<bs)o=vec3(b/bs,.9);else if(o.z<.1)o=vec3(v.x/w*.35,0.,tr*.3);}}
 return o;}
float rain(vec2 p){float s=0.;for(int i=0;i<5;i++){float f=float(i);
  vec2 q=p;q.x+=p.y*(.1+.015*f);q.x*=mix(34.,20.,smoothstep(.2,.5,B.x))+17.*f;float ix=floor(q.x);float h=h1(vec2(ix,f));
  q.y=p.y*(3.2+1.1*f)+T*(5.6+.5*f)*(.85+.3*h)+h*17.;float iy=floor(q.y),fy=fract(q.y);
  float r=h1(vec2(ix,iy+f*31.));float w=.045+.012*f;
  float x=abs(fract(q.x)-.25-.5*h1(vec2(iy,ix)));
  s+=step(r,.18+.62*B.x)*smoothstep(w*1.8,0.,x)*smoothstep(0.,.12,fy)*smoothstep(.62,.12,fy)*(.42-.06*f);}
 return s*smoothstep(0.,.62,B.x);}
float snow(vec2 p){float s=0.;for(int i=0;i<7;i++){float f=float(i);float n=5.+f*f*.75+f*2.;
  vec2 q=p*n;q.y+=T*(.42+.1*f);q.x+=sin(T*.35+f*2.+p.y*3.)*.45+f*3.7;vec2 id=floor(q);vec2 h=h2(id+f*13.);
  vec2 c=.25+.5*h+vec2(sin(T*(.6+h.x)+h.y*6.)*.12,0.);float d=length(fract(q)-c);
  float rr=.07+.09*h.y;float bl=i<2?.95:.6;
  s+=smoothstep(rr,rr*(1.-bl),d)*step(h1(id+f),.62)*(i<2?.42:.85-.06*f);}
 return s*B.y;}
float hail(vec2 p){float s=0.;for(int i=0;i<3;i++){float f=float(i);vec2 q=p;q.x+=p.y*.06;q.x*=13.+8.*f;float ix=floor(q.x),h=h1(vec2(ix,f+60.));
  float n=2.2+f;q.y=p.y*n+T*(3.6+.6*f)*(.9+.2*h)+h*13.;float iy=floor(q.y);float r=h1(vec2(ix,iy+f));
  vec2 v=vec2((fract(q.x)-.3-.4*h)/(13.+8.*f),(fract(q.y)-.5)/n);float rad=.0052-.001*f;
  v.y=v.y>0.?v.y*.3:v.y;
  s+=step(r,.5)*smoothstep(rad,rad*.45,length(v))*(v.y>0.?.6:1.)*(.95-.2*f);}
 return s*B.z;}
void main(){
 vec2 at=gl_FragCoord.xy+O;vec2 u=at/R;vec2 p=vec2((at.x-.5*R.x)/R.y,u.y);
 vec3 g=vec3(0.);if(C.z>.01){g=drops(p);g.z*=C.z;}
 vec2 pp=p-g.xy*g.z*vec2(.2,.26);
 vec3 c=sky(pp);
 if(B.x>.01){float mist=fb3(vec2(p.x*2.+T*.12,p.y*2.5+T*.5));c=mix(c,hor*1.05,B.x*.28*mist);
  c+=rain(p)*(1.-g.z)*(.34+.4*lit)*.8;}
 if(B.z>.01)c=mix(c,vec3(.93,.97,1.),min(1.,hail(p)));
 if(B.y>.01)c=mix(c,vec3(.97,.98,1.)*mix(.75,1.,lit.b),min(.95,snow(p)));
 if(g.z>.01){float rim=dot(g.xy,g.xy);
  c*=1.-.26*g.z*rim*smoothstep(-.6,.9,g.y);
  c+=g.z*(.16*smoothstep(-.1,-1.,g.y)+.75*smoothstep(.24,.06,length(g.xy-vec2(-.35,.42))))*(.25+.6*lit);}
 if(C.y>.01){vec2 wu=gl_FragCoord.xy/W;vec2 e2=min(wu,1.-wu)*W/R.y;float ed=min(e2.x,e2.y);
  float cr=abs(ns(p*24.)-.5)+abs(ns(M*p*31.)-.5)*.7+.5*fbm(p*14.);
  float fr=smoothstep(.17,0.,ed+.16*(cr-.3));c=mix(c,vec3(.8,.91,.98)*mix(.55,1.,lit.b),C.y*fr*(.3+.6*cr));}
 // soft shade under the texts, so white always reads
 c*=1.-S*smoothstep(.36,-.05,p.x+.24)*smoothstep(.42,.55,u.y)*smoothstep(1.05,.8,u.y)*dot(c,vec3(.33));
 c+=(h1(gl_FragCoord.xy+fract(T))-.5)/160.;
 gl_FragColor=vec4(c,1.);}
