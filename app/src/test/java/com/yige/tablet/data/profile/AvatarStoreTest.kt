package com.yige.tablet.data.profile

import org.junit.Assert.assertEquals
import org.junit.Test

class AvatarStoreTest {

    @Test
    fun initials_defaultsToLXWhenBlank() {
        assertEquals("LX", AvatarStore.initials(""))
        assertEquals("LX", AvatarStore.initials("   "))
    }

    @Test
    fun initials_chineseTakesFirstHanChar() {
        assertEquals("小", AvatarStore.initials("小明"))
        assertEquals("衣", AvatarStore.initials("衣格用户"))
    }

    @Test
    fun initials_latinTakesUpToTwoUppercaseLetters() {
        assertEquals("AL", AvatarStore.initials("alex"))
        assertEquals("A", AvatarStore.initials("a"))
        assertEquals("XI", AvatarStore.initials("xiao ming"))
        assertEquals("Y2", AvatarStore.initials("y2k"))
    }
}
