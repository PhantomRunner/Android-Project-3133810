package com.example.cyberpunktcg.data.local.collection

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import androidx.room.TypeConverter
import com.example.cyberpunktcg.data.model.BrowsableCard
import com.example.cyberpunktcg.data.model.CardColor
import com.example.cyberpunktcg.data.model.CardType
import org.json.JSONArray

// Keep one set of stats for a card, even when it has several editions.
@Entity(tableName = "cards")
internal data class CardEntity(
    @PrimaryKey override val id: String,
    override val name: String,
    val subtitle: String,
    override val type: CardType,
    override val color: CardColor,
    override val cost: Int?,
    override val power: Int?,
    override val ram: Int?,
    val unitTypes: List<String>,
    val eddies: Boolean?,
    val powerLabel: String?,
) : BrowsableCard

// Keep the set name used in the picker, along with its language from the catalog.
@Entity(tableName = "card_sets")
internal data class CardSetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val language: String,
)

// Save each edition's set, number and art path here.
@Entity(
    tableName = "card_printings",
    foreignKeys = [
        ForeignKey(entity = CardEntity::class, parentColumns = ["id"], childColumns = ["cardId"]),
        ForeignKey(entity = CardSetEntity::class, parentColumns = ["id"], childColumns = ["setId"]),
    ],
    indices = [Index("cardId"), Index("setId")],
)
internal data class CardPrintingEntity(
    @PrimaryKey val id: String,
    val cardId: String,
    val setId: String,
    val collectorNumber: String,
    val variant: String?,
    val finish: String?,
    val imagePath: String?,
)

@Entity(
    tableName = "owned_printings",
    foreignKeys = [
        ForeignKey(entity = CardPrintingEntity::class, parentColumns = ["id"], childColumns = ["printingId"]),
    ],
)
// Count copies by edition so foil and standard copies can be tracked apart.
internal data class OwnedPrintingEntity(
    @PrimaryKey val printingId: String,
    val quantity: Int,
)

// Save the hash and the list of edition IDs from the last catalog import.
@Entity(tableName = "catalog_import")
internal data class CatalogImportEntity(
    val fingerprint: String,
    val printingIds: List<String>,
    @PrimaryKey val id: Int = 0,
)

// Bring the edition, card, set and owned count together for the screen.
internal data class CollectionPrinting(
    @Embedded val printing: CardPrintingEntity,
    @Relation(parentColumn = "cardId", entityColumn = "id") val card: CardEntity,
    @Relation(parentColumn = "setId", entityColumn = "id") val cardSet: CardSetEntity,
    @Relation(parentColumn = "id", entityColumn = "printingId") val owned: OwnedPrintingEntity?,
) {
    val quantity: Int get() = owned?.quantity ?: 0
}

// Turn lists into JSON so Room can save them in one column.
internal class CollectionConverters {
    @TypeConverter
    fun encodeStrings(values: List<String>): String = JSONArray(values).toString()

    @TypeConverter
    fun decodeStrings(json: String): List<String> = JSONArray(json).let { values ->
        List(values.length()) { values.getString(it) }
    }
}
