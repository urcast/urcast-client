package com.example.urcast

import com.example.urcast.viewmodel.ChangePasswordErrorMapper
import com.example.urcast.viewmodel.ChangePasswordField
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class ChangePasswordErrorMapperTest {

    private fun httpException(code: Int, body: String? = null): HttpException {
        val errorBody = body?.toResponseBody("application/json".toMediaType())
        return HttpException(Response.error<Any>(code, errorBody ?: "".toResponseBody(null)))
    }

    @Test
    fun wrongCurrentPasswordMapsToFriendlyCurrentFieldMessage() {
        val state = ChangePasswordErrorMapper.map(
            httpException(400, """{"detail":"Current password is incorrect"}""")
        )
        assertEquals("Current password is incorrect", state.errorMessage)
        assertEquals(ChangePasswordField.CURRENT, state.errorField)
    }

    @Test
    fun samePasswordMapsToNewFieldMessage() {
        val state = ChangePasswordErrorMapper.map(
            httpException(
                400,
                """{"detail":"New password must be different from the current password"}"""
            )
        )
        assertEquals(
            "New password must be different from the current password",
            state.errorMessage
        )
        assertEquals(ChangePasswordField.NEW, state.errorField)
    }

    @Test
    fun unauthorizedSignalsSessionExpiredAndHidesDetail() {
        val state = ChangePasswordErrorMapper.map(
            httpException(401, """{"detail":"Invalid or expired token"}""")
        )
        assertTrue(state.sessionExpired)
        assertNull(state.errorMessage)
    }

    @Test
    fun validationArrayWithLengthMessageMapsToFriendlyMessage() {
        val body = """
            {"detail":[{"loc":["body","new_password"],"msg":"String should have at least 8 characters","type":"string_too_short"}]}
        """.trimIndent()

        val state = ChangePasswordErrorMapper.map(httpException(422, body))
        assertEquals("New password must be at least 8 characters", state.errorMessage)
        assertEquals(ChangePasswordField.NEW, state.errorField)
        assertTrue(!state.errorMessage!!.contains("["))
    }

    @Test
    fun serverErrorMapsToGenericMessage() {
        val state = ChangePasswordErrorMapper.map(httpException(500))
        assertEquals("Something went wrong, try again", state.errorMessage)
        assertEquals(ChangePasswordField.NONE, state.errorField)
    }

    @Test
    fun missingBodyStillProducesGenericMessage() {
        val state = ChangePasswordErrorMapper.map(httpException(503))
        assertEquals("Something went wrong, try again", state.errorMessage)
    }
}
