#!/bin/bash
# Compila a atualização V160 (tiles com logo/forma de cada IA, camera do K-O.R, configuracoes proprias, gestos CG, K-EDITOR papel cor/imagem) — V159 (botoes nativos de cada IA no menu de cima + criacoes dentro de cada botao; sem flash) (sem funcao de flash: excluida de todos os lugares) (widget Kai no PC + configurações KORVIL/Kai no PC, index unico canonico, botoes CEL/PC, senha uma vez pra sempre) do KORVIL (escuta do nome "Kai" corrigida, botão do menu chamando o Kai, Kai assistente principal no lugar do atual, acesso especial completo, categoria produtividade sem resto de loja/K.L) sem Gradle, só com JDK + Android build-tools/platform.
# Mesmo pacote br.com.korvil.kl.telinha. A partir da v18, a assinatura é a
# NOVA chave permanente KORVIL (clone seguro em todas as contas dele;
# impressão digital pública em versoes/atualizacao.json). Migração única:
# quem tem a v17 (chave antiga) desinstala uma vez e instala a v18;
# da v18 em diante toda versão atualiza por cima, sem desinstalar.
# ATENÇÃO: assine sempre com o clone da MESMA chave nova (KEYSTORE=...),
# senão o Android recusa a atualização por cima.
# Uso: JAVA_HOME=... ANDROID_HOME=... bash compilar.sh
# A chave de assinatura fica fora do repositório, em local privado de cada
# conta dele. Nunca publique a chave nem a senha; só a impressão digital.
set -euo pipefail
cd "$(dirname "$0")"
JAVA_HOME="${JAVA_HOME:-$HOME/workspace/tools/android-build/jdk}"
ANDROID_HOME="${ANDROID_HOME:-$HOME/workspace/tools/android-build/sdk}"
BT="$ANDROID_HOME/build-tools/34.0.0"
ANDROID_JAR="$ANDROID_HOME/platforms/android-34/android.jar"
KEYSTORE="${KEYSTORE:-$HOME/workspace/private/korvil-assinatura/korvil-assinatura.keystore}"
KS_PASS="${KS_PASS:-}"
if [ -z "$KS_PASS" ] && [ -f "$HOME/workspace/private/korvil-assinatura/senha.keystore.txt" ]; then
  KS_PASS="$(cat "$HOME/workspace/private/korvil-assinatura/senha.keystore.txt")"
fi
KS_PASS="${KS_PASS:-android}"
SAIDA="${SAIDA:-../korvil-v217.apk}"
export JAVA_HOME ANDROID_HOME
export PATH="$JAVA_HOME/bin:$PATH"

# Ícone do Kai: no repositório fica em texto (icon-kai.webp.b64); gera os WEBPs se faltarem.
mkdir -p res/drawable res/drawable-nodpi res/mipmap-xxxhdpi res/mipmap-anydpi-v39 res/values
cat > res/values/styles.xml <<'XML'
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="AppTheme" parent="android:Theme.Material.NoActionBar">
        <item name="android:windowBackground">#050b14</item>
        <item name="android:statusBarColor">#050b14</item>
        <item name="android:navigationBarColor">#050b14</item>
    </style>
</resources>
XML
if [ ! -f res/drawable-nodpi/kai.webp ]; then
  base64 -d icon-kai.webp.b64 > res/drawable-nodpi/kai.webp
fi
if true; then
  base64 -d icon-korvil.webp.b64 > res/mipmap-xxxhdpi/ic_launcher.webp
  cp res/mipmap-xxxhdpi/ic_launcher.webp res/mipmap-xxxhdpi/ic_launcher_round.webp
fi

cat > res/drawable/banner_tv.xml <<'XML'
<?xml version="1.0" encoding="utf-8"?>
<!-- V167: banner da TV box (Leanback), logo KORVIL sobre fundo escuro -->
<layer-list xmlns:android="http://schemas.android.com/apk/res/android">
    <item><shape android:shape="rectangle"><solid android:color="#050b14"/></shape></item>
    <item android:gravity="center" android:width="180dp" android:height="180dp"
        android:drawable="@drawable/ic_frente"/>
</layer-list>
XML
base64 -d icon-frente.webp.b64 > res/drawable-nodpi/ic_frente.webp
base64 -d icon-corvo.webp.b64 > res/drawable-nodpi/kai_corvo.webp
cat > res/values/cores.xml <<'XML'
<?xml version="1.0" encoding="utf-8"?>
<resources><color name="ic_fundo">#000000</color></resources>
XML
for nome in ic_launcher ic_launcher_round; do
cat > res/mipmap-anydpi-v39/$nome.xml <<'XML'
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_fundo"/>
    <foreground android:drawable="@drawable/ic_frente"/>
</adaptive-icon>
XML
done
rm -rf build && mkdir -p build/res build/classes build/dex
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/sem-dex.apk -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml -A assets build/res.zip \
  --java build/gen --version-code 217 --version-name "21.7-korvil" \
  --min-sdk-version 26 --target-sdk-version 34
find src build/gen -name '*.java' > build/fontes.txt
javac -encoding UTF-8 -source 8 -target 8 -classpath "$ANDROID_JAR" \
  -d build/classes @build/fontes.txt
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output build/dex \
  $(find build/classes -name '*.class')
cp build/sem-dex.apk build/com-dex.apk
(cd build/dex && zip -q ../com-dex.apk classes.dex)
"$BT/zipalign" -f 4 build/com-dex.apk build/alinhado.apk
if [ ! -f "$KEYSTORE" ]; then
  if [ "${GERAR_CHAVE_NOVA:-0}" = "1" ]; then
    # Só para teste local: chave nova NÃO atualiza por cima da v17.
    keytool -genkeypair -keystore "$KEYSTORE" -storetype PKCS12 -storepass "$KS_PASS" -keypass "$KS_PASS" \
      -alias korvil -keyalg RSA -keysize 4096 -validity 10000 \
      -dname "CN=KORVIL, O=KORVIL, C=BR"
  else
    echo "ERRO: chave permanente KORVIL não encontrada em $KEYSTORE" >&2
    echo "Sem o clone da MESMA chave, o Android recusa atualizar por cima." >&2
    echo "Aponte KEYSTORE= para o clone guardado fora do repositório." >&2
    exit 1
  fi
fi
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --out "$SAIDA" build/alinhado.apk
"$BT/apksigner" verify --verbose "$SAIDA"
"$BT/aapt2" dump badging "$SAIDA" | head -5 || true
ls -lh "$SAIDA"
sha256sum "$SAIDA"
echo "APK PRONTO: $SAIDA"
