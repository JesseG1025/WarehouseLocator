package com.example.warehouselocationscanner.ui.diagnostics

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.warehouselocationscanner.BuildConfig
import com.example.warehouselocationscanner.R
import com.example.warehouselocationscanner.network.RetrofitClient
import com.example.warehouselocationscanner.ui.ScanConsumer
import com.example.warehouselocationscanner.utils.BarcodeParser
import com.example.warehouselocationscanner.utils.SharedPrefsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Diagnostic Fragment providing real-time DataWedge barcode payload breakdown,
 * RF Wi-Fi signal quality, and backend Advantage Database Server (ADS) latency checks.
 * Accessible exclusively by authenticated admin accounts.
 */
class DiagnosticFragment : Fragment(), ScanConsumer {

    private lateinit var tvDiagRaw: TextView
    private lateinit var tvDiagLength: TextView
    private lateinit var tvDiagHex: TextView
    private lateinit var tvDiagGs1: TextView
    private lateinit var tvDiagPadded: TextView

    private lateinit var tvDiagWifiSsid: TextView
    private lateinit var tvDiagWifiRssi: TextView
    private lateinit var tvDiagServerHost: TextView
    private lateinit var btnDiagPing: Button
    private lateinit var tvDiagPingResult: TextView

    private lateinit var tvDiagDevice: TextView
    private lateinit var tvDiagUser: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_diagnostics, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvDiagRaw = view.findViewById(R.id.tvDiagRaw)
        tvDiagLength = view.findViewById(R.id.tvDiagLength)
        tvDiagHex = view.findViewById(R.id.tvDiagHex)
        tvDiagGs1 = view.findViewById(R.id.tvDiagGs1)
        tvDiagPadded = view.findViewById(R.id.tvDiagPadded)

        tvDiagWifiSsid = view.findViewById(R.id.tvDiagWifiSsid)
        tvDiagWifiRssi = view.findViewById(R.id.tvDiagWifiRssi)
        tvDiagServerHost = view.findViewById(R.id.tvDiagServerHost)
        btnDiagPing = view.findViewById(R.id.btnDiagPing)
        tvDiagPingResult = view.findViewById(R.id.tvDiagPingResult)

        tvDiagDevice = view.findViewById(R.id.tvDiagDevice)
        tvDiagUser = view.findViewById(R.id.tvDiagUser)

        // Populate static server endpoint and device specs
        tvDiagServerHost.text = getString(R.string.diag_server_endpoint, "${BuildConfig.SERVER_IP}:5000")
        tvDiagDevice.text = getString(R.string.diag_device_model, "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})")

        // Populate user and role from preferences and intent
        val prefs = SharedPrefsManager(requireContext())
        val userSig = activity?.intent?.getStringExtra("USER_SIGNATURE") ?: "Unknown"
        val role = prefs.getUserRole() ?: "N/A"
        tvDiagUser.text = getString(R.string.diag_user_role, userSig, role)

        btnDiagPing.setOnClickListener {
            executeDatabasePing()
        }

        refreshNetworkDiagnostics()
    }

    override fun onResume() {
        super.onResume()
        refreshNetworkDiagnostics()
    }

    /**
     * Implements ScanConsumer: whenever DataWedge scans a barcode while this tab is active,
     * inspects and formats the payload without submitting any database changes.
     */
    override fun onScan(barcode: String) {
        val cleanBarcode = barcode.trim()

        // 1. Raw Value and character length
        tvDiagRaw.text = getString(R.string.diag_raw_value, cleanBarcode)
        tvDiagLength.text = getString(R.string.diag_length, cleanBarcode.length)

        // 2. Hex Byte representation (helps spot non-printable escape or control chars)
        val hexString = cleanBarcode.toByteArray(Charsets.UTF_8).joinToString(" ") { byte ->
            "%02X".format(byte)
        }
        tvDiagHex.text = getString(R.string.diag_hex, hexString)

        // 3. GS1-128 Case UPC extraction preview (matching the normalized app/backend algorithm)
        val gs1Parsed = BarcodeParser.extractGs1Gtin14(barcode) ?: "N/A (Not GS1-128)"
        tvDiagGs1.text = getString(R.string.diag_parsed_gs1, gs1Parsed)

        // 4. entrée 8-character numeric padding preview
        val padded = if (cleanBarcode.all { it.isDigit() } && cleanBarcode.length < 8) {
            cleanBarcode.padStart(8, ' ')
        } else {
            cleanBarcode
        }
        tvDiagPadded.text = getString(R.string.diag_padded_8, "\"$padded\"")
    }

    /**
     * Inspects active Wi-Fi connection parameters (SSID, RSSI dBm) to diagnose dead zones.
     */
    private fun refreshNetworkDiagnostics() {
        val context = context ?: return
        try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val connectionInfo = wifiManager?.connectionInfo

            if (connectionInfo != null && connectionInfo.networkId != -1) {
                val ssid = connectionInfo.ssid.removePrefix("\"").removeSuffix("\"")
                val rssi = connectionInfo.rssi
                val signalQuality = when {
                    rssi >= -60 -> "Excellent"
                    rssi >= -70 -> "Good"
                    rssi >= -80 -> "Fair"
                    else -> "Weak / Roaming"
                }

                tvDiagWifiSsid.text = getString(R.string.diag_wifi_ssid, ssid)
                tvDiagWifiRssi.text = getString(R.string.diag_wifi_rssi, rssi.toString(), signalQuality)
            } else {
                tvDiagWifiSsid.text = getString(R.string.diag_wifi_ssid, "Not Connected")
                tvDiagWifiRssi.text = getString(R.string.diag_wifi_rssi, "N/A", "Offline")
            }
        } catch (e: Exception) {
            tvDiagWifiSsid.text = getString(R.string.diag_wifi_ssid, "Unavailable")
            tvDiagWifiRssi.text = getString(R.string.diag_wifi_rssi, "N/A", e.localizedMessage ?: "Error")
        }
    }

    /**
     * Calls the /api/wms/ping endpoint to measure round-trip HTTP time and ADS ODBC readiness.
     */
    private fun executeDatabasePing() {
        btnDiagPing.isEnabled = false
        tvDiagPingResult.text = getString(R.string.diag_pinging)

        lifecycleScope.launch(Dispatchers.IO) {
            val startTime = System.currentTimeMillis()
            try {
                val apiService = RetrofitClient.getApiService(requireContext())
                val response = apiService.pingDb()
                val durationMs = System.currentTimeMillis() - startTime

                withContext(Dispatchers.Main) {
                    btnDiagPing.isEnabled = true
                    if (response.isSuccessful && response.body() != null) {
                        val bodyJson = response.body().toString()
                        tvDiagPingResult.text = getString(R.string.diag_ping_result, "Connected ($bodyJson)", durationMs)
                    } else {
                        tvDiagPingResult.text = "Ping Failed: HTTP ${response.code()} (${durationMs} ms)"
                    }
                }
            } catch (e: Exception) {
                val durationMs = System.currentTimeMillis() - startTime
                withContext(Dispatchers.Main) {
                    btnDiagPing.isEnabled = true
                    tvDiagPingResult.text = "Ping Error: ${e.localizedMessage} (${durationMs} ms)"
                }
            }
        }
    }
}
