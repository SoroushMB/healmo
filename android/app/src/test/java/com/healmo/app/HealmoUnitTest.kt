package com.healmo.app

import com.healmo.app.data.CreateBookingRequest
import com.healmo.app.data.CustomizedOffer
import com.healmo.app.data.HealmoApiException
import com.healmo.app.data.HealmoJson
import com.healmo.app.data.HomeResponse
import com.healmo.app.data.OfflinePreviewStore
import com.healmo.app.data.RequestOtpResponse
import com.healmo.app.data.SubmitSurveyRequest
import com.healmo.app.data.VerifyOtpResponse
import com.healmo.app.rust.HealmoRustBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HealmoUnitTest {
    @Test
    fun bridgeHelpersFormatPersianAndOtp() {
        assertEquals("۱۴۰۵/۰۹/۱۲", HealmoRustBridge.toPersian("1405/09/12"))
        assertEquals("۲۸۰٬۰۰۰ تومان / نفر", HealmoRustBridge.formatTomanLabel(280000, " / نفر"))
        assertEquals("رایگان", HealmoRustBridge.formatTomanLabel(0))
        assertEquals("1234", HealmoRustBridge.normalizeOtp("۱۲-۳۴"))
        assertTrue(HealmoRustBridge.isEmailValid("arman@healmo.ir"))
        assertFalse(HealmoRustBridge.isEmailValid("not-an-email"))
    }

    @Test
    fun deserializesGoBackendAuthAndOfferPayloads() {
        val otpJson = """
            {
              "message": "کد تایید ارسال شد.",
              "email": "user@healmo.ir",
              "expires_in_seconds": 600,
              "delivery_mode": "outbox",
              "dev_otp": "4921",
              "email_subject": "کد ورود",
              "email_preview_html": "<html><body>4921</body></html>"
            }
        """.trimIndent()
        val otpResp = HealmoJson.decodeFromString(RequestOtpResponse.serializer(), otpJson)
        assertEquals("4921", otpResp.effectiveDevOtp)
        assertTrue(otpResp.effectivePreviewHtml.contains("4921"))

        val verifyJson = """
            {
              "token": "abc123token",
              "user": {
                "id": 2,
                "email": "user@healmo.ir",
                "full_name": "عضو جدید هیلمو",
                "city": "تهران، سعادت‌آباد",
                "onboarding_completed": false,
                "survey_completed": false,
                "preferred_sports": []
              },
              "is_new_user": true,
              "needs_survey": true,
              "message": "ورود تایید شد"
            }
        """.trimIndent()
        val verifyResp = HealmoJson.decodeFromString(VerifyOtpResponse.serializer(), verifyJson)
        assertEquals("abc123token", verifyResp.effectiveToken)
        assertTrue(verifyResp.needsSurvey)

        val offerJson = """
            {
              "id": "venue-1",
              "title": "۲۵٪ تخفیف رزرو مجموعه سعادت‌آباد",
              "subtitle": "سانس پدل",
              "description": "سانس پدل",
              "badge": "پیشنهاد طلایی",
              "badge_label": "پیشنهاد طلایی",
              "discount_percent": 25,
              "promo_code": "HLM-PADEL25",
              "sport": "پدل",
              "target_type": "venue",
              "target_id": 1,
              "target_name": "مجموعه سعادت‌آباد",
              "original_price_toman": 850000,
              "discounted_price_toman": 638000,
              "discounted_price_label": "۶۳۸٬۰۰۰ تومان / ساعت",
              "price_label": "۶۳۸٬۰۰۰ تومان / ساعت",
              "match_score": 94,
              "match_percent": 94
            }
        """.trimIndent()
        val offer = HealmoJson.decodeFromString(CustomizedOffer.serializer(), offerJson)
        assertEquals("venue-1", offer.id)
        assertEquals(94, offer.effectiveMatchPercent)
        assertEquals(1L, offer.effectiveVenueId)
    }

    @Test
    fun offlineStoreFullOtpSurveyBookingFlow() {
        val store = OfflinePreviewStore()
        val otp = store.requestOtp("test@healmo.ir")
        assertEquals(4, otp.effectiveDevOtp.length)

        val verify = store.verifyOtp("test@healmo.ir", otp.effectiveDevOtp)
        assertTrue(verify.needsSurvey)

        val surveyResp = store.submitSurvey(
            SubmitSurveyRequest(
                fullName = "سروش بابایی",
                city = "تهران، سعادت‌آباد",
                preferredSports = listOf("پدل"),
                favoriteSports = listOf("پدل"),
                goal = "ورزش گروهی و پیدا کردن هم‌تیمی",
                preferredTime = "عصرگاهی",
                levelLabel = "متوسط",
                skillLevel = "متوسط",
                weeklyFrequency = 3,
            ),
        )
        assertTrue(surveyResp.offers.isNotEmpty())
        assertTrue(surveyResp.user.surveyCompleted)

        val home: HomeResponse = store.getHome("تهران، سعادت‌آباد")
        assertEquals("سروش بابایی", home.user.fullName)
        assertTrue(home.featuredActivities.isNotEmpty())

        val booking = store.createBooking(
            CreateBookingRequest(
                venueId = 1L,
                slotLabel = "۱۶:۰۰ - ۱۷:۳۰",
                bookingDate = "۱۴۰۵/۰۹/۱۲",
                notes = "زمین ۱",
            ),
        )
        assertEquals("confirmed", booking.booking.status)

        var duplicateCaught = false
        try {
            store.createBooking(
                CreateBookingRequest(
                    venueId = 1L,
                    slotLabel = "۱۶:۰۰ - ۱۷:۳۰",
                    bookingDate = "۱۴۰۵/۰۹/۱۲",
                ),
            )
        } catch (e: HealmoApiException) {
            duplicateCaught = e.statusCode == 409
        }
        assertTrue(duplicateCaught)
    }
}
