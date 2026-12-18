set -eu
SOURCE=$PWD
mkdir -p ../deps
cd ../deps
fetch(){ test -s "$2" || curl -fsSL --retry 3 "$1" -o "$2"; }
for i in build-tools_r35_linux platform-35_r02; do
 fetch https://dl.google.com/android/repository/$i.zip $i.zip
done
for path in org/jetbrains/kotlin/kotlin-{compiler,stdlib,script-runtime}/1.9.24 org/jetbrains/kotlin/kotlin-reflect/1.6.10 org/jetbrains/intellij/deps/trove4j/1.0.20200330 org/jetbrains/annotations/13.0 org/json/json/20240303; do
 v=${path##*/}; p=${path%/*}; n=${p##*/}
 fetch https://repo.maven.apache.org/maven2/$path/$n-$v.jar $n.jar
done
sha256sum -c "$SOURCE/dependencies.sha256"
for zip in *.zip; do unzip -qo "$zip"; done
