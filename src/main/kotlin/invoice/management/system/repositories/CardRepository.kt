package invoice.management.system.repositories

import invoice.management.system.entities.Card
import org.springframework.data.repository.CrudRepository
import org.springframework.stereotype.Repository

@Repository
interface CardRepository: CrudRepository<Card, Long> {

    fun findByProductId(productId: Long): Card?

    // All versions of one base card.
    fun findByKonamiSetAndKonamiNumber(konamiSet: String, konamiNumber: String): List<Card>
}
