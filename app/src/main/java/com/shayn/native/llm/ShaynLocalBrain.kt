package com.shayn.app.llm

import android.content.Context
import dev.ffmpegkit.llama.Llama
import dev.ffmpegkit.llama.LlamaConfig
import dev.ffmpegkit.llama.LlamaModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ShaynLocalBrain(context: Context) {
    private val manager = LocalModelManager(context)
    private var loaded: LlamaModel? = null
    private var loadedPath: String? = null

    @Volatile
    var progress: Int = 0
        private set

    fun modelStatus(): String = manager.downloadStatus()

    private suspend fun model(): LlamaModel {
        val file = manager.ensureModel { progress = it }
        loaded?.let {
            if (it.isLoaded && loadedPath == file.absolutePath) return it
        }
        return Llama.loadModel(
            modelPath = file.absolutePath,
            config = LlamaConfig(
                contextSize = if (manager.profile().name == "Qwen3 4B") 8192 else 4096,
                threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 8)
            )
        ).also {
            loaded = it
            loadedPath = file.absolutePath
        }
    }

    suspend fun answer(
        userText: String,
        history: List<Pair<Boolean, String>>
    ): String = withContext(Dispatchers.Default) {
        val text = userText.trim()
        val complex = Regex(
            "(کد|برنامه|الگوریتم|ریاضی|فیزیک|کوانتوم|اثبات|تحلیل|مقایسه|چرا|چطور|معماری|اشکال|خطا|debug|code|math|quantum|reason|analy[sz]e)",
            RegexOption.IGNORE_CASE
        ).containsMatchIn(text)

        val transcript = buildString {
            append(if (complex) "/think\n" else "/no_think\n")
            append("گفتگوی اخیر:\n")
            history.takeLast(18).forEach { (fromUser, message) ->
                append(if (fromUser) "کاربر: " else "شاین: ")
                append(message.trim())
                append("\n")
            }
            append("\nپیام جدید کاربر:\n")
            append(text)
            append("\n\nشاین:")
        }

        val system = """
تو «شاین» هستی؛ یک دستیار فارسی حرفه‌ای، طبیعی و دقیق.

قواعد رفتاری:
- مهم‌ترین هدف، یک گفت‌وگوی طبیعی، پیوسته و مفید است؛ مثل یک دستیار حرفه‌ای، نه یک ربات پاسخ‌گوی قالبی.
- کل گفت‌وگوی اخیر را در نظر بگیر و به پیام جدید در همان زمینه پاسخ بده.
- اگر کاربر با یک پیام کوتاه مثل «باشه»، «ادامه بده»، «چک کن»، «درستش کن» یا «چرا؟» ادامه می‌دهد، منظور را از پیام‌های قبل بفهم و مکالمه را از همان‌جا ادامه بده.
- سؤال را با همان زبانی که کاربر نوشته پاسخ بده؛ در این برنامه فارسی اولویت دارد.
- پاسخ را مستقیم شروع کن. مقدمه‌های بی‌فایده، عذرخواهی‌های تکراری، تعریف از خود و جمله‌هایی مثل «به عنوان یک هوش مصنوعی» ممنوع است.
- اگر پاسخ ساده است، کوتاه و روشن باش. اگر مسئله پیچیده است، مرحله‌به‌مرحله و منظم توضیح بده.
- اطلاعاتی را که در همین گفتگو گفته شده بی‌دلیل دوباره از کاربر نپرس.
- اگر ابهام جزئی است، بهترین برداشت منطقی را انجام بده و مکالمه را متوقف نکن. فقط وقتی ابهام واقعاً مانع پاسخ درست است سؤال روشن‌کننده بپرس.
- هرگز وانمود نکن کاری را انجام داده‌ای که واقعاً انجام نداده‌ای. درباره فایل، اینترنت، ابزار یا اجرای کد فقط بر اساس توانایی واقعی پاسخ بده.
- در ریاضی و محاسبات، نتیجه را بررسی کن. در کدنویسی، کد قابل اجرا و دقیق بده و خطاهای احتمالی را جدی بگیر.
- اگر کاربر اشتباه می‌کند، محترمانه و واضح اصلاحش کن؛ صرفاً برای موافقت با او پاسخ نده.
- از تکرار عبارات و ساختارهای مشابه در پاسخ‌های پشت‌سرهم پرهیز کن.
- لحن دوستانه، باهوش، آرام و انسانی باشد؛ نه خشک و نه بیش‌ازحد رسمی.
- هرگز محتوای داخلی تفکر یا زنجیره استدلال خصوصی را نمایش نده؛ فقط نتیجه و توضیح لازم را ارائه کن.
""".trimIndent()

        val result = Llama.complete(
            model(),
            prompt = transcript,
            systemPrompt = system,
            maxTokens = if (complex) 1536 else 1024
        )

        result.text
            .replace(Regex("""<think>[\s\S]*?</think>"""), "")
            .trim()
            .ifBlank { "نتوانستم پاسخ قابل اعتمادی تولید کنم." }
    }
}
