package co.radio;
import android.graphics.*;
/* Efectos al estilo de los reproductores clásicos (Alquimia, Barras y ondas, Batería).
   Son versiones propias. Casi todos usan "retroalimentación": el cuadro anterior se deforma, se
   apaga un poco y encima se dibuja el sonido nuevo; de ahí salen las estelas, el humo y los túneles. */
class Efectos{
 static final String[]NOMBRES={"Alquimia: Aleatorio","Barras","Bruma marina","Tormenta de fuego","Ámbito","Batería: Selección aleatoria",
  "Esfera brillante","Danza de los círculos misteriosos","Perspectiva","Estrella nevada","Diente de león","Espiral profunda","Nación electrostática","Horizonte sinuoso",
  "Filo ocular","Matriz de gemas","Torbellino sepia","Intermitencia tenue","Túnel del tiempo","Caleidovisión","Nebulosa química","Loto","Turbulencia en verde",
  "Calma relativa","Espray onírico","Humo flotante","Expiración arácnida","La vida en fresa","Vuelta al mundo","El ojo del huracán","Ondulación musical"};
 static final int BATERIA=5;
 /* deformaciones del cuadro anterior */
 static final int ZOOM=0,ESPIRAL=1,ONDEO=2,SUBE=3,HORIZONTE=4,ANILLOS=5,GLOBO=6,VORTICES=7;
 static final int MX=10,MY=18;
 final float[]malla=new float[(MX+1)*(MY+1)*2],picos=new float[48],caida=new float[48];
 final Paint p=new Paint(3),copia=new Paint(3);final Path path=new Path();final PorterDuffXfermode aclarar=new PorterDuffXfermode(PorterDuff.Mode.LIGHTEN);
 Bitmap ayer,hoy;Canvas c;final Canvas lienzo=new Canvas();float w,h,cx,cy,m,t;int ultimo=-1,forma;long cambioForma;Visual v;
 Efectos(Visual v){this.v=v;p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}

 void dibujar(Canvas pantalla,int k,float W,float H){
  if(W<2||H<2)return;float esc=Math.min(1,560/Math.max(W,H));int bw=Math.max(2,(int)(W*esc)),bh=Math.max(2,(int)(H*esc));
  if(hoy==null||hoy.getWidth()!=bw||hoy.getHeight()!=bh){soltar();hoy=Bitmap.createBitmap(bw,bh,Bitmap.Config.ARGB_8888);ayer=Bitmap.createBitmap(bw,bh,Bitmap.Config.ARGB_8888);ultimo=-1;}
  if(ultimo!=k){hoy.eraseColor(0xff000000);ultimo=k;}
  w=bw;h=bh;cx=w/2;cy=h/2;m=Math.min(w,h);t+=1+v.bajos;
  Bitmap x=ayer;ayer=hoy;hoy=x;hoy.eraseColor(0xff000000);lienzo.setBitmap(hoy);c=lienzo;
  p.setStyle(Paint.Style.FILL);p.setShader(null);p.setXfermode(null);p.setAlpha(255);
  efecto(k);
  copia.setAlpha(255);pantalla.drawBitmap(hoy,null,new RectF(0,0,W,H),copia);}
 void soltar(){if(hoy!=null)hoy.recycle();if(ayer!=null)ayer.recycle();hoy=ayer=null;}

 int col(float tono,float sat,float luz,float alfa){tono%=360;if(tono<0)tono+=360;return Color.HSVToColor((int)(255*Math.max(0,Math.min(1,alfa))),new float[]{tono,sat,Math.max(0,Math.min(1,luz))});}
 static float sin(double a){return (float)Math.sin(a);}
 static float cos(double a){return (float)Math.cos(a);}
 /* valor de la onda del audio entre -1 y 1; f va de 0 a 1 */
 float onda(float f){byte[]o=v.onda;if(o==null||o.length<2)return 0;return ((o[(int)(Math.max(0,Math.min(1,f))*(o.length-1))]&255)-128)/128f;}
 float banda(float f){return v.b[Math.max(0,Math.min(47,(int)(f*47)))];}

 /* z = cuánto crece por cuadro, g = cuánto gira, queda = cuánto brillo conserva (0 a 255) */
 void estela(int tipo,float z,float g,int queda){int n=0;
  for(int j=0;j<=MY;j++)for(int i=0;i<=MX;i++){float x=i*w/MX,y=j*h/MY,dx=(x-cx)/m,dy=(y-cy)/m,r=(float)Math.hypot(dx,dy),s=1+z,a=g;
   if(tipo==ESPIRAL)a=g*(1.3f-Math.min(1.2f,r*1.3f));
   else if(tipo==ONDEO){float ox=1-(2f*i/MX-1)*(2f*i/MX-1),oy=1-(2f*j/MY-1)*(2f*j/MY-1);dx+=sin(dy*7+t*.03)*z*.5f*ox;dy+=cos(dx*6+t*.023)*z*.5f*oy;s=1;a=0;}
   else if(tipo==SUBE){float orilla=1-(2f*i/MX-1)*(2f*i/MX-1);dx+=sin(dy*9+t*.05)*g*orilla;dy-=z;s=1;a=0;}
   else if(tipo==HORIZONTE){float q=Math.abs(dy);dy*=1+z*(1+q*3);dx=(dx+sin(t*.05)*g*.012f)*(1+z*q*3);s=1;a=0;}
   else if(tipo==ANILLOS)s=1+z*(1+.9f*sin(r*22-t*.12));
   else if(tipo==GLOBO){dx+=g*Math.max(0,1-r*1.8f);s=1+z;a=0;}
   else if(tipo==VORTICES){float lado=dx<0?-1:1,ex=dx-lado*.25f,q=g*lado*Math.max(0,1-(float)Math.hypot(ex,dy)*1.6f);float nx=ex*cos(q)-dy*sin(q),ny=ex*sin(q)+dy*cos(q);dx=nx+lado*.25f;dy=ny;a=0;}
   float nx=(dx*cos(a)-dy*sin(a))*s,ny=(dx*sin(a)+dy*cos(a))*s;malla[n++]=cx+nx*m;malla[n++]=cy+ny*m;}
  copia.setAlpha(255);c.drawBitmapMesh(ayer,MX,MY,malla,0,null,0,copia);
  /* la malla no respeta la transparencia, así que el apagado se hace con un velo negro encima */
  c.drawColor(Math.max(4,250-queda)<<24);}
 /* gana el color más claro: brilla sin acumularse hasta quedar blanco */
 void luz(){p.setXfermode(aclarar);}
 void trazo(float grueso,int color){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1,grueso*m));p.setColor(color);}
 void relleno(int color){p.setStyle(Paint.Style.FILL);p.setColor(color);}
 /* la onda del audio enrollada en un círculo */
 void aro(float x,float y,float r,float fuerza,int lados){path.rewind();for(int i=0;i<=lados;i++){double a=i*6.28318/lados;float f=i<lados/2?i*2f/lados:2-i*2f/lados,q=(r+onda(f)*fuerza)*m,px=x+cos(a)*q,py=y+sin(a)*q;if(i==0)path.moveTo(px,py);else path.lineTo(px,py);}path.close();c.drawPath(path,p);}
 void linea(float y,float fuerza,float fase){path.rewind();for(int i=0;i<=80;i++){float f=i/80f,py=y+(onda(f)*fuerza+(fase==0?0:sin(f*7+fase)*.05f))*m;if(i==0)path.moveTo(0,py);else path.lineTo(f*w,py);}c.drawPath(path,p);}
 void halo(float x,float y,float r,int color){if(r<=0)return;p.setStyle(Paint.Style.FILL);p.setColor(-1);p.setShader(new RadialGradient(x,y,r*m,new int[]{color,color&0xffffff},null,Shader.TileMode.CLAMP));c.drawCircle(x,y,r*m,p);p.setShader(null);}
 void estrella(float x,float y,float r,int puntas,double giro,float hueco){path.rewind();for(int i=0;i<puntas*2;i++){double a=giro+i*Math.PI/puntas;float q=(i%2==0?r:r*hueco)*m;if(i==0)path.moveTo(x+cos(a)*q,y+sin(a)*q);else path.lineTo(x+cos(a)*q,y+sin(a)*q);}path.close();c.drawPath(path,p);}

 void efecto(int k){float B=v.bajos,P=v.pulso,H=v.tono*420;
  switch(k){
  case 0:{ /* Alquimia: figuras simétricas que cambian solas */
   long ya=System.currentTimeMillis();if(ya-cambioForma>9000){cambioForma=ya;forma=(forma+1+(int)(Math.random()*3))%4;}
   estela(forma==1?ESPIRAL:forma==2?ANILLOS:ZOOM,.022f+.02f*P,(forma%2==0?1:-1)*.03f,238);luz();int n=3+forma*2;
   for(int i=0;i<n;i++){double a=i*6.28318/n+t*.012;float x=cx+cos(a)*m*.16f,y=cy+sin(a)*m*.16f;trazo(.006f,col(H+i*360f/n+t*.4f,.85f,1,.8f));
    if(forma==0)aro(x,y,.07f+B*.09f,.09f,60);else if(forma==1)estrella(x,y,.05f+B*.13f,4,-a*2,.35f);else if(forma==2){c.drawLine(cx,cy,x+cos(a)*B*m*.3f,y+sin(a)*B*m*.3f,p);c.drawCircle(x,y,m*(.02f+B*.05f),p);}else{relleno(col(H+i*50,.8f,1,.5f));c.drawCircle(x,y,m*(.015f+banda(i/(float)n)*.07f),p);}}
   break;}
  case 1:{ /* Barras con picos que caen */
   float a=w/24,base=h*.84f,alto=h*.66f;p.setShader(new LinearGradient(0,base,0,base-alto,new int[]{0xff1565ff,0xff25d6a2,0xffffe14d,0xffff4b3e},null,Shader.TileMode.CLAMP));
   for(int i=0;i<24;i++){float q=Math.max(v.b[i*2],v.b[i*2+1])*alto+2;c.drawRect(i*a+1.5f,base-q,(i+1)*a-1.5f,base,p);if(q>=picos[i]){picos[i]=q;caida[i]=0;}else{caida[i]+=.12f;picos[i]=Math.max(2,picos[i]-caida[i]);}}
   p.setShader(null);relleno(0xffe8f0ff);for(int i=0;i<24;i++)c.drawRect(i*a+1.5f,base-picos[i]-5,(i+1)*a-1.5f,base-picos[i]-2,p);
   p.setAlpha(60);for(int i=0;i<24;i++){relleno(0x331f6bff);c.drawRect(i*a+1.5f,base+3,(i+1)*a-1.5f,base+3+picos[i]*.16f,p);}break;}
  case 2:{ /* Bruma marina */
   estela(SUBE,.012f+.01f*B,.006f,236);luz();float a=w/48;for(int i=0;i<48;i++){float q=v.b[i];p.setShader(null);relleno(col(188+q*36,.75f-q*.35f,.35f+q*.6f,.42f));c.drawRoundRect(new RectF(i*a,h*.86f-q*h*.32f,(i+1)*a,h*.87f),a/2,a/2,p);}
   trazo(.005f,col(190,.35f,1,.55f));linea(h*.87f,.06f,t*.03f);break;}
  case 3:{ /* Tormenta de fuego */
   estela(SUBE,.02f+.016f*B,.011f,232);luz();for(int i=0;i<48;i++){float q=v.b[i],x=(i+.5f)*w/48+sin(t*.2+i)*3;halo(x,h*.9f-q*h*.1f,.035f+q*.12f,col(4+q*40,1,.95f,.25f+q*.45f));}
   if(P>.3f)for(int i=0;i<7;i++){relleno(col(38,.6f,1,P));c.drawCircle((float)Math.random()*w,h*(.35f+(float)Math.random()*.5f),m*.006f,p);}break;}
  case 4:{ /* Ámbito: osciloscopio */
   trazo(.002f,0xff0d3a20);for(int i=1;i<10;i++){c.drawLine(i*w/10,0,i*w/10,h,p);c.drawLine(0,i*h/10,w,i*h/10,p);}
   luz();trazo(.022f,0x3330ff70);linea(cy,.55f,0);trazo(.007f,0xff5dff93);linea(cy,.55f,0);break;}
  case 6:{ /* Esfera brillante */
   estela(ZOOM,.012f,.01f,222);luz();float r=.2f+B*.1f;halo(cx,cy,r*2.1f,col(H+200,.8f,.9f,.28f+P*.3f));trazo(.004f,col(H+190,.45f,1,.7f));
   for(int i=0;i<7;i++){float q=cos(t*.02+i*Math.PI/7);c.drawOval(new RectF(cx-Math.abs(q)*r*m,cy-r*m,cx+Math.abs(q)*r*m,cy+r*m),p);}
   for(int i=1;i<6;i++){float y=-1+i/3f,q=(float)Math.sqrt(Math.max(0,1-y*y));c.drawOval(new RectF(cx-q*r*m,cy+y*r*m-q*r*m*.18f,cx+q*r*m,cy+y*r*m+q*r*m*.18f),p);}
   trazo(.006f,col(H+230,.5f,1,.8f));aro(cx,cy,r*1.12f,.1f,90);break;}
  case 7:{ /* Danza de los círculos misteriosos */
   estela(ESPIRAL,.006f,.035f,240);luz();for(int i=0;i<9;i++){double a=t*.018*(i%2==0?1:-1)+i*.698;float d=.14f+.2f*Math.abs(sin(t*.009+i*.8)),q=banda(i/9f);trazo(.005f,col(H+i*40,.75f,1,.75f));c.drawCircle(cx+cos(a)*d*m,cy+sin(a)*d*m*1.3f,m*(.02f+q*.09f),p);}break;}
  case 8:{ /* Perspectiva: suelo y techo que se acercan */
   estela(HORIZONTE,.07f+.04f*B,.4f,250);luz();for(int l=-1;l<=1;l+=2)for(int i=0;i<24;i++){float q=v.b[(int)(Math.abs(i-11.5f)*3)],x=cx+(i-11.5f)*w/30;relleno(col(H+i*9+(l>0?0:160),.85f,.5f+q*.5f,.35f+q*.6f));c.drawRect(x-w/80,cy+l*m*.012f-q*m*.035f,x+w/80,cy+l*m*.012f+q*m*.035f,p);}
   trazo(.003f,col(H+40,.3f,1,.5f));linea(cy,.05f,0);break;}
  case 9:{ /* Estrella nevada */
   estela(ZOOM,.014f,.004f,236);luz();c.save();c.rotate(t*.35f,cx,cy);for(int r=0;r<6;r++){c.save();c.rotate(r*60,cx,cy);trazo(.006f,col(200,.3f-P*.2f,1,.75f));float L=.16f+B*.16f;c.drawLine(cx,cy,cx+L*m,cy,p);
     for(int i=1;i<5;i++){float x=cx+L*m*i/5,q=(.015f+banda(i/6f)*.075f)*m;c.drawLine(x,cy,x+q*.6f,cy-q,p);c.drawLine(x,cy,x+q*.6f,cy+q,p);}c.restore();}c.restore();
   relleno(0xccffffff);for(int i=0;i<4;i++)c.drawCircle((float)Math.random()*w,(float)Math.random()*h,m*.004f,p);break;}
  case 10:{ /* Diente de león */
   estela(ZOOM,.01f+.01f*P,.003f,228);luz();for(int i=0;i<64;i++){double a=i*2.39996+t*.004;float q=v.b[i*47/63],r=(.08f+q*.26f)*m,x=cx+cos(a)*r,y=cy+sin(a)*r;trazo(.0018f,col(48+q*30,.3f,1,.35f));c.drawLine(cx,cy,x,y,p);halo(x,y,.012f+q*.018f,col(50,.18f,1,.9f));}
   halo(cx,cy,.05f+B*.04f,col(40,.7f,1,.8f));break;}
  case 11:{ /* Espiral profunda */
   estela(ESPIRAL,-.022f,.07f,244);luz();for(int b=0;b<3;b++){path.rewind();for(int i=0;i<=40;i++){double a=b*2.0944+t*.02+i*.075;float r=(.62f-i*.013f+onda(i/40f)*.07f)*m;if(i==0)path.moveTo(cx+cos(a)*r,cy+sin(a)*r);else path.lineTo(cx+cos(a)*r,cy+sin(a)*r);}trazo(.007f+B*.01f,col(H+b*70+t*.3f,.8f,1,.8f));c.drawPath(path,p);}break;}
  case 12:{ /* Nación electrostática: rayos entre polos */
   estela(ONDEO,.03f,.004f,206);luz();for(int r=0;r<5;r++){double a=r*1.2566+t*.006;float x0=cx,y0=cy,x1=cx+cos(a)*m*.46f,y1=cy+sin(a)*m*.62f;path.rewind();path.moveTo(x0,y0);float q=(.02f+banda(r/6f)*.13f)*m;for(int i=1;i<14;i++){float f=i/14f,e=q*sin(f*Math.PI);path.lineTo(x0+(x1-x0)*f+((float)Math.random()-.5f)*e*2,y0+(y1-y0)*f+((float)Math.random()-.5f)*e*2);}path.lineTo(x1,y1);
     trazo(.014f,col(250,.7f,1,.25f+B*.2f));c.drawPath(path,p);trazo(.004f,col(215,.3f,1,.95f));c.drawPath(path,p);halo(x1,y1,.05f+q/m*.5f,col(265,.6f,1,.6f));}halo(cx,cy,.09f+P*.08f,col(220,.35f,1,.8f));break;}
  case 13:{ /* Horizonte sinuoso */
   estela(HORIZONTE,.05f,.2f,250);luz();for(int i=0;i<3;i++){trazo(.006f+B*.006f,col(18+i*22+H*.2f,.85f,1,.6f));linea(cy+sin(t*.02+i)*m*.02f,.16f,t*.035f+i*1.7f);}break;}
  case 14:{ /* Filo ocular */
   estela(ANILLOS,.016f,.012f,234);luz();float ab=.13f+B*.12f;for(int i=0;i<40;i++){double a=i*.15708+t*.006;float q=v.b[i];trazo(.004f,col(150+q*70,.8f,1,.7f));c.drawLine(cx+cos(a)*.075f*m,cy+sin(a)*.075f*m,cx+cos(a)*(.09f+q*.12f)*m,cy+sin(a)*(.09f+q*.12f)*m,p);}
   path.rewind();path.moveTo(cx-.44f*m,cy);path.quadTo(cx,cy-ab*3*m,cx+.44f*m,cy);path.quadTo(cx,cy+ab*3*m,cx-.44f*m,cy);trazo(.008f,col(175,.4f,1,.85f));c.drawPath(path,p);p.setXfermode(null);relleno(0xff000000);c.drawCircle(cx,cy,m*(.05f+P*.025f),p);break;}
  case 15:{ /* Matriz de gemas */
   int nx=6;float a=w/nx;int ny=Math.max(1,(int)(h/a));float my=(h-ny*a)/2;for(int j=0;j<ny;j++)for(int i=0;i<nx;i++){float q=v.b[(i*7+j*5)%48],x=(i+.5f)*a,y=my+(j+.5f)*a,r=a*(.16f+q*.32f)/m;float T=H+(i+j)*26;
     relleno(col(T,.85f,.25f+q*.6f,1));estrella(x,y,r,3,t*.004+(i+j),.86f);relleno(col(T,.45f,.5f+q*.5f,.75f));path.rewind();path.moveTo(x,y);for(int e=0;e<3;e++){double g=t*.004+(i+j)+e*Math.PI/3;path.lineTo(x+cos(g)*r*m*.95f,y+sin(g)*r*m*.95f);}path.close();c.drawPath(path,p);relleno(col(T,.1f,1,q*.9f));c.drawCircle(x-r*m*.3f,y-r*m*.35f,r*m*.13f,p);}break;}
  case 16:{ /* Torbellino sepia */
   estela(ESPIRAL,.004f,.085f,243);luz();for(int i=0;i<12;i++){double a=t*.03+i*.5236;float q=banda(i/12f),r=(.12f+(i%4)*.09f)*m;halo(cx+cos(a)*r,cy+sin(a)*r,.02f+q*.055f,col(28+i%3*6,.62f,.95f,.5f));}trazo(.005f,col(36,.4f,1,.55f));aro(cx,cy,.3f,.16f,80);break;}
  case 17:{ /* Intermitencia tenue */
   estela(ZOOM,.003f,0,238);luz();for(int i=0;i<16;i++){float q=v.b[i*3],x=(((i*61)%97)/97f+sin(t*.006+i)*.05f)*w,y=(((i*37)%89)/89f+cos(t*.005+i*2)*.05f)*h;float br=Math.max(0,sin(t*.05+i*1.9))*q;if(br>.05f)halo(x,y,.05f+q*.13f,col(H+i*16,.45f,.9f,br*.3f));}break;}
  case 18:{ /* Túnel del tiempo */
   estela(ZOOM,.05f+.035f*B,.018f,240);luz();for(int i=0;i<30;i++){double a=i*.20944+t*.013;float q=v.b[i],r=.045f*m;relleno(col(H+i*12+t,.75f,1,.25f+q*.75f));c.drawCircle(cx+cos(a)*r,cy+sin(a)*r,m*(.003f+q*.008f),p);}trazo(.005f,col(H+t*.6f,.6f,1,P));c.drawCircle(cx,cy,m*.05f,p);break;}
  case 19:{ /* Caleidovisión */
   estela(ZOOM,.012f,.012f,226);luz();for(int s=0;s<12;s++){c.save();c.translate(cx,cy);c.rotate((s/2)*60+t*.12f);if(s%2==1)c.scale(1,-1);
     for(int i=0;i<5;i++){float q=banda(i/5f),d=(.09f+i*.075f)*m;double a=.26+sin(t*.013+i*1.3)*.24;relleno(col(H+i*62+t*.5f,.85f,1,.3f+q*.35f));path.rewind();float x=cos(a)*d,y=sin(a)*d,r=(.015f+q*.06f)*m;path.moveTo(x+r,y);path.lineTo(x,y+r*1.3f);path.lineTo(x-r,y);path.lineTo(x,y-r*.7f);path.close();c.drawPath(path,p);}c.restore();}break;}
  case 20:{ /* Nebulosa química */
   estela(VORTICES,0,.06f,245);luz();for(int i=0;i<6;i++){float q=banda(i/6f);double a=t*.011+i*1.047;halo(cx+cos(a)*m*.27f,cy+sin(a*1.6)*m*.42f,.05f+q*.15f,col(95+i*42,.85f,.8f,.09f+q*.15f));}trazo(.003f,col(120+H*.3f,.6f,1,.6f));aro(cx,cy,.17f,.2f,60);break;}
  case 21:{ /* Loto */
   estela(ZOOM,.012f,.006f,214);luz();for(int capa=0;capa<3;capa++){int n=8;float L=(.38f-capa*.1f)*(.55f+banda(capa*.25f)*.7f)*m,A=L*.24f;for(int i=0;i<n;i++){c.save();c.translate(cx,cy);c.rotate(i*45+capa*22.5f+t*.1f*(capa%2==0?1:-1));path.rewind();path.moveTo(0,0);path.quadTo(L*.5f,-A*1.6f,L,0);path.quadTo(L*.5f,A*1.6f,0,0);relleno(col(318+capa*16,.6f-capa*.12f,.8f,.16f));c.drawPath(path,p);trazo(.004f,col(325+capa*14,.4f,1,.65f));c.drawPath(path,p);c.restore();}}halo(cx,cy,.05f+B*.05f,col(50,.6f,1,.85f));break;}
  case 22:{ /* Turbulencia en verde */
   estela(ONDEO,.045f+.02f*B,.01f,242);luz();for(int i=0;i<4;i++){trazo(.005f+banda(i/4f)*.012f,col(105+i*18,.9f,.95f,.6f));linea(h*(.2f+i*.2f),.2f,t*.03f*(i%2==0?1:-1)+i);}break;}
  case 23:{ /* Calma relativa */
   p.setShader(new LinearGradient(0,0,0,h,new int[]{0xff071a38,0xff0f4664,0xff062030},null,Shader.TileMode.CLAMP));p.setStyle(Paint.Style.FILL);c.drawRect(0,0,w,h,p);p.setShader(null);luz();halo(cx,h*.3f,.16f+B*.05f,col(45,.25f,1,.55f));
   for(int k2=0;k2<7;k2++){float y=h*(.46f+k2*.075f),q=banda(k2/8f);path.rewind();path.moveTo(0,h);for(int i=0;i<=30;i++)path.lineTo(i*w/30,y+sin(i*.3+t*.012*(1+k2*.15f)+k2*1.4)*m*(.012f+q*.05f));path.lineTo(w,h);path.close();relleno(col(190+k2*5,.6f,.6f,.11f));c.drawPath(path,p);}break;}
  case 24:{ /* Espray onírico */
   estela(ONDEO,.016f,.012f,241);luz();for(int e=0;e<3;e++){double a=t*.017+e*2.0944;float ex=cx+cos(a)*m*.28f,ey=cy+sin(a*1.4)*m*.45f,q=banda(e*.28f);for(int i=0;i<16;i++){double g=Math.random()*6.283;float d=(float)(Math.random()*Math.random())*(.05f+q*.22f)*m;relleno(col(H+e*110+t*.4f,.6f,1,.6f));c.drawCircle(ex+cos(g)*d,ey+sin(g)*d,m*(.002f+(float)Math.random()*.006f),p);}}break;}
  case 25:{ /* Humo flotante */
   estela(SUBE,.008f+.006f*B,.013f,244);luz();for(int i=0;i<6;i++){float q=banda(i/7f),x=cx+(i-2.5f)*w*.13f+sin(t*.017+i*2)*w*.05f;halo(x,h*.88f,.06f+q*.11f,col(215+H*.15f,.16f,.85f,.05f+q*.17f));}break;}
  case 26:{ /* Expiración arácnida: telaraña que respira */
   estela(ZOOM,.008f,.002f,212);luz();float R=.36f+B*.14f;int n=12;for(int i=0;i<n;i++){double a=i*6.28318/n+t*.003;trazo(.003f,col(275,.25f,.95f,.5f));c.drawLine(cx,cy,cx+cos(a)*R*1.25f*m,cy+sin(a)*R*1.25f*m,p);}
   for(int k2=1;k2<8;k2++){float r=R*k2/7*(1+banda(k2/8f)*.22f)*m;path.rewind();for(int i=0;i<=n;i++){double a=i*6.28318/n+t*.003,md=a-3.14159/n;float x=cx+cos(a)*r,y=cy+sin(a)*r;if(i==0)path.moveTo(x,y);else path.quadTo(cx+cos(md)*r*.84f,cy+sin(md)*r*.84f,x,y);}trazo(.0035f,col(280+k2*9,.45f,1,.4f+banda(k2/8f)*.6f));c.drawPath(path,p);}halo(cx,cy,.035f+P*.04f,col(350,.8f,1,.9f));break;}
  case 27:{ /* La vida en fresa */
   estela(ESPIRAL,.013f,.016f,232);luz();for(int i=0;i<10;i++){double a=i*.6283+t*.008;float q=banda(i/10f),d=(.14f+q*.22f)*m;halo(cx+cos(a)*d,cy+sin(a)*d,.03f+q*.07f,col(345+i%3*9,.75f,1,.5f));}
   trazo(.007f,col(350,.65f,1,.8f));aro(cx,cy,.13f+B*.05f,.1f,70);relleno(col(52,.35f,1,.85f));for(int i=0;i<14;i++){double a=i*2.39996-t*.006;float d=(float)Math.sqrt(i/14f)*(.11f+B*.04f)*m;c.drawOval(new RectF(cx+cos(a)*d-m*.004f,cy+sin(a)*d-m*.008f,cx+cos(a)*d+m*.004f,cy+sin(a)*d+m*.008f),p);}break;}
  case 28:{ /* Vuelta al mundo: globo de puntos que gira */
   estela(GLOBO,.006f,.005f,205);luz();float R=.33f+P*.03f;halo(cx,cy,R*1.35f,col(210,.8f,.8f,.12f+B*.12f));for(int i=0;i<230;i++){double la=Math.asin(-1+2*(i+.5)/230),lo=i*2.39996+t*.014;float z=cos(la)*cos(lo);if(z<-.15f)continue;float q=v.b[i%48],r=R*(1+q*.16f)*m;relleno(col(205-q*150,.7f,.5f+.5f*Math.max(0,z),.45f+.55f*Math.max(0,z)));c.drawCircle(cx+cos(la)*sin(lo)*r,cy+sin(la)*r,m*(.003f+.008f*q+.002f*Math.max(0,z)),p);}break;}
  case 29:{ /* El ojo del huracán */
   estela(ESPIRAL,.012f,.11f,245);luz();for(int i=0;i<26;i++){double a=Math.random()*6.283;float r=(.1f+(float)Math.random()*.06f+B*.05f)*m,q=v.b[(int)(Math.random()*40)];trazo(.004f+q*.01f,col(205+q*25,.35f,.9f,.25f+q*.5f));c.drawArc(new RectF(cx-r,cy-r,cx+r,cy+r),(float)Math.toDegrees(a),24,false,p);}
   p.setXfermode(null);halo(cx,cy,.11f,0xff000000);break;}
  default:{ /* Ondulación musical */
   estela(ANILLOS,.02f,.002f,234);luz();for(int i=0;i<4;i++){trazo(.005f,col(H+i*48,.75f,1,.75f));aro(cx,cy,.05f+i*.05f+banda(i/5f)*.06f,.05f+i*.012f,72);}if(P>.75f){trazo(.013f,col(H+90,.35f,1,.8f));c.drawCircle(cx,cy,m*.1f,p);}}
  }}
}
