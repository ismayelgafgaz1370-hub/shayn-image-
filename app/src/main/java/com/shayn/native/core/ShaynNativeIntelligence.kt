package com.shayn.app.core

enum class NativeCapability {
    CONVERSATION, MEMORY, REASONING, PLANNING, MATHEMATICS, CONSTRAINTS, SCIENCE, QUANTUM, VERIFICATION
}

data class NativeIntelligencePlan(
    val capabilities: Set<NativeCapability>,
    val instruction: String
)

class ShaynNativeIntelligence {
    fun plan(prompt: String): NativeIntelligencePlan {
        val p = prompt.lowercase()
        val capabilities = linkedSetOf(NativeCapability.CONVERSATION, NativeCapability.MEMORY, NativeCapability.VERIFICATION)
        if (p.any { it in "0123456789" } || listOf("+","-","*","/","حساب","معادله","ریاضی").any { p.contains(it) }) capabilities += NativeCapability.MATHEMATICS
        if (listOf("چرا","چگونه","اثبات","دلیل","مقایسه","تحلیل","اگر").any { p.contains(it) }) capabilities += NativeCapability.REASONING
        if (listOf("مرحله","برنامه","برنامه‌ریزی","هدف","راهکار","حل مسئله").any { p.contains(it) }) capabilities += NativeCapability.PLANNING
        if (listOf("قید","محدودیت","constraint","sat","smt","بهینه").any { p.contains(it) }) capabilities += NativeCapability.CONSTRAINTS
        if (listOf("کوانتوم","کوانتومی","کیوبیت","درهم‌تنیدگی","شرودینگر","quantum").any { p.contains(it) }) capabilities += NativeCapability.QUANTUM
        if (listOf("فیزیک","شیمی","زیست","نجوم","علم","آمار","احتمال").any { p.contains(it) }) capabilities += NativeCapability.SCIENCE

        val instruction = buildString {
            append("پاسخ را با تکیه بر توانایی‌های داخلی شاین تولید کن. ")
            if (NativeCapability.MATHEMATICS in capabilities) append("محاسبات را دقیق و مرحله‌ای بررسی کن. ")
            if (NativeCapability.REASONING in capabilities) append("فرض‌ها و نتیجه‌گیری را جدا و تناقض‌ها را بررسی کن. ")
            if (NativeCapability.PLANNING in capabilities) append("مسئله را به گام‌های قابل اجرا تقسیم کن. ")
            if (NativeCapability.CONSTRAINTS in capabilities) append("قیود سخت و نرم و تعارض‌ها را بررسی کن. ")
            if (NativeCapability.QUANTUM in capabilities) append("از مفاهیم دقیق فیزیک و اطلاعات کوانتومی استفاده کن و حدس نزن. ")
            if (NativeCapability.SCIENCE in capabilities) append("بین واقعیت علمی، فرضیه و عدم‌قطعیت تفاوت بگذار. ")
            append("اگر دانش داخلی کافی نیست، محدودیت را صریحاً بیان کن.")
        }
        return NativeIntelligencePlan(capabilities, instruction)
    }
}
