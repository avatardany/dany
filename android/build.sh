#!/bin/sh
# Arma HG-Multiobras.apk sin Gradle. Requiere Java 11+ y, en ANDROID_SDK, las carpetas
# build-tools (aapt2, d8, zipalign, apksigner) y platform (android.jar):
#   BT=/ruta/build-tools/34.0.0 PLAT=/ruta/platforms/android-34 ./build.sh
set -e
cd "$(dirname "$0")"
: "${BT:?define BT con la carpeta de build-tools}" "${PLAT:?define PLAT con la carpeta de la plataforma}"
VERSION_CODE=${VERSION_CODE:-1}; VERSION_NAME=${VERSION_NAME:-1.0}
OUT=build; rm -rf "$OUT"; mkdir -p "$OUT/classes" "$OUT/gen" assets

# La página, con la librería de PDF empaquetada para que funcione sin internet.
{
  printf '<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover"><style>body{margin:0}[hidden]{display:none!important}</style></head><body>\n'
  sed -e 's#<link rel="stylesheet" href="https://fonts.googleapis.com[^>]*>#<style>@font-face{font-family:Montserrat;font-weight:500;src:url(montserrat-500.woff2)}@font-face{font-family:Montserrat;font-weight:600;src:url(montserrat-600.woff2)}@font-face{font-family:Montserrat;font-weight:800;src:url(montserrat-800.woff2)}</style>#' -e 's#https://cdnjs.cloudflare.com/ajax/libs/jspdf/2.5.1/jspdf.umd.min.js#jspdf.umd.min.js#' ../cotizador.html
  printf '</body></html>\n'
} > assets/index.html

"$BT/aapt2" compile --dir res -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$PLAT/android.jar" --manifest AndroidManifest.xml -A assets --java "$OUT/gen" \
  --min-sdk-version 29 --target-sdk-version 34 --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" "$OUT/res.zip"
javac -nowarn --release 11 -cp "$PLAT/android.jar" -d "$OUT/classes" $(find src "$OUT/gen" -name '*.java')
(cd "$OUT/classes" && zip -q -r ../classes.jar .)
"$BT/d8" --release --lib "$PLAT/android.jar" --min-api 29 --output "$OUT" "$OUT/classes.jar"
(cd "$OUT" && zip -q -j base.apk classes.dex)
"$BT/zipalign" -f -p 4 "$OUT/base.apk" "$OUT/aligned.apk"
"$BT/apksigner" sign --ks firma.keystore --ks-pass pass:android --key-pass pass:android --out HG-Multiobras.apk "$OUT/aligned.apk"
rm -f HG-Multiobras.apk.idsig
echo "Listo: android/HG-Multiobras.apk"
