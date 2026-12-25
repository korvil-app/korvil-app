package br.com.korvil.kl.telinha;
import android.app.*;
import android.content.*;
import org.json.*;
import java.util.*;
import java.util.regex.*;
/** V72 Aviso destacado de creditos das contas do site (Muse).
 * Cada conta (Kai/K-A.I, Sistema K, KORVIL, K-TP e as novas que o
 * dono criar) tem o gasto de creditos registrado. Ao chegar em 80%
 * ou mais, o aviso fica DESTACADO e FIXO (notificacao permanente de
 * alta prioridade + aviso falado) para ele lembrar de trocar de
 * conta antes de acabar. A troca NUNCA acontece sozinha: so depois
 * de ele falar "confirma trocar conta ..." e que a passagem e
 * preparada (registrada na ponte pro proxima conta ler) e o app do
 * site e aberto para ELE entrar na outra conta (login/senha sao
 * dele, nunca capturados). Honesto: o Kai nao le os creditos do
 * site sozinho (sem API disso); quem avisa e o K-A.I de cada conta
 * escrevendo em versoes/ponte/creditos.txt, ou o dono falando
 * "Kai, creditos 80 conta Kai". O Kai confere o arquivo sozinho. */
final class CreditosContas{
 private CreditosContas(){}
 private static SharedPreferences p(Context c){return c.getSharedPreferences("creditos_contas_v72",Context.MODE_PRIVATE);}
 static final int LIMITE=80;
 private static JSONArray contas(Context c){
  try{String s=p(c).getString("contas","");if(!s.isEmpty())return new JSONArray(s);}catch(Exception ignored){}
  JSONArray a=new JSONArray();
  for(String n:new String[]{"Kai","Sistema K","KORVIL","K-TP"})
   try{a.put(new JSONObject().put("nome",n).put("pct",-1).put("estado","normal"));}catch(Exception ignored){}
  salvar(c,a);return a;}
 private static void salvar(Context c,JSONArray a){p(c).edit().putString("contas",a.toString()).apply();}
 static String linhas(Context c){JSONArray a=contas(c);StringBuilder s=new StringBuilder();
  for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o==null)continue;
   if(s.length()>0)s.append("\n");s.append(o.optString("nome")).append("|").append(o.optInt("pct",-1))
    .append("|").append(o.optString("estado","normal")).append("|").append(o.optString("email",""));}
  return s.toString();}
 static void mesclar(Context c,String outras){if(outras==null||outras.isEmpty())return;
  JSONArray a=contas(c);boolean mudou=false;
  for(String l:outras.split("\n")){String[] q=l.split("\\|",4);if(q.length<2)continue;
   int pct;try{pct=Integer.parseInt(q[1].trim());}catch(Exception e){continue;}
   JSONObject o=achar(a,q[0].trim(),true);
   if(q.length>3&&q[3].contains("@"))try{o.put("email",q[3].trim());mudou=true;}catch(Exception ignored){}
   if(o!=null&&pct>o.optInt("pct",-1)){try{o.put("pct",pct);
    if(pct>=LIMITE&&!"troca_confirmada".equals(o.optString("estado")))o.put("estado","aviso80");
    mudou=true;}catch(Exception ignored){}}}
  if(mudou){salvar(c,a);mostrarDestacado(c);}}
 private static JSONObject achar(JSONArray a,String nome,boolean criar){
  String alvo=ComandosKai.normalizar(nome);
  for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);
   if(o!=null&&ComandosKai.normalizar(o.optString("nome")).equals(alvo))return o;}
  if(!criar)return null;
  try{JSONObject o=new JSONObject().put("nome",nome.trim()).put("pct",-1).put("estado","normal");
   a.put(o);return o;}catch(Exception e){return null;}}
 private static String nomeNaFrase(String f,String original){
  if(f.contains("sistema k"))return "Sistema K";
  if(f.contains("k-tp")||f.contains("ktp")||f.contains("k tp"))return "K-TP";
  if(f.contains("korvil"))return "KORVIL";
  if(f.contains("kai")||f.contains("k-a.i")||f.contains("k a i"))return "Kai";
  Matcher m=Pattern.compile("(?i)conta\\s+([A-Za-z0-9][A-Za-z0-9 ._-]{1,30})").matcher(original==null?"":original);
  if(m.find()){String n=m.group(1).trim().replaceAll("(?i)\\s+(esta|ta|com|em|a|de)$","").trim();
   if(n.length()>=2&&!ComandosKai.normalizar(n).matches(".*(credito|por cento|trocar).*"))return n;}
  return null;}
 private static Integer pctNaFrase(String f){
  Matcher m=Pattern.compile("(\\d{1,3})\\s*(%|por cento)").matcher(f);
  if(m.find())return Math.min(100,Integer.parseInt(m.group(1)));
  String[][] palavras={{"cem","100"},{"noventa e nove","99"},{"noventa e cinco","95"},
   {"noventa","90"},{"oitenta e cinco","85"},{"oitenta","80"},{"setenta e cinco","75"},{"setenta","70"}};
  for(String[] par:palavras)if(f.contains(par[0]+" por cento"))return Integer.parseInt(par[1]);
  m=Pattern.compile("creditos?\\s+(?:em\\s+|a\\s+)?(\\d{1,3})\\b").matcher(f);
  if(m.find())return Math.min(100,Integer.parseInt(m.group(1)));
  return null;}
 private static List<JSONObject> emAviso(JSONArray a){List<JSONObject> r=new ArrayList<>();
  for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);
   if(o!=null&&o.optInt("pct",-1)>=LIMITE&&!"troca_confirmada".equals(o.optString("estado")))r.add(o);}
  return r;}
 static String avisoDestacado(Context c){List<JSONObject> r=emAviso(contas(c));
  if(r.isEmpty())return null;StringBuilder s=new StringBuilder();
  for(JSONObject o:r)s.append("⚠️⚠️ CRÉDITOS ").append(o.optInt("pct")).append("% — conta ")
   .append(o.optString("nome")).append(" chegando no fim! ");
  s.append("Troca de conta só quando você confirmar: fala 'Kai, confirma trocar conta'. "
   +"Eu NÃO troco sozinho. Aviso fica destacado até você confirmar ou os créditos renovarem.");
  return s.toString();}
 static void mostrarDestacado(Context c){
  try{String aviso=avisoDestacado(c);
   NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
   if(nm==null)return;
   if(aviso==null){nm.cancel(72);return;}
   if(android.os.Build.VERSION.SDK_INT>=26){
    NotificationChannel canal=new NotificationChannel("kai_creditos",
     "Aviso de créditos 80%",NotificationManager.IMPORTANCE_HIGH);
    canal.setDescription("Aviso destacado quando uma conta chega em 80% dos créditos.");
    nm.createNotificationChannel(canal);}
   Intent abrir=new Intent(c,MainActivity.class);abrir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   PendingIntent pi=PendingIntent.getActivity(c,72,abrir,
    PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
   Notification n=new Notification.Builder(c,"kai_creditos")
    .setContentTitle("⚠️⚠️ CRÉDITOS 80%+ — trocar de conta?")
    .setContentText(aviso)
    .setStyle(new Notification.BigTextStyle().bigText(aviso))
    .setSmallIcon(android.R.drawable.stat_sys_warning)
    .setContentIntent(pi).setOngoing(true).setAutoCancel(false)
    .setCategory(Notification.CATEGORY_ALARM).setColor(0xFFFFC400).build();
   nm.notify(72,n);
  }catch(Exception ignored){}}
 /** Confere versoes/ponte/creditos.txt (K-A.I de cada conta escreve
  * "conta|pct" ou "AVISO80 conta pct"). No maximo a cada 5 min. */
 static void verificarArquivo(final Context c){
  long agora=System.currentTimeMillis();
  if(agora-p(c).getLong("ultima_conferencia",0)<5*60*1000)return;
  p(c).edit().putLong("ultima_conferencia",agora).apply();
  new Thread(new Runnable(){public void run(){try{
   java.net.HttpURLConnection h=(java.net.HttpURLConnection)new java.net.URL(
    "https://raw.githubusercontent.com/"+PonteKai.PONTE_REPO+"/main/versoes/ponte/creditos.txt").openConnection();
   h.setConnectTimeout(10000);h.setReadTimeout(15000);
   h.setRequestProperty("User-Agent","KORVIL-Kai");
   if(h.getResponseCode()>=400)return;
   java.io.InputStream in=h.getInputStream();byte[] b=new byte[8192];int n;
   java.io.ByteArrayOutputStream o=new java.io.ByteArrayOutputStream();
   while((n=in.read(b))>0)o.write(b,0,n);
   StringBuilder linhas=new StringBuilder();
   for(String l:o.toString("UTF-8").split("\n")){l=l.trim();
    if(l.isEmpty()||l.startsWith("#"))continue;
    Matcher m=Pattern.compile("^(.+?)\\|(\\d{1,3})").matcher(l);
    if(m.find()){linhas.append(m.group(1).trim()).append("|").append(m.group(2)).append("\n");continue;}
    m=Pattern.compile("(?i)aviso\\s*80.*?conta\\s+(.+?)\\s+(\\d{1,3})\\s*%?\\s*$").matcher(l);
    if(m.find())linhas.append(m.group(1).trim()).append("|").append(m.group(2)).append("\n");}
   if(linhas.length()>0)mesclar(c,linhas.toString());
  }catch(Exception ignored){}}}).start();}
 /** Permissao das contas: ele libera UMA vez no Kai e fica salva
  * pra sempre; todas as contas ficam interligadas entre si so pelo
  * Kai, automatico, sem configurar individual. A troca de conta
  * continua so com confirmacao dele a cada aviso de 80%. */
 static boolean permissaoSalva(Context c){return p(c).getBoolean("permissao_contas_v72",false);}
 static void salvarPermissao(Context c){p(c).edit().putBoolean("permissao_contas_v72",true).apply();}
 static void salvarConta(Context c,String nome,String email){
  salvarPermissao(c); // primeira vez no Kai = salvo pra sempre
  JSONArray a=contas(c);JSONObject o=achar(a,nome,true);
  if(o!=null&&email!=null&&email.contains("@"))try{o.put("email",email.trim());}catch(Exception ignored){}
  salvar(c,a);}
 static void salvarContaGoogle(Context c,String email){
  String nome=email.split("@")[0];salvarConta(c,nome,email);
  PonteKai.registrarDireto(c,"Conta Google adicionada e interligada pelo dono (escolheu o e-mail no aparelho): "+email+". Aos 80% dos creditos avisar destacado; troca so com confirmacao dele.");}
 static String textoContas(Context c){JSONArray a=contas(c);
  StringBuilder s=new StringBuilder("Contas interligadas salvas, Criador:\n");
  for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o==null)continue;
   int pct=o.optInt("pct",-1);
   s.append(pct>=LIMITE?"⚠️ ":"• ").append(o.optString("nome"));
   if(!o.optString("email","").isEmpty())s.append(" (").append(o.optString("email")).append(")");
   s.append(": ").append(pct<0?"sem registro de créditos":pct+"% dos créditos").append("\n");}
  s.append("Todas interligadas entre si so pelo Kai, automatico, sem configurar individual. Permissao: "
   +(permissaoSalva(c)?"salva pra sempre no Kai (nao pede de novo).":"libera uma vez falando 'Kai, permissao total contas' e fica salva pra sempre.")
   +" Pra adicionar outra: 'Kai, adicionar conta Google' e escolhe o e-mail. Senha nunca.");
  return s.toString();}
 static String responder(Context c,String f,String original){
  boolean tema=f.contains("credito")||f.contains("trocar conta")||f.contains("troca de conta")
   ||f.contains("troca conta")||f.contains("conta do site")||f.contains("contas do site")
   ||f.contains("contas interligadas")||f.contains("contas salvas")||f.contains("mostra as contas")
   ||f.contains("mostrar contas")||f.contains("conta google")||f.contains("login google")
   ||f.contains("escolher email")||f.contains("escolhe o email")||f.contains("adiciona conta")
   ||f.contains("adicionar conta");
  if(!tema)return null;
  verificarArquivo(c);
  JSONArray a=contas(c);
  if(f.contains("permissao")&&(f.contains("conta")||f.contains("total"))){
   salvarPermissao(c);
   PonteKai.registrarDireto(c,"Permissao total das contas liberada pelo dono no Kai e salva pra sempre: todas as contas interligadas entre si so pelo Kai, automatico, sem configurar individual. Troca de conta continua so com confirmacao dele a cada aviso de 80%.");
   return "✅ Permissão salva pra sempre no Kai, Criador. Todas as contas ficam interligadas entre si só por mim, automático, sem configurar uma por uma e sem pedir permissão de novo. Só a troca de conta continua precisando do teu 'confirma trocar conta' a cada aviso de 80%.";}
  // nunca trocar sozinho: cancelar/nao trocar mantem aviso destacado
  if(f.contains("nao troca")||f.contains("nao trocar")||f.contains("cancela a troca")
   ||f.contains("cancelar troca")){
   mostrarDestacado(c);
   return "Certo, Criador: NÃO troco de conta sozinho, nunca. O aviso de 80% continua destacado aqui pra você lembrar. Quando quiser, fala 'Kai, confirma trocar conta'.";}
  // confirmacao dele: so agora prepara a passagem
  if(f.contains("confirma")&&(f.contains("troca")||f.contains("conta"))){
   String nome=nomeNaFrase(f,original);
   JSONObject alvo=nome==null?null:achar(a,nome,false);
   if(alvo==null){List<JSONObject> r=emAviso(a);if(!r.isEmpty())alvo=r.get(0);}
   if(alvo==null)return "Nenhuma conta em 80% agora, Criador. Quando chegar, eu aviso destacado e só troco com tua confirmação.";
   try{alvo.put("estado","troca_confirmada");}catch(Exception ignored){}
   salvar(c,a);mostrarDestacado(c);
   PonteKai.registrarDireto(c,"TROCA DE CONTA CONFIRMADA pelo dono: sair da conta "
    +alvo.optString("nome")+" ("+alvo.optInt("pct")+"% creditos) e continuar em outra conta dele "
    +"(Sistema K, KORVIL, K-TP, Kai ou nova). Passar comandos pendentes da ponte pra conta nova executar.");
   String abriu=ComandosKai.abrirApp(c,"abre o muse");
   return "✅ Troca CONFIRMADA por você, Criador: conta "+alvo.optString("nome")+" em "
    +alvo.optInt("pct")+"%. Já registrei a passagem na ponte pra próxima conta ler e executar o que ficou pendente. "
    +(abriu!=null?"Abri o "+abriu+" pra você entrar na outra conta. ":"Abre o app do site pra entrar na outra conta. ")
    +"Login e senha são teus, eu nunca capturo. Sem tua confirmação eu nunca troco sozinho.";}
  // creditos renovaram / zerou
  if(f.contains("renov")||f.contains("zerou")||f.contains("reset")){
   String nome=nomeNaFrase(f,original);
   JSONObject alvo=nome==null?null:achar(a,nome,false);
   if(alvo!=null){try{alvo.put("pct",0);alvo.put("estado","normal");}catch(Exception ignored){}
    salvar(c,a);mostrarDestacado(c);
    return "Créditos da conta "+alvo.optString("nome")+" renovados, Criador. Aviso destacado desligado dessa conta.";}
   return "Qual conta renovou, Criador? Fala: Kai, créditos renovaram conta Kai.";}
  // login Google: escolher e-mail no aparelho e salvar interligada
  if(f.contains("google")||f.contains("escolher email")||f.contains("escolhe o email")){
   try{Intent i=new Intent(c,ContasActivity.class);i.putExtra("google",true);
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);c.startActivity(i);}catch(Exception ignored){}
   return "Abrindo o login Google pra você escolher o e-mail, Criador. Escolheu, eu salvo a conta interligada aqui. Senha eu nunca peço nem guardo.";}
  if(f.contains("contas interligadas")||f.contains("contas salvas")
   ||f.contains("mostra as contas")||f.contains("mostrar contas")){
   try{Intent i=new Intent(c,ContasActivity.class);
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);c.startActivity(i);}catch(Exception ignored){}
   return textoContas(c);}
  // adicionar conta nova dele
  if(f.contains("adiciona conta")||f.contains("adicionar conta")||f.contains("nova conta")||f.contains("cria conta")){
   String nome=nomeNaFrase(f,original);
   if(nome==null)return "Fala o nome da conta nova, Criador: Kai, adiciona conta NomeDaConta.";
   achar(a,nome,true);salvar(c,a);
   salvarPermissao(c);
   PonteKai.registrarDireto(c,"Conta adicionada e interligada automaticamente com todas pelo Kai (sem configurar individual): "+nome);
   return "Conta "+nome+" adicionada e já interligada com todas só pelo Kai, automático, sem configurar individual, Criador. Permissão salva pra sempre. Aos 80% aviso destacado e só troco com tua confirmação.";}
  // registrar percentual falado por ele / pelo K-A.I da conta
  Integer pct=pctNaFrase(f);
  if(pct!=null){
   String nome=nomeNaFrase(f,original);
   if(nome==null)nome="Kai";
   JSONObject alvo=achar(a,nome,true);
   try{alvo.put("pct",pct);
    alvo.put("estado",pct>=LIMITE?"aviso80":"normal");}catch(Exception ignored){}
   salvar(c,a);mostrarDestacado(c);
   if(pct>=LIMITE)return avisoDestacado(c);
   return "Anotado, Criador: conta "+nome+" em "+pct+"% dos créditos. Aos 80% eu aviso bem destacado e só troco de conta com tua confirmação.";}
  // status de todas
  StringBuilder s=new StringBuilder("Créditos das tuas contas, Criador:\n");
  for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o==null)continue;
   int pct2=o.optInt("pct",-1);
   s.append(pct2>=LIMITE?"⚠️ ":"• ").append(o.optString("nome")).append(": ")
    .append(pct2<0?"sem registro ainda":pct2+"%")
    .append("troca_confirmada".equals(o.optString("estado"))?" (troca confirmada por você)":"").append("\n");}
  String aviso=avisoDestacado(c);
  s.append(aviso!=null?aviso
   :"Nenhuma aguardando confirmação agora. Eu confiro o arquivo da ponte sozinho; aos 80% aviso destacado e NUNCA troco sozinho, só com teu 'confirma trocar conta'.");
  return s.toString().trim();}
}
