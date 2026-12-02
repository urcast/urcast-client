package com.example.urcast

import com.example.urcast.data.remote.ErrorKind
import com.example.urcast.data.remote.NetworkErrorMapper
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class NetworkErrorMapperTest {

    private fun httpException(code: Int, body: String? = null): HttpException {
        val errorBody = body?.toResponseBody("application/json".toMediaType())
        return HttpException(Response.error<Any>(code, errorBody ?: "".toResponseBody(null)))
    }

    @Test
    fun unknownHostMapsToNoConnection() {
        val error = NetworkErrorMapper.map(UnknownHostException("api.host"))
        assertEquals(ErrorKind.NO_CONNECTION, error.kind)
        assertTrue(error.message.contains("internet connection", ignoreCase = true))
    }

    @Test
    fun connectExceptionMapsToNoConnection() {
        val error = NetworkErrorMapper.map(ConnectException("Connection refused"))
        assertEquals(ErrorKind.NO_CONNECTION, error.kind)
    }

    @Test
    fun timeoutMapsToTimeout() {
        val error = NetworkErrorMapper.map(SocketTimeoutException("timeout"))
        assertEquals(ErrorKind.TIMEOUT, error.kind)
    }

    @Test
    fun genericIoMapsToServerUnavailable() {
        val error = NetworkErrorMapper.map(IOException("broken pipe"))
        assertEquals(ErrorKind.SERVER_UNAVAILABLE, error.kind)
    }

    @Test
    fun badGatewayMapsToUnavailableNotRawStatusCode() {
        val error = NetworkErrorMapper.map(httpException(502))
        assertEquals(ErrorKind.SERVER_UNAVAILABLE, error.kind)
        assertTrue(error.message.contains("unavailable", ignoreCase = true))
        assertTrue(error.technicalDetails!!.contains("502"))
    }

    @Test
    fun unauthorizedUsesServerDetailMessage() {
        val error = NetworkErrorMapper.map(
            httpException(401, """{"detail":"Invalid credentials"}""")
        )
        assertEquals(ErrorKind.UNAUTHORIZED, error.kind)
        assertEquals("Invalid credentials", error.message)
    }

    @Test
    fun validationReadsFastApiDetailArray() {
        val body = """
            {"detail":[{"loc":["body","email"],"msg":"invalid email","type":"value_error"}]}
        """.trimIndent()

        val error = NetworkErrorMapper.map(httpException(422, body))
        assertEquals(ErrorKind.VALIDATION, error.kind)
        assertEquals("invalid email", error.message)
    }

    @Test
    fun forbiddenAndNotFoundAreMapped() {
        assertEquals(ErrorKind.FORBIDDEN, NetworkErrorMapper.map(httpException(403)).kind)
        assertEquals(ErrorKind.NOT_FOUND, NetworkErrorMapper.map(httpException(404)).kind)
    }

    @Test
    fun serverErrorMapsToServerError() {
        assertEquals(ErrorKind.SERVER_ERROR, NetworkErrorMapper.map(httpException(500)).kind)
    }

    @Test
    fun unknownExceptionHasDetails() {
        val error = NetworkErrorMapper.map(IllegalStateException("boom"))
        assertEquals(ErrorKind.UNKNOWN, error.kind)
        assertNotNull(error.technicalDetails)
        assertTrue(error.technicalDetails!!.contains("boom"))
    }
}
