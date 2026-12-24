package co.radio;
import android.app.*;import android.content.*;import android.graphics.*;import android.view.*;import android.widget.*;import java.util.*;
/* Animaciones que siguen el audio real de la emisora. Tocar la pantalla cambia de modo. */
class Visual extends View{
 static final String[]MODOS={"Barras","Espejo","Onda","Círculo","Partículas","Túnel","Aurora","Estrellas","Mandala","Montañas","Lluvia","Aleatorio","Inteligente","Carátula del álbum"};
 static final int CARA=13,EF=14,BAT=EF+Efectos.BATERIA,TOTAL=EF+Efectos.NOMBRES.length;final Efectos efectos=new Efectos(this);
 static String nombre(int i){return i<EF?MODOS[i]:Efectos.NOMBRES[i-EF];}
 static boolean auto(int i){return i==11||i==12||i==BAT;}
 static void mostrar(final Activity a){
  if(ReproductorRadio.INSTANCE.getEmisoraActual()==null){Toast.makeText(a,"Primero pon una emisora",0).show();return;}
  final Dialog d=new Dialog(a,android.R.style.Theme_Black_NoTitleBar_Fullscreen);final Visual v=new Visual(a);
  v.iniciar();
  d.setContentView(v);d.setOnDismissListener(new DialogInterface.OnDismissListener(){public void onDismiss(DialogInterface x){v.parar();}});
  d.getWindow().addFlags(128);d.show();}
 boolean vivo;long lectura;byte[]onda;final float[]b=new float[48];float bajos,media,pulso,tono=.5f,giro;int modo,sel;
 long cambio,inicio;float energia,cambios,previo;int golpes;final float[][]hist=new float[28][48];long fila;final Paint p=new Paint(1);
 final float[][]pt=new float[140][5];int sig;
 Visual(Context c){super(c);sel=c.getSharedPreferences("p",0).getInt("vis",12);if(sel<0||sel>=TOTAL)sel=12;modo=auto(sel)?0:sel;cambio=inicio=System.currentTimeMillis();
  setOnClickListener(new OnClickListener(){public void onClick(View v){elegir((sel+1)%TOTAL);}});
  setOnLongClickListener(new OnLongClickListener(){public boolean onLongClick(View v){menu();return true;}});}
 /* lista por grupos; -1 marca un título */
 void menu(){final List<String>t=new ArrayList<String>();final List<Integer>n=new ArrayList<Integer>();
  Object[][]g={{"CANCIÓN",CARA,CARA},{"AUTOMÁTICOS",11,12},{"ALQUIMIA",EF,EF},{"BARRAS Y ONDAS",EF+1,EF+4},{"BATERÍA",EF+5,TOTAL-1},{"DE LA APP",0,10}};
  for(Object[]x:g){t.add((String)x[0]);n.add(-1);for(int i=(Integer)x[1];i<=(Integer)x[2];i++){t.add(nombre(i).replaceFirst("^(Alquimia|Batería): ",""));n.add(i);}}
  final float d=getResources().getDisplayMetrics().density;
  BaseAdapter ad=new BaseAdapter(){public int getCount(){return t.size();}public Object getItem(int i){return t.get(i);}public long getItemId(int i){return i;}public boolean areAllItemsEnabled(){return false;}public boolean isEnabled(int i){return n.get(i)>=0;}
   public View getView(int i,View v,ViewGroup p){TextView x=new TextView(getContext());boolean h=n.get(i)<0;x.setText((n.get(i)==sel?"●  ":"")+t.get(i));x.setTextSize(h?12:16);x.setLetterSpacing(h?.12f:0);x.setTextColor(h?0xff7f8cff:0xffeceef5);x.setPadding((int)(24*d),(int)((h?18:12)*d),(int)(24*d),(int)((h?6:12)*d));return x;}};
  AlertDialog a=new AlertDialog.Builder(getContext(),android.R.style.Theme_Material_Dialog_Alert).setTitle("Visualizaciones").setAdapter(ad,new DialogInterface.OnClickListener(){public void onClick(DialogInterface q,int i){if(n.get(i)>=0)elegir(n.get(i));}}).create();a.show();a.getListView().setSelection(Math.max(0,n.indexOf(sel)-3));}
 void elegir(int i){sel=i;if(!auto(i))modo=i;else if(modo>10)modo=0;cambio=0;getContext().getSharedPreferences("p",0).edit().putInt("vis",i).apply();invalidate();}
 /* Aleatorio cambia cada 15 s. Inteligente mira los últimos segundos: ritmo, fuerza y variación del sonido. */
 void decidir(){long ahora=System.currentTimeMillis();if(!auto(sel)||ahora-cambio<(cambio==0?0:sel==12?12000:15000))return;
  if(sel==11){int x=modo;while(x==modo||x==11||x==12||x==CARA||x==BAT)x=(int)(Math.random()*TOTAL);modo=x;}
  else if(sel==BAT){int x=modo;while(x==modo)x=BAT+1+(int)(Math.random()*(TOTAL-BAT-1));modo=x;}
  else{if(ahora-inicio<4000){return;}float seg=Math.max(1,(ahora-inicio)/1000f),ritmo=golpes/seg,fuerza=energia,varia=cambios;
   int[]grupo;
   if(varia>.07f&&ritmo<1.2f)grupo=new int[]{2,9};            /* voz: noticias, locución */
   else if(ritmo>1.8f&&fuerza>.4f)grupo=new int[]{4,7,5};     /* música muy movida */
   else if(fuerza<.3f||ritmo<.8f)grupo=new int[]{6,10,3};     /* música suave */
   else grupo=new int[]{0,8,1,3};
   int i=0;for(int k=0;k<grupo.length;k++)if(grupo[k]==modo)i=k+1;modo=grupo[i%grupo.length];golpes=0;inicio=ahora;}
  cambio=ahora;}
 void iniciar(){Sonido.empezar();vivo=true;}
 void parar(){vivo=false;Sonido.terminar();efectos.soltar();}
 /* agrupa las frecuencias en 48 bandas, mide los graves (ritmo) y el centro del espectro (tono) */
 void analizar(byte[]f){int n=f.length/2;float total=0,pos=0,low=0;
  for(int i=0;i<48;i++){int a=(int)Math.pow(n*.7,i/48.0),z=Math.max(a+1,(int)Math.pow(n*.7,(i+1)/48.0));float m=0;
   for(int k=a;k<z&&k<n;k++)m=Math.max(m,(float)Math.hypot(f[2*k],f[2*k+1]));
   float v=Math.min(1,(float)(Math.log10(1+m)/2.1));b[i]=Math.max(v,b[i]*.82f);total+=v;pos+=v*i;if(i<8)low+=v/8;}
  float e=total/48;cambios=cambios*.95f+Math.abs(e-previo)*.05f;previo=e;energia=energia*.95f+e*.05f;
  if(System.currentTimeMillis()-fila>70){fila=System.currentTimeMillis();for(int i=27;i>0;i--)hist[i]=hist[i-1];hist[0]=b.clone();}
  if(total>.5f)tono+=(pos/total/47-tono)*.08f;
  if(low>media*1.18f&&low>.25f){if(pulso<.5f)golpes++;pulso=1;for(int i=0;i<10;i++){float[]q=pt[sig++%pt.length];double g=Math.random()*6.283;float s=(float)(.006+Math.random()*.02);
     q[0]=0;q[1]=0;q[2]=(float)Math.cos(g)*s;q[3]=(float)Math.sin(g)*s;q[4]=1;}}
  media=media*.9f+low*.1f;bajos=low;}
 int color(float x,int alfa){return Color.HSVToColor(alfa,new float[]{(tono*420+x*130)%360,.8f,1});}
 String corta(String s,float ancho){if(p.measureText(s)<=ancho)return s;int n=s.length();while(n>1&&p.measureText(s,0,n)>ancho-p.measureText("…"))n--;return s.substring(0,n).trim()+"…";}
 Bitmap logo;String logoDe="";
 /* carátula de la canción con el sonido alrededor; si no hay, el logo de la emisora */
 void caratula(Canvas c,float w,float h,float m){float cx=w/2,cy=h*.44f,l=m*(.33f+.012f*pulso);Bitmap b=Cancion.caratula;Emisora e=ReproductorRadio.INSTANCE.getEmisoraActual();
  if(b==null&&e!=null){if(!logoDe.equals(e.getStreaming())){logoDe=e.getStreaming();logo=null;String a=Logos.incluido(getContext(),logoDe);if(a!=null)try{logo=BitmapFactory.decodeStream(getContext().getAssets().open(a.substring(6)));}catch(Exception x){}}b=logo;}
  p.setStrokeWidth(m*.011f);for(int i=0;i<96;i++){int k=i<48?i:95-i;double g=i*6.28318/96-1.5708;float x=(float)Math.cos(g),y=(float)Math.sin(g),r=l*1.44f,q=r+b(k)*m*.07f;p.setColor(color(k/48f,230));c.drawLine(cx+x*r,cy+y*r,cx+x*q,cy+y*q,p);}
  RectF o=new RectF(cx-l,cy-l,cx+l,cy+l);Path rec=new Path();rec.addRoundRect(o,m*.04f,m*.04f,Path.Direction.CW);c.save();c.clipPath(rec);
  if(b!=null){p.setColor(-1);c.drawRect(o,p);float f=Math.max(o.width()/b.getWidth(),o.height()/b.getHeight()),bw=b.getWidth()*f/2,bh=b.getHeight()*f/2;p.setFilterBitmap(true);c.drawBitmap(b,null,new RectF(cx-bw,cy-bh,cx+bw,cy+bh),p);}
  else{p.setShader(new LinearGradient(o.left,o.top,o.right,o.bottom,color(0,255),color(.8f,255),Shader.TileMode.CLAMP));c.drawRect(o,p);p.setShader(null);p.setColor(-1);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(l);c.drawText("♫",cx,cy+l*.35f,p);}
  c.restore();p.setTextAlign(Paint.Align.CENTER);p.setColor(-1);float y=Math.min(h*.86f,cy+l*1.44f+m*.17f);
  if(Cancion.hay()){p.setTextSize(m*.058f);c.drawText(corta(Cancion.titulo,w*.9f),cx,y,p);p.setTextSize(m*.044f);p.setColor(0xffc9cff5);c.drawText(corta(Cancion.artista,w*.9f),cx,y+m*.065f,p);}
  else{p.setTextSize(m*.042f);p.setColor(0xffc9cff5);c.drawText("La emisora no informa qué canción suena",cx,y,p);}}
 float b(int i){return b[Math.max(0,Math.min(47,i))];}
 /* 20 veces por segundo mira qué está sonando; la app lee su propio reproductor, nunca el micrófono */
 void leer(){long t=android.os.SystemClock.elapsedRealtime();if(!vivo||t-lectura<50)return;lectura=t;ReproductorRadio r=ReproductorRadio.INSTANCE;Sonido.leer(r.getEmisoraActual()!=null&&!r.getPausada());onda=Sonido.onda;analizar(Sonido.tonos);}
 protected void onDraw(Canvas c){leer();float w=getWidth(),h=getHeight(),cx=w/2,cy=h/2,m=Math.min(w,h);
  c.drawColor(Color.HSVToColor(new float[]{(tono*420+200)%360,.7f,.07f+.12f*pulso}));giro+=.4f+bajos*3;pulso*=.88f;decidir();
  p.setStyle(Paint.Style.FILL);p.setStrokeCap(Paint.Cap.ROUND);
  if(modo>=EF)efectos.dibujar(c,modo-EF,w,h);
  else if(modo==CARA)caratula(c,w,h,m);
  else if(modo<2){float a=w/48;for(int i=0;i<48;i++){p.setColor(color(i/48f,255));float alto=b[i]*h*(modo==0?.7f:.38f)+4;float base=modo==0?h*.85f:cy;
     c.drawRoundRect(new RectF(i*a+2,base-alto,(i+1)*a-2,modo==0?base:base+alto),a/2,a/2,p);}}
  else if(modo==2&&onda!=null){p.setStyle(Paint.Style.STROKE);for(int k=0;k<3;k++){p.setColor(color(k*.35f,255-k*80));p.setStrokeWidth(m*.008f*(k+1));Path path=new Path();
     for(int i=0;i<200;i++){float y=cy+((onda[i*(onda.length-1)/199]&255)-128)/128f*h*.3f*(1+k*.35f);if(i==0)path.moveTo(0,y);else path.lineTo(i*w/199,y);}c.drawPath(path,p);}}
  else if(modo==3){float r=m*(.2f+.07f*pulso);p.setColor(color(0,90));c.drawCircle(cx,cy,r*.85f,p);p.setStrokeWidth(m*.012f);
    for(int i=0;i<96;i++){int k=i<48?i:95-i;double g=i*6.283/96+giro*.01;float l=r+b[k]*m*.25f;p.setColor(color(k/48f,255));
     c.drawLine(cx+(float)Math.cos(g)*r,cy+(float)Math.sin(g)*r,cx+(float)Math.cos(g)*l,cy+(float)Math.sin(g)*l,p);}}
  else if(modo==4){for(float[]q:pt){if(q[4]<=0)continue;q[0]+=q[2]*(1+bajos);q[1]+=q[3]*(1+bajos);q[4]-=.015f;p.setColor(color((float)Math.hypot(q[0],q[1]),(int)(255*Math.max(0,q[4]))));c.drawCircle(cx+q[0]*m,cy+q[1]*m,m*.018f*q[4],p);}
    p.setColor(color(.5f,180));c.drawCircle(cx,cy,m*(.06f+.12f*bajos),p);}
  else if(modo==5){p.setStyle(Paint.Style.STROKE);for(int k=0;k<12;k++){float f=((k+giro*.04f)%12)/12;float r=m*.75f*f*(1+b[k*3]*.35f);p.setStrokeWidth(2+f*m*.02f);p.setColor(color(k/12f,(int)(255*(1-f*.6f))));
     Path path=new Path();for(int i=0;i<=6;i++){double g=i*1.0472+giro*.012*(k%2==0?1:-1);float x=cx+(float)Math.cos(g)*r,y=cy+(float)Math.sin(g)*r;if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}c.drawPath(path,p);}}
  else if(modo==6){p.setStyle(Paint.Style.STROKE);for(int k=0;k<7;k++){Path path=new Path();p.setStrokeWidth(m*(.03f+b[k*6]*.09f));p.setColor(color(k/7f,70));
     for(int i=0;i<=40;i++){float x=i*w/40;float y=h*(.2f+k*.1f)+(float)Math.sin(i*.22f+giro*.025f+k)*h*(.03f+b[k*6]*.1f);if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}c.drawPath(path,p);}}
  else if(modo==7){for(int i=0;i<180;i++){float f=((i*.0137f+giro*.004f)%1);double g=i*2.39996;float r=f*f*m*.85f;p.setStrokeWidth(1+f*m*.012f);p.setColor(color((i%48)/48f,(int)(255*Math.min(1,f*2))));
     float largo=r*(.03f+bajos*.2f);c.drawLine(cx+(float)Math.cos(g)*r,cy+(float)Math.sin(g)*r,cx+(float)Math.cos(g)*(r+largo),cy+(float)Math.sin(g)*(r+largo),p);}}
  else if(modo==8){for(int k=0;k<12;k++){c.save();c.rotate(k*30+giro*.3f,cx,cy);for(int i=0;i<10;i++){float v=b[i*4];p.setColor(color(i/10f,190));c.drawCircle(cx+m*(.05f+i*.043f),cy+(float)Math.sin(giro*.03f+i)*m*.04f,m*.004f+v*m*.022f,p);}c.restore();}}
  else if(modo==9){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(m*.005f);for(int k=27;k>=0;k--){Path path=new Path();float esc=1-k*.022f,base=h*.86f-k*h*.022f;p.setColor(color(k/28f,255-k*7));
     for(int i=0;i<48;i++){float x=cx+(i-23.5f)*w/48*esc,y=base-hist[k][i]*h*.2f*esc;if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}c.drawPath(path,p);}}
  else if(modo==10){float a=w/48;for(int k=0;k<28;k++)for(int i=0;i<48;i++){float v=hist[k][i];if(v<.12f)continue;p.setColor(color(i/48f,(int)(255*v*(1-k/32f))));c.drawCircle(i*a+a/2,h*.14f+k*h*.027f,a*.55f*v,p);}}
  p.setStyle(Paint.Style.FILL);p.setColor(0xccffffff);p.setShadowLayer(m*.012f,0,0,0xff000000);p.setTextSize(m*.038f);p.setTextAlign(Paint.Align.CENTER);
  c.drawText(auto(sel)?nombre(sel).replaceFirst(".*: ","")+": "+nombre(modo):nombre(modo),cx,h*.93f,p);c.drawText("Toca para cambiar · mantén para elegir",cx,h*.96f,p);
  Emisora e=ReproductorRadio.INSTANCE.getEmisoraActual();if(e!=null){p.setColor(-1);p.setShadowLayer(m*.01f,0,0,0xff000000);p.setTextSize(m*.06f);c.drawText(corta(e.getNombre(),w*.92f),cx,h*.09f,p);if(modo!=CARA&&Cancion.hay()){p.setTextSize(m*.042f);p.setColor(0xffdfe2ff);c.drawText(corta("♪ "+Cancion.texto(),w*.92f),cx,h*.09f+m*.07f,p);}p.clearShadowLayer();}
  postInvalidateOnAnimation();}
}
