package invoice.management.system.entities

import jakarta.persistence.*

/**
 * One Cardmarket product. Several cards can share konamiSet and konamiNumber when the set has
 * versions (V.1, V.2, ...) of that number, each with its own rarity and productId.
 */
@Entity
@Table(name = "card")
data class Card(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    val id: Long? = null,

    @Column(name = "konami_set")
    val konamiSet: String,

    @Column(name = "konami_number")
    val konamiNumber: String,

    @Column(name = "version")
    val version: String? = null,

    @Lob
    @Column(name = "complete_description")
    val completeDescription: String,

    @Column(name = "product_name")
    val productName: String,

    @Column(name = "name")
    val name: String,

    @Column(name = "rarity")
    val rarity: String,

    @Column(name = "product_id")
    val productId: Long,
    ) {

    // productId is the natural key and set before the card is saved, unlike id.
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Card) return false
        return productId == other.productId
    }

    override fun hashCode(): Int {
        return productId.hashCode()
    }

    override fun toString(): String {
        return "Card(id=$id, productId=$productId)"
    }
}
