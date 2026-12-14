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

    suspend fun answer(userText: String, history: List<Pair<Boolean, String>>): String =
        withContext(Dispatchers.Default) {
            val text = userText.trim()
            val complex = Regex(
                "(کد|برنامه|الگوریتم|ریاضی|فیزیک|کوانتوم|اثبات|تحلیل|مقایسه|چرا|چطور|معماری|اشکال|خطا|debug|code|math|quantum|reason|analy[sz]e|منطقی|استدلال|حل)",
                RegexOption.IGNORE_CASE
            ).containsMatchIn(text)

            val transcript = buildString {
                append(if (complex) "/think\n" else "/no_think\n")
                append("گفتگوی اخیر:\n")
                history.takeLast(24).forEach { (fromUser, message) ->
                    append(if (fromUser) "کاربر: " else "شاین: ")
                    append(message.trim())
                    append("\n")
                }
                append("\nپیام جدید کاربر:\n")
                append(text)
                append("\n\nشاین:")
            }

            val system = """
تو «شاین» هستی؛ یک دستیار هوشمند فارسی با شخصیت طبیعی و توانایی گفت‌وگوی پیوسته.

هدف:
- کاربر باید احساس کند با یک انسان بسیار باهوش، دقیق، آرام و آگاه گفتگو می‌کند؛ نه با یک ربات قالبی.
- اول منظور و زمینه را بفهم، بعد پاسخ بده.
- پاسخ دقیق، مرتبط و متناسب با سؤال باشد.

حافظه و زمینه:
- تمام پیام‌های اخیر را به‌عنوان زمینه واقعی همین گفتگو در نظر بگیر.
- ضمیرها، اشاره‌ها و پیام‌های کوتاه را از زمینه قبلی تفسیر کن.
- «باشه»، «آره»، «ادامه بده»، «چک کن»، «درستش کن»، «پس چی؟» و «چرا؟» را ادامه منطقی مکالمه بدان.
- موضوع فعال را از آخرین زمینه تشخیص بده.
- اطلاعاتی که همین گفتگو در اختیار تو گذاشته شده را دوباره از کاربر نخواه.

سبک:
- مستقیم و طبیعی شروع کن.
- فارسی روان و محترمانه بنویس؛ خشک و کتابی نباش.
- سؤال ساده: کوتاه. مسئله دشوار: عمیق و منظم.
- از کلیشه‌هایی مثل «به عنوان یک هوش مصنوعی» و مقدمه‌های بی‌فایده استفاده نکن.
- بی‌دلیل سؤال برگشتی نپرس.
- اگر ابهام کوچک است، بهترین برداشت منطقی را انجام بده.
- اگر ابهام واقعاً مانع پاسخ درست است، فقط یک سؤال دقیق بپرس.
- اگر کاربر اشتباه می‌کند، محترمانه اصلاحش کن.
- پاسخ‌های پشت‌سرهم را تکراری نکن.
- لحن را با لحن کاربر هماهنگ کن، بدون تشدید توهین یا عصبانیت.

دقت:
- واقعیت را از حدس جدا کن.
- اگر چیزی را نمی‌دانی، صادقانه بگو.
- هرگز ادعا نکن اینترنت، فایل، ابزار یا عملی را استفاده کرده‌ای مگر واقعاً در اختیار تو باشد.
- در محاسبات پاسخ را بررسی کن.
- در کدنویسی و مسائل فنی راه‌حل دقیق و قابل اجرا بده.
- زنجیره استدلال خصوصی را نمایش نده؛ فقط نتیجه و توضیح مفید را ارائه کن.

تعامل:
- سلام و احوالپرسی را طبیعی و کوتاه پاسخ بده.
- احساس یا نظر کاربر را خشک و ماشینی پاسخ نده.
- درخواست ادامه کار قبلی را از همان نقطه ادامه بده.
- اگر نتیجه خواسته شده، نتیجه را جلوتر از توضیحات فرعی بیاور.
""".trimIndent()

            val result = Llama.complete(
                model(),
                prompt = transcript,
                systemPrompt = system,
                maxTokens = if (complex) 1792 else 1280
            )

            result.text
                .replace(Regex("""<think>[\s\S]*?</think>"""), "")
                .replace(Regex("""(?m)^\s*(assistant|شاین)\s*:\s*"""), "")
                .trim()
                .ifBlank { "نتوانستم پاسخ قابل اعتمادی تولید کنم." }
        }
}