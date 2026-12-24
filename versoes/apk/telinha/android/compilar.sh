#!/bin/bash
# Compila a atualização v17 do KORVIL (chaves das APIs pelo chat do Kai, Kai falando por voz com bip, flash por voz, Kai assistente primário) sem Gradle, só com JDK + Android build-tools/platform.
# Mesmo pacote br.com.korvil.kl.telinha: instala por cima do app já configurado, sem desinstalar.
# ATENÇÃO: assine com a MESMA chave da v1 (KEYSTORE=...), senão o Android recusa a atualização.
# Uso: JAVA_HOME=... ANDROID_HOME=... bash compilar.sh
# A chave de assinatura é de TESTE, gerada localmente fora do repositório. Nunca publique a chave.
set -euo pipefail
cd "$(dirname "$0")"
JAVA_HOME="${JAVA_HOME:-$HOME/workspace/tools/android-build/jdk}"
ANDROID_HOME="${ANDROID_HOME:-$HOME/workspace/tools/android-build/sdk}"
BT="$ANDROID_HOME/build-tools/34.0.0"
ANDROID_JAR="$ANDROID_HOME/platforms/android-34/android.jar"
KEYSTORE="${KEYSTORE:-$HOME/.korvil-kl-telinha-teste.keystore}"
SAIDA="${SAIDA:-../korvil-v17.apk}"
export JAVA_HOME ANDROID_HOME
export PATH="$JAVA_HOME/bin:$PATH"

# Ícone do Kai: no repositório fica em texto (icon-kai.webp.b64); gera os WEBPs se faltarem.
mkdir -p res/drawable-nodpi res/mipmap-xxxhdpi res/mipmap-anydpi-v26 res/values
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

base64 -d icon-frente.webp.b64 > res/drawable-nodpi/ic_frente.webp
base64 -d icon-corvo.webp.b64 > res/drawable-nodpi/kai_corvo.webp
cat > res/values/cores.xml <<'XML'
<?xml version="1.0" encoding="utf-8"?>
<resources><color name="ic_fundo">#000000</color></resources>
XML
for nome in ic_launcher ic_launcher_round; do
cat > res/mipmap-anydpi-v26/$nome.xml <<'XML'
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
  --manifest AndroidManifest.xml build/res.zip \
  --java build/gen --version-code 17 --version-name "2.6-korvil" \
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
  keytool -genkeypair -keystore "$KEYSTORE" -storepass android -keypass android \
    -alias teste -keyalg RSA -keysize 2048 -validity 3650 \
    -dname "CN=KORVIL K.L Telinha Teste, O=KORVIL, C=BR"
fi
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android \
  --out "$SAIDA" build/alinhado.apk
"$BT/apksigner" verify --verbose "$SAIDA"
"$BT/aapt2" dump badging "$SAIDA" | head -5 || true
ls -lh "$SAIDA"
sha256sum "$SAIDA"
echo "APK PRONTO: $SAIDA"
