package co.radio;
import android.content.Context;import android.graphics.*;import android.os.*;import android.util.LruCache;import android.view.View;import android.widget.ImageView;
import java.io.*;import java.net.*;import java.util.*;import java.util.concurrent.*;
/* Logos: primero radio-browser.info (por enlace o nombre), luego el icono de la web de la emisora. */
class Logos{
 static final Map<String,String>api=new ConcurrentHashMap<String,String>();
 static final LruCache<String,Bitmap>mem=new LruCache<String,Bitmap>(150);
 static final Set<String>none=Collections.synchronizedSet(new HashSet<String>());
 static final ExecutorService ex=Executors.newFixedThreadPool(4);static final Handler h=new Handler(Looper.getMainLooper());
 static Context app;
 static String key(String s){return Main.norm(s).replaceAll("[^a-z0-9]","");}
 static byte[] get(String u)throws IOException{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();c.setConnectTimeout(8000);c.setReadTimeout(12000);
  c.setRequestProperty("User-Agent","RadioCO/4.0");InputStream in=c.getInputStream();ByteArrayOutputStream o=new ByteArrayOutputStream();byte[]b=new byte[8192];int n;
  while((n=in.read(b))>0&&o.size()<6000000)o.write(b,0,n);in.close();return o.toByteArray();}
 static void load(final Context c,final Runnable done){app=c.getApplicationContext();new Thread(){public void run(){File f=new File(c.getFilesDir(),"logos.json");try{
   if(!f.exists()||System.currentTimeMillis()-f.lastModified()>604800000L){byte[]d=get("https://all.api.radio-browser.info/json/stations/bycountrycodeexact/CO");FileOutputStream o=new FileOutputStream(f);o.write(d);o.close();}
  }catch(Exception e){}
  try{Scanner s=new Scanner(f,"UTF-8").useDelimiter("\\A");org.json.JSONArray j=new org.json.JSONArray(s.next());s.close();
   for(int i=0;i<j.length();i++){org.json.JSONObject x=j.getJSONObject(i);String v=x.optString("favicon");if(!v.startsWith("http"))continue;
    api.put(x.optString("url"),v);api.put(x.optString("url_resolved"),v);api.put(key(x.optString("name")),v);api.put(base(x.optString("name")),v);}
   h.post(done);}catch(Exception e){}}}.start();}
 static String base(String n){return "~"+key(Main.norm(n).replaceAll("\\b(radio|emisora|estereo|stereo|fm|am|online|la|el)\\b|[0-9]+\\.[0-9]+",""));}
 static File file(Context c,String id){return new File(c.getFilesDir(),"l"+Integer.toHexString(id.hashCode())+".png");}
 static Set<String>dentro;
 /* logo que GitHub dejó dentro de la app al compilarla */
 static String incluido(Context c,String enlace){try{if(dentro==null)dentro=new HashSet<String>(Arrays.asList(c.getAssets().list("logos")));
   String k=String.format("%032x",new java.math.BigInteger(1,java.security.MessageDigest.getInstance("MD5").digest(enlace.getBytes("UTF-8"))));
   return dentro.contains(k)?"asset:logos/"+k:null;}catch(Exception e){return null;}}
 static Set<String>escudos;
 /* escudo de un departamento: assets/escudos/<nombre sin tildes, hasta la coma>.webp */
 static String escudo(Context c,String dep){try{if(escudos==null)escudos=new HashSet<String>(Arrays.asList(c.getAssets().list("escudos")));
   String k=Main.norm(dep).split(",")[0].trim()+".webp";return escudos.contains(k)?"asset:escudos/"+k:null;}catch(Exception e){return null;}}
 static String url(String[]s){Context c=app;if(c!=null){File f=file(c,"mio"+s[3]);if(f.exists())return f.getPath()+"#"+f.lastModified();String a=incluido(c,s[3]);if(a!=null)return a;}
  String v=api.get(s[3]);if(v==null)v=api.get(key(s[1]));if(v==null&&base(s[1]).length()>4)v=api.get(base(s[1]));if(v!=null)return v;
  String w=s[6];if(!w.startsWith("http")||w.matches(".*(zeno\\.fm|onlineradiobox|radio\\.garden|streema|tunein|facebook|instagram|google|mytuner|emisora\\.org|colombia\\.com/|asenred|streaminghd).*"))return null;
  return "web:"+w;}
 /* busca en la página de la emisora su icono grande o su imagen principal */
 static String fromWeb(String w)throws IOException{String h=new String(get(w),"UTF-8");
  String[]re={"<link[^>]+apple-touch-icon[^>]*>","<meta[^>]+og:image\"[^>]*>","<link[^>]+rel=[\"'](?:shortcut )?icon[^>]*>"};
  for(String r:re){java.util.regex.Matcher m=java.util.regex.Pattern.compile(r,2).matcher(h);if(!m.find())continue;
   java.util.regex.Matcher x=java.util.regex.Pattern.compile("(?:href|content)=[\"']([^\"']+)",2).matcher(m.group());
   if(x.find()&&!x.group(1).contains(".svg"))return new URL(new URL(w),x.group(1).replace("&amp;","&")).toString();}
  return "https://www.google.com/s2/favicons?sz=128&domain_url="+android.net.Uri.encode(w);}
 static Bitmap decode(byte[]d){BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(d,0,d.length,o);
  o.inSampleSize=Math.max(1,Math.max(o.outWidth,o.outHeight)/160);o.inJustDecodeBounds=false;Bitmap m=BitmapFactory.decodeByteArray(d,0,d.length,o);return m==null||m.getWidth()<32?null:m;}
 static void save(Bitmap m,File f)throws IOException{FileOutputStream o=new FileOutputStream(f);m.compress(Bitmap.CompressFormat.PNG,90,o);o.close();}
 static void into(final ImageView v,final String u){v.setTag(u);v.setImageBitmap(null);if(u==null||none.contains(u))return;Bitmap b=mem.get(u);if(b!=null){show(v,b);return;}
  final Context c=v.getContext().getApplicationContext();
  ex.execute(new Runnable(){public void run(){if(!u.equals(v.getTag()))return;try{Bitmap m;
    if(u.startsWith("asset:"))m=BitmapFactory.decodeStream(c.getAssets().open(u.substring(6)));
    else if(u.startsWith("/"))m=BitmapFactory.decodeFile(u.substring(0,u.indexOf('#')));
    else{File f=file(c,u);if(f.exists())m=BitmapFactory.decodeFile(f.getPath());else{m=decode(get(u.startsWith("web:")?fromWeb(u.substring(4)):u));
      if(m==null&&u.startsWith("web:"))m=decode(get("https://www.google.com/s2/favicons?sz=128&domain_url="+android.net.Uri.encode(u.substring(4))));if(m!=null)save(m,f);}}
    if(m==null){none.add(u);return;}mem.put(u,m);final Bitmap r=m;h.post(new Runnable(){public void run(){if(u.equals(v.getTag()))show(v,r);}});}catch(Exception e){none.add(u);}}});}
 static void show(ImageView v,Bitmap b){v.setBackgroundColor(String.valueOf(v.getTag()).startsWith("asset:escudos/")?0:-1);v.setImageBitmap(b);}
}
