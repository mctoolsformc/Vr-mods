import com.hydra.modkit.*
import java.io.File
fun main(){
 val s=File("example.hydra.json").readText()
 val p=Pack(s)
 check(p.accepts(p.target,1)&&p.accepts(p.target,100)&&!p.accepts(p.target,101)&&!p.accepts("wrong",2))
 check(p.name=="palette.json"&&String(p.data).contains("#A678FF"))
 for(bad in listOf("../x","Abc","a/b",""))check(runCatching{Pack(s.replace("palette",bad))}.isFailure)
 for(bad in listOf("..","a/b","",".","a\\b"))check(runCatching{safe(bad)}.isFailure)
 check(runCatching{Pack(s.replace("hydra-1","bad"))}.isFailure)
 check(runCatching{Pack(s.replace("100","0"))}.isFailure)
 check(runCatching{ByteArray(100).inputStream().bytes(99)}.isFailure)
 check(ByteArray(100).inputStream().bytes(100).size==100)
 check(newer("v1.0.1-beta")&&newer("v1.0.0")&&!newer("v1.0.0-beta")&&!newer("v0.9.0"))
 println("Core checks passed")
}
