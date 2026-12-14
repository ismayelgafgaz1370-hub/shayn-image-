package com.shayn.app.llm
import android.content.Context
import dev.ffmpegkit.llama.Llama
import dev.ffmpegkit.llama.LlamaConfig
import dev.ffmpegkit.llama.LlamaModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
class ShaynLocalBrain(context:Context){
 private val manager=LocalModelManager(context)
 private var loaded:LlamaModel?=null
 private var loadedPath:String?=null
 @Volatile var progress:Int=0;private set
 private suspend fun model():LlamaModel{
  val file=manager.ensureModel{progress=it}
  loaded?.let{if(it.isLoaded&&loadedPath==file.absolutePath)return it}
  return Llama.loadModel(modelPath=file.absolutePath,config=LlamaConfig(contextSize=if(manager.profile().name=="Qwen3 4B")8192 else 4096,threads=Runtime.getRuntime().availableProcessors().coerceIn(2,8))).also{loaded=it;loadedPath=file.absolutePath}
 }
 suspend fun answer(userText:String,history:List<Pair<Boolean,String>>):String=withContext(Dispatchers.Default){
  val complex=Regex("(کد|برنامه|الگوریتم|ریاضی|فیزیک|کوانتوم|اثبات|تحلیل|مقایسه|چرا|چطور|معماری|debug|code|math|quantum|reason)",RegexOption.IGNORE_CASE).containsMatchIn(userText)
  val transcript=buildString{
   append(if(complex)"/think\n" else "/no_think\n")
   history.takeLast(16).forEach{m->append(if(m.first)"کاربر: " else "شاین: ");append(m.second);append("\n")}
   append("\nکاربر: ");append(userText);append("\nشاین:")
  }
  val result=Llama.complete(model(),prompt=transcript,systemPrompt="تو شاین هستی؛ یک دستیار فارسی مستقل و حرفه‌ای. مثل یک دستیار گفتگویی طبیعی پاسخ بده: مکالمه را پیوسته دنبال کن، پاسخ تکراری نده، منظور سؤال را بفهم و اگر ابهام دارد با توجه به زمینه بهترین برداشت را داشته باش. پاسخ‌ها روان، دقیق و مستقیم باشند. در ریاضی و علوم محاسبات را بررسی کن و در کدنویسی کد قابل اجرا و توضیح روشن بده. هرگز محتوای داخلی تفکر را نمایش نده.",maxTokens=if(complex)1536 else 768)
  result.text.replace(Regex("""<think>[\\s\\S]*?</think>"""),"").trim().ifBlank{"نتوانستم پاسخ قابل اعتمادی تولید کنم."}
 }
}