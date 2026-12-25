package br.com.korvil.kl.telinha;
import android.content.*;import android.os.Build;
import org.json.*;
import java.io.*;import java.net.*;import java.text.Normalizer;import java.util.*;
/** V68 Rede Mesh + Sistema Espelho + controle remoto de cada um.
 * Mesmo Wi-Fi: descobre celular/PC sozinho (UDP), pareia uma vez com
 * codigo de 6 digitos mostrado no outro aparelho, depois sincroniza
 * agenda/rotinas/tarefas e estado (sem chaves/cofre) e aceita comando
 * remoto do aparelho pareado. Mexer num lado atualiza o outro; cada
 * plataforma executa do seu jeito, sem mudar a forma dela. */
final class MeshKai{
 private MeshKai(){} private static boolean ligado; private static Context app;
 private static final int UDP=47681,TCP=47682;
 private static SharedPreferences p(){return app.getSharedPreferences("mesh_v68",Context.MODE_PRIVATE);}
 static boolean modoComputadorAtivo(Context c){return Automacoes.ajuste(c,"modo_computador_v75",false);} // V75 travado/desativado por padrao
 static synchronized void ligar(Context c){app=c.getApplicationContext();if(ligado)return;ligado=true; // V78: ouvir pedido de espelho sempre, sem abrir chat/sozinho
  if(p().getString("codigo","").isEmpty())p().edit().putString("codigo",String.format(Locale.US,"%06d",new Random().nextInt(1000000))).apply();
  new Thread(MeshKai::servidor).start();new Thread(MeshKai::descoberta).start();new Thread(MeshKai::autoSync).start();}
 private static String norm(String s){return Normalizer.normalize(s.toLowerCase(Locale.ROOT),Normalizer.Form.NFD).replaceAll("\\p{M}","");}
 private static JSONObject estado(){JSONObject o=new JSONObject();try{o.put("nome","KORVIL celular");o.put("plataforma","celular");o.put("versao",87).put("instalado",true);o.put("modelo",Build.MODEL);
  o.put("agenda",app.getSharedPreferences("agenda_rotinas_v67",Context.MODE_PRIVATE).getString("itens",""));o.put("ponte",PonteKai.linhas(app));o.put("creditos",CreditosContas.linhas(app));if(TelaService.ultimoFrame!=null)o.put("tela_jpeg_b64",TelaService.ultimoFrame);o.put("tela_ao_vivo",TelaService.aoVivo);o.put("acessibilidade_ligada",KaiAcessibilidadeService.instancia!=null);o.put("mexer_ok",KaiAcessibilidadeService.instancia!=null);o.put("espelho_ativo",TelaService.espelhoPc);o.put("adb_wifi_ligado",adbWifiLigado(app));o.put("adb_ip",p().getString("adb_ip",""));o.put("adb_porta",p().getString("adb_porta",""));o.put("fila_sync",FilaSync.pendentes(app));o.put("fila_pendentes",FilaSync.pendentes(app).length());}catch(Exception ignored){}return o;}
 private static void mesclarAgenda(String outra){if(outra==null||outra.isEmpty())return;
  SharedPreferences a=app.getSharedPreferences("agenda_rotinas_v67",Context.MODE_PRIVATE);
  LinkedHashSet<String> s=new LinkedHashSet<>();String atual=a.getString("itens","");
  if(atual!=null&&!atual.isEmpty())s.addAll(Arrays.asList(atual.split("\n")));
  s.addAll(Arrays.asList(outra.split("\n")));a.edit().putString("itens",String.join("\n",s)).apply();}
 private static void servidor(){try(ServerSocket ss=new ServerSocket(TCP)){while(true){Socket s=ss.accept();
   new Thread(()->atender(s)).start();}}catch(Exception ignored){}}
 private static void atender(Socket s){try{BufferedReader r=new BufferedReader(new InputStreamReader(s.getInputStream(),"UTF-8"));
  String linha=r.readLine();JSONObject req=new JSONObject(linha==null?"{}":linha);JSONObject resp=new JSONObject();
  String tipo=req.optString("tipo");
  if(tipo.equals("pedido_espelho")){resp=pedidoEspelho(req,s);}
  else if(tipo.equals("pedido_status")){resp=statusPedido(req);}
  else if(tipo.equals("parear")){if(req.optString("codigo").equals(p().getString("codigo",""))){
    String token=UUID.randomUUID().toString();p().edit().putString("token_aceito",token).apply();
    resp.put("ok",true).put("token",token).put("estado",estado());}
   else resp.put("ok",false).put("erro","codigo diferente");}
  else if(!req.optString("token").equals(p().getString("token_aceito",""))||p().getString("token_aceito","").isEmpty())
   resp.put("ok",false).put("erro","nao pareado");
  else if(tipo.equals("sync")){mesclarAgenda(req.optString("agenda"));PonteKai.mesclar(app,req.optString("ponte"));CreditosContas.mesclar(app,req.optString("creditos"));JSONArray conf=FilaSync.aplicarRecebidos(app,req.optJSONArray("fila_sync"));FilaSync.confirmar(app,req.optJSONArray("fila_confirmados"));resp.put("ok",true).put("fila_confirmados",conf).put("fila_sync",FilaSync.pendentes(app)).put("estado",estado());}
  else if(tipo.equals("comando")){String cmd=req.optString("comando");StringBuilder fala=new StringBuilder();
   boolean feito=ComandosKai.executar(app,norm(cmd),cmd,t->{if(fala.length()>0)fala.append(" ");fala.append(t);});
   resp.put("ok",feito).put("resposta",fala.length()>0?fala.toString():"Comando recebido no celular.");}
  else if(tipo.equals("espelho")||tipo.equals("status"))resp.put("ok",true).put("estado",estado());
  else if(tipo.equals("espelho_real_info")){descobrirAdb(app);resp.put("ok",true).put("estado",estado());}
  else if(tipo.equals("atualizar")){Atualizador.verificarAutomatico(app);resp.put("ok",true).put("resposta","Celular conferindo atualizacao sozinho.");}
  else if(tipo.equals("tela")){resp.put("ok",TelaService.ultimoFrame!=null);if(TelaService.ultimoFrame!=null)resp.put("tela_jpeg_b64",TelaService.ultimoFrame);else resp.put("erro","ative a tela ao vivo no celular (olho do Kai) uma vez");}
  else if(tipo.equals("tela_png")){resp.put("ok",TelaService.ultimoFramePng!=null);if(TelaService.ultimoFramePng!=null)resp.put("tela_png_b64",TelaService.ultimoFramePng);else resp.put("erro","libera a captura de tela no celular (pedido de espelhamento)");}
  else if(tipo.equals("parar_espelho")){pararEspelho();resp.put("ok",true);}
  else if(tipo.equals("toque"))resp=toqueResp(req);
  else if(tipo.equals("tecla"))resp=teclaResp(req);
  else if(tipo.equals("texto"))resp=textoResp(req);
  else if(tipo.equals("pastas"))resp.put("ok",true).put("caminho",pastaBase(req.optString("caminho"))).put("itens",listarPastas(req.optString("caminho")));
  else if(tipo.equals("abrir"))resp.put("ok",abrirRemoto(req.optString("caminho")));
  else if(tipo.equals("arquivo_op"))resp.put("ok",arquivoOp(req));
  else resp.put("ok",false).put("erro","tipo desconhecido");
  OutputStream o=s.getOutputStream();o.write((resp.toString()+"\n").getBytes("UTF-8"));o.flush();s.close();
 }catch(Exception ignored){try{s.close();}catch(Exception ignored2){}}}
 private static void descoberta(){try{DatagramSocket ds=new DatagramSocket(UDP);ds.setBroadcast(true);
  new Thread(()->{while(true){try{byte[] b=("KORVIL-MESH|celular|87|"+p().getString("codigo","").hashCode()).getBytes("UTF-8");
   ds.send(new DatagramPacket(b,b.length,InetAddress.getByName("255.255.255.255"),UDP));Thread.sleep(30000);}catch(Exception ignored){}}}).start();
  byte[] buf=new byte[512];while(true){DatagramPacket pk=new DatagramPacket(buf,buf.length);ds.receive(pk);
   String m=new String(pk.getData(),0,pk.getLength(),"UTF-8");
   if(m.startsWith("KORVIL-MESH|computador"))p().edit().putString("peer_ip",pk.getAddress().getHostAddress())
     .putString("peer_visto",String.valueOf(System.currentTimeMillis())).apply();}
 }catch(Exception ignored){}}
 private static JSONObject enviar(JSONObject req){String ip=p().getString("peer_ip","");if(ip.isEmpty())return null;
  try(Socket s=new Socket()){s.connect(new InetSocketAddress(ip,TCP),3000);s.setSoTimeout(8000);
   if(!req.has("token"))req.put("token",p().getString("token_peer",""));
   OutputStream o=s.getOutputStream();o.write((req.toString()+"\n").getBytes("UTF-8"));o.flush();
   String linha=new BufferedReader(new InputStreamReader(s.getInputStream(),"UTF-8")).readLine();
   return linha==null?null:new JSONObject(linha);}catch(Exception e){return null;}}


 // V84 fila offline: online manda/aplica na hora (10s); offline a fila
 // fica salva nos dois lados e aplica sozinha ao reconectar, sem duplicar.
 private static JSONArray confirmarPendente;
 static void tentarSyncAgora(){new Thread(()->{try{sincronizarUmaVez();}catch(Exception ignored){}}).start();}
 private static void sincronizarUmaVez()throws Exception{
  if(p().getString("token_peer","").isEmpty()
   &&p().getString("token_aceito","").isEmpty())return;
  JSONObject req=new JSONObject().put("tipo","sync")
   .put("agenda",estado().optString("agenda")).put("ponte",estado().optString("ponte"))
   .put("creditos",estado().optString("creditos"))
   .put("fila_sync",FilaSync.pendentes(app));
  if(confirmarPendente!=null)req.put("fila_confirmados",confirmarPendente);
  JSONObject r=enviar(req);
  if(r==null||!r.optBoolean("ok"))return; // offline: fila continua salva
  confirmarPendente=null;
  FilaSync.confirmar(app,r.optJSONArray("fila_confirmados"));
  JSONArray conf=FilaSync.aplicarRecebidos(app,r.optJSONArray("fila_sync"));
  if(conf.length()>0)confirmarPendente=conf; // confirma na proxima volta
  JSONObject e=r.optJSONObject("estado");
  if(e!=null){mesclarAgenda(e.optString("agenda"));PonteKai.mesclar(app,e.optString("ponte"));CreditosContas.mesclar(app,e.optString("creditos"));}}
 private static void autoSync(){while(true){try{Thread.sleep(30000);
  if(!modoComputadorAtivo(app))continue;
  sincronizarUmaVez();
 }catch(Exception ignored){}}}
 static JSONObject enviarPublico(JSONObject req){ligar(app);return enviar(req);}
 // V77 espelho nativo real: toque/tecla/pastas mexem no celular de verdade
 // V80: mexer pelo PC de verdade. Causas do nao-funcionar na V79 corrigidas:
 // 1) acessibilidade desligada = gesto nao executa e o erro era engolido em
 //    silencio (PC nao mostrava nada) -> agora erro volta pro PC e o celular
 //    guia liberar; 2) coordenadas usavam DisplayMetrics (sem barra de
 //    navegacao) mas a captura usa tamanho REAL -> clique deslocado embaixo;
 //    agora os dois usam tamanho real; 3) clique de 60ms curto demais em
 //    alguns aparelhos -> 120ms; 4) dispatchGesture fora da thread principal
 //    sem conferir resultado -> agora na principal, com callback conferido.
 static String erroMexer(){
  if(KaiAcessibilidadeService.instancia==null)
   return "acessibilidade desligada no celular: libera KORVIL/Kai em Configuracoes > Acessibilidade (so primeira vez) pra mexer pelo PC";
  try{android.os.PowerManager pm=(android.os.PowerManager)app.getSystemService(Context.POWER_SERVICE);
   if(pm!=null&&!pm.isInteractive())return "tela do celular desligada/bloqueada: aperta o botao liga/desliga e desbloqueia uma vez; depois o espelho mantem ela escura sem apagar";
  }catch(Exception ignored){}
  return null;}
 private static JSONObject toqueResp(JSONObject req)throws Exception{
  JSONObject resp=new JSONObject();String erro=erroMexer();
  if(erro!=null)return resp.put("ok",false).put("erro",erro);
  boolean ok=toqueRemoto(req);
  return resp.put("ok",ok).put("erro",ok?"":"gesto nao executou no celular; confere acessibilidade ligada");}
 private static JSONObject teclaResp(JSONObject req)throws Exception{
  JSONObject resp=new JSONObject();String erro=erroMexer();
  if(erro!=null)return resp.put("ok",false).put("erro",erro);
  boolean ok=teclaRemota(req);
  return resp.put("ok",ok).put("erro",ok?"":"tecla nao executou no celular");}
 private static JSONObject textoResp(JSONObject req)throws Exception{
  JSONObject resp=new JSONObject();String erro=erroMexer();
  if(erro!=null)return resp.put("ok",false).put("erro",erro);
  KaiAcessibilidadeService a=KaiAcessibilidadeService.instancia;
  boolean ok=a!=null&&a.digitarTexto(req.optString("texto",""),req.optBoolean("apagar",false));
  return resp.put("ok",ok).put("erro",ok?"":"toca num campo de texto no espelho primeiro, depois digita");}
 private static boolean toqueRemoto(JSONObject req){try{
  final KaiAcessibilidadeService a=KaiAcessibilidadeService.instancia;if(a==null)return false;
  android.graphics.Point real=new android.graphics.Point();
  ((android.view.WindowManager)app.getSystemService(Context.WINDOW_SERVICE))
   .getDefaultDisplay().getRealSize(real); // mesmo tamanho da captura, sem deslocar
  float x=(float)req.optDouble("x",.5)*real.x,y=(float)req.optDouble("y",.5)*real.y;
  String acao=req.optString("acao","clique");android.graphics.Path p=new android.graphics.Path();p.moveTo(x,y);
  long dur=120;
  if(acao.equals("arrastar")||acao.equals("rolar")){
   float x2=(float)req.optDouble("x2",.5)*real.x,y2=(float)req.optDouble("y2",.5)*real.y;
   for(int i=1;i<=8;i++)p.lineTo(x+(x2-x)*i/8f,y+(y2-y)*i/8f);
   dur=acao.equals("rolar")?300:450;}
  else if(acao.equals("direito")||acao.equals("longo"))dur=700;
  final android.accessibilityservice.GestureDescription g=
   new android.accessibilityservice.GestureDescription.Builder()
   .addStroke(new android.accessibilityservice.GestureDescription.StrokeDescription(p,0,dur)).build();
  final java.util.concurrent.CountDownLatch trava=new java.util.concurrent.CountDownLatch(1);
  final boolean[] feito={false};
  new android.os.Handler(android.os.Looper.getMainLooper()).post(()->{
   boolean enviou=a.dispatchGesture(g,new android.accessibilityservice.AccessibilityService.GestureResultCallback(){
    public void onCompleted(android.accessibilityservice.GestureDescription gd){feito[0]=true;trava.countDown();}
    public void onCancelled(android.accessibilityservice.GestureDescription gd){trava.countDown();}
   },null);
   if(!enviou)trava.countDown();});
  trava.await(2,java.util.concurrent.TimeUnit.SECONDS);
  return feito[0];}catch(Exception e){return false;}}
 private static boolean teclaRemota(JSONObject req){try{
  KaiAcessibilidadeService a=KaiAcessibilidadeService.instancia;if(a==null)return false;
  String t=req.optString("tecla","");
  if(t.equals("voltar"))return a.acaoGlobal(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK);
  if(t.equals("inicio"))return a.acaoGlobal(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME);
  if(t.equals("recentes"))return a.acaoGlobal(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_RECENTS);
  if(t.equals("notificacoes"))return a.acaoGlobal(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS);
  return false;}catch(Exception e){return false;}}
 private static String pastaBase(String c){if(c==null||c.isEmpty())return android.os.Environment.getExternalStorageDirectory().getAbsolutePath();return c;}
 private static JSONArray listarPastas(String c){JSONArray arr=new JSONArray();try{
  java.io.File[] fs=new java.io.File(pastaBase(c)).listFiles();if(fs==null)return arr;
  java.util.Arrays.sort(fs,(a,b)->a.isDirectory()!=b.isDirectory()?(a.isDirectory()?-1:1):a.getName().compareToIgnoreCase(b.getName()));
  for(java.io.File f:fs){if(arr.length()>=300)break;arr.put(new JSONObject().put("nome",f.getName()).put("caminho",f.getAbsolutePath()).put("pasta",f.isDirectory()).put("tamanho",f.isFile()?f.length():0));}
 }catch(Exception ignored){}return arr;}
 private static boolean abrirRemoto(String c){try{java.io.File f=new java.io.File(c);
  if(f.isDirectory()){android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_VIEW);
   i.setDataAndType(android.net.Uri.parse("content://com.android.externalstorage.documents/document/primary%3A"+android.net.Uri.encode(c.replace("/storage/emulated/0/",""))),"vnd.android.document/directory");
   i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);app.startActivity(i);return true;}
  String mime=android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(
   android.webkit.MimeTypeMap.getFileExtensionFromUrl(c).toLowerCase(java.util.Locale.ROOT));
  android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_VIEW);
  i.setDataAndType(android.net.Uri.parse("content://br.com.korvil.kl.telinha.arquivos/espelho?caminho="+android.net.Uri.encode(c)),mime==null?"*/*":mime);
  i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK|android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
  app.startActivity(i);return true;}catch(Exception e){return false;}}
 private static boolean arquivoOp(JSONObject req){try{String op=req.optString("op");
  java.io.File f=new java.io.File(req.optString("caminho"));
  if(op.equals("criar_pasta"))return new java.io.File(f,req.optString("nome")).mkdirs();
  if(op.equals("renomear"))return f.renameTo(new java.io.File(f.getParent(),req.optString("nome")));
  if(op.equals("apagar")&&req.optBoolean("confirmado"))return f.delete();
  return false;}catch(Exception e){return false;}}
 // V79 pedido: PC manda hash da senha; celular so TOCA ATIVAR (senha ja igual, sem digitar de novo); conexao salva pra sempre
 private static JSONObject pedidoEspelho(JSONObject req,Socket s)throws Exception{
  String hash=req.optString("senha_hash");JSONObject resp=new JSONObject();
  if(hash.length()!=64){resp.put("ok",false).put("erro","sem senha");return resp;}
  String id=UUID.randomUUID().toString();String token=UUID.randomUUID().toString();
  p().edit().putString("pedido_id",id).putString("pedido_hash",hash)
   .putString("pedido_token",token).putString("pedido_status","aguardando")
   .putString("pedido_quando",String.valueOf(System.currentTimeMillis())).apply();
  // V84: conexao ja salva pra sempre (hash igual) reconecta SOZINHA:
  // sem ATIVAR, sem senha, sem parear de novo. So pede de novo se a
  // conexao salva for apagada/desativada ou trocar de aparelho.
  if(hash.equals(p().getString("espelho_hash_salvo",""))
      &&p().getBoolean("espelho_conexao_salva",false)){
   aceitarPedido(app,id);
   resp.put("ok",true).put("aguardando",false).put("pedido_id",id)
       .put("status","aceito").put("token",p().getString("pedido_token",""))
       .put("resposta","Conexao salva reconhecida: espelho reconectando sozinho, sem ATIVAR nem senha.");
   return resp;}
  // V87 pedido em todos os lugares: notificacao com Aceitar/Recusar
  // SEMPRE (mesmo com a tela do pedido aberta) + tela ATIVAR.
  notificacaoPedido(id,req.optString("nome_pc","PC"));
  Intent i=new Intent(app,PedidoEspelhoActivity.class);
  i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
  i.putExtra("pedido_id",id);i.putExtra("senha_hash",hash);
  i.putExtra("nome_pc",req.optString("nome_pc","PC"));
  i.putExtra("conhecido",hash.equals(p().getString("espelho_hash_salvo","")));
  try{app.startActivity(i);}catch(Exception e){/* notificacao ja ficou */}
  resp.put("ok",true).put("aguardando",true).put("pedido_id",id)
      .put("resposta","Pedido enviado pro celular. So clica ATIVAR no celular (senha ja igual, conexao salva pra sempre).");
  return resp;}
 private static JSONObject statusPedido(JSONObject req)throws Exception{
  JSONObject resp=new JSONObject();String id=req.optString("pedido_id");
  if(id.isEmpty()||!id.equals(p().getString("pedido_id",""))){
   resp.put("ok",false).put("erro","pedido nao encontrado");return resp;}
  String st=p().getString("pedido_status","aguardando");
  resp.put("ok",true).put("status",st);
  if(st.equals("aceito")){if(!adbWifiLigado(app))ativarWifiDepuracaoAutomatico(app);descobrirAdb(app);resp.put("token",p().getString("pedido_token","")).put("estado",estado());}
  return resp;}
 static void aceitarPedido(Context c,String id){
  if(c!=null)app=c.getApplicationContext();
  if(app==null||!id.equals(p().getString("pedido_id","")))return;
  Automacoes.prefs(c).edit().putBoolean("modo_computador_v75",true).apply();
  // V79: salva a conexao pra sempre (hash da senha + PC); nunca senha em claro
  p().edit().putString("token_aceito",p().getString("pedido_token",""))
   .putString("espelho_hash_salvo",p().getString("pedido_hash",""))
   .putBoolean("espelho_conexao_salva",true)
   .putString("pedido_status","aceito").apply();ligar(c);
  cancelarNotificacaoPedido();
  // V83: mesmo tempo do ATIVAR ja liga Wi-Fi/depuracao e descobre o
  // endereco: o PC recebe e ja mostra a tela REAL do celular.
  ativarWifiDepuracaoAutomatico(c);tentarSyncAgora();}
 static void recusarPedido(String id){
  if(app!=null&&id.equals(p().getString("pedido_id",""))){
   p().edit().putString("pedido_status","recusado").apply();
   cancelarNotificacaoPedido();}}
 // ===== V87: botoes CEL/PC do index + aceitar em qualquer lugar =====
 // PC: mostra/controla o PC real pelos mecanismos ja existentes
 // (EspelhoActivity + Mesh). So quando ele toca; nada sozinho.
 static String espelhoPc(Context c){
  app=c.getApplicationContext();
  Automacoes.prefs(c).edit().putBoolean("modo_computador_v75",true).apply();
  ligar(c);FilaSync.registrar(c,"comando espelhoPc (botao PC do index)");
  Intent i=new Intent(c,EspelhoActivity.class);
  i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
  try{c.startActivity(i);
   return "ok: espelho do PC abrindo (mesmo Wi-Fi, conexao salva reconecta sozinha)";}
  catch(Exception e){return "erro: nao consegui abrir o espelho do PC";}}
 // CEL/original: volta ao celular original, fecha so a tela do espelho.
 // Nao apaga a conexao salva: proxima vez reconecta sem senha/ATIVAR.
 static String original(Context c){
  app=c.getApplicationContext();
  FilaSync.registrar(c,"comando original (botao CEL do index)");
  EspelhoActivity e=EspelhoActivity.aberta;
  if(e!=null)e.runOnUiThread(e::finish);
  return "ok: original (celular)"; }
 static String estadoEspelho(Context c){
  app=c.getApplicationContext();JSONObject o=new JSONObject();
  try{o.put("conexao_salva",p().getBoolean("espelho_conexao_salva",false));
   o.put("pedido_status",p().getString("pedido_status",""));
   o.put("pedido_aguardando","aguardando".equals(p().getString("pedido_status","")));
   o.put("pc_visto",!p().getString("peer_ip","").isEmpty());
   o.put("espelho_pc_aberto",EspelhoActivity.aberta!=null);}catch(Exception ignored){}
  return o.toString();}
 // Aceitar o pedido atual de qualquer lugar (notificacao, link
 // korvil://aceitar-espelho, index/app): marca aceito e salva pra
 // sempre (so o hash ja recebido; senha nunca em claro).
 static boolean aceitarPedidoAtual(Context c){
  app=c.getApplicationContext();
  String id=p().getString("pedido_id","");
  if(id.isEmpty()||!"aguardando".equals(p().getString("pedido_status","")))
   return "aceito".equals(p().getString("pedido_status",""));
  aceitarPedido(c,id);
  return "aceito".equals(p().getString("pedido_status",""));}
 static boolean recusarPedidoAtual(Context c){
  app=c.getApplicationContext();
  String id=p().getString("pedido_id","");
  if(id.isEmpty())return false;
  recusarPedido(id);return true;}
 // Pedido que chega pela ponte/fila existente (so o hash, sem senha):
 // mesmo caminho do pedido direto do PC. Conexao salva = aceita e
 // reconecta sozinha; nova = notificacao com Aceitar + tela ATIVAR.
 static boolean pedidoRecebido(Context c,String hash,String nomePc){
  app=c.getApplicationContext();
  if(hash==null||hash.length()!=64)return false;
  try{JSONObject req=new JSONObject().put("senha_hash",hash)
    .put("nome_pc",nomePc==null?"PC":nomePc);
   return pedidoEspelho(req,null).optBoolean("ok");}
  catch(Exception e){return false;}}
 static void notificacaoPedido(String id,String nomePc){
  try{android.app.NotificationManager nm=(android.app.NotificationManager)
    app.getSystemService(Context.NOTIFICATION_SERVICE);
   if(nm==null)return;CanaisKai.arrumar(app);
   Intent tela=new Intent(app,PedidoEspelhoActivity.class);
   tela.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
   tela.putExtra("pedido_id",id);tela.putExtra("nome_pc",nomePc);
   int flags=android.app.PendingIntent.FLAG_UPDATE_CURRENT
    |android.app.PendingIntent.FLAG_IMMUTABLE;
   android.app.PendingIntent pi=android.app.PendingIntent.getActivity(app,7801,tela,flags);
   Intent aceita=new Intent(app,PedidoEspelhoReceiver.class)
    .setAction("br.com.korvil.kl.telinha.ACEITAR_ESPELHO").putExtra("pedido_id",id);
   Intent recusa=new Intent(app,PedidoEspelhoReceiver.class)
    .setAction("br.com.korvil.kl.telinha.RECUSAR_ESPELHO").putExtra("pedido_id",id);
   nm.notify(7801,new android.app.Notification.Builder(app,"tela")
    .setContentTitle("Pedido de espelhamento do PC")
    .setContentText((nomePc==null?"PC":nomePc)
     +" quer espelhar. Aceitar salva pra sempre, sem senha de novo.")
    .setSmallIcon(android.R.drawable.ic_menu_view)
    .setContentIntent(pi).setAutoCancel(true)
    .addAction(new android.app.Notification.Action.Builder(
      android.R.drawable.ic_menu_view,"Aceitar",
      android.app.PendingIntent.getBroadcast(app,7802,aceita,flags)).build())
    .addAction(new android.app.Notification.Action.Builder(
      android.R.drawable.ic_menu_close_clear_cancel,"Recusar",
      android.app.PendingIntent.getBroadcast(app,7803,recusa,flags)).build())
    .build());}catch(Exception ignored){}}
 static void cancelarNotificacaoPedido(){
  try{android.app.NotificationManager nm=(android.app.NotificationManager)
    app.getSystemService(Context.NOTIFICATION_SERVICE);
   if(nm!=null)nm.cancel(7801);}catch(Exception ignored){}}
 // Contato so a pedido do index (bridge), destino vindo do aparelho/
 // index na hora e validado aqui. Abre o app de e-mail/WhatsApp/SMS
 // com o texto pronto; quem envia e ele, tocando la. Nenhum e-mail
 // nem telefone fixo no codigo.
 static boolean abrirContato(Context c,String tipo,String destino,String texto){
  try{
   String d=destino==null?"":destino.trim();
   String msg=texto==null?"":texto;
   String tp=tipo==null?"":tipo.trim().toLowerCase(Locale.ROOT);
   Intent i;
   if(tp.equals("email")||tp.equals("e-mail")||tp.equals("mailto")){
    if(!d.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"))return false;
    i=new Intent(Intent.ACTION_SENDTO,
     android.net.Uri.parse("mailto:"+android.net.Uri.encode(d)));
    i.putExtra(Intent.EXTRA_TEXT,msg);
   }else if(tp.equals("whatsapp")||tp.equals("wa")||tp.equals("wa.me")){
    String fone=d.replaceAll("\\D","");
    if(fone.length()<10||fone.length()>15)return false;
    i=new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(
     "https://wa.me/"+fone+"?text="+android.net.Uri.encode(msg)));
   }else if(tp.equals("sms")){
    String fone=d.replaceAll("[^0-9+]","");
    if(fone.replaceAll("\\D","").length()<8)return false;
    i=new Intent(Intent.ACTION_SENDTO,
     android.net.Uri.parse("smsto:"+android.net.Uri.encode(fone)));
    i.putExtra("sms_body",msg);
   }else return false;
   i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   c.startActivity(i);return true;
  }catch(Exception e){return false;}}
 static void apagarConexaoSalva(){
  // V84: so aqui a conexao salva acaba; depois pede senha/ATIVAR de novo.
  p().edit().remove("espelho_hash_salvo").remove("token_aceito")
   .putBoolean("espelho_conexao_salva",false).apply();}
 static void pararEspelho(){
  TelaService.espelhoPc=false;
  if(app!=null)TelaService.restaurarBrilho(app);
  // para a sessao, mas a conexao salva (hash) fica pra sempre: proxima vez reconecta sozinha (V84)
  p().edit().putString("pedido_status","parado").apply();}

 // V82 espelho REAL: descobre sozinho o endereco ADB Wi-Fi deste celular
 // (mDNS _adb-tls-connect) e entrega pro PC depois do ATIVAR. O PC conecta
 // e abre o visualizador real com a tela apagada. Pareamento salvo pra
 // sempre no PC (chaves adb); aqui so o endereco, nenhum segredo.
 static boolean adbWifiLigado(Context c){try{return android.provider.Settings.Global.getInt(c.getContentResolver(),"adb_wifi_enabled",0)==1;}catch(Exception e){return false;}}
 // V83: ativar Wi-Fi + Depuracao Wi-Fi AUTOMATICO ao ativar a conexao
 // PC-celular (configuracao especial do Kai, padrao ligada). Tenta
 // direto nas configuracoes seguras (permissao concedida uma vez pelo
 // PC pareado via adb pm grant WRITE_SECURE_SETTINGS, salva pra
 // sempre); se o Android ainda barrar, abre a tela oficial ja no
 // lugar certo pra um toque, sem ele procurar nada.
 static boolean ativarWifiDepuracaoAutomatico(Context c){
  if(!Automacoes.ajuste(c,"espelho_wifi_automatico_v83",true))return adbWifiLigado(c);
  try{android.net.wifi.WifiManager wm=(android.net.wifi.WifiManager)c.getSystemService(Context.WIFI_SERVICE);
   if(wm!=null&&!wm.isWifiEnabled()){try{wm.setWifiEnabled(true);}catch(Exception ignored){}}}catch(Exception ignored){}
  try{android.provider.Settings.Global.putInt(c.getContentResolver(),"adb_enabled",1);}catch(Exception ignored){}
  try{android.provider.Settings.Global.putInt(c.getContentResolver(),"adb_wifi_enabled",1);}catch(Exception ignored){}
  if(adbWifiLigado(c)){descobrirAdb(c);return true;}
  try{Intent i=new Intent("android.settings.WIFI_ADB_SETTINGS");i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);c.startActivity(i);}
  catch(Exception e){try{Intent i=new Intent(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);c.startActivity(i);}catch(Exception ignored){}}
  descobrirAdb(c);return false;}
 private static boolean descobrindoAdb;
 static synchronized void descobrirAdb(Context c){
  if(c==null||descobrindoAdb)return;app=c.getApplicationContext();descobrindoAdb=true;
  try{
   final android.net.nsd.NsdManager nsd=(android.net.nsd.NsdManager)app.getSystemService(Context.NSD_SERVICE);
   if(nsd==null){descobrindoAdb=false;return;}
   final android.net.wifi.WifiManager.MulticastLock trava;
   try{android.net.wifi.WifiManager wm=(android.net.wifi.WifiManager)app.getSystemService(Context.WIFI_SERVICE);
    trava=wm==null?null:wm.createMulticastLock("korvil-espelho-real");
    if(trava!=null){trava.setReferenceCounted(false);trava.acquire();}}catch(Exception e){descobrindoAdb=false;return;}
   final android.net.nsd.NsdManager.DiscoveryListener[] ouvinte=new android.net.nsd.NsdManager.DiscoveryListener[1];
   ouvinte[0]=new android.net.nsd.NsdManager.DiscoveryListener(){
    public void onDiscoveryStarted(String s){}
    public void onDiscoveryStopped(String s){descobrindoAdb=false;try{if(trava!=null&&trava.isHeld())trava.release();}catch(Exception ignored){}}
    public void onStartDiscoveryFailed(String s,int e){descobrindoAdb=false;try{nsd.stopServiceDiscovery(ouvinte[0]);}catch(Exception ignored){}}
    public void onStopDiscoveryFailed(String s,int e){descobrindoAdb=false;}
    public void onServiceLost(android.net.nsd.NsdServiceInfo i){}
    public void onServiceFound(android.net.nsd.NsdServiceInfo i){
     try{nsd.resolveService(i,new android.net.nsd.NsdManager.ResolveListener(){
      public void onResolveFailed(android.net.nsd.NsdServiceInfo i,int e){}
      public void onServiceResolved(android.net.nsd.NsdServiceInfo i){
       try{if(i.getHost()!=null&&i.getPort()>0)
        p().edit().putString("adb_ip",i.getHost().getHostAddress())
         .putString("adb_porta",String.valueOf(i.getPort())).apply();
       }catch(Exception ignored){}}});}catch(Exception ignored){}}};
   nsd.discoverServices("_adb-tls-connect._tcp",android.net.nsd.NsdManager.PROTOCOL_DNS_SD,ouvinte[0]);
   new Thread(()->{try{Thread.sleep(20000);}catch(Exception ignored){}
    try{nsd.stopServiceDiscovery(ouvinte[0]);}catch(Exception ignored){}descobrindoAdb=false;}).start();
  }catch(Exception e){descobrindoAdb=false;}}
 static String responder(Context c,String f,String original){
  boolean pedeModo=(f.contains("modo computador")||f.contains("modo pc"));
  if(pedeModo&&(f.contains("ativ")||f.contains("liga")||f.contains("destrava")||f.contains("desbloqueia"))){Automacoes.prefs(c).edit().putBoolean("modo_computador_v75",true).apply();ligar(c);return "Modo computador reativado, Criador. Mesh, espelho e controle voltaram.";}
  if(pedeModo&&(f.contains("desativ")||f.contains("desliga")||f.contains("trava")||f.contains("bloqueia"))){Automacoes.prefs(c).edit().putBoolean("modo_computador_v75",false).apply();return "Modo computador travado e desativado, Criador. Nao aparece nem abre chat automaticamente.";}
  ligar(c);
  boolean mesh=f.contains("mesh")||f.contains("espelho")||f.contains("espelhada")||f.contains("espelhado")||f.contains("espelhar")||f.contains("controle remoto")||f.contains("controlar o computador")||f.contains("controla o computador")||f.contains("parear")||f.contains("sincroniza com o computador")||f.contains("rede local");
  if(!mesh)return null;
  if(!modoComputadorAtivo(c)){
   // V76: pedir espelho = ativar (ja instalado ativar), sem abrir chat.
   // So espelha se o outro estiver instalado/pareado, como ligacao.
   if(f.contains("espelh")){Automacoes.prefs(c).edit().putBoolean("modo_computador_v75",true).apply();ligar(c);}
   else return "Modo computador esta travado e desativado por enquanto, Criador. Nao abre chat automaticamente. Pra espelhar, fala: Kai, espelho do computador (so se o KORVIL ja estiver instalado no computador).";
  }
  if(f.contains("codigo"))return "Codigo de pareamento deste celular, Criador: "+p().getString("codigo","")+". Fala no computador: Kai, parear mesh "+p().getString("codigo","")+".";
  if(f.contains("parear")){String cod=original.replaceAll("\\D","");if(cod.length()!=6)return "Fala o codigo de 6 digitos do computador, Criador: Kai, parear mesh 123456.";
   try{JSONObject r=enviar(new JSONObject().put("tipo","parear").put("codigo",cod).put("token",""));
    if(r!=null&&r.optBoolean("ok")){p().edit().putString("token_peer",r.optString("token")).apply();return "Pareado com o computador, Criador. Agora sincroniza e controla dos dois lados.";}
   }catch(Exception ignored){}return "Nao pareou, Criador. Confere mesmo Wi-Fi e codigo do computador.";}
  if(f.contains("controla")||f.contains("controle remoto")){String cmd=original.replaceAll("(?i).*?(controlar|controla|controle remoto)( o)? computador[: ]*","").trim();
   if(cmd.length()<3||cmd.equalsIgnoreCase(original.trim()))return "Fala assim, Criador: Kai, controlar computador abrir evolucoes. Ou: ativar camera no computador.";
   try{JSONObject r=enviar(new JSONObject().put("tipo","comando").put("comando",cmd));
    return r!=null?("Computador respondeu, Criador: "+r.optString("resposta","feito.")):"Computador nao respondeu, Criador. Mesmo Wi-Fi e pareado?";}catch(Exception e){return "Nao consegui controlar o computador agora, Criador.";}}
  if(f.contains("espelh")){try{JSONObject r=enviar(new JSONObject().put("tipo","espelho"));
   if(r!=null&&r.optBoolean("ok")){JSONObject e=r.optJSONObject("estado");return "Computador espelhado no celular, Criador: "+(e==null?"conectado":e.optString("nome")+" V"+e.optInt("versao")+" instalado, agenda sincronizada.")+" Pra comandar: Kai, controlar computador ...";}
  }catch(Exception ignored){}return "Nao espelhou, Criador: so espelha se o KORVIL ja estiver instalado e aberto no computador, mesmo Wi-Fi e pareado uma vez (como ligacao). Sem instalar no PC, nao espelha.";}
  // status/sync
  try{JSONObject r=enviar(new JSONObject().put("tipo","sync").put("agenda",estado().optString("agenda")).put("ponte",estado().optString("ponte")).put("creditos",estado().optString("creditos")));
   if(r!=null&&r.optBoolean("ok")){JSONObject e=r.optJSONObject("estado");if(e!=null){mesclarAgenda(e.optString("agenda"));PonteKai.mesclar(app,e.optString("ponte"));CreditosContas.mesclar(app,e.optString("creditos"));}
    return "Rede Mesh ativa, Criador: computador visto no mesmo Wi-Fi, agenda/tarefas sincronizadas dos dois lados. Codigo deste celular: "+p().getString("codigo","")+".";}
  }catch(Exception ignored){}
  String ip=p().getString("peer_ip","");
  return ip.isEmpty()?"Rede Mesh procurando o computador no mesmo Wi-Fi, Criador. Codigo deste celular: "+p().getString("codigo","")+". Abre o KORVIL no PC."
   :"Computador visto ("+ip+"), Criador, mas falta parear uma vez. Codigo deste celular: "+p().getString("codigo","")+".";}
}
