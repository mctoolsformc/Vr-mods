package android.content
import android.net.Uri
import java.io.*
class Cursor(val list:List<File>):Closeable {
    var pos=-1
    fun moveToNext()=++pos<list.size
    fun getString(i:Int)=when(i){0->list[pos].path;1->list[pos].name;else->if(list[pos].isDirectory)"dir" else "file"}
    fun getLong(i:Int)=list[pos].length()
    override fun close(){}
}
class ContentResolver{
    fun query(u:Uri,c:Array<String>,a:String?,b:Array<String>?,d:String?)=Cursor(File(u.path).listFiles()!!.toList())
    fun openInputStream(u:Uri)=File(u.path).inputStream()
    fun openOutputStream(u:Uri,m:String)=File(u.path).outputStream()
}
