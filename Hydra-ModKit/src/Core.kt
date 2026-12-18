package com.hydra.modkit
import org.json.JSONObject
import java.io.*

const val LIMIT = 120000
fun InputStream.transfer(out:OutputStream,max:Long):Long {
    val b=ByteArray(32768)
    var total=0L
    while(true){
        val n=read(b)
        if(n<0)return total
        total+=n
        require(total<=max){"Size limit exceeded"}
        out.write(b,0,n)
    }
}
fun InputStream.bytes(max:Int=LIMIT):ByteArray = use { input ->
    ByteArrayOutputStream().also{input.transfer(it,max.toLong())}.toByteArray()
}
fun safe(s:String):String {
    require(s.isNotBlank() && s!="." && s!=".." && s.none{it=='/'||it.code==92||it.code<32}){"Unsafe filename"}
    return s
}
class Pack(text:String) {
    val json=try{JSONObject(text)}catch(e:StackOverflowError){error("Package nesting too deep")}
    val id=json.getString("id")
    val target=json.getString("target")
    val low=json.getLong("minCode")
    val high=json.getLong("maxCode")
    val data=try{json.getJSONObject("payload").toString().toByteArray()}catch(e:StackOverflowError){error("Payload nesting too deep")}
    val name="$id.json"
    init {
        require(json.getString("format")=="hydra-1"){"Expected hydra-1"}
        require(id.matches(Regex("[a-z0-9][a-z0-9_-]{0,63}"))){"Bad mod ID"}
        require(target.matches(Regex("[A-Za-z][A-Za-z0-9_]*(?:[.][A-Za-z][A-Za-z0-9_]*)+"))){"Invalid package"}
        require(low>=0 && high>=low){"Invalid version interval"}
        require(text.toByteArray().size<=LIMIT && data.size<=LIMIT){"Package too large"}
    }
    fun accepts(pkg:String,code:Long)=target==pkg && code in low..high
}
fun newer(tag:String):Boolean {
    val m=Regex("v([0-9]+)[.]([0-9]+)[.]([0-9]+)(-beta)?").matchEntire(tag)?:return false
    val (a,b,c,d)=m.destructured
    return a.toInt()>1 || a.toInt()==1 && (b.toInt()>0 || c.toInt()>0 || d=="")
}
