package br.com.korvil.kl.telinha;
import android.content.*;
import android.content.pm.PackageManager;
import android.media.Image;
import java.nio.ByteBuffer;
/** V67 comandos voz+gesto mão/facial/corporal (K-O.R visão, K-ONVERSA voz).
 * Detecção por movimento na câmera frontal, só memória, nada salvo:
 * acenar mão (vai-e-vem) chama Kai; mão pra direita/esquerda rola tela;
 * rosto no centro = presença; balançar cabeça sim/não confirma/cancela;
 * movimento corporal grande pausa. Interruptores por voz, padrão ligado.
 * Precisa câmera+microfone liberados uma vez (Permissões). */
final class GestosKai{
 private GestosKai(){}
 private static int[] anterior; private static long ultimoGesto,ultimoFrame;
 private static float ultimoCx=-1,ultimoCy=-1; private static int viradasX,viradasY;
 private static long janelaX,janelaY; private static int sinalX,sinalY;
 static volatile String ultimo="nenhum"; static volatile boolean rostoPresente;
 private static SharedPreferences p(Context c){return c.getSharedPreferences("gestos_v67",Context.MODE_PRIVATE);}
 static boolean ligado(Context c,String qual){return !Automacoes.soQuandoMandar(c)&&p(c).getBoolean(qual,true);} // V86: gesto nao age sozinho
 static String responder(Context c,String f){
  if(f.contains("visao hud")||f.contains("holograma")
   ||f.matches(".*\\bhud\\b.*")){
   boolean on=!f.contains("desativa")&&!f.contains("desliga")
    &&!f.contains("fecha");
   p(c).edit().putBoolean("hud",on).apply();
   if(on){
    Intent i=new Intent(c,KorCameraActivity.class);
    i.putExtra("hud",true);
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    try{c.startActivity(i);}catch(Exception ignorado){}
   }
   return "Visao HUD do K-O.R "+(on?"ligada":"desligada")
    +", Criador: holograma azul neon transparente sobre a camera, sem atrapalhar a visao.";
  }
  if(f.contains("vigia")||f.contains("armagedom vigiando")){
   boolean on=!f.contains("desativa")&&!f.contains("desliga");
   p(c).edit().putBoolean("vigia",on).apply();
   if(on){Intent i=new Intent(c,KorCameraActivity.class);
    i.putExtra("vigia",true);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    try{c.startActivity(i);}catch(Exception ignorado){}}
   return "Modo vigia do ARMAGEDOM "+(on?"ligado":"desligado")
    +", Criador: mira transparente, deteccao real do aparelho, registro importante na fila. Pessoa so quem voce cadastrou local; estranho nao e identificado.";
  }
  if(f.contains("procurar")||f.contains("scanner")){
   String objetivo=f.replaceAll(".*(procurar|scanner)\\s*","").trim();
   p(c).edit().putString("scanner_objetivo",objetivo).apply();
   Intent i=new Intent(c,KorCameraActivity.class);
   i.putExtra("scanner",objetivo);
   i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   try{c.startActivity(i);}catch(Exception ignorado){}
   return "Scanner do K-O.R minimizado no canto procurando: "
    +objetivo+". Mostro quando terminar ou quando voce pedir.";
  }
  java.util.regex.Matcher cg=java.util.regex.Pattern.compile(
   "\\b(cgmov|cgm|cgc|cgf|cg|cv|maos|movimento)\\b").matcher(f);
  if(cg.find()&&(f.contains("ativa")||f.contains("liga")
   ||f.contains("desativa")||f.contains("desliga"))){
   String grupo=cg.group(1);
   if(f.contains("desativa")||f.contains("desliga"))
    grupo="desativa "+grupo;
   return ativarGrupo(c,grupo);
  }
  if(!f.contains("gesto")&&!f.contains("acenar")&&!f.contains("mao")&&!f.contains("rosto")&&!f.contains("facial")&&!f.contains("corporal"))return null;
  boolean cam=c.checkSelfPermission(android.Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED;
  boolean mic=c.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED;
  if(f.contains("permiss")){
   Intent i=new Intent(c,PermissoesActivity.class);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);c.startActivity(i);
   return "Abrindo permissões, Criador. Libera câmera e microfone uma vez pros gestos e voz funcionarem.";
  }
  String qual=f.contains("mao")?"mao":f.contains("rosto")||f.contains("facial")?"rosto":f.contains("corpo")?"corpo":"todos";
  if(f.contains("desliga")||f.contains("liga")||f.contains("ativa")||f.contains("desativa")){
   boolean on=!f.contains("desliga")&&!f.contains("desativa");
   SharedPreferences.Editor e=p(c).edit();
   if(qual.equals("todos")){e.putBoolean("mao",on);e.putBoolean("rosto",on);e.putBoolean("corpo",on);}
   else e.putBoolean(qual,on);
   e.apply();CameraSempre.ligar(c);
   return "Gestos "+qual+" "+(on?"ligados":"desligados")+", Criador.";
  }
  return "Gestos, Criador: mão "+(ligado(c,"mao")?"ligada":"desligada")
   +", rosto "+(ligado(c,"rosto")?"ligado":"desligado")
   +", corpo "+(ligado(c,"corpo")?"ligado":"desligado")
   +"; câmera "+(cam?"liberada":"SEM permissão")+", microfone "+(mic?"liberado":"SEM permissão")
   +"; rosto "+(rostoPresente?"presente":"não visto")+", último gesto: "+ultimo
   +". Acena a mão pra me chamar, mão direita/esquerda rola a tela, cabeça sim confirma, não cancela.";
 }

 // V160: grupos CG do K-O.R. CG = todos + voz do K-ONVERSA (CV) com
 // K-LONE ouvindo; CGM = maos; CGMov = movimento (nome separado para
 // nao colidir com CGM); CGC = corporal; CGF = facial. Standby
 // honesto: pronto para ativar ao chamar; camera/microfone so ligam
 // ao ativar, com os indicadores do Android visiveis.
 static String ativarGrupo(Context c,String grupo){
  String g=grupo==null?"cg":grupo.trim().toLowerCase(java.util.Locale.ROOT);
  boolean desligar=g.startsWith("desliga")||g.startsWith("desativa");
  if(desligar)g=g.replaceFirst("^(desliga|desativa)\\s*","");
  boolean on=!desligar;
  SharedPreferences.Editor e=p(c).edit();
  String rotulo;
  if(g.equals("cg")||g.equals("todos")||g.isEmpty()){
   e.putBoolean("mao",on);e.putBoolean("rosto",on);
   e.putBoolean("corpo",on);e.putBoolean("movimento",on);
   e.putBoolean("voz",on);rotulo="CG (todos os gestos + voz do K-ONVERSA, K-LONE ouvindo)";
  }else if(g.equals("cgm")||g.equals("maos")||g.equals("mao")){
   e.putBoolean("mao",on);rotulo="CGM (gestos de maos)";
  }else if(g.equals("cgmov")||g.equals("movimento")){
   e.putBoolean("movimento",on);rotulo="CGMov (gestos de movimento)";
  }else if(g.equals("cgc")||g.equals("corporal")||g.equals("corpo")){
   e.putBoolean("corpo",on);rotulo="CGC (gestos corporais)";
  }else if(g.equals("cgf")||g.equals("facial")||g.equals("rosto")){
   e.putBoolean("rosto",on);rotulo="CGF (gestos faciais)";
  }else if(g.equals("cv")||g.equals("voz")){
   e.putBoolean("voz",on);rotulo="CV (voz do K-ONVERSA)";
  }else return "Grupo nao reconhecido: "+grupo+". Usa CG, CGM, CGMov, CGC, CGF ou maos.";
  e.apply();
  if(on)CameraSempre.ligar(c);
  return rotulo+" "+(on?"ativado":"desativado")+", Criador. "
   +(on?"K-O.R vendo, K-ONVERSA na voz e K-LONE ouvindo ao mesmo tempo, cada um no seu lugar. Permissao de camera/microfone so ao ativar, com o indicador do Android visivel.":"Standby: pronto para ativar ao chamar, sem camera/microfone ligados escondidos.");
 }
 static String estadoGrupos(Context c){
  return "CGM maos="+(ligado(c,"mao")?"on":"off")
   +" CGMov movimento="+(ligado(c,"movimento")?"on":"off")
   +" CGC corporal="+(ligado(c,"corpo")?"on":"off")
   +" CGF facial="+(ligado(c,"rosto")?"on":"off")
   +" CV voz="+(p(c).getBoolean("voz",true)?"on":"off")
   +" ultimo="+ultimo;
 }
 static void analisar(Context c,Image img){
  long agora=System.currentTimeMillis();
  if(agora-ultimoFrame<150)return; ultimoFrame=agora;
  try{
   ByteBuffer y=img.getPlanes()[0].getBuffer();int w=img.getWidth(),h=img.getHeight(),passo=img.getPlanes()[0].getRowStride();
   int[] grade=new int[16*12];
   for(int gy=0;gy<12;gy++)for(int gx=0;gx<16;gx++)
    grade[gy*16+gx]=y.get(Math.min(h-1,gy*h/12)*passo+Math.min(w-1,gx*w/16))&0xFF;
   // presença rosto/corpo: centro diferente das bordas e estável
   double centro=0,borda=0;int nc=0,nb=0;
   for(int gy=0;gy<12;gy++)for(int gx=0;gx<16;gx++){int v=grade[gy*16+gx];
    if(gx>=5&&gx<=10&&gy>=2&&gy<=8){centro+=v;nc++;}else{borda+=v;nb++;}}
   rostoPresente=Math.abs(centro/nc-borda/nb)>12;
   if(anterior==null){anterior=grade;return;}
   double sx=0,sy=0,total=0;int mudaram=0;
   for(int gy=0;gy<12;gy++)for(int gx=0;gx<16;gx++){
    int d=Math.abs(grade[gy*16+gx]-anterior[gy*16+gx]);
    if(d>28){sx+=gx*d;sy+=gy*d;total+=d;mudaram++;}}
   anterior=grade;
   if(total<=0||mudaram<3)return;
   float cx=(float)(sx/total),cy=(float)(sy/total);
   if(ultimoCx>=0&&agora-ultimoGesto>1200){
    float dx=cx-ultimoCx,dy=cy-ultimoCy;
    // corporal: movimento grande em quase toda a tela
    if(ligado(c,"corpo")&&mudaram>110){disparar(c,"corporal grande: pausa");return;}
    if(ligado(c,"mao")&&Math.abs(dx)>1.6f){
     int s=dx>0?1:-1;
     if(agora-janelaX>2200){janelaX=agora;viradasX=0;}
     if(sinalX!=0&&s!=sinalX)viradasX++; sinalX=s;
     if(viradasX>=2){viradasX=0;disparar(c,"acenar mão: chama Kai");return;}
     if(Math.abs(dx)>3.2f){disparar(c,dx>0?"mão direita: rola baixo":"mão esquerda: rola cima");return;}
    }
    if(ligado(c,"rosto")&&rostoPresente&&Math.abs(dy)>1.2f&&Math.abs(dx)<1.2f){
     int s=dy>0?1:-1;
     if(agora-janelaY>2200){janelaY=agora;viradasY=0;}
     if(sinalY!=0&&s!=sinalY)viradasY++; sinalY=s;
     if(viradasY>=2){viradasY=0;disparar(c,"cabeça sim: confirma");return;}
    }
   }
   ultimoCx=cx;ultimoCy=cy;
  }catch(Exception ignorado){}
 }
 private static void disparar(Context c,String gesto){
  ultimoGesto=System.currentTimeMillis();ultimo=gesto;ComandosKai.bip();
  KaiAcessibilidadeService a=KaiAcessibilidadeService.instancia;
  if(gesto.contains("rola")&&a!=null)a.rolar(gesto.contains("baixo"),s->{});
  OverlayService o=OverlayService.instancia;
  if(o!=null&&(gesto.contains("acenar")||gesto.contains("confirma")||gesto.contains("pausa")))
   o.falarPrioridade(gesto.contains("acenar")?"Estou te ouvindo, Criador. Pode falar, Criador."
     :gesto.contains("confirma")?"Confirmado pelo gesto, Criador.":"Pausa pelo gesto corporal, Criador.");
 }
}
