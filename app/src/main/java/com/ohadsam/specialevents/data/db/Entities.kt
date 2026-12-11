package com.ohadsam.specialevents.data.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

/** Enums are stored by name (TEXT) so adding a value never needs a migration; unknown names fall back safely in `EventMapper`. */
@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val title: String,
    val personName: String? = null,
    val gender: String? = null,
    val relation: String? = null,
    val basis: String,
    val recurrence: String,
    val originYear: Int? = null,
    val originMonth: Int,
    val originDay: Int,
    val afterSunset: Boolean = false,
    val timeMinutes: Int? = null,
    val notes: String? = null,
    val colorArgb: Int? = null,
    val iconKey: String? = null,
    val photoUri: String? = null,
    val contactLookupUri: String? = null,
    val archived: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    // Added in schema v3; kept last so a fresh install and an upgraded database have the same column order.
    val contactPhone: String? = null,
    val contactEmail: String? = null,
    // Added in schema v11 (see Migrations.ADD_EVENT_CALENDAR_SYNC); kept last for the same reason as the v3 columns.
    @ColumnInfo(defaultValue = "FOLLOW") val calendarSync: String = "FOLLOW",
    // Added in schema v12 (see Migrations.ADD_EVENT_SHOW_MITZVAH).
    @ColumnInfo(defaultValue = "0") val showMitzvah: Boolean = false,
    // Added in schema v14 (see Migrations.ADD_EVENT_PERSON_ID): the person card this date belongs to; no foreign key, the repository unlinks.
    val personId: Long? = null,
)

/** A person card: the one place for a person's contact details; their dates are the events whose `personId` points here. */
@Entity(tableName = "people")
data class PersonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val gender: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val contactLookupUri: String? = null,
    val photoUri: String? = null,
    val relation: String? = null,
    val notes: String? = null,
    val createdAt: Long,
)

@Entity(tableName = "tags", indices = [Index(value = ["name"], unique = true)])
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorArgb: Int? = null,
)

@Entity(
    tableName = "event_tags",
    primaryKeys = ["eventId", "tagId"],
    foreignKeys = [
        ForeignKey(entity = EventEntity::class, parentColumns = ["id"], childColumns = ["eventId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = TagEntity::class, parentColumns = ["id"], childColumns = ["tagId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("tagId")],
)
data class EventTagCrossRef(val eventId: Long, val tagId: Long)

data class EventWithTags(
    @Embedded val event: EventEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(value = EventTagCrossRef::class, parentColumn = "eventId", entityColumn = "tagId"),
    )
    val tags: List<TagEntity>,
)

/** One reminder rule of an event; see `ReminderRule` in the domain for the meaning of the fields. */
@Entity(
    tableName = "reminder_rules",
    foreignKeys = [ForeignKey(entity = EventEntity::class, parentColumns = ["id"], childColumns = ["eventId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("eventId")],
)
data class ReminderRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventId: Long,
    val offsetValue: Int,
    val offsetUnit: String,
    val timeMinutes: Int,
    val channel: String,
    val shabbatPolicy: String,
    val profileKey: String,
    val minTier: String,
    val enabled: Boolean,
    val origin: String,
    // Added in schema v5; last, with a default, so an upgraded database and a fresh one are identical.
    @ColumnInfo(defaultValue = "FIXED") val timeMode: String = "FIXED",
    // Added in schema v6.
    @ColumnInfo(defaultValue = "0") val autoSend: Boolean = false,
    val templateId: Long? = null,
    // Added in schema v10: who the message goes to.
    @ColumnInfo(defaultValue = "1") val toPerson: Boolean = true,
    @ColumnInfo(defaultValue = "0") val toSelf: Boolean = false,
    val toGroupIds: String? = null,
    val toExtra: String? = null,
)

/** A greeting text the user wrote (the built-in ones live in code, see `GreetingCatalog`). */
@Entity(tableName = "greeting_templates")
data class GreetingTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val body: String,
    val forType: String?,
    val createdAt: Long,
    // Added in schema v9.
    val folder: String? = null,
    val tags: String? = null,
    val groupIds: String? = null,
)

/** "I greeted this event on this occurrence day by this channel" - the greeting history. */
@Entity(
    tableName = "greetings_sent",
    foreignKeys = [ForeignKey(entity = EventEntity::class, parentColumns = ["id"], childColumns = ["eventId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("eventId")],
)
data class GreetingSentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventId: Long,
    val occurrenceDay: Long,
    val channel: String,
    val sentAt: Long,
    val preview: String,
    // Added in schema v10: which recipient of a multi-recipient greeting this row is for (null = the event's person).
    val recipient: String? = null,
)

/** A checklist step or gift of an event; see `ChecklistItem` in the domain. */
@Entity(
    tableName = "checklist_items",
    foreignKeys = [ForeignKey(entity = EventEntity::class, parentColumns = ["id"], childColumns = ["eventId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("eventId")],
)
data class ChecklistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventId: Long,
    val kind: String,
    val title: String,
    val note: String?,
    val amount: Int?,
    val daysBefore: Int?,
    val done: Boolean,
    val sortOrder: Int,
)

/** A tie between two events in the family tree; see `PersonLink` in the domain. A couple / "same person" row is stored once, smaller id first. */
@Entity(
    tableName = "person_links",
    primaryKeys = ["fromId", "toId", "kind"],
    foreignKeys = [
        ForeignKey(entity = EventEntity::class, parentColumns = ["id"], childColumns = ["fromId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = EventEntity::class, parentColumns = ["id"], childColumns = ["toId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("toId")],
)
data class PersonLinkEntity(val fromId: Long, val toId: Long, val kind: String, val viaId: Long? = null)

/** A group of events/people; see `EventGroup` in the domain. List-like fields are stored as newline-separated text, the reminder template as JSON. */
@Entity(tableName = "event_groups", indices = [Index(value = ["builtInKey"], unique = true)])
data class EventGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String?,
    val colorArgb: Int?,
    val builtInKey: String?,
    val sortOrder: Int,
    val tags: String,
    val defaultChannel: String?,
    val defaultTemplateId: Long?,
    val reminderRules: String,
    val extraRecipients: String,
)

@Entity(
    tableName = "event_group_members",
    primaryKeys = ["eventId", "groupId"],
    foreignKeys = [
        ForeignKey(entity = EventEntity::class, parentColumns = ["id"], childColumns = ["eventId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = EventGroupEntity::class, parentColumns = ["id"], childColumns = ["groupId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("groupId")],
)
data class EventGroupMember(val eventId: Long, val groupId: Long)
