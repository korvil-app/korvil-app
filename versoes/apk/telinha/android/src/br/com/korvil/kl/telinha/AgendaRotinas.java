package br.com.korvil.kl.telinha;
import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.*;
/** V67 agendas/rotinas/tarefas separadas: dele (KORVIL) e de cada IA.
 * Comandos: "qual minha tarefa/rotina hoje/amanhã/semanal",
 * "tarefa do KBD hoje", "todas as tarefas de hoje",
 * "adiciona tarefa pra tal coisa pra amanhã / pro KTP",
 * "adiciona rotina semanal ...", "conclui tarefa ...".
 * Salva automático no aparelho; IA dona entra executando. */
final class AgendaRotinas {
 private AgendaRotinas(){}
 static final String[][] DONOS={
  {"KORVIL","korvil|criador|minha|meu|eu"},{"ALFA","alfa"},{"K-A.I","kai|k a i|ka i"},
  {"K-B.D","kbd|k b d"},{"K-O.R","kor|k o r"},{"K-ONVERSA","konversa|k conversa"},
  {"K-EDITOR","keditor|k editor|editor"},{"SISTEMA K","sistema k"},
  {"K-TP","ktp|k tp|treinamento personalizado"},{"K-AFORTUNADO","kafortunado|k afortunado|afortunado"},
  {"K-ALMA","kalma|k alma|alma"},{"S.O.K.","sok|s o k"},{"OMEGA","omega"},
  {"FORJA","forja"},{"K.L","kl|k l|loja"},{"K-OMFOME","komfome|k omfome|omfome"},
  {"K-LONE","klone|k lone|lone"},{"K-O.D","kod|k o d"}};
 private static SharedPreferences prefs(Context c){return c.getSharedPreferences("agenda_rotinas_v67",Context.MODE_PRIVATE);}
 private static List<String[]> ler(Context c){List<String[]> l=new ArrayList<>();String s=prefs(c).getString("itens","");if(s!=null&&!s.isEmpty())for(String linha:s.split("\n")){String[] p=linha.split("\\|",6);if(p.length==6)l.add(p);}return l;}
 private static void salvar(Context c,List<String[]> l){StringBuilder b=new StringBuilder();for(String[] p:l){if(b.length()>0)b.append("\n");b.append(String.join("|",p));}prefs(c).edit().putString("itens",b.toString()).apply();}
 private static String dia(int mais){Calendar cal=Calendar.getInstance();cal.add(Calendar.DAY_OF_YEAR,mais);return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(cal.getTime());}
 private static String nomeDia(int mais){String[] n={"domingo","segunda","terça","quarta","quinta","sexta","sábado"};Calendar cal=Calendar.getInstance();cal.add(Calendar.DAY_OF_YEAR,mais);return n[cal.get(Calendar.DAY_OF_WEEK)-1];}
 private static String dono(String f){for(int i=1;i<DONOS.length;i++)for(String a:DONOS[i][1].split("\\|"))if(f.matches(".*\\b"+a+"\\b.*"))return DONOS[i][0];return "KORVIL";}
 private static boolean ehAgenda(String f){return f.contains("tarefa")||f.contains("rotina")||f.contains("agenda");}
 static String responder(Context c,String frase,String original){
  String f=frase; if(!ehAgenda(f))return null;
  List<String[]> itens=ler(c);
  boolean rotina=f.contains("rotina");
  // adicionar
  if(f.contains("adiciona")||f.contains("adicionar")||f.contains("cria tarefa")||f.contains("criar tarefa")||f.contains("nova tarefa")||f.contains("nova rotina")||f.contains("coloca tarefa")||f.contains("coloca rotina")){
   String dono=dono(f);
   String quando=f.contains("amanha")?dia(1):(f.contains("semanal")||f.contains("toda semana")?"semanal":(rotina?"diario":dia(0)));
   String texto=original.replaceAll("(?i).*?(adiciona|adicionar|cria|criar|coloca|nova|novo)\\s+(uma\\s+)?(tarefa|rotina)\\s*","")
     .replaceAll("(?i)\\b(pra|para|pro|de|do|da|hoje|amanhã|amanha|semanal|diária|diaria)\\b.*$","").trim();
   if(texto.length()<2)texto=original.trim();
   texto=texto.replace("|"," ").replace("\n"," ");
   String status=dono.equals("KORVIL")?"pendente":"executando";
   itens.add(new String[]{dono,rotina?"rotina":"tarefa",quando,texto,status,String.valueOf(System.currentTimeMillis())});
   salvar(c,itens);
   return "Adicionado e salvo automático, Criador: "+(rotina?"rotina":"tarefa")+" de "+dono
     +(quando.equals("semanal")?" semanal":quando.equals("diario")?" diária":quando.equals(dia(1))?" pra amanhã":quando.equals(dia(0))?" pra hoje":"")
     +": "+texto+"."+(dono.equals("KORVIL")?"":" "+dono+" já entra executando.");
  }
  // concluir
  if(f.contains("conclui")||f.contains("concluir")||f.contains("termina tarefa")||f.contains("feito")){
   String dono=dono(f);int n=0;
   for(String[] p:itens)if(p[0].equals(dono)&&!p[4].equals("concluida")){p[4]="concluida";n++;}
   salvar(c,itens);return n>0?"Concluído e salvo, Criador: "+n+" item(ns) de "+dono+".":"Nada pendente de "+dono+", Criador.";
  }
  // consultar
  if(f.contains("qual")||f.contains("quais")||f.contains("mostra")||f.contains("lista")||f.contains("resumo")||f.contains("agenda")){
   boolean todas=f.contains("todas")||f.contains("todo mundo")||f.contains("todas as ias")||f.contains("de todos");
   String dono=dono(f);
   String tipo=rotina?"rotina":(f.contains("tarefa")?"tarefa":null);
   if(f.contains("semanal")||f.contains("semana")){
    StringBuilder b=new StringBuilder("Resumo semanal resumido, Criador:");
    for(int d=0;d<7;d++){List<String> doDia=new ArrayList<>();
     for(String[] p:itens)if((todas||p[0].equals(dono))&&(tipo==null||p[1].equals(tipo))
       &&(p[2].equals(dia(d))||p[2].equals("diario")||p[2].equals("semanal"))&&!p[4].equals("concluida"))
       doDia.add(p[0]+": "+p[3]+" ("+p[4]+")");
     b.append("\n").append(d==0?"Hoje":d==1?"Amanhã":nomeDia(d)).append(": ")
      .append(doDia.isEmpty()?"nada.":String.join("; ",doDia));}
    return b.toString();
   }
   int mais=f.contains("amanha")?1:0;
   List<String> ach=new ArrayList<>();
   for(String[] p:itens)if((todas||p[0].equals(dono))&&(tipo==null||p[1].equals(tipo))
     &&(p[2].equals(dia(mais))||p[2].equals("diario")||p[2].equals("semanal"))&&!p[4].equals("concluida"))
     ach.add(p[0]+" "+p[1]+": "+p[3]+" ("+p[4]+")");
   String quando=mais==1?"amanhã":"hoje";
   if(ach.isEmpty())return "Nada de "+(tipo==null?"tarefa/rotina":tipo)+" "+(todas?"de todo mundo":"de "+dono)+" pra "+quando+", Criador. Fala: Kai, adiciona tarefa pra tal coisa.";
   return "Resumo de "+quando+", Criador: "+String.join("; ",ach)+".";
  }
  return null;
 }
}
