package com.example.warehouselocationscanner.utils

/**
 * Normalizes raw barcode payloads delivered by Zebra DataWedge (especially GS1-128 / UPC-128
 * case barcodes) so they can be safely sent over HTTP and matched against ARINVT01.
 */
object BarcodeParser {

    // Matches leading 3-character AIM symbology identifiers such as "]C1" (GS1-128), "]E0" (EAN/UPC), "]I1" (ITF-14).
    private val AIM_PREFIX_REGEX = Regex("^\\][A-Za-z][0-9]")

    // Matches non-printable ASCII control characters (0x00-0x1F, 0x7F), including FNC1/GS (0x1D), CR, and LF.
    private val CONTROL_CHARS_REGEX = Regex("[\\u0000-\\u001F\\u007F]")

    // Matches human-readable GS1-128 AI (01) followed by a 14-digit GTIN.
    private val GS1_PAREN_REGEX = Regex("^\\(01\\)(\\d{14}).*")

    // Matches raw GS1-128 AI 01 followed by a 14-digit GTIN (with optional trailing AIs like lot/date/weight).
    private val GS1_RAW_REGEX = Regex("^01(\\d{14}).*")

    /**
     * Strips leading AIM symbology prefixes (e.g. "]C1"), non-printable control characters
     * (such as FNC1 / Group Separator 0x1D), and surrounding whitespace.
     */
    fun stripControlAndPrefix(raw: String): String {
        return raw
            .replace(CONTROL_CHARS_REGEX, "")
            .trim()
            .replace(AIM_PREFIX_REGEX, "")
            .trim()
    }

    /**
     * Extracts the 14-digit GTIN-14 case UPC if the barcode is a GS1-128 (UPC-128) scan
     * starting with Application Identifier "01" or "(01)". Returns null otherwise.
     */
    fun extractGs1Gtin14(raw: String): String? {
        val cleaned = stripControlAndPrefix(raw)
        GS1_PAREN_REGEX.matchEntire(cleaned)?.let { return it.groupValues[1] }
        GS1_RAW_REGEX.matchEntire(cleaned)?.let { return it.groupValues[1] }
        return null
    }

    /**
     * Normalizes an item barcode for API requests:
     * 1. Removes AIM prefixes and control characters (e.g. 0x1D FNC1 separators) that break URL paths or DB queries.
     * 2. If the barcode is a GS1-128 case barcode, extracts its 14-digit GTIN-14.
     * 3. Otherwise returns the cleaned barcode string as-is.
     */
    fun normalizeItemBarcode(raw: String): String {
        val cleaned = stripControlAndPrefix(raw)
        return extractGs1Gtin14(cleaned) ?: cleaned
    }

    /**
     * Cleans a location barcode without applying GS1-128 item extraction.
     */
    fun normalizeLocationBarcode(raw: String): String {
        return stripControlAndPrefix(raw)
    }
}
