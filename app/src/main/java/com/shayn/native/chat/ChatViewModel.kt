package com.shayn.app.chat
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shayn.app.core.ShaynCore
import com.shayn.app.core.ShaynGitHubClient
import com.shayn.app.core.ShaynModelClient
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class ChatViewModel(context: Context) : ViewModel() {
    var state by mutableStateOf(ChatState()); private set
    var chats by mutableStateOf(listOf(ChatSummary("1","گفتگوی جدید"))); private set
    var selectedChatId by mutableStateOf("1"); private set
    var modelBusy by mutableStateOf(false); private set
    private var nextId=1L
    private val appContext=context.applicationContext
    private val core=ShaynCore()
    private val model=ShaynModelClient(appContext)
    private val github=ShaynGitHubClient().apply {
        val p=appContext.getSharedPreferences("shayn_github", Context.MODE_PRIVATE)
        token=p.getString("token","") ?: ""
        repository=p.getString("repository","ismayelgafgaz1370-hub/shayn-image-") ?: "ismayelgafgaz1370-hub/shayn-image-"
        branch=p.getString("branch","main") ?: "main"
    }
    fun send(text:String){
        val t=text.trim(); if(t.isEmpty()||modelBusy)return
        state=state.copy(messages=state.messages+ChatMessage(nextId++,t,true))
        if(isCodeCommand(t)){ modelBusy=true; viewModelScope.launch { val result=runCodeCommand(t); state=state.copy(messages=state.messages+ChatMessage(nextId++,result,false)); modelBusy=false }; return }
        val local=core.respond(t)
        if(local.intent!=com.shayn.app.core.ShaynIntent.UNKNOWN){ state=state.copy(messages=state.messages+ChatMessage(nextId++,local.text,false)); return }
        modelBusy=true
        viewModelScope.launch {
            val answer=model.ask(state.messages.map{it.fromUser to it.text},"تو شاین هستی؛ یک دستیار فارسی دقیق، منطقی و صریح. برای سؤال‌های استدلالی تحلیل عمیق انجام بده و نتیجه روشن بده. اگر مطمئن نیستی صریح بگو.")
            state=state.copy(messages=state.messages+ChatMessage(nextId++,answer?:"برای پاسخ هوشمند، کلید مدل را در تنظیمات شاین وارد کن.",false)); modelBusy=false
        }
    }
    private fun isCodeCommand(t:String)=listOf("کد","فایل","مخزن","گیتهاب","تغییر بده","اصلاح کن","درستش کن","اضافه کن","حذف کن").any{t.contains(it)}
    private suspend fun runCodeCommand(instruction:String):String=try{
        if(github.token.isBlank()) return "برای اینکه بتوانم کدهای خودم را بخوانم و تغییر بدهم، اول کلید GitHub را در تنظیمات توسعه شاین وارد کن."
        val files=github.listFiles().filter{it.endsWith(".kt")||it.endsWith(".kts")||it.endsWith(".xml")||it.endsWith(".gradle")||it.endsWith(".json")||it.endsWith(".md")}.take(400)
        val selector="""تو مدیر کد شاین هستی. فقط JSON معتبر بده: {"paths":["مسیر فایل"],"summary":"خلاصه"}. از فهرست زیر فایل‌های لازم را انتخاب کن.\n${files.joinToString("\n")}\nدستور: $instruction""".trimIndent()
        val selected=parseJson(model.ask(listOf(true to selector),"فقط JSON معتبر.") ?: return "مدل پاسخ نداد.")
        val paths=selected.optJSONArray("paths") ?: JSONArray(); if(paths.length()==0)return "فایل مناسب پیدا نشد."
        val source=buildString{for(i in 0 until paths.length()){val p=paths.getString(i);val f=github.getFile(p);append("\n--- FILE: $p ---\n").append(f.content)}}
        val editor="""دستور را روی کد اعمال کن. فقط JSON معتبر: {"summary":"...","files":[{"path":"...","operations":[{"find":"متن دقیق موجود","replace":"متن جدید"}],"message":"..."}]}. فقط replace دقیق انجام بده و حداقل تغییر لازم را ایجاد کن.\nدستور: $instruction\nکدها:\n$source""".trimIndent()
        val plan=parseJson(model.ask(listOf(true to editor),"فقط JSON معتبر.") ?: return "مدل نتوانست تغییر را تولید کند.")
        val changed=plan.optJSONArray("files") ?: JSONArray(); if(changed.length()==0)return "هیچ تغییری تولید نشد."
        var lastCommit="نامشخص"
        for(i in 0 until changed.length()){
            val item=changed.getJSONObject(i); val path=item.getString("path"); val file=github.getFile(path); var updated=file.content; val ops=item.optJSONArray("operations") ?: JSONArray()
            for(j in 0 until ops.length()){val op=ops.getJSONObject(j);val find=op.getString("find");val replace=op.getString("replace");require(updated.contains(find)){"متن موردنظر در $path پیدا نشد."};updated=updated.replace(find,replace)}
            if(updated!=file.content)lastCommit=github.updateFile(path,updated,item.optString("message","Shayn: update $path"))
        }
        "انجام شد.\n${plan.optString("summary","کد به‌روزرسانی شد.")}\nفایل‌های تغییرکرده: ${changed.length()}\nCommit: $lastCommit"
    }catch(e:Exception){"تغییر کد انجام نشد: ${e.message?:"خطای نامشخص"}"}
    private fun parseJson(raw:String):JSONObject=JSONObject(raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim())
    fun setModelConfig(e:String,k:String,m:String){model.endpoint=e;model.apiKey=k;model.model=m}
    fun getModelConfig()=Triple(model.endpoint,model.apiKey,model.model)
    fun setGitHubConfig(token:String,repo:String,branch:String){github.token=token.trim();github.repository=repo.trim();github.branch=branch.trim();appContext.getSharedPreferences("shayn_github",Context.MODE_PRIVATE).edit().putString("token",github.token).putString("repository",github.repository).putString("branch",github.branch).apply()}
    fun getGitHubConfig()=Triple(github.token,github.repository,github.branch)
    fun newChat(){val id=(chats.size+1).toString();chats=listOf(ChatSummary(id,"گفتگوی جدید"))+chats;selectedChatId=id;state=ChatState()}
    fun selectChat(id:String){selectedChatId=id;state=ChatState()}
}