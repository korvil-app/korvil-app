package br.com.korvil.kl.telinha;
import android.accounts.AccountManager;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.*;
/** V72 Contas interligadas salvas: mostra Kai, Sistema K, KORVIL,
 * K-TP e as outras contas do dono, com creditos de cada uma.
 * Adicionar outra direto pelo Kai: login Google = escolher o
 * e-mail ja logado no aparelho na tela oficial do Android e salvar
 * so nome/e-mail aqui. Senha nunca e pedida, vista ou guardada. */
public class ContasActivity extends Activity{
 private LinearLayout lista;
 @Override protected void onCreate(Bundle b){super.onCreate(b);
  ScrollView rol=new ScrollView(this);rol.setBackgroundColor(0xFF050B14);
  LinearLayout raiz=new LinearLayout(this);raiz.setOrientation(LinearLayout.VERTICAL);
  raiz.setPadding(36,36,36,36);rol.addView(raiz);
  TextView titulo=new TextView(this);
  titulo.setText("⚡ Contas interligadas KORVIL");
  titulo.setTextColor(0xFF00E5FF);titulo.setTextSize(24);raiz.addView(titulo);
  TextView sub=new TextView(this);
  sub.setText("Contas salvas do site, todas interligadas entre si só pelo Kai, automático, sem configurar individual. Permissão uma vez no Kai, salva pra sempre. Aos 80% o aviso fica destacado e a troca só acontece com tua confirmação — nunca sozinho.");
  sub.setTextColor(Color.WHITE);sub.setTextSize(15);raiz.addView(sub);
  lista=new LinearLayout(this);lista.setOrientation(LinearLayout.VERTICAL);
  raiz.addView(lista);
  Button google=new Button(this);
  google.setText("➕ Adicionar conta Google — escolher e-mail");
  google.setOnClickListener(v->escolherEmailGoogle());
  raiz.addView(google);
  Button outra=new Button(this);
  outra.setText("➕ Adicionar outra conta pelo nome");
  outra.setOnClickListener(v->adicionarPeloNome());
  raiz.addView(outra);
  setContentView(rol);
  mostrar();
  if(getIntent()!=null&&getIntent().getBooleanExtra("google",false))escolherEmailGoogle();
 }
 private void mostrar(){lista.removeAllViews();
  for(String linha:CreditosContas.linhas(this).split("\n")){
   String[] q=linha.split("\\|",-1);if(q.length<3)continue;
   int pct;try{pct=Integer.parseInt(q[1]);}catch(Exception e){pct=-1;}
   TextView t=new TextView(this);
   t.setText((pct>=80?"⚠️⚠️ ":"• ")+q[0]
    +(q.length>3&&!q[3].isEmpty()?"\n   "+q[3]:"")
    +"\n   Créditos: "+(pct<0?"sem registro ainda":pct+"%")
    +("troca_confirmada".equals(q[2])?" — troca confirmada por você":""));
   t.setTextColor(pct>=80?0xFFFFC400:Color.WHITE);t.setTextSize(17);
   t.setPadding(18,18,18,18);
   t.setBackgroundColor(0xFF0B1626);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
    ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
   lp.setMargins(0,12,0,0);t.setLayoutParams(lp);lista.addView(t);}}
 private void escolherEmailGoogle(){
  try{Intent i=AccountManager.newChooseAccountIntent(null,null,
    new String[]{"com.google"},null,null,null,null);
   startActivityForResult(i,72);
  }catch(Exception e){
   Toast.makeText(this,"Não abriu o escolher e-mail Google neste aparelho.",Toast.LENGTH_LONG).show();}}
 private void adicionarPeloNome(){
  final EditText campo=new EditText(this);campo.setHint("Nome da conta nova");
  new android.app.AlertDialog.Builder(this)
   .setTitle("Adicionar conta interligada").setView(campo)
   .setPositiveButton("Salvar",(d,w)->{
    String nome=campo.getText().toString().trim();
    if(nome.length()>=2){CreditosContas.salvarConta(this,nome,"");mostrar();
     Toast.makeText(this,"Conta "+nome+" salva e interligada.",Toast.LENGTH_LONG).show();}})
   .setNegativeButton("Cancelar",null).show();}
 @Override protected void onActivityResult(int req,int res,Intent dados){
  super.onActivityResult(req,res,dados);
  if(req==72&&res==RESULT_OK&&dados!=null){
   String email=dados.getStringExtra(AccountManager.KEY_ACCOUNT_NAME);
   if(email!=null&&email.contains("@")){
    CreditosContas.salvarContaGoogle(this,email);mostrar();
    Toast.makeText(this,"Conta Google salva e interligada: "+email,Toast.LENGTH_LONG).show();
    return;}}
  if(req==72)Toast.makeText(this,"Nenhum e-mail escolhido; nada foi salvo.",Toast.LENGTH_LONG).show();}
}
