package com.fallow.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FallowBackupTest {
    @Test
    fun roundTripPreservesFastsMoodsNotesDryIntervalsWeightsAndPrefs() {
        val payload = BackupPayload(
            version = 1,
            exportedAt = 1_750_000_000_000L,
            fasts = listOf(
                BackupFast(
                    startedAt = 1_700_000_000_000L,
                    endedAt = 1_700_064_800_000L,
                    goalMillis = 18 * FastPresets.HOUR,
                    mood = FastMood.Great,
                    note = "Felt sharp.\n\"Electrolytes\" helped!",
                    dry = listOf(DryInterval(1_700_010_000_000L, 1_700_030_000_000L)),
                ),
                BackupFast(
                    startedAt = 1_749_990_000_000L,
                    endedAt = null,
                    goalMillis = 24 * FastPresets.HOUR,
                    mood = null,
                    note = null,
                    dry = listOf(DryInterval(1_749_995_000_000L, null)),
                ),
            ),
            weights = listOf(
                BackupWeight(1_700_000_000_000L, 74_200),
                BackupWeight(1_700_086_400_000L, 73_600),
            ),
            prefs = BackupPrefs(
                unit = WeightUnit.Imperial,
                theme = ThemeMode.Dark,
                palette = ColorPalette.Editorial,
                clockStyle = ClockStyle.Ring,
                fastGoalMillis = 44 * FastPresets.HOUR,
                weightGoalGrams = 70_000,
                hypercarnivore = HypercarnivoreConfig(
                    enabled = true,
                    schedule = HypercarnivoreSchedule.TwoPerWeek,
                    startedAt = 1_749_000_000_000L,
                    targetWeeks = 8,
                ),
            ),
            carnivoreDays = listOf(
                CarnivoreCheckIn("2027-01-01", true),
                CarnivoreCheckIn("2027-01-02", false),
            ),
        )

        val encoded = FallowBackup.encode(payload)
        val decoded = FallowBackup.decode(encoded)
        assertNotNull(decoded)
        assertEquals(payload, decoded)
    }

    @Test
    fun decodeLegacyV1BackupWithoutHypercarnivoreDefaultsCleanly() {
        val legacyJson = """
            {
              "app": "fallow",
              "version": 1,
              "exportedAt": 1750000000000,
              "prefs": {
                "unit": "Metric",
                "theme": "System",
                "palette": "Editorial",
                "clockStyle": "Ring",
                "fastGoalMillis": 57600000,
                "weightGoalGrams": 0
              },
              "fasts": [],
              "weights": []
            }
        """.trimIndent()
        val decoded = FallowBackup.decode(legacyJson)
        assertNotNull(decoded)
        assertEquals(HypercarnivoreConfig(), decoded!!.prefs!!.hypercarnivore)
        assertEquals(emptyList<CarnivoreCheckIn>(), decoded.carnivoreDays)
    }

    @Test
    fun decodeRejectsInvalidOrForeignJson() {
        assertNull(FallowBackup.decode("not json"))
        assertNull(FallowBackup.decode("{}"))
        assertNull(FallowBackup.decode("{\"app\":\"other\",\"version\":1}"))
    }
}
