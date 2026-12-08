package com.murmur.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CommentValidatorTest {

    @Test
    fun emptyAndBlankAreRejected() {
        assertEquals(CommentValidator.Result.Empty, CommentValidator.validate("", 500))
        assertEquals(CommentValidator.Result.Empty, CommentValidator.validate("  \n\t ", 500))
    }

    @Test
    fun contentIsTrimmed() {
        assertEquals(CommentValidator.Result.Valid("hola"), CommentValidator.validate("  hola \n", 500))
    }

    @Test
    fun contentIsCappedToMaxLength() {
        assertEquals(CommentValidator.Result.Valid("abc"), CommentValidator.validate("abcdef", 3))
    }
}
