package co.radio;import com.motointercom.app.R;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.os.*;import android.text.*;import android.view.*;import android.widget.*;
import java.text.Normalizer;import java.util.*;
public class Main extends Activity{
 static final String[]DEST={"Acuario","Alerta","AS Radio","BBN Radio","Besame","Blu Radio","Cadena Radial Vida","Candela","Caracol Radio","El Sol","La FM","La Kalle","La Mega","Los 40","Mix","Olimpica","Oxigeno","Radio 1","Radio Nacional","Radioacktiva","Tropicana","Vibra","W Radio"};
 List<String[]>all=new ArrayList<String[]>(),shown=new ArrayList<String[]>(),dest=new ArrayList<String[]>();Set<String>fav,bad=new HashSet<String>();
 int tab;String dep;boolean dark,grid,onlyOk,scanning;int BG,CARD,TXT,SUB,BAR;
 Buscador bus;TextView[]tabs=new TextView[3];TextView title,now,st,heart,play;EditText q;GridView gv;BaseAdapter ad;FrameLayout barLogo;
 static String norm(String s){return Normalizer.normalize(s.toLowerCase(),Normalizer.Form.NFD).replaceAll("\\p{M}","");}
 SharedPreferences pr(){return getSharedPreferences("p",0);}
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
 GradientDrawable box(int c,int r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));return g;}
 LinearLayout line(int orient){LinearLayout l=new LinearLayout(this);l.setOrientation(orient);l.setGravity(16);return l;}
 TextView icon(String s,int size,View.OnClickListener c){TextView t=text(s,size,-1);t.setGravity(17);t.setMinWidth(dp(48));t.setMinHeight(dp(48));t.setOnClickListener(c);return t;}
 ImageView boton(int r,String que,View.OnClickListener c){ImageView i=new ImageView(this);i.setImageResource(r);i.setColorFilter(-1);i.setScaleType(ImageView.ScaleType.CENTER);i.setMinimumWidth(dp(48));i.setMinimumHeight(dp(48));i.setContentDescription(que);i.setOnClickListener(c);return i;}
 public void onCreate(Bundle b){
  int tema=pr().getInt("tema",0);dark=tema==2||tema==0&&(getResources().getConfiguration().uiMode&48)==32;
  setTheme(dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);super.onCreate(b);
  BG=dark?0xff101218:0xffedeef0;CARD=dark?0xff1c1f29:-1;TXT=dark?0xffeceef5:0xff222222;SUB=dark?0xff9aa0b4:0xff6b6b6b;BAR=dark?0xff252a4a:0xff535da4;
  getWindow().setStatusBarColor(BAR);getWindow().setNavigationBarColor(BAR);
  final FrameLayout host=new FrameLayout(this);host.setBackgroundColor(0xff535da4);setContentView(host);
  final Inicio ini=b==null?new Inicio(this):null;if(ini!=null)host.addView(ini,-1,-1);
  new Thread(){public void run(){load();Logos.incluido(getApplicationContext(),"");runOnUiThread(new Runnable(){public void run(){if(!isFinishing()&&!isDestroyed())build(host,ini);}});}}.start();
 }
 /* enlace que se reproduce: el corregido ("r") o el de siempre. */
 static String enlace(org.json.JSONObject o){String s=o.optString("s"),r=o.optString("r");return r.length()>0?r:s.startsWith("http")?s:"";}
 /* emisoras que primero piden su enlace del momento: en la lista llevan "t":"token" (es un texto, no true/false) */
 static boolean conToken(org.json.JSONObject o){return o.optString("t").equals("token")||o.optBoolean("t");}
 final Set<String>caidas=new HashSet<String>();
 /* al estrenar versión, parte de la última revisión de enlaces; lo que suene en este celular se vuelve a marcar como bueno */
 void estrenar(){int v=0;try{v=getPackageManager().getPackageInfo(getPackageName(),0).versionCode;}catch(Exception e){}if(pr().getInt("revision",0)==v)return;pr().edit().putInt("revision",v).putStringSet("bad",new HashSet<String>(caidas)).apply();}
 /* solo entran las que tienen enlace para sonar */
 static void agregar(List<String[]>l,org.json.JSONObject o){if(o==null||enlace(o).length()==0)return;String n=o.optString("n");l.add(new String[]{o.optString("d"),n,o.optString("i"),o.optString("s"),"",conToken(o)?"1":"",o.optString("w"),enlace(o),norm(n),o.optString("a"),"","",""});}
 /* después de agregar, editar o quitar una emisora propia */
 void recargar(){List<String[]>l=new ArrayList<String[]>();for(String[]s:all)if(!Mias.es(s))l.add(s);org.json.JSONArray m=Mias.leer(this);for(int k=0;k<m.length();k++)agregar(l,m.optJSONObject(k));Lugares.ubicar(l);all=l;redraw();refresh();}
 Set<String>departamentos(){Set<String>d=new HashSet<String>();for(String[]s:all)if(!s[0].equals("INTERNET")&&!s[0].equals(Mias.GRUPO))d.add(s[0]);return d;}
 void load(){
  try{Scanner sc=new Scanner(getAssets().open("emisoras.json"),"UTF-8").useDelimiter("\\A");org.json.JSONArray j=new org.json.JSONArray(sc.next());sc.close();
   for(int k=0;k<j.length();k++){org.json.JSONObject o=j.getJSONObject(k);
    agregar(all,o);if(o.optInt("c")==1)caidas.add(o.optString("s"));}}catch(Exception e){android.util.Log.e("RadioCO","lista",e);}
  org.json.JSONArray m=Mias.leer(this);for(int k=0;k<m.length();k++)agregar(all,m.optJSONObject(k));Lugares.ubicar(all);
  for(String name:DEST){String k=norm(name);String[]best=null;for(String[]s:all){String n=s[8];if(s[7].length()>0&&(n.equals(k)||n.startsWith(k+" "))){if(best==null||s[0].startsWith("BOGOT"))best=s;}}if(best!=null)dest.add(best);}
  estrenar();
 }
 void build(FrameLayout host,Inicio ini){
  fav=new HashSet<String>(pr().getStringSet("fav",new HashSet<String>()));grid=pr().getBoolean("grid",false);
  if(Build.VERSION.SDK_INT>=33)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
  LinearLayout root=line(1);root.setBackgroundColor(BG);
  LinearLayout head=line(0);head.setBackgroundColor(BAR);head.setPadding(dp(6),dp(6),dp(6),0);
  head.addView(boton(R.drawable.ic_menu,"Menú",new View.OnClickListener(){public void onClick(View v){menu();}}));
  title=text("",19,-1);title.setTypeface(Typeface.create("sans-serif-medium",0));title.setSingleLine();head.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  head.addView(boton(R.drawable.ic_visual,"Visualizaciones",new View.OnClickListener(){public void onClick(View v){Visual.mostrar(Main.this);}}));
  head.addView(boton(R.drawable.ic_cuadricula,"Lista o cuadrícula",new View.OnClickListener(){public void onClick(View v){grid=!grid;pr().edit().putBoolean("grid",grid).apply();filter();}}));
  root.addView(head);
  bus=new Buscador(this);q=bus.q;root.setFocusableInTouchMode(true);root.addView(bus,-1,-2);
  LinearLayout tl=line(0);tl.setBackgroundColor(BAR);String[]tn={"DESTACADAS","LOCALES","FAVORITAS"};
  for(int i=0;i<3;i++){final int k=i;tabs[i]=text(tn[i],13,-1);tabs[i].setGravity(17);tabs[i].setLetterSpacing(.12f);tabs[i].setPadding(0,dp(16),0,dp(14));
   tabs[i].setOnClickListener(new View.OnClickListener(){public void onClick(View v){tab=k;dep=null;if(bus.activo())bus.cerrar();else filter();}});tl.addView(tabs[i],new LinearLayout.LayoutParams(0,-2,1));}
  root.addView(tl);
  gv=new GridView(this);gv.setHorizontalSpacing(dp(8));gv.setVerticalSpacing(dp(8));gv.setPadding(dp(10),dp(10),dp(10),dp(10));gv.setClipToPadding(false);gv.setSelector(new ColorDrawable(0));root.addView(gv,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout bar=line(0);bar.setBackgroundColor(BAR);bar.setPadding(dp(12),dp(10),dp(12),dp(10));
  barLogo=new FrameLayout(this);barLogo.setOnClickListener(new View.OnClickListener(){public void onClick(View v){Visual.mostrar(Main.this);}});bar.addView(barLogo,dp(50),dp(50));
  LinearLayout col=line(1);col.setPadding(dp(12),0,0,0);now=text("",17,-1);now.setSingleLine();st=text("",13,0xffdfe2ff);st.setSingleLine();st.setEllipsize(TextUtils.TruncateAt.MARQUEE);st.setMarqueeRepeatLimit(-1);st.setSelected(true);now.setEllipsize(TextUtils.TruncateAt.END);col.addView(now);col.addView(st);bar.addView(col,new LinearLayout.LayoutParams(0,-2,1));
  heart=icon("♡",26,new View.OnClickListener(){public void onClick(View v){String[]s=last();if(s!=null)toggle(s);}});
  play=icon("▶",22,new View.OnClickListener(){public void onClick(View v){if(ReproductorRadio.INSTANCE.getPausada())ReproductorRadio.INSTANCE.reanudar();else if(ReproductorRadio.INSTANCE.getEmisoraActual()!=null)ReproductorRadio.INSTANCE.detener();else{String[]s=last();if(s!=null)play(s);}refresh();}});
  for(TextView t:new TextView[]{heart,play}){t.setBackground(box(0x33ffffff,26));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(52),dp(52));lp.leftMargin=dp(10);bar.addView(t,lp);}
  root.addView(bar);host.addView(root,0);
  ad=new BaseAdapter(){public int getCount(){return shown.size();}public Object getItem(int i){return shown.get(i);}public long getItemId(int i){return i;}
   public View getView(int i,View v,ViewGroup g){return card(shown.get(i));}};
  gv.setAdapter(ad);
  gv.setOnScrollListener(new AbsListView.OnScrollListener(){public void onScrollStateChanged(AbsListView v,int e){if(e==1)bus.teclado(false);}public void onScroll(AbsListView v,int a,int b,int c){}});
  Botones.iniciar(this);Logos.app=getApplicationContext();Logos.load(this,new Runnable(){public void run(){ad.notifyDataSetChanged();refresh();}});
  filter();refresh();if(ini!=null)ini.listo=true;
 }
 /* s[5]="D" marca una fila de departamento */
 View card(final String[]s){if(s[5].equals("H"))return cabecera(s);if(s[5].equals("N"))return nueva(s);boolean isDep=s[5].equals("D"),g=grid&&!isDep&&!grupos;final boolean cur=s[3].equals(current());
  LinearLayout r=line(g?1:0);r.setBackground(box(CARD,14));r.setPadding(dp(g?6:14),dp(12),dp(g?6:8),dp(12));if(g)r.setGravity(1);
  TextView h=text(isDep?"›":fav.contains(s[3])?"♥":"♡",isDep?30:24,fav.contains(s[3])?0xffdc5f57:SUB);h.setPadding(dp(8),0,dp(8),0);
  if(!isDep)h.setOnClickListener(new View.OnClickListener(){public void onClick(View v){toggle(s);}});
  if(g){h.setGravity(5);r.addView(h,-1,-2);}
  r.addView(logo(s),dp(g?68:56),dp(g?68:56));
  LinearLayout c=line(1);c.setPadding(dp(g?0:14),dp(g?8:0),0,0);
  TextView n=text("",g?14:17,cur?(dark?0xff9ba6ff:0xff3f4a93):TXT);n.setText(isDep?s[1]:bus.resaltar(s[1],0xffe08a00));if(g){n.setGravity(17);n.setLines(2);}else n.setMaxLines(2);n.setEllipsize(TextUtils.TruncateAt.END);c.addView(n,-1,-2);
  if(!g){TextView m=text((bad.contains(s[3])?"⚠ No respondió · ":tab==0&&!bus.buscando()&&para.contains(s[3])?"★ Para ti · ":"")+s[2],13,SUB);m.setSingleLine();m.setEllipsize(TextUtils.TruncateAt.END);c.addView(m);}
  if(g)r.addView(c,-1,-2);else{r.addView(c,new LinearLayout.LayoutParams(0,-2,1));r.addView(h);}
  r.setOnClickListener(new View.OnClickListener(){public void onClick(View v){if(s[5].equals("D")){dep=s[0];filter();}else{if(bus.buscando()){bus.recordar();bus.teclado(false);}play(s);}}});r.setOnLongClickListener(new View.OnLongClickListener(){public boolean onLongClick(View v){if(!s[5].equals("D"))opciones(s);return true;}});
  if(isDep||!cur)return r;
  /* la que suena lleva las ondas detrás del texto, al pie de la tarjeta */
  FrameLayout t=new FrameLayout(this);t.setBackground(box(CARD,14));t.setClipToOutline(true);t.addView(new Ritmo(this,s[3],dark),new FrameLayout.LayoutParams(-1,dp(38),80));r.setBackground(null);t.addView(r,-1,-2);return t;}
 /* escudo del departamento (archivos en assets/escudos); null si no hay */
 View escudo(String[]s){String u=Logos.escudo(this,s[0]);if(u==null)return null;FrameLayout f=new FrameLayout(this);f.setBackground(box(-1,10));f.setClipToOutline(true);ImageView im=new ImageView(this);im.setScaleType(ImageView.ScaleType.FIT_CENTER);f.addView(im,-1,-1);Logos.into(im,u);return f;}
 View logo(String[]s){if(s[5].equals("D")){View e=escudo(s);if(e!=null)return e;}FrameLayout f=new FrameLayout(this);f.setBackground(box(Color.HSVToColor(new float[]{Math.abs(s[1].hashCode())%360,.5f,.65f}),40));f.setClipToOutline(true);
  StringBuilder ini=new StringBuilder();for(String w:s[1].split(" "))if(ini.length()<2&&w.length()>0&&!w.matches("(?i)la|el|de|del|radio|emisora"))ini.append(Character.toUpperCase(w.charAt(0)));
  if(ini.length()==0)ini.append("♪");java.util.regex.Matcher fm=java.util.regex.Pattern.compile("(FM|AM) *([0-9.]+)").matcher(s[2]);
  int hue=Math.abs(s[1].hashCode())%360;GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Color.HSVToColor(new float[]{hue,.65f,.8f}),Color.HSVToColor(new float[]{(hue+50)%360,.8f,.45f})});bg.setCornerRadius(dp(40));f.setBackground(bg);
  TextView t=text("♫ "+ini+(fm.find()?"\n"+fm.group(2):""),13,-1);t.setTypeface(null,1);t.setGravity(17);f.addView(t,-1,-1);
  if(!s[5].equals("D")){ImageView im=new ImageView(this);f.addView(im,-1,-1);Logos.into(im,Logos.url(s));}return f;}
 /* título de una ciudad en la búsqueda: al tocarlo se recoge o se despliega */
 View cabecera(final String[]s){LinearLayout r=line(0);r.setPadding(dp(8),dp(10),dp(8),dp(4));final boolean cerrado=cerrados.contains(s[0]);
  TextView t=text(s[1],16,dark?0xff9ba6ff:0xff3f4a93);t.setTypeface(Typeface.create("sans-serif-medium",0));r.addView(t,new LinearLayout.LayoutParams(0,-2,1));TextView n=text(s[2]+(cerrado?"   ▸":"   ▾"),14,SUB);r.addView(n);r.setMinimumHeight(dp(44));
  r.setContentDescription(s[1]+", "+s[2]+(cerrado?", recogido":", desplegado"));r.setOnClickListener(new View.OnClickListener(){public void onClick(View v){if(!cerrados.remove(s[0]))cerrados.add(s[0]);redraw();}});return r;}
 View nueva(final String[]s){LinearLayout r=line(0);GradientDrawable b=box(CARD,14);b.setStroke(dp(1),dark?0xff9ba6ff:0xff535da4,dp(6),dp(4));r.setBackground(b);r.setPadding(dp(18),dp(14),dp(14),dp(14));
  TextView mas=text("+",28,dark?0xff9ba6ff:0xff535da4);r.addView(mas);LinearLayout c=line(1);c.setPadding(dp(18),0,0,0);c.addView(text(s[1],16,TXT));c.addView(text(s[2],13,SUB));r.addView(c,new LinearLayout.LayoutParams(0,-2,1));
  r.setOnClickListener(new View.OnClickListener(){public void onClick(View v){Mias.formulario(Main.this,null,"");}});return r;}
 void opciones(final String[]s){if(!Mias.es(s)){chooseLogo(s);return;}pick(s[1],new String[]{"Editar","Cambiar logo","Eliminar"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){if(i==0)Mias.formulario(Main.this,s,"");else if(i==1)chooseLogo(s);else Mias.quitar(Main.this,s);}});}
 final Set<String>cerrados=new HashSet<String>();boolean grupos;
 /* deja los resultados por ciudad cuando lo escrito es una ciudad o un departamento */
 void agrupar(String t){List<Lugares.Grupo>gs=Lugares.buscar(shown,t);List<String[]>sitios=new ArrayList<String[]>();if(gs.isEmpty()){bus.sitios(sitios);return;}
  Set<String[]>ya=Collections.newSetFromMap(new IdentityHashMap<String[],Boolean>());List<String[]>lug=new ArrayList<String[]>(),nom=new ArrayList<String[]>(),fin=new ArrayList<String[]>();boolean exacto=gs.get(0).exacto;
  Set<String>dd=new HashSet<String>();for(Lugares.Grupo g:gs)dd.add(g.depto);
  for(Lugares.Grupo g:gs){if(exacto&&!g.exacto)continue;ya.addAll(g.em);Collections.sort(g.em,new Comparator<String[]>(){public int compare(String[]a,String[]b){int x=(bad.contains(a[3])?1:0)-(bad.contains(b[3])?1:0);return x!=0?x:a[8].compareTo(b[8]);}});
   String d=Lugares.titulo(depto(g.depto)),n=g.ciudad.length()==0?d+" (por internet)":d.length()==0||g.depto.equals(Main.norm(g.ciudad))?g.ciudad:g.ciudad+(dd.size()==1&&Lugares.nota(g.depto,t)==Lugares.IGUAL?"":" · "+d);
   lug.add(Lugares.fila("H",n,g.em.size()+(g.em.size()==1?" emisora":" emisoras"),g.clave));if(!cerrados.contains(g.clave))lug.addAll(g.em);sitios.add(new String[]{(g.ciudad.length()==0?"Por internet":g.ciudad)+" "+g.em.size(),g.clave});}
  for(String[]s:shown)if(!ya.contains(s))nom.add(s);
  if(!nom.isEmpty()){String k="nombre";String[]h=Lugares.fila("H","Otros resultados",nom.size()+(nom.size()==1?" emisora":" emisoras"),k);boolean c=cerrados.contains(k);nom=c?new ArrayList<String[]>():nom;nom.add(0,h);}
  if(exacto){fin.addAll(lug);fin.addAll(nom);}else{fin.addAll(nom);fin.addAll(lug);}
  shown.clear();shown.addAll(fin);grupos=true;bus.sitios(sitios.size()>1?sitios:new ArrayList<String[]>());}
 String depto(String n){if(n.length()>0)for(String[]s:all)if(s[12].equals(n)&&norm(s[0]).equals(n))return s[0];return n;}
 void irA(String clave){cerrados.remove(clave);filter();for(int i=0;i<shown.size();i++)if(shown.get(i)[5].equals("H")&&shown.get(i)[0].equals(clave)){final int k=i;gv.post(new Runnable(){public void run(){gv.setSelection(k);}});bus.teclado(false);return;}}
 String picking;
 void chooseLogo(final String[]s){pick(s[1],new String[]{"Elegir logo de la galería","Quitar mi logo"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
   if(i==0){picking=s[3];startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"),7);}else{Logos.file(Main.this,"mio"+s[3]).delete();redraw();refresh();}}});}
 protected void onActivityResult(int q0,int res,Intent data){if(q0!=7||res!=-1||data==null||picking==null)return;
  try{java.io.InputStream in=getContentResolver().openInputStream(data.getData());java.io.ByteArrayOutputStream o=new java.io.ByteArrayOutputStream();byte[]b=new byte[8192];int n;while((n=in.read(b))>0)o.write(b,0,n);in.close();
   Logos.save(Logos.decode(o.toByteArray()),Logos.file(this,"mio"+picking));redraw();refresh();}catch(Exception e){Toast.makeText(this,"No se pudo usar esa imagen",1).show();}}
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);if(gv!=null)redraw();}
 /* una emisora puede estar en varios departamentos; fuera de Locales sale una sola vez */
 static void unicas(List<String[]>l){Set<String>v=new HashSet<String>();for(Iterator<String[]>i=l.iterator();i.hasNext();)if(!v.add(i.next()[3]))i.remove();}
 void filter(){final String t=q==null?"":Lugares.limpiar(norm(q.getText().toString().trim()));grupos=false;bad=pr().getStringSet("bad",new HashSet<String>());shown.clear();boolean deps=false;
  final boolean busca=bus!=null&&bus.buscando();
  if(busca){for(String[]s:all)if(bus.acepta(s)&&(t.length()==0||words(s[4],t)))shown.add(s);unicas(shown);
   if(t.length()==0)Collections.sort(shown,new Comparator<String[]>(){public int compare(String[]a,String[]b){return a[8].compareTo(b[8]);}});else
   Collections.sort(shown,new Comparator<String[]>(){int nota(String[]s){String n=s[8];return (bad.contains(s[3])?-100:0)+(n.equals(t)?40:n.startsWith(t)?30:n.contains(t)?20:0)+(fav.contains(s[3])?5:0)+(s[0].startsWith("BOGOT")?1:0);}public int compare(String[]a,String[]b){return nota(b)-nota(a);}});}
  else if(tab==0){para.clear();final SharedPreferences u=getSharedPreferences("uso",0);final String f=franja();List<String[]>mias=new ArrayList<String[]>();for(String[]s:all)if(u.getInt(s[3],0)>0&&!bad.contains(s[3]))mias.add(s);unicas(mias);
   Collections.sort(mias,new Comparator<String[]>(){public int compare(String[]a,String[]b){return (u.getInt(f+b[3],0)*10+u.getInt(b[3],0))-(u.getInt(f+a[3],0)*10+u.getInt(a[3],0));}});
   for(String[]s:mias.subList(0,Math.min(6,mias.size()))){shown.add(s);para.add(s[3]);}for(String[]s:dest)if(!para.contains(s[3]))shown.add(s);}
  else if(tab==1&&dep==null){deps=true;TreeMap<String,Integer>m=new TreeMap<String,Integer>();if(!Mias.vacia(all))shown.add(new String[]{Mias.GRUPO,"Mis emisoras",Mias.cuantas(all)+(Mias.cuantas(all)==1?" agregada por mí":" agregadas por mí"),"#","","D","","","","","","",""});
   for(String[]s:all){if(s[0].equals(Mias.GRUPO))continue;Integer n=m.get(s[0]);m.put(s[0],n==null?1:n+1);}
   for(Map.Entry<String,Integer>e:m.entrySet())shown.add(new String[]{e.getKey(),e.getKey(),e.getValue()+" emisoras","#","","D","","","","","","",""});}
  else{for(String[]s:all)if(tab==1?dep.equals(Mias.GRUPO)?Mias.es(s):s[0].equals(dep):fav.contains(s[3]))shown.add(s);if(tab==2)unicas(shown);
   if(tab==2){final SharedPreferences u=getSharedPreferences("uso",0);final boolean az=pr().getBoolean("az",true);
    Collections.sort(shown,new Comparator<String[]>(){public int compare(String[]a,String[]b){int x=az?0:u.getInt(b[3],0)-u.getInt(a[3],0);return x!=0?x:a[8].compareTo(b[8]);}});}}
  if(onlyOk&&!deps)for(Iterator<String[]>i=shown.iterator();i.hasNext();){String[]s=i.next();if(bad.contains(s[3]))i.remove();}
  bus.resultado(shown.size());if(busca)agrupar(t);else bus.sitios(new ArrayList<String[]>());
  if(busca&&shown.size()<4||deps||!busca&&tab==1&&Mias.GRUPO.equals(dep))shown.add(deps?0:shown.size(),Lugares.fila("N","Agregar emisora","Con el link del streaming","nueva"));
  for(int i=0;i<3;i++){tabs[i].setAlpha(i==tab?1:.7f);GradientDrawable line=box(-1,2);LayerDrawable l=new LayerDrawable(new Drawable[]{line});l.setLayerGravity(0,80);l.setLayerSize(0,-1,dp(3));l.setLayerInset(0,dp(16),0,dp(16),0);tabs[i].setBackground(i==tab?l:null);}
  title.setText(tab==1&&dep!=null&&!busca?dep.equals(Mias.GRUPO)?"Mis emisoras":dep:"Radio Fm Plus");int ancho=getResources().getConfiguration().screenWidthDp;gv.setNumColumns(grupos?1:grid&&!deps?Math.max(3,ancho/130):Math.max(1,ancho/380));gv.setAdapter(ad);}
 static boolean words(String text,String q){String[]t=text.split(" ");for(String w:q.split(" ")){if(text.contains(w))continue;boolean ok=false;if(w.length()>3&&!w.matches(".*[0-9].*"))for(String x:t)if(casi(w,x)){ok=true;break;}if(!ok)return false;}return true;}
 /* iguales salvo una letra cambiada, de más o de menos */
 static boolean casi(String a,String b){int n=a.length(),m=b.length();if(Math.abs(n-m)>1)return false;int i=0;while(i<n&&i<m&&a.charAt(i)==b.charAt(i))i++;return a.substring(Math.min(n,i+(n>=m?1:0))).equals(b.substring(Math.min(m,i+(m>=n?1:0))));}
 static String franja(){return "h"+Calendar.getInstance().get(Calendar.HOUR_OF_DAY)/4+"|";}
 final Set<String>para=new HashSet<String>(),intentadas=new HashSet<String>();String fallo="";
 boolean conectado(){android.net.NetworkInfo n=((android.net.ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE)).getActiveNetworkInfo();return n!=null&&n.isConnected();}
 /* si una señal falla, prueba otra ciudad de la misma emisora (máximo 3) */
 void respaldo(Emisora e){if(e.getStreaming().equals(fallo))return;fallo=e.getStreaming();intentadas.add(fallo);if(intentadas.size()>3)return;String n=norm(e.getNombre());
  for(String[]s:all)if(s[8].equals(n)&&!intentadas.contains(s[3])&&!bad.contains(s[3])){Toast.makeText(this,"Señal caída. Probando "+s[2],1).show();final String[]otra=s;timer.postDelayed(new Runnable(){public void run(){conectar(otra);}},800);return;}}
 void toggle(String[]s){if(!fav.remove(s[3]))fav.add(s[3]);pr().edit().putStringSet("fav",new HashSet<String>(fav)).apply();redraw();refresh();}
 void redraw(){Parcelable p=gv.onSaveInstanceState();filter();gv.onRestoreInstanceState(p);}
 String[]last(){String u=current();if(u.length()==0)u=getSharedPreferences("uso",0).getString("last","");for(String[]s:all)if(s[3].equals(u))return s;return null;}
 String pintada="";
 String current(){Emisora e=ReproductorRadio.INSTANCE.getEmisoraActual();return e==null?"":e.getStreaming();}
 void play(String[]s){intentadas.clear();fallo="";conectar(s);}
 void conectar(String[]s){SharedPreferences u=getSharedPreferences("uso",0);u.edit().putInt(franja()+s[3],u.getInt(franja()+s[3],0)+1).putInt(s[3],u.getInt(s[3],0)+1).putString("last",s[3]).apply();
  ReproductorRadio.INSTANCE.reproducir(this,new Emisora(s[0],s[1],s[2],s[3],s[6],s[5].equals("1"),s[7],s[9]));redraw();refresh();bateria(false);}
 void learn(){Emisora e=ReproductorRadio.INSTANCE.getEmisoraActual();if(e==null)return;String x=ReproductorRadio.INSTANCE.getEstado();
  boolean down=x.startsWith("No se pudo");if(!down&&!x.startsWith("🔴"))return;if(down&&!conectado())return;if(!down){intentadas.clear();fallo="";}Set<String>b=new HashSet<String>(pr().getStringSet("bad",new HashSet<String>()));
  if(down?b.add(e.getStreaming()):b.remove(e.getStreaming()))pr().edit().putStringSet("bad",b).apply();if(down){bad=b;respaldo(e);}}
 void refresh(){Ritmo.revisar();if(now==null)return;learn();String[]s=last();boolean on=ReproductorRadio.INSTANCE.getEmisoraActual()!=null;
  now.setText(s==null?"Elige una emisora":s[1]);String que=on?ReproductorRadio.INSTANCE.getEstado():"Detenido";if(on&&que.startsWith("🔴"))que=Cancion.hay()?"♪ "+Cancion.texto():"🔴 En vivo";if(!que.contentEquals(st.getText()))st.setText(que);play.setText(on&&!ReproductorRadio.INSTANCE.getPausada()?"■":"▶");heart.setText(s!=null&&fav.contains(s[3])?"♥":"♡");
  barLogo.removeAllViews();if(s!=null)barLogo.addView(logo(s),-1,-1);
  if(on&&Cancion.caratula!=null){ImageView im=new ImageView(this);im.setImageBitmap(Cancion.caratula);im.setScaleType(ImageView.ScaleType.CENTER_CROP);im.setBackground(box(CARD,10));im.setClipToOutline(true);barLogo.addView(im,-1,-1);}}
 /* Android puede "dormir" la app al salir de ella. Se explica y se pide permiso una sola vez; en el menú se puede volver a abrir. */
 void bateria(boolean pedida){final PowerManager pm=(PowerManager)getSystemService(POWER_SERVICE);boolean libre=pm.isIgnoringBatteryOptimizations(getPackageName());
  boolean avisos=Build.VERSION.SDK_INT<24||((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).areNotificationsEnabled();
  if(!pedida){if(libre||pr().getBoolean("bateria",false))return;pr().edit().putBoolean("bateria",true).apply();}
  AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle("Seguir sonando en segundo plano");
  if(!avisos)b.setMessage("Las notificaciones de Radio Fm Plus están apagadas. Actívalas para ver la ventanita con la emisora, la pausa y el botón de apagar.").setPositiveButton("Abrir ajustes",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){ajustes();}}).setNegativeButton("Ahora no",null);
  else if(!libre)b.setMessage("Para que la radio no se apague al salir de la app o al bloquear la pantalla, Android no debe dormirla.\n\nEn el siguiente cuadro elige «Permitir».").setPositiveButton("Continuar",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
    try{startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,android.net.Uri.parse("package:"+getPackageName())));}catch(Exception e){ajustes();}}}).setNegativeButton("Ahora no",null);
  else b.setMessage("Ya está activado: la radio sigue sonando fuera de la app.\n\nSi aun así se apaga (pasa en algunos Xiaomi, Huawei, Oppo, Vivo, Tecno o Samsung), entra a los ajustes de la app y activa «Inicio automático» y Batería «Sin restricciones».").setPositiveButton("Listo",null).setNeutralButton("Abrir ajustes",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){ajustes();}});
  b.show();}
 void ajustes(){try{startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())));}catch(Exception e){}}
 void pick(String t,String[]items,DialogInterface.OnClickListener c){new AlertDialog.Builder(this).setTitle(t).setItems(items,c).show();}
 void menu(){final Dialog d=new Dialog(this);d.requestWindowFeature(1);LinearLayout l=line(1);l.setBackgroundColor(CARD);l.setPadding(0,dp(24),0,0);
  String[]items={"Radio","☾   Apagado automático","≡   Ecualizador","⚡   Comprobar emisoras",(onlyOk?"●":"○")+"   Ocultar las que no responden","↻   Actualizar logos","Personalizar","◐   Apariencia","↕   Ordenar favoritas","▶   Seguir sonando en segundo plano","+   Agregar emisora"};
  for(int i=0;i<items.length;i++){final int k=i;boolean h=i==0||i==6;TextView t=text(items[i],h?14:16,h?SUB:TXT);t.setPadding(dp(24),dp(15),dp(16),dp(15));l.addView(t,-1,-2);
   if(!h)t.setOnClickListener(new View.OnClickListener(){public void onClick(View v){d.dismiss();action(k);}});}
  ScrollView sv=new ScrollView(this);sv.setBackgroundColor(CARD);sv.addView(l);d.setContentView(sv);d.show();
  Window w=d.getWindow();w.setBackgroundDrawable(new ColorDrawable(CARD));w.setGravity(3);w.setLayout(dp(290),-1);}
 void action(int k){
  if(k==1){final int[]m={0,15,30,60,90};pick("Apagar en",new String[]{"Desactivar","15 min","30 min","60 min","90 min"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int i){timer.removeCallbacks(off);if(m[i]>0)timer.postDelayed(off,m[i]*60000L);}});}
  if(k==2)Ecualizador.mostrar(this);
  if(k==3)scan();
  if(k==4){onlyOk=!onlyOk;filter();}
  if(k==5){new java.io.File(getFilesDir(),"logos.json").delete();Logos.none.clear();Logos.load(this,new Runnable(){public void run(){ad.notifyDataSetChanged();}});}
  if(k==7)pick("Apariencia",new String[]{"Automático (como el celular)","Claro","Oscuro"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int i){pr().edit().putInt("tema",i).apply();recreate();}});
  if(k==9)bateria(true);
  if(k==10)Mias.formulario(this,null,"");
  if(k==8)pick("Ordenar favoritas",new String[]{"De la A a la Z","Más escuchadas"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int i){pr().edit().putBoolean("az",i==0).apply();filter();}});}
 static final Handler timer=new Handler(Looper.getMainLooper());static final Runnable off=new Runnable(){public void run(){ReproductorRadio.INSTANCE.detener();}};
 final kotlin.jvm.functions.Function0<kotlin.Unit> watch=new kotlin.jvm.functions.Function0<kotlin.Unit>(){public kotlin.Unit invoke(){if(!current().equals(pintada)){pintada=current();ad.notifyDataSetChanged();}refresh();return kotlin.Unit.INSTANCE;}};
 void scan(){if(scanning)return;scanning=true;Toast.makeText(this,"Comprobando. Puede tardar; deja la app abierta.",1).show();getWindow().addFlags(128);
  final java.util.concurrent.ExecutorService ex=java.util.concurrent.Executors.newFixedThreadPool(5);
  final Set<String>down=Collections.synchronizedSet(new HashSet<String>());final java.util.concurrent.atomic.AtomicInteger done=new java.util.concurrent.atomic.AtomicInteger();final List<String[]>lista=new ArrayList<String[]>();for(String[]s:all)if(s[7].length()>0)lista.add(s);final int total=lista.size();
  for(final String[]s:lista)ex.execute(new Runnable(){public void run(){if(Net.caida(s[7])&&(s[9].length()==0||Net.caida(s[9])))down.add(s[3]);final int n=done.incrementAndGet();
   runOnUiThread(new Runnable(){public void run(){title.setText(n+"/"+total);if(n<total)return;scanning=false;getWindow().clearFlags(128);
    if(down.size()<=total*9/10){pr().edit().putStringSet("bad",new HashSet<String>(down)).apply();onlyOk=true;}filter();Toast.makeText(Main.this,down.size()+" no respondieron",1).show();}});}});
  ex.shutdown();}
 public void onBackPressed(){if(bus!=null&&bus.activo())bus.cerrar();else if(dep!=null){dep=null;filter();}else super.onBackPressed();}
 protected void onResume(){super.onResume();ReproductorRadio.INSTANCE.observar(watch);refresh();}
 protected void onPause(){super.onPause();ReproductorRadio.INSTANCE.dejarDeObservar(watch);}
}
