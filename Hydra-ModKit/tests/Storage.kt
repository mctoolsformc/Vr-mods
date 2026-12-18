import com.hydra.modkit.*
import java.io.File
fun main(){
    val dir=java.nio.file.Files.createTempDirectory("hydra").toFile()
    try{
        val root=File(dir,"data").apply{mkdir()}
        val t=Tree(android.content.ContentResolver(),android.net.Uri(root.path))
        val p=Pack(File("example.hydra.json").readText())
        t.enable(p)
        check(t.active(p))
        check(runCatching{t.enable(p)}.isFailure)
        val f=File(root,p.name)
        f.writeText("changed")
        check(runCatching{t.disable(p)}.isFailure&&f.readText()=="changed")
        f.writeBytes(p.data)
        t.disable(p)
        check(!f.exists())
        val nested=File(root,"sub").apply{mkdir()}
        val save=File(nested,"save.dat")
        val bytes=ByteArray(65432){it.toByte()}
        save.writeBytes(bytes)
        val snap=File(dir,"test.zip")
        t.backup(snap)
        nested.deleteRecursively()
        t.restore(snap)
        check(save.readBytes().contentEquals(bytes))
        save.writeText("overwritten")
        f.writeText("extra")
        t.restore(snap)
        check(save.readBytes().contentEquals(bytes)&&f.readText()=="extra")
        println("Storage adapter tests passed")
    }finally{dir.deleteRecursively()}
}
