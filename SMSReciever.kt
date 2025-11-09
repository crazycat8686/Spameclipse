package com.example.spameclipse

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.telephony.SmsMessage
import android.util.Log

class SMSReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == "android.provider.Telephony.SMS_RECEIVED") {
            val bundle: Bundle? = intent.extras
            try {
                if (bundle != null) {
                    val pdus = bundle["pdus"] as Array<*>
                    for (pdu in pdus) {
                        val sms = SmsMessage.createFromPdu(pdu as ByteArray)
                        val sender = sms.displayOriginatingAddress
                        val message = sms.displayMessageBody

                        Log.d("SMSReceiver", "From: $sender, Message: $message")

                        // TODO: send this SMS data to Gemini API later
                    }
                }
            } catch (e: Exception) {
                Log.e("SMSReceiver", "Exception: ${e.message}")
            }
        }
    }
}
