package com.phonerental.app.ui.screens.listing

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

/**
 * Singleton state holder for the Phone Listing & Hardware Inspection Flow.
 * Preserves all 17 hardware diagnostic answers, detected issues,
 * and invoice/IMEI proof fields across forward and backward screen navigation.
 */
object DeviceDiagnosticsStateHolder {
    // 17 Hardware Diagnostics MCQ Answers
    var isWifiWorking by mutableStateOf("")
    var isBatteryFaulty by mutableStateOf("")
    var isSpeakerWorking by mutableStateOf("")
    var isPowerButtonPresent by mutableStateOf("")
    var isPowerButtonWorking by mutableStateOf("")
    var areVolumeButtonsWorking by mutableStateOf("")
    var isChargingPortWorking by mutableStateOf("")
    var isMicrophoneWorking by mutableStateOf("")
    var isVibratorWorking by mutableStateOf("")
    var canReceiveCalls by mutableStateOf("")
    var isTouchWorking by mutableStateOf("")
    var isScreenOriginal by mutableStateOf("")
    var areCamerasWorking by mutableStateOf("")
    var scratchesCondition by mutableStateOf("")
    var waterDamage by mutableStateOf("")
    var screenReplaced by mutableStateOf("")
    var batteryHealth by mutableStateOf("")

    // List of detected issues (hardware faults)
    var currentIssues: List<String> by mutableStateOf(emptyList())

    // Invoice & IMEI Proof State
    var imeiNumber by mutableStateOf("")
    var hasPackagingBox by mutableStateOf<Boolean?>(null)
    var hasOriginalCharger by mutableStateOf<Boolean?>(null)
    var selectedDurationMonths by mutableIntStateOf(5)
    var selectedInvoicePdfName by mutableStateOf<String?>(null)
    var capturedInvoiceFile by mutableStateOf<File?>(null)
    var declaredPurchaseDate by mutableStateOf("")
    var declaredPurchasePrice by mutableStateOf("")
    var hasCapturedPhoto by mutableStateOf(false)
    var capturedPhotoFile by mutableStateOf<File?>(null)
    var agreementAccepted by mutableStateOf(true)

    fun reset() {
        isWifiWorking = ""
        isBatteryFaulty = ""
        isSpeakerWorking = ""
        isPowerButtonPresent = ""
        isPowerButtonWorking = ""
        areVolumeButtonsWorking = ""
        isChargingPortWorking = ""
        isMicrophoneWorking = ""
        isVibratorWorking = ""
        canReceiveCalls = ""
        isTouchWorking = ""
        isScreenOriginal = ""
        areCamerasWorking = ""
        scratchesCondition = ""
        waterDamage = ""
        screenReplaced = ""
        batteryHealth = ""

        currentIssues = emptyList()

        imeiNumber = ""
        hasPackagingBox = null
        hasOriginalCharger = null
        selectedDurationMonths = 5
        selectedInvoicePdfName = null
        capturedInvoiceFile = null
        declaredPurchaseDate = ""
        declaredPurchasePrice = ""
        hasCapturedPhoto = false
        capturedPhotoFile = null
        agreementAccepted = true
    }
}

