package com.shayn.app.core

object QuantumKnowledge {
    fun guide(): String = """
دانش کوانتومی محلی:
واحد اطلاعات کوانتومی qubit است؛ حالت‌ها با بردارهای مختلط و فضای هیلبرت مدل می‌شوند.
Superposition و measurement، ماتریس چگالی و عملگرها، tensor product و entanglement پایه‌اند.
مدارهای کوانتومی از gateهای واحدی ساخته می‌شوند. خانواده الگوریتم‌ها شامل Deutsch-Jozsa، Simon، Grover، Shor،
QFT و phase estimation است. شاخه‌های کاربردی شامل Hamiltonian simulation، VQE، QAOA،
quantum optimization، quantum machine learning و quantum chemistry است.
برای سیستم‌های واقعی باید noise، decoherence، error correction، stabilizer/surface codes و محدودیت NISQ در نظر گرفته شوند.
این دانش محلی شبیه‌سازی و استدلال مفهومی را فراهم می‌کند؛ ادعای اجرای واقعی پردازنده کوانتومی بدون اتصال سخت‌افزاری ممنوع است.
""".trimIndent()
}