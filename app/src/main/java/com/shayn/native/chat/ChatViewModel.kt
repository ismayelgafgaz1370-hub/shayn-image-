package com.shayn.app.chat
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shayn.app.core.ShaynCore
import com.shayn.app.core.ShaynModelClient
import com.shayn.app.core.ShaynSelfEditor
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
    private val selfEditor=ShaynSelfEditor(appContext)
    fun send(text:String){
        val t=text.trim(); if(t.isEmpty()||modelBusy)return
        state=state.copy(messages=state.messages+ChatMessage(nextId++,t,true))
        if(isSelfCommand(t)){ modelBusy=true; viewModelScope.launch { val result=runSelfCommand(t); state=state.copy(messages=state.messages+ChatMessage(nextId++,result,false)); modelBusy=false }; return }
        val selfReply=selfEditor.match(t)
        if(selfReply!=null){ state=state.copy(messages=state.messages+ChatMessage(nextId++,selfReply,false)); return }
        val local=core.respond(t)
        if(local.intent!=com.shayn.app.core.ShaynIntent.UNKNOWN){ state=state.copy(messages=state.messages+ChatMessage(nextId++,local.text,false)); return }
        modelBusy=true
        viewModelScope.launch {
            val answer=model.ask(state.messages.map{it.fromUser to it.text},"تو شاین هستی؛ یک دستیار فارسی دقیق، منطقی و صریح. برای سؤال‌های استدلالی تحلیل عمیق انجام بده و نتیجه روشن بده. اگر مطمئن نیستی صریح بگو.")
            state=state.copy(messages=state.messages+ChatMessage(nextId++,answer?:"برای پاسخ هوشمند، کلید مدل را در تنظیمات شاین وارد کن.",false)); modelBusy=false
        }
    }
    private fun isSelfCommand(t:String)=listOf(
        "خودت رو تغییر بده","خودت را تغییر بده","خودت رو اصلاح کن","خودت را اصلاح کن",
        "رفتارت رو تغییر بده","رفتارت را تغییر بده","قانون جدید","قوانین خودت",
        "کد خودت","خودت را به‌روزرسانی کن","خودت رو به‌روزرسانی کن"
    ).any{t.contains(it)}

    private suspend fun runSelfCommand(instruction:String):String=try{
        val current=selfEditor.snapshot()
        val prompt="""تو مدیر تغییرات داخلی شاین هستی.
فقط JSON معتبر بده با این ساختار:
{"summary":"...","add_rules":[{"trigger":"...","response":"..."}],"remove_rules":["..."],"system_addition":"..."}
فقط قابلیت‌های رفتاری داخل خود اپ را تغییر بده. کد اجرایی APK را ادعا نکن که درجا کامپایل شده است.
اگر دستور درباره رفتار جدید است، یک قانون دقیق و کوتاه بساز.
اگر لازم نیست system_addition تغییر کند، مقدار فعلی را نگه دار.
وضعیت فعلی:
${current}
دستور کاربر:
${instruction}""".trimIndent()
        val answer=model.ask(listOf(true to prompt),"فقط JSON معتبر.") ?: return "برای تغییر هوشمند رفتار خودم، ابتدا اتصال مدل هوش مصنوعی را در تنظیمات شاین فعال کن."
        val plan=parseJson(answer)
        val change=selfEditor.applyPlan(plan)
        if(change.changed==0) "تغییری لازم نبود؛ وضعیت داخلی شاین همان قبلی است."
        else "انجام شد.\n${change.summary}\nتعداد تغییرات داخلی: ${change.changed}\nاین تغییر در فضای داخلی خود دستگاه ذخیره شد و از این لحظه در رفتار شاین فعال است."
    }catch(e:Exception){"تغییر داخلی انجام نشد: ${e.message?: "خطای نامشخص"}"}

    private fun parseJson(raw: String): JSONObject {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        require(start >= 0 && end > start) { "مدل JSON معتبر برنگرداند." }
        return JSONObject(cleaned.substring(start, end + 1))
    }

    fun setModelConfig(e:String,k:String,m:String){model.endpoint=e;model.apiKey=k;model.model=m}
    fun getModelConfig()=Triple(model.endpoint,model.apiKey,model.model)
    fun newChat(){val id=(chats.size+1).toString();chats=listOf(ChatSummary(id,"گفتگوی جدید"))+chats;selectedChatId=id;state=ChatState()}
    fun selectChat(id:String){selectedChatId=id;state=ChatState()}
}