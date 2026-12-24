package co.radio;
import java.util.*;
/* Ciudad y departamento de cada emisora, y resultados de búsqueda agrupados por ciudad. */
class Lugares{
 /* s[10] ciudad para mostrar, s[11] ciudad y s[12] departamento para buscar */
 static void ubicar(List<String[]>all){Map<String,Set<String>>donde=new HashMap<String,Set<String>>();Map<String,String>deptos=new HashMap<String,String>();
  for(String[]s:all){String i=s[2],c="";int k=i.indexOf(" - ");if(k>0&&i.substring(k+3).matches("(FM|AM|Online|Radio en línea|"+Mias.NOTA+").*"))c=i.substring(0,k).trim().replaceFirst("^Bogotá.*","Bogotá");s[10]=c;s[11]=Main.norm(c);s[12]="";
   if(!s[0].equals("INTERNET")&&!s[0].equals(Mias.GRUPO)){s[12]=Main.norm(s[0]);deptos.put(s[12],s[0]);if(c.length()>0){Set<String>d=donde.get(s[11]);if(d==null)donde.put(s[11],d=new HashSet<String>());d.add(s[12]);}}}
  for(String[]s:all){if(s[12].length()==0&&s[11].length()>0){Set<String>d=donde.get(s[11]);
    if(d!=null&&d.size()==1)s[12]=d.iterator().next();else if(deptos.containsKey(s[11]))s[12]=s[11];}
   if(s[11].equals("colombia")||s[11].equals(s[12])&&!s[12].equals("bogota")){s[10]="";s[11]="";}
   s[4]=Main.norm(s[1]+" "+s[2]+" "+s[0])+(s[12].length()>0&&!Main.norm(s[0]).equals(s[12])?" "+s[12]:"");}}
 static String titulo(String d){StringBuilder b=new StringBuilder();for(String w:d.toLowerCase(new Locale("es")).split(" ")){if(b.length()>0)b.append(' ');b.append(w.equals("del")||w.equals("de")||w.equals("y")?w:w.length()>0?Character.toUpperCase(w.charAt(0))+w.substring(1):"");}return b.toString();}
 /* "emisoras de Cali" se busca como "Cali" */
 static String limpiar(String t){return t.replaceFirst("^(emisoras|radios) (de|del|en) (la |el )?(?=\\S)","");}
 static final int NADA=0,PARTE=1,IGUAL=2;
 /* ¿lo escrito es (o empieza a ser) este lugar? Sirve cualquier palabra: Cali = Santiago de Cali */
 static int nota(String lugar,String t){if(lugar.length()==0||t.length()<3)return NADA;if(lugar.equals(t))return IGUAL;String l=" "+lugar+" ";if(l.contains(" "+t+" "))return t.matches("san|santa|santo|del|los|las|puerto|villa|valle|norte")?PARTE:IGUAL;return t.length()>3&&l.contains(" "+t)?PARTE:NADA;}
 static class Grupo{String clave,ciudad,depto;boolean exacto;final List<String[]>em=new ArrayList<String[]>();}
 /* grupos de ciudades que coinciden; vacío si no se escribió un lugar */
 static List<Grupo>buscar(List<String[]>de,String t){Map<String,Grupo>m=new LinkedHashMap<String,Grupo>();final Map<String,Integer>porDepto=new HashMap<String,Integer>();
  for(String[]s:de){int d=nota(s[12],t),c=nota(s[11],t),n=Math.max(d,c);if(n==NADA)continue;String k=s[12]+"|"+s[11];Grupo g=m.get(k);if(g==null){m.put(k,g=new Grupo());g.clave=k;g.ciudad=s[10];g.depto=s[12];}
   if(n==IGUAL)g.exacto=true;g.em.add(s);Integer x=porDepto.get(s[12]);porDepto.put(s[12],x==null?1:x+1);}
  List<Grupo>l=new ArrayList<Grupo>(m.values());final Map<String,Grupo>mayor=new HashMap<String,Grupo>();
  for(Grupo g:l){Grupo o=mayor.get(g.depto);if(g.ciudad.length()>0&&(o==null||g.em.size()>o.em.size()))mayor.put(g.depto,g);}
  /* por departamento; dentro, primero la ciudad con más emisoras y las demás de la A a la Z */
  Collections.sort(l,new Comparator<Grupo>(){int peso(Grupo g){return mayor.get(g.depto)==g?0:g.ciudad.length()>0?1:2;}public int compare(Grupo a,Grupo b){if(a.exacto!=b.exacto)return a.exacto?-1:1;int x=porDepto.get(b.depto)-porDepto.get(a.depto);if(x==0)x=a.depto.compareTo(b.depto);if(x==0)x=peso(a)-peso(b);return x!=0?x:Main.norm(a.ciudad).compareTo(Main.norm(b.ciudad));}});
  return l;}
 static String[]fila(String tipo,String titulo,String detalle,String clave){return new String[]{clave,titulo,detalle,"#"+clave,"",tipo,"","",Main.norm(titulo),"","","",""};}
}
