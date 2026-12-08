package com.ojhdtapp.parabox.core.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.widget.Toast
import com.ojhdtapp.parabox.domain.service.entity_extraction.EntityMetadata

object EntityActionHelper {

    suspend fun openUrl(context: Context, url: String) {
        BrowserUtil.launchURL(context, url)
    }

    fun shareText(context: Context, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivitySafely(context, Intent.createChooser(intent, null), "无法打开分享")
    }

    fun dialPhone(context: Context, phoneNumber: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phoneNumber)}"))
        startActivitySafely(context, intent, "未找到拨号应用")
    }

    fun sendSms(context: Context, phoneNumber: String) {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phoneNumber)}"))
        startActivitySafely(context, intent, "未找到短信应用")
    }

    fun insertContactPhone(context: Context, phoneNumber: String) {
        val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
            type = ContactsContract.RawContacts.CONTENT_TYPE
            putExtra(ContactsContract.Intents.Insert.PHONE, phoneNumber)
        }
        startActivitySafely(context, intent, "未找到通讯录应用")
    }

    fun insertContactName(context: Context, name: String) {
        val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
            type = ContactsContract.RawContacts.CONTENT_TYPE
            putExtra(ContactsContract.Intents.Insert.NAME, name)
        }
        startActivitySafely(context, intent, "未找到通讯录应用")
    }

    fun addCalendarEvent(
        context: Context,
        dateTime: EntityMetadata.DateTime,
        messageText: String,
    ) {
        val title = messageText.trim().replace(Regex("\\s+"), " ").take(48)
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, dateTime.startEpochMillis)
            dateTime.endEpochMillis?.let { end ->
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
            }
            putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, dateTime.isAllDay)
            if (title.isNotBlank()) {
                putExtra(CalendarContract.Events.TITLE, title)
            }
            if (messageText.isNotBlank()) {
                putExtra(CalendarContract.Events.DESCRIPTION, messageText)
            }
        }
        startActivitySafely(context, intent, "未找到日历应用")
    }

    fun sendEmail(context: Context, address: String) {
        try {
            BrowserUtil.composeEmail(context, arrayOf(address), null)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "未找到邮件应用", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(context, "无法打开邮件应用", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startActivitySafely(context: Context, intent: Intent, fallbackToast: String) {
        try {
            if (context !is android.app.Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, fallbackToast, Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(context, fallbackToast, Toast.LENGTH_SHORT).show()
        }
    }
}
