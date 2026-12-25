package br.com.korvil.kl.telinha;
import android.app.*;import android.graphics.*;import android.os.*;import android.view.*;import android.widget.*;
import org.json.*;
import java.io.*;import java.util.*;
/** V77 espelho nativo real: tela do computador ao vivo aqui, tocar/arrastar
 * mexe no PC de verdade (mouse), pastas do PC navegaveis e abrindo la,
 * teclado manda texto/teclas. Online no mesmo Wi-Fi atualiza sozinho;
 * caiu, tenta reconectar sozinho. Controlinho 📱💻 sempre no topo. */
public class EspelhoActivity extends Activity{
 private ImageView tela;private TextView status;private volatile boolean aberto=true;
 private float downX,downY;private long downT;private String pastaAtual="";
 private final Handler h=new Handler(Looper.getMainLooper());
 @Override protected void onCreate(Bundle b){super.onCreate(b);
  LinearLayout raiz=new LinearLayout(this);raiz.setOrientation(LinearLayout.VERTICAL);
  raiz.setBackgroundColor(0xFF050B14);
  LinearLayout topo=new LinearLayout(this);topo.setGravity(Gravity.CENTER_VERTICAL);
  topo.setPadding(16,10,16,10);
  TextView titulo=new TextView(this);titulo.setText("💻 Computador espelhado  V77");
  titulo.setTextColor(0xFF00E5FF);titulo.setTextSize(17);
  topo.addView(titulo,new LinearLayout.LayoutParams(0,-2,1));
  Button cel=new Button(this);cel.setText("📱");cel.setOnClickListener(v->finish());
  Button pc=new Button(this);pc.setText("💻");pc.setOnClickListener(v->status.setText("💻 espelhando o computador — tocar aqui mexe la"));
  topo.addView(cel);topo.addView(pc);raiz.addView(topo);
  status=new TextView(this);status.setTextColor(0xFFE8F4FF);status.setPadding(16,4,16,4);
  status.setText("Conectando no computador (mesmo Wi-Fi, pareado uma vez)...");
  raiz.addView(status);
  tela=new ImageView(this);tela.setScaleType(ImageView.ScaleType.FIT_CENTER);
  tela.setBackgroundColor(0xFF000000);
  raiz.addView(tela,new LinearLayout.LayoutParams(-1,0,1));
  tela.setOnTouchListener((v,ev)->{float x=ev.getX()/Math.max(1,v.getWidth()),y=ev.getY()/Math.max(1,v.getHeight());
   if(ev.getAction()==MotionEvent.ACTION_DOWN){downX=x;downY=y;downT=System.currentTimeMillis();}
   else if(ev.getAction()==MotionEvent.ACTION_UP){
    float dx=x-downX,dy=y-downY;long dt=System.currentTimeMillis()-downT;
    if(Math.abs(dx)>0.04||Math.abs(dy)>0.04)enviar("toque",o->{o.put("acao","arrastar");o.put("x",downX);o.put("y",downY);o.put("x2",x);o.put("y2",y);});
    else if(dt>550)enviar("toque",o->{o.put("acao","direito");o.put("x",x);o.put("y",y);});
    else enviar("toque",o->{o.put("acao","clique");o.put("x",x);o.put("y",y);});}
   return true;});
  LinearLayout botoes=new LinearLayout(this);botoes.setGravity(Gravity.CENTER);
  botoes.addView(botao("📁 Pastas",v->pastas(pastaAtual)));
  botoes.addView(botao("⌨ Texto",v->texto()));
  botoes.addView(botao("↵ Enter",v->enviar("tecla",o->o.put("tecla","enter"))));
  botoes.addView(botao("⌫",v->enviar("tecla",o->o.put("tecla","backspace"))));
  botoes.addView(botao("Esc",v->enviar("tecla",o->o.put("tecla","esc"))));
  botoes.addView(botao("🖱 Rolar",v->enviar("toque",o->{o.put("acao","rolar");o.put("delta",-5);})));
  raiz.addView(botoes);
  setContentView(raiz);
  Automacoes.prefs(this).edit().putBoolean("modo_computador_v75",true).apply();
  MeshKai.ligar(this);ciclo();}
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
    h.post(()->{tela.setImageBitmap(bmp);status.setText("💻 ao vivo — tocar/arrastar mexe no computador de verdade");});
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
 @Override protected void onDestroy(){aberto=false;super.onDestroy();}
}
