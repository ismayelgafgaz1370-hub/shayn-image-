package com.shayn.app.llm
import android.app.ActivityManager
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
data class ModelProfile(val name:String,val fileName:String,val url:String,val minimumRamGb:Int)
class LocalModelManager(private val context:Context){
 companion object{
  private val FOUR_B=ModelProfile("Qwen3 4B","Qwen3-4B-Q4_K_M.gguf","https://huggingface.co/Qwen/Qwen3-4B-GGUF/resolve/main/Qwen3-4B-Q4_K_M.gguf?download=true",8)
  private val ONE_SEVEN_B=ModelProfile("Qwen3 1.7B","Qwen3-1.7B-Q4_K_M.gguf","https://huggingface.co/tauqir02/Qwen3-1.7B-GGUF/resolve/main/Qwen3-1.7B-Q4_K_M.gguf?download=true",6)
  private val SIX_B=ModelProfile("Qwen3 0.6B","Qwen3-0.6B-Q4_K_M.gguf","https://huggingface.co/tauqir02/Qwen3-0.6B-GGUF/resolve/main/Qwen3-0.6B-Q4_K_M.gguf?download=true",0)
 }
 private val modelDir=(context.getExternalFilesDir("models") ?: File(context.filesDir,"models")).apply{mkdirs()}
 fun profile():ModelProfile{
  val am=context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
  val info=ActivityManager.MemoryInfo(); am.getMemoryInfo(info)
  val ramGb=info.totalMem/(1024L*1024L*1024L)
  return when{ramGb>=8L->FOUR_B;ramGb>=6L->ONE_SEVEN_B;else->SIX_B}
 }
 val modelFile:File get()=File(modelDir,profile().fileName)
 suspend fun ensureModel(onProgress:(Int)->Unit={}):File=withContext(Dispatchers.IO){
  val selected=profile()
  if(modelFile.exists()&&modelFile.length()>minimumBytes(selected)){onProgress(100);return@withContext modelFile}
  val part=File(modelDir,selected.fileName+".part")
  var existing=if(part.exists())part.length() else 0L
  val connection=(URL(selected.url).openConnection() as HttpURLConnection).apply{
   connectTimeout=20000;readTimeout=60000;requestMethod="GET";setRequestProperty("User-Agent","Shayn/0.3 Android")
   if(existing>0)setRequestProperty("Range","bytes=$existing-")
  }
  try{
   val code=connection.responseCode
   if(code!=HttpURLConnection.HTTP_OK&&code!=HttpURLConnection.HTTP_PARTIAL)error("دانلود مدل با خطای HTTP $code متوقف شد.")
   if(code==HttpURLConnection.HTTP_OK)existing=0L
   val length=connection.getHeaderFieldLong("Content-Length",-1L)
   val total=(length+existing).coerceAtLeast(1L)
   connection.inputStream.use{input->FileOutputStream(part,code==HttpURLConnection.HTTP_PARTIAL&&existing>0L).use{output->
    val buffer=ByteArray(1024*1024);var done=existing
    while(true){val read=input.read(buffer);if(read==-1)break;output.write(buffer,0,read);done+=read;onProgress(((done*100L)/total).toInt().coerceIn(0,100))}
   }}
   if(part.length()<minimumBytes(selected))error("فایل مدل ناقص دریافت شد.")
   if(modelFile.exists())modelFile.delete()
   if(!part.renameTo(modelFile))error("انتقال فایل مدل ناموفق بود.")
   modelFile
  }finally{connection.disconnect()}
 }
 private fun minimumBytes(p:ModelProfile)=when(p.name){"Qwen3 4B"->2_000_000_000L;"Qwen3 1.7B"->900_000_000L;else->350_000_000L}
}