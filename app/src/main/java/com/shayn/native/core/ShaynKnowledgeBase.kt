package com.shayn.app.core

data class ShaynKnowledgeEntry(
    val id: String,
    val domain: String,
    val subdomain: String,
    val title: String,
    val aliases: List<String>,
    val summary: String,
    val facts: List<String> = emptyList(),
    val related: List<String> = emptyList()
)

/**
 * Shayn's original built-in knowledge seed.
 *
 * This is a local, structured knowledge base: concepts, definitions, relations,
 * formulas and terminology. It is intentionally original rather than a copy of
 * copyrighted books/atlases. The atlas layer stores structured scientific
 * relationships and can be expanded without changing the app architecture.
 */
object ShaynKnowledgeBase {
    const val version = "2026.1"

    val seedEntries: List<ShaynKnowledgeEntry> = listOf(
        ShaynKnowledgeEntry("math.algebra","علوم پایه","ریاضیات و آمار","جبر",
            listOf("معادله","عبارت جبری"),
            "جبر شاخه‌ای از ریاضیات است که کمیت‌ها و روابط را با نمادها و متغیرها نمایش می‌دهد.",
            listOf("معادله گزاره‌ای است که برابری دو عبارت را بیان می‌کند.","حل معادله یعنی یافتن مقادیری که برابری را برقرار می‌کنند."),
            listOf("math.functions","math.statistics")),
        ShaynKnowledgeEntry("math.calculus","علوم پایه","ریاضیات و آمار","حساب دیفرانسیل و انتگرال",
            listOf("حسابان","calculus"),
            "حسابان ابزار مطالعه تغییر، نرخ تغییر، تجمع و مساحت است.",
            listOf("مشتق نرخ تغییر موضعی یک تابع است.","انتگرال معین را می‌توان به‌عنوان انباشت کمیت در یک بازه تفسیر کرد."),
            listOf("math.functions","physics.mechanics")),
        ShaynKnowledgeEntry("math.statistics","علوم پایه","ریاضیات و آمار","آمار",
            listOf("statistical science"),
            "آمار به گردآوری، توصیف، تحلیل و استنباط از داده‌ها می‌پردازد.",
            listOf("میانگین مجموع داده‌ها تقسیم بر تعداد داده‌هاست.","میانه مقدار میانی داده‌های مرتب‌شده است.","همبستگی رابطه آماری بین تغییرات دو متغیر را توصیف می‌کند."),
            listOf("math.probability")),
        ShaynKnowledgeEntry("physics.mechanics","علوم پایه","فیزیک","مکانیک کلاسیک",
            listOf("نیوتن","مکانیک"),
            "مکانیک کلاسیک حرکت اجسام و نیروهای مؤثر بر آنها را در محدوده کاربرد کلاسیک بررسی می‌کند.",
            listOf("قانون دوم نیوتن در قالب F=ma بیان می‌شود.","تکانه برابر جرم ضربدر سرعت است.","انرژی جنبشی برابر یک دوم جرم ضربدر مربع سرعت است."),
            listOf("math.calculus","physics.energy")),
        ShaynKnowledgeEntry("physics.energy","علوم پایه","فیزیک","انرژی",
            listOf("energy"),
            "انرژی کمیتی فیزیکی مرتبط با توانایی ایجاد تغییر یا انجام کار است.",
            listOf("انرژی کل یک سیستم بسته در چارچوب‌های معمول فیزیکی پایسته است.","انرژی می‌تواند بین شکل‌های مختلف مانند جنبشی، پتانسیل، گرمایی و شیمیایی تبدیل شود."),
            listOf("physics.mechanics","physics.thermo")),
        ShaynKnowledgeEntry("physics.relativity","حوزه‌های پیشرفته","نسبیت","نسبیت",
            listOf("نسبیت خاص","نسبیت عام"),
            "نظریه نسبیت چارچوبی برای فضا، زمان، حرکت و گرانش در سرعت‌های بالا و میدان‌های گرانشی است.",
            listOf("نسبیت خاص بر چارچوب‌های لَخت و سرعت نور استوار است.","نسبیت عام گرانش را به هندسه فضا-زمان مرتبط می‌کند."),
            listOf("physics.mechanics","physics.cosmology")),
        ShaynKnowledgeEntry("physics.quantum","حوزه‌های پیشرفته","مکانیک کوانتومی","مکانیک کوانتومی",
            listOf("کوانتوم","quantum mechanics"),
            "مکانیک کوانتومی چارچوب بنیادی توصیف سامانه‌های فیزیکی در مقیاس‌های میکروسکوپی است.",
            listOf("حالت کوانتومی با بردار یا تابع موج نمایش داده می‌شود.","اندازه‌گیری می‌تواند نتیجه‌های احتمالی داشته باشد.","اصل عدم قطعیت محدودیتی بنیادی بر هم‌زمانی برخی اندازه‌گیری‌هاست."),
            listOf("quantum.information","physics.relativity")),
        ShaynKnowledgeEntry("physics.cosmology","علوم پایه","نجوم و اخترفیزیک","کیهان‌شناسی",
            listOf("cosmology"),
            "کیهان‌شناسی علمی به ساختار، تاریخ و تحول کیهان در مقیاس بزرگ می‌پردازد.",
            listOf("مدل استاندارد کیهان‌شناسی شامل انبساط کیهان و اجزایی مانند ماده و انرژی تاریک است."),
            listOf("physics.relativity","astronomy.stars")),
        ShaynKnowledgeEntry("chemistry.atom","علوم پایه","شیمی","ساختار اتم",
            listOf("اتم","الکترون","پروتون","نوترون"),
            "اتم واحد بنیادی ماده در شیمی است و هسته‌ای شامل پروتون و نوترون و ناحیه‌ای برای الکترون‌ها دارد.",
            listOf("عدد اتمی تعداد پروتون‌های هسته است.","ایزوتوپ‌ها تعداد پروتون یکسان و تعداد نوترون متفاوت دارند."),
            listOf("chemistry.bond","chemistry.periodic")),
        ShaynKnowledgeEntry("chemistry.bond","علوم پایه","شیمی","پیوند شیمیایی",
            listOf("پیوند یونی","پیوند کووالانسی"),
            "پیوند شیمیایی برهم‌کنش‌هایی است که اتم‌ها و یون‌ها را در ساختارهای شیمیایی کنار هم نگه می‌دارد.",
            listOf("پیوند کووالانسی با اشتراک الکترون مرتبط است.","پیوند یونی با جاذبه الکترواستاتیکی یون‌های با بار مخالف مرتبط است."),
            listOf("chemistry.atom")),
        ShaynKnowledgeEntry("biology.cell","زیست و پزشکی","زیست‌شناسی سلولی و مولکولی","سلول",
            listOf("cell"),
            "سلول کوچک‌ترین واحد سازمان‌یافته‌ای است که ویژگی‌های حیات را در سامانه‌های سلولی نشان می‌دهد.",
            listOf("سلول‌های پروکاریوتی هسته محصور با غشا ندارند.","سلول‌های یوکاریوتی دارای هسته محصور با غشا هستند."),
            listOf("biology.dna","biology.metabolism")),
        ShaynKnowledgeEntry("biology.dna","زیست و پزشکی","ژنتیک","DNA",
            listOf("دی‌ان‌ای","اسید دئوکسی‌ریبونوکلئیک"),
            "DNA مولکولی است که اطلاعات ژنتیکی بسیاری از جانداران را ذخیره می‌کند.",
            listOf("DNA از نوکلئوتیدها ساخته شده است.","در DNA دو رشته‌ای، جفت‌شدن مکمل بازها به سازمان‌دهی اطلاعات کمک می‌کند."),
            listOf("biology.cell","biology.genetics")),
        ShaynKnowledgeEntry("biology.genetics","زیست و پزشکی","ژنتیک","ژنتیک",
            listOf("وراثت"),
            "ژنتیک مطالعه ژن‌ها، وراثت و تنوع زیستی است.",
            listOf("ژن واحدی از اطلاعات وراثتی است که در یک زمینه زیستی می‌تواند بر یک یا چند ویژگی اثر بگذارد.","ژنوتیپ مجموعه اطلاعات ژنتیکی و فنوتیپ ویژگی‌های مشاهده‌شده حاصل از برهم‌کنش ژن و محیط است."),
            listOf("biology.dna","biology.evolution")),
        ShaynKnowledgeEntry("biology.evolution","زیست و پزشکی","زیست‌شناسی","تکامل زیستی",
            listOf("evolution"),
            "تکامل زیستی تغییر ویژگی‌های وراثتی جمعیت‌ها در نسل‌های پی‌درپی است.",
            listOf("انتخاب طبیعی یکی از سازوکارهای مهم تغییر فراوانی صفات در جمعیت‌هاست.","تنوع ژنتیکی ماده خام بسیاری از فرایندهای تکاملی است."),
            listOf("biology.genetics","biology.ecology")),
        ShaynKnowledgeEntry("biology.neuron","زیست و پزشکی","علوم اعصاب","نورون",
            listOf("سلول عصبی","neuron"),
            "نورون سلولی تخصص‌یافته برای دریافت، پردازش و انتقال پیام‌های عصبی است.",
            listOf("دندریت‌ها معمولاً در دریافت ورودی نقش دارند.","آکسون می‌تواند پیام الکتریکی را به فاصله دور منتقل کند."),
            listOf("biology.brain","biology.synapse")),
        ShaynKnowledgeEntry("medicine.anatomy","زیست و پزشکی","آناتومی و فیزیولوژی","آناتومی انسان",
            listOf("بدن انسان","اندام‌ها"),
            "آناتومی مطالعه ساختار بدن و روابط میان بخش‌های آن است.",
            listOf("سامانه‌های اصلی بدن شامل عصبی، قلبی‌عروقی، تنفسی، گوارشی، ادراری، عضلانی‌اسکلتی و دیگر سامانه‌ها هستند."),
            listOf("medicine.physiology")),
        ShaynKnowledgeEntry("medicine.physiology","زیست و پزشکی","آناتومی و فیزیولوژی","فیزیولوژی",
            listOf("عملکرد بدن"),
            "فیزیولوژی مطالعه عملکرد طبیعی سلول‌ها، بافت‌ها، اندام‌ها و سامانه‌های بدن است.",
            listOf("هم‌ایستایی توانایی بدن برای حفظ شرایط داخلی در محدوده‌های سازگار با عملکرد است."),
            listOf("medicine.anatomy")),
        ShaynKnowledgeEntry("cs.algorithm","کامپیوتر و فناوری","الگوریتم‌ها و ساختمان داده","الگوریتم",
            listOf("algorithm"),
            "الگوریتم دنباله‌ای مشخص از مراحل برای حل مسئله یا انجام محاسبه است.",
            listOf("پیچیدگی زمانی رشد هزینه محاسباتی نسبت به اندازه ورودی را توصیف می‌کند.","ساختمان داده برای سازمان‌دهی و دسترسی مؤثر به داده‌ها استفاده می‌شود."),
            listOf("cs.datastructures")),
        ShaynKnowledgeEntry("cs.ai","کامپیوتر و فناوری","هوش مصنوعی و یادگیری ماشین","هوش مصنوعی",
            listOf("AI","هوش مصنوعی"),
            "هوش مصنوعی مجموعه‌ای از روش‌ها برای ساخت سامانه‌هایی است که وظایف نیازمند ادراک، استدلال، یادگیری یا تصمیم‌گیری را انجام می‌دهند.",
            listOf("یادگیری ماشین زیرحوزه‌ای از هوش مصنوعی است.","مدل یادگیری ماشین الگوهایی را از داده یا بازخورد استخراج می‌کند."),
            listOf("cs.ml","cs.agents")),
        ShaynKnowledgeEntry("cs.ml","کامپیوتر و فناوری","هوش مصنوعی و یادگیری ماشین","یادگیری ماشین",
            listOf("machine learning","ML"),
            "یادگیری ماشین روش‌هایی را برای یادگیری الگو یا نگاشت از داده و تجربه ارائه می‌کند.",
            listOf("یادگیری نظارت‌شده از نمونه‌های دارای برچسب استفاده می‌کند.","یادگیری بدون نظارت ساختار داده را بدون برچسب هدف صریح بررسی می‌کند.","بیش‌برازش زمانی رخ می‌دهد که مدل روی داده آموزشی بیش از حد تخصص پیدا کند و تعمیم ضعیف شود."),
            listOf("cs.ai","cs.deep")),
        ShaynKnowledgeEntry("cs.deep","کامپیوتر و فناوری","یادگیری عمیق","یادگیری عمیق",
            listOf("deep learning"),
            "یادگیری عمیق از شبکه‌های عصبی چندلایه برای یادگیری نمایش‌ها و نگاشت‌های پیچیده استفاده می‌کند.",
            listOf("شبکه‌های عصبی کانولوشنی برای بسیاری از مسائل داده‌های مکانی کاربرد دارند.","ترنسفورمرها بر سازوکار توجه برای مدل‌سازی وابستگی‌های ورودی تکیه می‌کنند."),
            listOf("cs.ai","cs.nlp")),
        ShaynKnowledgeEntry("cs.nlp","کامپیوتر و فناوری","پردازش زبان طبیعی","پردازش زبان طبیعی",
            listOf("NLP","زبان طبیعی"),
            "پردازش زبان طبیعی مطالعه و مهندسی روش‌های پردازش و تولید زبان انسانی توسط رایانه است.",
            listOf("توکن‌سازی، نمایش متن، استخراج اطلاعات و تولید متن از مسائل رایج NLP هستند."),
            listOf("cs.ai","cs.deep")),
        ShaynKnowledgeEntry("cs.security","کامپیوتر و فناوری","امنیت سایبری","امنیت سایبری",
            listOf("امنیت اطلاعات","cybersecurity"),
            "امنیت سایبری به حفاظت از سامانه‌ها، شبکه‌ها و داده‌ها در برابر دسترسی یا تغییر و اختلال نامجاز می‌پردازد.",
            listOf("محرمانگی، تمامیت و دسترس‌پذیری سه هدف کلاسیک امنیت اطلاعات هستند."),
            listOf("cs.crypto","cs.network")),
        ShaynKnowledgeEntry("cs.crypto","کامپیوتر و فناوری","رمزنگاری","رمزنگاری",
            listOf("cryptography"),
            "رمزنگاری روش‌های ریاضی برای حفاظت از اطلاعات و برقراری ویژگی‌هایی مانند محرمانگی و تمامیت فراهم می‌کند.",
            listOf("رمزنگاری متقارن معمولاً از یک کلید مشترک استفاده می‌کند.","رمزنگاری نامتقارن از جفت کلیدهای مرتبط استفاده می‌کند."),
            listOf("cs.security")),
        ShaynKnowledgeEntry("engineering.control","مهندسی","کنترل و اتوماسیون","مهندسی کنترل",
            listOf("control systems"),
            "مهندسی کنترل طراحی سامانه‌هایی برای تنظیم رفتار یک فرایند بر اساس اندازه‌گیری و بازخورد است.",
            listOf("حلقه بسته از بازخورد برای اصلاح رفتار سیستم استفاده می‌کند.","کنترل‌کننده PID شامل مؤلفه‌های تناسبی، انتگرالی و مشتقی است."),
            listOf("engineering.electrical","engineering.systems")),
        ShaynKnowledgeEntry("engineering.energy","مهندسی","انرژی","مهندسی انرژی",
            listOf("سیستم انرژی"),
            "مهندسی انرژی به تولید، تبدیل، انتقال، ذخیره و مصرف انرژی می‌پردازد.",
            listOf("بازده نسبت خروجی مفید به ورودی است.","ذخیره‌سازی انرژی می‌تواند الکتروشیمیایی، مکانیکی، حرارتی یا شکل‌های دیگر باشد."),
            listOf("physics.energy","engineering.environment")),
        ShaynKnowledgeEntry("economics.inflation","علوم انسانی و اجتماعی","اقتصاد","تورم",
            listOf("inflation"),
            "تورم افزایش پایدار سطح عمومی قیمت‌ها در طول زمان است.",
            listOf("تورم با کاهش قدرت خرید واحد پول همراه است.","شاخص قیمت مصرف‌کننده یکی از معیارهای رایج اندازه‌گیری تغییر قیمت سبد مصرفی است."),
            listOf("economics.macro")),
        ShaynKnowledgeEntry("philosophy.logic","علوم انسانی و اجتماعی","منطق","منطق",
            listOf("logic"),
            "منطق مطالعه ساختار استدلال و شرایط اعتبار استنتاج است.",
            listOf("استدلال معتبر از مقدمات خود به نتیجه‌ای می‌رسد که از نظر ساختاری الزام‌آور است."),
            listOf("math.algebra")),
        ShaynKnowledgeEntry("geography.earth","علوم پایه","زمین‌شناسی","زمین",
            listOf("سیاره زمین","Earth"),
            "زمین یک سیاره سنگی با سامانه‌های پویا مانند جو، آب‌کره، سنگ‌کره و زیست‌کره است.",
            listOf("چرخه سنگ شامل فرایندهای تشکیل، دگرگونی و فرسایش و رسوب‌گذاری سنگ‌هاست."),
            listOf("geography.climate","geology.tectonics")),
        ShaynKnowledgeEntry("astronomy.solar","علوم پایه","نجوم و اخترفیزیک","منظومه شمسی",
            listOf("سیارات","خورشید"),
            "منظومه شمسی سامانه‌ای با خورشید در مرکز گرانشی اصلی و مجموعه‌ای از سیارات، سیارات کوتوله، اجرام کوچک و غبار است.",
            listOf("چهار سیاره درونی عمدتاً سنگی‌اند.","سیارات بیرونی عمدتاً غول‌های گازی یا یخی‌اند."),
            listOf("physics.cosmology")),
        ShaynKnowledgeEntry("environment.climate","علوم جوی و اقلیم","اقلیم","تغییر اقلیم",
            listOf("گرمایش جهانی","climate change"),
            "تغییر اقلیم تغییر بلندمدت در الگوهای آب‌وهوایی و سامانه اقلیمی است.",
            listOf("افزایش غلظت گازهای گلخانه‌ای ناشی از فعالیت انسانی عامل اصلی گرمایش مشاهده‌شده در دوره معاصر است.","اقلیم با آب‌وهوا یکسان نیست؛ آب‌وهوا وضعیت کوتاه‌مدت جو و اقلیم الگوی بلندمدت است."),
            listOf("environment.energy")),
        ShaynKnowledgeEntry("data.database","کامپیوتر و فناوری","پایگاه داده","پایگاه داده",
            listOf("database","DB"),
            "پایگاه داده سامانه‌ای سازمان‌یافته برای ذخیره، مدیریت و بازیابی داده است.",
            listOf("مدل رابطه‌ای داده را در جدول‌های مرتبط سازمان می‌دهد.","شاخص‌ها می‌توانند بازیابی برخی پرس‌وجوها را سریع‌تر کنند."),
            listOf("cs.algorithm")),
        ShaynKnowledgeEntry("systems.distributed","کامپیوتر و فناوری","سیستم‌های توزیع‌شده","سیستم توزیع‌شده",
            listOf("distributed systems"),
            "سیستم توزیع‌شده مجموعه‌ای از اجزای مستقل است که از طریق شبکه برای ارائه یک خدمت یا محاسبه هماهنگ می‌شوند.",
            listOf("تأخیر شبکه، خرابی جزئی و همزمانی از چالش‌های بنیادی این سامانه‌ها هستند."),
            listOf("cs.network","cs.cloud"))
    )

    val entries: List<ShaynKnowledgeEntry> = seedEntries + ShaynKnowledgeVolume.entries + ShaynScientificKnowledge.entries

    private val normalizedEntries = entries.associateBy { it.id }

    fun search(query: String, limit: Int = 5): List<ShaynKnowledgeEntry> {
        val q = normalize(query)
        if (q.isBlank()) return emptyList()
        return entries.map { entry ->
            val haystack = normalize(
                listOf(entry.title, entry.domain, entry.subdomain, entry.aliases.joinToString(" "), entry.summary)
                    .joinToString(" ")
            )
            val tokens = q.split(" ").filter { it.length > 1 }
            val score = tokens.sumOf { token -> if (haystack.contains(token)) 2 else 0 } +
                if (haystack.contains(q)) 8 else 0
            entry to score
        }.filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    fun get(id: String): ShaynKnowledgeEntry? = normalizedEntries[id]

    fun normalize(value: String): String =
        value.trim()
            .lowercase()
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace('ة', 'ه')
            .replace(Regex("\\s+"), " ")
}
