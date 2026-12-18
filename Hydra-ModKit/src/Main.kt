package com.hydra.modkit
import android.app.*
import android.content.*
import android.content.pm.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import org.json.*
import java.io.*
import java.net.*
import java.util.concurrent.Executors

private val worker=Executors.newSingleThreadExecutor()
const val REPO="mctoolsformc/Vr-mods"
fun Context.record(s:String){
    val p=getSharedPreferences("kit",0)
    p.edit().putString("log",("${java.util.Date()}   $s\n"+p.getString("log","")).take(12000)).apply()
}
@Suppress("DEPRECATION")
class Main:Activity(){
    val prefs by lazy{getSharedPreferences("kit",0)}
    fun pref(k:String)=prefs.getString(k,"")?:""
    fun save(k:String,v:String){prefs.edit().putString(k,v).apply()}
    val folder get()=pref("tree")
    val vault get()=File(filesDir,"mods").apply{mkdirs()}
    fun tree():Tree{
        check(folder.isNotEmpty()){"Select a game folder in Files first"}
        return Tree(contentResolver,Uri.parse(folder))
    }
    lateinit var body:LinearLayout
    lateinit var scroller:ScrollView
    lateinit var status:TextView
    val pages=listOf("Mods","Games","Files","Editor","GitHub","Backups","APKs","Device","Console")
    var page="Mods"
    var epoch=0
    var draft=""
    var editor:EditText?=null
    var saving=""
    val stack=mutableListOf<Uri>()
    val purple=0xFFC5A7FF.toInt()
    fun dp(n:Int)=(resources.displayMetrics.density*n).toInt()
    fun panel(color:Int)=GradientDrawable().apply{setColor(color);cornerRadius=dp(13).toFloat()}
    fun add(v:View,parent:LinearLayout=body){
        parent.addView(v,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(8)})
    }
    fun label(s:String,size:Int=18,parent:LinearLayout=body,color:Int=Color.WHITE)=TextView(this).apply{
        text=s;textSize=size.toFloat();setTextColor(color);setPadding(dp(6),dp(5),dp(6),dp(5))
        if(size>20)setTypeface(null,Typeface.BOLD)
        add(this,parent)
    }
    fun action(s:String,parent:LinearLayout=body,accent:Boolean=false,f:()->Unit){
        add(Button(this).apply{
            text=s;textSize=18f;isAllCaps=false;minimumHeight=dp(56)
            background=panel(if(accent)0xFF6336BB.toInt() else 0xFF211E2C.toInt())
            setTextColor(Color.WHITE)
            setOnHoverListener{v,e->v.alpha=if(e.action==MotionEvent.ACTION_HOVER_EXIT)1f else .78f;false}
            setOnClickListener{guard(f)}
        },parent)
    }
    fun field(s:String,h:String,multi:Boolean=false)=EditText(this).apply{
        hint=h;setText(s);textSize=17f;setTextColor(Color.WHITE);setHintTextColor(0xFFACA2BA.toInt())
        setSingleLine(!multi);if(multi){minLines=9;typeface=Typeface.MONOSPACE}
        add(this)
    }
    fun note(s:String){record(s);status.text=s}
    fun guard(f:()->Unit){try{f()}catch(t:Exception){note("Error • "+(t.message?:t.javaClass.simpleName))}}
    fun confirm(s:String,f:()->Unit){
        AlertDialog.Builder(this).setMessage(s).setNegativeButton("Cancel",null)
            .setPositiveButton("Continue"){_,_->guard(f)}.show()
    }
    fun <T> job(msg:String,work:()->T,done:(T)->Unit){
        val token=epoch
        if(msg.isNotEmpty())status.text=msg
        worker.execute{
            val r=runCatching{work()}
            runOnUiThread{
                if(!isDestroyed&&!isFinishing)guard{
                    r.fold({
                        if(msg.isNotEmpty())note("Completed • $msg")
                        if(epoch==token)done(it)
                    },{note("Error • "+(it.message?:it.javaClass.simpleName))})
                }
            }
        }
    }
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        val row=LinearLayout(this).apply{setBackgroundColor(0xFF0D0C11.toInt());fitsSystemWindows=true}
        val nav=LinearLayout(this).apply{orientation=1;setPadding(dp(10),dp(16),dp(10),0)}
        row.addView(ScrollView(this).apply{addView(nav);setBackgroundColor(0xFF15131D.toInt())},dp(if(resources.configuration.screenWidthDp<540)114 else 176),-1)
        label("HYDRA",23,nav,purple)
        label("MODKIT   /   β1",13,nav)
        pages.forEach{s->action(s,nav){show(s)}}
        val right=LinearLayout(this).apply{orientation=1;setPadding(dp(16),dp(12),dp(16),dp(6))}
        row.addView(right,LinearLayout.LayoutParams(0,-1,1f))
        body=LinearLayout(this).apply{orientation=1}
        scroller=ScrollView(this).apply{addView(body)}
        right.addView(scroller,LinearLayout.LayoutParams(-1,0,1f))
        status=label(pref("update").ifBlank{"1.0.0-beta  •  Ready"},15,right,purple).apply{maxLines=3}
        setContentView(row)
        draft=b?.getString("draft")?:pref("draft")
        saving=pref("saving")
        show(b?.getString("page")?:"Mods")
        if(System.currentTimeMillis()-prefs.getLong("last",0)>86400000L)updates()
    }
    override fun onSaveInstanceState(b:Bundle){
        super.onSaveInstanceState(b)
        b.putString("draft",editor?.text?.toString()?:draft);b.putString("page",page)
    }
    override fun onPause(){
        editor?.let{save("draft",it.text.toString().take(120000))}
        super.onPause()
    }
    fun show(name:String=page)=guard{
        editor?.let{draft=it.text.toString()};editor=null
        page=name;epoch++;body.removeAllViews();scroller.scrollTo(0,0)
        body.alpha=.35f;body.animate().alpha(1f).setDuration(180).start()
        label(name,31,color=purple)
        when(name){
            "Mods"->mods()
            "Files"->files()
            "Games"->games()
            "Backups"->backups()
            "Editor"->edit()
            "GitHub"->github()
            "APKs"->apks()
            "Device"->device()
            "Console"->console()
        }
    }
    fun choose(code:Int){
        startActivityForResult(Intent(if(code==1)Intent.ACTION_OPEN_DOCUMENT_TREE else Intent.ACTION_OPEN_DOCUMENT).apply{
            if(code!=1){type="*/*";addCategory(Intent.CATEGORY_OPENABLE)}
            addFlags(67)
        },code)
    }
    override fun onActivityResult(code:Int,result:Int,data:Intent?){
        super.onActivityResult(code,result,data)
        if(result!=RESULT_OK)return
        val u=data?.data?:return
        guard{
            when(code){
                1->{
                    contentResolver.takePersistableUriPermission(u,data.flags and 3)
                    save("tree",u.toString());stack.clear();show("Files")
                }
                2->readMod(u)
                3->stage(u)
                4->{
                    val bytes=saving.toByteArray()
                    job("Export",{checkNotNull(contentResolver.openOutputStream(u,"wt")).use{it.write(bytes)}}){save("saving","")}
                }
            }
        }
    }
    fun readMod(u:Uri)=job("Read package",{String(checkNotNull(contentResolver.openInputStream(u)).bytes()).also{Pack(it)}}){openEditor(it)}
    fun openEditor(s:String){editor=null;draft=s;show("Editor")}
    fun version(pkg:String)=packageManager.getPackageInfo(pkg,0).longVersionCode
    fun checkPack(p:Pack){
        val v=try{version(p.target)}catch(e:PackageManager.NameNotFoundException){error("Target absent or hidden by firmware")}
        require(p.accepts(p.target,v)){"Build $v outside ${p.low}–${p.high}"}
    }
    fun edit(){
        label("Hydra 1   /   Only the payload is deployed as <id>.json. Use a game-approved schema.",16)
        val box=field(draft.ifBlank{JSONObject().put("format","hydra-1").put("id","palette").put("target",pref("target").ifBlank{"org.example.game"}).put("minCode",1).put("maxCode",2147483647).put("payload",JSONObject().put("accent","#A678FF")).toString(2)},"Package",true)
        editor=box
        box.filters=arrayOf(android.text.InputFilter.LengthFilter(LIMIT));box.isSaveEnabled=false
        fun parse():Pack{
            val s=box.text.toString()
            require(s.length<=120000)
            return Pack(s)
        }
        action("Check compatibility"){val p=parse();checkPack(p);note("Package and build match • confirm folder and schema manually")}
        action("Save to Mods",accent=true){
            val p=parse()
            val file=File(vault,p.target+"_"+p.id+".hydra.json")
            require(!file.exists()){"ID in use. Uninstall old copy first or change ID."}
            file.writeText(box.text.toString());show("Mods")
        }
        action("Export package"){
            val p=parse();saving=box.text.toString();save("saving",saving)
            startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").putExtra(Intent.EXTRA_TITLE,p.id+".hydra.json"),4)
        }
        action("New package"){confirm("Discard this draft?"){openEditor("")}}
    }
    fun mods(){
        action("Import .hydra.json",accent=true){choose(2)}
        action("Choose mod folder"){choose(1)}
        label(if(folder=="")"No folder selected" else Uri.decode(folder),15,color=purple)
        val entries=vault.listFiles().orEmpty()
        if(entries.isEmpty())label("No saved packages. Import a file or create one in Editor. Save it here, then enable it in the game's approved folder.")
        entries.forEach{file->guard{
            val text=file.readText()
            val p=Pack(text)
            val key="active/"+file.name
            val dest=pref(key)
            label(p.id,24)
            label("${p.target}  •  builds ${p.low}–${p.high}",16)
            if(dest!="")label("Installed to "+Uri.decode(dest),15,color=purple)
            action("Edit copy"){openEditor(text)}
            if(dest==""){
                action("Install & enable",accent=true){
                    val tree=tree()
                    checkPack(p)
                    confirm("Write ${p.name} to ${Uri.decode(tree.tree.toString())}? Confirm this is the approved directory for ${p.target}. Close the game first."){
                        job("Enable ${p.id}",{
                            check(file.exists()&&pref(key)=="")
                            tree.enable(p);save(key,tree.tree.toString())
                        }){show()}
                    }
                }
            }else{
                action("Verify installation"){
                    job("Verify",{Tree(contentResolver,Uri.parse(dest)).active(p)}){note(if(it)"Payload matches" else "Missing file")}
                }
                action("Disable"){
                    job("Disable",{
                        val t=Tree(contentResolver,Uri.parse(dest))
                        if(t.active(p))t.disable(p)
                        save(key,"")
                    }){show()}
                }
            }
            action("Uninstall"){
                confirm("Remove the saved package and any matching installed payload?"){
                    job("Uninstall",{
                        if(dest!=""){
                            val t=Tree(contentResolver,Uri.parse(dest))
                            if(t.active(p))t.disable(p)
                        }
                        check(file.delete());save(key,"")
                    }){show()}
                }
            }
        }}
    }
    fun games(){
        label("Visible games and VR apps first. Select a target for a new draft. Android may hide titles or classify them as apps.",16)
        job("Scan apps",{
            listOf(Intent.CATEGORY_LAUNCHER,"com.oculus.intent.category.VR").flatMap{cat->
                packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(cat),0).map{
                    val a=it.activityInfo.applicationInfo
                    Triple(a.packageName,a.loadLabel(packageManager).toString(),cat!=Intent.CATEGORY_LAUNCHER||a.category==ApplicationInfo.CATEGORY_GAME)
                }
            }.sortedByDescending{it.third}.distinctBy{it.first}
        }){apps->
            label("${apps.size} visible")
            apps.forEach{(pkg,title,game)->
                action((if(game)"Game / VR   •   " else "")+title+"\n"+pkg){
                    val v=version(pkg)
                    confirm("Build $v. Replace editor draft with a template for $title?"){
                        save("target",pkg);openEditor("")
                    }
                }
            }
        }
    }
    fun files(){
        action("Select accessible folder",accent=true){choose(1)}
        if(folder=="")return
        val t=tree()
        val at=stack.lastOrNull()?:t.root
        label(Uri.decode(at.toString()),15)
        if(stack.isNotEmpty())action("Up one folder"){stack.removeAt(stack.lastIndex);show()}
        job("List files",{t.list(at)}){list->
            if(list.isEmpty())label("Empty folder")
            fun batch(start:Int){
                list.drop(start).take(60).forEach{n->
                    action(if(n.dir)"▸   "+n.name else "${n.name}    •    ${n.size} B"){
                        when{
                            n.dir->{stack.add(n.uri);show()}
                            n.name.endsWith(".hydra.json")->readMod(n.uri)
                            n.name.endsWith(".apk")->stage(n.uri)
                            else->job("Preview",{t.input(n.uri).use{val b=ByteArray(8192);String(b,0,it.read(b).coerceAtLeast(0))}}){
                                AlertDialog.Builder(this).setTitle(n.name).setMessage(it).setPositiveButton("Close",null).show()
                            }
                        }
                    }
                }
                if(list.size>start+60)action("Show more"){body.removeViewAt(body.childCount-1);batch(start+60)}
            }
            batch(0)
        }
    }
    fun backups(){
        if(folder==""){action("Choose data folder"){choose(1)};return}
        val t=tree()
        label("Selected tree • "+Uri.decode(folder),16)
        label("Private snapshots • 512 MiB limit. Close the game. Uninstalling Hydra deletes these backups.",16)
        val dir=File(filesDir,"backups/"+java.util.UUID.nameUUIDFromBytes(folder.toByteArray())).apply{mkdirs()}
        fun snapshot()=t.backup(File(dir,"${System.currentTimeMillis()}.zip"))
        action("Back up folder",accent=true){job("Backup",{snapshot()}){show()}}
        dir.listFiles().orEmpty().filter{it.extension=="zip"}.sortedByDescending{it.name}.forEach{f->
            label("${java.util.Date(f.nameWithoutExtension.toLong())} • ${f.length()} B")
            action("Restore"){
                confirm("Create a safety backup and overwrite matching files? Other files remain. Interrupted restores can be partial."){
                    job("Restore",{snapshot();t.restore(f)}){show()}
                }
            }
            action("Delete snapshot"){confirm("Permanently delete this snapshot?"){check(f.delete());show()}}
        }
    }
    fun fetch(url:String,max:Int=2097152):String{
        val c=URL(url).openConnection() as javax.net.ssl.HttpsURLConnection
        c.connectTimeout=12000;c.readTimeout=18000
        c.setRequestProperty("User-Agent","Hydra-ModKit")
        try{return String(c.inputStream.bytes(max))}finally{c.disconnect()}
    }
    fun releases(repo:String)=JSONArray(fetch("https://api.github.com/repos/$repo/releases?per_page=30"))
    fun updates(){
        worker.execute{
            val result=runCatching{
                val list=releases(REPO)
                val tag=(0 until list.length()).map{list.getJSONObject(it)}.firstOrNull{r->
                    newer(r.getString("tag_name")) && r.getJSONArray("assets").toString().contains("Hydra-ModKit-Public-Beta.apk")
                }?.getString("tag_name")
                prefs.edit().putLong("last",System.currentTimeMillis()).apply()
                if(tag==null)"No newer Hydra release found" else "Update available • $tag"
            }.getOrElse{"Update check failed • ${it.message}"}
            save("update",result)
            runOnUiThread{if(!isDestroyed)note(result)}
        }
    }
    fun github(){
        label(pref("update"),16)
        action("Check Hydra updates"){status.text="Checking…";updates()}
        action("Open Hydra releases"){startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/$REPO/releases")))}
        val repo=field(pref("repo").ifBlank{REPO},"owner/repository")
        action("Find .hydra.json assets",accent=true){
            val key=repo.text.toString().trim()
            require(key.matches(Regex("[A-Za-z0-9_-]+/[A-Za-z0-9_.-]+")))
            save("repo",key);show("GitHub")
            job("GitHub releases",{releases(key)}){list->
                var count=0
                for(i in 0 until list.length()){
                    val r=list.getJSONObject(i)
                    val assets=r.getJSONArray("assets")
                    for(j in 0 until assets.length()){
                        val a=assets.getJSONObject(j)
                        val n=a.getString("name")
                        if(!n.endsWith(".hydra.json")||count>=100)continue
                        val url=a.getString("browser_download_url")
                        if(!url.startsWith("https://github.com/$key/releases/download/",true))continue
                        count++
                        action("Download   •   $n   /   "+r.getString("tag_name")){
                            job("Download and validate",{fetch(url,LIMIT).also{checkPack(Pack(it))}}){openEditor(it)}
                        }
                    }
                }
                if(count==0)label("No Hydra packages in these releases.")
            }
        }
    }
    fun apks(){
        label("Single APK files only. Install only from a trusted source. Android controls approval and may block installation.",16)
        action("Inspect local APK",accent=true){choose(3)}
        label(if(packageManager.canRequestPackageInstalls())"Install permission granted" else "Install permission unavailable or disabled")
        action("Open install permission settings"){
            startActivity(Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:$packageName")))
        }
        packageManager.packageInstaller.mySessions.forEach{session->
            action("Cancel session ${session.sessionId}"){
                packageManager.packageInstaller.abandonSession(session.sessionId);show()
            }
        }
    }
    fun stage(u:Uri){
        show("APKs")
        val f=File(cacheDir,"selected.apk")
        job("Inspect APK",{
            checkNotNull(contentResolver.openInputStream(u)).use{input->f.outputStream().use{input.transfer(it,2147483648L)}}
            checkNotNull(packageManager.getPackageArchiveInfo(f.path,0)){"Unreadable APK"}
        }){p->
            label("${p.packageName}\n${p.versionName}   •   ${p.longVersionCode}\n${f.length()} bytes")
            action("Request Android installation"){
                check(packageManager.canRequestPackageInstalls()){"Enable installation first"}
                job("Submit APK",{
                    val installer=packageManager.packageInstaller
                    val params=PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                    params.setAppPackageName(p.packageName)
                    val id=installer.createSession(params)
                    try{
                        installer.openSession(id).use{s->
                            s.openWrite("base.apk",0,f.length()).use{out->f.inputStream().use{it.copyTo(out)};s.fsync(out)}
                            val cb=PendingIntent.getActivity(this,id,Intent(this,InstallResult::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
                            s.commit(cb.intentSender)
                        }
                    }catch(e:Exception){installer.abandonSession(id);throw e}
                }){note("Submitted • await Android confirmation")}
            }
            action("Discard cached APK"){check(f.delete());show()}
        }
    }
    fun device(){
        val mem=ActivityManager.MemoryInfo()
        getSystemService(ActivityManager::class.java).getMemoryInfo(mem)
        val bat=registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val power=getSystemService(PowerManager::class.java)
        val stats=StatFs(filesDir.path)
        label("${Build.MANUFACTURER}  ${Build.MODEL}",22)
        label("Android ${Build.VERSION.RELEASE}  •  API ${Build.VERSION.SDK_INT}\n${Build.SUPPORTED_ABIS.joinToString()}\n\nPanel refresh   ${windowManager.defaultDisplay.refreshRate} Hz\nAvailable RAM   ${mem.availMem shr 20} / ${mem.totalMem shr 20} MiB\nFree storage   ${stats.availableBytes shr 20} MiB\nThermal status   ${power.currentThermalStatus} / 6\nBattery   ${getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)}%\nBattery sensor   ${bat?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,-10)?.div(10f)} °C")
        action("Refresh readings"){show()}
    }
    fun console(){
        val cmd=field("help","Command")
        val output=label("help   /   list   /   version package   /   path   /   clear",16)
        action("Run"){
            val s=cmd.text.toString().trim()
            output.text=when{
                s=="help"->"list shows saved packages. path shows folder. version <package> reads build code. clear erases local logs."
                s=="list"->vault.list().orEmpty().joinToString("\n").ifBlank{"No packages"}
                s=="path"->Uri.decode(folder)
                s.startsWith("version ")->version(s.substringAfter(" ")).toString()
                s=="clear"->{save("log","");show();"Cleared"}
                else->"Unknown command"
            }
        }
        label("Local log",22)
        label(pref("log"),15).setTextIsSelectable(true)
    }
}
class InstallResult:Activity(){
    @Suppress("DEPRECATION")
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        try{
            when(intent.getIntExtra(PackageInstaller.EXTRA_STATUS,1)){
                PackageInstaller.STATUS_PENDING_USER_ACTION->startActivity(checkNotNull(intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)))
                else->{
                    val msg=intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)?:"Installer status "+intent.getIntExtra(PackageInstaller.EXTRA_STATUS,1)
                    record(msg);Toast.makeText(this,msg,Toast.LENGTH_LONG).show()
                }
            }
        }catch(e:Exception){record("Installer error: ${e.message}")}
        finish()
    }
}
