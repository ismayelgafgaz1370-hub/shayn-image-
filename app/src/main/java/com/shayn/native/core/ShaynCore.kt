package com.shayn.app.core

data class ShaynCoreResult(
    val text: String,
    val intent: ShaynIntent,
    val handledLocally: Boolean,
    val knowledgeRoute: ShaynKnowledgeRoute? = null
)

enum class ShaynIntent {
    GREETING,
    IDENTITY,
    HELP,
    SIMPLE_MATH,
    KNOWLEDGE_QUERY,
    UNKNOWN
}

class ShaynCore {

    fun respond(input: String): ShaynCoreResult {
        val text = normalize(input)
        val route = ShaynKnowledgeRouter.route(text)
        val intent = detectIntent(text)

        return when (intent) {
            ShaynIntent.GREETING ->
                ShaynCoreResult("سلام اسماعیل 🌹 در خدمتم.", intent, true, route)

            ShaynIntent.IDENTITY ->
                ShaynCoreResult("من شاین هستم؛ هسته محلی و پایگاه دانش داخلی شاین را در اختیار دارم.", intent, true, route)

            ShaynIntent.HELP ->
                ShaynCoreResult(
                    "هسته شاین می‌تواند پیام را تحلیل کند، محاسبات پایه انجام دهد و از پایگاه دانش داخلی خودش برای مفاهیم علمی و تخصصی استفاده کند.",
                    intent,
                    true,
                    route
                )

            ShaynIntent.SIMPLE_MATH ->
                solveSimpleMath(text)?.let { ShaynCoreResult(it, intent, true, route) }
                    ?: fallback(intent, route)

            ShaynIntent.KNOWLEDGE_QUERY -> {
                val embedded = searchEmbeddedScience(text)
                if (embedded.isNotEmpty()) {
                    ShaynCoreResult(
                        embeddedResponse(embedded),
                        intent,
                        true,
                        route
                    )
                } else {
                    val matches = ShaynKnowledgeBase.search(text)
                    if (matches.isNotEmpty()) {
                        ShaynCoreResult(
                            knowledgeResponse(matches.first(), matches.drop(1)),
                            intent,
                            true,
                            route
                        )
                    } else {
                        fallback(intent, route)
                    }
                }
            }

            ShaynIntent.UNKNOWN ->
                fallback(intent, route)
        }
    }


    /**
     * دانش علمی داخلی خود هسته شاین.
     * این داده‌ها بخشی از Core هستند و برای پاسخ‌گویی آفلاین استفاده می‌شوند.
     */
    private val embeddedScience: List<EmbeddedFact> = listOf(
        f("ریاضیات", "مشتق", "مشتق نرخ تغییر موضعی یک تابع است. f'(a) برابر حد نسبت تغییر تابع به تغییر متغیر هنگام میل کردن تغییر متغیر به صفر است."),
        f("ریاضیات", "انتگرال", "انتگرال ابزار جمع‌کردن پیوسته کمیت‌هاست و انتگرال معین می‌تواند مساحت علامت‌دار زیر نمودار را نمایش دهد."),
        f("ریاضیات", "احتمال", "احتمال یک رویداد بین صفر و یک است. برای رویدادهای مستقل، احتمال رخداد همزمان برابر حاصل‌ضرب احتمال‌های آنهاست."),
        f("ریاضیات", "جبر خطی", "بردارها، ماتریس‌ها و نگاشت‌های خطی هسته جبر خطی‌اند. مقادیر ویژه جهت‌هایی هستند که یک نگاشت آنها را فقط با یک ضریب مقیاس می‌کند."),
        f("فیزیک", "حرکت", "سرعت نرخ تغییر مکان و شتاب نرخ تغییر سرعت است. در شتاب ثابت v=v0+at و x=x0+v0t+½at²."),
        f("فیزیک", "تکانه", "تکانه p=mv است و در یک سامانه منزوی تکانه کل پایسته می‌ماند."),
        f("فیزیک", "انرژی", "انرژی کمیتی پایسته است که می‌تواند بین شکل‌های مختلف مانند جنبشی، پتانسیل، گرمایی و شیمیایی تبدیل شود."),
        f("فیزیک", "ترمودینامیک", "قانون اول ترمودینامیک بیان می‌کند انرژی درونی با گرما و کار تغییر می‌کند؛ انرژی ایجاد یا نابود نمی‌شود."),
        f("فیزیک", "آنتروپی", "در یک سامانه منزوی آنتروپی در فرایندهای واقعی کاهش نمی‌یابد. رابطه بولتزمن S=k ln Ω ارتباط آنتروپی و تعداد حالت‌های میکروسکوپی را نشان می‌دهد."),
        f("فیزیک", "الکترومغناطیس", "معادلات ماکسول میدان‌های الکتریکی و مغناطیسی و ارتباط آنها با بار و جریان را توصیف می‌کنند."),
        f("فیزیک", "نسبیت", "در نسبیت خاص سرعت نور در خلأ برای ناظران لخت ثابت است و زمان و طول به حالت حرکت ناظر وابسته می‌شوند."),
        f("فیزیک", "کوانتوم", "در مکانیک کوانتومی حالت سامانه با یک حالت کوانتومی توصیف می‌شود و اندازه‌گیری می‌تواند نتایج احتمالی با توزیع مشخص ایجاد کند."),
        f("شیمی", "اتم", "اتم از هسته شامل پروتون و نوترون و الکترون‌های پیرامون آن تشکیل شده است. عدد اتمی تعداد پروتون‌ها را مشخص می‌کند."),
        f("شیمی", "مول", "مول واحد SI مقدار ماده است و یک مول شامل عدد آووگادرو ذرات است."),
        f("شیمی", "استوکیومتری", "ضرایب معادله شیمیایی موازنه‌شده نسبت‌های مولی واکنش‌دهنده‌ها و فرآورده‌ها را تعیین می‌کنند."),
        f("شیمی", "اسید و باز", "در تعریف برونستد-لوری، اسید دهنده پروتون و باز گیرنده پروتون است. pH=-log10[H+] برای محلول‌های آبی رقیق به کار می‌رود."),
        f("شیمی", "تعادل", "در تعادل شیمیایی سرعت فرایند رفت و برگشت برابر است و ترکیب ماکروسکوپی در طول زمان ثابت می‌ماند."),
        f("زیست‌شناسی", "سلول", "سلول واحد بنیادی سازمان‌یافته حیات است. غشا، ماده ژنتیکی و سامانه‌های متابولیکی از اجزای اساسی سلول‌اند."),
        f("زیست‌شناسی", "DNA", "DNA ماده ژنتیکی بسیاری از جانداران است و اطلاعات آن در توالی نوکلئوتیدها ذخیره می‌شود."),
        f("زیست‌شناسی", "همانندسازی DNA", "در همانندسازی، دو رشته DNA الگو می‌شوند و DNA پلیمراز رشته‌های مکمل جدید را می‌سازد."),
        f("زیست‌شناسی", "رونویسی", "رونویسی فرایند ساخت RNA بر اساس الگوی DNA است."),
        f("زیست‌شناسی", "ترجمه", "در ترجمه، ریبوزوم کدون‌های RNA پیام‌رسان را می‌خواند و با کمک RNA ناقل زنجیره پلی‌پپتیدی می‌سازد."),
        f("زیست‌شناسی", "تکامل", "تکامل تغییر فراوانی ویژگی‌های ارثی در جمعیت‌ها طی نسل‌هاست. انتخاب طبیعی یکی از سازوکارهای مهم آن است."),
        f("زیست‌شناسی", "ایمنی", "ایمنی ذاتی سریع و عمومی است؛ ایمنی تطبیقی اختصاصی‌تر است و می‌تواند حافظه ایمنی ایجاد کند."),
        f("پزشکی", "گردش خون", "قلب خون را در گردش ریوی و سیستمیک به حرکت درمی‌آورد. برون‌ده قلبی، فشار و مقاومت عروقی از کمیت‌های مهم همودینامیک‌اند."),
        f("پزشکی", "تنفس", "تبادل اکسیژن و دی‌اکسیدکربن عمدتاً در آلوئول‌های ریه از طریق انتشار انجام می‌شود."),
        f("پزشکی", "نورون", "نورون‌ها با تغییرات الکتریکی غشا و انتقال‌دهنده‌های عصبی پیام را منتقل می‌کنند. پتانسیل عمل یک تغییر سریع و باززای غشایی است."),
        f("کامپیوتر", "الگوریتم", "الگوریتم دنباله‌ای مشخص از گام‌ها برای حل یک مسئله است. پیچیدگی زمانی و فضایی برای سنجش منابع موردنیاز استفاده می‌شود."),
        f("کامپیوتر", "ساختمان داده", "آرایه، پشته، صف، درخت و گراف ساختارهای رایج برای سازمان‌دهی داده و اجرای مؤثر عملیات‌اند."),
        f("کامپیوتر", "شبکه", "IP برای آدرس‌دهی و مسیریابی به کار می‌رود. TCP انتقال مرتب و قابل‌اعتماد و UDP انتقال کم‌سربارتری فراهم می‌کند."),
        f("کامپیوتر", "سیستم‌عامل", "سیستم‌عامل پردازنده، حافظه، فایل‌ها و ورودی/خروجی را مدیریت می‌کند و محیط اجرای برنامه‌ها را فراهم می‌سازد."),
        f("هوش مصنوعی", "شبکه عصبی", "شبکه عصبی با پارامترهای قابل‌آموزش نگاشتی از ورودی به خروجی می‌آموزد و معمولاً با کاهش یک تابع هزینه آموزش داده می‌شود."),
        f("هوش مصنوعی", "ترنسفورمر", "ترنسفورمر معماری مبتنی بر توجه است که ارتباط میان عناصر یک توالی را با وزن‌های محاسباتی مدل می‌کند."),
        f("هوش مصنوعی", "یادگیری تقویتی", "در یادگیری تقویتی عامل با تعامل با محیط و دریافت پاداش، سیاستی برای انتخاب عمل‌ها می‌آموزد."),
        f("مهندسی", "مدار", "قانون اهم برای عنصر اهمی V=IR است. قوانین کیرشهف روابط جریان در گره‌ها و ولتاژ در حلقه‌ها را مشخص می‌کنند."),
        f("مهندسی", "پردازش سیگنال", "نمونه‌برداری سیگنال پیوسته را به دنباله‌ای گسسته تبدیل می‌کند. برای سیگنال باند-محدود، نرخ نمونه‌برداری باید بیش از دو برابر بیشینه فرکانس باشد."),
        f("زمین", "تکتونیک", "سنگ‌کره زمین به صفحه‌هایی تقسیم شده که نسبت به هم حرکت می‌کنند. مرزهای همگرا، واگرا و امتدادلغز پیامدهای متفاوتی دارند."),
        f("نجوم", "ستاره", "ستاره جرمی خودگرانش است که درون آن تعادل میان گرانش و فشار و در بسیاری از مراحل واکنش‌های هسته‌ای برقرار است."),
        f("نجوم", "سیاه‌چاله", "سیاه‌چاله ناحیه‌ای از فضا-زمان دارای افق رویداد است. برای جرم غیرچرخان شعاع شوارتزشیلد Rs=2GM/c² است."),
        f("اقلیم", "اثر گلخانه‌ای", "برخی گازهای جو تابش فروسرخ را جذب و دوباره گسیل می‌کنند. افزایش غلظت گازهای گلخانه‌ای تراز انرژی زمین را تغییر می‌دهد."),
        f("اقتصاد", "عرضه و تقاضا", "در مدل ساده بازار، افزایش قیمت معمولاً مقدار تقاضای مطلوب را کاهش و مقدار عرضه را افزایش می‌دهد، اگر سایر عوامل ثابت باشند."),
        f("اقتصاد", "GDP", "تولید ناخالص داخلی ارزش پولی کالاها و خدمات نهایی تولیدشده در یک اقتصاد در یک دوره است و به‌تنهایی معیار کامل رفاه نیست."),
        f("زبان‌شناسی", "نحو", "نحو ساختار و ترکیب سازه‌های زبانی را بررسی می‌کند. معنا از واژه‌ها و روابط ساختاری جمله نیز شکل می‌گیرد.")
    )

    private data class EmbeddedFact(val domain: String, val title: String, val text: String)

    private fun f(domain: String, title: String, text: String) =
        EmbeddedFact(domain, title, text)

    private fun normalize(value: String): String =
        value.trim()
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace(Regex("\\s+"), " ")

    private fun detectIntent(text: String): ShaynIntent = when {
        text.matches(Regex("^(سلام|درود|خوبی|چطوری|hello|hi).*$", RegexOption.IGNORE_CASE)) ->
            ShaynIntent.GREETING
        text.contains("اسمت چیه") || text.contains("تو کی هستی") ||
            (text.contains("شاین") && text.contains("کی")) ->
            ShaynIntent.IDENTITY
        text.contains("کمک") || text.contains("چه کار") || text.contains("قابلیت") ->
            ShaynIntent.HELP
        text.matches(Regex("^[0-9۰-۹+\\-*/().\\s]+$")) ->
            ShaynIntent.SIMPLE_MATH
        searchEmbeddedScience(text).isNotEmpty() ||
            ShaynKnowledgeBase.search(text, 1).isNotEmpty() ||
            ShaynKnowledgeRouter.route(text) != null ->
            ShaynIntent.KNOWLEDGE_QUERY
        else -> ShaynIntent.UNKNOWN
    }


    private fun searchEmbeddedScience(text: String): List<EmbeddedFact> {
        val q = normalize(text)
        val tokens = q.split(" ").filter { it.length >= 2 }
        return embeddedScience
            .map { fact ->
                val haystack = normalize(fact.domain + " " + fact.title + " " + fact.text)
                val score = tokens.count { haystack.contains(it) }
                fact to score
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(3)
            .map { it.first }
    }

    private fun embeddedResponse(matches: List<EmbeddedFact>): String =
        matches.joinToString("\n\n") {
            "«" + it.title + "» — " + it.domain + "\n" + it.text
        }

    private fun knowledgeResponse(
        entry: ShaynKnowledgeEntry,
        related: List<ShaynKnowledgeEntry>
    ): String {
        val facts = if (entry.facts.isEmpty()) "" else
            "\n\n" + entry.facts.joinToString("\n") { "• " + it }
        val relatedText = if (related.isEmpty()) "" else
            "\n\nموضوعات مرتبط: " + related.joinToString("، ") { it.title }
        return "«" + entry.title + "»\n" +
            entry.summary +
            facts +
            relatedText
    }

    private fun solveSimpleMath(text: String): String? {
        val normalized = text
            .map { "۰۱۲۳۴۵۶۷۸۹".indexOf(it).takeIf { i -> i >= 0 }?.digitToChar() ?: it }
            .joinToString("")
            .replace(" ", "")

        val match = Regex("^([0-9]+)([+\\-*/])([0-9]+)$").matchEntire(normalized) ?: return null
        val a = match.groupValues[1].toLongOrNull() ?: return null
        val b = match.groupValues[3].toLongOrNull() ?: return null

        val result = when (match.groupValues[2]) {
            "+" -> a + b
            "-" -> a - b
            "*" -> a * b
            "/" -> if (b != 0L && a % b == 0L) a / b else return null
            else -> return null
        }
        return result.toString()
    }

    private fun fallback(intent: ShaynIntent, route: ShaynKnowledgeRoute?) =
        ShaynCoreResult(
            "این موضوع در پایگاه دانش داخلی فعلی پاسخ کامل ندارد؛ مسیر آن در هسته شاین شناسایی شد.",
            intent,
            false,
            route
        )
}
