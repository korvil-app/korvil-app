package br.com.korvil.kl.telinha;
import android.content.*;
import org.json.*;
import java.util.*;
/** V69 Ponte Kai -> K-A.I (aqui no chat).
 * Honesto: o K-A.I daqui NAO tem API propria, entao o Kai nao manda
 * comando sozinho pra ca. A ponte guarda cada comando numa fila local
 * (celular+PC sincronizam pela Mesh), tenta executar no aparelho com
 * as APIs dele + offline, e deixa a fila pronta pra copiar/compartilhar
 * e colar aqui: colou aqui, o K-A.I executa e constroi de verdade. */
final class PonteKai{
 private PonteKai(){}
 private static SharedPreferences p(Context c){return c.getSharedPreferences("ponte_kai_v69",Context.MODE_PRIVATE);}
 static JSONArray fila(Context c){try{return new JSONArray(p(c).getString("fila","[]"));}catch(Exception e){return new JSONArray();}}
 private static void salvar(Context c,JSONArray f){p(c).edit().putString("fila",f.toString()).apply();}
 static String linhas(Context c){JSONArray f=fila(c);StringBuilder s=new StringBuilder();
  for(int i=0;i<f.length();i++){JSONObject o=f.optJSONObject(i);if(o==null)continue;
   if(s.length()>0)s.append("\n");s.append(o.optString("id")).append("|").append(o.optString("origem"))
    .append("|").append(o.optString("estado")).append("|").append(o.optString("texto").replace("\n"," "));}
  return s.toString();}
 static void mesclar(Context c,String outras){if(outras==null||outras.isEmpty())return;
  JSONArray f=fila(c);Set<String> ids=new HashSet<>();
  for(int i=0;i<f.length();i++){JSONObject o=f.optJSONObject(i);if(o!=null)ids.add(o.optString("id"));}
  for(String l:outras.split("\n")){String[] a=l.split("\\|",4);if(a.length<4||ids.contains(a[0]))continue;
   try{f.put(new JSONObject().put("id",a[0]).put("origem",a[1]).put("estado",a[2]).put("texto",a[3]));}catch(Exception ignored){}}
  salvar(c,f);}
 private static int pendentes(JSONArray f){int n=0;for(int i=0;i<f.length();i++){JSONObject o=f.optJSONObject(i);
  if(o!=null&&!"concluido".equals(o.optString("estado")))n++;}return n;}
 private static String textoFila(Context c){JSONArray f=fila(c);StringBuilder s=new StringBuilder("Comandos pro K-A.I (ponte Kai V69):\n");
  int n=0;for(int i=0;i<f.length();i++){JSONObject o=f.optJSONObject(i);if(o==null||"concluido".equals(o.optString("estado")))continue;
   s.append(++n).append(". [").append(o.optString("origem")).append("] ").append(o.optString("texto")).append("\n");}
  return n==0?"Fila do K-A.I vazia, Criador.":s.toString().trim();}
 static String responder(Context c,String f,String original){
  boolean ponte=f.contains("k-a.i")||f.contains("k a i")||f.contains("ponte")||f.contains("fila de comando")||f.contains("fila do kai");
  if(!ponte)return null;
  if(f.contains("copia")||f.contains("copiar")){try{ClipboardManager cm=(ClipboardManager)c.getSystemService(Context.CLIPBOARD_SERVICE);
   cm.setPrimaryClip(ClipData.newPlainText("fila-kai",textoFila(c)));
   return "Fila copiada, Criador. Cola la no chat do K-A.I que ele executa.";}catch(Exception e){return textoFila(c);}}
  if(f.contains("compartilha")||f.contains("envia")&&f.contains("fila")){try{
   Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,textoFila(c));
   i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);c.startActivity(Intent.createChooser(i,"Fila pro K-A.I").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   return "Abrindo compartilhar da fila, Criador. Escolhe onde mandar pro K-A.I.";}catch(Exception e){return textoFila(c);}}
  if(f.contains("conclui")||f.contains("feito")||f.contains("limpa")){JSONArray fila=fila(c);int n=0;
   for(int i=0;i<fila.length();i++){JSONObject o=fila.optJSONObject(i);if(o!=null&&!"concluido".equals(o.optString("estado"))){
    try{o.put("estado","concluido");}catch(Exception ignored){}n++;}}
   salvar(c,fila);return n+" comando(s) marcado(s) concluido(s) na ponte, Criador.";}
  if(f.contains("fila")||f.contains("status")||f.contains("ponte")&&f.contains("como"))
   return textoFila(c)+"\nPonte: sem API do K-A.I, a fila fica salva aqui e no PC pela Mesh; fala 'copia fila do K-A.I' e cola la que ele faz.";
  // mandar comando: "manda pro k-a.i X" / "passa pro k-a.i X" / "comando pro k-a.i X"
  String cmd=original.replaceAll("(?i)^.*?(manda|passa|envia|comando|pede)(r)?( pro| para o| pra| ao)? k[- ]?a\\.?i\\.?[: ]*","").trim();
  if(cmd.length()<3||cmd.equalsIgnoreCase(original.trim()))
   return "Fala assim, Criador: Kai, manda pro K-A.I criar tal coisa. Eu guardo na fila, tento fazer aqui com tuas APIs e offline, e a fila vai pronta pra colar la.";
  JSONArray fila=fila(c);String id="c"+System.currentTimeMillis();
  try{fila.put(new JSONObject().put("id",id).put("origem","celular").put("estado","pendente").put("texto",cmd));}catch(Exception ignored){}
  salvar(c,fila);
  return "Guardado na fila pro K-A.I, Criador: "+cmd+". Pendentes: "+pendentes(fila)
   +". Sem API dele eu nao mando sozinho; fala 'copia fila do K-A.I' e cola la, ou 'compartilha fila'. Aqui eu tento com tuas APIs e offline.";
 }
}
