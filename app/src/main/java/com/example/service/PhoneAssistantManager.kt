package com.example.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.Settings
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

data class ContactEntry(
    val id: String,
    val name: String,
    val phoneNumber: String
)

data class PhoneCapabilitiesState(
    val hasContactsPermission: Boolean = false,
    val hasCallPermission: Boolean = false,
    val hasPhoneStatePermission: Boolean = false,
    val hasAnswerCallsPermission: Boolean = false,
    val isDefaultDialer: Boolean = false,
    val currentCallStateLabel: String = "Idle",
    val isRinging: Boolean = false,
    val isInCall: Boolean = false
)

class PhoneAssistantManager(private val context: Context) {

    fun inspectCapabilities(): PhoneCapabilitiesState {
        val contactsOk = isGranted(Manifest.permission.READ_CONTACTS)
        val callOk = isGranted(Manifest.permission.CALL_PHONE)
        val phoneStateOk = isGranted(Manifest.permission.READ_PHONE_STATE)
        val answerOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            isGranted(Manifest.permission.ANSWER_PHONE_CALLS)
        } else false

        val isDefaultDialer = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
            } else {
                val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
                telecom?.defaultDialerPackage == context.packageName
            }
        }.getOrDefault(false)

        val (label, ringing, inCall) = readCallState(phoneStateOk)

        return PhoneCapabilitiesState(
            hasContactsPermission = contactsOk,
            hasCallPermission = callOk,
            hasPhoneStatePermission = phoneStateOk,
            hasAnswerCallsPermission = answerOk,
            isDefaultDialer = isDefaultDialer,
            currentCallStateLabel = label,
            isRinging = ringing,
            isInCall = inCall
        )
    }

    @SuppressLint("MissingPermission")
    private fun readCallState(phoneStateOk: Boolean): Triple<String, Boolean, Boolean> {
        if (!phoneStateOk) return Triple("Permission needed to inspect call state", false, false)
        return try {
            val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            @Suppress("DEPRECATION")
            when (tm?.callState) {
                TelephonyManager.CALL_STATE_RINGING -> Triple("Incoming Call Ringing", true, false)
                TelephonyManager.CALL_STATE_OFFHOOK -> Triple("Active Call In Progress", false, true)
                TelephonyManager.CALL_STATE_IDLE -> Triple("Standby / Idle", false, false)
                else -> Triple("Standby", false, false)
            }
        } catch (_: Exception) {
            Triple("Unavailable on this device", false, false)
        }
    }

    fun searchContacts(query: String): List<ContactEntry> {
        if (!isGranted(Manifest.permission.READ_CONTACTS)) return emptyList()
        val results = mutableListOf<ContactEntry>()
        val seen = mutableSetOf<String>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone._ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val selection = if (query.isBlank()) null
        else "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
        val selectionArgs = if (query.isBlank()) null else arrayOf("%$query%", "%$query%")

        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone._ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext() && results.size < 40) {
                    val id = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else ""
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else "Unknown"
                    val num = if (numIdx >= 0) cursor.getString(numIdx).orEmpty().trim() else ""
                    val key = "${name.lowercase()}|${num.filter { it.isDigit() }}"
                    if (num.isNotBlank() && seen.add(key)) {
                        results.add(ContactEntry(id = id, name = name, phoneNumber = num))
                    }
                }
            }
        } catch (_: Exception) {
        }
        return results
    }

    fun resolvePickedContact(contactUri: Uri): ContactEntry? {
        return try {
            val phoneProjection = arrayOf(
                ContactsContract.CommonDataKinds.Phone._ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            val direct = runCatching {
                context.contentResolver.query(contactUri, phoneProjection, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                        val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                        val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone._ID)
                        val number = if (numIdx >= 0) cursor.getString(numIdx).orEmpty() else ""
                        if (number.isNotBlank()) {
                            ContactEntry(
                                id = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else "",
                                name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else "Contact",
                                phoneNumber = number
                            )
                        } else null
                    } else null
                }
            }.getOrNull()
            if (direct != null) return direct

            // Fallback when a ContactsContract.Contacts URI is returned
            if (!isGranted(Manifest.permission.READ_CONTACTS)) return null
            val contactId = context.contentResolver.query(
                contactUri,
                arrayOf(ContactsContract.Contacts._ID),
                null,
                null,
                null
            )?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: return null

            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                phoneProjection,
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                arrayOf(contactId),
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    ContactEntry(
                        id = cursor.getString(0).orEmpty(),
                        name = cursor.getString(1).orEmpty(),
                        phoneNumber = cursor.getString(2).orEmpty()
                    )
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    fun initiatePhoneCall(phoneNumber: String, preferDirectCall: Boolean): Result<String> {
        val sanitized = phoneNumber.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        if (sanitized.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter a valid phone number."))
        }
        return try {
            val uri = Uri.parse("tel:$sanitized")
            val useDirect = preferDirectCall && isGranted(Manifest.permission.CALL_PHONE)
            val intent = Intent(if (useDirect) Intent.ACTION_CALL else Intent.ACTION_DIAL, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            val mode = if (useDirect) "Placing direct call" else "Opening phone dialer"
            Result.success("$mode for $sanitized, Sir.")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @SuppressLint("MissingPermission")
    fun acceptRingingCall(): Result<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return Result.failure(UnsupportedOperationException("Android 8.0+ required for Telecom acceptRingingCall."))
        }
        if (!isGranted(Manifest.permission.ANSWER_PHONE_CALLS)) {
            return Result.failure(SecurityException("ANSWER_PHONE_CALLS permission required."))
        }
        return try {
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            @Suppress("DEPRECATION")
            telecom.acceptRingingCall()
            Result.success("Sent accept call signal via Android TelecomManager, Sir.")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @SuppressLint("MissingPermission")
    fun endActiveCall(): Result<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return Result.failure(UnsupportedOperationException("Android 9.0+ required for Telecom endCall."))
        }
        if (!isGranted(Manifest.permission.ANSWER_PHONE_CALLS)) {
            return Result.failure(SecurityException("ANSWER_PHONE_CALLS permission required."))
        }
        return try {
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            @Suppress("DEPRECATION")
            val ended = telecom.endCall()
            if (ended) Result.success("Ended active call via Android TelecomManager, Sir.")
            else Result.failure(IllegalStateException("No active call ended (OS or default dialer policy may restrict ending calls)."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openDefaultDialerSettings() {
        val intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun isGranted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }
}
