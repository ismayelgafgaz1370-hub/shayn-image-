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
                val embedded = (searchEmbeddedScience(text) + searchEmbeddedCoding(text) + searchAdvancedCoding(text)).distinctBy { it.title }.take(5)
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

    private val embeddedCoding: List<EmbeddedFact> = listOf(
        f("برنامه‌نویسی", "متغیر و نوع داده", "متغیر داده را با یک نام نگه می‌دارد. نوع داده دامنه مقادیر و عملیات معتبر را مشخص می‌کند. در طراحی خوب، نوع‌ها تا حد امکان دقیق و محدود انتخاب می‌شوند."),
        f("برنامه‌نویسی", "تابع", "تابع یک واحد قابل‌استفاده مجدد برای دریافت ورودی، انجام منطق و تولید خروجی است. توابع کوچک با مسئولیت مشخص معمولاً تست و نگهداری آسان‌تری دارند."),
        f("برنامه‌نویسی", "شی‌گرایی", "در OOP داده و رفتار در کلاس‌ها و اشیا سازمان‌دهی می‌شوند. کپسوله‌سازی، انتزاع، ترکیب و چندریختی از مفاهیم مهم آن هستند."),
        f("برنامه‌نویسی", "SOLID", "SOLID مجموعه‌ای از اصول طراحی شی‌گراست: مسئولیت واحد، باز-بسته، جایگزینی لیسکوف، تفکیک واسط‌ها و وارونگی وابستگی."),
        f("برنامه‌نویسی", "الگوهای طراحی", "Factory برای ساخت اشیا، Strategy برای قابل‌تعویض کردن الگوریتم، Observer برای اعلان تغییر و Adapter برای سازگار کردن رابط‌ها نمونه‌هایی از الگوهای طراحی‌اند."),
        f("برنامه‌نویسی", "ساختمان داده", "Array دسترسی اندیسی سریع دارد؛ Linked List درج و حذف موضعی را ساده می‌کند؛ Hash Map جست‌وجوی میانگین نزدیک به O(1) دارد؛ Heap برای صف اولویت مناسب است؛ Graph برای روابط استفاده می‌شود."),
        f("برنامه‌نویسی", "پیچیدگی", "O(1) ثابت، O(log n) لگاریتمی، O(n) خطی، O(n log n) رایج در مرتب‌سازی‌های کارآمد و O(n²) معمولاً برای ورودی بزرگ پرهزینه است."),
        f("برنامه‌نویسی", "بازگشت", "تابع بازگشتی باید حالت پایه داشته باشد و هر فراخوانی مسئله را به حالت کوچک‌تری نزدیک کند؛ در غیر این صورت خطر حلقه یا سرریز پشته وجود دارد."),
        f("برنامه‌نویسی", "هم‌روندی", "Concurrency مدیریت چند کار در بازه‌های هم‌پوشان است. Race Condition زمانی رخ می‌دهد که نتیجه به ترتیب زمان‌بندی دسترسی‌های همزمان وابسته شود."),
        f("برنامه‌نویسی", "Coroutine", "Coroutine اجرای غیرهمزمان را بدون اشغال دائمی یک Thread ممکن می‌کند. در Kotlin، suspend و CoroutineScope ابزارهای اصلی مدیریت آن هستند."),
        f("Kotlin", "Null Safety", "Kotlin با نوع‌های nullable مانند String? و عملگرهایی مثل ?.، ?: و !! بخشی از خطاهای null را در زمان کامپایل کنترل می‌کند."),
        f("Kotlin", "Compose", "Jetpack Compose رابط کاربری declarative است؛ UI از state مشتق می‌شود و با تغییر state دوباره composition مرتبط اجرا می‌شود."),
        f("Java", "JVM", "Java روی JVM اجرا می‌شود. bytecode مستقل از سیستم‌عامل تولید می‌شود و JVM مسئول اجرای آن، مدیریت حافظه و JIT است."),
        f("Python", "مدیریت محیط", "برای پروژه‌های Python بهتر است وابستگی‌ها در محیط جداگانه مدیریت و نسخه‌ها ثبت شوند. تست و lint باید بخشی از چرخه توسعه باشند."),
        f("JavaScript", "Promise", "Promise نتیجه آینده یک عملیات asynchronous را نمایش می‌دهد و با async/await می‌توان جریان غیرهمزمان را خواناتر نوشت."),
        f("C++", "RAII", "در C++ الگوی RAII طول عمر منابع را به طول عمر شیء پیوند می‌دهد و برای مدیریت حافظه، قفل و فایل کاربرد دارد."),
        f("SQL", "داده", "SELECT برای خواندن، INSERT برای افزودن، UPDATE برای تغییر و DELETE برای حذف داده‌اند. Index می‌تواند جست‌وجو را سریع‌تر کند اما هزینه فضا و نوشتن دارد."),
        f("Git", "نسخه‌سازی", "Commit یک نقطه ثبت‌شده در تاریخچه تغییرات است. Branch مسیر مستقلی از توسعه و Merge ترکیب تاریخچه‌هاست."),
        f("وب", "HTTP", "HTTP پروتکل درخواست/پاسخ است. GET معمولاً برای دریافت، POST برای ایجاد/ارسال، PUT برای جایگزینی و DELETE برای حذف منابع به کار می‌رود."),
        f("امنیت", "اعتبارسنجی ورودی", "ورودی کاربر باید در مرز سیستم اعتبارسنجی و پاک‌سازی شود. نباید داده کاربر مستقیماً وارد SQL، shell یا HTML حساس شود."),
        f("امنیت", "اسرار", "کلید API و رمز عبور نباید در سورس‌کد یا لاگ قرار بگیرند. برای اپ موبایل باید از ذخیره‌سازی امن و حداقل دسترسی استفاده شود."),
        f("مهندسی نرم‌افزار", "تست", "Unit Test رفتار یک واحد کوچک را بررسی می‌کند؛ Integration Test تعامل اجزا را می‌سنجد؛ UI و End-to-End مسیر کامل کاربر را آزمایش می‌کنند."),
        f("مهندسی نرم‌افزار", "Debug", "برای رفع باگ ابتدا بازتولید مسئله، سپس مشاهده لاگ و state، محدود کردن دامنه علت، اصلاح کوچک و در پایان اجرای تست رگرسیون انجام می‌شود."),
        f("مهندسی نرم‌افزار", "Refactoring", "Refactoring ساختار داخلی کد را بدون تغییر عمدی رفتار بیرونی بهبود می‌دهد. تغییرات کوچک و تست‌شده ریسک را کاهش می‌دهند."),
        f("معماری", "Clean Architecture", "در معماری لایه‌ای، منطق دامنه نباید به UI یا جزئیات زیرساخت وابسته باشد. وابستگی‌ها بهتر است به سمت abstractionهای پایدار حرکت کنند."),
        f("معماری", "MVVM", "در MVVM، View وضعیت را نمایش می‌دهد، ViewModel state و منطق ارائه را مدیریت می‌کند و Model داده و منطق دامنه را فراهم می‌کند."),
        f("اندروید", "Lifecycle", "Activity و Composable چرخه‌عمر دارند. state قابل‌بازسازی باید در محل مناسب نگهداری شود تا با recreation یا تغییر configuration از بین نرود."),
        f("اندروید", "APK", "APK بسته نصب اندروید است و شامل کد کامپایل‌شده، منابع، manifest و وابستگی‌های بسته‌بندی‌شده است. تغییر سورس نیازمند build نسخه جدید است."),
        f("هوش مصنوعی", "RAG", "در RAG ابتدا اسناد مرتبط بازیابی می‌شوند و سپس مدل بر اساس آن زمینه پاسخ می‌دهد. کیفیت retrieval و chunking روی کیفیت پاسخ اثر مستقیم دارد."),
        f("هوش مصنوعی", "Prompt Engineering", "دستور خوب هدف، زمینه، محدودیت، قالب خروجی و معیار موفقیت را روشن می‌کند. برای خروجی ماشینی بهتر است قالب دقیق و قابل اعتبارسنجی تعیین شود.")
    )

    private val expertCoding: List<EmbeddedFact> = listOf(
        f("معماری نرم‌افزار", "SOLID عمیق", "Single Responsibility مرز مسئولیت را روشن می‌کند؛ Open/Closed گسترش بدون تغییر هسته را هدف می‌گیرد؛ Liskov درباره جانشینی صحیح است؛ Interface Segregation از interfaceهای چاق جلوگیری می‌کند؛ Dependency Inversion وابستگی به abstraction را ترجیح می‌دهد."),
        f("معماری نرم‌افزار", "Hexagonal", "معماری Hexagonal یا Ports and Adapters منطق دامنه را از ورودی‌ها و زیرساخت جدا می‌کند. وابستگی‌ها به سمت هسته هدایت می‌شوند."),
        f("معماری نرم‌افزار", "Clean Architecture", "در Clean Architecture وابستگی‌ها به سمت قوانین کسب‌وکار می‌روند. UI و database جزئیات بیرونی‌اند و نباید منطق دامنه را کنترل کنند."),
        f("معماری نرم‌افزار", "CQRS", "CQRS مسیر خواندن و نوشتن را از هم جدا می‌کند وقتی نیازهای آنها متفاوت است. این الگو نباید بدون نیاز واقعی پیچیدگی اضافه کند."),
        f("معماری نرم‌افزار", "Event Sourcing", "در Event Sourcing تغییرات به صورت eventهای immutable ذخیره می‌شوند و state از روی آنها بازسازی می‌شود. versioning و سازگاری eventها حیاتی است."),
        f("سیستم‌های توزیع‌شده", "CAP", "در حضور partition شبکه، سیستم توزیع‌شده نمی‌تواند همزمان consistency قوی و availability کامل را حفظ کند. انتخاب واقعی به نیاز سیستم وابسته است."),
        f("سیستم‌های توزیع‌شده", "Idempotency", "عملیات idempotent را می‌توان چندبار اجرا کرد بدون اینکه اثر نهایی ناخواسته تغییر کند. برای retry در APIها و پرداخت‌ها بسیار مهم است."),
        f("سیستم‌های توزیع‌شده", "Retry", "Retry باید با backoff، jitter و سقف تلاش همراه باشد. retry کور می‌تواند هنگام قطعی سرویس بار سیستم را بیشتر کند."),
        f("سیستم‌های توزیع‌شده", "Circuit Breaker", "Circuit breaker هنگام شکست‌های متوالی درخواست‌ها را موقتاً متوقف می‌کند تا سرویس وابسته فرصت بازیابی داشته باشد."),
        f("سیستم‌های توزیع‌شده", "Cache", "Cache latency و بار منبع را کاهش می‌دهد اما مشکل invalidation و stale data ایجاد می‌کند. TTL و strategy باید بر اساس نیاز داده انتخاب شوند."),
        f("شبکه", "TCP", "TCP اتصال‌گرا و قابل‌اعتماد است و با sequence، acknowledgement و congestion control تحویل مرتب داده را مدیریت می‌کند."),
        f("شبکه", "UDP", "UDP اتصال‌گرا نیست و تضمین تحویل و ترتیب ندارد، اما overhead کمتر و latency مناسب برای کاربردهایی مانند real-time دارد."),
        f("شبکه", "HTTP/2", "HTTP/2 multiplexing چند stream را روی یک connection ممکن می‌کند و header compression دارد؛ هدف آن کاهش overhead و latency در ارتباط وب است."),
        f("شبکه", "WebSocket", "WebSocket کانال دوطرفه پایدار روی یک اتصال فراهم می‌کند و برای ارتباط real-time مناسب است. احراز هویت و lifecycle اتصال باید مدیریت شود."),
        f("پایگاه داده", "Normalization", "Normalization با جدا کردن داده‌های تکراری از anomalyهای insert، update و delete جلوگیری می‌کند. denormalization گاهی برای read performance آگاهانه انجام می‌شود."),
        f("پایگاه داده", "Isolation", "سطوح isolation رفتار transactionهای همزمان را مشخص می‌کنند. انتخاب سطح بالاتر معمولاً consistency بیشتر و concurrency کمتر دارد."),
        f("پایگاه داده", "Query Plan", "Query optimizer بر اساس statistics و indexها plan اجرا انتخاب می‌کند. EXPLAIN برای یافتن scanهای غیرضروری و bottleneckهای query مهم است."),
        f("زبان‌های برنامه‌نویسی", "Type System", "type system مجموعه قوانین سازگاری انواع را کنترل می‌کند. static typing بسیاری از خطاها را پیش از اجرا آشکار می‌کند و inference می‌تواند annotation اضافی را کم کند."),
        f("زبان‌های برنامه‌نویسی", "Functional Programming", "در برنامه‌نویسی تابعی، pure function، immutability و composition برای کاهش side effect و ساده‌تر شدن reasoning استفاده می‌شوند."),
        f("همزمانی", "Race Condition", "Race condition وقتی رخ می‌دهد که نتیجه به ترتیب زمان‌بندی دسترسی‌های همزمان وابسته باشد. lock، actor، atomic operation یا طراحی immutable می‌تواند آن را کنترل کند."),
        f("همزمانی", "Deadlock", "Deadlock معمولاً با چرخه انتظار منابع رخ می‌دهد. ترتیب ثابت قفل‌ها، timeout و کاهش lock scope از راه‌های پیشگیری‌اند."),
        f("همزمانی", "Structured Concurrency", "Structured concurrency عمر coroutineها را به یک scope مشخص وابسته می‌کند تا cancellation و خطاها قابل‌مدیریت‌تر باشند."),
        f("کامپایلر", "AST", "Abstract Syntax Tree ساختار نحوی برنامه را به شکل درختی نمایش می‌دهد و پایه بسیاری از تحلیل‌ها، refactoringها و compiler transformationهاست."),
        f("کامپایلر", "Type Checking", "تحلیل معنایی پس از parse می‌تواند سازگاری انواع، scope و قوانین زبان را بررسی کند و خطاهای معنایی را پیش از اجرا گزارش دهد."),
        f("امنیت", "Authentication", "Authentication پاسخ به «چه کسی هستی؟» است؛ authorization پاسخ به «چه کاری اجازه داری؟». این دو نباید با هم اشتباه گرفته شوند."),
        f("امنیت", "Authorization", "مجوزدهی باید روی سمت قابل‌اعتماد سرور enforce شود. مخفی کردن دکمه در UI به‌تنهایی کنترل دسترسی نیست."),
        f("امنیت", "Secure Storage", "کلیدها و tokenهای حساس نباید در source code یا log قرار گیرند. در Android استفاده از سازوکارهای امن پلتفرم و حداقل‌سازی عمر secret اهمیت دارد."),
        f("امنیت", "Supply Chain", "وابستگی ثالث می‌تواند زنجیره تأمین نرم‌افزار را به خطر بیندازد. pin نسخه، بررسی provenance، به‌روزرسانی و اسکن dependencyها ریسک را کاهش می‌دهد."),
        f("مهندسی نرم‌افزار", "Refactoring", "Refactoring رفتار قابل‌مشاهده را حفظ می‌کند اما ساختار داخلی را بهتر می‌کند. تست regression امکان refactoring ایمن‌تر را فراهم می‌کند."),
        f("مهندسی نرم‌افزار", "Technical Debt", "Technical debt هزینه آینده تصمیم‌های سریع یا معماری نامناسب است. debt باید ثبت، اولویت‌بندی و با ارزش کسب‌وکار مقایسه شود."),
        f("مهندسی نرم‌افزار", "Observability", "Observability با logs، metrics و traces به فهم رفتار داخلی سیستم از روی خروجی‌ها کمک می‌کند. correlation ID برای دنبال کردن یک درخواست در چند سرویس مفید است."),
        f("مهندسی نرم‌افزار", "Performance", "بهینه‌سازی باید با measurement شروع شود. profiling و benchmark مشخص می‌کنند bottleneck واقعی کجاست؛ بهینه‌سازی حدسی می‌تواند پیچیدگی بی‌فایده ایجاد کند."),
        f("تست", "Test Pyramid", "تعداد تست‌های سریع unit معمولاً باید بیشتر از integration و end-to-end باشد. تست‌های end-to-end ارزشمندند اما کندتر و شکننده‌ترند."),
        f("تست", "Mocking", "Mock برای کنترل وابستگی خارجی مفید است اما mock بیش‌ازحد می‌تواند تست را به implementation گره بزند. تست behavior معمولاً پایدارتر است."),
        f("DevOps", "Container", "Container محیط اجرای برنامه و وابستگی‌های آن را قابل‌انتقال‌تر می‌کند. image کوچک و reproducible برای deployment بهتر است."),
        f("DevOps", "Deployment", "Blue-Green دو محیط نزدیک به هم فراهم می‌کند و rollback سریع را ممکن می‌سازد. Canary تغییر را ابتدا به درصد کوچکی از کاربران می‌دهد."),
        f("AI", "RAG", "RAG ابتدا اسناد مرتبط را retrieve می‌کند و سپس context را به مدل می‌دهد. کیفیت chunking، retrieval و citation روی کیفیت پاسخ اثر مستقیم دارند."),
        f("AI", "Hallucination", "مدل زبانی ممکن است پاسخ روان اما نادرست تولید کند. grounding، retrieval، ابزارهای قابل‌اعتماد و ارزیابی می‌توانند این ریسک را کاهش دهند."),
        f("AI", "Context Window", "Context window مقدار اطلاعاتی است که مدل در یک درخواست می‌تواند پردازش کند. فشرده‌سازی، خلاصه‌سازی و retrieval برای کنترل context مفیدند."),
        f("AI", "Prompt Injection", "متن ورودی می‌تواند تلاش کند دستورهای سیستم را منحرف کند. جداسازی داده از دستور، محدودیت ابزار و validation خروجی از دفاع‌های مهم‌اند."),
        f("AI", "Guardrails", "Guardrail می‌تواند ورودی، خروجی، ابزار و مجوزها را کنترل کند. امنیت نباید فقط به prompt وابسته باشد."),
        f("AI", "Tool Security", "هر ابزار باید schema، permission، timeout و محدودیت دامنه داشته باشد. ابزارهای خطرناک باید نیازمند تأیید صریح یا سطح دسترسی جداگانه باشند."),
        f("AI", "Memory", "حافظه دستیار باید بین fact، preference، conversation summary و transient state تفاوت بگذارد. اطلاعات نامطمئن نباید بدون منبع به عنوان حقیقت دائمی ذخیره شوند."),
        f("AI", "Planning", "برنامه‌ریزی عامل باید هدف را به گام‌های قابل‌بررسی تقسیم کند و بعد از هر ابزار نتیجه را ارزیابی کند. سقف گام و شرط توقف از loop بی‌نهایت جلوگیری می‌کند."),
        f("Python", "Asyncio", "asyncio برای I/O همزمان در یک event loop مناسب است. کار CPU-bound سنگین باید با راهکار مناسب از event loop جدا شود."),
        f("JavaScript", "Event Loop", "JavaScript در محیط‌های رایج event loop برای مدیریت کارهای asynchronous دارد. Promise و async/await خوانایی مدیریت عملیات غیرهمزمان را بهتر می‌کنند."),
        f("C++", "RAII", "RAII عمر resource را به عمر object متصل می‌کند و cleanup را حتی هنگام exception قابل‌اعتمادتر می‌سازد."),
        f("SQL", "Window Function", "Window function محاسبه را روی مجموعه‌ای از ردیف‌های مرتبط انجام می‌دهد بدون اینکه ردیف‌ها را مانند GROUP BY یکی کند. برای ranking و running total کاربرد دارد."),
        f("SQL", "CTE", "Common Table Expression با WITH queryهای پیچیده را خواناتر و قابل‌ترکیب‌تر می‌کند و در برخی پایگاه‌های داده برای recursive query نیز استفاده می‌شود.")
    )

    private val advancedCoding: List<EmbeddedFact> = listOf(
        f("الگوریتم", "جست‌وجو", "Binary Search روی داده مرتب در هر مرحله فضای جست‌وجو را تقریباً نصف می‌کند و زمان O(log n) دارد. Hashing برای lookup سریع مناسب است اما به برخوردها و کیفیت تابع hash وابسته است."),
        f("الگوریتم", "مرتب‌سازی", "Merge Sort زمان O(n log n) دارد و پایدار است؛ Quick Sort میانگین O(n log n) و در بدترین حالت O(n²) دارد؛ Heap Sort زمان O(n log n) دارد."),
        f("الگوریتم", "گراف", "BFS برای پیمایش لایه‌ای و کوتاه‌ترین مسیر در گراف بدون وزن مناسب است؛ DFS برای پیمایش عمقی، تشخیص چرخه و مسائل ساختاری کاربرد دارد؛ Dijkstra برای یال‌های با وزن نامنفی مناسب است."),
        f("الگوریتم", "Dynamic Programming", "برنامه‌ریزی پویا مسئله را به زیرمسئله‌های هم‌پوشان تقسیم می‌کند و نتایج را ذخیره می‌کند. دو الگوی رایج top-down با memoization و bottom-up با tabulation هستند."),
        f("الگوریتم", "Greedy", "روش حریصانه در هر مرحله بهترین انتخاب محلی را انجام می‌دهد. برای معتبر بودن باید ساختار مسئله تضمین کند که انتخاب‌های محلی به جواب بهینه منتهی می‌شوند."),
        f("الگوریتم", "Backtracking", "Backtracking فضای جواب را مرحله‌به‌مرحله می‌سازد و هنگام نقض محدودیت به عقب برمی‌گردد. pruning می‌تواند تعداد حالت‌های بررسی‌شده را کاهش دهد."),
        f("ساختمان داده", "Tree", "درخت ساختاری بدون چرخه با یک ریشه در حالت ریشه‌دار است. BST جست‌وجو را بر اساس ترتیب کلید انجام می‌دهد و در حالت متوازن عملیات اصلی آن O(log n) است."),
        f("ساختمان داده", "Heap", "Heap یک درخت تقریباً کامل با خاصیت اولویت است. Min-Heap کمترین عنصر را در ریشه و Max-Heap بیشترین عنصر را در ریشه نگه می‌دارد."),
        f("ساختمان داده", "Trie", "Trie برای نگهداری رشته‌ها بر اساس پیشوندها مناسب است و می‌تواند جست‌وجوی prefix را مستقل از تعداد کل کلمات سریع کند."),
        f("برنامه‌نویسی", "Generic", "Generics امکان نوشتن الگوریتم و ساختار داده مستقل از نوع را می‌دهد و در Kotlin با محدودیت‌های type می‌توان دامنه نوع‌ها را کنترل کرد."),
        f("برنامه‌نویسی", "Exception", "استثنا برای خطاهای غیرعادی جریان استفاده می‌شود. خطاهای قابل پیش‌بینی بهتر است با نتیجه صریح و قابل بررسی مدل شوند و استثناها بی‌دلیل بلعیده نشوند."),
        f("برنامه‌نویسی", "Immutability", "داده تغییرناپذیر باعث کاهش state مشترک و بسیاری از race conditionها می‌شود. در سیستم‌های concurrent، immutable state معمولاً ساده‌تر و قابل‌اعتمادتر است."),
        f("برنامه‌نویسی", "Dependency Injection", "Dependency Injection وابستگی‌ها را از داخل کلاس جدا می‌کند و testability و تعویض implementation را بهتر می‌کند. Constructor injection معمولاً ساده و شفاف است."),
        f("Kotlin", "Data Class", "data class برای مدل‌های داده مناسب است و equals، hashCode، toString و componentها را بر اساس properties اصلی تولید می‌کند."),
        f("Kotlin", "Sealed Class", "sealed class یا sealed interface مجموعه حالت‌های محدود و قابل‌شناختی را مدل می‌کند و when می‌تواند exhaustiveness آن را بررسی کند."),
        f("Kotlin", "Flow", "Flow یک جریان asynchronous از مقادیر است. collect مصرف‌کننده جریان است و operatorهایی مانند map، filter و combine برای تبدیل و ترکیب داده کاربرد دارند."),
        f("Kotlin", "StateFlow", "StateFlow یک state observable و hot است که آخرین مقدار را نگه می‌دارد. برای state رابط کاربری در معماری‌های reactive مناسب است."),
        f("Compose", "State", "در Compose، state منبع حقیقت UI است. state hoisting یعنی انتقال state به بالاترین سطحی که به آن نیاز دارد تا اجزا قابل‌استفاده مجدد و قابل‌آزمون‌تر شوند."),
        f("Compose", "Recomposition", "Recomposition اجرای دوباره بخش‌هایی از UI در پاسخ به تغییر state است. باید از side effectهای ناخواسته در body composable جلوگیری کرد."),
        f("Android", "ViewModel", "ViewModel state مرتبط با UI را در برابر تغییر configuration حفظ می‌کند. منطق طولانی‌مدت یا I/O بهتر است در لایه مناسب repository/domain مدیریت شود."),
        f("Android", "Room", "Room لایه abstraction روی SQLite است و Entity، DAO و Database اجزای اصلی آن هستند. queryهای زمان‌بر نباید روی main thread اجرا شوند."),
        f("Android", "WorkManager", "WorkManager برای کارهای پس‌زمینه قابل‌اعتماد و قابل‌تعویق مناسب است و می‌تواند constraint و retry داشته باشد."),
        f("Android", "Intent", "Intent برای درخواست عملیات یا جابه‌جایی بین componentها استفاده می‌شود. implicit intent بر اساس action و data و explicit intent یک component مشخص را هدف می‌گیرد."),
        f("معماری", "Repository", "Repository دسترسی به داده را از منطق دامنه جدا می‌کند و می‌تواند منبع local و remote را پشت یک interface پنهان کند."),
        f("معماری", "State Machine", "ماشین حالت متناهی رفتار را به stateها و transitionهای مشخص تقسیم می‌کند و برای UI، workflow و مدیریت وضعیت‌های پیچیده مناسب است."),
        f("معماری", "Event Driven", "در معماری رویدادمحور، اجزا با eventهای قابل‌انتشار ارتباط دارند. این روش coupling را کاهش می‌دهد اما نیازمند مدیریت ترتیب، تکرار و idempotency است."),
        f("API", "REST", "REST منابع را با URI و عملیات HTTP مدل می‌کند. API خوب باید قرارداد ورودی، خروجی، خطا، احراز هویت و versioning مشخص داشته باشد."),
        f("API", "JSON", "JSON قالب متنی ساخت‌یافته برای object، array، string، number، boolean و null است. ورودی JSON خارجی باید قبل از استفاده validate شود."),
        f("امنیت", "Threat Modeling", "Threat modeling یعنی دارایی‌ها، مرز اعتماد، مهاجم، مسیرهای حمله و پیامدها را قبل از پیاده‌سازی بررسی کنیم. STRIDE یک چارچوب رایج برای دسته‌بندی تهدیدهاست."),
        f("امنیت", "Least Privilege", "هر component باید فقط حداقل مجوز لازم را داشته باشد. کاهش permission سطح حمله را کم می‌کند و خطای یک جزء را محدودتر می‌سازد."),
        f("امنیت", "Injection", "SQL Injection، Command Injection و XSS زمانی رخ می‌دهند که داده کنترل‌نشده کاربر به عنوان syntax تفسیر شود. parameterization و encoding مناسب از دفاع‌های اصلی‌اند."),
        f("امنیت", "Cryptography", "رمزنگاری متقارن برای encryption سریع و کلید مشترک مناسب است؛ رمزنگاری نامتقارن برای تبادل کلید و امضا کاربرد دارد. hash رمزنگاری‌شده یک digest یک‌طرفه است."),
        f("Git", "Rebase", "Rebase commitهای یک branch را روی پایه جدید بازپخش می‌کند و تاریخچه خطی‌تری می‌سازد. روی branch مشترک باید با احتیاط استفاده شود."),
        f("Git", "Merge Conflict", "Conflict زمانی رخ می‌دهد که Git نتواند تغییرات را خودکار ترکیب کند. باید بخش‌های متعارض را آگاهانه انتخاب کرد و سپس تست را اجرا کرد."),
        f("تست", "Property Based Testing", "در property-based testing به‌جای چند مثال ثابت، ورودی‌های متعدد تولید می‌شوند و یک invariant بررسی می‌شود؛ برای الگوریتم‌ها و parserها مفید است."),
        f("تست", "Regression", "Regression test بررسی می‌کند تغییر جدید رفتار قبلی را خراب نکرده باشد. هر bug مهم بهتر است پس از رفع، یک تست بازدارنده داشته باشد."),
        f("دیباگ", "Root Cause", "رفع درست باگ باید علت ریشه‌ای را هدف بگیرد، نه فقط علامت را پنهان کند. بازتولید، کوچک‌کردن مثال و بررسی invariantها ابزارهای مهم هستند."),
        f("مهندسی نرم‌افزار", "Code Review", "Code review باید روی correctness، امنیت، خوانایی، تست‌پذیری، پیچیدگی و اثر تغییر تمرکز کند؛ نه صرفاً سلیقه قالب‌بندی."),
        f("مهندسی نرم‌افزار", "CI", "Continuous Integration تغییرات را خودکار build و test می‌کند تا خطا زود آشکار شود. lint، unit test و build reproducibility بخش‌های مهم CI هستند."),
        f("مهندسی نرم‌افزار", "Build Reproducibility", "Build قابل‌تکرار یعنی با ورودی و ابزار یکسان خروجی قابل پیش‌بینی تولید شود. pin کردن نسخه dependencyها و ثبت محیط build به این هدف کمک می‌کند."),
        f("هوش مصنوعی", "Fine Tuning", "Fine-tuning پارامترهای مدل را با داده هدف تنظیم می‌کند. کیفیت داده، جلوگیری از overfitting و ارزیابی روی داده جداگانه ضروری‌اند."),
        f("هوش مصنوعی", "Embedding", "Embedding نمایش برداری یک متن یا شیء است که شباهت معنایی را در فضای برداری قابل اندازه‌گیری می‌کند و در retrieval و clustering کاربرد دارد."),
        f("هوش مصنوعی", "Tool Calling", "در tool calling مدل تصمیم می‌گیرد یک ابزار ساختاریافته را با آرگومان مشخص فراخوانی کند. اعتبارسنجی آرگومان و محدود کردن مجوز ابزار برای امنیت ضروری است."),
        f("هوش مصنوعی", "Agent", "Agent چرخه‌ای از درک هدف، برنامه‌ریزی، استفاده از ابزار، مشاهده نتیجه و اصلاح برنامه دارد. کنترل حلقه و محدودیت مجوزها برای جلوگیری از رفتار ناخواسته لازم است."),
        f("هوش مصنوعی", "Evaluation", "ارزیابی مدل باید با مجموعه تست ثابت، معیارهای قابل‌اندازه‌گیری و نمونه‌های خطای واقعی انجام شود. یک پاسخ خوب نباید فقط بر اساس چند مثال انتخاب شود."),
        f("کامپایلر", "Compiler", "کامپایلر معمولاً منبع را تحلیل نحوی و معنایی می‌کند، یک نمایش میانی می‌سازد، بهینه‌سازی انجام می‌دهد و خروجی هدف تولید می‌کند."),
        f("کامپایلر", "Parser", "Parser متن را بر اساس grammar به ساختار نحوی تبدیل می‌کند. Lexer توکن‌ها را تولید می‌کند و parser روابط و ساختار آنها را بررسی می‌کند."),
        f("پایگاه داده", "Transaction", "Transaction مجموعه‌ای از عملیات است که باید ویژگی‌های ACID را تا حد مناسب تضمین کند: atomicity، consistency، isolation و durability."),
        f("پایگاه داده", "Index", "Index ساختار کمکی برای سریع‌تر شدن query است. هر index هزینه فضای ذخیره‌سازی و معمولاً هزینه عملیات write دارد و باید بر اساس query pattern انتخاب شود."),
        f("شبکه", "TLS", "TLS کانال ارتباطی را رمزنگاری و اصالت endpoint را با گواهی‌ها بررسی می‌کند. اعتبارسنجی certificate نباید غیرفعال شود."),
        f("سیستم‌عامل", "Process و Thread", "Process فضای آدرس مستقل دارد؛ Thread مسیر اجرای درون process است و منابع process را به اشتراک می‌گذارد. همزمانی نیازمند مدیریت synchronization و lifecycle است.")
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
            searchEmbeddedCoding(text).isNotEmpty() ||
            expertCoding.any { fact -> normalize(fact.title + " " + fact.text).contains(normalize(text)) } ||
            searchAdvancedCoding(text).isNotEmpty() ||
            ShaynKnowledgeBase.search(text, 1).isNotEmpty() ||
            ShaynKnowledgeRouter.route(text) != null ->
            ShaynIntent.KNOWLEDGE_QUERY
        else -> ShaynIntent.UNKNOWN
    }


    private fun searchEmbeddedCoding(text: String): List<EmbeddedFact> {
        val q = normalize(text)
        val tokens = q.split(" ").filter { it.length >= 2 }
        return embeddedCoding
            .map { fact ->
                val haystack = normalize(fact.domain + " " + fact.title + " " + fact.text)
                fact to tokens.count { haystack.contains(it) }
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(3)
            .map { it.first }
    }

    private fun searchAdvancedCoding(text: String): List<EmbeddedFact> {
        val q = normalize(text)
        val tokens = q.split(" ").filter { it.length >= 2 }
        return advancedCoding.map { fact ->
            val haystack = normalize(fact.domain + " " + fact.title + " " + fact.text)
            fact to tokens.count { haystack.contains(it) }
        }.filter { it.second > 0 }.sortedByDescending { it.second }.take(4).map { it.first }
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
