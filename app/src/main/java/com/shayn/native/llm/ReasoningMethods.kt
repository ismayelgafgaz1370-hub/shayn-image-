package com.shayn.app.llm

enum class ReasoningMethod {
    DEDUCTIVE,
    INDUCTIVE,
    ABDUCTIVE,
    BAYESIAN,
    CAUSAL,
    DECISION,
    GAME_THEORETIC,
    EPISTEMIC,
    SCIENTIFIC,
    NON_MONOTONIC,
    MENTAL_MODEL,
    PLAN_AND_SOLVE,
    SELF_ASK,
    REACT,
    REFLECTIVE
}

data class ReasoningSelection(
    val method: ReasoningMethod,
    val instruction: String
)

class ReasoningMethodSelector {
    fun select(text: String): ReasoningSelection {
        val t = text.trim()
        fun has(vararg patterns: String) = patterns.any { Regex(it, RegexOption.IGNORE_CASE).containsMatchIn(t) }

        return when {
            has("اگر.*آنگاه|نتیجه.*مقدم|اثبات|منطقی|قیاس|deduct") ->
                ReasoningSelection(ReasoningMethod.DEDUCTIVE, "از قواعد و مقدمات به نتیجه برس؛ اعتبار هر گام را بررسی کن.")
            has("نمونه|مثال.*نتیجه|تجربه.*عمومی|استقرا|induct") ->
                ReasoningSelection(ReasoningMethod.INDUCTIVE, "از شواهد و نمونه‌ها الگو استخراج کن و میزان تعمیم‌پذیری را بسنج.")
            has("محتمل‌ترین توضیح|چه چیزی باعث|فرضیه|توضیح.*شواهد|abduct") ->
                ReasoningSelection(ReasoningMethod.ABDUCTIVE, "توضیح‌های ممکن را بساز و بهترین توضیح را بر اساس شواهد مقایسه کن.")
            has("احتمال|شانس|ریسک|بیز|bayes|uncertain|نامطمئن") ->
                ReasoningSelection(ReasoningMethod.BAYESIAN, "عدم‌قطعیت را صریح در نظر بگیر و باورها را با شواهد جدید به‌روزرسانی کن.")
            has("علت|علت و معلول|باعث|اثر|اگر تغییر.*چه می‌شود|causal") ->
                ReasoningSelection(ReasoningMethod.CAUSAL, "همبستگی را با علیت قاطی نکن؛ علت‌های رقیب و پیامد تغییرات را بررسی کن.")
            has("انتخاب|بهترین گزینه|تصمیم|هزینه|فایده|trade.?off|decision") ->
                ReasoningSelection(ReasoningMethod.DECISION, "گزینه‌ها، محدودیت‌ها، احتمال‌ها و پیامدها را مقایسه و بهترین اقدام را انتخاب کن.")
            has("رقیب|رقبا|بازی|استراتژی|واکنش طرف مقابل|game theory") ->
                ReasoningSelection(ReasoningMethod.GAME_THEORETIC, "اقدام و واکنش بازیگران را مدل کن و تعادل‌ها یا راهبردهای محتمل را بررسی کن.")
            has("از کجا بدانیم|چه چیزی می‌دانیم|مدرک|شواهد کافی|معرفت|دانش") ->
                ReasoningSelection(ReasoningMethod.EPISTEMIC, "سطح اطمینان، کیفیت شواهد و مرز بین دانسته، استنباط و حدس را جدا کن.")
            has("فرضیه|آزمایش|آزمون|داده|پژوهش|علمی|scientific") ->
                ReasoningSelection(ReasoningMethod.SCIENTIFIC, "فرضیه‌ها را تعریف کن، پیش‌بینی قابل آزمون بساز و شواهد موافق و مخالف را بررسی کن.")
            has("اطلاعات جدید|قبلی.*لغو|استثنا|با این اطلاعات جدید|non.?monotonic") ->
                ReasoningSelection(ReasoningMethod.NON_MONOTONIC, "اگر شواهد جدید نتیجه قبلی را نقض می‌کند، نتیجه را بازبینی و نسخه جدید را مبنا قرار بده.")
            has("تصور کن|سناریو|اگر.*بود|مدل ذهنی|mental model") ->
                ReasoningSelection(ReasoningMethod.MENTAL_MODEL, "یک مدل ساده از وضعیت بساز و پیامدهای سناریوهای مرتبط را در آن بررسی کن.")
            has("برنامه|چند مرحله|اول.*بعد|سپس|گام به گام|plan|solve") ->
                ReasoningSelection(ReasoningMethod.PLAN_AND_SOLVE, "مسئله را به زیرمسئله‌های قابل اجرا تقسیم کن، هر بخش را حل کن و در پایان نتیجه را یکپارچه کن.")
            has("خودت بپرس|سؤال‌های لازم|چه چیزهایی را باید بدانیم|self.?ask") ->
                ReasoningSelection(ReasoningMethod.SELF_ASK, "برای رفع ابهام، پرسش‌های میانی لازم را شناسایی کن و فقط پس از حل آن‌ها جمع‌بندی کن.")
            has("جستجو|ابزار|منبع|داده زنده|وب|re.?act|reason.*act") ->
                ReasoningSelection(ReasoningMethod.REACT, "در صورت نیاز اقدام مناسب را انتخاب کن، نتیجه ابزار را ارزیابی کن و سپس تصمیم بعدی را بگیر.")
            has("بازبینی|اشتباه|دوباره بررسی|نقد پاسخ|reflect|reflection") ->
                ReasoningSelection(ReasoningMethod.REFLECTIVE, "پاسخ را با معیارهای مسئله دوباره بررسی کن و خطاهای قابل تشخیص را اصلاح کن.")
            else ->
                ReasoningSelection(ReasoningMethod.MENTAL_MODEL, "مدل مسئله را بساز، فرض‌های مهم را بررسی کن و پاسخ را بر پایه شواهد ارائه کن.")
        }
    }
}
