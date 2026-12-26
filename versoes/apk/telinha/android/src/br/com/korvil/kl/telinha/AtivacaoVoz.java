package br.com.korvil.kl.telinha;
import android.content.*;
import android.content.pm.PackageManager;
import android.media.MediaRecorder;
import java.io.File;
/** V67 sem lotar botões: falar dentro/fora do chat ativa tudo direto.
 * "Kai, ativar câmera" liga câmera+gestos na hora; idem microfone/voz,
 * bordas, barra, evoluções, agenda, flash. "Kai, gravar" grava áudio
 * (parar gravação encerra e salva), gravar vídeo/tela abrem direto.
 * "Abrir monitores laterais" abre monitor esquerdo/direito das bordas.
 * Funções se atualizam sozinhas (auto-update já existente v63+). */
final class AtivacaoVoz{
 private AtivacaoVoz(){}
 private static MediaRecorder gravador; private static File arquivo;
 static String responder(Context c,String f){
  // monitores laterais
  if(f.contains("monitor")&&(f.contains("lateral")||f.contains("esquerda")||f.contains("direita")||f.contains("abre")||f.contains("abrir")||f.contains("mostra"))){
   String lado=f.contains("direita")?"direita":"esquerda";
   BordasNeon.abrirMonitor(c,lado);
   return "Monitor lateral "+lado+" aberto, Criador. Fala monitor direito ou esquerdo pra trocar.";
  }
  // gravar
  if(f.contains("para")&&f.contains("grava")||f.contains("parar gravacao")||f.contains("encerra gravacao")){
   if(gravador==null)return "Nada gravando agora, Criador.";
   try{gravador.stop();}catch(Exception ignorado){}
   gravador.release();gravador=null;
   return "Gravação parada e salva, Criador: "+(arquivo!=null?arquivo.getName():"áudio")+".";
  }
  if(f.equals("gravar")||f.equals("grava")||f.contains("gravar audio")||f.contains("grava audio")||f.contains("comeca a gravar")||f.contains("inicia gravacao")){
   if(c.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
    Intent i=new Intent(c,PermissoesActivity.class);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);c.startActivity(i);
    return "Libera o microfone uma vez que eu gravo direto, Criador. Abrindo permissões.";
   }
   try{
    File pasta=new File(c.getExternalFilesDir(null),"gravacoes-kai");pasta.mkdirs();
    arquivo=new File(pasta,"kai-"+System.currentTimeMillis()+".m4a");
    gravador=new MediaRecorder();
    gravador.setAudioSource(MediaRecorder.AudioSource.MIC);
    gravador.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
    gravador.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
    gravador.setOutputFile(arquivo.getAbsolutePath());
    gravador.prepare();gravador.start();
    return "Gravando, Criador. Fala: Kai, parar gravação.";
   }catch(Exception e){gravador=null;return "Não consegui gravar agora, Criador.";}
  }
  // ativar/desativar função direto
  boolean ativar=f.contains("ativar")||f.contains("ativa ")||f.startsWith("liga ")||f.contains("ligar ")||f.contains("acende");
  boolean desativar=f.contains("desativar")||f.contains("desativa")||f.startsWith("desliga")||f.contains("desligar");
  if(!ativar&&!desativar)return null;
  boolean on=ativar&&!desativar;
  if(f.contains("camera")){
   if(on){CameraSempre.ligar(c);
    c.getSharedPreferences("gestos_v67",Context.MODE_PRIVATE).edit()
     .putBoolean("mao",true).putBoolean("rosto",true).putBoolean("corpo",true).apply();
    boolean perm=c.checkSelfPermission(android.Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED;
    return perm?"Câmera ativada direto, Criador. Gestos mão/rosto/corpo ligados junto."
      :"Câmera ativada, Criador, mas falta liberar a permissão dela uma vez. Fala: permissões dos gestos.";
   }
   return "Câmera fica em espera sem atrapalhar, Criador; gestos desligados por voz se quiser: desativa gestos.";
  }
  if(f.contains("microfone")||f.contains("voz")||f.contains("escuta")){
   Automacoes.definirBotaoVoz(c,on);
   return "Voz e escuta "+(on?"ativadas direto":"desativadas")+", Criador.";
  }
  if(f.contains("borda")||f.contains("monitor")){
   c.getSharedPreferences("korvil",Context.MODE_PRIVATE).edit().putBoolean("bordas_neon",on).apply();
   if(on){BordasNeon.reabrirDoX(c);BordasNeon.mostrar(c);}else BordasNeon.esconder(c);
   return "Bordas e monitores laterais "+(on?"ativados":"desativados")+", Criador.";
  }
  if(f.contains("barrinha")||f.contains("barra")){
   // V73: desativada por padrao; so aparece se ele ativar
   HologramaKorvil.definirBarra(c,on);
   return "Barrinha animada de cima "+(on?"ativada, agora aparece":"desativada, sumiu")+", Criador. Configuracao dentro do Kai, em Permissoes.";
  }
  if(f.contains("nativo")){
   NativoPermanente.definir(c,on);
   return "Funcao nativa "+(on?"ativada":"desativada")+", Criador. A barrinha continua como voce deixou na configuracao.";
  }
  if(f.contains("flash")||f.contains("lanterna")){
   // V150: so comando direto ("liga o flash"); conversa nao mexe.
   Boolean acao=ComandosKai.acaoFlash(f);
   if(acao==null)return null;
   boolean ok=ComandosKai.flash(c,acao);
   return ok?"Flash "+(acao?"ligado":"desligado")+", Criador.":"Não achei flash neste aparelho, Criador.";
  }
  if(f.contains("evolu")||f.contains("agenda")||f.contains("tarefa")||f.contains("rotina")||f.contains("tudo")){
   if(on){CameraSempre.ligar(c);Automacoes.definirBotaoVoz(c,true);BordasNeon.reabrirDoX(c);BordasNeon.mostrar(c);}
   return (on?"Tudo ativado direto":"Funções em espera")+", Criador: voz, câmera/gestos, bordas/monitores, evoluções e agenda se atualizam sozinhos.";
  }
  return null;
 }
}
