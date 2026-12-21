package com.example.mindmate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidatorsTest {

    @Test
    fun validateEmail_rejectsEmptyAndMalformedAddresses() {
        assertEquals("Email is required", Validators.validateEmail(""))
        assertEquals("Email address is required", Validators.validateEmail("   ", "Email address is required"))
        assertNotNull(Validators.validateEmail("plainaddress"))
        assertNotNull(Validators.validateEmail("user@"))
        assertNotNull(Validators.validateEmail("user@domain"))
        assertNotNull(Validators.validateEmail("@domain.com"))
    }

    @Test
    fun validateEmail_acceptsValidAddressesWithWhitespace() {
        assertNull(Validators.validateEmail("student@university.edu"))
        assertNull(Validators.validateEmail("  alice.smith+1@example.co.uk  "))
    }

    @Test
    fun validatePassword_enforcesRequiredAndMinLength() {
        assertEquals("Password is required", Validators.validatePassword(""))
        assertEquals("Password must be at least 6 characters", Validators.validatePassword("12345"))
        assertNull(Validators.validatePassword("123456"))
        assertNull(Validators.validatePassword("strongPass99"))
    }

    @Test
    fun validateConfirmPassword_enforcesNonEmptyAndMatch() {
        assertEquals("Please confirm your password", Validators.validateConfirmPassword("secret1", ""))
        assertEquals("Passwords do not match", Validators.validateConfirmPassword("secret1", "secret2"))
        assertNull(Validators.validateConfirmPassword("secret1", "secret1"))
    }

    @Test
    fun validateFullName_checksRequiredAndMinLengthAfterTrim() {
        assertEquals("Full Name is required", Validators.validateFullName(""))
        assertEquals("Full Name is required", Validators.validateFullName("   "))
        assertEquals("Full Name must be at least 3 characters", Validators.validateFullName("Al"))
        assertEquals("Full Name must be at least 3 characters", Validators.validateFullName("  Al  "))
        assertEquals(
            "Name must be at least 3 characters",
            Validators.validateFullName("", required = false, tooShortMessage = "Name must be at least 3 characters")
        )
        assertNull(Validators.validateFullName("Ali"))
        assertNull(Validators.validateFullName("Amir Nabil"))
    }

    @Test
    fun validateSubjectName_rejectsBlankAndAcceptsValid() {
        assertEquals("Enter the subject name", Validators.validateSubjectName(""))
        assertEquals("Enter the subject name", Validators.validateSubjectName("   "))
        assertNull(Validators.validateSubjectName("Algorithms"))
    }

    @Test
    fun validateStudyGoal_validatesZeroToHundredRange() {
        assertNotNull(Validators.validateStudyGoal(""))
        assertNotNull(Validators.validateStudyGoal("abc"))
        assertNotNull(Validators.validateStudyGoal("-1"))
        assertNotNull(Validators.validateStudyGoal("101"))
        assertNull(Validators.validateStudyGoal("0"))
        assertNull(Validators.validateStudyGoal("100"))
        assertNull(Validators.validateStudyGoal(" 75 "))
    }

    @Test
    fun validateTaskTitle_rejectsBlankAndAcceptsValid() {
        assertEquals("Enter task title", Validators.validateTaskTitle(""))
        assertEquals("Title cannot be empty", Validators.validateTaskTitle("   ", "Title cannot be empty"))
        assertNull(Validators.validateTaskTitle("Read Chapter 3"))
    }

    @Test
    fun validateTimeRange_rejectsInvalidEqualReversedOrTooLongRanges() {
        assertNotNull(Validators.validateTimeRange(0L, 1_000L))
        assertNotNull(Validators.validateTimeRange(1_000L, 0L))
        assertNotNull(Validators.validateTimeRange(5_000L, 5_000L))
        assertNotNull(Validators.validateTimeRange(5_000L, 4_000L))
        assertNotNull(Validators.validateTimeRange(1_000L, 1_000L + 13L * 60L * 60L * 1000L))
        assertNull(Validators.validateTimeRange(1_000L, 3_601_000L))
    }
}
