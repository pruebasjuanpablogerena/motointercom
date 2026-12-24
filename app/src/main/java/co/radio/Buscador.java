package co.radio;import com.motointercom.app.R;
import android.content.Context;import android.content.SharedPreferences;import android.graphics.*;import android.graphics.drawable.*;import android.text.*;import android.view.*;import android.view.inputmethod.*;import android.widget.*;
import java.util.*;
/* Barra de búsqueda: recientes, ideas por género, filtros por tipo de señal y contador de resultados. */
class Buscador extends LinearLayout{
 static final int TODAS=0,FM=1,AM=2,ENLINEA=3,CONSENAL=4;static final String[]TIPOS={"Todas","FM","AM","Solo internet","Con señal en vivo"};
 static final String[]IDEAS={"Salsa","Vallenato","Noticias","Cristiana","Popular","Romántica","Rock","Universidad"};
 final Main a;final EditText q;final ImageView borrar;final LinearLayout caja,fila;final HorizontalScrollView tira;final TextView cuenta;int tipo;final int fondo,texto,suave,acento;
 private final Runnable buscar=new Runnable(){public void run(){a.filter();}};
 Buscador(final Main a){super(a);this.a=a;setOrientation(VERTICAL);setBackgroundColor(a.BAR);setPadding(a.dp(12),a.dp(2),a.dp(12),a.dp(4));
  fondo=a.dark?0xff161925:-1;texto=a.TXT;suave=a.SUB;acento=a.dark?0xff9ba6ff:0xff535da4;
  caja=a.line(0);caja.setElevation(a.dp(3));addView(caja,-1,a.dp(50));
  ImageView lupa=icono(R.drawable.ic_buscar,acento,null);caja.addView(lupa,a.dp(48),-1);
  q=new EditText(a);q.setHint("Emisora, ciudad o departamento");q.setSingleLine();q.setTextSize(16);q.setTextColor(texto);q.setHintTextColor(suave);q.setBackground(null);q.setPadding(0,0,0,0);q.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_EXTRACT_UI);q.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);q.setContentDescription("Buscar emisora");
  caja.addView(q,new LayoutParams(0,-1,1));
  borrar=icono(R.drawable.ic_cerrar,suave,new OnClickListener(){public void onClick(View v){if(q.length()>0)q.setText("");else cerrar();}});borrar.setContentDescription("Borrar búsqueda");caja.addView(borrar,a.dp(44),-1);
  tira=new HorizontalScrollView(a);tira.setHorizontalScrollBarEnabled(false);fila=a.line(0);fila.setPadding(0,a.dp(8),0,a.dp(4));tira.addView(fila);addView(tira,-1,-2);
  cuenta=a.text("",12,0xffdfe2ff);cuenta.setPadding(a.dp(6),a.dp(2),0,a.dp(2));addView(cuenta,-1,-2);
  q.addTextChangedListener(new TextWatcher(){public void afterTextChanged(Editable e){pintar();removeCallbacks(buscar);postDelayed(buscar,120);}public void beforeTextChanged(CharSequence s,int i,int j,int k){}public void onTextChanged(CharSequence s,int i,int j,int k){}});
  q.setOnFocusChangeListener(new OnFocusChangeListener(){public void onFocusChange(View v,boolean f){pintar();}});
  q.setOnEditorActionListener(new TextView.OnEditorActionListener(){public boolean onEditorAction(TextView v,int k,KeyEvent e){recordar();teclado(false);return true;}});
  pintar();}
 ImageView icono(int r,int color,OnClickListener c){ImageView i=new ImageView(a);i.setImageResource(r);i.setColorFilter(color);i.setScaleType(ImageView.ScaleType.CENTER);if(c!=null)i.setOnClickListener(c);return i;}
 String consulta(){return q.getText().toString().trim();}
 boolean activo(){return q.hasFocus()||q.length()>0||tipo!=TODAS;}
 /* hay que mostrar resultados en lugar de la pestaña */
 boolean buscando(){return consulta().length()>0||tipo!=TODAS;}
 void teclado(boolean ver){InputMethodManager m=(InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE);if(m==null)return;if(ver)m.showSoftInput(q,0);else m.hideSoftInputFromWindow(q.getWindowToken(),0);}
 void cerrar(){tipo=TODAS;q.setText("");teclado(false);q.clearFocus();pintar();a.filter();}
 boolean acepta(String[]s){switch(tipo){case FM:return s[2].contains("FM ");case AM:return s[2].contains("AM ");case ENLINEA:return !s[2].matches(".*(AM|FM) [0-9].*");case CONSENAL:return !a.bad.contains(s[3]);}return true;}
 void resultado(int n){cuenta.setVisibility(buscando()?VISIBLE:GONE);cuenta.setText(n==0?"Sin resultados. Prueba con la ciudad o la frecuencia.":n==1?"1 emisora":n+" emisoras");}
 List<String>recientes(){String g=a.pr().getString("recientes","");List<String>l=new ArrayList<String>();for(String x:g.split("\n"))if(x.length()>0)l.add(x);return l;}
 void recordar(){String t=consulta();if(t.length()<2)return;List<String>l=recientes();for(Iterator<String>i=l.iterator();i.hasNext();)if(Main.norm(i.next()).equals(Main.norm(t)))i.remove();l.add(0,t);while(l.size()>6)l.remove(l.size()-1);a.pr().edit().putString("recientes",TextUtils.join("\n",l)).apply();}
 void poner(String t){q.setText(t);q.setSelection(t.length());}
 void pintar(){boolean foco=q.hasFocus();GradientDrawable g=a.box(fondo,25);g.setStroke(a.dp(foco?2:1),foco?(a.dark?0xff9ba6ff:0xffffd23f):0x33888888);caja.setBackground(g);borrar.setVisibility(q.length()>0||foco?VISIBLE:GONE);
  tira.setVisibility(activo()?VISIBLE:GONE);fila.removeAllViews();if(!buscando())cuenta.setVisibility(GONE);if(!activo())return;
  if(q.length()==0&&tipo==TODAS){List<String>r=recientes();for(final String x:r)ficha(x,true,false,new OnClickListener(){public void onClick(View v){poner(x);}});
   if(!r.isEmpty())ficha("Borrar recientes",false,false,new OnClickListener(){public void onClick(View v){a.pr().edit().remove("recientes").apply();pintar();}});}
  if(q.length()>0)for(final String[]x:sitios)ficha("📍 "+x[0],false,false,new OnClickListener(){public void onClick(View v){a.irA(x[1]);}});
  for(int i=0;i<TIPOS.length;i++){final int k=i;ficha(TIPOS[i],false,tipo==i,new OnClickListener(){public void onClick(View v){tipo=k;pintar();a.filter();}});}
  if(q.length()==0)for(final String x:IDEAS)ficha(x,false,false,new OnClickListener(){public void onClick(View v){poner(x);}});}
 /* ciudades encontradas: al tocar una se salta a ella */
 private List<String[]>sitios=new ArrayList<String[]>();private String firma="";
 void sitios(List<String[]>l){StringBuilder b=new StringBuilder();for(String[]x:l)b.append(x[0]).append('|');if(b.toString().equals(firma))return;firma=b.toString();sitios=l;pintar();tira.scrollTo(0,0);}
 void ficha(String t,boolean reciente,boolean elegida,OnClickListener c){TextView v=a.text(t,13,elegida?0xff30366b:-1);v.setGravity(17);v.setPadding(a.dp(14),0,a.dp(14),0);v.setMinHeight(a.dp(36));GradientDrawable g=a.box(elegida?-1:0x22ffffff,18);g.setStroke(a.dp(1),elegida?-1:0x44ffffff);v.setBackground(g);
  if(reciente){Drawable d=a.getDrawable(R.drawable.ic_reciente).mutate();d.setTint(0xffdfe2ff);d.setBounds(0,0,a.dp(16),a.dp(16));v.setCompoundDrawables(d,null,null,null);v.setCompoundDrawablePadding(a.dp(6));}
  v.setOnClickListener(c);LayoutParams lp=new LayoutParams(-2,a.dp(36));lp.rightMargin=a.dp(8);fila.addView(v,lp);}
 /* resalta en el texto las palabras buscadas */
 CharSequence resaltar(String s,int color){String t=Lugares.limpiar(Main.norm(consulta()));if(t.length()==0)return s;String n=Main.norm(s);if(n.length()!=s.length())return s;SpannableString r=new SpannableString(s);
  for(String w:Main.norm(t).split(" ")){if(w.length()==0)continue;for(int i=n.indexOf(w);i>=0;i=n.indexOf(w,i+w.length())){r.setSpan(new android.text.style.ForegroundColorSpan(color),i,i+w.length(),0);r.setSpan(new android.text.style.StyleSpan(1),i,i+w.length(),0);}}return r;}
}
