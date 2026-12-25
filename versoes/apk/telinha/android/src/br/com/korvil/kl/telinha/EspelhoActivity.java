package br.com.korvil.kl.telinha;
import android.app.*;import android.graphics.*;import android.os.*;import android.view.*;import android.widget.*;
import org.json.*;
import java.io.*;import java.util.*;
/** V77 espelho nativo real: tela do computador ao vivo aqui, tocar/arrastar
 * mexe no PC de verdade (mouse), pastas do PC navegaveis e abrindo la,
 * teclado manda texto/teclas. Online no mesmo Wi-Fi atualiza sozinho;
 * caiu, tenta reconectar sozinho. Controlinho 📱💻 sempre no topo.
 * V87: abre primeiro na area de trabalho/tela inicial REAL do PC e
 * pelo celular navega/mexe de verdade em tudo (pastas, programas,
 * janelas, acoes): clique, clique duplo, direito, arrastar, rolar,
 * voltar, iniciar, trocar de janela e teclado. Nada so visual. */
public class EspelhoActivity extends Activity{
 static volatile EspelhoActivity aberta; // V87: botao CEL/original fecha so o espelho
 private ImageView tela;private TextView status;private volatile boolean aberto=true;
 private float downX,downY;private long downT;private String pastaAtual="";
 private float ultimoX=-1,ultimoY=-1;private long ultimoToque;private Runnable cliquePendente;
 private final Handler h=new Handler(Looper.getMainLooper());
 @Override protected void onCreate(Bundle b){super.onCreate(b);aberta=this;
  LinearLayout raiz=new LinearLayout(this);raiz.setOrientation(LinearLayout.VERTICAL);
  raiz.setBackgroundColor(0xFF050B14);
  LinearLayout topo=new LinearLayout(this);topo.setGravity(Gravity.CENTER_VERTICAL);
  topo.setPadding(16,10,16,10);
  TextView titulo=new TextView(this);titulo.setText("💻 Computador espelhado  V89");
  titulo.setTextColor(0xFF00E5FF);titulo.setTextSize(17);
  topo.addView(titulo,new LinearLayout.LayoutParams(0,-2,1));
  Button cel=new Button(this);cel.setText("📱");cel.setOnClickListener(v->MeshKai.original(this));
  Button pc=new Button(this);pc.setText("💻");pc.setOnClickListener(v->status.setText("💻 espelhando o computador — tocar aqui mexe la"));
  topo.addView(cel);topo.addView(pc);raiz.addView(topo);
  status=new TextView(this);status.setTextColor(0xFFE8F4FF);status.setPadding(16,4,16,4);
  status.setText("Abrindo na área de trabalho real do computador...");
  raiz.addView(status);
  tela=new ImageView(this);tela.setScaleType(ImageView.ScaleType.FIT_CENTER);
  tela.setBackgroundColor(0xFF000000);
  raiz.addView(tela,new LinearLayout.LayoutParams(-1,0,1));
  tela.setOnTouchListener((v,ev)->{float[] rel=relativo(ev);if(rel==null)return true;
   float x=rel[0],y=rel[1];
   if(ev.getAction()==MotionEvent.ACTION_DOWN){downX=x;downY=y;downT=System.currentTimeMillis();}
   else if(ev.getAction()==MotionEvent.ACTION_UP){
    float dx=x-downX,dy=y-downY;long agora=System.currentTimeMillis();long dt=agora-downT;
    if(Math.abs(dx)>0.04||Math.abs(dy)>0.04){
     cancelarClique();enviar("toque",o->{o.put("acao","arrastar");o.put("x",downX);o.put("y",downY);o.put("x2",x);o.put("y2",y);});}
    else if(dt>550){cancelarClique();
     enviar("toque",o->{o.put("acao","direito");o.put("x",x);o.put("y",y);});}
    else if(agora-ultimoToque<380&&Math.abs(x-ultimoX)<0.05&&Math.abs(y-ultimoY)<0.05){
     // dois toques = clique duplo real: abre programa/pasta do PC
     cancelarClique();ultimoToque=0;
     enviar("toque",o->{o.put("acao","duplo");o.put("x",x);o.put("y",y);});}
    else{ultimoX=x;ultimoY=y;ultimoToque=agora;cancelarClique();
     cliquePendente=()->enviar("toque",o->{o.put("acao","clique");o.put("x",x);o.put("y",y);});
     h.postDelayed(cliquePendente,300);}}
   return true;});
  LinearLayout botoes=new LinearLayout(this);botoes.setGravity(Gravity.CENTER);
  botoes.addView(botao("🏠 Área de trabalho",v->mostrarAreaTrabalho()));
  botoes.addView(botao("⊞ Iniciar",v->enviar("tecla",o->o.put("tecla","win"))));
  botoes.addView(botao("⇄ Janelas",v->enviar("tecla",o->o.put("tecla","alt_tab"))));
  botoes.addView(botao("◀ Voltar",v->voltarNoPc()));
  raiz.addView(botoes);
  LinearLayout botoes2=new LinearLayout(this);botoes2.setGravity(Gravity.CENTER);
  botoes2.addView(botao("📁 Pastas",v->pastas(pastaAtual)));
  botoes2.addView(botao("⌨ Texto",v->texto()));
  botoes2.addView(botao("↵ Enter",v->enviar("tecla",o->o.put("tecla","enter"))));
  botoes2.addView(botao("⌫",v->enviar("tecla",o->o.put("tecla","backspace"))));
  botoes2.addView(botao("Esc",v->enviar("tecla",o->o.put("tecla","esc"))));
  botoes2.addView(botao("🖱 Rolar",v->rolar()));
  raiz.addView(botoes2);
  setContentView(raiz);
  Automacoes.prefs(this).edit().putBoolean("modo_computador_v75",true).apply();
  MeshKai.ligar(this);mostrarAreaTrabalho();ciclo();}
 private void cancelarClique(){if(cliquePendente!=null){h.removeCallbacks(cliquePendente);cliquePendente=null;}}
 // Coordenada do toque dentro da imagem exibida (FIT_CENTER tem faixa
 // preta): sem isso o clique no PC cai deslocado. Fora da imagem, ignora.
 private float[] relativo(MotionEvent ev){
  if(tela.getDrawable()==null||tela.getWidth()==0||tela.getHeight()==0)
   return new float[]{ev.getX()/Math.max(1,tela.getWidth()),ev.getY()/Math.max(1,tela.getHeight())};
  float iw=tela.getDrawable().getIntrinsicWidth(),ih=tela.getDrawable().getIntrinsicHeight();
  if(iw<=0||ih<=0)return null;
  float escala=Math.min(tela.getWidth()/iw,tela.getHeight()/ih);
  float w=iw*escala,hh=ih*escala,ox=(tela.getWidth()-w)/2f,oy=(tela.getHeight()-hh)/2f;
  float x=(ev.getX()-ox)/w,y=(ev.getY()-oy)/hh;
  if(x<0||x>1||y<0||y>1)return null;
  return new float[]{x,y};}
 // V87: primeiro a area de trabalho/tela inicial REAL do PC. Pede pela
 // tecla area_trabalho; PC antigo sem ela recebe o clique real no
 // cantinho "mostrar area de trabalho" da barra de tarefas.
 private void mostrarAreaTrabalho(){new Thread(()->{try{
   JSONObject r=MeshKai.enviarPublico(new JSONObject().put("tipo","tecla").put("tecla","area_trabalho"));
   if(r==null||!r.optBoolean("ok"))
    MeshKai.enviarPublico(new JSONObject().put("tipo","toque").put("acao","clique")
     .put("x",0.999).put("y",0.99));
   h.post(()->status.setText("🏠 área de trabalho real do PC — tocar/arrastar mexe lá de verdade"));
  }catch(Exception ignored){}}).start();}
 private void voltarNoPc(){enviar("tecla",o->o.put("tecla","esc"));}
 private void rolar(){new Thread(()->{try{
   MeshKai.enviarPublico(new JSONObject().put("tipo","toque").put("acao","mover").put("x",0.5).put("y",0.5));
   MeshKai.enviarPublico(new JSONObject().put("tipo","toque").put("acao","rolar")
    .put("x",0.5).put("y",0.5).put("delta",-5));
  }catch(Exception ignored){}}).start();}
 @Override public void onBackPressed(){voltarNoPc();} // voltar = voltar no PC; CEL volta ao celular
 private Button botao(String t,View.OnClickListener l){Button b=new Button(this);b.setText(t);b.setOnClickListener(l);return b;}
 interface Montar{void m(JSONObject o)throws Exception;}
 private void enviar(String tipo,Montar m){new Thread(()->{try{JSONObject q=new JSONObject().put("tipo",tipo);m.m(q);
   JSONObject r=MeshKai.enviarPublico(q);
   h.post(()->status.setText(r!=null&&r.optBoolean("ok")?"✅ feito no computador":"⚠ computador nao respondeu — mesmo Wi-Fi e pareado?"));
  }catch(Exception ignored){}}).start();}
 private void ciclo(){new Thread(()->{while(aberto){try{
   JSONObject r=MeshKai.enviarPublico(new JSONObject().put("tipo","tela"));
   if(r!=null&&r.optBoolean("ok")&&r.has("tela_jpeg_b64")){
    byte[] bytes=android.util.Base64.decode(r.getString("tela_jpeg_b64"),0);
    Bitmap bmp=BitmapFactory.decodeByteArray(bytes,0,bytes.length);
    h.post(()->{tela.setImageBitmap(bmp);status.setText("💻 ao vivo — toque abre, 2 toques abrem programa/pasta, arrastar mexe no PC");});
   }else h.post(()->status.setText("Procurando o computador no Wi-Fi... (instalado e aberto la, pareado uma vez)"));
  }catch(Exception ignored){}
  try{Thread.sleep(800);}catch(Exception ignored){}}}).start();}
 private void pastas(String caminho){new Thread(()->{try{
   JSONObject r=MeshKai.enviarPublico(new JSONObject().put("tipo","pastas").put("caminho",caminho));
   if(r==null||!r.optBoolean("ok")){h.post(()->status.setText("⚠ nao listou pastas do PC"));return;}
   pastaAtual=r.optString("caminho");JSONArray itens=r.optJSONArray("itens");
   List<String> nomes=new ArrayList<>();List<JSONObject> objs=new ArrayList<>();
   nomes.add("⬆ Voltar");objs.add(null);
   if(itens!=null)for(int i=0;i<itens.length();i++){JSONObject it=itens.getJSONObject(i);objs.add(it);
    nomes.add((it.optBoolean("pasta")?"📁 ":"📄 ")+it.optString("nome"));}
   h.post(()->new AlertDialog.Builder(this).setTitle("💻 "+pastaAtual)
    .setItems(nomes.toArray(new String[0]),(d,qual)->{
     if(qual==0){File f=new File(pastaAtual);pastas(f.getParent()==null?"":f.getParent());return;}
     JSONObject it=objs.get(qual);String cam=it.optString("caminho");
     if(it.optBoolean("pasta"))pastas(cam);
     else enviar("abrir",o->o.put("caminho",cam));})
    .setNeutralButton("Nova pasta",(d,w)->novaPasta())
    .setNegativeButton("Fechar",null).show());
  }catch(Exception ignored){}}).start();}
 private void novaPasta(){EditText e=new EditText(this);e.setHint("nome da pasta");
  new AlertDialog.Builder(this).setTitle("Nova pasta no computador").setView(e)
   .setPositiveButton("Criar",(d,w)->enviar("arquivo_op",o->{o.put("op","criar_pasta");o.put("caminho",pastaAtual);o.put("nome",e.getText().toString());}))
   .setNegativeButton("Cancelar",null).show();}
 private void texto(){EditText e=new EditText(this);e.setHint("texto pra digitar no computador");
  new AlertDialog.Builder(this).setTitle("⌨ Digitar no computador").setView(e)
   .setPositiveButton("Enviar",(d,w)->enviar("tecla",o->o.put("texto",e.getText().toString())))
   .setNegativeButton("Cancelar",null).show();}
 @Override protected void onDestroy(){aberto=false;if(aberta==this)aberta=null;super.onDestroy();}
}
