package com.hydra.modkit
import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract as DC
import android.provider.DocumentsContract.Document as Doc
import java.io.*
import java.util.zip.*

data class Node(val uri:Uri,val name:String,val dir:Boolean,val size:Long)
class Tree(val cr:ContentResolver,val tree:Uri){
    val root:Uri=DC.buildDocumentUriUsingTree(tree,DC.getTreeDocumentId(tree))
    fun list(at:Uri=root):List<Node>{
        val u=DC.buildChildDocumentsUriUsingTree(tree,DC.getDocumentId(at))
        val cols=arrayOf(Doc.COLUMN_DOCUMENT_ID,Doc.COLUMN_DISPLAY_NAME,Doc.COLUMN_MIME_TYPE,Doc.COLUMN_SIZE)
        val result=mutableListOf<Node>()
        checkNotNull(cr.query(u,cols,null,null,null)){"Folder unavailable"}.use{
            while(it.moveToNext()){
                require(result.size<5000){"Folder too large"}
                result.add(Node(DC.buildDocumentUriUsingTree(tree,it.getString(0)),it.getString(1),it.getString(2)==Doc.MIME_TYPE_DIR,it.getLong(3)))
            }
        }
        return result.sortedBy{it.name}
    }
    fun find(name:String,at:Uri=root)=list(at).firstOrNull{it.name.equals(name,true)}
    fun input(u:Uri)=checkNotNull(cr.openInputStream(u))
    fun create(at:Uri,name:String,dir:Boolean=false):Uri{
        require(find(safe(name),at)==null){"Already exists: $name"}
        val mime=if(dir)Doc.MIME_TYPE_DIR else if(name.endsWith(".json"))"application/json" else "application/octet-stream"
        val u=checkNotNull(DC.createDocument(cr,at,mime,name))
        if(list(at).none{it.uri==u&&it.name==name}){
            DC.deleteDocument(cr,u)
            error("Provider changed filename")
        }
        return u
    }
    fun write(at:Uri,name:String,stream:InputStream,max:Long,existing:Uri?=null):Long{
        val u=existing?:create(at,name)
        try{
            return checkNotNull(cr.openOutputStream(u,"wt")).use{stream.transfer(it,max)}
        }catch(e:Exception){
            if(existing==null)runCatching{DC.deleteDocument(cr,u)}
            throw e
        }
    }
    fun enable(p:Pack){
        write(root,p.name,p.data.inputStream(),LIMIT.toLong())
        check(active(p)){"File verification failed"}
    }
    fun active(p:Pack):Boolean{
        val f=find(p.name)?:return false
        check(!f.dir && f.name==p.name && input(f.uri).bytes().contentEquals(p.data)){"Conflict with existing or changed file. Left untouched."}
        return true
    }
    fun disable(p:Pack){
        val u=find(p.name)?.uri?:error("Already absent")
        check(active(p)&&DC.deleteDocument(cr,u)){"Removal failed"}
    }
    fun backup(dest:File){
        var remaining=512L*1024*1024
        var count=0
        val tmp=File(dest.path+".part")
        try{
            ZipOutputStream(tmp.outputStream().buffered()).use{zip->
                fun walk(at:Uri,path:String,depth:Int){
                    require(depth<=24){"Too deeply nested"}
                    for(n in list(at)){
                        require(++count<=5000){"Too many entries"}
                        val key=path+safe(n.name)
                        if(n.dir)walk(n.uri,"$key/",depth+1)
                        else{
                            zip.putNextEntry(ZipEntry(key))
                            remaining-=input(n.uri).use{it.transfer(zip,remaining)}
                            zip.closeEntry()
                        }
                    }
                }
                walk(root,"",0)
            }
            check(tmp.renameTo(dest))
        }finally{tmp.delete()}
    }
    fun restore(src:File){
        var left=512L*1024*1024
        ZipFile(src).use{zip->
            for(entry in zip.entries().asSequence()){
                val parts=entry.name.split('/').map{safe(it)}
                var at=root
                for(part in parts.dropLast(1)){
                    val f=find(part,at)
                    require(f==null || f.dir && f.name==part){"Directory conflict"}
                    at=f?.uri?:create(at,part,true)
                }
                val name=parts.last()
                val f=find(name,at)
                require(f==null || !f.dir && f.name==name){"File conflict"}
                left-=zip.getInputStream(entry).use{write(at,name,it,left,f?.uri)}
            }
        }
    }
}
