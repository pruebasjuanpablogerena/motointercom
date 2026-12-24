package co.radio;
import android.graphics.*;import android.os.*;import java.net.URLEncoder;import java.util.*;import java.util.concurrent.*;
/* La canción que informa la emisora y su carátula.
   El nombre llega dentro de la misma transmisión; la carátula se busca por ese nombre en el catálogo público de iTunes. */
class Cancion{
 static volatile String titulo="",artista="";static volatile Bitmap caratula;
 private static String crudo="";private static final ExecutorService hilo=Executors.newSingleThreadExecutor();private static final Handler h=new Handler(Looper.getMainLooper());
 private static final Map<String,Bitmap>vistas=new LinkedHashMap<String,Bitmap>(16,.75f,true){protected boolean removeEldestEntry(Map.Entry<String,Bitmap>e){return size()>12;}};
 static boolean hay(){return titulo.length()>0;}
 static String texto(){return !hay()?"":artista.length()>0?artista+" – "+titulo:titulo;}
 static void borrar(){crudo=titulo=artista="";caratula=null;}
 /* separa "Artista - Canción"; null si es publicidad, un enlace o el nombre de la emisora */
 static String[] separar(String t,String a,String emisora){
  if(t==null)return null;t=limpiar(t);a=a==null?"":limpiar(a);if(t.length()<2)return null;
  String n=Main.norm(t),e=Main.norm(emisora);
  if(n.contains("http")||n.contains("www.")||n.matches(".*\\.(com|co|net|org|fm)\\b.*")||n.matches("(unknown|desconocido|untitled|sin titulo|no title|stream|en vivo|live|airtime!?|auto ?dj|publicidad|comercial(es)?|spot|cu[nñ]a|id|- ?-?|track ?\\d*|n/a|null)")||n.matches("[\\d\\W_]+"))return null;
  if(n.equals(e)||(e.length()>5&&(n.contains(e)||n.length()>5&&e.contains(n))))return null;
  if(a.length()==0){int i=t.indexOf(" - ");if(i<0)i=t.indexOf(" – ");if(i>0&&i+3<t.length()){a=t.substring(0,i).trim();t=t.substring(i+3).trim();}}
  if(Main.norm(a).equals(e))a="";
  if(Main.norm(a).matches("(unknown|desconocido|unknown artist|various artists)"))a="";
  return t.length()<2?null:new String[]{t,a};}
 static String limpiar(String s){s=s.replace('_',' ').replaceAll("(?i)\\.(mp3|wav|aac|m4a|flac)\\b","").replaceAll("^\\s*\\d{1,3}\\s*[.\\-]\\s+(?=\\p{L})","").replaceAll("\\s+"," ").trim();return s.replaceAll("^[-–\\s]+|[-–\\s]+$","");}
 static void recibir(String t,String a,final Emisora e){final String k=t+"|"+a;if(k.equals(crudo))return;crudo=k;
  String[]s=separar(t,a,e.getNombre());titulo=s==null?"":s[0];artista=s==null?"":s[1];caratula=null;ReproductorRadio.INSTANCE.avisar();
  if(s==null)return;final String ti=s[0],ar=s[1];
  hilo.execute(new Runnable(){public void run(){if(!k.equals(crudo))return;Bitmap b;synchronized(vistas){b=vistas.get(k);}if(b==null)try{b=buscar(ti,ar);if(b!=null)synchronized(vistas){vistas.put(k,b);}}catch(Exception x){}
    final Bitmap r=b;if(r!=null)h.post(new Runnable(){public void run(){if(k.equals(crudo)){caratula=r;ReproductorRadio.INSTANCE.avisar();}}});}});}
 static String simple(String s){return Main.norm(s).replaceAll("\\(.*?\\)|\\[.*?\\]|\\b(feat|ft)\\b.*","").replaceAll("[^a-z0-9 ]"," ").replaceAll("\\s+"," ").trim();}
 private static Bitmap buscar(String t,String a)throws Exception{
  String q=(simple(a)+" "+simple(t)).trim();if(q.length()<3||a.length()==0)return null;   /* sin artista habría carátulas equivocadas */
  org.json.JSONArray r=new org.json.JSONObject(new String(Logos.get("https://itunes.apple.com/search?country=co&media=music&entity=song&limit=8&term="+URLEncoder.encode(q,"UTF-8")),"UTF-8")).getJSONArray("results");
  for(int i=0;i<r.length();i++){org.json.JSONObject o=r.getJSONObject(i);String n=o.optString("trackName"),au=o.optString("artistName");
   /* algunas emisoras mandan "Canción - Artista": se aceptan los dos órdenes */
   if(parecido(n,t)&&parecido(au,a)||parecido(n,a)&&parecido(au,t)){String u=o.optString("artworkUrl100");if(u.startsWith("http")){byte[]d=Logos.get(u.replace("100x100","600x600"));return BitmapFactory.decodeByteArray(d,0,d.length);}}}
  return null;}
 static boolean parecido(String x,String y){x=simple(x);y=simple(y);if(x.length()==0||y.length()==0)return false;return x.contains(y)||y.contains(x)||x.split(" ")[0].length()>3&&y.contains(x.split(" ")[0]);}
}
