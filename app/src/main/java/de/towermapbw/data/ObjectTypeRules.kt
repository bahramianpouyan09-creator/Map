package de.towermapbw.data

data class ObjectTypeInfoField(val id: String, val label: String)

val OBJECT_TYPE_INFO_FIELDS = listOf(
    ObjectTypeInfoField("constructionYear", "Baujahr"),
    ObjectTypeInfoField("objectType", "Objektart"),
    ObjectTypeInfoField("markerEmoji", "Kartenmarker"),
    ObjectTypeInfoField("structure", "Bauart"),
    ObjectTypeInfoField("material", "Material"),
    ObjectTypeInfoField("operator", "Betreiber"),
    ObjectTypeInfoField("coordinates", "Koordinaten"),
    ObjectTypeInfoField("county", "Landkreis"),
    ObjectTypeInfoField("municipality", "Gemeinde"),
    ObjectTypeInfoField("source", "Quelle"),
    ObjectTypeInfoField("category", "Kategorie"),
    ObjectTypeInfoField("notes", "Notizen")
)

const val DEFAULT_VISIBLE_OBJECT_TYPE_INFO_FIELDS =
    "constructionYear,objectType,markerEmoji,structure,material,operator,coordinates,county,municipality,source,category,notes"

val DEFAULT_HEIGHT_ENABLED_OBJECT_TYPES = setOf(
    "Turm",
    "Sendeturm",
    "Aussichtspunkt",
    "Wasserturm"
)

fun isHeightEnabledForType(
    typeName: String,
    definitions: List<ObjectTypeDefinition>
): Boolean = definitions.firstOrNull { it.name == typeName }?.heightEnabled
    ?: (typeName in DEFAULT_HEIGHT_ENABLED_OBJECT_TYPES)

fun toggleObjectTypeFilter(selectedTypes: Set<String>, typeName: String): Set<String> =
    if (typeName in selectedTypes) selectedTypes - typeName else selectedTypes + typeName

fun matchesObjectTypeFilter(objectType: String, selectedTypes: Set<String>): Boolean =
    selectedTypes.isEmpty() || objectType in selectedTypes

fun visibleInfoFieldsForType(
    typeName: String,
    definitions: List<ObjectTypeDefinition>
): Set<String> = definitions.firstOrNull { it.name == typeName }
    ?.visibleInfoFields
    ?.split(',')
    ?.map(String::trim)
    ?.filter(String::isNotBlank)
    ?.toSet()
    ?: OBJECT_TYPE_INFO_FIELDS.mapTo(mutableSetOf()) { it.id }
