package com.fitviet.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EquipmentProfilesTest {

    @Test
    fun `bars and park allows bars, a bench and bodyweight only`() {
        listOf("Không thiết bị", "Xà đơn", "Xà kép", "Thanh đòn cố định", "Ghế", "Ghế/bục", "Bục/ghế").forEach {
            assertTrue(it, EquipmentProfiles.allows(EquipmentProfiles.BAR_PARK, it))
        }
        listOf("Tạ đòn", "Tạ đơn", "Máy tập", "Máy cáp", "Tạ đòn + giá đỡ", "Máy Smith", "Thanh EZ", "Dây kháng lực").forEach {
            assertFalse(it, EquipmentProfiles.allows(EquipmentProfiles.BAR_PARK, it))
        }
    }

    @Test
    fun `stricter keeps the narrower profile, and home with park narrows to bodyweight`() {
        assertNull(EquipmentProfiles.stricter(null, null))
        assertEquals(EquipmentProfiles.BAR_PARK, EquipmentProfiles.stricter(null, EquipmentProfiles.BAR_PARK))
        assertEquals(EquipmentProfiles.BAR_PARK, EquipmentProfiles.stricter(EquipmentProfiles.BAR_PARK, null))
        assertEquals(EquipmentProfiles.BAR_PARK, EquipmentProfiles.stricter(EquipmentProfiles.BAR_PARK, EquipmentProfiles.BAR_PARK))
        assertEquals(EquipmentProfiles.NO_EQUIPMENT, EquipmentProfiles.stricter(EquipmentProfiles.BAR_PARK, EquipmentProfiles.NO_EQUIPMENT))
        assertEquals(EquipmentProfiles.NO_EQUIPMENT, EquipmentProfiles.stricter(EquipmentProfiles.HOME_DUMBBELLS, EquipmentProfiles.BAR_PARK))
        assertEquals(EquipmentProfiles.NO_EQUIPMENT, EquipmentProfiles.stricter(EquipmentProfiles.BAR_PARK, EquipmentProfiles.HOME_DUMBBELLS))
        assertEquals(EquipmentProfiles.HOME_DUMBBELLS, EquipmentProfiles.stricter("SOMETHING_NEW", EquipmentProfiles.HOME_DUMBBELLS))
    }

    @Test
    fun `a park user tapping a gym program keeps the park profile`() {
        assertEquals(EquipmentProfiles.BAR_PARK, ProgramPresets.stricterProfile(null, EquipmentProfiles.BAR_PARK))
    }

    @Test
    fun `only the bars are signature equipment, and only for the park profile`() {
        assertTrue(EquipmentProfiles.isSignature(EquipmentProfiles.BAR_PARK, "Xà đơn"))
        assertTrue(EquipmentProfiles.isSignature(EquipmentProfiles.BAR_PARK, "Xà kép"))
        assertTrue(EquipmentProfiles.isSignature(EquipmentProfiles.BAR_PARK, "Thanh đòn cố định"))
        assertFalse(EquipmentProfiles.isSignature(EquipmentProfiles.BAR_PARK, "Không thiết bị"))
        assertFalse(EquipmentProfiles.isSignature(null, "Xà đơn"))
        assertFalse(EquipmentProfiles.isSignature(EquipmentProfiles.HOME_DUMBBELLS, "Tạ đơn"))
    }
}
