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
 static synchronized void ligar(Context c){app=c.getApplicationContext();if(ligado)return;ligado=true;
  if(p().getString("codigo","").isEmpty())p().edit().putString("codigo",String.format(Locale.US,"%06d",new Random().nextInt(1000000))).apply();
  new Thread(MeshKai::servidor).start();new Thread(MeshKai::descoberta).start();}
 private static String norm(String s){return Normalizer.normalize(s.toLowerCase(Locale.ROOT),Normalizer.Form.NFD).replaceAll("\\p{M}","");}
 private static JSONObject estado(){JSONObject o=new JSONObject();try{o.put("nome","KORVIL celular");o.put("plataforma","celular");o.put("versao",72);o.put("modelo",Build.MODEL);
  o.put("agenda",app.getSharedPreferences("agenda_rotinas_v67",Context.MODE_PRIVATE).getString("itens",""));o.put("ponte",PonteKai.linhas(app));o.put("creditos",CreditosContas.linhas(app));}catch(Exception ignored){}return o;}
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
  if(tipo.equals("parear")){if(req.optString("codigo").equals(p().getString("codigo",""))){
    String token=UUID.randomUUID().toString();p().edit().putString("token_aceito",token).apply();
    resp.put("ok",true).put("token",token).put("estado",estado());}
   else resp.put("ok",false).put("erro","codigo diferente");}
  else if(!req.optString("token").equals(p().getString("token_aceito",""))||p().getString("token_aceito","").isEmpty())
   resp.put("ok",false).put("erro","nao pareado");
  else if(tipo.equals("sync")){mesclarAgenda(req.optString("agenda"));PonteKai.mesclar(app,req.optString("ponte"));CreditosContas.mesclar(app,req.optString("creditos"));resp.put("ok",true).put("estado",estado());}
  else if(tipo.equals("comando")){String cmd=req.optString("comando");StringBuilder fala=new StringBuilder();
   boolean feito=ComandosKai.executar(app,norm(cmd),cmd,t->{if(fala.length()>0)fala.append(" ");fala.append(t);});
   resp.put("ok",feito).put("resposta",fala.length()>0?fala.toString():"Comando recebido no celular.");}
  else if(tipo.equals("espelho")||tipo.equals("status"))resp.put("ok",true).put("estado",estado());
  else if(tipo.equals("atualizar")){Atualizador.verificarAutomatico(app);resp.put("ok",true).put("resposta","Celular conferindo atualizacao sozinho.");}
  else resp.put("ok",false).put("erro","tipo desconhecido");
  OutputStream o=s.getOutputStream();o.write((resp.toString()+"\n").getBytes("UTF-8"));o.flush();s.close();
 }catch(Exception ignored){try{s.close();}catch(Exception ignored2){}}}
 private static void descoberta(){try{DatagramSocket ds=new DatagramSocket(UDP);ds.setBroadcast(true);
  new Thread(()->{while(true){try{byte[] b=("KORVIL-MESH|celular|69|"+p().getString("codigo","").hashCode()).getBytes("UTF-8");
   ds.send(new DatagramPacket(b,b.length,InetAddress.getByName("255.255.255.255"),UDP));Thread.sleep(5000);}catch(Exception ignored){}}}).start();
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
 static String responder(Context c,String f,String original){ligar(c);
  boolean mesh=f.contains("mesh")||f.contains("espelho")||f.contains("controle remoto")||f.contains("controlar o computador")||f.contains("controla o computador")||f.contains("parear")||f.contains("sincroniza com o computador")||f.contains("rede local");
  if(!mesh)return null;
  if(f.contains("codigo"))return "Codigo de pareamento deste celular, Criador: "+p().getString("codigo","")+". Fala no computador: Kai, parear mesh "+p().getString("codigo","")+".";
  if(f.contains("parear")){String cod=original.replaceAll("\\D","");if(cod.length()!=6)return "Fala o codigo de 6 digitos do computador, Criador: Kai, parear mesh 123456.";
   try{JSONObject r=enviar(new JSONObject().put("tipo","parear").put("codigo",cod).put("token",""));
    if(r!=null&&r.optBoolean("ok")){p().edit().putString("token_peer",r.optString("token")).apply();return "Pareado com o computador, Criador. Agora sincroniza e controla dos dois lados.";}
   }catch(Exception ignored){}return "Nao pareou, Criador. Confere mesmo Wi-Fi e codigo do computador.";}
  if(f.contains("controla")||f.contains("controle remoto")){String cmd=original.replaceAll("(?i).*?(controlar|controla|controle remoto)( o)? computador[: ]*","").trim();
   if(cmd.length()<3||cmd.equalsIgnoreCase(original.trim()))return "Fala assim, Criador: Kai, controlar computador abrir evolucoes. Ou: ativar camera no computador.";
   try{JSONObject r=enviar(new JSONObject().put("tipo","comando").put("comando",cmd));
    return r!=null?("Computador respondeu, Criador: "+r.optString("resposta","feito.")):"Computador nao respondeu, Criador. Mesmo Wi-Fi e pareado?";}catch(Exception e){return "Nao consegui controlar o computador agora, Criador.";}}
  if(f.contains("espelho")){try{JSONObject r=enviar(new JSONObject().put("tipo","espelho"));
   if(r!=null&&r.optBoolean("ok")){JSONObject e=r.optJSONObject("estado");return "Espelho do computador, Criador: "+(e==null?"conectado":e.optString("nome")+" V"+e.optInt("versao")+", agenda sincronizada.")+" Pra comandar: Kai, controlar computador ...";}
  }catch(Exception ignored){}return "Espelho ainda nao conectou, Criador. Mesmo Wi-Fi, KORVIL aberto no PC e pareado uma vez.";}
  // status/sync
  try{JSONObject r=enviar(new JSONObject().put("tipo","sync").put("agenda",estado().optString("agenda")).put("ponte",estado().optString("ponte")).put("creditos",estado().optString("creditos")));
   if(r!=null&&r.optBoolean("ok")){JSONObject e=r.optJSONObject("estado");if(e!=null){mesclarAgenda(e.optString("agenda"));PonteKai.mesclar(app,e.optString("ponte"));CreditosContas.mesclar(app,e.optString("creditos"));}
    return "Rede Mesh ativa, Criador: computador visto no mesmo Wi-Fi, agenda/tarefas sincronizadas dos dois lados. Codigo deste celular: "+p().getString("codigo","")+".";}
  }catch(Exception ignored){}
  String ip=p().getString("peer_ip","");
  return ip.isEmpty()?"Rede Mesh procurando o computador no mesmo Wi-Fi, Criador. Codigo deste celular: "+p().getString("codigo","")+". Abre o KORVIL no PC."
   :"Computador visto ("+ip+"), Criador, mas falta parear uma vez. Codigo deste celular: "+p().getString("codigo","")+".";}
}
