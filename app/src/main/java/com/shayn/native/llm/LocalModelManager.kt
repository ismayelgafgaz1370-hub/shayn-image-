package com.shayn.app.llm
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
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
 private val modelDir:File = File(Environment.getExternalStorageDirectory(), "Shayn/Models").apply{mkdirs()}
 private fun openStorageAccessSettings(){
  val intent=Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:"+context.packageName)).apply{addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)}
  try{context.startActivity(intent)}catch(_:Exception){
   val fallback=Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply{addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)}
   try{context.startActivity(fallback)}catch(_:Exception){}
  }
 }
 private fun ensureSharedStorageAccess(){
  if(!Environment.isExternalStorageManager()){
   openStorageAccessSettings()
   error("دسترسی ذخیره مدل فعال نیست. صفحه «دسترسی همه فایل‌ها» برای Shayn باز شد؛ گزینه اجازه را فعال کنید و دوباره دانلود را بزنید.")
  }
 }
 fun profile():ModelProfile{
  val am=context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
  val info=ActivityManager.MemoryInfo(); am.getMemoryInfo(info)
  val ramGb=info.totalMem/(1024L*1024L*1024L)
  return when{ramGb>=8L->FOUR_B;ramGb>=6L->ONE_SEVEN_B;else->SIX_B}
 }
 val modelFile:File get()=File(modelDir,profile().fileName)
 suspend fun ensureModel(onProgress:(Int)->Unit={}):File=withContext(Dispatchers.IO){
  ensureSharedStorageAccess()
  val selected=profile()
  if(modelFile.exists()&&modelFile.length()>minimumBytes(selected)){onProgress(100);return@withContext modelFile}
  val part=File(modelDir,selected.fileName+".part")
  var existing=if(part.exists())part.length() else 0L
  val connection=(URL(selected.url).openConnection() as HttpURLConnection).apply{
   connectTimeout=20000;readTimeout=60000;requestMethod="GET";setRequestProperty("User-Agent","Shayn/0.4 Android")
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
 fun downloadStatus():String{
  if(!Environment.isExternalStorageManager()) return "برای دانلود مدل، دسترسی همه فایل‌ها لازم است"
  val p=profile()
  val final=modelFile
  if(final.exists()&&final.length()>minimumBytes(p))return "مدل آماده است ✓"
  val part=File(modelDir,p.fileName+".part")
  val done=if(part.exists())part.length() else 0L
  val expected=when(p.name){"Qwen3 4B"->2_500_000_000L;"Qwen3 1.7B"->1_300_000_000L;else->500_000_000L}
  val percent=((done*100L)/expected).toInt().coerceIn(0,99)
  val gb=String.format(java.util.Locale.US,"%.2f",done/1_000_000_000.0)
  val total=String.format(java.util.Locale.US,"%.2f",expected/1_000_000_000.0)
  return "در حال دانلود ${p.name}: $gb / $total GB — $percent%"
 }
 private fun minimumBytes(p:ModelProfile)=when(p.name){"Qwen3 4B"->2_000_000_000L;"Qwen3 1.7B"->900_000_000L;else->350_000_000L}
}