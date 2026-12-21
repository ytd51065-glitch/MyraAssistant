package com.myra.assistant

import android.telecom.Call
import android.telecom.CallScreeningService

class MyraCallScreeningService : CallScreeningService() {
    // Skeleton: allows every call. Add your blocking rules here.
    override fun onScreenCall(callDetails: Call.Details) {
        respondToCall(callDetails, CallResponse.Builder().build())
    }
}
