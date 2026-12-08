package de.towermapbw.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import java.util.UUID

const val PREINSTALLED_MAP_SOURCE = "Vorinstallierte Karte"
const val MAP_SCOPE_LOCAL = 0
const val MAP_SCOPE_SHARED = 1
const val MAP_SCOPE_PERSONAL = 2

val MARKER_EMOJIS = listOf("🗼", "📡", "⛰️", "🌉", "🏛️", "🏭", "🪖", "💧", "📍", "🎡")

fun markerEmojiImageId(emoji: String): String =
    "tower-emoji-" + emoji.codePoints().toArray().joinToString("-")

@Entity(tableName = "towers", indices = [Index(value = ["osmId"], unique = true)])
data class Tower(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val osmId: Long? = null,
    val name: String,
    val objectType: String = "Turm",
    val markerEmoji: String = "",
    val heightMeters: Double? = null,
    val constructionYear: Int? = null,
    val structure: String = "",
    val material: String = "",
    val operator: String = "",
    val latitude: Double,
    val longitude: Double,
    val county: String = "",
    val municipality: String = "",
    val photoUris: String = "",
    val source: String = "Eigener Eintrag",
    val sourceUrl: String = "",
    val isCustom: Boolean = true,
    val favorite: Boolean = false,
    val visited: Boolean = false,
    val interesting: Boolean = false,
    val category: String = "",
    val customColor: Int? = null,
    val notes: String = "",
    @ColumnInfo(defaultValue = "''") val customInfo: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
    @ColumnInfo(defaultValue = "0") val mapScope: Int = MAP_SCOPE_LOCAL,
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString()
)

fun Tower.isPreinstalled(): Boolean = source == PREINSTALLED_MAP_SOURCE

fun Tower.isUserCreated(): Boolean = isCustom && !isPreinstalled()

@Entity(tableName = "object_type_definitions")
data class ObjectTypeDefinition(
    @PrimaryKey val name: String,
    val heightEnabled: Boolean = false,
    val customFieldNames: String = "",
    @ColumnInfo(defaultValue = "'$DEFAULT_VISIBLE_OBJECT_TYPE_INFO_FIELDS'")
    val visibleInfoFields: String = DEFAULT_VISIBLE_OBJECT_TYPE_INFO_FIELDS,
    @ColumnInfo(defaultValue = "0")
    val isDeleted: Boolean = false
)

@Entity(tableName = "tower_changes")
data class TowerChange(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val towerId: Long,
    val changedAt: Long = System.currentTimeMillis(),
    val action: String,
    val summary: String
)