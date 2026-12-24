package co.radio;
import android.app.*;import android.content.*;import android.graphics.*;import android.media.audiofx.DynamicsProcessing;import android.os.Build;import android.view.*;import android.widget.Toast;
public class Ecualizador{
 static final String[]HZ={"31","62","125","250","500","1k","2k","4k","8k","16k"};
 static final float[]CORTE={45,90,180,355,710,1400,2800,5600,11200,20000};
 static final float[]gan=new float[10];static DynamicsProcessing fx;static int sesion;
 public static void aplicar(Context c,int id){liberar();sesion=id;SharedPreferences p=c.getSharedPreferences("eq",0);
  for(int i=0;i<10;i++)gan[i]=p.getFloat("b"+i,0);
  if(Build.VERSION.SDK_INT<28||id==0)return;
  try{DynamicsProcessing.Config cfg=new DynamicsProcessing.Config.Builder(0,2,true,10,false,0,false,0,false).build();
   fx=new DynamicsProcessing(0,id,cfg);actualizar();fx.setEnabled(true);}catch(Exception e){fx=null;}}
 public static void liberar(){if(fx!=null){try{fx.release();}catch(Exception e){}fx=null;}}
 static void actualizar(){if(fx==null)return;try{float max=0;for(int i=0;i<10;i++){max=Math.max(max,gan[i]);fx.setPreEqBandAllChannelsTo(i,new DynamicsProcessing.EqBand(true,CORTE[i],gan[i]));}
   fx.setInputGainAllChannelsTo(-max);}catch(Exception e){}}
 static void guardar(Context c){SharedPreferences.Editor e=c.getSharedPreferences("eq",0).edit();for(int i=0;i<10;i++)e.putFloat("b"+i,gan[i]);e.apply();}
 static void mostrar(final Activity a){
  if(Build.VERSION.SDK_INT<28){Toast.makeText(a,"El ecualizador necesita Android 9 o superior",1).show();return;}
  SharedPreferences p=a.getSharedPreferences("eq",0);for(int i=0;i<10;i++)gan[i]=p.getFloat("b"+i,0);
  final Bandas v=new Bandas(a);
  final String[]nombres={"Plano","Más bajos","Voz","Tropical","Rock"};
  final float[][]pre={{0,0,0,0,0,0,0,0,0,0},{7,6,5,3,1,0,0,0,0,0},{-4,-3,-1,1,3,4,4,2,0,-1},{5,4,3,0,-1,0,2,3,4,3},{5,4,2,0,-2,-1,2,4,5,5}};
  AlertDialog d=new AlertDialog.Builder(a).setTitle("Ecualizador · 10 bandas").setView(v).setPositiveButton("Listo",null).setNeutralButton("Ajustes",null).create();d.show();
  d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(new View.OnClickListener(){public void onClick(View x){
   new AlertDialog.Builder(a).setItems(nombres,new DialogInterface.OnClickListener(){public void onClick(DialogInterface q,int k){
    System.arraycopy(pre[k],0,gan,0,10);actualizar();guardar(a);v.invalidate();}}).show();}});
  if(sesion!=0&&fx==null)Toast.makeText(a,"Este celular no permitió activar el ecualizador",1).show();}
 static class Bandas extends View{
  Paint p=new Paint(1);float d;Bandas(Context c){super(c);d=c.getResources().getDisplayMetrics().density;}
  protected void onMeasure(int w,int h){setMeasuredDimension(MeasureSpec.getSize(w),(int)(260*d));}
  protected void onDraw(Canvas c){float w=getWidth()/10f,top=30*d,bot=getHeight()-30*d,mid=(top+bot)/2;p.setTextAlign(Paint.Align.CENTER);p.setTextSize(11*d);
   for(int i=0;i<10;i++){float x=w*i+w/2,y=mid-gan[i]/12f*(bot-top)/2;p.setStrokeWidth(4*d);p.setColor(0x55888888);c.drawLine(x,top,x,bot,p);
    p.setColor(0xff5b9dff);c.drawLine(x,mid,x,y,p);c.drawCircle(x,y,9*d,p);p.setColor(0xff9aa3bd);c.drawText(HZ[i],x,getHeight()-8*d,p);c.drawText((gan[i]>0?"+":"")+(int)gan[i],x,16*d,p);}}
  public boolean onTouchEvent(MotionEvent e){getParent().requestDisallowInterceptTouchEvent(true);
   int i=Math.max(0,Math.min(9,(int)(e.getX()*10/getWidth())));float top=30*d,bot=getHeight()-30*d;
   gan[i]=Math.round(Math.max(-12,Math.min(12,((top+bot)/2-e.getY())/((bot-top)/2)*12)));actualizar();invalidate();
   if(e.getAction()==MotionEvent.ACTION_UP)guardar(getContext());return true;}
 }
}
