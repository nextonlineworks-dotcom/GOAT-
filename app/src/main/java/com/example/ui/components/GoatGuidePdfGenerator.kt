package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.R
import com.example.localization.AppLanguage
import com.example.localization.stringsFor
import com.example.ui.audio.TapSoundEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Generates a 7-page visual step-by-step PDF user guide natively on Android using [PdfDocument],
 * [Canvas], 11 real GOAT screenshots (loaded from GitHub `guide-screenshots/` when uploaded, with
 * automatic fallback to live APK Compose captures via [GoatGuideApkScreenCapturer]), numbered
 * click-guide arrows with tap-target rings, smartphone frames, charts, and full Unicode/RTL text
 * shaping via [StaticLayout] for all 8 supported GOAT languages.
 *
 * Strictly omits withdrawal tax payment details and leaderboard/rankings per PDF specification.
 */
object GoatGuidePdfGenerator {
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val TOTAL_PAGES = 8
    private const val MARGIN = 32f
    private const val CONTENT_W = PAGE_W - (MARGIN * 2f)
    private const val GUIDE_PDF_VERSION = 16

    private data class ScreenshotCalloutArrow(
        val stepNumber: Int,
        val label: String,
        val targetX: Float,
        val targetY: Float,
        val labelX: Float,
        val labelY: Float,
        val accentColor: Int,
    )

    private data class ArrowNumberBadge(
        val stepNumber: Int,
        val normX: Float,
        val normY: Float,
    )

    private val ARROW_CORAL = Color.parseColor("#FF4D4F")
    private val ARROW_GOLD = Color.parseColor("#FFD000")
    private val ARROW_CYAN = Color.parseColor("#00E5FF")
    private val ARROW_EMERALD = Color.parseColor("#00E699")
    private val ARROW_ORANGE = Color.parseColor("#FF8A00")

    // Brand Palette
    private val NAVY_DARK = Color.parseColor("#0B1320")
    private val NAVY_MID = Color.parseColor("#142238")
    private val NAVY_CARD = Color.parseColor("#192840")
    private val GOLD = Color.parseColor("#F5B700")
    private val GOLD_DEEP = Color.parseColor("#C88A00")
    private val GOLD_SOFT_BG = Color.parseColor("#FFF8E1")
    private val EMERALD = Color.parseColor("#00A86B")
    private val EMERALD_SOFT_BG = Color.parseColor("#E8F8F1")
    private val ROYAL_BLUE = Color.parseColor("#1D5FD6")
    private val PURPLE = Color.parseColor("#6E3CBC")
    private val PAGE_BG = Color.parseColor("#F7F9FC")
    private val CARD_WHITE = Color.WHITE
    private val BORDER_LIGHT = Color.parseColor("#DCE3EE")
    private val TEXT_DARK = Color.parseColor("#121A26")
    private val TEXT_MUTED = Color.parseColor("#4B596E")

    suspend fun generateGuidePdf(
        context: Context,
        language: AppLanguage,
        sharedSoundEngine: TapSoundEngine? = null,
        forceRegenerate: Boolean = false,
    ): File? {
        val guidesDir = File(context.cacheDir, "guides").apply { mkdirs() }
        val remoteFingerprint = runCatching {
            GoatGuideScreenshotLoader.resolveRemoteFingerprint(
                context = context,
                language = language,
                forceRefresh = forceRegenerate,
            )
        }.getOrDefault("apk_live")

        val outFile = File(guidesDir, "GOAT_Guide_${language.code}_v${GUIDE_PDF_VERSION}_${remoteFingerprint}.pdf")
        if (!forceRegenerate && outFile.exists() && outFile.length() > 16_000L) {
            return outFile
        }

        val githubScreenshots = runCatching {
            GoatGuideScreenshotLoader.loadGithubOrBundledScreenshots(
                context = context,
                language = language,
                forceRefresh = forceRegenerate,
            )
        }.getOrDefault(emptyMap())

        // AUTH, WALLET_RECHARGE, WALLET_EXCHANGE, GIFT_SHARE, GIFT_REDEEM & WALLET_WITHDRAW use bundled annotated screenshots
        val missingKeys = GuideScreenShotKey.entries.filterTo(LinkedHashSet()) {
            it != GuideScreenShotKey.AUTH &&
                it != GuideScreenShotKey.WALLET_RECHARGE &&
                it != GuideScreenShotKey.WALLET_EXCHANGE &&
                it != GuideScreenShotKey.GIFT_SHARE &&
                it != GuideScreenShotKey.GIFT_REDEEM &&
                it != GuideScreenShotKey.WALLET_WITHDRAW &&
                it !in githubScreenshots
        }
        val liveCaptures = if (missingKeys.isNotEmpty()) {
            runCatching {
                GoatGuideApkScreenCapturer.captureAllScreens(
                    context = context,
                    language = language,
                    sharedSoundEngine = sharedSoundEngine,
                    keysToCapture = missingKeys,
                )
            }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }

        val screenshots = LinkedHashMap<GuideScreenShotKey, GuideScreenshotAsset>().apply {
            putAll(githubScreenshots)
            liveCaptures.forEach { (k, captured) ->
                if (k !in this) {
                    put(
                        k,
                        GuideScreenshotAsset(
                            bitmap = captured.bitmap,
                            fromGithub = false,
                            skipAutoArrows = false,
                            measuredAnchors = captured.measuredAnchors,
                        ),
                    )
                }
            }
        }

        return withContext(Dispatchers.IO) {
            val registerBitmap = loadRegisterBitmap(context)
            val passkeyStepBitmaps = loadPasskeyStepBitmaps(context)
            val rechargeStepBitmaps = loadRechargeStepBitmaps(context)
            val exchangeStepBitmaps = loadExchangeStepBitmaps(context)
            val shareStepBitmaps = loadShareApkStepBitmaps(context)
            val giftUseStepBitmaps = loadGiftUseStepBitmaps(context)
            val withdrawStepBitmaps = loadWithdrawStepBitmaps(context)
            try {
                runCatching {
                    val copy = GoatGuideStrings.forLanguage(language)
                    val doc = PdfDocument()
                    try {
                        drawPage1CoverAndRegistration(doc, copy, registerBitmap)
                        drawPage2TapBoostAndGames(
                            doc,
                            copy,
                            screenshots[GuideScreenShotKey.TAP_ARENA],
                            screenshots[GuideScreenShotKey.GAMES],
                        )
                        drawPage3DailyTasksAndVipLevels(
                            doc,
                            copy,
                            screenshots[GuideScreenShotKey.DAILY_TASKS],
                            screenshots[GuideScreenShotKey.VIP_LEVELS],
                        )
                        drawPage4ShareApkAndGiftFlow(
                            doc,
                            copy,
                            shareStepBitmaps,
                            giftUseStepBitmaps,
                        )
                        drawPage5ExchangeAndTransfer(
                            doc,
                            copy,
                            exchangeStepBitmaps,
                            screenshots[GuideScreenShotKey.WALLET_TRANSFER],
                        )
                        drawPage6WalletEcosystemAndRecharge(
                            doc,
                            copy,
                            rechargeStepBitmaps,
                        )
                        drawPage7WithdrawGuide(
                            doc,
                            copy,
                            withdrawStepBitmaps,
                        )
                        drawPage8PasskeyAndSettings(
                            doc,
                            copy,
                            passkeyStepBitmaps,
                        )

                        // Clean up older cached versions for this language before writing
                        guidesDir.listFiles()?.forEach { old ->
                            if (old.name.startsWith("GOAT_Guide_${language.code}_") && old.name != outFile.name) {
                                old.delete()
                            }
                        }

                        FileOutputStream(outFile).use { fos ->
                            doc.writeTo(fos)
                            fos.flush()
                        }
                    } finally {
                        doc.close()
                    }
                    outFile
                }.getOrNull()
            } finally {
                screenshots.values.forEach { asset ->
                    if (!asset.bitmap.isRecycled) asset.bitmap.recycle()
                }
                rechargeStepBitmaps.forEach { bmp ->
                    if (bmp != null && !bmp.isRecycled) bmp.recycle()
                }
                exchangeStepBitmaps.forEach { bmp ->
                    if (bmp != null && !bmp.isRecycled) bmp.recycle()
                }
                shareStepBitmaps.forEach { bmp ->
                    if (bmp != null && !bmp.isRecycled) bmp.recycle()
                }
                giftUseStepBitmaps.forEach { bmp ->
                    if (bmp != null && !bmp.isRecycled) bmp.recycle()
                }
                withdrawStepBitmaps.forEach { bmp ->
                    if (bmp != null && !bmp.isRecycled) bmp.recycle()
                }
                if (registerBitmap != null && !registerBitmap.isRecycled) registerBitmap.recycle()
                passkeyStepBitmaps.forEach { bmp ->
                    if (bmp != null && !bmp.isRecycled) bmp.recycle()
                }
            }
        }
    }

    private fun loadRegisterBitmap(context: Context): Bitmap? {
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        return runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.guide_register_1, opts)
        }.getOrNull()
    }

    private fun loadPasskeyStepBitmaps(context: Context): List<Bitmap?> {
        val resIds = listOf(
            R.drawable.guide_passkey_1,
            R.drawable.guide_passkey_2,
        )
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        return resIds.map { resId ->
            runCatching { BitmapFactory.decodeResource(context.resources, resId, opts) }.getOrNull()
        }
    }

    private fun loadRechargeStepBitmaps(context: Context): List<Bitmap?> {
        val resIds = listOf(
            R.drawable.guide_recharge_1,
            R.drawable.guide_recharge_2,
            R.drawable.guide_recharge_3,
            R.drawable.guide_recharge_4,
        )
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        return resIds.map { resId ->
            runCatching { BitmapFactory.decodeResource(context.resources, resId, opts) }.getOrNull()
        }
    }

    private fun loadExchangeStepBitmaps(context: Context): List<Bitmap?> {
        val resIds = listOf(
            R.drawable.guide_exchange_1,
            R.drawable.guide_exchange_2,
        )
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        return resIds.map { resId ->
            runCatching { BitmapFactory.decodeResource(context.resources, resId, opts) }.getOrNull()
        }
    }

    private fun loadShareApkStepBitmaps(context: Context): List<Bitmap?> {
        val resIds = listOf(
            R.drawable.guide_share_1,
            R.drawable.guide_share_2,
            R.drawable.guide_share_3,
        )
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        return resIds.map { resId ->
            runCatching { BitmapFactory.decodeResource(context.resources, resId, opts) }.getOrNull()
        }
    }

    private fun loadGiftUseStepBitmaps(context: Context): List<Bitmap?> {
        val resIds = listOf(
            R.drawable.guide_gift_use_1,
            R.drawable.guide_gift_use_2,
        )
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        return resIds.map { resId ->
            runCatching { BitmapFactory.decodeResource(context.resources, resId, opts) }.getOrNull()
        }
    }

    private fun loadWithdrawStepBitmaps(context: Context): List<Bitmap?> {
        val resIds = listOf(
            R.drawable.guide_withdraw_1,
            R.drawable.guide_withdraw_2,
            R.drawable.guide_withdraw_3,
        )
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        return resIds.map { resId ->
            runCatching { BitmapFactory.decodeResource(context.resources, resId, opts) }.getOrNull()
        }
    }

    // =========================================================================
    // PAGE 1: Hero Cover + 4 KPIs + 5-Step Journey + Detailed Registration (5 Arrows)
    // =========================================================================
    private fun drawPage1CoverAndRegistration(
        doc: PdfDocument,
        copy: GoatGuideCopy,
        registerBitmap: Bitmap?,
    ) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
        val c = page.canvas
        val appStrings = stringsFor(copy.language)
        drawPageBackground(c)

        // Hero Banner
        val heroH = 166f
        val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, PAGE_W.toFloat(), heroH, NAVY_DARK, NAVY_MID, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, PAGE_W.toFloat(), heroH, heroPaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(500f, 80f, 102f, Color.argb(95, 245, 183, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        c.drawCircle(500f, 80f, 102f, glowPaint)
        drawGoatEmblem(c, cx = 500f, cy = 80f, radius = 38f)
        c.drawRect(0f, heroH - 4f, PAGE_W.toFloat(), heroH, fillPaint(GOLD))

        val pillRect = RectF(MARGIN, 16f, MARGIN + 132f, 36f)
        c.drawRoundRect(pillRect, 10f, 10f, fillPaint(Color.argb(45, 245, 183, 0)))
        c.drawRoundRect(pillRect, 10f, 10f, strokePaint(GOLD, 1f))
        drawCenteredSingleLine(c, "${copy.language.shortBadge} • ${copy.language.nativeLabel}", pillRect.centerX(), pillRect.centerY() + 3f, 8.6f, GOLD, bold = true)

        drawWrappedText(c, copy.coverTitle, MARGIN, 44f, 392f, 20f, GOLD, bold = true, isRtl = copy.isRtl)
        drawWrappedText(c, copy.coverSubtitle, MARGIN, 76f, 392f, 10.6f, Color.WHITE, bold = false, isRtl = copy.isRtl)
        drawWrappedText(c, copy.coverTagline, MARGIN, 114f, 392f, 8.1f, Color.parseColor("#A7B8D0"), bold = false, isRtl = copy.isRtl)

        // 4 KPI Cards
        var y = heroH + 12f
        val kpis = listOf(
            Triple(copy.kpiTapsTitle, copy.kpiTapsVal, GOLD_DEEP),
            Triple(copy.kpiCoinTitle, copy.kpiCoinVal, EMERALD),
            Triple(copy.kpiRechargeTitle, copy.kpiRechargeVal, ROYAL_BLUE),
            Triple(copy.kpiWithdrawTitle, copy.kpiWithdrawVal, PURPLE),
        )
        val gap = 9f
        val kpiW = (CONTENT_W - gap * 3f) / 4f
        val kpiH = 52f
        kpis.forEachIndexed { idx, (title, value, accent) ->
            val left = MARGIN + idx * (kpiW + gap)
            val rect = RectF(left, y, left + kpiW, y + kpiH)
            drawElevatedCard(c, rect, CARD_WHITE, BORDER_LIGHT)
            c.drawRoundRect(RectF(left, y, left + kpiW, y + 4.5f), 4f, 4f, fillPaint(accent))
            drawCenteredSingleLine(c, title, rect.centerX(), y + 19f, 7.2f, TEXT_MUTED, bold = true)
            drawCenteredSingleLine(c, value, rect.centerX(), y + 37f, 9.2f, TEXT_DARK, bold = true)
        }
        y += kpiH + 10f

        // 5-Step Journey Roadmap
        val roadH = 82f
        val roadRect = RectF(MARGIN, y, MARGIN + CONTENT_W, y + roadH)
        drawElevatedCard(c, roadRect, CARD_WHITE, BORDER_LIGHT)
        drawCenteredSingleLine(c, copy.roadmapHeading, roadRect.centerX(), y + 16f, 8.8f, NAVY_MID, bold = true)
        val stepCount = copy.roadmapSteps.size.coerceAtLeast(1)
        val nodeSpacing = (CONTENT_W - 60f) / (stepCount - 1).coerceAtLeast(1)
        val nodeY = y + 42f
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 2.8f
            shader = LinearGradient(MARGIN + 30f, nodeY, MARGIN + CONTENT_W - 30f, nodeY, GOLD, EMERALD, Shader.TileMode.CLAMP)
        }
        c.drawLine(MARGIN + 30f, nodeY, MARGIN + CONTENT_W - 30f, nodeY, linePaint)
        copy.roadmapSteps.forEachIndexed { i, label ->
            val cx = MARGIN + 30f + i * nodeSpacing
            val nodeColor = if (i % 2 == 0) GOLD else EMERALD
            c.drawCircle(cx, nodeY, 13f, fillPaint(NAVY_DARK))
            c.drawCircle(cx, nodeY, 13f, strokePaint(nodeColor, 1.8f))
            drawCenteredSingleLine(c, "${i + 1}", cx, nodeY + 3.5f, 9.2f, nodeColor, bold = true)
            drawWrappedText(c, label, cx - 46f, nodeY + 16f, 92f, 7.2f, TEXT_DARK, bold = true, align = Layout.Alignment.ALIGN_CENTER)
        }
        y += roadH + 12f

        // Section 1: Detailed Step-by-Step Registration + User's Annotated Screenshot (Numbered Arrows 1-5)
        y = drawSectionHeader(c, copy.sec1Title, y, copy.isRtl)
        val authCardTop = y
        val authCardRect = RectF(MARGIN, authCardTop, MARGIN + CONTENT_W, 792f)
        drawElevatedCard(c, authCardRect, CARD_WHITE, BORDER_LIGHT)

        val hasShot = registerBitmap != null && !registerBitmap.isRecycled
        val phoneW = 176f
        val phoneH = 358f
        val phoneLeft = authCardRect.right - phoneW - 12f
        val phoneTop = authCardTop + 12f

        if (hasShot) {
            drawNumberedArrowPhoneFrame(
                c = c,
                screenshot = registerBitmap!!,
                frameRect = RectF(phoneLeft, phoneTop, phoneLeft + phoneW, phoneTop + phoneH),
                badgeText = "GOAT • REGISTER",
                arrowNumbers = listOf(
                    ArrowNumberBadge(1, 0.218f, 0.221f),
                    ArrowNumberBadge(2, 0.185f, 0.390f),
                    ArrowNumberBadge(3, 0.860f, 0.473f),
                    ArrowNumberBadge(4, 0.875f, 0.660f),
                    ArrowNumberBadge(5, 0.870f, 0.777f),
                ),
            )
        } else {
            drawSecurityPadlockGraphic(c, cx = authCardRect.right - 46f, cy = authCardTop + 48f)
        }

        val leftW = if (hasShot) (phoneLeft - MARGIN - 24f) else (CONTENT_W - 110f)
        var cy = authCardTop + 14f

        // Clear 5-Step Action Instructions Matching Arrows 1-5 on the Registration Screenshot
        val regSteps = copy.registerArrowSteps
        val regLegend = listOf(
            1 to (regSteps.getOrNull(0) ?: "${copy.enterPrefix} ${appStrings.authFullNameOptionalLabel}"),
            2 to (regSteps.getOrNull(1) ?: "${copy.enterPrefix} ${appStrings.authPhoneLabel}"),
            3 to (regSteps.getOrNull(2) ?: "${copy.enterPrefix} ${appStrings.authPasswordLabel}"),
            4 to (regSteps.getOrNull(3) ?: "${copy.enterPrefix} Confirm Password"),
            5 to (regSteps.getOrNull(4) ?: "${copy.clickPrefix} ${appStrings.authTabRegister}"),
        )
        regLegend.forEach { (num, text) ->
            if (cy < 640f) {
                val cx = MARGIN + 20f
                val circleY = cy + 8f
                c.drawCircle(cx, circleY, 8.2f, fillPaint(ARROW_GOLD))
                c.drawCircle(cx, circleY, 8.2f, strokePaint(NAVY_DARK, 1.1f))
                drawCenteredSingleLine(c, "$num", cx, circleY + 2.8f, 7.8f, NAVY_DARK, bold = true)
                val h = drawWrappedText(
                    c,
                    text,
                    MARGIN + 33f,
                    cy + 2f,
                    leftW - 22f,
                    8.3f,
                    TEXT_DARK,
                    bold = true,
                    isRtl = copy.isRtl,
                )
                cy += maxOf(h, 16f) + 9f
            }
        }

        // Sign In & Passkey Recovery summary items below the 5 registration steps
        cy += 4f
        copy.sec1Items.drop(1).forEach { (lead, body) ->
            if (cy < 720f) {
                val h1 = drawWrappedText(c, "• $lead", MARGIN + 12f, cy, leftW, 8.3f, NAVY_DARK, bold = true, isRtl = copy.isRtl)
                val h2 = drawWrappedText(c, body, MARGIN + 20f, cy + h1 + 1.5f, leftW - 8f, 7.5f, TEXT_MUTED, bold = false, isRtl = copy.isRtl)
                cy += h1 + h2 + 7f
            }
        }

        // Passkey 20-Min Security Reminder Callout Box (Left column bottom)
        val badgeRect = RectF(MARGIN + 12f, (cy + 4f).coerceIn(authCardTop + 312f, 734f), MARGIN + 12f + leftW, 780f)
        c.drawRoundRect(badgeRect, 8f, 8f, fillPaint(GOLD_SOFT_BG))
        c.drawRoundRect(badgeRect, 8f, 8f, strokePaint(GOLD_DEEP, 1f))
        c.drawRoundRect(RectF(badgeRect.left, badgeRect.top, badgeRect.left + 4.5f, badgeRect.bottom), 3f, 3f, fillPaint(GOLD))
        drawWrappedText(
            c, copy.passkeyBadge, badgeRect.left + 11f, badgeRect.top + 7f,
            badgeRect.width() - 18f, 7.5f, Color.parseColor("#6B4700"), bold = true, isRtl = copy.isRtl
        )

        drawFooter(c, copy, 1, TOTAL_PAGES)
        doc.finishPage(page)
    }

    // =========================================================================
    // PAGE 2: Tap-Tap (3 Arrows) + 9 Fixed Boost Packages + Fortune Wheel (3 Arrows)
    // =========================================================================
    private fun drawPage2TapBoostAndGames(
        doc: PdfDocument,
        copy: GoatGuideCopy,
        tapScreenshot: GuideScreenshotAsset?,
        gamesScreenshot: GuideScreenshotAsset?,
    ) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 2).create())
        val c = page.canvas
        val appStrings = stringsFor(copy.language)
        drawPageBackground(c)
        drawSubPageHeader(c, copy)

        var y = 38f
        y = drawSectionHeader(c, copy.sec2Title, y, copy.isRtl)

        // Tap-Tap Card with 3-Arrow Live APK Screenshot
        val tapCardH = 216f
        val tapRect = RectF(MARGIN, y, MARGIN + CONTENT_W, y + tapCardH)
        drawElevatedCard(c, tapRect, CARD_WHITE, BORDER_LIGHT)

        val tapPhoneW = 112f
        val tapPhoneH = 196f
        if (tapScreenshot != null && !tapScreenshot.bitmap.isRecycled) {
            drawPhoneScreenshotFrame(
                c = c,
                asset = tapScreenshot,
                frameRect = RectF(MARGIN + 12f, y + 10f, MARGIN + 12f + tapPhoneW, y + 10f + tapPhoneH),
                badgeText = "GOAT • TAP",
                arrows = listOf(
                    ScreenshotCalloutArrow(1, appStrings.navTap, 0.13f, 0.945f, 0.44f, 0.80f, ARROW_CORAL),
                    ScreenshotCalloutArrow(2, appStrings.navTap, 0.50f, 0.52f, 0.52f, 0.34f, ARROW_GOLD),
                    ScreenshotCalloutArrow(3, appStrings.navWallet, 0.78f, 0.17f, 0.38f, 0.17f, ARROW_EMERALD),
                ),
            )
        } else {
            drawTapRingIllustration(c, cx = MARGIN + 64f, cy = y + 104f, radius = 42f)
        }

        val bLeft = MARGIN + 138f
        val bW = CONTENT_W - 150f
        var by = y + 12f
        copy.sec2TapBullets.forEach { bullet ->
            val bh = drawWrappedText(c, "• $bullet", bLeft, by, bW, 8.4f, TEXT_DARK, bold = false, isRtl = copy.isRtl)
            by += bh + 6f
        }
        val noteRect = RectF(bLeft, (by + 4f).coerceAtMost(y + tapCardH - 48f), tapRect.right - 12f, y + tapCardH - 10f)
        c.drawRoundRect(noteRect, 7f, 7f, fillPaint(EMERALD_SOFT_BG))
        c.drawRoundRect(noteRect, 7f, 7f, strokePaint(EMERALD, 0.9f))
        drawWrappedText(c, copy.boostOneTimeNote, noteRect.left + 9f, noteRect.top + 6f, noteRect.width() - 18f, 7.8f, Color.parseColor("#0B5E3E"), bold = true, isRtl = copy.isRtl)
        y += tapCardH + 10f

        // 9 Fixed Boost Packages Table
        drawWrappedText(c, copy.boostTableTitle, MARGIN, y, CONTENT_W, 8.6f, NAVY_MID, bold = true, isRtl = copy.isRtl)
        y += 13f
        val boostRows = listOf(
            listOf("500 ETB", "+12,500", "+62", "+125", "+6,250"),
            listOf("1,000 ETB", "+25,000", "+125", "+250", "+12,500"),
            listOf("2,000 ETB", "+50,000", "+250", "+500", "+25,000"),
            listOf("3,000 ETB", "+75,000", "+375", "+750", "+37,500"),
            listOf("5,000 ETB", "+125,000", "+625", "+1,250", "+62,500"),
            listOf("10,000 ETB", "+250,000", "+1,250", "+2,500", "+125,000"),
            listOf("15,000 ETB", "+375,000", "+1,875", "+3,750", "+187,500"),
            listOf("25,000 ETB", "+625,000", "+3,125", "+6,250", "+312,500"),
            listOf("50,000 ETB", "+1,250,000", "+6,250", "+12,500", "+625,000"),
        )
        y = drawStyledTable(c, copy.boostHeaders, boostRows, floatArrayOf(96f, 108f, 102f, 102f, CONTENT_W - 408f), y, rowH = 15.8f)
        y += 10f

        // Section 3: Fortune Bet Wheel + 3-Arrow Live APK Screenshot
        y = drawSectionHeader(c, copy.sec3Title, y, copy.isRtl)
        val wheelCardRect = RectF(MARGIN, y, MARGIN + CONTENT_W, 792f)
        drawElevatedCard(c, wheelCardRect, CARD_WHITE, BORDER_LIGHT)

        val gPhoneH = (wheelCardRect.height() - 24f).coerceAtMost(246f)
        val gPhoneW = (gPhoneH * 0.57f).coerceAtMost(142f)
        if (gamesScreenshot != null && !gamesScreenshot.bitmap.isRecycled) {
            drawPhoneScreenshotFrame(
                c = c,
                asset = gamesScreenshot,
                frameRect = RectF(MARGIN + 14f, y + 12f, MARGIN + 14f + gPhoneW, y + 12f + gPhoneH),
                badgeText = "GOAT • GAMES",
                arrows = listOf(
                    ScreenshotCalloutArrow(1, appStrings.navGames, 0.375f, 0.945f, 0.56f, 0.81f, ARROW_CORAL),
                    ScreenshotCalloutArrow(2, appStrings.selectStakeLabel, 0.50f, 0.36f, 0.50f, 0.21f, ARROW_GOLD),
                    ScreenshotCalloutArrow(3, appStrings.spinWheelTitle, 0.50f, 0.68f, 0.50f, 0.54f, ARROW_EMERALD),
                ),
            )
        } else {
            drawFortuneWheelIllustration(c, cx = MARGIN + 88f, cy = y + 104f, radius = 62f)
        }

        val rX = MARGIN + gPhoneW + 28f
        val rW = wheelCardRect.right - rX - 14f
        var wy = y + 14f
        val spinBadgeRect = RectF(rX, wy, rX + 146f, wy + 20f)
        c.drawRoundRect(spinBadgeRect, 10f, 10f, fillPaint(NAVY_DARK))
        drawCenteredSingleLine(c, "15s SPIN • UP TO 5x", spinBadgeRect.centerX(), spinBadgeRect.centerY() + 3f, 7.8f, GOLD, bold = true)
        wy += 28f

        val presets = listOf("1", "5", "10", "25", "50")
        val chipW = 46f
        presets.forEachIndexed { idx, txt ->
            val cx = rX + idx * (chipW + 6f)
            val isHi = idx == 2
            val r = RectF(cx, wy, cx + chipW, wy + 22f)
            c.drawRoundRect(r, 6f, 6f, fillPaint(if (isHi) GOLD else NAVY_MID))
            drawCenteredSingleLine(c, txt, r.centerX(), r.centerY() + 3f, 8.6f, if (isHi) NAVY_DARK else Color.WHITE, bold = true)
        }
        wy += 30f

        copy.sec3WheelBullets.forEach { bullet ->
            val bh = drawWrappedText(c, "• $bullet", rX, wy, rW, 8.5f, TEXT_DARK, bold = false, isRtl = copy.isRtl)
            wy += bh + 7f
        }

        drawFooter(c, copy, 2, TOTAL_PAGES)
        doc.finishPage(page)
    }

    // =========================================================================
    // PAGE 3: Daily Tasks (3 Arrows) & Purchase VIP Levels (3 Arrows)
    // =========================================================================
    private fun drawPage3DailyTasksAndVipLevels(
        doc: PdfDocument,
        copy: GoatGuideCopy,
        dailyTasksScreenshot: GuideScreenshotAsset?,
        vipLevelsScreenshot: GuideScreenshotAsset?,
    ) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 3).create())
        val c = page.canvas
        val appStrings = stringsFor(copy.language)
        drawPageBackground(c)
        drawSubPageHeader(c, copy)

        var y = 38f
        // TOP HALF: Daily Tasks & 7-Day Check-In with Dedicated 3-Arrow Screenshot
        y = drawSectionHeader(c, "4A. ${appStrings.tabDailyTasks} — ${copy.streakTitle}", y, copy.isRtl)
        val dailyCardH = 310f
        val dailyRect = RectF(MARGIN, y, MARGIN + CONTENT_W, y + dailyCardH)
        drawElevatedCard(c, dailyRect, CARD_WHITE, BORDER_LIGHT)

        val dPhoneW = 160f
        val dPhoneH = 282f
        if (dailyTasksScreenshot != null && !dailyTasksScreenshot.bitmap.isRecycled) {
            drawPhoneScreenshotFrame(
                c = c,
                asset = dailyTasksScreenshot,
                frameRect = RectF(MARGIN + 12f, y + 12f, MARGIN + 12f + dPhoneW, y + 12f + dPhoneH),
                badgeText = "GOAT • TASKS",
                arrows = listOf(
                    ScreenshotCalloutArrow(1, appStrings.navTasks, 0.625f, 0.945f, 0.44f, 0.81f, ARROW_CORAL),
                    ScreenshotCalloutArrow(2, appStrings.tabDailyTasks, 0.27f, 0.21f, 0.56f, 0.34f, ARROW_GOLD),
                    ScreenshotCalloutArrow(3, appStrings.claimCta, 0.50f, 0.56f, 0.50f, 0.45f, ARROW_EMERALD),
                ),
            )
        }

        val dRightX = MARGIN + dPhoneW + 26f
        val dRightW = dailyRect.right - dRightX - 14f
        var dy = y + 14f

        // 7-Day Streak Pill Bar
        drawWrappedText(c, copy.streakTitle, dRightX, dy, dRightW, 9f, NAVY_MID, bold = true, isRtl = copy.isRtl)
        dy += 18f
        val streakRewards = listOf("+1", "+1", "+2", "+2", "+3", "+4", "+5")
        val pillGap = 5f
        val pillW = (dRightW - pillGap * 6f) / 7f
        streakRewards.forEachIndexed { idx, reward ->
            val px = dRightX + idx * (pillW + pillGap)
            val pr = RectF(px, dy, px + pillW, dy + 34f)
            val isDay7 = idx == 6
            c.drawRoundRect(pr, 6f, 6f, fillPaint(if (isDay7) GOLD else NAVY_MID))
            drawCenteredSingleLine(c, "D${idx + 1}", pr.centerX(), pr.top + 12f, 7f, if (isDay7) NAVY_DARK else Color.parseColor("#A7B8D0"), bold = true)
            drawCenteredSingleLine(c, reward, pr.centerX(), pr.top + 26f, 8.8f, if (isDay7) NAVY_DARK else GOLD, bold = true)
        }
        dy += 44f

        val dailySteps = listOf(
            Triple(1, "${copy.clickPrefix} ${appStrings.navTasks}", ARROW_CORAL),
            Triple(2, "${copy.clickPrefix} ${appStrings.tabDailyTasks}", ARROW_GOLD),
            Triple(3, "${copy.clickPrefix} ${appStrings.claimCta}", ARROW_EMERALD),
        )
        dy = drawNumberedStepRows(
            c = c,
            startX = dRightX,
            startY = dy,
            width = dRightW,
            items = listOf(
                Triple(dailySteps[0].first, dailySteps[0].second, copy.sec4Title),
                Triple(dailySteps[1].first, dailySteps[1].second, copy.streakTitle),
                Triple(dailySteps[2].first, dailySteps[2].second, copy.missionsSummary),
            ),
            colors = listOf(ARROW_CORAL, GOLD_DEEP, EMERALD),
            isRtl = copy.isRtl,
        )
        y += dailyCardH + 14f

        // BOTTOM HALF: Purchase VIP Levels (GOAT 1-10) with Dedicated 3-Arrow Screenshot
        y = drawSectionHeader(c, "4B. ${copy.vipTableTitle}", y, copy.isRtl)
        val vipCardRect = RectF(MARGIN, y, MARGIN + CONTENT_W, 792f)
        drawElevatedCard(c, vipCardRect, CARD_WHITE, BORDER_LIGHT)

        val vPhoneW = 160f
        val vPhoneH = (vipCardRect.height() - 24f).coerceAtMost(284f)
        val vPhoneLeft = vipCardRect.right - vPhoneW - 12f
        if (vipLevelsScreenshot != null && !vipLevelsScreenshot.bitmap.isRecycled) {
            drawPhoneScreenshotFrame(
                c = c,
                asset = vipLevelsScreenshot,
                frameRect = RectF(vPhoneLeft, y + 12f, vPhoneLeft + vPhoneW, y + 12f + vPhoneH),
                badgeText = "GOAT • VIP",
                arrows = listOf(
                    ScreenshotCalloutArrow(1, appStrings.navTasks, 0.625f, 0.945f, 0.44f, 0.82f, ARROW_CORAL),
                    ScreenshotCalloutArrow(2, appStrings.tabVipLevels, 0.73f, 0.21f, 0.42f, 0.34f, ARROW_GOLD),
                    ScreenshotCalloutArrow(3, appStrings.tabVipLevels, 0.50f, 0.72f, 0.50f, 0.57f, ARROW_EMERALD),
                ),
            )
        }

        val tableW = vPhoneLeft - MARGIN - 20f
        val vipRows = listOf(
            Triple("Starter (L0)", "Free", Pair(1, "5")),
            Triple("GOAT 1", "1,000 ETB", Pair(2, "7")),
            Triple("GOAT 2", "3,500 ETB", Pair(4, "9")),
            Triple("GOAT 3", "7,000 ETB", Pair(6, "11")),
            Triple("GOAT 4", "15,000 ETB", Pair(10, "13")),
            Triple("GOAT 5", "25,000 ETB", Pair(15, "15")),
            Triple("GOAT 6", "50,000 ETB", Pair(25, "18")),
            Triple("GOAT 7", "75,000 ETB", Pair(35, "20")),
            Triple("GOAT 8", "100,000 ETB", Pair(50, "24")),
            Triple("GOAT 9", "150,000 ETB", Pair(70, "28")),
            Triple("GOAT 10", "200,000 ETB", Pair(100, "35")),
        )
        drawVipProgressTable(c, copy.vipHeaders, vipRows, y + 14f, tableW, leftX = MARGIN + 10f)

        drawFooter(c, copy, 3, TOTAL_PAGES)
        doc.finishPage(page)
    }

    // =========================================================================
    // PAGE 4: Share APK & How Gift Bonus Is Sent & Received (2 Dedicated Screenshots)
    // =========================================================================
    // PAGE 4: Share APK & Code (User's 3 Images, Arrows 1-4) + Gift Send & Receive (+5 Coins)
    // =========================================================================
    private fun drawPage4ShareApkAndGiftFlow(
        doc: PdfDocument,
        copy: GoatGuideCopy,
        shareStepBitmaps: List<Bitmap?>,
        giftUseStepBitmaps: List<Bitmap?>,
    ) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 4).create())
        val c = page.canvas
        val appStrings = stringsFor(copy.language)
        drawPageBackground(c)
        drawSubPageHeader(c, copy)

        var y = 38f
        y = drawSectionHeader(c, copy.sec5Title, y, copy.isRtl)

        // TOP HALF: 3 User Screenshots for Share APK & Code (Numbered Arrows 1-4) + Clear 2x2 Instructions
        val shareCardH = 344f
        val shareRect = RectF(MARGIN, y, MARGIN + CONTENT_W, y + shareCardH)
        drawElevatedCard(c, shareRect, CARD_WHITE, GOLD_DEEP)

        val sPhoneW = 128f
        val sPhoneH = 240f
        val sFlowGap = 36f
        val totalPhonesW = sPhoneW * 3f + sFlowGap * 2f
        val startPhonesX = shareRect.centerX() - totalPhonesW / 2f
        val sPhoneTop = y + 10f

        val sharePanels = listOf(
            Triple(
                shareStepBitmaps.getOrNull(0),
                "STEP 1 • ${appStrings.walletTabGift.uppercase()}",
                listOf(
                    ArrowNumberBadge(1, 0.585f, 0.802f),
                    ArrowNumberBadge(2, 0.783f, 0.352f),
                ),
            ),
            Triple(
                shareStepBitmaps.getOrNull(1),
                "STEP 2 • SHARE APK",
                listOf(
                    ArrowNumberBadge(3, 0.617f, 0.227f),
                ),
            ),
            Triple(
                shareStepBitmaps.getOrNull(2),
                "STEP 3 • SEND APP",
                listOf(
                    ArrowNumberBadge(4, 0.574f, 0.759f),
                ),
            ),
        )

        sharePanels.forEachIndexed { idx, (bmp, badgeText, arrowBadges) ->
            val pLeft = startPhonesX + idx * (sPhoneW + sFlowGap)
            if (bmp != null && !bmp.isRecycled) {
                drawNumberedArrowPhoneFrame(
                    c = c,
                    screenshot = bmp,
                    frameRect = RectF(pLeft, sPhoneTop, pLeft + sPhoneW, sPhoneTop + sPhoneH),
                    badgeText = badgeText,
                    arrowNumbers = arrowBadges,
                )
            }
            // Draw crisp flow arrow between phones (1 -> 2 -> 3)
            if (idx < 2) {
                val ax1 = pLeft + sPhoneW + 7f
                val ax2 = pLeft + sPhoneW + sFlowGap - 7f
                val ay = sPhoneTop + sPhoneH * 0.50f
                val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = GOLD_DEEP
                    strokeWidth = 2.6f
                    strokeCap = Paint.Cap.ROUND
                }
                c.drawLine(ax1, ay, ax2 - 4f, ay, arrowPaint)
                val headPath = Path().apply {
                    moveTo(ax2, ay)
                    lineTo(ax2 - 7f, ay - 5f)
                    lineTo(ax2 - 7f, ay + 5f)
                    close()
                }
                c.drawPath(headPath, fillPaint(GOLD_DEEP))
            }
        }

        // Full-width 2x2 Clear Action Instruction Strip underneath the 3 phones
        val stripTop = sPhoneTop + sPhoneH + 9f
        val stripRect = RectF(MARGIN + 10f, stripTop, shareRect.right - 10f, shareRect.bottom - 9f)
        c.drawRoundRect(stripRect, 8f, 8f, fillPaint(GOLD_SOFT_BG))
        c.drawRoundRect(stripRect, 8f, 8f, strokePaint(GOLD_DEEP, 0.9f))

        val sSteps = copy.shareApkArrowSteps
        val shareLegend = listOf(
            1 to (sSteps.getOrNull(0) ?: "${copy.clickPrefix} ${appStrings.navWallet}"),
            2 to (sSteps.getOrNull(1) ?: "${copy.clickPrefix} ${appStrings.walletTabGift}"),
            3 to (sSteps.getOrNull(2) ?: "${copy.clickPrefix} ${appStrings.shareApkAndCodeCta}"),
            4 to (sSteps.getOrNull(3) ?: "${copy.clickPrefix} Telegram / WhatsApp"),
        )
        val colW = (stripRect.width() - 24f) / 2f
        val rowH = (stripRect.height() - 12f) / 2f
        shareLegend.forEachIndexed { idx, (num, text) ->
            val col = idx % 2
            val row = idx / 2
            val ix = stripRect.left + 8f + col * (colW + 8f)
            val iy = stripRect.top + 6f + row * rowH
            val cx = ix + 8.5f
            val cy = iy + 10f
            c.drawCircle(cx, cy, 8f, fillPaint(ARROW_GOLD))
            c.drawCircle(cx, cy, 8f, strokePaint(NAVY_DARK, 1.1f))
            drawCenteredSingleLine(c, "$num", cx, cy + 2.8f, 7.6f, NAVY_DARK, bold = true)
            drawWrappedText(
                c,
                text,
                ix + 21f,
                iy + 3f,
                colW - 21f,
                7.6f,
                TEXT_DARK,
                bold = true,
                isRtl = copy.isRtl,
            )
        }
        y += shareCardH + 12f

        // BOTTOM HALF: Use Inviter Code & Redeem Gift Code (User's 2 Images, Numbered Arrows 1-6)
        val redeemCardRect = RectF(MARGIN, y, MARGIN + CONTENT_W, 792f)
        drawElevatedCard(c, redeemCardRect, CARD_WHITE, EMERALD)

        val rPhoneW = 142f
        val rPhoneH = 282f
        val rPhone1Left = MARGIN + 10f
        val rPhoneTop = y + 10f
        val gBmp1 = giftUseStepBitmaps.getOrNull(0)
        if (gBmp1 != null && !gBmp1.isRecycled) {
            drawNumberedArrowPhoneFrame(
                c = c,
                screenshot = gBmp1,
                frameRect = RectF(rPhone1Left, rPhoneTop, rPhone1Left + rPhoneW, rPhoneTop + rPhoneH),
                badgeText = "STEP 1 • INVITER CODE",
                arrowNumbers = listOf(
                    ArrowNumberBadge(1, 0.690f, 0.814f),
                    ArrowNumberBadge(2, 0.807f, 0.559f),
                    ArrowNumberBadge(3, 0.869f, 0.702f),
                ),
            )
        }

        val rPhone2Left = rPhone1Left + rPhoneW + 10f
        val gBmp2 = giftUseStepBitmaps.getOrNull(1)
        if (gBmp2 != null && !gBmp2.isRecycled) {
            drawNumberedArrowPhoneFrame(
                c = c,
                screenshot = gBmp2,
                frameRect = RectF(rPhone2Left, rPhoneTop, rPhone2Left + rPhoneW, rPhoneTop + rPhoneH),
                badgeText = "STEP 2 • REDEEM +5 COINS",
                arrowNumbers = listOf(
                    ArrowNumberBadge(4, 0.633f, 0.824f),
                    ArrowNumberBadge(5, 0.843f, 0.553f),
                    ArrowNumberBadge(6, 0.857f, 0.688f),
                ),
            )
        }

        val rRightX = rPhone2Left + rPhoneW + 11f
        val rRightW = redeemCardRect.right - rRightX - 10f
        var ry = y + 12f

        // Header pill for Inviter & Gift Code steps
        val giftPill = RectF(rRightX, ry, rRightX + rRightW, ry + 20f)
        c.drawRoundRect(giftPill, 6f, 6f, fillPaint(NAVY_DARK))
        c.drawRoundRect(giftPill, 6f, 6f, strokePaint(EMERALD, 0.9f))
        drawCenteredSingleLine(c, "+5 GOAT COINS • INVITER & GIFT CODE", giftPill.centerX(), giftPill.centerY() + 2.6f, 6.8f, GOLD, bold = true)
        ry += 27f

        val gSteps = copy.giftCodeArrowSteps
        val giftLegend = listOf(
            1 to (gSteps.getOrNull(0) ?: "${copy.clickPrefix} ${appStrings.navWallet} → ${appStrings.walletTabGift}"),
            2 to (gSteps.getOrNull(1) ?: "${copy.enterPrefix} GOAT-INV-..."),
            3 to (gSteps.getOrNull(2) ?: "${copy.clickPrefix} Verify & Generate Gift Code"),
            4 to (gSteps.getOrNull(3) ?: "${copy.clickPrefix} ${appStrings.navWallet} → ${appStrings.walletTabGift}"),
            5 to (gSteps.getOrNull(4) ?: "${copy.enterPrefix} GOAT-GIFT-..."),
            6 to (gSteps.getOrNull(5) ?: "${copy.clickPrefix} Claim +5 GOAT Coins"),
        )
        giftLegend.forEach { (num, text) ->
            if (ry < rPhoneTop + rPhoneH - 8f) {
                val cx = rRightX + 8f
                val cy = ry + 7f
                c.drawCircle(cx, cy, 7.6f, fillPaint(ARROW_GOLD))
                c.drawCircle(cx, cy, 7.6f, strokePaint(NAVY_DARK, 1.0f))
                drawCenteredSingleLine(c, "$num", cx, cy + 2.6f, 7.3f, NAVY_DARK, bold = true)
                val h = drawWrappedText(
                    c,
                    text,
                    rRightX + 19f,
                    ry + 1f,
                    rRightW - 19f,
                    7.1f,
                    TEXT_DARK,
                    bold = true,
                    isRtl = copy.isRtl,
                )
                ry += maxOf(h, 14f) + 6f
            }
        }

        // Full-width Golden Rules Box at bottom of card
        val rulesTop = (rPhoneTop + rPhoneH + 8f).coerceAtMost(redeemCardRect.bottom - 66f)
        val rulesRect = RectF(MARGIN + 10f, rulesTop, redeemCardRect.right - 10f, redeemCardRect.bottom - 9f)
        c.drawRoundRect(rulesRect, 8f, 8f, fillPaint(GOLD_SOFT_BG))
        c.drawRoundRect(rulesRect, 8f, 8f, strokePaint(GOLD_DEEP, 0.9f))
        var rby = rulesRect.top + 6f
        val rtH = drawWrappedText(c, copy.inviteRulesTitle, rulesRect.left + 9f, rby, rulesRect.width() - 18f, 7.6f, Color.parseColor("#6B4700"), bold = true, isRtl = copy.isRtl)
        rby += rtH + 2.5f
        val rulesLine = copy.inviteRules.joinToString("  •  ")
        drawWrappedText(c, "• $rulesLine", rulesRect.left + 9f, rby, rulesRect.width() - 18f, 7.0f, Color.parseColor("#2B2314"), bold = false, isRtl = copy.isRtl)

        drawFooter(c, copy, 4, TOTAL_PAGES)
        doc.finishPage(page)
    }

    // =========================================================================
    // PAGE 5: How to Exchange (User's 2 Images with Numbered Arrows 1-5) & How to Transfer
    // =========================================================================
    private fun drawPage5ExchangeAndTransfer(
        doc: PdfDocument,
        copy: GoatGuideCopy,
        exchangeStepBitmaps: List<Bitmap?>,
        transferScreenshot: GuideScreenshotAsset?,
    ) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 5).create())
        val c = page.canvas
        val appStrings = stringsFor(copy.language)
        drawPageBackground(c)
        drawSubPageHeader(c, copy)

        var y = 38f
        // TOP HALF: How to Exchange Coins <-> ETB (2 user screenshots with numbered arrows 1-5)
        y = drawSectionHeader(c, "6A. ${appStrings.walletTabExchange} — ${appStrings.exchangeTitle}", y, copy.isRtl)
        val exCardH = 334f
        val exRect = RectF(MARGIN, y, MARGIN + CONTENT_W, y + exCardH)
        drawElevatedCard(c, exRect, CARD_WHITE, EMERALD)

        val ePhoneW = 148f
        val ePhoneH = 306f
        val ePhone1Left = MARGIN + 10f
        val ePhoneTop = y + 14f
        val exBmp1 = exchangeStepBitmaps.getOrNull(0)
        if (exBmp1 != null && !exBmp1.isRecycled) {
            drawNumberedArrowPhoneFrame(
                c = c,
                screenshot = exBmp1,
                frameRect = RectF(ePhone1Left, ePhoneTop, ePhone1Left + ePhoneW, ePhoneTop + ePhoneH),
                badgeText = "STEP 1 • ${appStrings.walletTabExchange.uppercase()}",
                arrowNumbers = listOf(
                    ArrowNumberBadge(1, 0.764f, 0.772f),
                    ArrowNumberBadge(2, 0.804f, 0.235f),
                ),
            )
        }

        val ePhone2Left = ePhone1Left + ePhoneW + 10f
        val exBmp2 = exchangeStepBitmaps.getOrNull(1)
        if (exBmp2 != null && !exBmp2.isRecycled) {
            drawNumberedArrowPhoneFrame(
                c = c,
                screenshot = exBmp2,
                frameRect = RectF(ePhone2Left, ePhoneTop, ePhone2Left + ePhoneW, ePhoneTop + ePhoneH),
                badgeText = "STEP 2 • ${appStrings.executeExchangeCta.uppercase()}",
                arrowNumbers = listOf(
                    ArrowNumberBadge(3, 0.135f, 0.180f),
                    ArrowNumberBadge(4, 0.838f, 0.377f),
                    ArrowNumberBadge(5, 0.842f, 0.624f),
                ),
            )
        }

        val eRightX = ePhone2Left + ePhoneW + 12f
        val eRightW = exRect.right - eRightX - 10f
        var ey = y + 14f

        // Rate highlight pill
        val ratePill = RectF(eRightX, ey, eRightX + eRightW, ey + 24f)
        c.drawRoundRect(ratePill, 7f, 7f, fillPaint(NAVY_DARK))
        c.drawRoundRect(ratePill, 7f, 7f, strokePaint(GOLD, 0.9f))
        drawCenteredSingleLine(c, copy.kpiCoinVal, ratePill.centerX(), ratePill.centerY() + 3f, 8.2f, GOLD, bold = true)
        ey += 32f

        val exchangeLegend = listOf(
            1 to (copy.exchangeArrowSteps.getOrNull(0) ?: "${copy.clickPrefix} ${appStrings.navWallet}"),
            2 to (copy.exchangeArrowSteps.getOrNull(1) ?: "${copy.clickPrefix} ${appStrings.walletTabExchange}"),
            3 to (copy.exchangeArrowSteps.getOrNull(2) ?: "${copy.clickPrefix} ${appStrings.sellCoinsMode("ETB")}"),
            4 to (copy.exchangeArrowSteps.getOrNull(3) ?: "${copy.enterPrefix} ${appStrings.amountToConvertLabel}"),
            5 to (copy.exchangeArrowSteps.getOrNull(4) ?: "${copy.clickPrefix} ${appStrings.executeExchangeCta}"),
        )
        exchangeLegend.forEach { (num, label) ->
            if (ey < exRect.bottom - 50f) {
                val cx = eRightX + 8.5f
                val cy = ey + 7.5f
                c.drawCircle(cx, cy, 8f, fillPaint(ARROW_GOLD))
                c.drawCircle(cx, cy, 8f, strokePaint(NAVY_DARK, 1.1f))
                drawCenteredSingleLine(c, "$num", cx, cy + 2.8f, 7.6f, NAVY_DARK, bold = true)
                val h = drawWrappedText(
                    c,
                    label,
                    eRightX + 20f,
                    ey + 1f,
                    eRightW - 20f,
                    7.3f,
                    TEXT_DARK,
                    bold = true,
                    isRtl = copy.isRtl,
                )
                ey += maxOf(h, 15f) + 7f
            }
        }

        // Instant zero-fee summary pill
        val exNoteTop = (ey + 2f).coerceAtMost(exRect.bottom - 54f)
        if (exNoteTop < exRect.bottom - 24f) {
            val noteRect = RectF(eRightX, exNoteTop, eRightX + eRightW, exRect.bottom - 12f)
            c.drawRoundRect(noteRect, 7f, 7f, fillPaint(EMERALD_SOFT_BG))
            c.drawRoundRect(noteRect, 7f, 7f, strokePaint(EMERALD, 0.9f))
            drawWrappedText(
                c,
                copy.wallet2Body,
                noteRect.left + 7f,
                noteRect.top + 6f,
                noteRect.width() - 14f,
                7.0f,
                Color.parseColor("#0D4D33"),
                bold = true,
                isRtl = copy.isRtl,
            )
        }
        y += exCardH + 12f

        // BOTTOM HALF: How to Transfer (VIP Money Transfer)
        y = drawSectionHeader(c, "6B. ${appStrings.walletTabTransfer} — ${copy.vipTransferTitle}", y, copy.isRtl)
        val trCardRect = RectF(MARGIN, y, MARGIN + CONTENT_W, 792f)
        drawElevatedCard(c, trCardRect, CARD_WHITE, ROYAL_BLUE)

        val tPhoneW = 166f
        val tPhoneH = (trCardRect.height() - 24f).coerceAtMost(298f)
        val tPhoneLeft = trCardRect.right - tPhoneW - 12f
        if (transferScreenshot != null && !transferScreenshot.bitmap.isRecycled) {
            drawPhoneScreenshotFrame(
                c = c,
                asset = transferScreenshot,
                frameRect = RectF(tPhoneLeft, y + 12f, tPhoneLeft + tPhoneW, y + 12f + tPhoneH),
                badgeText = "GOAT • TRANSFER",
                arrows = listOf(
                    ScreenshotCalloutArrow(1, appStrings.navWallet, 0.875f, 0.945f, 0.46f, 0.82f, ARROW_CORAL),
                    ScreenshotCalloutArrow(2, appStrings.walletTabTransfer, 0.32f, 0.13f, 0.56f, 0.25f, ARROW_GOLD),
                    ScreenshotCalloutArrow(3, "${appStrings.transferSendMoneyTab}/${appStrings.transferReceiveMoneyTab}", 0.50f, 0.37f, 0.50f, 0.52f, ARROW_CYAN),
                ),
            )
        }

        val tLeftX = MARGIN + 14f
        val tLeftW = tPhoneLeft - tLeftX - 14f
        var ty = y + 16f
        ty = drawNumberedStepRows(
            c = c,
            startX = tLeftX,
            startY = ty,
            width = tLeftW,
            items = listOf(
                Triple(1, "${copy.clickPrefix} ${appStrings.navWallet} → ${appStrings.walletTabTransfer}", copy.vipTransferTitle),
                Triple(2, "${copy.clickPrefix} ${appStrings.transferSendMoneyTab}", copy.vipTransferBody),
                Triple(3, "${copy.clickPrefix} ${appStrings.transferReceiveMoneyTab}", appStrings.transferReceiveMoneySubtitle),
            ),
            colors = listOf(ARROW_CORAL, GOLD_DEEP, ROYAL_BLUE),
            isRtl = copy.isRtl,
        )

        drawFooter(c, copy, 5, TOTAL_PAGES)
        doc.finishPage(page)
    }

    // =========================================================================
    // PAGE 6: 3-Wallet Architecture + 4-Screen Numbered How to Recharge (CBE, Customer Service Only)
    // =========================================================================
    private fun drawPage6WalletEcosystemAndRecharge(
        doc: PdfDocument,
        copy: GoatGuideCopy,
        rechargeStepBitmaps: List<Bitmap?>,
    ) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 6).create())
        val c = page.canvas
        val appStrings = stringsFor(copy.language)
        drawPageBackground(c)
        drawSubPageHeader(c, copy)

        var y = 36f
        y = drawSectionHeader(c, copy.sec6Title, y, copy.isRtl)

        // 3 Color-Coded Wallet Cards (compact strip)
        val wGap = 8f
        val wCardW = (CONTENT_W - wGap * 2f) / 3f
        val wCardH = 74f
        val wallets = listOf(
            Triple(copy.wallet1Title, copy.wallet1Body, GOLD_DEEP),
            Triple(copy.wallet2Title, copy.wallet2Body, EMERALD),
            Triple(copy.wallet3Title, copy.wallet3Body, PURPLE),
        )
        wallets.forEachIndexed { idx, (wTitle, wBody, accent) ->
            val wx = MARGIN + idx * (wCardW + wGap)
            val wr = RectF(wx, y, wx + wCardW, y + wCardH)
            drawElevatedCard(c, wr, CARD_WHITE, BORDER_LIGHT)
            c.drawRoundRect(RectF(wx, y, wx + wCardW, y + 18f), 8f, 8f, fillPaint(accent))
            drawCenteredSingleLine(c, wTitle, wr.centerX(), y + 12f, 7.6f, Color.WHITE, bold = true)
            drawWrappedText(c, wBody, wx + 7f, y + 22f, wCardW - 14f, 7.1f, TEXT_DARK, bold = false, isRtl = copy.isRtl)
        }
        y += wCardH + 8f

        // Customer Service Deposit Account Notice Banner (STRICTLY NO HARDCODED BANK ACCOUNT!)
        val csBarH = 38f
        val csBar = RectF(MARGIN, y, MARGIN + CONTENT_W, y + csBarH)
        c.drawRoundRect(csBar, 9f, 9f, fillPaint(NAVY_DARK))
        c.drawRoundRect(csBar, 9f, 9f, strokePaint(GOLD, 1.2f))
        drawCenteredSingleLine(
            c,
            "${copy.rechargeCustomerServiceNotice}  •  ${appStrings.rechargeRuleTitle("500 ETB")}",
            csBar.centerX(),
            csBar.top + 15f,
            7.7f,
            Color.WHITE,
            bold = true,
        )
        drawCenteredSingleLine(
            c,
            "${copy.rechargeCustomerServiceLabel}:  ${ReceiptImageUtils.SUPPORT_TELEGRAM_URL}",
            csBar.centerX(),
            csBar.top + 30f,
            8.4f,
            ARROW_CYAN,
            bold = true,
        )
        y += csBarH + 10f

        // Section 6C: 4-Screen Step-by-Step Recharge Guide (User's exact 4 images with numbered arrows 1-10)
        y = drawSectionHeader(c, "6C. ${appStrings.walletTabRecharge} — ${copy.rechargeTitle}", y, copy.isRtl)

        val colGap = 10f
        val rowGap = 10f
        val cellW = (CONTENT_W - colGap) / 2f
        val cellH = ((792f - y) - rowGap) / 2f

        data class RechargePanelSpec(
            val bitmap: Bitmap?,
            val badgeText: String,
            val accentColor: Int,
            val arrowNumbers: List<ArrowNumberBadge>,
            val legendItems: List<Pair<Int, String>>,
        )

        val rSteps = copy.rechargeArrowSteps
        val panels = listOf(
            // Screen 1: Wallet (1) -> Recharge (2)
            RechargePanelSpec(
                bitmap = rechargeStepBitmaps.getOrNull(0),
                badgeText = "STEP 1 • ${appStrings.walletTabRecharge.uppercase()}",
                accentColor = GOLD_DEEP,
                arrowNumbers = listOf(
                    ArrowNumberBadge(1, 0.569f, 0.814f),
                    ArrowNumberBadge(2, 0.389f, 0.105f),
                ),
                legendItems = listOf(
                    1 to (rSteps.getOrNull(0) ?: "${copy.clickPrefix} ${appStrings.navWallet}"),
                    2 to (rSteps.getOrNull(1) ?: "${copy.clickPrefix} ${appStrings.walletTabRecharge}"),
                ),
            ),
            // Screen 2: Select Commercial Bank of Ethiopia (3)
            RechargePanelSpec(
                bitmap = rechargeStepBitmaps.getOrNull(1),
                badgeText = "STEP 2 • CBE BANK",
                accentColor = EMERALD,
                arrowNumbers = listOf(
                    ArrowNumberBadge(3, 0.529f, 0.610f),
                ),
                legendItems = listOf(
                    3 to (rSteps.getOrNull(2) ?: "${copy.clickPrefix} Commercial Bank of Ethiopia (CBE)"),
                ),
            ),
            // Screen 3: Amount (4) -> FT Code (5) -> Upload Receipt (6) -> Submit (7)
            RechargePanelSpec(
                bitmap = rechargeStepBitmaps.getOrNull(2),
                badgeText = "STEP 3 • TRANSFER PROOF",
                accentColor = ROYAL_BLUE,
                arrowNumbers = listOf(
                    ArrowNumberBadge(4, 0.650f, 0.130f),
                    ArrowNumberBadge(5, 0.860f, 0.324f),
                    ArrowNumberBadge(6, 0.869f, 0.560f),
                    ArrowNumberBadge(7, 0.419f, 0.789f),
                ),
                legendItems = listOf(
                    4 to (rSteps.getOrNull(3) ?: "${copy.enterPrefix} ${appStrings.rechargeAmountLabel("ETB")}"),
                    5 to (rSteps.getOrNull(4) ?: "${copy.enterPrefix} Bank Reference / FT Code"),
                    6 to (rSteps.getOrNull(5) ?: "${copy.clickPrefix} Upload Receipt Screenshot"),
                    7 to (rSteps.getOrNull(6) ?: "${copy.clickPrefix} Submit for Approval"),
                ),
            ),
            // Screen 4: Pending (8) -> Verification Code XXXXX-XXXXX (9) -> Approve (10)
            RechargePanelSpec(
                bitmap = rechargeStepBitmaps.getOrNull(3),
                badgeText = "STEP 4 • ${appStrings.walletSubTabPending.uppercase()}",
                accentColor = PURPLE,
                arrowNumbers = listOf(
                    ArrowNumberBadge(8, 0.414f, 0.185f),
                    ArrowNumberBadge(9, 0.254f, 0.714f),
                    ArrowNumberBadge(10, 0.719f, 0.714f),
                ),
                legendItems = listOf(
                    8 to (rSteps.getOrNull(7) ?: "${copy.clickPrefix} ${appStrings.walletSubTabPending}"),
                    9 to (rSteps.getOrNull(8) ?: "${copy.enterPrefix} Verification Code (XXXXX-XXXXX)"),
                    10 to (rSteps.getOrNull(9) ?: "${copy.clickPrefix} Approve"),
                ),
            ),
        )

        panels.forEachIndexed { idx, spec ->
            val col = idx % 2
            val row = idx / 2
            val left = MARGIN + col * (cellW + colGap)
            val top = y + row * (cellH + rowGap)
            val cardRect = RectF(left, top, left + cellW, top + cellH)
            drawElevatedCard(c, cardRect, CARD_WHITE, spec.accentColor)

            // Left side of cell: Phone Frame with user's exact Recharge image + ONLY numbered badges on red arrows
            val phoneH = cellH - 18f
            val phoneW = (phoneH * 0.535f).coerceAtMost(138f)
            val phoneRect = RectF(left + 8f, top + 8f, left + 8f + phoneW, top + 8f + phoneH)
            if (spec.bitmap != null && !spec.bitmap.isRecycled) {
                drawNumberedArrowPhoneFrame(
                    c = c,
                    screenshot = spec.bitmap,
                    frameRect = phoneRect,
                    badgeText = spec.badgeText,
                    arrowNumbers = spec.arrowNumbers,
                )
            }

            // Right side of cell: Clean numbered legend matching the arrow numbers on that screen
            val textX = phoneRect.right + 9f
            val textW = cardRect.right - textX - 8f
            var ty = top + 12f

            // Screen step header pill
            val pillRect = RectF(textX, ty, textX + textW, ty + 18f)
            c.drawRoundRect(pillRect, 6f, 6f, fillPaint(NAVY_DARK))
            drawCenteredSingleLine(c, spec.badgeText, pillRect.centerX(), pillRect.centerY() + 2.5f, 6.8f, GOLD, bold = true)
            ty += 24f

            val stepGap = if (spec.legendItems.size >= 4) 6f else 8f
            val stepFont = if (spec.legendItems.size >= 4) 7.1f else 7.4f
            spec.legendItems.forEach { (num, desc) ->
                if (ty < cardRect.bottom - 16f) {
                    val cx = textX + 8.5f
                    val cy = ty + 7.5f
                    c.drawCircle(cx, cy, 8f, fillPaint(ARROW_GOLD))
                    c.drawCircle(cx, cy, 8f, strokePaint(NAVY_DARK, 1.1f))
                    drawCenteredSingleLine(c, "$num", cx, cy + 2.8f, 7.6f, NAVY_DARK, bold = true)
                    val h = drawWrappedText(
                        c,
                        desc,
                        textX + 20f,
                        ty + 1f,
                        textW - 20f,
                        stepFont,
                        TEXT_DARK,
                        bold = true,
                        isRtl = copy.isRtl,
                    )
                    ty += maxOf(h, 15f) + stepGap
                }
            }

            // Extra Customer Service reminder on Cards 1 & 2 where there is generous breathing room
            if (idx == 0 || idx == 1) {
                val tipTop = (ty + 4f).coerceAtMost(cardRect.bottom - 62f)
                if (tipTop < cardRect.bottom - 24f) {
                    val tipRect = RectF(textX, tipTop, textX + textW, cardRect.bottom - 10f)
                    c.drawRoundRect(tipRect, 6f, 6f, fillPaint(GOLD_SOFT_BG))
                    c.drawRoundRect(tipRect, 6f, 6f, strokePaint(GOLD_DEEP, 0.8f))
                    val tipText = if (idx == 0) {
                        "${copy.rechargeCustomerServiceLabel}:\n${ReceiptImageUtils.SUPPORT_TELEGRAM_URL}"
                    } else {
                        copy.rechargeCustomerServiceNotice
                    }
                    drawWrappedText(
                        c,
                        tipText,
                        tipRect.left + 6f,
                        tipRect.top + 6f,
                        tipRect.width() - 12f,
                        6.8f,
                        Color.parseColor("#6B4700"),
                        bold = true,
                        isRtl = copy.isRtl,
                    )
                }
            }
        }

        drawFooter(c, copy, 6, TOTAL_PAGES)
        doc.finishPage(page)
    }

    /**
     * Renders a user-provided screenshot that already contains red guide arrows inside a sleek
     * smartphone mockup frame and overlays ONLY clean numbered circular badges directly on each
     * arrow (zero extra arrows or text clutter).
     */
    private fun drawNumberedArrowPhoneFrame(
        c: Canvas,
        screenshot: Bitmap,
        frameRect: RectF,
        badgeText: String,
        arrowNumbers: List<ArrowNumberBadge>,
        showPhoneChrome: Boolean = true,
    ) {
        val outerRadius = if (showPhoneChrome) 13f else 10f
        val bezel = 3.8f
        val topBezel = if (showPhoneChrome) 9.5f else 3.8f
        val bottomBezel = if (showPhoneChrome) 9f else 3.8f

        c.drawRoundRect(
            RectF(frameRect.left + 2f, frameRect.top + 3f, frameRect.right + 2f, frameRect.bottom + 3f),
            outerRadius,
            outerRadius,
            fillPaint(Color.argb(40, 11, 19, 32)),
        )
        c.drawRoundRect(frameRect, outerRadius, outerRadius, fillPaint(Color.parseColor("#0D1524")))
        c.drawRoundRect(frameRect, outerRadius, outerRadius, strokePaint(GOLD, 1.2f))

        if (showPhoneChrome) {
            val speakerW = frameRect.width() * 0.24f
            c.drawRoundRect(
                RectF(frameRect.centerX() - speakerW / 2f, frameRect.top + 3.6f, frameRect.centerX() + speakerW / 2f, frameRect.top + 5.8f),
                1.8f, 1.8f, fillPaint(Color.parseColor("#2B3B54")),
            )
        }

        val screenRect = RectF(
            frameRect.left + bezel,
            frameRect.top + topBezel,
            frameRect.right - bezel,
            frameRect.bottom - bottomBezel,
        )
        val innerRadius = if (showPhoneChrome) 9f else 7f
        val screenPath = Path().apply {
            addRoundRect(screenRect, innerRadius, innerRadius, Path.Direction.CW)
        }

        val bmpW = screenshot.width.coerceAtLeast(1)
        val bmpH = screenshot.height.coerceAtLeast(1)
        val srcRect = Rect(0, 0, bmpW, bmpH)
        val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // Aspect-preserving fit inside screenRect so image & arrow coordinates remain 100% undistorted
        val scale = minOf(screenRect.width() / bmpW.toFloat(), screenRect.height() / bmpH.toFloat())
        val drawW = bmpW * scale
        val drawH = bmpH * scale
        val dx = screenRect.left + (screenRect.width() - drawW) / 2f
        val dy = screenRect.top + (screenRect.height() - drawH) / 2f
        val drawRect = RectF(dx, dy, dx + drawW, dy + drawH)

        c.save()
        c.clipPath(screenPath)
        c.drawRect(screenRect, fillPaint(NAVY_DARK))
        c.drawBitmap(screenshot, srcRect, drawRect, bmpPaint)
        arrowNumbers.forEach { badge ->
            val bx = drawRect.left + drawRect.width() * badge.normX
            val by = drawRect.top + drawRect.height() * badge.normY
            val r = (minOf(drawRect.width(), drawRect.height()) * 0.082f).coerceIn(8.5f, 11.8f)
            // Subtle drop shadow + high-contrast white ring + bright gold circle + crisp navy digit
            c.drawCircle(bx + 1f, by + 1.4f, r + 1.4f, fillPaint(Color.argb(145, 0, 0, 0)))
            c.drawCircle(bx, by, r + 1.5f, fillPaint(Color.WHITE))
            c.drawCircle(bx, by, r, fillPaint(ARROW_GOLD))
            c.drawCircle(bx, by, r, strokePaint(NAVY_DARK, 1.0f))
            val fontSize = if (badge.stepNumber >= 10) r * 1.02f else r * 1.18f
            drawCenteredSingleLine(c, "${badge.stepNumber}", bx, by + fontSize * 0.35f, fontSize, NAVY_DARK, bold = true)
        }
        c.restore()

        c.drawRoundRect(screenRect, innerRadius, innerRadius, strokePaint(Color.argb(80, 255, 255, 255), 0.6f))

        if (showPhoneChrome) {
            val homeW = frameRect.width() * 0.30f
            c.drawRoundRect(
                RectF(frameRect.centerX() - homeW / 2f, frameRect.bottom - 5.0f, frameRect.centerX() + homeW / 2f, frameRect.bottom - 3.0f),
                1.4f, 1.4f, fillPaint(Color.parseColor("#556A8A")),
            )
        }
    }

    // =========================================================================
    // PAGE 7: How to Withdraw (User's 3 Images, Numbered Arrows 1-7) + Summary Steps
    // =========================================================================
    private fun drawPage7WithdrawGuide(
        doc: PdfDocument,
        copy: GoatGuideCopy,
        withdrawStepBitmaps: List<Bitmap?>,
    ) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 7).create())
        val c = page.canvas
        val appStrings = stringsFor(copy.language)
        drawPageBackground(c)
        drawSubPageHeader(c, copy)

        var y = 38f
        // Section 7: Withdrawals (0-72 Hours) with User's 3 Annotated Screenshots (Arrows 1-7)
        y = drawSectionHeader(c, copy.sec7Title, y, copy.isRtl)
        val wdCardTop = y
        val wdCardH = 516f
        val wdRect = RectF(MARGIN, wdCardTop, MARGIN + CONTENT_W, wdCardTop + wdCardH)
        drawElevatedCard(c, wdRect, CARD_WHITE, EMERALD)

        // Top Payout Channel Badges Row
        val badgeColors = listOf(
            Color.parseColor("#009FE3"),
            Color.parseColor("#6B2D8B"),
            Color.parseColor("#1F3C88"),
            Color.parseColor("#00897B"),
        )
        val bGap = 8f
        val bCount = copy.withdrawBadges.size.coerceAtLeast(1)
        val bW = (CONTENT_W - 24f - bGap * (bCount - 1)) / bCount
        val bTop = wdCardTop + 10f
        copy.withdrawBadges.forEachIndexed { idx, name ->
            val bx = MARGIN + 12f + idx * (bW + bGap)
            val br = RectF(bx, bTop, bx + bW, bTop + 21f)
            c.drawRoundRect(br, 7f, 7f, fillPaint(badgeColors[idx % badgeColors.size]))
            drawCenteredSingleLine(c, name, br.centerX(), br.centerY() + 2.8f, 8.0f, Color.WHITE, bold = true)
        }

        // 3 User Withdraw Screenshots with Numbered Badges (1-7) + Connecting Flow Arrows
        val wPhoneW = 142f
        val wPhoneH = 286f
        val wFlowGap = 28f
        val totalPhonesW = wPhoneW * 3f + wFlowGap * 2f
        val startPhonesX = wdRect.centerX() - totalPhonesW / 2f
        val wPhoneTop = bTop + 30f

        val withdrawPanels = listOf(
            Triple(
                withdrawStepBitmaps.getOrNull(0),
                "STEP 1 • ${appStrings.walletTabWithdraw.uppercase()}",
                listOf(
                    ArrowNumberBadge(1, 0.576f, 0.794f),
                    ArrowNumberBadge(2, 0.592f, 0.379f),
                ),
            ),
            Triple(
                withdrawStepBitmaps.getOrNull(1),
                "STEP 2 • BANK",
                listOf(
                    ArrowNumberBadge(3, 0.644f, 0.127f),
                ),
            ),
            Triple(
                withdrawStepBitmaps.getOrNull(2),
                "STEP 3 • REQUEST",
                listOf(
                    ArrowNumberBadge(4, 0.308f, 0.264f),
                    ArrowNumberBadge(5, 0.321f, 0.420f),
                    ArrowNumberBadge(6, 0.203f, 0.500f),
                    ArrowNumberBadge(7, 0.843f, 0.768f),
                ),
            ),
        )

        withdrawPanels.forEachIndexed { idx, (bmp, badgeText, arrowBadges) ->
            val pLeft = startPhonesX + idx * (wPhoneW + wFlowGap)
            if (bmp != null && !bmp.isRecycled) {
                drawNumberedArrowPhoneFrame(
                    c = c,
                    screenshot = bmp,
                    frameRect = RectF(pLeft, wPhoneTop, pLeft + wPhoneW, wPhoneTop + wPhoneH),
                    badgeText = badgeText,
                    arrowNumbers = arrowBadges,
                )
            }
            if (idx < 2) {
                val ax1 = pLeft + wPhoneW + 5f
                val ax2 = pLeft + wPhoneW + wFlowGap - 5f
                val ay = wPhoneTop + wPhoneH * 0.50f
                val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = EMERALD
                    strokeWidth = 2.6f
                    strokeCap = Paint.Cap.ROUND
                }
                c.drawLine(ax1, ay, ax2 - 4f, ay, arrowPaint)
                val headPath = Path().apply {
                    moveTo(ax2, ay)
                    lineTo(ax2 - 7f, ay - 5f)
                    lineTo(ax2 - 7f, ay + 5f)
                    close()
                }
                c.drawPath(headPath, fillPaint(EMERALD))
            }
        }

        // Full-width 2-Column Clear Action Instruction Box (Steps 1-7)
        val stripTop = wPhoneTop + wPhoneH + 10f
        val stripRect = RectF(MARGIN + 10f, stripTop, wdRect.right - 10f, wdRect.bottom - 10f)
        c.drawRoundRect(stripRect, 8f, 8f, fillPaint(EMERALD_SOFT_BG))
        c.drawRoundRect(stripRect, 8f, 8f, strokePaint(EMERALD, 0.9f))

        val wSteps = copy.withdrawArrowSteps
        val leftItems = listOf(
            1 to (wSteps.getOrNull(0) ?: "${copy.clickPrefix} ${appStrings.navWallet}"),
            2 to (wSteps.getOrNull(1) ?: "${copy.clickPrefix} ${appStrings.walletTabWithdraw}"),
            3 to (wSteps.getOrNull(2) ?: "${copy.clickPrefix} Telebirr / CBE / Dashen / Coop"),
            4 to (wSteps.getOrNull(3) ?: "${copy.enterPrefix} ${appStrings.accountHolderLabel}"),
        )
        val rightItems = listOf(
            5 to (wSteps.getOrNull(4) ?: "${copy.enterPrefix} ${appStrings.phoneNumberLabel}"),
            6 to (wSteps.getOrNull(5) ?: "${copy.enterPrefix} ${appStrings.currencyToWithdrawLabel("ETB")}"),
            7 to (wSteps.getOrNull(6) ?: "${copy.clickPrefix} ${appStrings.confirmWithdrawalCta}"),
        )

        val colW = (stripRect.width() - 24f) / 2f
        val leftX = stripRect.left + 8f
        val rightX = leftX + colW + 8f

        var ly = stripRect.top + 9f
        leftItems.forEach { (num, text) ->
            if (ly < stripRect.bottom - 14f) {
                val cx = leftX + 8.5f
                val cy = ly + 7.5f
                c.drawCircle(cx, cy, 7.8f, fillPaint(ARROW_GOLD))
                c.drawCircle(cx, cy, 7.8f, strokePaint(NAVY_DARK, 1.0f))
                drawCenteredSingleLine(c, "$num", cx, cy + 2.7f, 7.5f, NAVY_DARK, bold = true)
                val h = drawWrappedText(c, text, leftX + 20f, ly + 1f, colW - 20f, 7.5f, TEXT_DARK, bold = true, isRtl = copy.isRtl)
                ly += maxOf(h, 15f) + 7f
            }
        }

        var ry = stripRect.top + 9f
        rightItems.forEach { (num, text) ->
            if (ry < stripRect.bottom - 34f) {
                val cx = rightX + 8.5f
                val cy = ry + 7.5f
                c.drawCircle(cx, cy, 7.8f, fillPaint(ARROW_GOLD))
                c.drawCircle(cx, cy, 7.8f, strokePaint(NAVY_DARK, 1.0f))
                drawCenteredSingleLine(c, "$num", cx, cy + 2.7f, 7.5f, NAVY_DARK, bold = true)
                val h = drawWrappedText(c, text, rightX + 20f, ry + 1f, colW - 20f, 7.5f, TEXT_DARK, bold = true, isRtl = copy.isRtl)
                ry += maxOf(h, 15f) + 7f
            }
        }

        // Quick limits pill under step 7
        val limitPillTop = (ry + 4f).coerceAtMost(stripRect.bottom - 30f)
        if (limitPillTop < stripRect.bottom - 16f) {
            val limitRect = RectF(rightX, limitPillTop, rightX + colW, stripRect.bottom - 8f)
            c.drawRoundRect(limitRect, 6f, 6f, fillPaint(NAVY_DARK))
            c.drawRoundRect(limitRect, 6f, 6f, strokePaint(GOLD, 0.9f))
            drawCenteredSingleLine(
                c,
                "${copy.kpiWithdrawTitle}: ${copy.kpiWithdrawVal}  •  0–72h",
                limitRect.centerX(),
                limitRect.centerY() + 2.6f,
                7.4f,
                GOLD,
                bold = true,
            )
        }
        y = wdCardTop + wdCardH + 14f

        // Bottom 3-Column Withdrawal Quick Reference Cards (Exchange -> Channel -> 0-72h Tracking)
        val sumCardTop = y
        val sumCardH = (792f - sumCardTop).coerceAtLeast(110f)
        val sumGap = 9f
        val sumCount = copy.withdrawSteps.size.coerceAtLeast(1)
        val sumW = (CONTENT_W - sumGap * (sumCount - 1)) / sumCount
        val sumAccents = listOf(GOLD_DEEP, ROYAL_BLUE, EMERALD)
        copy.withdrawSteps.forEachIndexed { idx, (sTitle, sBody) ->
            val sx = MARGIN + idx * (sumW + sumGap)
            val sr = RectF(sx, sumCardTop, sx + sumW, sumCardTop + sumCardH)
            val accent = sumAccents[idx % sumAccents.size]
            drawElevatedCard(c, sr, CARD_WHITE, BORDER_LIGHT)
            c.drawRoundRect(RectF(sx, sumCardTop, sx + sumW, sumCardTop + 22f), 8f, 8f, fillPaint(accent))
            drawCenteredSingleLine(c, sTitle, sr.centerX(), sumCardTop + 14f, 7.7f, Color.WHITE, bold = true)
            drawWrappedText(
                c,
                sBody,
                sx + 8f,
                sumCardTop + 29f,
                sumW - 16f,
                7.6f,
                TEXT_DARK,
                bold = false,
                isRtl = copy.isRtl,
            )
        }

        drawFooter(c, copy, 7, TOTAL_PAGES)
        doc.finishPage(page)
    }

    // =========================================================================
    // PAGE 8: How to Add Device Passkey Recovery (User's 2 Images, Arrows 1-2) + Notifications & Support
    // =========================================================================
    private fun drawPage8PasskeyAndSettings(
        doc: PdfDocument,
        copy: GoatGuideCopy,
        passkeyStepBitmaps: List<Bitmap?>,
    ) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 8).create())
        val c = page.canvas
        val appStrings = stringsFor(copy.language)
        drawPageBackground(c)
        drawSubPageHeader(c, copy)

        var y = 38f
        // Section 8A: How to Add Device Passkey Recovery (User's 2 Annotated Screenshots, Arrows 1 & 2)
        y = drawSectionHeader(c, copy.passkeySectionTitle, y, copy.isRtl)
        val pkCardTop = y
        val pkCardH = 480f
        val pkRect = RectF(MARGIN, pkCardTop, MARGIN + CONTENT_W, pkCardTop + pkCardH)
        drawElevatedCard(c, pkRect, CARD_WHITE, GOLD)

        val pad = 12f
        val leftColX = MARGIN + pad
        val leftColW = 248f
        val rightPhoneW = 232f
        val rightPhoneH = pkCardH - (pad * 2f)
        val rightPhoneLeft = pkRect.right - pad - rightPhoneW
        val rightPhoneTop = pkCardTop + pad

        // Left-Top: Step 1 Cropped Top-Bar Image (720x484) with ONLY numbered badge (1) on red arrow shaft
        val step1H = 172f
        val step1Rect = RectF(leftColX, rightPhoneTop, leftColX + leftColW, rightPhoneTop + step1H)
        val bmp1 = passkeyStepBitmaps.getOrNull(0)
        if (bmp1 != null && !bmp1.isRecycled) {
            drawNumberedArrowPhoneFrame(
                c = c,
                screenshot = bmp1,
                frameRect = step1Rect,
                badgeText = "STEP 1 • ${appStrings.settingsTitle.uppercase()}",
                arrowNumbers = listOf(
                    ArrowNumberBadge(1, 0.668f, 0.650f),
                ),
                showPhoneChrome = false,
            )
        }

        // Right Column: Step 2 Full Settings Passkey Screen (720x1410) with ONLY numbered badge (2) on red arrow shaft
        val bmp2 = passkeyStepBitmaps.getOrNull(1)
        if (bmp2 != null && !bmp2.isRecycled) {
            drawNumberedArrowPhoneFrame(
                c = c,
                screenshot = bmp2,
                frameRect = RectF(rightPhoneLeft, rightPhoneTop, rightPhoneLeft + rightPhoneW, rightPhoneTop + rightPhoneH),
                badgeText = "STEP 2 • PASSKEY",
                arrowNumbers = listOf(
                    ArrowNumberBadge(2, 0.605f, 0.600f),
                ),
                showPhoneChrome = true,
            )
        }

        // Gold Flow Arrow Connecting Image 1 -> Image 2
        val flowX1 = step1Rect.right + 5f
        val flowX2 = rightPhoneLeft - 5f
        val flowY = step1Rect.centerY()
        val flowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GOLD_DEEP
            strokeWidth = 2.8f
            strokeCap = Paint.Cap.ROUND
        }
        c.drawLine(flowX1, flowY, flowX2 - 5f, flowY, flowPaint)
        val flowHead = Path().apply {
            moveTo(flowX2, flowY)
            lineTo(flowX2 - 7.5f, flowY - 5.2f)
            lineTo(flowX2 - 7.5f, flowY + 5.2f)
            close()
        }
        c.drawPath(flowHead, fillPaint(GOLD_DEEP))

        // Left-Bottom: Numbered Steps (1 & 2) + Recovery Explanation + 20-Min Security Alert Box
        var ly = step1Rect.bottom + 14f
        val pSteps = copy.passkeyArrowSteps
        val passkeyLegend = listOf(
            1 to (pSteps.getOrNull(0) ?: "${copy.clickPrefix} ${appStrings.settingsTitle}"),
            2 to (pSteps.getOrNull(1) ?: "${copy.clickPrefix} Device Passkey Recovery"),
        )
        passkeyLegend.forEach { (num, desc) ->
            val cx = leftColX + 9.5f
            val cy = ly + 9f
            c.drawCircle(cx, cy, 8.8f, fillPaint(ARROW_GOLD))
            c.drawCircle(cx, cy, 8.8f, strokePaint(NAVY_DARK, 1.1f))
            drawCenteredSingleLine(c, "$num", cx, cy + 3f, 8.2f, NAVY_DARK, bold = true)
            val h = drawWrappedText(
                c,
                desc,
                leftColX + 24f,
                ly + 1f,
                leftColW - 24f,
                8.5f,
                TEXT_DARK,
                bold = true,
                isRtl = copy.isRtl,
            )
            ly += maxOf(h, 18f) + 12f
        }

        // Passkey Password Recovery Benefit Note
        val recoveryItem = copy.sec1Items.getOrNull(2)
        if (recoveryItem != null && ly < pkRect.bottom - 90f) {
            val hLead = drawWrappedText(c, "• ${recoveryItem.first}", leftColX + 2f, ly + 2f, leftColW - 4f, 8.4f, NAVY_DARK, bold = true, isRtl = copy.isRtl)
            val hBody = drawWrappedText(c, recoveryItem.second, leftColX + 10f, ly + hLead + 4f, leftColW - 12f, 7.8f, TEXT_MUTED, bold = false, isRtl = copy.isRtl)
            ly += hLead + hBody + 12f
        }

        // Gold 20-Minute Security Reminder Box
        val alertTop = ly.coerceIn(pkRect.bottom - 76f, pkRect.bottom - 58f)
        val alertRect = RectF(leftColX, alertTop, leftColX + leftColW, pkRect.bottom - pad)
        c.drawRoundRect(alertRect, 8f, 8f, fillPaint(GOLD_SOFT_BG))
        c.drawRoundRect(alertRect, 8f, 8f, strokePaint(GOLD_DEEP, 1f))
        c.drawRoundRect(RectF(alertRect.left, alertRect.top, alertRect.left + 4.5f, alertRect.bottom), 3f, 3f, fillPaint(GOLD))
        drawWrappedText(
            c,
            copy.passkeyBadge,
            alertRect.left + 11f,
            alertRect.top + 7f,
            alertRect.width() - 17f,
            7.6f,
            Color.parseColor("#6B4700"),
            bold = true,
            isRtl = copy.isRtl,
        )

        y = pkCardTop + pkCardH + 14f

        // Section 8B: Notifications, 8 Languages & In-App Updates (NO Leaderboard!)
        y = drawSectionHeader(c, copy.sec8Title, y, copy.isRtl)
        val s8Rect = RectF(MARGIN, y, MARGIN + CONTENT_W, 792f)
        drawElevatedCard(c, s8Rect, NAVY_DARK, GOLD)
        var s8y = y + 14f
        copy.sec8Bullets.forEach { b ->
            if (s8y < s8Rect.bottom - 14f) {
                val bh = drawWrappedText(c, "★  $b", MARGIN + 14f, s8y, CONTENT_W - 28f, 8.6f, Color.parseColor("#EEF3FA"), bold = false, isRtl = copy.isRtl)
                s8y += bh + 10f
            }
        }

        drawFooter(c, copy, 8, TOTAL_PAGES)
        doc.finishPage(page)
    }

    // =========================================================================
    // SMARTPHONE MOCKUP FRAME + TUTORIAL CALLOUT ARROWS
    // =========================================================================
    private fun drawPhoneScreenshotFrame(
        c: Canvas,
        asset: GuideScreenshotAsset,
        frameRect: RectF,
        badgeText: String,
        arrows: List<ScreenshotCalloutArrow> = emptyList(),
    ) {
        val screenshot = asset.bitmap
        val outerRadius = 15f
        val bezel = 4.5f
        val topBezel = 11f
        val bottomBezel = 10f

        c.drawRoundRect(
            RectF(frameRect.left + 2.5f, frameRect.top + 3.5f, frameRect.right + 2.5f, frameRect.bottom + 3.5f),
            outerRadius,
            outerRadius,
            fillPaint(Color.argb(42, 11, 19, 32)),
        )
        c.drawRoundRect(frameRect, outerRadius, outerRadius, fillPaint(Color.parseColor("#0D1524")))
        c.drawRoundRect(frameRect, outerRadius, outerRadius, strokePaint(GOLD, 1.3f))

        val speakerW = frameRect.width() * 0.24f
        c.drawRoundRect(
            RectF(frameRect.centerX() - speakerW / 2f, frameRect.top + 4.2f, frameRect.centerX() + speakerW / 2f, frameRect.top + 6.8f),
            2f, 2f, fillPaint(Color.parseColor("#2B3B54")),
        )
        c.drawCircle(frameRect.centerX() + speakerW / 2f + 6f, frameRect.top + 5.5f, 1.8f, fillPaint(Color.parseColor("#3B5175")))

        val screenRect = RectF(
            frameRect.left + bezel,
            frameRect.top + topBezel,
            frameRect.right - bezel,
            frameRect.bottom - bottomBezel,
        )
        val screenPath = Path().apply {
            addRoundRect(screenRect, 10f, 10f, Path.Direction.CW)
        }

        val bmpW = screenshot.width.coerceAtLeast(1)
        val bmpH = screenshot.height.coerceAtLeast(1)
        val srcRect = Rect(0, 0, bmpW, bmpH)
        val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // Preserve aspect ratio cleanly for custom GitHub screenshots of any phone dimensions
        val drawRect = if (asset.fromGithub) {
            val scale = minOf(screenRect.width() / bmpW.toFloat(), screenRect.height() / bmpH.toFloat())
            val drawW = bmpW * scale
            val drawH = bmpH * scale
            val dx = screenRect.left + (screenRect.width() - drawW) / 2f
            val dy = screenRect.top + (screenRect.height() - drawH) / 2f
            RectF(dx, dy, dx + drawW, dy + drawH)
        } else {
            screenRect
        }

        c.save()
        c.clipPath(screenPath)
        c.drawRect(screenRect, fillPaint(NAVY_DARK))
        c.drawBitmap(screenshot, srcRect, drawRect, bmpPaint)
        if (!asset.skipAutoArrows) {
            arrows.forEach { arrow ->
                drawScreenshotCalloutArrow(c, drawRect, arrow)
            }
        }
        c.restore()

        c.drawRoundRect(screenRect, 10f, 10f, strokePaint(Color.argb(80, 255, 255, 255), 0.6f))

        val homeW = frameRect.width() * 0.30f
        c.drawRoundRect(
            RectF(frameRect.centerX() - homeW / 2f, frameRect.bottom - 5.5f, frameRect.centerX() + homeW / 2f, frameRect.bottom - 3.3f),
            1.5f, 1.5f, fillPaint(Color.parseColor("#556A8A")),
        )

        val pillW = (frameRect.width() * 0.78f).coerceAtMost(112f)
        val pillH = 14f
        val pillRect = RectF(
            frameRect.centerX() - pillW / 2f,
            frameRect.bottom - 8f,
            frameRect.centerX() + pillW / 2f,
            frameRect.bottom - 8f + pillH,
        )
        c.drawRoundRect(pillRect, 7f, 7f, fillPaint(NAVY_DARK))
        c.drawRoundRect(pillRect, 7f, 7f, strokePaint(GOLD, 0.9f))
        drawCenteredSingleLine(c, badgeText, pillRect.centerX(), pillRect.centerY() + 2.5f, 6.4f, GOLD, bold = true)
    }

    private fun drawScreenshotCalloutArrow(
        c: Canvas,
        screenRect: RectF,
        arrow: ScreenshotCalloutArrow,
    ) {
        val tx = screenRect.left + screenRect.width() * arrow.targetX.coerceIn(0.06f, 0.94f)
        val ty = screenRect.top + screenRect.height() * arrow.targetY.coerceIn(0.04f, 0.95f)
        val lxCenter = screenRect.left + screenRect.width() * arrow.labelX.coerceIn(0.20f, 0.80f)
        val lyCenter = screenRect.top + screenRect.height() * arrow.labelY.coerceIn(0.06f, 0.90f)

        // 1. Pulsing tap-target ring on exact UI element
        val ringR = (screenRect.width() * 0.072f).coerceIn(6.5f, 10.5f)
        c.drawCircle(
            tx, ty, ringR * 1.45f,
            fillPaint(Color.argb(65, Color.red(arrow.accentColor), Color.green(arrow.accentColor), Color.blue(arrow.accentColor))),
        )
        c.drawCircle(tx, ty, ringR, strokePaint(NAVY_DARK, 3.0f))
        c.drawCircle(tx, ty, ringR, strokePaint(arrow.accentColor, 1.7f))
        c.drawCircle(tx, ty, 2.3f, fillPaint(Color.WHITE))

        // 2. Numbered pill badge
        val cleanText = arrow.label.trim().take(15)
        val textSize = (screenRect.width() * 0.050f).coerceIn(5.4f, 7.2f)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            color = Color.WHITE
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val textW = textPaint.measureText(cleanText)
        val badgeD = textSize * 1.6f
        val pillH = (textSize * 2.1f).coerceIn(12.5f, 16f)
        val pillW = (badgeD + textW + 10f).coerceIn(38f, screenRect.width() * 0.84f)
        val pillLeft = (lxCenter - pillW / 2f).coerceIn(screenRect.left + 3f, screenRect.right - pillW - 3f)
        val pillTop = (lyCenter - pillH / 2f).coerceIn(screenRect.top + 3f, screenRect.bottom - pillH - 3f)
        val pillRect = RectF(pillLeft, pillTop, pillLeft + pillW, pillTop + pillH)

        // 3. Curved arrow shaft from pill edge to target ring edge
        val startX = pillRect.centerX()
        val startY = if (ty > pillRect.centerY()) pillRect.bottom else pillRect.top
        val dx = tx - startX
        val dy = ty - startY
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val stopDist = ringR + 2.2f
        val endX = tx - (dx / dist) * stopDist
        val endY = ty - (dy / dist) * stopDist

        val midX = (startX + endX) / 2f
        val midY = (startY + endY) / 2f
        val curveOffset = (dist * 0.13f).coerceAtMost(12f) * if (dx >= 0f) -1f else 1f
        val ctrlX = midX + (-dy / dist) * curveOffset
        val ctrlY = midY + (dx / dist) * curveOffset

        val shaftPath = Path().apply {
            moveTo(startX, startY)
            quadTo(ctrlX, ctrlY, endX, endY)
        }
        val outlineShaft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.4f
            strokeCap = Paint.Cap.ROUND
            color = NAVY_DARK
        }
        val colorShaft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
            strokeCap = Paint.Cap.ROUND
            color = arrow.accentColor
        }
        c.drawPath(shaftPath, outlineShaft)
        c.drawPath(shaftPath, colorShaft)

        // 4. Crisp Arrowhead Triangle
        val angle = atan2((endY - ctrlY).toDouble(), (endX - ctrlX).toDouble())
        val headLen = 6.2f
        val headSpread = Math.toRadians(28.0)
        val tipX = endX + (cos(angle) * 2.0).toFloat()
        val tipY = endY + (sin(angle) * 2.0).toFloat()
        val wing1X = tipX - (headLen * cos(angle - headSpread)).toFloat()
        val wing1Y = tipY - (headLen * sin(angle - headSpread)).toFloat()
        val wing2X = tipX - (headLen * cos(angle + headSpread)).toFloat()
        val wing2Y = tipY - (headLen * sin(angle + headSpread)).toFloat()

        val headPath = Path().apply {
            moveTo(tipX, tipY)
            lineTo(wing1X, wing1Y)
            lineTo(wing2X, wing2Y)
            close()
        }
        c.drawPath(headPath, strokePaint(NAVY_DARK, 1.6f))
        c.drawPath(headPath, fillPaint(arrow.accentColor))

        // 5. Floating numbered pill on top
        c.drawRoundRect(
            RectF(pillRect.left + 1f, pillRect.top + 1.5f, pillRect.right + 1f, pillRect.bottom + 1.5f),
            pillH / 2f, pillH / 2f, fillPaint(Color.argb(120, 0, 0, 0)),
        )
        c.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, fillPaint(Color.argb(238, 11, 19, 32)))
        c.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, strokePaint(arrow.accentColor, 1.1f))

        val stepCx = pillRect.left + pillH / 2f
        val stepCy = pillRect.centerY()
        c.drawCircle(stepCx, stepCy, (badgeD / 2f) - 0.5f, fillPaint(arrow.accentColor))
        drawCenteredSingleLine(c, "${arrow.stepNumber}", stepCx, stepCy + (textSize * 0.34f), textSize * 0.9f, NAVY_DARK, bold = true)
        c.drawText(cleanText, pillRect.left + pillH + 1.5f, stepCy + (textSize * 0.35f), textPaint)
    }

    private fun drawArrowLegendStrip(
        c: Canvas,
        items: List<Triple<String, String, Int>>,
        x: Float,
        y: Float,
        width: Float,
    ) {
        val box = RectF(x, y, x + width, y + 34f)
        c.drawRoundRect(box, 8f, 8f, fillPaint(NAVY_DARK))
        c.drawRoundRect(box, 8f, 8f, strokePaint(GOLD, 0.9f))
        val slotW = (width - 10f) / items.size.coerceAtLeast(1)
        items.forEachIndexed { i, (num, label, col) ->
            val sx = x + 5f + i * slotW
            val cx = sx + slotW / 2f
            c.drawCircle(cx, y + 11f, 6.5f, fillPaint(col))
            drawCenteredSingleLine(c, num, cx, y + 13.6f, 7f, NAVY_DARK, bold = true)
            drawCenteredSingleLine(c, label.take(10), cx, y + 27.5f, 6.2f, Color.WHITE, bold = true)
        }
    }

    private fun drawNumberedStepRows(
        c: Canvas,
        startX: Float,
        startY: Float,
        width: Float,
        items: List<Triple<Int, String, String>>,
        colors: List<Int>,
        isRtl: Boolean,
    ): Float {
        var y = startY
        items.forEachIndexed { idx, (num, title, body) ->
            val accent = colors[idx % colors.size]
            val titleH = drawWrappedText(c, title, startX + 26f, y + 6f, width - 34f, 8.8f, NAVY_DARK, bold = true, isRtl = isRtl)
            val bodyH = drawWrappedText(c, body, startX + 26f, y + 8f + titleH, width - 34f, 8.0f, TEXT_MUTED, bold = false, isRtl = isRtl)
            val rowH = (titleH + bodyH + 14f).coerceAtLeast(36f)
            val card = RectF(startX, y, startX + width, y + rowH)
            c.drawRoundRect(card, 8f, 8f, strokePaint(accent, 0.9f))
            c.drawRoundRect(RectF(card.left, card.top, card.left + 4f, card.bottom), 2f, 2f, fillPaint(accent))
            c.drawCircle(startX + 14f, y + 14f, 7.5f, fillPaint(accent))
            drawCenteredSingleLine(c, "$num", startX + 14f, y + 17f, 7.6f, Color.WHITE, bold = true)
            y += rowH + 8f
        }
        return y
    }

    // =========================================================================
    // VECTOR GRAPHICS, TABLES & SHARED HELPERS
    // =========================================================================
    private fun drawGoatEmblem(c: Canvas, cx: Float, cy: Float, radius: Float) {
        val shield = Path().apply {
            moveTo(cx, cy - radius)
            lineTo(cx + radius * 0.84f, cy - radius * 0.56f)
            lineTo(cx + radius * 0.72f, cy + radius * 0.34f)
            quadTo(cx, cy + radius * 1.04f, cx, cy + radius * 1.04f)
            quadTo(cx, cy + radius * 1.04f, cx - radius * 0.72f, cy + radius * 0.34f)
            lineTo(cx - radius * 0.84f, cy - radius * 0.56f)
            close()
        }
        val grad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(cx - radius, cy - radius, cx + radius, cy + radius, GOLD, GOLD_DEEP, Shader.TileMode.CLAMP)
        }
        c.drawPath(shield, grad)
        c.drawPath(shield, strokePaint(Color.WHITE, 1.5f))
        c.drawCircle(cx, cy - 2f, radius * 0.52f, fillPaint(NAVY_DARK))
        c.drawCircle(cx, cy - 2f, radius * 0.52f, strokePaint(GOLD, 1.5f))
        drawCenteredSingleLine(c, "GOAT", cx, cy + 3f, 11.5f, GOLD, bold = true)
    }

    private fun drawSecurityPadlockGraphic(c: Canvas, cx: Float, cy: Float) {
        c.drawCircle(cx, cy, 30f, fillPaint(EMERALD_SOFT_BG))
        c.drawCircle(cx, cy, 30f, strokePaint(EMERALD, 1.6f))
        val shackle = RectF(cx - 10f, cy - 18f, cx + 10f, cy + 2f)
        c.drawArc(shackle, 180f, 180f, false, strokePaint(NAVY_DARK, 3f))
        c.drawRoundRect(RectF(cx - 14f, cy - 6f, cx + 14f, cy + 16f), 4f, 4f, fillPaint(NAVY_DARK))
        c.drawCircle(cx, cy + 3f, 3f, fillPaint(GOLD))
        c.drawRect(cx - 1.3f, cy + 4f, cx + 1.3f, cy + 11f, fillPaint(GOLD))
    }

    private fun drawTapRingIllustration(c: Canvas, cx: Float, cy: Float, radius: Float) {
        val arcRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        c.drawCircle(cx, cy, radius, strokePaint(BORDER_LIGHT, 6f))
        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
            color = GOLD
        }
        c.drawArc(arcRect, -90f, 285f, false, arcPaint)
        c.drawCircle(cx, cy, radius - 9f, fillPaint(NAVY_DARK))
        drawCenteredSingleLine(c, "200", cx, cy - 1f, 14f, GOLD, bold = true)
        drawCenteredSingleLine(c, "TAPS = 1", cx, cy + 11f, 6.8f, Color.WHITE, bold = true)
    }

    private fun drawFortuneWheelIllustration(c: Canvas, cx: Float, cy: Float, radius: Float) {
        val slices = listOf(
            "0x" to Color.parseColor("#B71C1C"),
            "2x" to Color.parseColor("#00895A"),
            "0x" to Color.parseColor("#2B343D"),
            "1.5x" to Color.parseColor("#1F3C88"),
            "0x" to Color.parseColor("#C62828"),
            "3x" to Color.parseColor("#D98B00"),
            "0.5x" to Color.parseColor("#5E35B1"),
            "5x" to Color.parseColor("#00B876"),
        )
        val oval = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        val sweep = 360f / slices.size
        slices.forEachIndexed { idx, (label, color) ->
            val startAngle = -90f + idx * sweep
            c.drawArc(oval, startAngle, sweep, true, fillPaint(color))
            c.drawArc(oval, startAngle, sweep, true, strokePaint(Color.WHITE, 1.2f))
            val midRad = Math.toRadians((startAngle + sweep / 2f).toDouble())
            val tx = cx + (radius * 0.66f) * cos(midRad).toFloat()
            val ty = cy + (radius * 0.66f) * sin(midRad).toFloat() + 3f
            drawCenteredSingleLine(c, label, tx, ty, 7.6f, Color.WHITE, bold = true)
        }
        c.drawCircle(cx, cy, radius, strokePaint(GOLD, 4f))
        c.drawCircle(cx, cy, 17f, fillPaint(NAVY_DARK))
        c.drawCircle(cx, cy, 17f, strokePaint(GOLD, 2.5f))
        drawCenteredSingleLine(c, "$", cx, cy + 4.5f, 12f, GOLD, bold = true)
    }

    private fun drawVipProgressTable(
        c: Canvas,
        headers: List<String>,
        rows: List<Triple<String, String, Pair<Int, String>>>,
        startY: Float,
        tableW: Float = CONTENT_W,
        leftX: Float = MARGIN,
    ): Float {
        val compact = tableW < CONTENT_W - 40f
        val colW = if (compact) {
            floatArrayOf(68f, 70f, 152f, (tableW - 290f).coerceAtLeast(42f))
        } else {
            floatArrayOf(92f, 100f, 245f, CONTENT_W - 437f)
        }
        val rowH = 22.5f
        var y = startY

        c.drawRoundRect(RectF(leftX, y, leftX + tableW, y + 21f), 5f, 5f, fillPaint(NAVY_MID))
        var cx = leftX + 6f
        headers.forEachIndexed { i, h ->
            drawSingleLine(c, h.take(12), cx, y + 14f, if (compact) 7f else 7.8f, GOLD, bold = true)
            cx += colW[i]
        }
        y += 21f

        rows.forEachIndexed { idx, (tier, price, multAndSpins) ->
            val (mult, spins) = multAndSpins
            val bg = if (idx % 2 == 1) Color.parseColor("#EEF3FA") else CARD_WHITE
            c.drawRect(leftX, y, leftX + tableW, y + rowH, fillPaint(bg))
            c.drawLine(leftX, y + rowH, leftX + tableW, y + rowH, strokePaint(BORDER_LIGHT, 0.5f))

            drawSingleLine(c, tier, leftX + 6f, y + 14.5f, if (compact) 7.4f else 8f, NAVY_DARK, bold = true)
            drawSingleLine(c, price, leftX + colW[0] + 5f, y + 14.5f, if (compact) 7.2f else 8f, TEXT_DARK, bold = false)

            val barX = leftX + colW[0] + colW[1] + 5f
            val barMaxW = if (compact) 94f else 148f
            val barFillW = ((mult / 100f).coerceIn(0.06f, 1f)) * barMaxW
            c.drawRoundRect(RectF(barX, y + 8f, barX + barMaxW, y + 14.5f), 3.2f, 3.2f, fillPaint(BORDER_LIGHT))
            val barGrad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(barX, y, barX + barMaxW, y, GOLD, EMERALD, Shader.TileMode.CLAMP)
            }
            c.drawRoundRect(RectF(barX, y + 8f, barX + barFillW, y + 14.5f), 3.2f, 3.2f, barGrad)
            drawSingleLine(c, "${mult}x", barX + barMaxW + 5f, y + 14.5f, if (compact) 7.4f else 8f, EMERALD, bold = true)
            drawSingleLine(c, spins, leftX + colW[0] + colW[1] + colW[2] + 5f, y + 14.5f, if (compact) 7.4f else 8f, TEXT_MUTED, bold = true)
            y += rowH
        }
        return y
    }

    private fun drawStyledTable(
        c: Canvas,
        headers: List<String>,
        rows: List<List<String>>,
        colW: FloatArray,
        startY: Float,
        rowH: Float,
    ): Float {
        var y = startY
        c.drawRoundRect(RectF(MARGIN, y, MARGIN + CONTENT_W, y + rowH + 2f), 5f, 5f, fillPaint(NAVY_MID))
        var hx = MARGIN + 8f
        headers.forEachIndexed { i, h ->
            drawSingleLine(c, h, hx, y + 12f, 7.6f, GOLD, bold = true)
            hx += colW[i]
        }
        y += rowH + 2f

        rows.forEachIndexed { rIdx, row ->
            val bg = if (rIdx % 2 == 1) Color.parseColor("#EEF3FA") else CARD_WHITE
            c.drawRect(MARGIN, y, MARGIN + CONTENT_W, y + rowH, fillPaint(bg))
            c.drawLine(MARGIN, y + rowH, MARGIN + CONTENT_W, y + rowH, strokePaint(BORDER_LIGHT, 0.5f))
            var rx = MARGIN + 8f
            row.forEachIndexed { cIdx, cell ->
                val color = if (cIdx == 1) EMERALD else if (cIdx == 0) NAVY_DARK else TEXT_DARK
                drawSingleLine(c, cell, rx, y + 11.4f, 7.7f, color, bold = cIdx <= 1)
                rx += colW[cIdx]
            }
            y += rowH
        }
        return y
    }

    private fun drawPageBackground(c: Canvas) {
        c.drawRect(0f, 0f, PAGE_W.toFloat(), PAGE_H.toFloat(), fillPaint(PAGE_BG))
    }

    private fun drawSubPageHeader(c: Canvas, copy: GoatGuideCopy) {
        c.drawRect(0f, 0f, PAGE_W.toFloat(), 25f, fillPaint(NAVY_DARK))
        c.drawRect(0f, 25f, PAGE_W.toFloat(), 27.5f, fillPaint(GOLD))
        drawSingleLine(c, "${copy.coverTitle}  •  ${copy.language.nativeLabel}", MARGIN, 16.8f, 8.2f, Color.parseColor("#D8E2F0"), bold = true)
    }

    private fun drawSectionHeader(c: Canvas, title: String, y: Float, isRtl: Boolean): Float {
        val barH = 21f
        val rect = RectF(MARGIN, y, MARGIN + CONTENT_W, y + barH)
        val grad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(rect.left, rect.top, rect.right, rect.top, NAVY_DARK, NAVY_CARD, Shader.TileMode.CLAMP)
        }
        c.drawRoundRect(rect, 6f, 6f, grad)
        val accentRect = if (isRtl) RectF(rect.right - 5f, rect.top, rect.right, rect.bottom) else RectF(rect.left, rect.top, rect.left + 5f, rect.bottom)
        c.drawRoundRect(accentRect, 3f, 3f, fillPaint(GOLD))
        drawWrappedText(c, title, rect.left + 12f, rect.top + 4.5f, rect.width() - 24f, 9.2f, Color.WHITE, bold = true, isRtl = isRtl)
        return y + barH + 8f
    }

    private fun drawFooter(c: Canvas, copy: GoatGuideCopy, pageNum: Int, totalPages: Int) {
        val lineY = PAGE_H - 32f
        c.drawLine(MARGIN, lineY, PAGE_W - MARGIN, lineY, strokePaint(BORDER_LIGHT, 0.8f))
        drawSingleLine(c, copy.footerText, MARGIN, PAGE_H - 16f, 7.5f, TEXT_MUTED, bold = false)
        val pg = copy.pageLabel(pageNum, totalPages)
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 7.8f
            color = NAVY_MID
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        c.drawText(pg, PAGE_W - MARGIN, PAGE_H - 16f, paint)
    }

    private fun drawElevatedCard(c: Canvas, rect: RectF, fillColor: Int, strokeColor: Int) {
        c.drawRoundRect(RectF(rect.left + 1.5f, rect.top + 2f, rect.right + 1.5f, rect.bottom + 2f), 10f, 10f, fillPaint(Color.argb(18, 11, 19, 32)))
        c.drawRoundRect(rect, 10f, 10f, fillPaint(fillColor))
        c.drawRoundRect(rect, 10f, 10f, strokePaint(strokeColor, 0.9f))
    }

    private fun drawWrappedText(
        c: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Float,
        textSizeSp: Float,
        color: Int,
        bold: Boolean,
        isRtl: Boolean = false,
        align: Layout.Alignment? = null,
    ): Float {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSizeSp
            this.color = color
            this.typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        val effectiveAlign = align ?: if (isRtl) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, tp, width.toInt().coerceAtLeast(16))
            .setAlignment(effectiveAlign)
            .setLineSpacing(1.2f, 1.03f)
            .setIncludePad(false)
            .build()
        c.save()
        c.translate(x, y)
        layout.draw(c)
        c.restore()
        return layout.height.toFloat()
    }

    private fun drawSingleLine(c: Canvas, text: String, x: Float, y: Float, size: Float, color: Int, bold: Boolean) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        c.drawText(text, x, y, p)
    }

    private fun drawCenteredSingleLine(c: Canvas, text: String, cx: Float, y: Float, size: Float, color: Int, bold: Boolean) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        c.drawText(text, cx, y, p)
    }

    private fun fillPaint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = color
    }

    private fun strokePaint(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        this.color = color
    }
}
