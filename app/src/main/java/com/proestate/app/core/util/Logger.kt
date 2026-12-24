package com.proestate.app.core.util

import android.util.Log
import com.proestate.app.BuildConfig

/**
 * غلاف رقيق للـ Logging مع:
 * - تنقيح (Redaction) للبيانات الحساسة: كلمات المرور، التوكنز، المفاتيح، البيانات الشخصية والمالية
 * - حجب كامل لجميع السجلات في إصدارات Release (BuildConfig.DEBUG فقط)
 * - عدم تمرير Throwable الخام إلى Log.e لمنع تسريب stack trace أو رسائل غير منقّحة
 */
object Logger {

    const val TAG = "ProEstate"

    // كلمات مفتاحية للبيانات الحساسة التي يجب تنقيحها
    private val sensitiveKeywords = setOf(
        "password",
        "pass",
        "token",
        "secret",
        "key",
        "anon",
        "apikey",
        "api_key",
        "authorization",
        "auth",
        "credential",
        "ssn",
        "nationalid",
        "national_id",
        "creditcard",
        "credit_card",
        "cardnumber",
        "card_number",
        "iban",
        "account",
        "balance",
        "amount",
        "salary",
        "income",
        "revenue",
        "expense",
        "payment",
        "receipt",
        "deposit",
        "rent",
        "contract",
        "lease",
        "phone",
        "email",
        "address",
        "location"
    )

    private val keywordPattern = sensitiveKeywords.joinToString("|")

    private val keyValuePattern =
        """(?i)(\b\w*($keywordPattern)\w*\b\s*[=:]\s*)(["']?)([^"',}\s]+)(["']?)""".toRegex()
    private val jsonKeyValuePattern =
        """(?i)("\b\w*($keywordPattern)\w*\b"\s*:\s*)(["'])([^"']+)(["'])""".toRegex()
    private val jwtPattern =
        Regex("""eyJ[A-Za-z0-9_-]{10,}\.[A-Za-z0-9_-]{10,}(?:\.[A-Za-z0-9_-]*)?""")
    private val bearerPattern =
        Regex("""(?i)\bBearer\s+[A-Za-z0-9._~+/=-]+""")
    private val supabaseKeyPattern =
        Regex("""\bsb_(publishable|secret)_[A-Za-z0-9_-]+""")
    private val phonePattern =
        Regex("""(\+?\d[\d\s-]{8,}\d)""")
    private val emailPattern =
        Regex("""([a-zA-Z0-9._%+-]+)@([a-zA-Z0-9.-]+\.[a-zA-Z]{2,})""")

    /**
     * يفحص النص ويخفي القيم الحساسة
     */
    internal fun redact(message: String): String {
        var result = message

        // تنقيح التوكنز والمفاتيح قبل الهواتف حتى لا تُعامل مقاطع الأرقام داخلها كهواتف
        result = jwtPattern.replace(result, "***JWT***")
        result = bearerPattern.replace(result, "Bearer ***")
        result = supabaseKeyPattern.replace(result) { "sb_${it.groupValues[1]}_***" }

        // نمط للقيم الحساسة الشائعة: key=value أو "key": "value"
        result = keyValuePattern.replace(result) { match ->
            val prefix = match.groupValues[1]
            val quote1 = match.groupValues[3]
            val value = match.groupValues[4]
            val quote2 = match.groupValues[5]
            if (value.isNotBlank() && value != "***") {
                "$prefix${quote1}***${quote2}"
            } else {
                match.value
            }
        }

        result = jsonKeyValuePattern.replace(result) { match ->
            val prefix = match.groupValues[1]
            val quote1 = match.groupValues[3]
            val value = match.groupValues[4]
            val quote2 = match.groupValues[5]
            if (value.isNotBlank() && value != "***") {
                "$prefix${quote1}***${quote2}"
            } else {
                match.value
            }
        }

        // تنقيح أرقام الهواتف (أنماط شائعة)
        result = phonePattern.replace(result) { "***-***-${it.value.takeLast(4)}" }

        // تنقيح الإيميلات
        result = emailPattern.replace(result) { "***@${it.groupValues[2]}" }

        return result
    }

    private fun formatWithThrowable(message: String, throwable: Throwable?): String {
        val safeMessage = redact(message)
        if (throwable == null) return safeMessage
        val safeCause = redact(throwable.message.orEmpty())
        return "$safeMessage [${throwable::class.java.simpleName}: $safeCause]"
    }

    /** تسجيل خطأ - يظهر فقط في Debug builds */
    fun e(message: String, throwable: Throwable? = null) {
        if (!BuildConfig.DEBUG) return
        Log.e(TAG, formatWithThrowable(message, throwable))
    }

    /** تسجيل تحذير - يظهر فقط في Debug builds */
    fun w(message: String) {
        if (!BuildConfig.DEBUG) return
        Log.w(TAG, redact(message))
    }

    /** تسجيل معلومة - يظهر فقط في Debug builds */
    fun i(message: String) {
        if (!BuildConfig.DEBUG) return
        Log.i(TAG, redact(message))
    }

    /** تسجيل تصحيح - يظهر فقط في Debug builds */
    fun d(message: String) {
        if (!BuildConfig.DEBUG) return
        Log.d(TAG, redact(message))
    }

    /** تسجيل مفصل جداً - يظهر فقط في Debug builds */
    fun v(message: String) {
        if (!BuildConfig.DEBUG) return
        Log.v(TAG, redact(message))
    }

    /** تسجيل مع كائن (للتنقيح التلقائي لحقول البيانات) */
    fun d(tag: String, obj: Any) {
        if (!BuildConfig.DEBUG) return
        Log.d(tag, redact(obj.toString()))
    }

    fun i(tag: String, obj: Any) {
        if (!BuildConfig.DEBUG) return
        Log.i(tag, redact(obj.toString()))
    }

    fun e(tag: String, obj: Any, throwable: Throwable? = null) {
        if (!BuildConfig.DEBUG) return
        Log.e(tag, formatWithThrowable(obj.toString(), throwable))
    }
}

/**
 * دالة مساعدة لتسجيل دخول الدوال (Function entry logging)
 */
inline fun <T> logged(
    tag: String = Logger.TAG,
    message: String,
    crossinline block: () -> T
): T {
    Logger.d(tag, "▶ $message")
    try {
        val result = block()
        Logger.d(tag, "✔ $message → ${result?.let { "success" } ?: "Unit"}")
        return result
    } catch (e: Exception) {
        Logger.e(tag, "✖ $message → ${e.message}", e)
        throw e
    }
}
