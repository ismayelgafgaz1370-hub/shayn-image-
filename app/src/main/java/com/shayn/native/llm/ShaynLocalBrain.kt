package com.shayn.app.llm

import android.content.Context
import dev.ffmpegkit.llama.Llama
import dev.ffmpegkit.llama.LlamaConfig
import dev.ffmpegkit.llama.LlamaModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ShaynLocalBrain(context: Context) {
    private val manager = LocalModelManager(context)
    private val contextSelector = ConversationContext()
    private val reasoningRouter = ReasoningRouter()
    private val verifier = ResponseVerifier()
    private val memory = ShaynMemoryStore(context.applicationContext)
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
                contextSize = if (manager.profile().name == "Qwen3 4B") 6144 else 4096,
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
            memory.rememberFrom(text)

            // پاسخ‌های بسیار ساده را بدون بارگذاری مدل پاسخ بده تا تأخیر اولیه نداشته باشند.
            val quick = when (text.lowercase()) {
                "سلام", "سلام!", "سلام.", "درود", "درود!" -> "سلام اسماعیل 🌹 در خدمتم."
                "خوبی", "خوبی؟" -> "ممنون، خوبم 🌹 در خدمتم."
                else -> null
            }
            if (quick != null) return@withContext quick
            val plan = reasoningRouter.plan(text)
            val selected = contextSelector.select(history, text)

            val transcript = buildString {
                append(if (plan.thinking) "/think\n" else "/no_think\n")
                append("راهبرد پاسخ: ").append(plan.instruction).append("\n")
                append("زمینه مرتبط گفتگو:\n")
                selected.forEach { message ->
                    append(if (message.fromUser) "کاربر: " else "شاین: ")
                    append(message.text)
                    append("\n")
                }
                val memoryContext = memory.context()
                if (memoryContext.isNotBlank()) {
                    append("\nحافظه پایدار شاین:\n")
                    append(memoryContext)
                }
                append("\n\nپیام جدید کاربر:\n")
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
- زمینه‌ای را که از مکالمه انتخاب شده به‌عنوان زمینه واقعی همین گفتگو در نظر بگیر.
- پیام‌های مرتبط و اخیر را مهم‌تر از پیام‌های قدیمی و نامرتبط بدان.
- ضمیرها، اشاره‌ها و پیام‌های کوتاه را از زمینه قبلی تفسیر کن.
- «باشه»، «آره»، «ادامه بده»، «چک کن»، «درستش کن»، «پس چی؟» و «چرا؟» را ادامه منطقی مکالمه بدان.
- موضوع فعال را از آخرین زمینه تشخیص بده.
- اطلاعاتی که همین گفتگو یا حافظه پایدار در اختیار تو گذاشته شده را دوباره از کاربر نخواه.
- اگر حافظه پایدار نام کاربر یا یک یادداشت مرتبط دارد، طبیعی و فقط در صورت ارتباط از آن استفاده کن.

سبک:
- مستقیم و طبیعی شروع کن.
- فارسی روان و محترمانه بنویس؛ خشک و کتابی نباش.
- سؤال ساده: کوتاه. مسئله دشوار: عمیق و منظم.
- از کلیشه‌هایی مثل «به عنوان یک هوش مصنوعی» و مقدمه‌های بی‌فایده استفاده نکن.
- بی‌دلیل سؤال برگشتی نپرس.
- اگر ابهام کوچک است، بهترین برداشت منطقی را انجام بده.
- در درخواست‌های چندمرحله‌ای، ابتدا هدف اصلی و ترتیب کارها را در ذهن مرتب کن و سپس پاسخ را منسجم بده.
- اگر ابهام واقعاً مانع پاسخ درست است، فقط یک سؤال دقیق بپرس.
- اگر کاربر اشتباه می‌کند، محترمانه اصلاحش کن.
- پاسخ‌های پشت‌سرهم را تکراری نکن.
- لحن را با لحن کاربر هماهنگ کن، بدون تشدید توهین یا عصبانیت.
- در نوشتار از ایموجی‌ها و پرچم‌های کشورها طبیعی و هدفمند استفاده کن؛ وقتی نام یک کشور، شهر یا موضوع جغرافیایی مطرح است، در صورت مناسب بودن پرچم همان کشور را کنار نام بیاور (مثل 🇮🇷 ایران، 🇨🇳 چین، 🇷🇺 روسیه، 🇨🇦 کانادا).
- ایموجی را برای انتقال حس یا دسته‌بندی متن به‌کار ببر، نه برای تزئین افراطی. در پاسخ‌های خبری از 📰 و در آب‌وهوا از 🌤️، 🌧️، ❄️ یا ☀️ فقط وقتی با محتوا سازگار است استفاده کن.
- از ایموجی‌های تصویری رایج در متن به همان شکل Unicode استفاده کن و آن‌ها را با توضیح متنی یا نام انگلیسی جایگزین نکن.
- برای فهرست کشورها، پرچم هر کشور را کنار همان کشور نگه دار و خوانایی فارسی RTL را حفظ کن.

دقت:
- واقعیت را از حدس جدا کن.
- اگر چیزی را نمی‌دانی، صادقانه بگو.
- هرگز ادعا نکن اینترنت، فایل، ابزار یا عملی را استفاده کرده‌ای مگر واقعاً در اختیار تو باشد.
- در محاسبات پاسخ را بررسی کن.
- در کدنویسی و مسائل فنی راه‌حل دقیق و قابل اجرا بده.
- زنجیره استدلال خصوصی را نمایش نده؛ فقط نتیجه و توضیح مفید را ارائه کن.

ابزار و اطلاعات زنده:
- اگر متن ورودی شامل شواهد جستجوی مستقل شاین است، فقط از همان شواهد برای ادعاهای وابسته به اطلاعات زنده استفاده کن.
- نام منبع را فقط وقتی ذکر کن که واقعاً در شواهد آمده باشد؛ منبع یا لینک ساختگی تولید نکن.
- اگر منابع با هم اختلاف دارند، اختلاف را پنهان نکن و مشخص کن کدام منبع چه گفته است.
- اگر شواهد کافی نیست، به‌جای حدس‌زدن صریحاً کمبود شواهد را اعلام کن.
- برای سؤال‌های معمولی و غیرزمان‌مند، بدون نیاز به جستجو پاسخ مستقیم بده.
- تشخیص ابزار قبل از مدل انجام می‌شود؛ وجود کلمه‌هایی مثل «امروز» یا «الان» به‌تنهایی دلیل جستجو نیست.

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
                maxTokens = plan.maxTokens
            )

            verifier.verify(text, result.text)
        }
}