package com.ohadsam.specialevents.ui.people

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.backup.BackupFiles
import com.ohadsam.specialevents.domain.people.PersonCard
import com.ohadsam.specialevents.domain.greetings.PhoneNumbers
import com.ohadsam.specialevents.domain.people.VCard
import com.ohadsam.specialevents.data.prefs.CalendarMode
import com.ohadsam.specialevents.ui.common.labelRes
import com.ohadsam.specialevents.ui.family.FamilyText
import java.time.LocalDate

/** Opens the person in the phone's own apps. Each returns false when nothing could handle it, so the screen can say so. */
object PersonActions {
    fun call(context: Context, phone: String): Boolean {
        val dial = PhoneNumbers.forDial(phone) ?: return false
        return start(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(dial))))
    }

    fun whatsApp(context: Context, phone: String, countryCode: String): Boolean {
        val digits = PhoneNumbers.forWhatsApp(phone, countryCode) ?: return false
        return start(context, Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits")))
    }

    fun mail(context: Context, email: String): Boolean = start(context, Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + Uri.encode(email))))

    /** Opens the phone's "new contact" screen filled in with this person (needs no permission; the user saves it there). */
    fun saveToContacts(context: Context, card: PersonCard): Boolean {
        val intent = Intent(ContactsContract.Intents.Insert.ACTION).setType(ContactsContract.RawContacts.CONTENT_TYPE)
            .putExtra(ContactsContract.Intents.Insert.NAME, card.name)
        card.phone?.let { intent.putExtra(ContactsContract.Intents.Insert.PHONE, it) }
        card.email?.let { intent.putExtra(ContactsContract.Intents.Insert.EMAIL, it) }
        card.person.notes?.let { intent.putExtra(ContactsContract.Intents.Insert.NOTES, it) }
        return start(context, intent)
    }

    fun openContact(context: Context, lookupUri: String): Boolean = start(context, Intent(Intent.ACTION_VIEW, Uri.parse(lookupUri)))

    /** One line for a date: "יום הולדת: 14.3.1964". */
    fun describe(context: Context, e: com.ohadsam.specialevents.domain.SpecialEvent, mode: CalendarMode): String {
        val label = context.getString(e.type.labelRes())
        val date = FamilyText.date(e.origin, mode) ?: ""
        return if (date.isEmpty()) label else "$label: $date"
    }

    /** Shares the cards as one .vcf file through the system share sheet (the address book of any phone can read it). */
    fun shareVCard(context: Context, cards: List<PersonCard>, mode: CalendarMode, today: LocalDate): Boolean {
        if (cards.isEmpty()) return false
        val text = VCard.build(cards) { describe(context, it, mode) }
        val name = if (cards.size == 1) cards[0].name.filter { it.isLetterOrDigit() }.ifEmpty { "person" } else "people"
        val file = BackupFiles.backupFile(context, BackupFiles.fileName(name, "vcf", today))
        file.writeText(text)
        val send = Intent(Intent.ACTION_SEND).setType("text/x-vcard").putExtra(Intent.EXTRA_STREAM, BackupFiles.uriFor(context, file))
            .putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.people_vcard_subject)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return start(context, Intent.createChooser(send, null))
    }

    private fun start(context: Context, intent: Intent): Boolean = runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
}
