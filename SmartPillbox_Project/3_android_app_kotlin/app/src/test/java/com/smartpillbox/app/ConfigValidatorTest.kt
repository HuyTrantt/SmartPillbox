package com.smartpillbox.app

import com.smartpillbox.app.model.ConfigValidator
import com.smartpillbox.app.model.PillboxConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigValidatorTest {
    @Test fun defaultConfigIsValid() {
        assertNull(ConfigValidator.validate(PillboxConfig()))
    }

    // SW06
    @Test fun secondScheduleCanBeDisabled() {
        assertNull(ConfigValidator.validate(PillboxConfig(schedule2 = "--:--")))
    }

    // SW07
    @Test fun timeoutOutsideRangeIsRejected() {
        assertNotNull(ConfigValidator.validate(PillboxConfig(missedTimeoutMin = 0)))
        assertNotNull(ConfigValidator.validate(PillboxConfig(missedTimeoutMin = 181)))
        assertNull(ConfigValidator.validate(PillboxConfig(missedTimeoutMin = 1)))
        assertNull(ConfigValidator.validate(PillboxConfig(missedTimeoutMin = 180)))
    }

    @Test fun clampTimeoutKeepsRange() {
        assertEquals(1, ConfigValidator.clampTimeout(-5))
        assertEquals(180, ConfigValidator.clampTimeout(999))
        assertEquals(30, ConfigValidator.clampTimeout(30))
    }

    @Test fun scheduleFormat() {
        assertTrue(ConfigValidator.isValidSchedule("08:00"))
        assertTrue(ConfigValidator.isValidSchedule("23:59"))
        assertTrue(ConfigValidator.isValidSchedule("--:--"))
        assertFalse(ConfigValidator.isValidSchedule("24:00"))
        assertFalse(ConfigValidator.isValidSchedule("8:00"))
        assertFalse(ConfigValidator.isValidSchedule("08:60"))
        assertFalse(ConfigValidator.isValidSchedule(""))
    }

    @Test fun invalidConfirmModeIsRejected() {
        assertNotNull(ConfigValidator.validate(PillboxConfig(confirmMode = 2)))
    }
}
