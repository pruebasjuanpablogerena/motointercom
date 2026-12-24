package co.radio;
import android.app.*;import android.content.*;import android.text.InputType;import android.view.View;import android.widget.*;
import java.util.*;import org.json.*;
/* Emisoras que agrega la persona con el link del streaming. Se guardan en el celular y siguen al actualizar la app. */
class Mias{
 static final String GRUPO="MIS EMISORAS",NOTA="Agregada por mí";
 static JSONArray leer(Context c){try{return new JSONArray(c.getSharedPreferences("p",0).getString("mias","[]"));}catch(JSONException e){return new JSONArray();}}
 static void escribir(Context c,JSONArray j){c.getSharedPreferences("p",0).edit().putString("mias",j.toString()).apply();Botones.todas=null;}
 static int cuantas(List<String[]>l){int n=0;for(String[]s:l)if(es(s))n++;return n;}
 static boolean vacia(List<String[]>l){return cuantas(l)==0;}
 static boolean es(String[]s){return s[2].endsWith(NOTA);}
 /* deja el link listo: sin espacios y con http(s) adelante. "" si no parece un link */
 static String arreglar(String u){u=u.trim().replaceAll("\\s","");if(u.length()==0)return "";if(!u.matches("(?i)https?://.*"))u=(u.matches(".*:\\d+.*")?"http://":"https://")+u;return u.matches("(?i)https?://[^/?#:]+\\.[^/?#:]+(:\\d+)?([/?#].*)?")?u:"";}
 /* listas .pls y .m3u: adentro viene el link de verdad, se pide al momento de sonar */
 static boolean lista(String u){return u.toLowerCase().matches(".*\\.(pls|m3u)(\\?.*)?");}
 static void guardar(Context c,String id,String nombre,String link,String depto,String ciudad)throws JSONException{JSONArray v=leer(c),n=new JSONArray();
  JSONObject o=new JSONObject().put("d",depto.length()==0?GRUPO:depto).put("n",nombre).put("i",ciudad.length()==0?NOTA:ciudad+" - "+NOTA).put("s",id==null?link:id).put("w","");
  if(id!=null&&!id.equals(link))o.put("r",link);if(lista(link))o.put("t","token");boolean puesto=false;
  for(int i=0;i<v.length();i++){JSONObject x=v.getJSONObject(i);if(x.optString("s").equals(o.optString("s"))){n.put(o);puesto=true;}else n.put(x);}if(!puesto)n.put(o);escribir(c,n);}
 static void borrar(Context c,String id){JSONArray v=leer(c),n=new JSONArray();for(int i=0;i<v.length();i++)if(!v.optJSONObject(i).optString("s").equals(id))n.put(v.optJSONObject(i));escribir(c,n);}
 static EditText campo(Main a,LinearLayout l,String que,String ej,String valor,int tipo){TextView t=a.text(que,13,a.SUB);t.setPadding(a.dp(4),a.dp(12),0,0);l.addView(t);EditText e=new EditText(a);e.setHint(ej);e.setSingleLine();e.setTextSize(16);e.setTextColor(a.TXT);e.setHintTextColor(0x88888888);e.setInputType(tipo);e.setText(valor);e.setContentDescription(que);l.addView(e,-1,-2);return e;}
 static EditText nombre,link,ciudad;static Spinner depto;static AlertDialog ventana;
 /* s = null para una nueva, o la emisora que se va a editar */
 static void formulario(final Main a,final String[]s,String sugerido){LinearLayout l=a.line(1);l.setPadding(a.dp(20),0,a.dp(20),a.dp(8));
  nombre=campo(a,l,"Nombre","Ej.: Radio de mi pueblo",s==null?sugerido:s[1],InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS);
  link=campo(a,l,"Link del streaming","https://…",s==null?"":s[7],InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
  ciudad=campo(a,l,"Ciudad (opcional)","Ej.: Medellín",s==null?"":s[10],InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS);
  TextView t=a.text("Departamento (opcional)",13,a.SUB);t.setPadding(a.dp(4),a.dp(12),0,0);l.addView(t);final List<String>ds=new ArrayList<String>(),ver=new ArrayList<String>();ds.add("");ver.add("Sin departamento");
  for(String d:new TreeSet<String>(a.departamentos())){ds.add(d);ver.add(Lugares.titulo(d));}
  depto=new Spinner(a);ArrayAdapter<String>ad=new ArrayAdapter<String>(a,android.R.layout.simple_spinner_item,ver);ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);depto.setAdapter(ad);if(s!=null)depto.setSelection(Math.max(0,ds.indexOf(s[0])));l.addView(depto,-1,a.dp(48));
  ScrollView sv=new ScrollView(a);sv.addView(l);
  final AlertDialog d=new AlertDialog.Builder(a).setTitle(s==null?"Agregar emisora":"Editar emisora").setView(sv).setPositiveButton("Guardar",null).setNegativeButton("Cancelar",null).create();ventana=d;d.show();
  final Button ok=d.getButton(-1);ok.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
   final String n=nombre.getText().toString().trim(),u=arreglar(link.getText().toString()),c=ciudad.getText().toString().trim(),dp=ds.get(depto.getSelectedItemPosition());
   if(n.length()==0){nombre.setError("Escribe el nombre");nombre.requestFocus();return;}
   if(u.length()==0){link.setError("Pega el link del audio, por ejemplo https://servidor.com/stream");link.requestFocus();return;}
   for(String[]x:a.all)if((x[7].equals(u)||x[3].equals(u))&&(s==null||!x[3].equals(s[3]))){link.setError("Ya está en la app: "+x[1]+" ("+x[2]+")");link.requestFocus();return;}
   ok.setEnabled(false);ok.setText("Comprobando…");
   new Thread(){public void run(){String r=null;try{r=Net.find(u);}catch(Exception e){}final String bueno=r;a.runOnUiThread(new Runnable(){public void run(){if(a.isFinishing()||a.isDestroyed()||!d.isShowing())return;ok.setEnabled(true);ok.setText("Guardar");
     if(bueno!=null){listo(a,d,s,n,elegir(u,bueno),dp,c);return;}
     new AlertDialog.Builder(a).setTitle("El link no respondió").setMessage("No se recibió audio con ese link. Revisa que sea el del streaming y no el de la página de la emisora.\n\nSi estás seguro de que es correcto, puedes guardarlo así.").setPositiveButton("Corregir",null).setNegativeButton("Guardar así",new DialogInterface.OnClickListener(){public void onClick(DialogInterface q,int i){listo(a,d,s,n,u,dp,c);}}).show();}});}}.start();}});}
 /* guarda lo que escribió la persona, salvo que solo sirva con http o con "/;" al final. Los enlaces a los que redirige suelen vencerse. */
 static String elegir(String u,String bueno){return bueno.equals(u.replaceAll("/$","")+"/;")||bueno.replaceFirst("^https?","").equals(u.replaceFirst("^https?",""))?bueno:u;}
 static void listo(Main a,Dialog d,String[]s,String n,String u,String dp,String c){try{guardar(a,s==null?null:s[3],n,u,dp,c);}catch(JSONException e){return;}d.dismiss();a.recargar();
  String id=s==null?u:s[3];for(String[]x:a.all)if(x[3].equals(id)){Toast.makeText(a,"Guardada en Locales, en Mis emisoras",1).show();a.play(x);return;}}
 static void quitar(final Main a,final String[]s){new AlertDialog.Builder(a).setTitle("¿Eliminar "+s[1]+"?").setMessage("Se quita de tu lista. Las demás emisoras no cambian.").setPositiveButton("Eliminar",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
   if(s[3].equals(a.current()))ReproductorRadio.INSTANCE.detener();if(a.fav.remove(s[3]))a.pr().edit().putStringSet("fav",new HashSet<String>(a.fav)).apply();borrar(a,s[3]);a.recargar();}}).setNegativeButton("Cancelar",null).show();}
}
