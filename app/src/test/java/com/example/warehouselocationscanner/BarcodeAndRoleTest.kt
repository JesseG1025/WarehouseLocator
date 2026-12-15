package com.example.warehouselocationscanner

import com.example.warehouselocationscanner.network.LoginResponse
import com.example.warehouselocationscanner.network.UserData
import com.example.warehouselocationscanner.utils.BarcodeParser
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Base64

/**
 * Unit tests verifying GS1-128 / Case UPC barcode normalization and admin role resolution.
 */
class BarcodeAndRoleTest {

    @Test
    fun normalizeItemBarcode_extractsGtin14FromRawGs1128() {
        // Standard GS1-128 with AI 01 + 14-digit GTIN + AI 10 lot + FNC1 (0x1D)
        val raw = "011001234567890210LOT99\u001D17261231"
        assertEquals("10012345678902", BarcodeParser.normalizeItemBarcode(raw))
    }

    @Test
    fun normalizeItemBarcode_stripsAimCodeIdAndControlChars() {
        // Zebra DataWedge with AIM Code ID "]C1" and trailing CRLF
        val raw = "]C10100012345678905\u001D21SERIAL123\r\n"
        assertEquals("00012345678905", BarcodeParser.normalizeItemBarcode(raw))
    }

    @Test
    fun normalizeItemBarcode_handlesParenthesizedGs1128() {
        val raw = "(01)10012345678902(10)ABC"
        assertEquals("10012345678902", BarcodeParser.normalizeItemBarcode(raw))
    }

    @Test
    fun normalizeItemBarcode_preservesStandardItemAndUpcCodes() {
        assertEquals("12345", BarcodeParser.normalizeItemBarcode("  12345\n"))
        assertEquals("012345678905", BarcodeParser.normalizeItemBarcode("012345678905"))
        assertNull(BarcodeParser.extractGs1Gtin14("012345678905"))
    }

    @Test
    fun loginResponse_resolvesNestedTopLevelAndJwtRoles() {
        val gson = Gson()

        // 1. Nested user.role
        val nested = LoginResponse(token = "abc", user = UserData(username = "jesse", role = "admin,ordertaker"))
        assertEquals("admin,ordertaker", nested.resolvedRole())

        // 2. Top-level role
        val topLevel = gson.fromJson("""{"token":"abc","role":"admin"}""", LoginResponse::class.java)
        assertEquals("admin", topLevel.resolvedRole())

        // 3. Top-level roles array
        val rolesArray = gson.fromJson("""{"token":"abc","roles":["picker","admin"]}""", LoginResponse::class.java)
        assertEquals("picker,admin", rolesArray.resolvedRole())

        // 4. Boolean is_admin flag
        val isAdminFlag = gson.fromJson("""{"token":"abc","is_admin":true}""", LoginResponse::class.java)
        assertEquals("admin", isAdminFlag.resolvedRole())

        // 5. Fallback to JWT payload claim when response body omits role fields
        val header = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"alg":"HS256"}""".toByteArray())
        val payload = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"sub":"jesse","role":"admin"}""".toByteArray())
        val jwtResp = LoginResponse(token = "$header.$payload.sig")
        assertEquals("admin", jwtResp.resolvedRole())
    }
}
