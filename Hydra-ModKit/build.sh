set -eu
D=../deps
B=$D/android-15
A=$D/android-35/android.jar
OUT=Hydra-ModKit-Public-Beta.apk
mkdir -p obj
java -cp "$D/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -jvm-target 1.8 -classpath "$D/kotlin-stdlib.jar:$A" src/*.kt Test.kt -d obj/test.jar
java -cp "obj/test.jar:$D/json.jar:$D/kotlin-stdlib.jar" TestKt
java -cp "$D/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -nowarn -no-stdlib -no-reflect -jvm-target 1.8 -classpath "$D/kotlin-stdlib.jar:$D/json.jar" src/Core.kt src/Tree.kt tests/*.kt -d obj/storage.jar
java -cp "obj/storage.jar:$D/json.jar:$D/kotlin-stdlib.jar" StorageKt
cp obj/test.jar obj/app.jar
zip -qd obj/app.jar 'TestKt*.class'
$B/aapt2 compile --dir res -o obj/res.zip
$B/aapt2 link -o obj/base.apk -I "$A" --manifest AndroidManifest.xml obj/res.zip
$B/d8 --release --min-api 29 --lib "$A" --output obj obj/app.jar "$D/kotlin-stdlib.jar"
zip -qj obj/base.apk obj/classes.dex
$B/zipalign -f 4 obj/base.apk obj/aligned.apk
$B/apksigner sign --ks ../hydra.p12 --ks-pass env:STORE_PASS --out "$OUT" obj/aligned.apk
$B/apksigner verify --verbose --print-certs "$OUT"
sha256sum "$OUT" > "$OUT.sha256"
