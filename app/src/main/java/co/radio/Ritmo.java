package co.radio;
import android.content.Context;import android.graphics.*;import android.os.*;import android.view.View;
/* Formas difuminadas al pie de la tarjeta que está sonando, en modo claro y oscuro.
   Son las de la sección de visualizaciones, adaptadas a una franja baja; cambian solas, al azar, según el ritmo.
   Siguen el sonido del propio reproductor. Se apagan en pausa, al detener, con otra ventana encima, fuera de la app y con el ahorro de batería. */
class Ritmo extends View{
 /* graves, medios y agudos */
 static final int[]CLARO={0x7c4dff,0xff4f9a,0x12bfc4},OSCURO={0x9d7bff,0xff6fae,0x3fe0e0};
 static final int FUERZA=88;      /* opacidad máxima, de 0 a 255 */
 static final long CADA=50;       /* 20 cuadros por segundo */
 static final String[]FORMAS={"Ondas","Barras","Barras con picos","Espejo","Ámbito","Aurora","Montañas","Partículas","Lluvia","Estrellas","Círculos","Bruma"};
 static final int[]VOZ={0,4,6},MOVIDA={1,2,3,7,9,10},SUAVE={0,5,8,11},MEDIA={0,1,3,6,8,10,11},TODAS={0,1,2,3,4,5,6,7,8,9,10,11};
 static final long DURA=12000;    /* cada cuánto cambia; espera un golpe de la música hasta 2 segundos más */
 static final int[]CORTE={1,6,47,230};
 /* compartidos: la lista rehace la tarjeta a menudo y la onda no debe saltar */
 static final float[]nivel=new float[3];static float fase,ver;static Ritmo actual;
 final String enlace;final int[]color;final Paint[]pinta={new Paint(1),new Paint(1),new Paint(1)};final Path onda=new Path();final float d;boolean vivo,foco;
 final Runnable paso=new Runnable(){public void run(){if(vivo)avanzar();}};
 Ritmo(Context c,String enlace,boolean oscuro){super(c);color=oscuro?OSCURO:CLARO;this.enlace=enlace;d=getResources().getDisplayMetrics().density;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
 static void revisar(){if(actual!=null)actual.mirar();}
 boolean suena(){Emisora e=ReproductorRadio.INSTANCE.getEmisoraActual();return e!=null&&enlace.equals(e.getStreaming())&&!ReproductorRadio.INSTANCE.getPausada();}
 boolean puede(){return isAttachedToWindow()&&foco&&isShown()&&!((PowerManager)getContext().getSystemService(Context.POWER_SERVICE)).isPowerSaveMode();}
 void mirar(){if(!vivo&&suena()&&puede()){vivo=true;Sonido.empezar();post(paso);}}
 void parar(){if(!vivo)return;vivo=false;removeCallbacks(paso);Sonido.terminar();}
 protected void onAttachedToWindow(){super.onAttachedToWindow();actual=this;foco=hasWindowFocus();mirar();}
 protected void onDetachedFromWindow(){super.onDetachedFromWindow();parar();if(!suena())ver=0;if(actual==this)actual=null;}
 public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);foco=f;if(f)mirar();}
 /* compartidos también: bandas, picos, historia y puntos */
 static final int N=48,FILAS=8;static final float[]b=new float[N],pico=new float[N],cae=new float[N];static final float[][]hist=new float[FILAS][N],pt=new float[36][5];
 static float techo,bajos,media,pulso,previo,energia,cambios;static int golpes,sig,forma,proxima=-1;static float mezcla=1;static long desde,fila;static final java.util.LinkedList<Integer>usadas=new java.util.LinkedList<Integer>();
 /* mira ritmo (golpes por segundo), fuerza y variación, igual que el modo Inteligente */
 static int[]grupo(float ritmo,float fuerza,float varia){return varia>.07f&&ritmo<1.2f?VOZ:ritmo>1.7f&&fuerza>.15f?MOVIDA:fuerza<.08f||ritmo<.8f?SUAVE:MEDIA;}
 /* al azar dentro del grupo, sin repetir las últimas */
 static int azar(int[]g){java.util.List<Integer>l=new java.util.ArrayList<Integer>();for(int x:g)if(x!=forma&&!usadas.contains(x))l.add(x);if(l.isEmpty())for(int x:g)if(x!=forma)l.add(x);return l.get((int)(Math.random()*l.size()));}
 static void decidir(long ahora){if(desde==0){desde=ahora;golpes=0;}
  if(proxima>=0){mezcla-=.12f;if(mezcla<=0){mezcla=0;usadas.add(forma);if(usadas.size()>2)usadas.removeFirst();forma=proxima;proxima=-1;}return;}
  mezcla=Math.min(1,mezcla+.1f);long va=ahora-desde;if(va<DURA||pulso<.9f&&va<DURA+2000)return;
  /* una de cada cuatro veces, cualquiera: que siempre haya variedad */
  proxima=azar(Math.random()<.25?TODAS:grupo(golpes*1000f/va,energia,cambios));golpes=0;desde=ahora;}
 static void analizar(byte[]f,long ahora){int n=f.length/2;float total=0,low=0;
  float alto=0;for(int i=0;i<N;i++){int a=(int)Math.pow(n*.7,i/48.0),z=Math.max(a+1,(int)Math.pow(n*.7,(i+1)/48.0));float m=0;for(int k=a;k<z&&k<n;k++)m=Math.max(m,(float)Math.hypot(f[2*k],f[2*k+1]));
   float v=Math.min(1,(float)(Math.log10(1+m)/2.1));total+=v;alto=Math.max(alto,v);v=Math.min(1,v*.95f/Math.max(.35f,techo));b[i]=Math.max(v,b[i]*.82f);if(i<8)low+=v/8*Math.max(.35f,techo)/.95f;
   if(b[i]>=pico[i]){pico[i]=b[i];cae[i]=0;}else{cae[i]+=.004f;pico[i]=Math.max(0,pico[i]-cae[i]);}}
  techo=Math.max(alto,techo*.99f); /* las emisoras flojas también llenan la franja */
  float e=total/N;cambios=cambios*.95f+Math.abs(e-previo)*.05f;previo=e;energia=energia*.95f+e*.05f;pulso*=.88f;
  if(low>media*1.18f&&low>.25f){if(pulso<.5f)golpes++;pulso=1;for(int i=0;i<6;i++)nuevo();}else if(Math.random()<e*.5f)nuevo();
  media=media*.9f+low*.1f;bajos=low;for(float[]q:pt)if(q[4]>0)q[4]-=.03f;
  if(ahora-fila>120){fila=ahora;for(int i=FILAS-1;i>0;i--)System.arraycopy(hist[i-1],0,hist[i],0,N);System.arraycopy(b,0,hist[0],0,N);}}
 /* x, deriva, tamaño, color, vida */
 static void nuevo(){float[]q=pt[sig++%pt.length];q[0]=(float)Math.random();q[1]=(float)Math.random()-.5f;q[2]=.4f+.6f*(float)Math.random();q[3]=sig%3;q[4]=1;}
 void avanzar(){boolean on=suena(),puede=puede();
  if(!puede){ver=0;parar();invalidate();return;}
  Sonido.leer(on);byte[]f=Sonido.tonos;float suma=0;long ahora=SystemClock.elapsedRealtime();analizar(f,ahora);
  for(int k=0;k<3;k++){float m=0;for(int i=CORTE[k];i<CORTE[k+1];i++)m=Math.max(m,(float)Math.hypot(f[2*i],f[2*i+1]));
   float v=Math.min(1,(float)Math.log10(1+m)/2.1f);nivel[k]+=(v-nivel[k])*(v>nivel[k]?.4f:.14f);suma+=v;}
  /* sin sonido de verdad (conectando, en pausa) se desvanece en menos de un segundo */
  boolean hay=on&&suma>.05f;if(hay)decidir(ahora);else desde=0;ver+=((hay?1:0)-ver)*(on?.15f:.3f);fase+=.05f+nivel[0]*.09f;
  if(!on&&ver<.02f){ver=0;parar();invalidate();return;}
  if(ver>.01f||hay)invalidate();postDelayed(paso,CADA);}
 protected void onSizeChanged(int w,int h,int a,int b){for(int k=0;k<3;k++)pinta[k].setShader(new LinearGradient(0,0,0,h,new int[]{color[k],0x59000000|color[k],0xff000000|color[k]},new float[]{0,.55f,1},Shader.TileMode.CLAMP));}
 final Paint raya=new Paint(1);final RectF caja=new RectF();float w,h,a;
 /* relleno que se difumina hacia arriba */
 Paint tinta(int k,float f){Paint p=pinta[k%3];p.setAlpha((int)(255*a*Math.min(1,f)));return p;}
 /* color liso, para líneas y puntos */
 Paint liso(int k,float f,float grueso){raya.setStyle(grueso>0?Paint.Style.STROKE:Paint.Style.FILL);raya.setStrokeWidth(grueso*d);raya.setStrokeCap(Paint.Cap.ROUND);raya.setStrokeJoin(Paint.Join.ROUND);raya.setColor(color[k%3]);raya.setAlpha((int)(255*a*Math.max(0,Math.min(1,f))));return raya;}
 void punto(Canvas c,float x,float y,float r,int k,float f){c.drawCircle(x,y,r*2.2f,liso(k,f*.3f,0));c.drawCircle(x,y,r,liso(k,f,0));}
 float seno(double x){return (float)Math.sin(x);}
 protected void onDraw(Canvas c){if(ver<.01f)return;w=getWidth();h=getHeight();a=FUERZA/255f*ver*mezcla;dibujar(c,forma);}
 void dibujar(Canvas c,int cual){switch(cual){
  case 1:case 2:{int n=32;float l=w/n;for(int i=0;i<n;i++){float v=b[i*N/n],y=h-h*(cual==2?.6f:.8f)*v-d;caja.set(i*l+l*.16f,y,(i+1)*l-l*.16f,h+l);c.drawRoundRect(caja,l*.34f,l*.34f,tinta(i*3/n,1));
     if(cual==2){float q=h-h*.62f*pico[i*N/n]-3*d;c.drawLine(i*l+l*.3f,q,(i+1)*l-l*.3f,q,liso(i*3/n,.8f,1.6f));}}break;}
  case 3:{int n=40;float l=w/n,m=h*.62f;for(int i=0;i<n;i++){int j=Math.abs(2*i-n+1)/2;float v=b[Math.min(N-1,j*2)]*h*.34f+d;c.drawLine(i*l+l/2,m-v,i*l+l/2,m+v,liso(j*3/(n/2),.62f,l*.5f/d));}break;}
  case 4:{byte[]o=Sonido.onda;for(int k=2;k>=0;k--){onda.rewind();for(int i=0;i<=72;i++){float x=i/72f,y=h*.64f+((o[(int)(x*(o.length-1))]&255)-128)/128f*h*(.3f-.07f*k)*seno(x*3.1416);if(i==0)onda.moveTo(0,y);else onda.lineTo(x*w,y);}c.drawPath(onda,liso(k,k==0?.9f:.45f,k==0?1.8f:3+2*k));}break;}
  case 5:for(int k=0;k<4;k++){float v=nivel[k%3];onda.rewind();for(int i=0;i<=24;i++){double x=i/24.;float y=h*(1.02f-k*.07f)-h*(.04f+.17f*v)*(1+seno(x*(4+k)+fase*.5*(k%2==0?1:-1)+k*1.7));if(i==0)onda.moveTo(0,y);else onda.lineTo((float)x*w,y);}
    for(int g=3;g>0;g--)c.drawPath(onda,liso(k,.16f,(3+5*v)*g));}break;
  case 6:for(int k=FILAS-1;k>=0;k-=2){onda.rewind();onda.moveTo(0,h);for(int i=0;i<=24;i++){float v=(hist[k][Math.min(N-1,i*2)]+hist[k][Math.min(N-1,i*2+1)])/2;onda.lineTo(i*w/24,h-h*(.05f+k*.045f)-h*.5f*v);}onda.lineTo(w,h);onda.close();c.drawPath(onda,tinta(k/2,.5f+.06f*(FILAS-k)));}break;
  case 7:for(float[]q:pt)if(q[4]>0){float v=1-q[4];punto(c,(q[0]+q[1]*.12f*v)*w,h-h*.85f*v*(.6f+.4f*q[2]),d*(1.6f+2.4f*q[2]),(int)q[3],Math.min(1,q[4]*3));}c.drawRect(0,h-h*.3f*nivel[0],w,h,tinta(0,.35f));break;
  case 8:{int n=24;for(int k=0;k<FILAS;k++)for(int i=0;i<n;i++){float v=hist[k][i*2];if(v>.15f)c.drawCircle((i+.5f)*w/n,h*(.1f+k*.12f),d*(.8f+2.4f*v),liso(i*3/n,v*(.3f+.09f*k),0));}break;}
  case 9:for(float[]q:pt)if(q[4]>0){float v=1-q[4],x=w/2+(q[0]-.5f)*w*(.15f+1.2f*v),y=h*(.3f+.62f*q[2])+q[1]*h*.2f*v,l=(q[0]<.5f?-1:1)*w*(.02f+.1f*v);c.drawLine(x,y,x+l,y,liso((int)q[3],Math.min(1,q[4]*3),1.6f+1.8f*q[2]));}break;
  case 10:for(float[]q:pt)if(q[4]>0){float v=1-q[4],z=h*(.12f+.75f*v)*q[2];c.drawCircle(q[0]*w,h*.92f,z,liso((int)q[3],q[4]*1.1f,1.8f));c.drawCircle(q[0]*w,h*.92f,z*.55f,liso((int)q[3],q[4]*.35f,0));}break;
  case 11:for(int i=0;i<9;i++){float v=b[i*5],x=(i+.5f)*w/9+seno(fase*.5+i)*w*.03f,z=h*(.35f+.6f*v);for(int g=4;g>0;g--)c.drawOval(x-z*g*.55f,h-z*g*.23f,x+z*g*.55f,h+z*g*.23f,liso(i,.2f,0));}break;
  default:for(int k=0;k<3;k++){float alto=h*(.16f+.62f*nivel[k]);onda.rewind();onda.moveTo(0,h);
   for(int i=0;i<=24;i++){double x=i/24.;double s=.5+.3*Math.sin(x*(5+k*2.2)+fase*(k==1?-1:1)+k*2.1)+.2*Math.sin(x*(9+k*3)-fase*.7+k);onda.lineTo((float)(x*w),(float)(h-alto*s));}
   onda.lineTo(w,h);onda.close();c.drawPath(onda,tinta(k,.45f+.55f*nivel[k]));}}}
}
