package com.example

import com.example.data.model.CampusConstants
import com.example.data.remote.FirebaseMiddleware
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun bannerKeysMapAllSevenCategories() {
        assertEquals("music", CampusConstants.bannerKeyForCategory("Music"))
        assertEquals("sports", CampusConstants.bannerKeyForCategory("Sports"))
        assertEquals("robotics", CampusConstants.bannerKeyForCategory("Robotics"))
        assertEquals("literary", CampusConstants.bannerKeyForCategory("Literary"))
        assertEquals("community", CampusConstants.bannerKeyForCategory("Community"))
        assertEquals("arts", CampusConstants.bannerKeyForCategory("Arts"))
        assertEquals("tech", CampusConstants.bannerKeyForCategory("Tech"))
    }

    @Test
    fun middlewareRecognizesBootstrapAdmin() {
        assertTrue(FirebaseMiddleware.isBootstrapAdminEmail("ds0617773@gmail.com"))
        assertTrue(FirebaseMiddleware.isBootstrapAdminEmail(" DS0617773@GMAIL.COM "))
        assertFalse(FirebaseMiddleware.isBootstrapAdminEmail("student@campus.edu"))
    }
}
