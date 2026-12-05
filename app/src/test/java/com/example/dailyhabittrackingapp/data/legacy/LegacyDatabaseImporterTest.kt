package com.example.dailyhabittrackingapp.data.legacy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LegacyDatabaseImporterTest {
    @Test
    fun legacyHabitDateIsNormalizedForTheNewEditor() {
        assertEquals("2026-09-01", LegacyDatabaseImporter.normalizeHabitDateForTest("2026/09/01"))
        assertEquals("2026-09-01", LegacyDatabaseImporter.normalizeHabitDateForTest("2026-09-01"))
        assertEquals("", LegacyDatabaseImporter.normalizeHabitDateForTest("  "))
    }

    @Test
    fun validSnapshotPassesAssociationValidation() {
        LegacyDatabaseImporter.validateSnapshotForTest(
            LegacySnapshot(
                users = listOf(LegacyUser(1, "alice", "secret")),
                habits = listOf(LegacyHabit(7, 1, "阅读", "每天十页", null, "2026/09/01", "20:00")),
                checkIns = listOf(LegacyCheckIn(9, 1, 7, "2026-09-15"))
            )
        )
    }

    @Test
    fun orphanHabitIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            LegacyDatabaseImporter.validateSnapshotForTest(
                LegacySnapshot(
                    users = listOf(LegacyUser(1, "alice", "secret")),
                    habits = listOf(LegacyHabit(7, 99, "阅读", "", null, "", "")),
                    checkIns = emptyList()
                )
            )
        }
    }

    @Test
    fun invalidCheckInDateIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            LegacyDatabaseImporter.validateSnapshotForTest(
                LegacySnapshot(
                    users = listOf(LegacyUser(1, "alice", "secret")),
                    habits = listOf(LegacyHabit(7, 1, "阅读", "", null, "", "")),
                    checkIns = listOf(LegacyCheckIn(9, 1, 7, "not-a-date"))
                )
            )
        }
    }

    @Test
    fun checkInFromAnotherUserIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            LegacyDatabaseImporter.validateSnapshotForTest(
                LegacySnapshot(
                    users = listOf(
                        LegacyUser(1, "alice", "secret"),
                        LegacyUser(2, "bob", "secret")
                    ),
                    habits = listOf(LegacyHabit(7, 1, "阅读", "", null, "", "")),
                    checkIns = listOf(LegacyCheckIn(9, 2, 7, "2026-09-15"))
                )
            )
        }
    }
}
