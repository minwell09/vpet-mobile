package com.vpet.mobile

import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.BodyType
import com.vpet.mobile.model.CharacterConfig
import com.vpet.mobile.model.Gender
import com.vpet.mobile.model.HairStyle
import com.vpet.mobile.model.SkinTone
import org.junit.Assert.assertEquals
import org.junit.Test

class CharacterConfigTest {
    @Test
    fun spritesheetFileNameMatchesVperConvention() {
        val config = CharacterConfig(
            bodyType = BodyType.STANDARD,
            gender = Gender.FEMALE,
            hairStyle = HairStyle.LONG,
            skinTone = SkinTone.LIGHT,
            animType = AnimType.IDLE,
        )
        assertEquals("standard_female_long_light_idle.png", config.spritesheetFileName())
        assertEquals("standard_female_long_light_blink.png", config.spritesheetFileName(AnimType.BLINK))
        assertEquals("standard_female_long_light_happy.png", config.spritesheetFileName(AnimType.HAPPY))

        val maleTalk = CharacterConfig(
            bodyType = BodyType.STANDARD,
            gender = Gender.MALE,
            hairStyle = HairStyle.SHORT,
            skinTone = SkinTone.DARK,
            animType = AnimType.TALK,
        )
        assertEquals("standard_male_short_dark_talk.png", maleTalk.spritesheetFileName())
    }
}
