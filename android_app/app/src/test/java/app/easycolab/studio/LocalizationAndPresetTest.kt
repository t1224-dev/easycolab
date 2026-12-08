package app.easycolab.studio

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Locale

class LocalizationAndPresetTest {

    @Before
    fun setUp() {
        LanguageManager.setLanguage(AppLanguage.ZH)
    }

    @After
    fun tearDown() {
        LanguageManager.setLanguage(AppLanguage.ZH)
    }

    @Test
    fun defaultLanguageForLocale_detectsJapaneseOnly() {
        assertEquals(AppLanguage.JA, LanguageManager.defaultLanguageForLocale(Locale.JAPAN))
        assertEquals(AppLanguage.JA, LanguageManager.defaultLanguageForLocale(Locale("ja")))
        assertEquals(AppLanguage.ZH, LanguageManager.defaultLanguageForLocale(Locale.US))
        assertEquals(AppLanguage.ZH, LanguageManager.defaultLanguageForLocale(Locale.CHINA))
        assertEquals(AppLanguage.ZH, LanguageManager.defaultLanguageForLocale(Locale.FRENCH))
    }

    @Test
    fun lFunction_handlesZhEnJaAndUnknownFallback() {
        LanguageManager.setLanguage(AppLanguage.ZH)
        assertEquals("创作台", L("创作台", "Create"))

        LanguageManager.setLanguage(AppLanguage.EN)
        assertEquals("Create", L("创作台", "Create"))

        LanguageManager.setLanguage(AppLanguage.JA)
        assertEquals("作成", L("创作台", "Create"))
        assertEquals("クラウド", L("云算力", "Cloud"))
        assertEquals("ギャラリー", L("作品库", "Gallery"))
        assertEquals("設定", L("设置", "Console"))
        assertEquals("思考モード (<think>)", L("深度思维链 (<think>)", "Thinking Mode"))
        assertEquals("表示言語 (Language)", L("界面语言 (Language)", "Interface Language"))
        assertEquals("チャット", L("快速对话", "Fast Chat"))

        // Unknown English string must fall back to English, never Chinese
        assertEquals(
            "Some Upstream New Feature",
            L("某个上游新功能", "Some Upstream New Feature")
        )
    }

    @Test
    fun translateEnToJa_handlesDynamicPatterns() {
        assertEquals(
            "コンテキスト長: 32K トークン",
            JapaneseTranslations.translateEnToJa("Context Window: 32K Tokens")
        )
        assertEquals(
            "会話履歴 (4)",
            JapaneseTranslations.translateEnToJa("Messages (4)")
        )
        assertEquals(
            "ワンタップで L4 を起動",
            JapaneseTranslations.translateEnToJa("1-Tap Headless Wake (L4)")
        )
        assertEquals(
            "重みファイル (1/1)",
            JapaneseTranslations.translateEnToJa("Weight Shards (1/1)")
        )
        assertEquals(
            "自動停止まで 15分00秒",
            JapaneseTranslations.translateEnToJa("Auto-stop in 15m 00s")
        )
        assertEquals(
            "適合: T4 15G (約7GB)",
            JapaneseTranslations.translateEnToJa("Fit: T4 15G (~7G)")
        )
    }

    @Test
    fun languageToggle_cyclesThroughThreeLanguages() {
        LanguageManager.setLanguage(AppLanguage.ZH)
        assertEquals(AppLanguage.ZH, LanguageManager.lang)

        LanguageManager.toggle()
        assertEquals(AppLanguage.EN, LanguageManager.lang)

        LanguageManager.toggle()
        assertEquals(AppLanguage.JA, LanguageManager.lang)

        LanguageManager.toggle()
        assertEquals(AppLanguage.ZH, LanguageManager.lang)
    }

    @Test
    fun residualIsEnHelpers_workInJapaneseMode() {
        LanguageManager.setLanguage(AppLanguage.JA)
        assertEquals("12.3 秒", formatDuration(12.3))
        assertEquals("未ロード", localizeServerText("未加载"))

        val comfyPack = DEFAULT_COMFY_PRESET_PACKS.first()
        assertNotEquals(comfyPack.title, comfyPack.localizedTitle)
        assertEquals("Wan2.2 14B · I2V + 最初/最終フレーム", comfyPack.localizedTitle)

        LanguageManager.setLanguage(AppLanguage.EN)
        assertEquals("12.3 s", formatDuration(12.3))
    }

    @Test
    fun default9BPreset_isRegisteredWithExpectedSpecs() {
        val spec = OPEN_MODEL_CATALOG.firstOrNull { it.id == "huihui_qwen35_9b_gguf" }
        assertNotNull(spec)
        spec!!
        assertEquals("mradermacher/Huihui-Qwen3.5-9B-abliterated-GGUF", spec.repoId)
        assertEquals(1, spec.defaultFiles.size)
        assertEquals("Huihui-Qwen3.5-9B-abliterated.Q4_K_M.gguf", spec.defaultFiles[0].name)
        assertFalse(spec.defaultFiles.any { it.name.contains("mmproj", ignoreCase = true) || it.name.contains("mtp", ignoreCase = true) })
        assertFalse(spec.modes.any { it.id == "vlm" })
        assertEquals("chat", spec.modes.first().id)
        assertFalse(spec.defaultEnableThinking)
    }

    @Test
    fun resolveInitialModelSpec_preservesSavedAndFallsBackSafely() {
        val initial = resolveInitialModelSpec(null, OPEN_MODEL_CATALOG)
        assertEquals("huihui_qwen35_9b_gguf", initial.id)

        val preserved = resolveInitialModelSpec("qwen38_27b_gguf", OPEN_MODEL_CATALOG)
        assertEquals("qwen38_27b_gguf", preserved.id)

        val fallback = resolveInitialModelSpec("deleted_custom_id", OPEN_MODEL_CATALOG)
        assertEquals("huihui_qwen35_9b_gguf", fallback.id)
    }

    @Test
    fun existingCatalogModels_remainIntact() {
        val expected = mapOf(
            "minimax_h3" to 29,
            "z_image_turbo" to 7,
            "qwen_image_21" to 7,
            "qwen38_27b_gguf" to 3,
            "qwen38_27b" to 18,
            "comfyui_studio" to 0
        )
        for ((id, fileCount) in expected) {
            val spec = OPEN_MODEL_CATALOG.firstOrNull { it.id == id }
            assertNotNull("Missing model $id", spec)
            assertEquals("Unexpected file count for $id", fileCount, spec!!.defaultFiles.size)
        }
    }

    @Test
    fun catalogStringsInJapaneseMode_doNotExposeChinese() {
        LanguageManager.setLanguage(AppLanguage.JA)
        for (spec in OPEN_MODEL_CATALOG) {
            assertEquals(JapaneseTranslations.translateEnToJa(spec.nameEn), spec.name)
            assertEquals(JapaneseTranslations.translateEnToJa(spec.shortTitleEn), spec.shortTitle)
            assertEquals(JapaneseTranslations.translateEnToJa(spec.badgeEn), spec.badge)
            assertEquals(JapaneseTranslations.translateEnToJa(spec.summaryEn), spec.summary)
            if (spec.summaryZh != spec.summaryEn) {
                assertNotEquals("Summary leaked Chinese for ${spec.id}", spec.summaryZh, spec.summary)
            }
            for (mode in spec.modes) {
                assertEquals(JapaneseTranslations.translateEnToJa(mode.titleEn), mode.title)
                assertEquals(JapaneseTranslations.translateEnToJa(mode.subtitleEn), mode.subtitle)
                if (mode.titleZh != mode.titleEn) {
                    assertNotEquals("Mode title leaked Chinese for ${spec.id}/${mode.id}", mode.titleZh, mode.title)
                }
                if (mode.subtitleZh != mode.subtitleEn) {
                    assertNotEquals("Mode subtitle leaked Chinese for ${spec.id}/${mode.id}", mode.subtitleZh, mode.subtitle)
                }
            }
        }
        assertTrue(JapaneseTranslations.JA_EXACT_MAP.values.none { it.isBlank() })
    }
}
