package com.example

import com.example.data.model.OrderLineItem
import com.example.data.model.OrderRecord
import com.example.data.model.PackSummaryEntry
import com.example.data.model.ProfitSummary
import com.example.data.model.Vendor
import com.example.data.model.VendorPayableSummary
import com.example.export.ExcelXlsxExporter
import com.example.licensing.LicenseConfig
import com.example.ui.AppToastController
import com.example.ui.ToastTone
import com.example.ui.components.DampedSpring1D
import com.example.ui.components.LiquidMagneticPhysics
import com.example.ui.components.LiquidNavPhysics
import com.example.ui.components.LiquidOdometerPhysics
import com.example.ui.components.LiquidProgressMath
import com.example.ui.components.LiquidStaggerMath
import com.example.ui.components.LiquidSwipeActionMath
import com.example.ui.components.LiquidToastStackMath
import com.example.ui.components.LiquidTogglePhysics
import com.example.ui.components.OdometerToken
import com.example.util.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class ArthFoodCoreTest {

    @Test
    fun hmacLicenseMatchesKeygenHtml() {
        val deviceId = "AF-K9P2-M4X7"
        val key = LicenseConfig.expectedKeyForDevice(deviceId)
        assertEquals("AF1-N59L-6GB3-C2DF-YENU", key)
        assertTrue(LicenseConfig.verifyKey(deviceId, key))
        assertTrue(LicenseConfig.verifyKey(deviceId, key.lowercase().replace("-", "")))
        assertFalse(LicenseConfig.verifyKey("AF-DIFFERENT", key))

        val af499Key = LicenseConfig.expectedAf499KeyForDevice(deviceId)
        assertTrue(af499Key.startsWith("AF499-"))
        assertEquals(20, af499Key.length)
        assertTrue(LicenseConfig.verifyKey(deviceId, af499Key))
        assertTrue(LicenseConfig.verifyKey(deviceId, af499Key.lowercase().replace("-", "")))
        assertFalse(LicenseConfig.verifyKey("AF-DIFFERENT", af499Key))

        val whatsappMessage = """
            Hi Fresh Kitchen, thank you for activating ArthFood (₹499 Lifetime Full Access)!

            Device ID: $deviceId
            Activation Key: ${'\u200B'}$af499Key

            Open ArthFood and paste this key to unlock permanently.
        """.trimIndent()
        assertEquals(af499Key, LicenseConfig.sanitizeKeyInput(whatsappMessage))
        assertTrue(LicenseConfig.isWellFormedKey(whatsappMessage))
        assertTrue(LicenseConfig.verifyKey(deviceId, whatsappMessage))
    }

    @Test
    fun verifyKeyWithDiagnosticsPinpointsRejectionReasons() {
        val deviceId = "AF-K9P2-M4X7"
        val validKey = LicenseConfig.expectedAf499KeyForDevice(deviceId)

        val emptyDiag = LicenseConfig.verifyKeyWithDiagnostics(deviceId, "   ")
        assertFalse(emptyDiag.isValid)
        assertTrue(emptyDiag.errorMessage.contains("Empty key"))

        val shortDiag = LicenseConfig.verifyKeyWithDiagnostics(deviceId, "AF499-ABCD")
        assertFalse(shortDiag.isValid)
        assertTrue(shortDiag.errorMessage.contains("Invalid key length"))

        val badCharDiag = LicenseConfig.verifyKeyWithDiagnostics(deviceId, "AF499-ABCD-EFGH-I01O")
        assertFalse(badCharDiag.isValid)
        assertTrue(badCharDiag.errorMessage.contains("Invalid character"))

        val mismatchDiag = LicenseConfig.verifyKeyWithDiagnostics("AF-OTHER-0000", validKey)
        assertFalse(mismatchDiag.isValid)
        assertEquals(validKey, mismatchDiag.normalizedKey)
        assertTrue(mismatchDiag.errorMessage.contains("HMAC-SHA256 signature mismatch"))
        assertTrue(mismatchDiag.errorMessage.contains("AF-OTHER-0000"))

        val okDiag = LicenseConfig.verifyKeyWithDiagnostics(deviceId, validKey)
        assertTrue(okDiag.isValid)
        assertEquals(validKey, okDiag.normalizedKey)
    }

    @Test
    fun signedDeviceReportVerifiesAndDetectsTamper() {
        val info = LicenseConfig.DeviceReportInfo(
            deviceId = "AF-K9P2-M4X7",
            manufacturer = "Google",
            model = "Pixel",
            brand = "google",
            androidRelease = "15",
            sdkInt = 35,
            appPackage = "com.arthfood.billing",
            appVersion = "1.0",
            businessName = "Fresh Kitchen",
            ordersCount = 12,
            isLicensed = false,
            isLockedOut = true,
            isTrialExpired = true,
            isClockTampered = false,
            daysRemaining = 0,
            trialStartMillis = 1_700_000_000_000L,
            licenseKey = "",
            exportedAtMillis = 1_700_700_000_000L
        )
        val json = LicenseConfig.buildSignedDeviceReportJson(info)
        assertTrue(json.contains("\"reportType\": \"ARTHFOOD_DEVICE_LICENSE_REPORT\""))
        assertTrue(json.contains("\"algorithm\": \"HMAC-SHA256\""))
        assertTrue(json.contains("\"deviceId\": \"AF-K9P2-M4X7\""))
        assertTrue(json.contains("\"status\": \"LOCKED_OUT\""))

        val sigMatch = Regex("\"signature\": \"([0-9a-f]+)\"").find(json)
        val sig = sigMatch!!.groupValues[1]
        assertEquals(64, sig.length)
        assertTrue(LicenseConfig.verifyDeviceReportSignature(info, sig))
        assertFalse(LicenseConfig.verifyDeviceReportSignature(info.copy(isLicensed = true), sig))
    }

    @Test
    fun excelFourSheetWorkbookContainsAllSheets() {
        val out = ByteArrayOutputStream()
        val orders = listOf(
            OrderRecord(
                id = 1L,
                invoiceNumber = "AF-2026-0001",
                customerName = "Ramesh",
                customerPhone = "+91 9876543210",
                subtotal = 250.0,
                grandTotal = 250.0,
                totalVendorCost = 150.0,
                items = listOf(
                    OrderLineItem(
                        itemName = "Mango Pickle",
                        packGrams = 500,
                        quantity = 1,
                        unitPrice = 250.0,
                        sellingPricePerKg = 500.0,
                        vendorCostPerKg = 300.0,
                        vendorId = 1L,
                        vendorName = "Patil Foods"
                    )
                )
            )
        )
        val profitSummary = ProfitSummary(
            orderCount = 1,
            freeSampleCount = 0,
            totalSales = 250.0,
            totalVendorCost = 150.0,
            deliveryAndOtherCharges = 0.0,
            netProfit = 100.0,
            marginPercent = 40.0
        )
        val vendorPayables = listOf(
            VendorPayableSummary(
                vendor = Vendor(1L, "Patil Foods", "+91 9999999999"),
                totalGrams = 500,
                totalPayable = 150.0,
                totalPaid = 0.0,
                balanceDue = 150.0,
                packBreakdown = listOf(
                    PackSummaryEntry(
                        itemName = "Mango Pickle",
                        packGrams = 500,
                        quantity = 1,
                        totalGrams = 500,
                        costTotal = 150.0,
                        vendorCostPerKg = 300.0,
                        allPaid = false
                    )
                ),
                missingCostItems = emptyList(),
                hasUnpaidLines = true
            )
        )

        val progressSteps = mutableListOf<Float>()
        ExcelXlsxExporter.writeWorkbook(
            output = out,
            orders = orders,
            profitSummary = profitSummary,
            vendorPayables = vendorPayables,
            dateRangeLabel = "All Time",
            onProgress = { progressSteps.add(it) }
        )
        assertTrue(progressSteps.size >= 4)
        assertEquals(1.0f, progressSteps.last(), 0.001f)
        for (i in 1 until progressSteps.size) {
            assertTrue(progressSteps[i] >= progressSteps[i - 1])
        }

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                entry = zip.nextEntry
            }
        }
        assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet2.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet3.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet4.xml"))
        assertTrue(entries["xl/worksheets/sheet1.xml"]!!.contains("<cols>"))
        assertTrue(entries["xl/worksheets/sheet4.xml"]!!.contains("Patil Foods"))
    }

    @Test
    fun formattersAndCurrencyMath() {
        assertEquals(0.3, Formatters.round2(0.1 + 0.2), 0.0001)
        assertEquals("₹1,240.00", Formatters.formatINR(1240.0))
        assertEquals("₹1,05,000.00", Formatters.formatINR(105000.0))
        assertEquals("-₹50.50", Formatters.formatINR(-50.5))
        assertEquals("12.5", Formatters.formatCompactNumber(12.50))
        assertEquals("1,200", Formatters.formatCompactNumber(1200.0))

        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            set(2026, java.util.Calendar.APRIL, 15, 10, 30, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val prevTz = java.util.TimeZone.getDefault()
        try {
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("UTC"))
            val sampleMs = cal.timeInMillis
            assertEquals("15 Apr 2026", Formatters.formatDate(sampleMs))
            assertEquals("15 Apr", Formatters.formatDayMonth(sampleMs))
            assertEquals("Apr 26", Formatters.formatMonthYear(sampleMs))
            assertEquals("2026-04", Formatters.formatMonthKey(sampleMs))
            assertEquals("2026-04-15", Formatters.formatFileDateStamp(sampleMs))
            assertTrue(Formatters.formatDateLocalized(sampleMs).contains("2026"))

            // Verify ThreadLocal formatters remain consistent under concurrent calls
            val results = java.util.Collections.synchronizedList(mutableListOf<String>())
            val threads = (1..4).map {
                Thread {
                    repeat(25) {
                        results.add(Formatters.formatFileDateStamp(sampleMs))
                    }
                }.apply { start() }
            }
            threads.forEach { it.join() }
            assertEquals(100, results.size)
            assertTrue(results.all { it == "2026-04-15" })
        } finally {
            java.util.TimeZone.setDefault(prevTz)
        }
    }

    @Test
    fun liquidPhysicsSpringAndDeformationBehavior() {
        val spring = DampedSpring1D(
            stiffness = LiquidTogglePhysics.TOGGLE_STIFFNESS,
            damping = LiquidTogglePhysics.TOGGLE_DAMPING,
            mass = LiquidTogglePhysics.TOGGLE_MASS,
            initialValue = 0f
        )

        var maxVal = 0f
        var maxVel = 0f
        var settled = false
        for (frame in 1..60) {
            val active = spring.step(1f, 0.016f)
            if (spring.value > maxVal) maxVal = spring.value
            if (spring.velocity > maxVel) maxVel = spring.velocity
            if (!active) {
                settled = true
                break
            }
        }
        // Underdamped spring overshoots 1.0 slightly then settles
        assertTrue(maxVal > 1.02f)
        assertTrue(maxVel > 9.0f)
        assertTrue(settled)
        assertEquals(1f, spring.value, 0.001f)

        // Rapid mid-flight reversal preserves momentum and reverses smoothly
        val revSpring = DampedSpring1D(
            stiffness = LiquidTogglePhysics.TOGGLE_STIFFNESS,
            damping = LiquidTogglePhysics.TOGGLE_DAMPING,
            mass = LiquidTogglePhysics.TOGGLE_MASS,
            initialValue = 0f
        )
        repeat(4) { revSpring.step(1f, 0.016f) }
        val midPos = revSpring.value
        assertTrue(midPos > 0.1f && midPos < 0.9f)
        repeat(60) { revSpring.step(0f, 0.016f) }
        assertEquals(0f, revSpring.value, 0.001f)

        // Peak velocity stretch reaches ~1.32 x 0.84 with trailing left origin when moving right
        val stretchRight = LiquidTogglePhysics.computeThumbDeformation(
            velocity = 11.4f,
            pressAmount = 0f,
            arrivalSquash = 0f,
            reducedMotion = false
        )
        assertEquals(1.32f, stretchRight.scaleX, 0.02f)
        assertEquals(0.84f, stretchRight.scaleY, 0.02f)
        assertTrue(stretchRight.transformOriginX < 0.2f)

        // Press before release compresses/widens thumb to ~1.12 x 0.92 centered
        val pressed = LiquidTogglePhysics.computeThumbDeformation(
            velocity = 0f,
            pressAmount = 1f,
            arrivalSquash = 0f,
            reducedMotion = false
        )
        assertEquals(1.12f, pressed.scaleX, 0.01f)
        assertEquals(0.92f, pressed.scaleY, 0.01f)
        assertEquals(0.5f, pressed.transformOriginX, 0.01f)

        // Reduced motion zeroes all deformation
        val reduced = LiquidTogglePhysics.computeThumbDeformation(
            velocity = 11.4f,
            pressAmount = 1f,
            arrivalSquash = 1f,
            reducedMotion = true
        )
        assertEquals(1f, reduced.scaleX, 0.001f)
        assertEquals(1f, reduced.scaleY, 0.001f)
    }

    @Test
    fun liquidNavigationAndMenuPhysics() {
        // 1. Pill glide spring settles and redirects cleanly mid-glide
        val pillX = DampedSpring1D(
            stiffness = LiquidNavPhysics.PILL_STIFFNESS,
            damping = LiquidNavPhysics.PILL_DAMPING,
            mass = LiquidNavPhysics.PILL_MASS,
            initialValue = 0f,
            positionEpsilon = 0.25f,
            velocityEpsilon = 0.5f
        )
        repeat(4) { pillX.step(300f, 0.016f) }
        val midX = pillX.value
        assertTrue(midX > 20f && midX < 280f)
        assertTrue(pillX.velocity > 0f)

        // Rapid re-tap back to tab at x = 100
        for (i in 1..60) {
            if (!pillX.step(100f, 0.016f)) break
        }
        assertEquals(100f, pillX.value, 0.5f)

        // 2. Origin-aware menu placement: right-aligned trigger near top-right anchors TopEnd (1f, 0f)
        val belowRight = LiquidNavPhysics.computeOriginMenuPlacement(
            anchorLeft = 800,
            anchorTop = 200,
            anchorRight = 1040,
            anchorBottom = 296,
            windowWidth = 1080,
            windowHeight = 2200,
            popupWidth = 420,
            popupHeight = 320,
            marginPx = 16,
            gapPx = 8,
            preferEndAligned = true
        )
        assertEquals(1040 - 420, belowRight.x)
        assertEquals(296 + 8, belowRight.y)
        assertEquals(1f, belowRight.originX, 0.001f)
        assertEquals(0f, belowRight.originY, 0.001f)

        // 3. Near bottom edge flips upward and locks origin to BottomEnd (1f, 1f)
        val aboveRight = LiquidNavPhysics.computeOriginMenuPlacement(
            anchorLeft = 800,
            anchorTop = 1980,
            anchorRight = 1040,
            anchorBottom = 2076,
            windowWidth = 1080,
            windowHeight = 2200,
            popupWidth = 420,
            popupHeight = 320,
            marginPx = 16,
            gapPx = 8,
            preferEndAligned = true
        )
        assertEquals(1980 - 320 - 8, aboveRight.y)
        assertEquals(1f, aboveRight.originX, 0.001f)
        assertEquals(1f, aboveRight.originY, 0.001f)

        // 4. Menu bloom spring (520, 32) reaches 1.0 cleanly from 0.86
        val menuScale = DampedSpring1D(
            stiffness = LiquidNavPhysics.MENU_STIFFNESS,
            damping = LiquidNavPhysics.MENU_DAMPING,
            mass = LiquidNavPhysics.MENU_MASS,
            initialValue = LiquidNavPhysics.MENU_OPEN_START_SCALE
        )
        for (i in 1..60) {
            if (!menuScale.step(1f, 0.016f)) break
        }
        assertEquals(1f, menuScale.value, 0.002f)
    }

    @Test
    fun liquidProgressInterpolationIsMonotonicAndBounded() {
        var visual = 0f
        repeat(10) {
            visual = LiquidProgressMath.stepVisualProgress(visual, 0.45f, 0.016f)
        }
        assertTrue(visual > 0.3f && visual <= 0.45f)
        repeat(30) {
            visual = LiquidProgressMath.stepVisualProgress(visual, 1.0f, 0.016f)
        }
        assertEquals(1.0f, visual, 0.001f)
    }

    @Test
    fun liquidMagneticHoverPullAndSpringReturn() {
        // Center of button produces zero pull
        val center = LiquidMagneticPhysics.computeTargetPull(
            pointerX = 100f,
            pointerY = 30f,
            widthPx = 200f,
            heightPx = 60f,
            maxPullPx = 12f
        )
        assertEquals(0f, center.xPx, 0.001f)
        assertEquals(0f, center.yPx, 0.001f)

        // Edge/corner clamps cleanly to [-maxPullPx, +maxPullPx]
        val corner = LiquidMagneticPhysics.computeTargetPull(
            pointerX = 250f,
            pointerY = -20f,
            widthPx = 200f,
            heightPx = 60f,
            maxPullPx = 12f
        )
        assertEquals(12f, corner.xPx, 0.001f)
        assertEquals(-12f, corner.yPx, 0.001f)

        // Zero-dimension guard
        val empty = LiquidMagneticPhysics.computeTargetPull(50f, 20f, 0f, 0f, 12f)
        assertEquals(0f, empty.xPx, 0.001f)
        assertEquals(0f, empty.yPx, 0.001f)

        // Spring smoothly settles back to 0 on exit
        val magneticSpring = DampedSpring1D(
            stiffness = LiquidMagneticPhysics.MAGNETIC_STIFFNESS,
            damping = LiquidMagneticPhysics.MAGNETIC_DAMPING,
            mass = LiquidMagneticPhysics.MAGNETIC_MASS,
            initialValue = 12f,
            positionEpsilon = 0.05f,
            velocityEpsilon = 0.25f
        )
        for (i in 1..60) {
            if (!magneticSpring.step(0f, 0.016f)) break
        }
        assertEquals(0f, magneticSpring.value, 0.1f)
    }

    @Test
    fun themeModeAndCircularWipeMath() {
        assertEquals(com.example.data.model.AppThemeMode.SYSTEM, com.example.data.model.AppThemeMode.fromKey(null))
        assertEquals(com.example.data.model.AppThemeMode.SYSTEM, com.example.data.model.AppThemeMode.fromKey("unknown"))
        assertEquals(com.example.data.model.AppThemeMode.LIGHT, com.example.data.model.AppThemeMode.fromKey("light"))
        assertEquals(com.example.data.model.AppThemeMode.DARK, com.example.data.model.AppThemeMode.fromKey("dark"))

        // Localized strings present for EN, HI, MR
        com.example.data.model.AppLanguage.entries.forEach { lang ->
            val s = com.example.i18n.StringsRepo.get(lang)
            assertTrue(s.themeLabel.isNotBlank())
            assertTrue(s.themeSystem.isNotBlank())
            assertTrue(s.themeLight.isNotBlank())
            assertTrue(s.themeDark.isNotBlank())
        }

        // Null / unspecified origin falls back to viewport center
        val center = com.example.ui.components.LiquidThemeWipeMath.resolveOrigin(null, 1000f, 2000f)
        assertEquals(500f, center.x, 0.001f)
        assertEquals(1000f, center.y, 0.001f)

        val unspec = com.example.ui.components.LiquidThemeWipeMath.resolveOrigin(
            androidx.compose.ui.geometry.Offset.Unspecified,
            1000f,
            2000f
        )
        assertEquals(500f, unspec.x, 0.001f)
        assertEquals(1000f, unspec.y, 0.001f)

        // Corner origin reaches opposite corner: hypot(1000, 2000)
        val topRightRadius = com.example.ui.components.LiquidThemeWipeMath.computeMaxRadiusPx(
            androidx.compose.ui.geometry.Offset(1000f, 0f),
            1000f,
            2000f
        )
        assertEquals(kotlin.math.hypot(1000f, 2000f), topRightRadius, 0.1f)

        // Procedural random ink patterns generate distinct non-repetitive shapes per seed while clearing maxRadius at 1f
        val patternA = com.example.ui.components.LiquidThemeWipeMath.generatePattern(seed = 101L)
        val patternB = com.example.ui.components.LiquidThemeWipeMath.generatePattern(seed = 202L)
        val samplesMidA = (0 until 144).map { idx ->
            val theta = (idx.toFloat() / 144f) * (2f * kotlin.math.PI.toFloat())
            com.example.ui.components.LiquidThemeWipeMath.inkWaveRadiusAt(theta, 0.5f, topRightRadius, patternA)
        }
        val samplesMidB = (0 until 144).map { idx ->
            val theta = (idx.toFloat() / 144f) * (2f * kotlin.math.PI.toFloat())
            com.example.ui.components.LiquidThemeWipeMath.inkWaveRadiusAt(theta, 0.5f, topRightRadius, patternB)
        }
        assertTrue((samplesMidA.max() - samplesMidA.min()) > topRightRadius * 0.25f)
        // Different seeds produce noticeably distinct silhouettes
        val maxDiffAB = samplesMidA.zip(samplesMidB).maxOf { (a, b) -> kotlin.math.abs(a - b) }
        assertTrue(maxDiffAB > topRightRadius * 0.08f)

        // Cyclic noise wraps seamlessly between 0 and 2*PI
        val rZero = com.example.ui.components.LiquidThemeWipeMath.inkWaveRadiusAt(0f, 0.45f, topRightRadius, patternA)
        val rTwoPi = com.example.ui.components.LiquidThemeWipeMath.inkWaveRadiusAt(
            (2.0 * kotlin.math.PI).toFloat(),
            0.45f,
            topRightRadius,
            patternA
        )
        assertEquals(rZero, rTwoPi, 0.5f)

        listOf(patternA, patternB).forEach { pattern ->
            val samplesEnd = (0 until 144).map { idx ->
                val theta = (idx.toFloat() / 144f) * (2f * kotlin.math.PI.toFloat())
                com.example.ui.components.LiquidThemeWipeMath.inkWaveRadiusAt(theta, 1f, topRightRadius, pattern)
            }
            assertTrue(samplesEnd.min() >= topRightRadius)

            val origin = androidx.compose.ui.geometry.Offset(900f, 120f)
            val midDrops = pattern.droplets.mapNotNull { spec ->
                com.example.ui.components.LiquidThemeWipeMath.computeInkDroplet(spec, origin, 0.45f, topRightRadius, 1000f, pattern)
            }
            assertTrue(midDrops.size >= 24)
            assertTrue(midDrops.all { it.radiusX > 0f && it.radiusY > 0f })

            val midTipBlobs = pattern.fingers.mapNotNull { spec ->
                com.example.ui.components.LiquidThemeWipeMath.computeFingerTipBlob(spec, origin, 0.45f, topRightRadius, 1000f, pattern)
            }
            assertTrue(midTipBlobs.size >= 12)

            val midPinholes = pattern.pinholes.mapNotNull { spec ->
                com.example.ui.components.LiquidThemeWipeMath.computePinhole(spec, origin, 0.45f, topRightRadius, 1000f, pattern)
            }
            assertTrue(midPinholes.isNotEmpty())

            val endDrops = pattern.droplets.mapNotNull { spec ->
                com.example.ui.components.LiquidThemeWipeMath.computeInkDroplet(spec, origin, 1f, topRightRadius, 1000f, pattern)
            }
            assertTrue(endDrops.isEmpty())
            val endPinholes = pattern.pinholes.mapNotNull { spec ->
                com.example.ui.components.LiquidThemeWipeMath.computePinhole(spec, origin, 1f, topRightRadius, 1000f, pattern)
            }
            assertTrue(endPinholes.isEmpty())
        }
    }

    @Test
    fun surfaceCraftConcentricRadiiAndScrollEdgeFadeMath() {
        // Concentric corner radius subtraction + 4.dp minimum floor
        assertEquals(
            androidx.compose.ui.unit.Dp(10f),
            com.example.ui.components.concentricCornerRadius(
                androidx.compose.ui.unit.Dp(22f),
                androidx.compose.ui.unit.Dp(12f)
            )
        )
        assertEquals(
            androidx.compose.ui.unit.Dp(8f),
            com.example.ui.components.concentricCornerRadius(
                androidx.compose.ui.unit.Dp(20f),
                androidx.compose.ui.unit.Dp(12f)
            )
        )
        assertEquals(
            androidx.compose.ui.unit.Dp(4f),
            com.example.ui.components.concentricCornerRadius(
                androidx.compose.ui.unit.Dp(16f),
                androidx.compose.ui.unit.Dp(16f)
            )
        )

        // Scroll edge fades: non-scrollable returns 0f/0f
        val noOverflow = LiquidNavPhysics.computeScrollEdgeFades(0, 0, 72f)
        assertEquals(0f, noOverflow.leftAlpha, 0.001f)
        assertEquals(0f, noOverflow.rightAlpha, 0.001f)

        // Initial position: left is sharp (0f), right is faded (1f)
        val atStart = LiquidNavPhysics.computeScrollEdgeFades(0, 300, 72f)
        assertEquals(0f, atStart.leftAlpha, 0.001f)
        assertEquals(1f, atStart.rightAlpha, 0.001f)

        // Mid-ramp left fade (2 + 36 = 38px over 72px ramp -> 0.5f)
        val ramping = LiquidNavPhysics.computeScrollEdgeFades(38, 300, 72f)
        assertEquals(0.5f, ramping.leftAlpha, 0.01f)
        assertEquals(1f, ramping.rightAlpha, 0.001f)

        // At right end: left is faded (1f), right is sharp (0f)
        val atEnd = LiquidNavPhysics.computeScrollEdgeFades(299, 300, 72f)
        assertEquals(1f, atEnd.leftAlpha, 0.001f)
        assertEquals(0f, atEnd.rightAlpha, 0.001f)
    }

    @Test
    fun liquidNumberOdometerTokenizationAndPhysics() {
        // 1. Exact tokenization of required numeric formats
        assertEquals(
            listOf(
                OdometerToken.StaticChar('₹'),
                OdometerToken.Digit(0),
                OdometerToken.StaticChar('.'),
                OdometerToken.Digit(0),
                OdometerToken.Digit(0)
            ),
            LiquidOdometerPhysics.tokenize("₹0.00")
        )

        assertEquals(
            listOf(
                OdometerToken.StaticChar('₹'),
                OdometerToken.Digit(1),
                OdometerToken.Digit(2),
                OdometerToken.StaticChar(','),
                OdometerToken.Digit(3),
                OdometerToken.Digit(4),
                OdometerToken.Digit(5),
                OdometerToken.StaticChar('.'),
                OdometerToken.Digit(6),
                OdometerToken.Digit(7)
            ),
            LiquidOdometerPhysics.tokenize("₹12,345.67")
        )

        assertEquals(
            listOf(
                OdometerToken.StaticChar('-'),
                OdometerToken.StaticChar('₹'),
                OdometerToken.Digit(5),
                OdometerToken.Digit(0),
                OdometerToken.StaticChar('.'),
                OdometerToken.Digit(0),
                OdometerToken.Digit(0)
            ),
            LiquidOdometerPhysics.tokenize("-₹50.00")
        )

        assertEquals(
            listOf(
                OdometerToken.Digit(2),
                OdometerToken.Digit(4),
                OdometerToken.StaticChar('.'),
                OdometerToken.Digit(5),
                OdometerToken.StaticChar('%')
            ),
            LiquidOdometerPhysics.tokenize("24.5%")
        )

        assertEquals(
            listOf(
                OdometerToken.Digit(4),
                OdometerToken.Digit(2)
            ),
            LiquidOdometerPhysics.tokenize("42")
        )

        // 2. Right-anchored stable keys preserve existing digit & decimal slots on leading-digit growth
        val keys99 = LiquidOdometerPhysics.tokenizeKeyed("99")
        val keys100 = LiquidOdometerPhysics.tokenizeKeyed("100")
        assertEquals(keys99.map { it.key }, keys100.takeLast(2).map { it.key })

        val keys999 = LiquidOdometerPhysics.tokenizeKeyed("₹999.00")
        val keys1000 = LiquidOdometerPhysics.tokenizeKeyed("₹1,000.00")
        assertEquals(keys999.first().key, keys1000.first().key) // '₹' prefix key stable
        assertEquals(keys999.takeLast(6).map { it.key }, keys1000.takeLast(6).map { it.key })

        // 3. Shortest modular digit delta wraps cleanly across 9 <-> 0
        assertEquals(1f, LiquidOdometerPhysics.computeShortestDigitDelta(9f, 0), 0.001f)
        assertEquals(-1f, LiquidOdometerPhysics.computeShortestDigitDelta(0f, 9), 0.001f)
        assertEquals(3f, LiquidOdometerPhysics.computeShortestDigitDelta(2f, 5), 0.001f)

        // 4. Odometer spring settles cleanly onto target digit
        val odometerSpring = DampedSpring1D(
            stiffness = LiquidOdometerPhysics.ODOMETER_STIFFNESS,
            damping = LiquidOdometerPhysics.ODOMETER_DAMPING,
            mass = LiquidOdometerPhysics.ODOMETER_MASS,
            initialValue = 2f
        )
        var settled = false
        for (frame in 1..60) {
            if (!odometerSpring.step(7f, 0.016f)) {
                settled = true
                break
            }
        }
        assertTrue(settled)
        assertEquals(7f, odometerSpring.value, 0.01f)
    }

    @Test
    fun appToastControllerCapsDeduplicatesAndPausesTimers() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = AppToastController(scope = scope)

            // Burst of 4 distinct messages caps at 3 newest-first
            controller.show("First", ToastTone.INFO, durationMs = 5000L)
            controller.show("Second", ToastTone.SUCCESS, durationMs = 5000L)
            controller.show("Third", ToastTone.WARNING, durationMs = 5000L)
            controller.show("Fourth", ToastTone.ERROR, durationMs = 5000L)

            val listAfterBurst = controller.toasts.value
            assertEquals(3, listAfterBurst.size)
            assertEquals(listOf("Fourth", "Third", "Second"), listAfterBurst.map { it.message })
            assertEquals("Fourth", controller.latestMessage.value)

            // Identical back-to-back message deduplicates cleanly
            controller.show("Fourth", ToastTone.ERROR, durationMs = 5000L)
            assertEquals(3, controller.toasts.value.size)
            assertEquals("Fourth", controller.toasts.value.first().message)

            // Explicit dismiss removes target toast cleanly
            controller.dismiss(listAfterBurst[1].id)
            assertEquals(listOf("Fourth", "Second"), controller.toasts.value.map { it.message })

            // Tone inference covers error, warning, success, info
            assertEquals(ToastTone.ERROR, AppToastController.inferToastTone("Could not export JSON backup."))
            assertEquals(ToastTone.WARNING, AppToastController.inferToastTone("WhatsApp not available"))
            assertEquals(ToastTone.SUCCESS, AppToastController.inferToastTone("Item saved!"))
            assertEquals(ToastTone.INFO, AppToastController.inferToastTone("Syncing status"))
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun liquidToastStackMathCalculatesStackedAndExpandedTransforms() {
        assertEquals(1f, LiquidToastStackMath.targetScale(0, expanded = false), 0.001f)
        assertEquals(0.94f, LiquidToastStackMath.targetScale(1, expanded = false), 0.001f)
        assertEquals(0.88f, LiquidToastStackMath.targetScale(2, expanded = false), 0.001f)

        assertEquals(0f, LiquidToastStackMath.targetOffsetYDp(0, false, listOf(48f, 48f, 48f)), 0.001f)
        assertEquals(-10f, LiquidToastStackMath.targetOffsetYDp(1, false, listOf(48f, 48f, 48f)), 0.001f)
        assertEquals(-20f, LiquidToastStackMath.targetOffsetYDp(2, false, listOf(48f, 48f, 48f)), 0.001f)

        assertEquals(1f, LiquidToastStackMath.targetAlpha(0, expanded = false), 0.001f)
        assertEquals(0.86f, LiquidToastStackMath.targetAlpha(1, expanded = false), 0.001f)
        assertEquals(0.70f, LiquidToastStackMath.targetAlpha(2, expanded = false), 0.001f)

        // Expanded fans out with 8.dp gap and full scale/alpha
        val heights = listOf(44f, 52f, 44f)
        assertEquals(1f, LiquidToastStackMath.targetScale(2, expanded = true), 0.001f)
        assertEquals(1f, LiquidToastStackMath.targetAlpha(2, expanded = true), 0.001f)
        assertEquals(0f, LiquidToastStackMath.targetOffsetYDp(0, true, heights), 0.001f)
        assertEquals(-52f, LiquidToastStackMath.targetOffsetYDp(1, true, heights), 0.001f)
        assertEquals(-112f, LiquidToastStackMath.targetOffsetYDp(2, true, heights), 0.001f)

        // Exit is faster than entrance (~150ms vs 220ms)
        assertEquals(220, LiquidToastStackMath.ENTER_DURATION_MS)
        assertEquals(150, LiquidToastStackMath.EXIT_DURATION_MS)
    }

    @Test
    fun liquidSwipeActionMathRubberBandTriggerAndSpringReturn() {
        // 1. 1:1 tracking up to maxOffsetPx
        assertEquals(100f, LiquidSwipeActionMath.applyRubberBand(100f, 140f), 0.001f)
        assertEquals(-140f, LiquidSwipeActionMath.applyRubberBand(-140f, 140f), 0.001f)

        // 2. Beyond maxOffsetPx clamps excess with 0.25f progressive resistance
        assertEquals(150f, LiquidSwipeActionMath.applyRubberBand(180f, 140f), 0.001f)
        assertEquals(-155f, LiquidSwipeActionMath.applyRubberBand(-200f, 140f), 0.001f)

        // 3. Trigger threshold check (72.dp)
        assertFalse(LiquidSwipeActionMath.shouldTrigger(71.5f, 72f))
        assertTrue(LiquidSwipeActionMath.shouldTrigger(72f, 72f))
        assertTrue(LiquidSwipeActionMath.shouldTrigger(-85f, 72f))

        // 4. Snap spring (460f, 32f) settles cleanly back to 0f
        val snapSpring = DampedSpring1D(
            stiffness = LiquidSwipeActionMath.SNAP_STIFFNESS,
            damping = LiquidSwipeActionMath.SNAP_DAMPING,
            mass = LiquidSwipeActionMath.SNAP_MASS,
            initialValue = 136f,
            positionEpsilon = 0.5f,
            velocityEpsilon = 2f
        )
        var settled = false
        for (frame in 1..60) {
            if (!snapSpring.step(0f, 0.016f)) {
                settled = true
                break
            }
        }
        assertTrue(settled)
        assertEquals(0f, snapSpring.value, 0.5f)

        // 5. Localized Undo label present across EN, HI, MR
        com.example.data.model.AppLanguage.entries.forEach { lang ->
            val s = com.example.i18n.StringsRepo.get(lang)
            assertTrue(s.undo.isNotBlank())
        }
    }

    @Test
    fun liquidStaggerAndStartOriginMenuBehavior() {
        // 1. First 8 items cascade by 35ms (0..245ms), index >= 8 returns -1 to skip stagger
        assertEquals(0, LiquidStaggerMath.computeDelayMs(0))
        assertEquals(35, LiquidStaggerMath.computeDelayMs(1))
        assertEquals(140, LiquidStaggerMath.computeDelayMs(4))
        assertEquals(245, LiquidStaggerMath.computeDelayMs(7))
        assertEquals(-1, LiquidStaggerMath.computeDelayMs(8))
        assertEquals(-1, LiquidStaggerMath.computeDelayMs(49))
        assertEquals(-1, LiquidStaggerMath.computeDelayMs(-1))

        // Strictly capped at 280ms even with higher custom maxItems
        assertEquals(280, LiquidStaggerMath.computeDelayMs(10, maxItems = 16))

        // 2. Start-aligned origin menu placement (NewOrder item picker: preferEndAligned = false)
        val belowStart = LiquidNavPhysics.computeOriginMenuPlacement(
            anchorLeft = 48,
            anchorTop = 420,
            anchorRight = 1032,
            anchorBottom = 560,
            windowWidth = 1080,
            windowHeight = 2200,
            popupWidth = 984,
            popupHeight = 640,
            marginPx = 16,
            gapPx = 8,
            preferEndAligned = false
        )
        assertEquals(48, belowStart.x)
        assertEquals(568, belowStart.y)
        assertEquals(0f, belowStart.originX, 0.001f)
        assertEquals(0f, belowStart.originY, 0.001f)

        val aboveStart = LiquidNavPhysics.computeOriginMenuPlacement(
            anchorLeft = 48,
            anchorTop = 1800,
            anchorRight = 1032,
            anchorBottom = 1940,
            windowWidth = 1080,
            windowHeight = 2200,
            popupWidth = 984,
            popupHeight = 640,
            marginPx = 16,
            gapPx = 8,
            preferEndAligned = false
        )
        assertEquals(48, aboveStart.x)
        assertEquals(1800 - 640 - 8, aboveStart.y)
        assertEquals(0f, aboveStart.originX, 0.001f)
        assertEquals(1f, aboveStart.originY, 0.001f)
    }

    @Test
    fun searchMatcherFuzzyMatchingAndDidYouMean() {
        // 1. Typo tolerance on alphabetic terms
        assertTrue(com.example.util.SearchMatcher.matchesFuzzy("sneekers", "Nike Sneakers"))
        assertTrue(com.example.util.SearchMatcher.matchesFuzzy("besan ladu", "Besan Ladoo"))
        assertTrue(com.example.util.SearchMatcher.matchesFuzzy("rames", "Ramesh Patil", "9876543210"))
        assertTrue(com.example.util.SearchMatcher.matchesFuzzy("kju katli", "Kaju Katli"))

        // 2. Numeric / phone / invoice tokens stay strictly exact/substring (never fuzz off-by-1 digits)
        assertTrue(com.example.util.SearchMatcher.matchesFuzzy("9876543210", "Ramesh", "+91 98765-43210"))
        assertFalse(com.example.util.SearchMatcher.matchesFuzzy("9876543211", "Ramesh", "+91 98765-43210"))
        assertFalse(com.example.util.SearchMatcher.matchesFuzzy("AF-2026-0002", "Ramesh", "AF-2026-0001"))

        // 3. Closest-term suggestions
        val candidates = listOf("Besan Ladoo", "Ramesh Patil", "Kaju Katli", "Mango Pickle")
        assertEquals("Besan Ladoo", com.example.util.SearchMatcher.suggestClosestTerm("besn ladu", candidates))
        assertEquals("Ramesh Patil", com.example.util.SearchMatcher.suggestClosestTerm("rameshh", candidates))
        assertEquals(null, com.example.util.SearchMatcher.suggestClosestTerm("zzzzxx", candidates))
        assertEquals(null, com.example.util.SearchMatcher.suggestClosestTerm("987654", candidates))

        // 4. Localized sticky filter bar & empty state strings across EN, HI, MR
        com.example.data.model.AppLanguage.entries.forEach { lang ->
            val s = com.example.i18n.StringsRepo.get(lang)
            assertTrue(s.ordersSummaryCountTotal(3, "₹500.00").isNotBlank())
            assertTrue(s.customersSummaryCount(2).isNotBlank())
            assertTrue(s.clearAllLabel.isNotBlank())
            assertTrue(s.clearSearchLabel.isNotBlank())
            assertTrue(s.emptyOrdersFirstTitle.isNotBlank())
            assertTrue(s.createFirstOrderCta.isNotBlank())
            assertTrue(s.noOrdersInFilter(s.orderFilterName(com.example.data.model.OrderFilter.CANCELLED)).isNotBlank())
            assertTrue(s.showAllOrdersBtn.isNotBlank())
            assertTrue(s.noOrdersMatchingQuery("abc").isNotBlank())
            assertTrue(s.noCustomersYetTitle.isNotBlank())
            assertTrue(s.noCustomersMatchingQuery("abc").isNotBlank())
            assertTrue(s.didYouMeanLabel("Ramesh").isNotBlank())
        }
    }

    @Test
    fun orderSuggestionsAutofillAndFrequentCatalogRanking() {
        val catalog = listOf(
            com.example.data.model.CatalogItem(id = 1L, name = "Mango Pickle", sellingPricePerKg = 500.0, vendorCostPerKg = 300.0),
            com.example.data.model.CatalogItem(id = 2L, name = "Chutney", sellingPricePerKg = 400.0, vendorCostPerKg = 200.0),
            com.example.data.model.CatalogItem(id = 3L, name = "Besan Ladoo", sellingPricePerKg = 600.0, vendorCostPerKg = 350.0)
        )
        val orders = listOf(
            com.example.data.model.OrderRecord(
                id = 1L,
                customerName = "Ramesh Patil",
                customerPhone = "9876543210",
                customerAddress = "Old Addr",
                createdAt = 1000L,
                items = listOf(
                    com.example.data.model.OrderLineItem(catalogItemId = 1L, itemName = "Mango Pickle", packGrams = 500, quantity = 2, unitPrice = 250.0, sellingPricePerKg = 500.0, vendorCostPerKg = 300.0)
                )
            ),
            com.example.data.model.OrderRecord(
                id = 2L,
                customerName = "Ramesh Patil",
                customerPhone = "9876543210",
                customerAddress = "MG Road, Pune",
                createdAt = 3000L,
                items = listOf(
                    com.example.data.model.OrderLineItem(catalogItemId = 1L, itemName = "Mango Pickle", packGrams = 500, quantity = 1, unitPrice = 250.0, sellingPricePerKg = 500.0, vendorCostPerKg = 300.0),
                    com.example.data.model.OrderLineItem(catalogItemId = 3L, itemName = "Besan Ladoo", packGrams = 250, quantity = 1, unitPrice = 150.0, sellingPricePerKg = 600.0, vendorCostPerKg = 350.0)
                )
            ),
            com.example.data.model.OrderRecord(
                id = 3L,
                customerName = "Sneha Joshi",
                customerPhone = "9123456789",
                customerAddress = "FC Road, Pune",
                createdAt = 2000L,
                items = listOf(
                    com.example.data.model.OrderLineItem(catalogItemId = 2L, itemName = "Chutney", packGrams = 1000, quantity = 1, unitPrice = 400.0, sellingPricePerKg = 400.0, vendorCostPerKg = 200.0)
                )
            ),
            com.example.data.model.OrderRecord(
                id = 4L,
                customerName = "Cancelled Guy",
                customerPhone = "9000000000",
                status = com.example.data.model.OrderStatus.CANCELLED,
                createdAt = 9999L
            )
        )

        val summaries = listOf(
            com.example.data.model.CustomerSummary("P:9876543210", "Ramesh Patil", "9876543210", 2, 650.0, 0.0, 650.0, 3000L),
            com.example.data.model.CustomerSummary("P:9123456789", "Sneha Joshi", "9123456789", 1, 400.0, 400.0, 0.0, 2000L)
        )

        val autofill = com.example.util.OrderSuggestionsHelper.buildCustomerAutofillSuggestions(orders, summaries)
        assertEquals(2, autofill.size)
        assertEquals("Ramesh Patil", autofill[0].name)
        assertEquals("MG Road, Pune", autofill[0].latestAddress)
        assertEquals(2, autofill[0].orderCount)
        assertEquals("Sneha Joshi", autofill[1].name)

        // Fuzzy & prefix filtering + phone filtering
        val byName = com.example.util.OrderSuggestionsHelper.filterCustomerSuggestions("rames", autofill)
        assertEquals(1, byName.size)
        assertEquals("Ramesh Patil", byName[0].name)

        val byPhone = com.example.util.OrderSuggestionsHelper.filterCustomerSuggestions("9123", autofill)
        assertEquals(1, byPhone.size)
        assertEquals("Sneha Joshi", byPhone[0].name)

        // Frequent catalog items ranked by frequency then recency, with modal packGrams
        val freq = com.example.util.OrderSuggestionsHelper.buildFrequentCatalogItems(catalog, orders, listOf(100, 250, 500, 1000))
        assertEquals(3, freq.size)
        assertEquals("Mango Pickle", freq[0].item.name)
        assertEquals(500, freq[0].defaultPackGrams)
        assertEquals(2, freq[0].orderFrequency)
        assertEquals("Besan Ladoo", freq[1].item.name)
        assertEquals(250, freq[1].defaultPackGrams)
        assertEquals("Chutney", freq[2].item.name)
        assertEquals(1000, freq[2].defaultPackGrams)

        // Alphabetical fallback when no orders exist
        val fallback = com.example.util.OrderSuggestionsHelper.buildFrequentCatalogItems(catalog, emptyList(), listOf(100, 250, 500))
        assertEquals(listOf("Besan Ladoo", "Chutney", "Mango Pickle"), fallback.map { it.item.name })
        assertTrue(fallback.all { it.defaultPackGrams == 250 })
    }

    @Test
    fun formValidatorsAndLocalizedStringsCoverAllRules() {
        val v = com.example.ui.components.FormValidators

        // Required
        assertEquals("Required", v.validateRequired("   ", "Required"))
        assertEquals(null, v.validateRequired("ArthFood", "Required"))

        // Phone (optional vs required, >= 10 digits)
        assertEquals(null, v.validatePhone("", required = false, requiredMessage = "Req", invalidMessage = "Bad"))
        assertEquals("Req", v.validatePhone("  ", required = true, requiredMessage = "Req", invalidMessage = "Bad"))
        assertEquals("Bad", v.validatePhone("98765", required = false, requiredMessage = "Req", invalidMessage = "Bad"))
        assertEquals(null, v.validatePhone("+91 98765 43210", required = true, requiredMessage = "Req", invalidMessage = "Bad"))

        // 6-digit PIN code (optional)
        assertEquals(null, v.validatePinCode("", "Bad PIN"))
        assertEquals("Bad PIN", v.validatePinCode("4110", "Bad PIN"))
        assertEquals("Bad PIN", v.validatePinCode("41101A", "Bad PIN"))
        assertEquals(null, v.validatePinCode("411001", "Bad PIN"))

        // UPI ID (optional, must contain '@')
        assertEquals(null, v.validateUpiId("", "Bad UPI"))
        assertEquals("Bad UPI", v.validateUpiId("arthfood.okhdfc", "Bad UPI"))
        assertEquals("Bad UPI", v.validateUpiId("@upi", "Bad UPI"))
        assertEquals("Bad UPI", v.validateUpiId("name@", "Bad UPI"))
        assertEquals("Bad UPI", v.validateUpiId("my name@upi", "Bad UPI"))
        assertEquals(null, v.validateUpiId("arthfood@okaxis", "Bad UPI"))

        // Tax percent (optional, 0..100)
        assertEquals(null, v.validateTaxPercent("", "Bad Tax"))
        assertEquals("Bad Tax", v.validateTaxPercent("-1", "Bad Tax"))
        assertEquals("Bad Tax", v.validateTaxPercent("101", "Bad Tax"))
        assertEquals("Bad Tax", v.validateTaxPercent("abc", "Bad Tax"))
        assertEquals(null, v.validateTaxPercent("0", "Bad Tax"))
        assertEquals(null, v.validateTaxPercent("18", "Bad Tax"))
        assertEquals(null, v.validateTaxPercent("100", "Bad Tax"))

        // Positive amount / int
        assertEquals("Bad", v.validatePositiveAmount("0", "Bad"))
        assertEquals("Bad", v.validatePositiveAmount("-5", "Bad"))
        assertEquals(null, v.validatePositiveAmount("12.5", "Bad"))
        assertEquals("Bad", v.validatePositiveInt("0", "Bad"))
        assertEquals("Bad", v.validatePositiveInt("1.5", "Bad"))
        assertEquals(null, v.validatePositiveInt("250", "Bad"))

        // Partial paid range (> 0 and <= grandTotal)
        assertTrue(v.validatePartialPaid("", 500.0) { "Enter up to $it" }!!.contains("₹500.00"))
        assertTrue(v.validatePartialPaid("0", 500.0) { "Enter up to $it" }!!.contains("₹500.00"))
        assertTrue(v.validatePartialPaid("600", 500.0) { "Enter up to $it" }!!.contains("₹500.00"))
        assertEquals(null, v.validatePartialPaid("250", 500.0) { "Enter up to $it" })
        assertEquals(null, v.validatePartialPaid("500", 500.0) { "Enter up to $it" })

        // 4-digit PIN lock
        assertEquals("4 digits", v.validatePin4Digits("", "4 digits"))
        assertEquals("4 digits", v.validatePin4Digits("123", "4 digits"))
        assertEquals("4 digits", v.validatePin4Digits("12a4", "4 digits"))
        assertEquals(null, v.validatePin4Digits("1234", "4 digits"))

        // All EN, HI, MR validation strings are populated
        com.example.data.model.AppLanguage.entries.forEach { lang ->
            val vs = com.example.i18n.StringsRepo.get(lang).validation
            assertTrue(vs.customerNameRequired.isNotBlank())
            assertTrue(vs.phoneHint.isNotBlank())
            assertTrue(vs.phoneInvalid.isNotBlank())
            assertTrue(vs.upiHint.isNotBlank())
            assertTrue(vs.upiInvalid.isNotBlank())
            assertTrue(vs.pinCodeHint.isNotBlank())
            assertTrue(vs.pinCodeInvalid.isNotBlank())
            assertTrue(vs.taxHint.isNotBlank())
            assertTrue(vs.taxInvalid.isNotBlank())
            assertTrue(vs.addItemToSaveHint.isNotBlank())
            assertTrue(vs.waPasteToExtractHint.isNotBlank())
            assertTrue(vs.waExtractFirstHint.isNotBlank())
            assertTrue(vs.pin4DigitsRule.isNotBlank())
            assertTrue(vs.pin4DigitsError.isNotBlank())
            val s = com.example.i18n.StringsRepo.get(lang)
            assertTrue(s.discardEdit.isNotBlank())
            assertTrue(s.restoreBackup.isNotBlank())
            assertTrue(s.keepOrder.isNotBlank())
            assertTrue(s.holdToCancelOrder.isNotBlank())
            assertTrue(s.keepDrafting.isNotBlank())
            assertTrue(s.holdToClearForm.isNotBlank())
            assertTrue(s.recordPayment.isNotBlank())
            assertTrue(s.updatePaid.isNotBlank())
            assertTrue(s.keepPinLock.isNotBlank())
            assertTrue(s.holdToDisablePin.isNotBlank())
            assertTrue(s.backToApp.isNotBlank())
            assertTrue(s.done.isNotBlank())
            assertTrue(s.cancel.isNotBlank())
        }
    }

    @Test
    fun packingSummaryPaymentReminderAndWorkflowLocalization() {
        val orders = listOf(
            com.example.data.model.OrderRecord(
                id = 1L,
                invoiceNumber = "AF-2026-0001",
                customerName = "Ramesh Patil",
                customerPhone = "9876543210",
                status = com.example.data.model.OrderStatus.DELIVERED,
                paymentStatus = com.example.data.model.PaymentStatus.PAID,
                paidAmount = 500.0,
                grandTotal = 500.0,
                items = listOf(
                    com.example.data.model.OrderLineItem(catalogItemId = 1L, itemName = "Mango Pickle", packGrams = 500, quantity = 2, unitPrice = 250.0, sellingPricePerKg = 500.0, vendorCostPerKg = 300.0)
                )
            ),
            com.example.data.model.OrderRecord(
                id = 2L,
                invoiceNumber = "AF-2026-0002",
                customerName = "Sneha Joshi",
                customerPhone = "9123456789",
                status = com.example.data.model.OrderStatus.PENDING,
                paymentStatus = com.example.data.model.PaymentStatus.PARTIAL,
                paidAmount = 200.0,
                grandTotal = 750.0,
                items = listOf(
                    com.example.data.model.OrderLineItem(catalogItemId = 1L, itemName = "Mango Pickle", packGrams = 500, quantity = 1, unitPrice = 250.0, sellingPricePerKg = 500.0, vendorCostPerKg = 300.0),
                    com.example.data.model.OrderLineItem(catalogItemId = 1L, itemName = "Mango Pickle", packGrams = 250, quantity = 2, unitPrice = 125.0, sellingPricePerKg = 500.0, vendorCostPerKg = 300.0),
                    com.example.data.model.OrderLineItem(catalogItemId = 2L, itemName = "Besan Ladoo", packGrams = 250, quantity = 1, unitPrice = 250.0, sellingPricePerKg = 600.0, vendorCostPerKg = 350.0)
                )
            ),
            com.example.data.model.OrderRecord(
                id = 3L,
                invoiceNumber = "AF-2026-0003",
                customerName = "Cancelled Order",
                status = com.example.data.model.OrderStatus.CANCELLED,
                grandTotal = 999.0,
                items = listOf(
                    com.example.data.model.OrderLineItem(catalogItemId = 3L, itemName = "Ignored Item", packGrams = 1000, quantity = 5, unitPrice = 200.0, sellingPricePerKg = 200.0, vendorCostPerKg = 100.0)
                )
            )
        )

        val summary = com.example.util.OrderPackingHelper.buildPackingSummary(orders)
        assertEquals(2, summary.orderCount)
        assertEquals(6, summary.totalPacks)
        assertEquals(1, summary.sentCount)
        assertEquals(1, summary.inProcessCount)
        assertEquals(1, summary.paidCount)
        assertEquals(1, summary.unpaidCount)
        assertEquals(1250.0, summary.totalSales, 0.01)
        assertEquals(700.0, summary.totalCollected, 0.01)
        assertEquals(550.0, summary.totalDue, 0.01)
        assertEquals(0.5f, summary.sentFraction, 0.001f)
        assertEquals(700f / 1250f, summary.collectedFraction, 0.001f)

        // Cancelled order excluded; Mango Pickle grouped & sorted first (5 packs vs 1)
        assertEquals(2, summary.itemGroups.size)
        assertEquals("Mango Pickle", summary.itemGroups[0].itemName)
        assertEquals(5, summary.itemGroups[0].totalPacks)
        assertEquals(2000, summary.itemGroups[0].totalGrams)
        assertEquals(listOf(250, 500), summary.itemGroups[0].packs.map { it.packGrams })
        assertEquals("Besan Ladoo", summary.itemGroups[1].itemName)

        val packingText = com.example.util.OrderPackingHelper.formatPackingListText(
            summary = summary,
            businessName = "ArthFood Kitchen",
            dateRangeLabel = "Today"
        )
        assertTrue(packingText.contains("ArthFood Kitchen — Packing List"))
        assertTrue(packingText.contains("Period: Today"))
        assertTrue(packingText.contains("Mango Pickle"))
        assertFalse(packingText.contains("Ignored Item"))

        // Payment reminder includes UPI when configured and omits when blank
        val msgWithUpi = com.example.util.OrderPackingHelper.buildPaymentReminderMessage(
            orders[1],
            com.example.data.model.BusinessProfile(businessName = "ArthFood Kitchen", upiId = "arth@okaxis")
        )
        assertTrue(msgWithUpi.contains("Sneha Joshi"))
        assertTrue(msgWithUpi.contains("AF-2026-0002"))
        assertTrue(msgWithUpi.contains("₹550.00"))
        assertTrue(msgWithUpi.contains("arth@okaxis"))

        val msgWithoutUpi = com.example.util.OrderPackingHelper.buildPaymentReminderMessage(
            orders[1],
            com.example.data.model.BusinessProfile(businessName = "ArthFood Kitchen", upiId = "")
        )
        assertFalse(msgWithoutUpi.contains("UPI"))

        // All EN/HI/MR WorkflowStrings populated and outdated "+ New Order" copy removed
        com.example.data.model.AppLanguage.entries.forEach { lang ->
            val s = com.example.i18n.StringsRepo.get(lang)
            assertFalse("noOrdersTip should not contain '+ New Order' for $lang", s.noOrdersTip.contains("'+ "))
            val wf = s.workflow
            assertTrue(wf.duplicateOrder.isNotBlank())
            assertTrue(wf.duplicatedOrderToast.isNotBlank())
            assertTrue(wf.duplicatedOrderBanner("AF-2026-0001").isNotBlank())
            assertTrue(wf.remindPayment.isNotBlank())
            assertTrue(wf.noPhoneForReminder.isNotBlank())
            assertTrue(wf.packingListBtn.isNotBlank())
            assertTrue(wf.packingListTitle.isNotBlank())
            assertTrue(wf.dispatchProgressLabel.isNotBlank())
            assertTrue(wf.collectionProgressLabel.isNotBlank())
            assertTrue(wf.itemBreakdownTitle.isNotBlank())
            assertTrue(wf.copyPackingList.isNotBlank())
            assertTrue(wf.sharePackingList.isNotBlank())
            assertTrue(wf.noActiveOrdersToPack.isNotBlank())
            assertTrue(wf.noOrdersInDateRange("Today").isNotBlank())
            assertTrue(wf.showAllDatesBtn.isNotBlank())
            assertTrue(wf.packingOrdersLine(2, 5).isNotBlank())
            assertTrue(wf.remindSharedNoPhone.isNotBlank())
            assertTrue(wf.packingSharedToast.isNotBlank())
        }

        // WhatsApp URL builders preserve message text even when phone is blank
        val noPhoneWebUrl = com.example.export.QrCodeGenerator.buildWhatsAppUrl("", "Pay ₹200")
        assertTrue(noPhoneWebUrl.startsWith("https://wa.me/?text="))
        assertTrue(noPhoneWebUrl.contains("Pay%20"))
        val phoneDirectUrl = com.example.export.QrCodeGenerator.buildWhatsAppDirectUrl("9876543210", "Hi there")
        assertTrue(phoneDirectUrl.startsWith("whatsapp://send?phone=919876543210&text=Hi%20there"))
    }

    @Test
    fun businessInsightsTrendsTopItemsAndKhataLedger() {
        val now = 1_760_000_000_000L
        val dayMs = 86_400_000L
        val order1 = com.example.data.model.OrderRecord(
            id = 1L,
            invoiceNumber = "AF-2026-0101",
            customerName = "Meera Joshi",
            customerPhone = "9876543210",
            status = com.example.data.model.OrderStatus.DELIVERED,
            paymentStatus = com.example.data.model.PaymentStatus.PARTIAL,
            paidAmount = 300.0,
            grandTotal = 800.0,
            totalVendorCost = 500.0,
            createdAt = now - 2 * dayMs,
            items = listOf(
                com.example.data.model.OrderLineItem(
                    catalogItemId = 1L,
                    itemName = "Mango Pickle",
                    packGrams = 500,
                    quantity = 2,
                    unitPrice = 400.0,
                    sellingPricePerKg = 800.0,
                    vendorCostPerKg = 500.0
                )
            )
        )
        val order2 = com.example.data.model.OrderRecord(
            id = 2L,
            invoiceNumber = "AF-2026-0102",
            customerName = "Meera Joshi",
            customerPhone = "9876543210",
            status = com.example.data.model.OrderStatus.PENDING,
            paymentStatus = com.example.data.model.PaymentStatus.UNPAID,
            paidAmount = 0.0,
            grandTotal = 400.0,
            totalVendorCost = 200.0,
            createdAt = now,
            items = listOf(
                com.example.data.model.OrderLineItem(
                    catalogItemId = 2L,
                    itemName = "Kurdai",
                    packGrams = 500,
                    quantity = 2,
                    unitPrice = 200.0,
                    sellingPricePerKg = 400.0,
                    vendorCostPerKg = 200.0
                )
            )
        )
        val cancelledOrder = com.example.data.model.OrderRecord(
            id = 3L,
            invoiceNumber = "AF-2026-0103",
            customerName = "Cancelled Customer",
            status = com.example.data.model.OrderStatus.CANCELLED,
            grandTotal = 9999.0,
            createdAt = now
        )
        val allOrders = listOf(order1, order2, cancelledOrder)

        val buckets = com.example.util.BusinessInsightsHelper.computeProfitTrend(
            orders = allOrders,
            startMs = 0L,
            endMs = Long.MAX_VALUE,
            preset = com.example.data.model.DateRangePreset.ALL_TIME,
            scope = com.example.data.model.ProfitOrderScope.ALL_ACTIVE
        )
        assertEquals(3, buckets.size)
        assertEquals(800.0, buckets.first().sales, 0.01)
        assertEquals(500.0, buckets.first().vendorCost, 0.01)
        assertEquals(300.0, buckets.first().netProfit, 0.01)
        assertEquals(0.0, buckets[1].sales, 0.01)
        assertEquals(400.0, buckets.last().sales, 0.01)

        val paidOnlyBuckets = com.example.util.BusinessInsightsHelper.computeProfitTrend(
            orders = allOrders,
            startMs = 0L,
            endMs = Long.MAX_VALUE,
            preset = com.example.data.model.DateRangePreset.ALL_TIME,
            scope = com.example.data.model.ProfitOrderScope.PAID_ONLY
        )
        assertTrue(paidOnlyBuckets.isEmpty())

        val topItems = com.example.util.BusinessInsightsHelper.computeTopItemInsights(
            orders = allOrders,
            startMs = 0L,
            endMs = Long.MAX_VALUE,
            scope = com.example.data.model.ProfitOrderScope.ALL_ACTIVE
        )
        assertEquals(2, topItems.size)
        assertEquals("Mango Pickle", topItems[0].itemName)
        assertEquals(2, topItems[0].totalPacks)
        assertEquals(1000, topItems[0].totalGrams)
        assertEquals(300.0, topItems[0].netProfit, 0.01)
        assertEquals(37.5, topItems[0].marginPercent, 0.01)
        assertEquals("Kurdai", topItems[1].itemName)

        val customerSummary = com.example.data.model.CustomerSummary(
            key = com.example.util.BusinessInsightsHelper.customerKeyFor("Meera Joshi", "9876543210"),
            name = "Meera Joshi",
            phone = "9876543210",
            orderCount = 2,
            totalSpent = 1200.0,
            totalPaid = 300.0,
            pendingDue = 900.0,
            lastOrderAt = now
        )
        val payments = listOf(
            com.example.data.model.CustomerPayment(
                id = 1L,
                orderId = 1L,
                invoiceNumber = "AF-2026-0101",
                customerKey = customerSummary.key,
                customerName = "Meera Joshi",
                amount = 300.0,
                paymentDate = now - dayMs,
                mode = "UPI",
                note = "Advance"
            )
        )
        val ledger = com.example.util.BusinessInsightsHelper.buildCustomerKhataLedger(
            customer = customerSummary,
            orders = allOrders,
            payments = payments
        )
        assertEquals(2, ledger.openOrders.size)
        assertEquals("AF-2026-0101", ledger.openOrders[0].invoiceNumber)
        assertEquals(3, ledger.timeline.size)
        assertEquals(now, ledger.timeline[0].timestamp)
        assertEquals(now - dayMs, ledger.timeline[1].timestamp)
        assertEquals(now - 2 * dayMs, ledger.timeline[2].timestamp)
    }

    @Test
    fun upiPaymentUriBackupV2RoundTripAndLocalizationChecks() {
        val upiUri = com.example.export.QrCodeGenerator.buildUpiPaymentUri(
            upiId = "arthfood@okaxis",
            payeeName = "ArthFood Kitchen",
            amount = 550.0,
            note = "AF-2026-0002"
        )
        assertTrue(upiUri.startsWith("upi://pay?"))
        assertTrue(upiUri.contains("pa=arthfood%40okaxis"))
        assertTrue(upiUri.contains("pn=ArthFood%20Kitchen"))
        assertTrue(upiUri.contains("am=550.00"))
        assertTrue(upiUri.contains("cu=INR"))
        assertTrue(upiUri.contains("tn=AF-2026-0002"))
        assertEquals("", com.example.export.QrCodeGenerator.buildUpiPaymentUri("   ", "Arth", 100.0, "INV"))

        // EN / HI / MR strings completeness & customer due reminder formatting
        val customer = com.example.data.model.CustomerSummary(
            key = "P:9876543210",
            name = "Ramesh Patil",
            phone = "9876543210",
            orderCount = 2,
            totalSpent = 900.0,
            totalPaid = 400.0,
            pendingDue = 500.0,
            lastOrderAt = 1_760_000_000_000L
        )
        val profileWithUpi = com.example.data.model.BusinessProfile(businessName = "ArthFood Kitchen", upiId = "arth@okaxis")
        val profileNoUpi = com.example.data.model.BusinessProfile(businessName = "ArthFood Kitchen", upiId = "")
        com.example.data.model.AppLanguage.entries.forEach { lang ->
            val s = com.example.i18n.StringsRepo.get(lang)
            val ik = s.insightsAndKhata
            assertTrue(ik.profitChartTitle.isNotBlank())
            assertTrue(ik.topItemsTitle.isNotBlank())
            assertTrue(ik.upiPayQrBtn.isNotBlank())
            assertTrue(ik.khataLedgerBtn.isNotBlank())
            assertTrue(ik.khataPaymentSavedToast.isNotBlank())
            assertTrue(s.common.logoUpdatedToast.isNotBlank())
            assertTrue(s.common.businessSettingsSavedToast.isNotBlank())
            assertTrue(s.common.generatingHdJpg.isNotBlank())

            val custReminderUpi = com.example.util.OrderPackingHelper.buildCustomerDueReminderMessage(customer, profileWithUpi, s)
            assertTrue(custReminderUpi.contains("upi://pay"))
            assertTrue(custReminderUpi.contains("₹500.00"))
            val custReminderNoUpi = com.example.util.OrderPackingHelper.buildCustomerDueReminderMessage(customer, profileNoUpi, s)
            assertFalse(custReminderNoUpi.contains("upi://pay"))
        }
    }

    @Test
    fun manufacturerModeExcelAndLocalization() {
        val out = ByteArrayOutputStream()
        val orders = listOf(
            OrderRecord(
                id = 1L,
                invoiceNumber = "AF-2026-0001",
                customerName = "Ramesh",
                customerPhone = "+91 9876543210",
                subtotal = 250.0,
                grandTotal = 250.0,
                totalVendorCost = 150.0,
                items = listOf(
                    OrderLineItem(
                        itemName = "Mango Pickle",
                        packGrams = 500,
                        quantity = 1,
                        unitPrice = 250.0,
                        sellingPricePerKg = 500.0,
                        vendorCostPerKg = 300.0,
                        vendorId = 1L,
                        vendorName = "Patil Foods"
                    )
                )
            )
        )
        val profitSummary = ProfitSummary(
            orderCount = 1,
            freeSampleCount = 0,
            totalSales = 250.0,
            totalVendorCost = 150.0,
            deliveryAndOtherCharges = 0.0,
            netProfit = 100.0,
            marginPercent = 40.0
        )

        ExcelXlsxExporter.writeWorkbook(
            output = out,
            orders = orders,
            profitSummary = profitSummary,
            vendorPayables = emptyList(),
            dateRangeLabel = "All Time",
            vendorTracking = false
        )

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                entry = zip.nextEntry
            }
        }

        assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet2.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet3.xml"))
        assertFalse(entries.containsKey("xl/worksheets/sheet4.xml"))

        val workbookXml = entries["xl/workbook.xml"]!!
        assertFalse(workbookXml.contains("Vendor Payables"))
        assertFalse(workbookXml.contains("rId4"))
        assertFalse(entries["[Content_Types].xml"]!!.contains("sheet4.xml"))
        assertFalse(entries["xl/_rels/workbook.xml.rels"]!!.contains("sheet4.xml"))

        assertTrue(entries["xl/worksheets/sheet1.xml"]!!.contains("Making Cost"))
        assertFalse(entries["xl/worksheets/sheet1.xml"]!!.contains("Vendor Cost"))
        assertTrue(entries["xl/worksheets/sheet2.xml"]!!.contains("Making Cost"))
        assertFalse(entries["xl/worksheets/sheet2.xml"]!!.contains("Vendor Cost"))
        assertTrue(entries["xl/worksheets/sheet3.xml"]!!.contains("Total Cost"))
        assertFalse(entries["xl/worksheets/sheet3.xml"]!!.contains("Vendor"))

        com.example.data.model.AppLanguage.entries.forEach { lang ->
            val c = com.example.i18n.StringsRepo.get(lang).common
            assertTrue(c.businessModeTitle.isNotBlank())
            assertTrue(c.vendorTrackingToggleTitle.isNotBlank())
            assertTrue(c.vendorTrackingOnDesc.isNotBlank())
            assertTrue(c.vendorTrackingOffDesc.isNotBlank())
            assertTrue(c.vendorTrackingEnabledToast.isNotBlank())
            assertTrue(c.vendorTrackingDisabledToast.isNotBlank())
            assertTrue(c.productionCostLabel.isNotBlank())
            assertTrue(c.productionCostPerKgLabel.isNotBlank())
            assertTrue(c.itemRatesManufacturerSummary("₹500.00", "₹300.00").isNotBlank())
            assertTrue(c.itemRatesManufacturerSummary("₹500.00", "").isNotBlank())
            assertTrue(c.freeSampleCheckboxManufacturer.isNotBlank())
            assertTrue(c.freeSampleNoticeManufacturer(2, "₹200.00", "₹100.00").isNotBlank())
            assertTrue(c.freeSampleNoticeManufacturer(2, "₹200.00", "").isNotBlank())
            assertTrue(c.prodCostShortLabel.isNotBlank())
            assertTrue(c.export3SheetExcel.isNotBlank())
        }
    }
}


