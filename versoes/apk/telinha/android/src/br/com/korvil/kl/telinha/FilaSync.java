package br.com.korvil.kl.telinha;
import android.content.*;
import org.json.*;
import java.io.File;
import java.util.*;
/** V84 fila offline do espelho/sincronizacao (celular).
 * Online (qualquer internet/Wi-Fi, mesmo Wi-Fi do PC): o sync da Mesh
 * manda na hora. Offline: tudo que for feito (comando, edicao/config
 * do app e do index unico, operacao de arquivo, agenda/ponte/creditos)
 * fica ENFILEIRADO aqui, persistente (SharedPreferences: sobrevive a
 * fechar/reabrir e a atualizar por cima), e ao reconectar aplica tudo
 * automaticamente dos dois lados, sem perder e sem duplicar: cada item
 * tem ID unico, item ja aplicado nunca aplica de novo (idempotente),
 * so sai da fila depois que o outro lado confirma. Conflito de config:
 * mantem os dois lados no registro, vale o mais novo, nada e apagado.
 * Senha/chave/token/codigo de desbloqueio NUNCA entra na fila. */
final class FilaSync{
 private FilaSync(){}
 private static SharedPreferences p(Context c){
  return c.getSharedPreferences("fila_sync_v84",Context.MODE_PRIVATE);}
 static boolean sensivel(String chave,String valor){
  String k=(chave==null?"":chave).toLowerCase(Locale.ROOT);
  if(k.contains("senha")||k.contains("chave")||k.contains("token")
   ||k.contains("cofre")||k.contains("codigo")||k.contains("api")
   ||k.contains("password")||k.contains("secret")||k.contains("pin"))
   return true;
  String v=valor==null?"":valor;
  return v.matches("(?s).*(ghp_|github_pat_|gsk_|sk-ant-|sk-|AIza|xai-)[A-Za-z0-9_\\-]{8,}.*");}
 /** Enfileira (offline ou online: online o sync manda em seguida).
  * Retorna o ID, ou "" se recusado (segredo/vazio). */
 static synchronized String enfileirar(Context c,String tipo,String chave,String valor){
  try{
   if(tipo==null||tipo.isEmpty()||valor==null)return "";
   if(sensivel(chave,valor))return "";
   JSONArray f=pendentes(c);
   // mesmo tipo+chave+valor ainda pendente = nao duplica
   for(int i=0;i<f.length();i++){JSONObject o=f.optJSONObject(i);
    if(o!=null&&tipo.equals(o.optString("tipo"))
     &&String.valueOf(chave).equals(o.optString("chave"))
     &&valor.equals(o.optString("valor")))return o.optString("id");}
   String id="cel-"+System.currentTimeMillis()+"-"+UUID.randomUUID().toString().substring(0,8);
   f.put(new JSONObject().put("id",id).put("tipo",tipo)
    .put("chave",chave==null?"":chave).put("valor",valor)
    .put("quando",System.currentTimeMillis()).put("origem","celular"));
   salvar(c,f);registrar(c,"enfileirou "+tipo+" "+chave);
   return id;
  }catch(Exception e){return "";}}
 static synchronized JSONArray pendentes(Context c){
  try{return new JSONArray(p(c).getString("pendentes","[]"));}
  catch(Exception e){return new JSONArray();}}
 private static void salvar(Context c,JSONArray f){
  p(c).edit().putString("pendentes",f.toString()).commit();}
 private static Set<String> aplicados(Context c){
  return new HashSet<>(p(c).getStringSet("aplicados",new HashSet<String>()));}
 static synchronized void registrar(Context c,String texto){
  try{JSONArray log=new JSONArray(p(c).getString("registro","[]"));
   log.put(new JSONObject().put("quando",System.currentTimeMillis())
    .put("texto",texto));
   while(log.length()>200)log.remove(0);
   p(c).edit().putString("registro",log.toString()).apply();
  }catch(Exception ignored){}}
 static String resumo(Context c){
  return "Fila offline V84: "+pendentes(c).length()
   +" aguardando sincronizar (aplica sozinha ao conectar).";}
 /** Outro lado confirmou: tira da fila (so agora, nunca antes). */
 static synchronized void confirmar(Context c,JSONArray ids){
  if(ids==null||ids.length()==0)return;
  Set<String> ok=new HashSet<>();
  for(int i=0;i<ids.length();i++)ok.add(ids.optString(i));
  JSONArray f=pendentes(c),nova=new JSONArray();int tirou=0;
  for(int i=0;i<f.length();i++){JSONObject o=f.optJSONObject(i);
   if(o!=null&&ok.contains(o.optString("id")))tirou++;
   else if(o!=null)nova.put(o);}
  if(tirou>0){salvar(c,nova);registrar(c,"sincronizou "+tirou+" item(ns) da fila");}}
 /** Aplica itens vindos do PC. Idempotente: ID ja aplicado e pulado.
  * Retorna os IDs confirmados (aplicados agora ou ja aplicados antes). */
 static synchronized JSONArray aplicarRecebidos(Context c,JSONArray itens){
  JSONArray confirmados=new JSONArray();
  if(itens==null)return confirmados;
  Set<String> feitos=aplicados(c);
  for(int i=0;i<itens.length();i++){JSONObject o=itens.optJSONObject(i);
   if(o==null)continue;String id=o.optString("id");
   if(id.isEmpty())continue;
   if(feitos.contains(id)){confirmados.put(id);continue;} // nao duplica
   if(sensivel(o.optString("chave"),o.optString("valor"))){
    feitos.add(id);confirmados.put(id);
    registrar(c,"recusou item com segredo (nunca sincroniza)");continue;}
   boolean ok=aplicarUm(c,o);
   if(ok){feitos.add(id);confirmados.put(id);
    registrar(c,"aplicou "+o.optString("tipo")+" "+o.optString("chave")
     +" ("+id+")");}
   // se falhou, NAO confirma: continua na fila do outro lado e tenta
   // de novo na proxima conexao, sem perder o trabalho dele.
  }
  // guarda so os ultimos 1000 IDs aplicados (memoria leve)
  if(feitos.size()>1000){List<String> l=new ArrayList<>(feitos);
   feitos=new HashSet<>(l.subList(l.size()-1000,l.size()));}
  p(c).edit().putStringSet("aplicados",feitos).commit();
  return confirmados;}
 private static boolean aplicarUm(Context c,JSONObject o){
  try{String tipo=o.optString("tipo"),chave=o.optString("chave"),
    valor=o.optString("valor");long quando=o.optLong("quando",0);
   if(tipo.equals("agenda")){ // uniao dos dois lados, nada some
    SharedPreferences a=c.getSharedPreferences("agenda_rotinas_v67",Context.MODE_PRIVATE);
    LinkedHashSet<String> s=new LinkedHashSet<>();
    String atual=a.getString("itens","");
    if(atual!=null&&!atual.isEmpty())s.addAll(Arrays.asList(atual.split("\n")));
    s.addAll(Arrays.asList(valor.split("\n")));
    a.edit().putString("itens",String.join("\n",s)).apply();return true;}
   if(tipo.equals("ponte")){PonteKai.mesclar(c,valor);return true;}
   if(tipo.equals("creditos")){CreditosContas.mesclar(c,valor);return true;}
   if(tipo.equals("config")||tipo.equals("index")){
    // conflito: mantem os dois no registro, vale o mais novo
    SharedPreferences s=c.getSharedPreferences("sync_config_v84",Context.MODE_PRIVATE);
    long meuQuando=s.getLong("quando:"+chave,0);
    String meuValor=s.getString("valor:"+chave,null);
    if(meuValor!=null&&!meuValor.equals(valor)&&meuQuando>quando){
     registrar(c,"conflito "+chave+": mantido o mais novo deste celular; "
      +"o do PC ficou guardado no registro: "+valor);
     return true;}
    s.edit().putString("valor:"+chave,valor).putLong("quando:"+chave,quando).apply();
    if(valor.equals("true")||valor.equals("false"))
     c.getSharedPreferences("korvil",Context.MODE_PRIVATE).edit()
      .putBoolean(chave,valor.equals("true")).apply();
    return true;}
   if(tipo.equals("arquivo_op")){
    JSONObject op=new JSONObject(valor);String acao=op.optString("op");
    File f=new File(op.optString("caminho"));
    if(acao.equals("criar_pasta")){
     File nova=new File(f,op.optString("nome"));
     return nova.isDirectory()||nova.mkdirs();}
    if(acao.equals("renomear")){
     File destino=new File(f.getParent(),op.optString("nome"));
     if(destino.exists()&&!f.exists())return true; // ja aplicado
     return f.exists()&&f.renameTo(destino);}
    // apagar NUNCA pela fila offline: so ao vivo, confirmado na hora
    registrar(c,"arquivo_op recusada na fila: "+acao);return true;}
   if(tipo.equals("pedido_espelho")){
    // V87 pedido pela ponte/fila: valor = so o hash (64 hex), nunca
    // senha. Conexao salva reconecta sozinha; nova vira notificacao
    // com Aceitar + tela ATIVAR. Nada e aceito sozinho sem ter sido
    // salvo antes por ele.
    return MeshKai.pedidoRecebido(c,valor.trim(),chave);}
   if(tipo.equals("comando")){
    StringBuilder fala=new StringBuilder();
    ComandosKai.executar(c,ComandosKai.normalizar(valor),valor,
     t->{if(fala.length()>0)fala.append(" ");fala.append(t);});
    return true;}
   registrar(c,"tipo desconhecido na fila: "+tipo);return true;
  }catch(Exception e){return false;}}
}
