package android.provider
import android.content.ContentResolver
import android.net.Uri
import java.io.File
object DocumentsContract {
    object Document{
        const val MIME_TYPE_DIR="dir"
        const val COLUMN_DOCUMENT_ID="id"
        const val COLUMN_DISPLAY_NAME="name"
        const val COLUMN_MIME_TYPE="type"
        const val COLUMN_SIZE="size"
    }
    fun getDocumentId(u:Uri)=u.path
    fun getTreeDocumentId(u:Uri)=u.path
    fun buildChildDocumentsUriUsingTree(u:Uri,id:String)=Uri(id)
    fun buildDocumentUriUsingTree(u:Uri,id:String)=Uri(id)
    fun createDocument(c:ContentResolver,u:Uri,type:String,name:String):Uri{
        val f=File(u.path,name)
        check(if(type=="dir")f.mkdir() else f.createNewFile())
        return Uri(f.path)
    }
    fun deleteDocument(c:ContentResolver,u:Uri)=File(u.path).delete()
}
