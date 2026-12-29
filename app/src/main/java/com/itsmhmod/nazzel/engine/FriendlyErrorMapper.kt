package com.itsmhmod.nazzel.engine

import com.itsmhmod.nazzel.data.AppLanguage

enum class ErrorActionType {
    NONE,
    UPDATE_ENGINE,
    RETRY
}

data class FriendlyError(
    val title: String,
    val message: String,
    val actionType: ErrorActionType = ErrorActionType.NONE,
    val technicalDetails: String
)

/**
 * Translates raw yt-dlp / FFmpeg / network errors into calm, clear Arabic & English user guidance.
 */
object FriendlyErrorMapper {

    fun map(rawError: String?, language: AppLanguage): FriendlyError {
        val clean = YtDlpService.extractCleanError(rawError)
        val lower = clean.lowercase()
        val ar = language == AppLanguage.ARABIC

        // 1. Facebook / Instagram Stories or Login-walled private posts
        if (lower.contains("facebook.com/login") ||
            lower.contains("instagram:story") ||
            lower.contains("you need to log in") ||
            lower.contains("login required") ||
            lower.contains("requested content is not available") ||
            lower.contains("sign in to confirm your age") ||
            lower.contains("this video is private") ||
            lower.contains("members-only")
        ) {
            return FriendlyError(
                title = if (ar) "محتوى خاص أو ستوري محمي" else "Private or Login-Protected Content",
                message = if (ar) {
                    "المنصة (فيسبوك أو إنستجرام أو يوتيوب) تمنع تحميل الستوري أو المنشورات الخاصة بدون حساب. يمكنك تحميل الفيديوهات والريلز والمنشورات العامة مباشرة."
                } else {
                    "This platform restricts Stories and private posts behind a login wall. Public videos, Reels, and posts can be downloaded directly."
                },
                actionType = ErrorActionType.NONE,
                technicalDetails = clean
            )
        }

        // 2. TikTok anti-bot / extractor mismatch
        if (lower.contains("tiktok") && (lower.contains("unable to extract") || lower.contains("webpage video data") || lower.contains("captcha"))) {
            return FriendlyError(
                title = if (ar) "تيك توك يرفض الطلب مؤقتًا" else "TikTok Blocked This Request",
                message = if (ar) {
                    "تيك توك يغيّر حماية الروابط باستمرار. اضغط إعادة المحاولة وسيقوم التطبيق بالتحديث والمحاولة تلقائيًا."
                } else {
                    "TikTok temporarily blocked this link. Tap Retry and Nazzel will refresh and try again automatically."
                },
                actionType = ErrorActionType.RETRY,
                technicalDetails = clean
            )
        }

        // 3. Network / DNS / Timeout
        if (lower.contains("unable to download webpage") ||
            lower.contains("timed out") ||
            lower.contains("name or service not known") ||
            lower.contains("failed to resolve") ||
            lower.contains("connection reset") ||
            lower.contains("network is unreachable") ||
            lower.contains("eof occurred")
        ) {
            return FriendlyError(
                title = if (ar) "مشكلة في الاتصال بالإنترنت" else "Network Connection Issue",
                message = if (ar) {
                    "تعذر الوصول إلى الموقع. تأكد من اتصالك بالإنترنت (Wi-Fi أو بيانات الهاتف) ثم أعد المحاولة."
                } else {
                    "Could not reach the server. Check your internet connection and retry."
                },
                actionType = ErrorActionType.RETRY,
                technicalDetails = clean
            )
        }

        // 4. Video deleted / unavailable / geo-blocked
        if (lower.contains("video unavailable") ||
            lower.contains("has been removed") ||
            lower.contains("not available in your country") ||
            lower.contains("http error 404") ||
            lower.contains("does not exist")
        ) {
            return FriendlyError(
                title = if (ar) "الفيديو غير متاح" else "Video Unavailable",
                message = if (ar) {
                    "قد يكون الفيديو محذوفًا أو مقيدًا جغرافيًا أو تم تغيير خصوصيته من الناشر."
                } else {
                    "This video may have been deleted, geo-restricted, or made private by its creator."
                },
                actionType = ErrorActionType.NONE,
                technicalDetails = clean
            )
        }

        // 5. Unsupported URL
        if (lower.contains("unsupported url") || lower.contains("is not a valid url")) {
            return FriendlyError(
                title = if (ar) "الرابط غير مدعوم" else "Unsupported Link",
                message = if (ar) {
                    "تأكد إنك نسخت رابط فيديو أو صوت مباشر من موقع مدعوم (مثل يوتيوب، تيك توك، إنستجرام، فيسبوك، X)."
                } else {
                    "Make sure you copied a direct video or audio link from a supported site (YouTube, TikTok, Instagram, Facebook, X)."
                },
                actionType = ErrorActionType.NONE,
                technicalDetails = clean
            )
        }

        // 6. Rate limit / 429
        if (lower.contains("http error 429") || lower.contains("too many requests")) {
            return FriendlyError(
                title = if (ar) "ضغط مؤقت من الموقع" else "Temporary Rate Limit",
                message = if (ar) {
                    "الموقع قيّد الطلبات مؤقتًا. انتظر دقيقة واحدة ثم أعد المحاولة."
                } else {
                    "The site temporarily rate-limited requests. Wait a minute and try again."
                },
                actionType = ErrorActionType.RETRY,
                technicalDetails = clean
            )
        }

        // 7. Insufficient storage space
        if (lower.contains("insufficient storage") ||
            lower.contains("no space left") ||
            lower.contains("enospc") ||
            lower.contains("errno 28")
        ) {
            return FriendlyError(
                title = if (ar) "مساحة التخزين غير كافية" else "Not Enough Storage Space",
                message = if (ar) {
                    "المساحة الفارغة على جهازك غير كافية لحفظ هذا الملف. أفرغ بعض المساحة أو نظّف الملفات المؤقتة من الإعدادات ثم أعد المحاولة."
                } else {
                    "Your phone doesn't have enough free space for this file. Free up some storage or clean Temp Cache in Settings, then retry."
                },
                actionType = ErrorActionType.RETRY,
                technicalDetails = clean
            )
        }

        // 8. Generic fallback with clean message
        return FriendlyError(
            title = if (ar) "تعذر إكمال التحميل" else "Could Not Complete Download",
            message = if (ar) {
                "حدثت مشكلة مؤقتة أثناء التحميل. اضغط إعادة المحاولة، ولو استمرت جرّب جودة أخرى."
            } else {
                "A temporary error occurred during download. Tap Retry, or try a different quality."
            },
            actionType = ErrorActionType.RETRY,
            technicalDetails = clean
        )
    }
}
