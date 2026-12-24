package co.radio;
import android.content.Context;import android.graphics.*;import android.view.*;
/* Pantalla de inicio animada. Se quita sola o al tocarla. */
class Inicio extends View{
 final Paint p=new Paint(1);long t0;boolean saliendo,listo;
 Inicio(Context c){super(c);setClickable(true);setOnClickListener(new OnClickListener(){public void onClick(View v){salir();}});}
 static float tramo(float t,float ini,float dur){float x=Math.max(0,Math.min(1,(t-ini)/dur));return 1-(1-x)*(1-x)*(1-x);}
 void salir(){if(saliendo)return;saliendo=true;animate().alpha(0).scaleX(1.15f).scaleY(1.15f).setDuration(350).withEndAction(new Runnable(){public void run(){
   ViewGroup g=(ViewGroup)getParent();if(g!=null)g.removeView(Inicio.this);}});}
 protected void onDraw(Canvas c){if(t0==0)t0=System.currentTimeMillis();float t=(System.currentTimeMillis()-t0)/1000f;
  float w=getWidth(),h=getHeight(),cx=w/2,cy=h*.42f,r=Math.min(w,h)*.22f;
  p.setShader(new LinearGradient(0,0,w,h,0xff5b66ae,0xff2c3270,Shader.TileMode.CLAMP));p.setStyle(Paint.Style.FILL);c.drawRect(0,0,w,h,p);p.setShader(null);
  p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
  /* notas y destellos que suben */
  p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);
  for(int i=0;i<34;i++){float f=(t*(.12f+(i%5)*.035f)+i*.137f)%1;float x=((i*83)%101)/101f*w+(float)Math.sin(t*2+i)*w*.03f;float y=h*(1.05f-1.1f*f);
   p.setColor(Color.argb((int)(150*(1-f)),255,255,255));if(i%4==0){p.setTextSize(w*(.035f+(i%3)*.012f));c.drawText(i%8==0?"♫":"♪",x,y,p);}else c.drawCircle(x,y,w*(.003f+(i%3)*.002f),p);}
  /* espectro inferior */
  for(int i=0;i<32;i++){float a=(float)Math.abs(Math.sin(t*(3+i%5)+i*.7f))*h*.11f*tramo(t,.1f+i*.012f,.5f);float x=i*w/32;p.setColor(Color.argb(i%2==0?70:45,255,255,255));c.drawRoundRect(new RectF(x+w*.004f,h-a,x+w/32-w*.004f,h+w*.02f),w*.01f,w*.01f,p);}
  /* latido central y rayos alrededor del aro */
  float beat=(float)Math.pow(Math.abs(Math.sin(t*5.5f)),6);p.setColor(0x22ffffff);c.drawCircle(cx,cy,r*(.82f+.12f*beat)*tramo(t,0,.6f),p);
  p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(w*.008f);
  for(int i=0;i<60;i++){double g=i*Math.PI/30+t*.5f;float largo=r*(.05f+.22f*(float)Math.abs(Math.sin(t*6+i*.9f)))*tramo(t,.5f+i*.006f,.4f);float r0=r*1.2f;
   p.setColor(i%3==0?0xccffd23f:i%3==1?0xcc8fc0ff:0xccff7a85);c.drawLine(cx+(float)Math.cos(g)*r0,cy+(float)Math.sin(g)*r0,cx+(float)Math.cos(g)*(r0+largo),cy+(float)Math.sin(g)*(r0+largo),p);}
  /* ondas que se expanden */
  for(int i=0;i<3;i++){float f=(t*.6f+i/3f)%1;p.setColor(Color.argb((int)(70*(1-f)*tramo(t,.3f,.5f)),255,255,255));p.setStrokeWidth(w*.006f);c.drawCircle(cx,cy,r*(1+f),p);}
  /* aro que se dibuja, con los colores de la bandera girando */
  RectF o=new RectF(cx-r,cy-r,cx+r,cy+r);p.setStrokeWidth(w*.016f);p.setColor(-1);c.drawArc(o,-90,360*tramo(t,0,.9f),false,p);
  int[]col={0xffffd23f,0xff6fa8ff,0xffff5a67};RectF e=new RectF(o);e.inset(-w*.035f,-w*.035f);
  for(int i=0;i<3;i++){p.setColor(col[i]);p.setStrokeWidth(w*.012f);c.drawArc(e,t*140+i*120,55*tramo(t,.4f,.6f),false,p);}
  /* barras de sonido */
  p.setColor(-1);p.setStrokeWidth(w*.032f);float[]alto={.25f,.5f,.85f,.55f,1,.6f,.3f};
  for(int i=0;i<7;i++){float sube=tramo(t,.25f+Math.abs(i-3)*.09f,.5f);float a=r*.62f*alto[i]*sube*(.65f+.35f*(float)Math.sin(t*9+i*1.3f));float x=cx+(i-3)*r*.22f;c.drawLine(x,cy-a,x,cy+a,p);}
  /* nombre */
  p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);
  p.setTypeface(Typeface.create("sans-serif-medium",0));p.setTextSize(Math.min(w,h)*.1f);String nom="Radio Fm Plus";float x=cx-p.measureText(nom)/2;p.setTextAlign(Paint.Align.LEFT);
  for(int i=0;i<nom.length();i++){String l=nom.substring(i,i+1);float k=tramo(t,.5f+i*.08f,.45f);float salto=(float)Math.sin(k*Math.PI)*w*.04f;p.setColor(Color.argb((int)(255*k),255,255,255));c.drawText(l,x,cy+r*1.95f-(1-k)*w*.12f-salto,p);x+=p.measureText(l);}
  p.setTextAlign(Paint.Align.CENTER);
  float s=tramo(t,1.2f,.6f);p.setTypeface(Typeface.create("sans-serif-light",0));p.setTextSize(w*.042f);p.setColor(Color.argb((int)(210*s),255,255,255));c.drawText("Colombia suena contigo",cx,cy+r*1.95f+w*.09f,p);
  if(t>2.4f&&listo)salir();postInvalidateOnAnimation();}
}
