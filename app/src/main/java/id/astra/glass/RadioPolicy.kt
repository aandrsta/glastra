package com.dimsseung.glasstra

import android.telephony.TelephonyDisplayInfo.*
import android.telephony.TelephonyManager.*

fun radioLabel(type:Int, override:Int=0, lte:Boolean=false):String? = when(type) {
    NETWORK_TYPE_GPRS,NETWORK_TYPE_GSM,NETWORK_TYPE_CDMA,NETWORK_TYPE_1xRTT -> "2G"
    NETWORK_TYPE_EDGE -> "E"
    NETWORK_TYPE_UMTS,NETWORK_TYPE_EVDO_0,NETWORK_TYPE_EVDO_A,NETWORK_TYPE_EVDO_B,
    NETWORK_TYPE_EHRPD,NETWORK_TYPE_TD_SCDMA -> "3G"
    NETWORK_TYPE_HSDPA,NETWORK_TYPE_HSUPA,NETWORK_TYPE_HSPA -> "H"
    NETWORK_TYPE_HSPAP -> "H+"
    NETWORK_TYPE_LTE -> when(override) {
        OVERRIDE_NETWORK_TYPE_LTE_CA,OVERRIDE_NETWORK_TYPE_LTE_ADVANCED_PRO -> "4G+"
        OVERRIDE_NETWORK_TYPE_NR_NSA,OVERRIDE_NETWORK_TYPE_NR_ADVANCED -> "5G"
        else -> if(lte) "LTE" else "4G"
    }
    NETWORK_TYPE_NR -> "5G"
    else -> null
}

fun Radio.label(lte:Boolean=false):String? =
    if(mobile && wifi==null && !airplane && !unavailable) radioLabel(type,override,lte) else null
