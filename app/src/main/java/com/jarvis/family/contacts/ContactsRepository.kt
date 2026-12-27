package com.jarvis.family.contacts

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract
import com.jarvis.family.domain.model.ContactAlias
import java.util.Locale

data class PhoneContact(
    val contactId: String,
    val displayName: String,
    val phoneNumber: String
)

/** Reads Android Contacts locally and resolves nicknames such as "Dad" -> saved Father contact. */
class ContactsRepository(private val context: Context) {
    private val resolver: ContentResolver = context.contentResolver

    fun readContactFromPickerUri(uri: Uri): PhoneContact? {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        resolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getString(0).orEmpty()
                val name = cursor.getString(1) ?: "Unnamed contact"
                val number = cursor.getString(2).orEmpty().trim()
                if (id.isNotBlank() && number.isNotBlank()) return PhoneContact(id, name, number)
            }
        }
        return null
    }

    /** Lists contacts with phone numbers from Android Contacts for linking. */
    fun listPhoneContacts(limit: Int = 250): List<PhoneContact> {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val result = mutableListOf<PhoneContact>()
        val seen = mutableSetOf<String>()
        resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection, null, null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )?.use { cursor: Cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext() && result.size < limit) {
                val id = cursor.getString(idIdx).orEmpty()
                val name = cursor.getString(nameIdx) ?: continue
                val number = cursor.getString(numIdx)?.trim().orEmpty()
                if (id.isBlank() || number.isBlank() || !seen.add(id)) continue
                result.add(PhoneContact(id, name, number))
            }
        }
        return result
    }

    /**
     * Resolves a spoken name against saved aliases first, then Android contact display names.
     * Returns all matches so ambiguous results can be presented to the user.
     */
    fun resolveContact(query: String, savedAliases: List<ContactAlias>): List<ContactAlias> {
        val needle = query.lowercase(Locale.ROOT).trim()
        if (needle.isBlank()) return emptyList()

        val exactAlias = savedAliases.filter { alias ->
            alias.aliases.any { it.lowercase(Locale.ROOT) == needle } ||
            alias.displayName.lowercase(Locale.ROOT) == needle
        }
        if (exactAlias.isNotEmpty()) return exactAlias.distinctBy { it.contactId }

        val partialAlias = savedAliases.filter { alias ->
            alias.aliases.any { needle in it.lowercase(Locale.ROOT) || it.lowercase(Locale.ROOT) in needle } ||
            needle in alias.displayName.lowercase(Locale.ROOT)
        }
        if (partialAlias.isNotEmpty()) return partialAlias.distinctBy { it.contactId }

        // Fall back to matching Android Contacts display names directly (without storing anything).
        return listPhoneContacts().filter { needle in it.displayName.lowercase(Locale.ROOT) }
            .map { ContactAlias(contactId = it.contactId, displayName = it.displayName, phoneNumber = it.phoneNumber) }
            .distinctBy { it.contactId }
    }

    fun dialUri(number: String): Uri = Uri.parse("tel:" + Uri.encode(number.replace(Regex("[\\s-]"), "")))
}
