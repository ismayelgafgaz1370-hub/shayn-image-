package com.shayn.app.core

enum class ConstraintKind {
    HARD,
    SOFT,
    TEMPORAL,
    RESOURCE,
    PREFERENCE
}

data class ShaynConstraint(
    val id: String,
    val kind: ConstraintKind,
    val description: String,
    val priority: Int = if (kind == ConstraintKind.HARD) 100 else 50,
    val tags: Set<String> = emptySet()
)

data class ConstraintAnalysis(
    val constraints: List<ShaynConstraint>,
    val conflicts: List<String>,
    val feasible: Boolean,
    val relaxable: List<ShaynConstraint>
)

class ShaynConstraintEngine {
    fun analyze(text: String): ConstraintAnalysis {
        val constraints = mutableListOf<ShaynConstraint>()
        val lower = text.lowercase()

        fun add(id: String, kind: ConstraintKind, description: String, priority: Int = if (kind == ConstraintKind.HARD) 100 else 50, vararg tags: String) {
            constraints += ShaynConstraint(id, kind, description, priority, tags.toSet())
        }

        if (Regex("حتماً|باید|اجباری|ممنوع|نباید|فقط|حداکثر|حداقل|بدون").containsMatchIn(text)) {
            add("explicit", ConstraintKind.HARD, "قید صریح کاربر", 100, "explicit")
        }
        if (Regex("ترجیح|بهتره|ترجیحاً|اگر ممکنه|مناسب‌تر").containsMatchIn(text)) {
            add("preference", ConstraintKind.PREFERENCE, "ترجیح کاربر", 40, "preference")
        }
        if (Regex("بودجه|هزینه|قیمت|پول").containsMatchIn(text)) {
            add("budget", ConstraintKind.RESOURCE, "محدودیت مالی", 90, "money")
        }
        if (Regex("زمان|ساعت|روز|قبل از|بعد از|تا .*(شنبه|یکشنبه|دوشنبه|سه‌شنبه|چهارشنبه|پنجشنبه|جمعه)").containsMatchIn(text)) {
            add("time", ConstraintKind.TEMPORAL, "محدودیت زمانی", 90, "time")
        }
        if (Regex("حافظه|رم|فضا|منابع|ظرفیت").containsMatchIn(lower)) {
            add("resources", ConstraintKind.RESOURCE, "محدودیت منابع", 90, "resource")
        }

        val conflicts = mutableListOf<String>()
        val hardPositive = Regex("باید|حتماً|فقط").containsMatchIn(text)
        val hardNegative = Regex("نباید|ممنوع|بدون").containsMatchIn(text)
        if (hardPositive && hardNegative && Regex("همان|این|این گزینه|همه").containsMatchIn(text)) {
            conflicts += "ممکن است بین یک قید اجباری و یک قید منع‌کننده تعارض وجود داشته باشد."
        }

        return ConstraintAnalysis(
            constraints = constraints,
            conflicts = conflicts,
            feasible = conflicts.isEmpty(),
            relaxable = constraints.filter { it.kind != ConstraintKind.HARD }
                .sortedByDescending { it.priority }
        )
    }

    fun shouldProceed(analysis: ConstraintAnalysis): Boolean =
        analysis.feasible || analysis.relaxable.isNotEmpty()

    fun relaxationOrder(analysis: ConstraintAnalysis): List<ShaynConstraint> =
        analysis.relaxable.sortedBy { it.priority }
}
