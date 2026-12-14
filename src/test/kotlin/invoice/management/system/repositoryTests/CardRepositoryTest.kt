package invoice.management.system.repositoryTests

import invoice.management.system.factories.EntityFactory.Companion.createCard
import invoice.management.system.utils.RepositoryTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.data.repository.findByIdOrNull


@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CardRepositoryTest : RepositoryTest() {

    @Test
    fun whenFindById_thenReturnEntity() {
        val expectedCard = cardRepository.save(createCard(version = "V.2"))
        entityManager.flushAndClear()

        val fetchedCard = cardRepository.findByIdOrNull(requireNotNull(expectedCard.id))
        assertNotNull(fetchedCard)
        assertEquals(expectedCard.konamiSet, fetchedCard?.konamiSet)
        assertEquals(expectedCard.konamiNumber, fetchedCard?.konamiNumber)
        assertEquals("V.2", fetchedCard?.version)
        assertEquals(expectedCard.name, fetchedCard?.name)
        assertEquals(expectedCard.rarity, fetchedCard?.rarity)
        assertEquals(expectedCard.productId, fetchedCard?.productId)
    }

    @Test
    fun whenFindByProductId_thenReturnThatVersion() {
        cardRepository.save(createCard(version = "V.1", rarity = "Secret Rare", productId = 1001))
        cardRepository.save(createCard(version = "V.2", rarity = "Collectors Rare", productId = 1002))
        entityManager.flushAndClear()

        val fetchedCard = cardRepository.findByProductId(1002)

        assertEquals("V.2", fetchedCard?.version)
        assertEquals("Collectors Rare", fetchedCard?.rarity)
    }

    @Test
    fun whenFindByKonamiSetAndKonamiNumber_thenReturnAllVersions() {
        cardRepository.save(createCard(konamiSet = "Phantom Revenge", konamiNumber = "032", version = "V.1", productId = 2001))
        cardRepository.save(createCard(konamiSet = "Phantom Revenge", konamiNumber = "032", version = "V.2", productId = 2002))
        cardRepository.save(createCard(konamiSet = "Phantom Revenge", konamiNumber = "032", version = "V.3", productId = 2003))
        cardRepository.save(createCard(konamiSet = "Phantom Revenge", konamiNumber = "033", productId = 2004))
        entityManager.flushAndClear()

        val versions = cardRepository.findByKonamiSetAndKonamiNumber("Phantom Revenge", "032")

        assertEquals(setOf(2001L, 2002L, 2003L), versions.map { it.productId }.toSet())
    }
}
