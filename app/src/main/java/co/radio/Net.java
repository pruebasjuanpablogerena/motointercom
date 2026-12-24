package co.radio;
import java.io.*;import java.net.*;import java.util.regex.*;
class Net{
 static final ThreadLocal<Boolean>duda=new ThreadLocal<Boolean>();
 /* sigue redirecciones (también http<->https), abre listas y enlaces con token; null = no responde */
 static String probe(String u,int depth){HttpURLConnection c=null;try{
  c=(HttpURLConnection)new URL(u).openConnection();c.setInstanceFollowRedirects(false);
  c.setConnectTimeout(15000);c.setReadTimeout(15000);c.setRequestProperty("User-Agent","VLC/3.0.20 LibVLC/3.0.20");
  int code=c.getResponseCode();
  if(code>=300&&code<400)return depth<6?probe(new URL(new URL(u),c.getHeaderField("Location")).toString(),depth+1):null;
  if(code!=200&&code!=206){if(code!=404&&code!=410)duda.set(true);return null;}
  String t=String.valueOf(c.getContentType()).toLowerCase();
  boolean list=t.contains("scpls")||t.contains("x-mpegurl")&&!u.contains(".m3u8")||u.endsWith(".pls")||u.endsWith(".m3u");
  if(!list&&!t.startsWith("text")&&!t.contains("json")&&!t.contains("xml")){
   if(t.contains("mpegurl")||u.contains(".m3u8"))return u;
   return c.getInputStream().read(new byte[512])>0?u:null;}
  char[]b=new char[8192];Reader r=new InputStreamReader(c.getInputStream());int n=r.read(b);
  String s=new String(b,0,Math.max(n,0)).replace("\\/","/");
  if(s.startsWith("#EXTM3U")&&s.contains("#EXT-X"))return u;
  if(t.contains("html")){URL x=new URL(u);return depth<1&&x.getPath().length()<2?probe(u.replaceAll("/$","")+"/;",depth+1):null;}
  Matcher m=Pattern.compile("https?://[^\\s\"'<>]+").matcher(s);
  return depth<6&&m.find()?probe(m.group(),depth+1):null;
 }catch(UnknownHostException e){return null;}catch(ConnectException e){return null;}catch(Exception e){duda.set(true);return null;}finally{if(c!=null)c.disconnect();}}
 /* true solo si el fallo es claro (enlace o servidor inexistente) en dos intentos */
 static boolean caida(String u){for(int i=0;i<2;i++){duda.set(false);if(find(u)!=null||duda.get())return false;
   try{Thread.sleep(2000);}catch(InterruptedException e){return false;}}return true;}
 static String find(String u){if(duda.get()==null)duda.set(false);String r=probe(u,0);
  if(r==null)r=probe(u.startsWith("https:")?"http:"+u.substring(6):"https:"+u.substring(5),0);return r;}
}
