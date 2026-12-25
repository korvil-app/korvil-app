package br.com.korvil.kl.telinha;
import android.content.*;
import org.json.*;
import java.util.*;
/** V72 Ponte Kai -> K-A.I (aqui no chat).
 * V72: TUDO que o dono fala/digita pro Kai sincroniza SOZINHO nesta
 * ponte (fila local + Mesh celular/PC + arquivo comandos.txt no repo
 * quando o token GitHub esta no cofre) - nao precisa falar "manda pro
 * K-A.I" nem explicar pra passar. O K-A.I le o arquivo, entende e
 * executa; todos sincronizam. As APIs que ele ja colocou (chaves no
 * cofre) continuam sendo usadas pelo Kai no aparelho, junto do
 * offline. Honesto: o K-A.I daqui NAO tem API propria; a ponte e o
 * arquivo no repositorio. Senha/chave/token/codigo NUNCA sincroniza. */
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
 private static String textoFila(Context c){JSONArray f=fila(c);StringBuilder s=new StringBuilder("Comandos pro K-A.I (ponte Kai V72):\n");
  int n=0;for(int i=0;i<f.length();i++){JSONObject o=f.optJSONObject(i);if(o==null||"concluido".equals(o.optString("estado")))continue;
   s.append(++n).append(". [").append(o.optString("origem")).append("] ").append(o.optString("texto")).append("\n");}
  return n==0?"Fila do K-A.I vazia, Criador.":s.toString().trim();}


 // ---- V72: sincroniza automatico tudo que falar pro Kai ----
 private static boolean sensivel(String f,String original){
  if(f.contains("senha")||f.contains("chave")||f.contains("token")
   ||f.contains("desbloquear")||f.contains("codigo korvil")
   ||f.contains("api key")||f.contains("apikey"))return true;
  String o=original==null?"":original;
  return o.matches("(?s).*(ghp_|github_pat_|gsk_|sk-ant-|sk-|AIza|xai-)[A-Za-z0-9_\\-]{8,}.*")
   ||o.matches("(?s).*\\b(GROQ|OPENAI|GEMINI|GITHUB|CLOUDFLARE)\\s*=.*");}
 static boolean registrarAutomatico(Context c,String original){
  try{
   if(original==null)return false;
   String texto=original.trim().replaceAll("\\s+"," ");
   String f=ComandosKai.normalizar(texto);
   if(texto.length()<3)return false;
   // confirmacoes curtas e meta-comandos da ponte nao duplicam
   if(f.matches("kai|sim|nao|certo|beleza|pode|quero|vai|obrigado|obrigada|ok|tchau"))return false;
   if(f.contains("k-a.i")||f.contains("k a i")||f.contains("ponte")
    ||f.contains("fila de comando")||f.contains("fila do kai"))return false;
   if(sensivel(f,texto))return false;
   JSONArray fila=fila(c);
   for(int i=Math.max(0,fila.length()-5);i<fila.length();i++){
    JSONObject o=fila.optJSONObject(i);
    if(o!=null&&!"concluido".equals(o.optString("estado"))
     &&ComandosKai.normalizar(o.optString("texto")).equals(f))return false;}
   fila.put(new JSONObject().put("id","c"+System.currentTimeMillis())
    .put("origem","celular").put("estado","pendente").put("texto",semSegredo(texto)));
   salvar(c,fila);enviarRepo(c);return true;
  }catch(Exception e){return false;}}

 // ---- V72: ponte arquivo texto no repositorio (tipo chat) ----
 // Kai escreve comandos em versoes/ponte/comandos.txt no repo dele;
 // o K-A.I daqui le esse arquivo, executa e responde em respostas.txt.
 // Token GitHub: so do cofre do aparelho (caixa de chaves), nunca no
 // codigo/repo/log. Sem token, nao envia: orienta colar na caixa.
 static final String PONTE_REPO="korvil-app/korvil-app";
 static final String PONTE_ARQ="versoes/ponte/comandos.txt";
 static String semSegredo(String t){return t==null?"":t
  .replaceAll("(ghp_|github_pat_|gsk_|sk-ant-|sk-|AIza|xai-)[A-Za-z0-9_\\-]{8,}","[chave escondida]");}
 private static String tokenGithub(Context c){try{
  JSONObject raiz=new JSONObject(CofreChaves.ler(c));JSONObject apis=raiz.optJSONObject("apis");
  if(apis!=null){Iterator<String> it=apis.keys();while(it.hasNext()){String n=it.next();
   JSONObject o=apis.optJSONObject(n);String v=o==null?"":o.optString("key");
   if(v.startsWith("ghp_")||v.startsWith("github_pat_")||n.toLowerCase().contains("github"))return v;}}
 }catch(Exception ignored){}return "";}
 private static String http(String metodo,String url,String token,String corpo)throws Exception{
  java.net.HttpURLConnection h=(java.net.HttpURLConnection)new java.net.URL(url).openConnection();
  h.setRequestMethod(metodo);h.setConnectTimeout(15000);h.setReadTimeout(20000);
  h.setRequestProperty("Accept","application/vnd.github+json");
  h.setRequestProperty("User-Agent","KORVIL-Kai");
  if(token!=null&&!token.isEmpty())h.setRequestProperty("Authorization","Bearer "+token);
  if(corpo!=null){h.setDoOutput(true);h.setRequestProperty("Content-Type","application/json");
   h.getOutputStream().write(corpo.getBytes("UTF-8"));}
  int cod=h.getResponseCode();
  java.io.InputStream in=cod<400?h.getInputStream():h.getErrorStream();
  String r="";if(in!=null){byte[] b=new byte[8192];int n;java.io.ByteArrayOutputStream o=new java.io.ByteArrayOutputStream();
   while((n=in.read(b))>0)o.write(b,0,n);r=o.toString("UTF-8");}
  if(cod>=400)throw new Exception("HTTP "+cod);
  return r;}
 static void enviarRepo(final Context c){
  final String token=tokenGithub(c);if(token.isEmpty())return;
  new Thread(new Runnable(){public void run(){try{
   String api="https://api.github.com/repos/"+PONTE_REPO+"/contents/"+PONTE_ARQ;
   String atual="",sha=null;
   try{JSONObject o=new JSONObject(http("GET",api,token,null));sha=o.optString("sha",null);
    atual=new String(android.util.Base64.decode(o.optString("content").replace("\n",""),android.util.Base64.DEFAULT),"UTF-8");
   }catch(Exception ignored){}
   StringBuilder novo=new StringBuilder(atual);int add=0;
   JSONArray f=fila(c);
   for(int i=0;i<f.length();i++){JSONObject o=f.optJSONObject(i);if(o==null)continue;
    if("concluido".equals(o.optString("estado")))continue;
    if(atual.contains(o.optString("id")))continue;
    novo.append("[").append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.US).format(new Date()))
     .append("] [").append(o.optString("origem")).append("] ").append(o.optString("id"))
     .append(" | pendente | ").append(semSegredo(o.optString("texto")).replace("\n"," ")).append("\n");add++;}
   if(add==0)return;
   JSONObject corpo=new JSONObject().put("message","Kai: comandos ponte V72")
    .put("content",android.util.Base64.encodeToString(novo.toString().getBytes("UTF-8"),android.util.Base64.NO_WRAP));
   if(sha!=null)corpo.put("sha",sha);
   http("PUT",api,token,corpo.toString());
  }catch(Exception ignored){}}}).start();}
 static String lerRespostasRepo(final Context c){
  // leitura publica do arquivo de respostas (sem token)
  final String[] out={""};Thread t=new Thread(new Runnable(){public void run(){try{
   out[0]=http("GET","https://raw.githubusercontent.com/"+PONTE_REPO+"/main/versoes/ponte/respostas.txt",null,null);
  }catch(Exception e){out[0]="";}}});t.start();
  try{t.join(12000);}catch(Exception ignored){}
  if(out[0].trim().isEmpty())return "Ainda sem resposta do K-A.I no arquivo da ponte, Criador.";
  String[] ls=out[0].trim().split("\n");StringBuilder s=new StringBuilder("Respostas do K-A.I na ponte:\n");
  for(int i=Math.max(0,ls.length-5);i<ls.length;i++)s.append(ls[i]).append("\n");
  return s.toString().trim();}
 /** V72: registra direto na fila+repo (ex.: troca de conta confirmada). */
 static void registrarDireto(Context c,String texto){try{
  JSONArray fila=fila(c);
  fila.put(new JSONObject().put("id","c"+System.currentTimeMillis())
   .put("origem","celular").put("estado","pendente").put("texto",semSegredo(texto)));
  salvar(c,fila);enviarRepo(c);}catch(Exception ignored){}}
 static String responder(Context c,String f,String original){
  boolean ponte=f.contains("k-a.i")||f.contains("k a i")||f.contains("ponte")||f.contains("fila de comando")||f.contains("fila do kai");
  if(!ponte)return null;
  if(f.contains("resposta"))return lerRespostasRepo(c);
  if(f.contains("repositorio")||f.contains("repo")||f.contains("arquivo")||f.contains("envia")&&f.contains("ponte")){
   if(tokenGithub(c).isEmpty())return "Pra mandar pro arquivo do repositorio, cola teu token do GitHub na caixa de chaves (fica so no cofre do aparelho, nunca no repo). Sem token eu guardo na fila e voce copia aqui.";
   enviarRepo(c);return "Mandando a fila pro arquivo versoes/ponte/comandos.txt do repositorio, Criador. O K-A.I le la, executa e responde em respostas.txt; fala 'respostas da ponte' pra eu ler.";}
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
   return textoFila(c)+"\nPonte V72: tudo que voce fala pra mim ja sincroniza sozinho aqui, no PC pela Mesh e no arquivo do repositorio (com teu token no cofre). Nao precisa mandar passar. Fala 'respostas da ponte' pra ler o que o K-A.I fez.";
  // mandar comando: "manda pro k-a.i X" / "passa pro k-a.i X" / "comando pro k-a.i X"
  String cmd=original.replaceAll("(?i)^.*?(manda|passa|envia|comando|pede)(r)?( pro| para o| pra| ao)? k[- ]?a\\.?i\\.?[: ]*","").trim();
  if(cmd.length()<3||cmd.equalsIgnoreCase(original.trim()))
   return "Nao precisa mandar passar, Criador: fala direto o que quer que eu ja sincronizo sozinho na ponte pro K-A.I ler, entender e executar, e sigo fazendo aqui com tuas APIs e offline.";
  JSONArray fila=fila(c);String id="c"+System.currentTimeMillis();
  try{fila.put(new JSONObject().put("id",id).put("origem","celular").put("estado","pendente").put("texto",cmd));}catch(Exception ignored){}
  salvar(c,fila);enviarRepo(c);
  return "Sincronizado na ponte pro K-A.I, Criador: "+cmd+". Pendentes: "+pendentes(fila)
   +". Daqui pra frente nao precisa mandar passar: tudo que voce falar pra mim sincroniza sozinho. Aqui sigo com tuas APIs e offline.";
 }
}
