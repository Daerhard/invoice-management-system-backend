package invoice.management.system.migrationTests

import invoice.management.system.utils.MySQLTestContainer.Companion.mySQLContainer
import org.flywaydb.core.Flyway
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.sql.Connection
import java.sql.DriverManager

/**
 * Runs V1 to V13 on an empty schema, seeds rows in the old layout, then runs V14 and checks that
 * cards, items and invoices survive the move to card.id.
 */
class V14MigrationTest {

    private val url: String
        get() = "jdbc:mysql://${mySQLContainer.host}:${mySQLContainer.getMappedPort(3306)}/v14_migration_test" +
            "?createDatabaseIfNotExist=true&serverTimezone=UTC"

    private fun flyway(target: String): Flyway = Flyway.configure()
        .dataSource(url, "root", mySQLContainer.password)
        .locations("classpath:db/migration")
        .cleanDisabled(false)
        .target(target)
        .load()

    private fun <T> withConnection(block: (Connection) -> T): T =
        DriverManager.getConnection(url, "root", mySQLContainer.password).use(block)

    @Test
    fun whenMigratingFrom13To14_thenCardsGetIdsAndItemsKeepTheirCardAndLanguage() {
        if (!mySQLContainer.isRunning) mySQLContainer.start()
        flyway("13").apply { clean(); migrate() }

        withConnection { connection ->
            connection.createStatement().use { statement ->
                statement.execute(
                    """
                    INSERT INTO card (konami_set, konami_number, complete_description, product_name, name, language, rarity, product_id) VALUES
                    ('Phantom Revenge', '032', '1x Test Dragon (V.1 - Secret Rare) (Phantom Revenge) - 032 - Secret Rare - NM - German - FirstEd - 5,00 EUR', 'Test Dragon', 'Testdrache (V.1 - Secret Rare)', 'German', 'Secret Rare', 900001),
                    ('Sample Set', '010', '1x Plain Card (Sample Set) - 010 - Common - NM - English - FirstEd - 0,10 EUR', 'Plain Card', 'Einfache Karte', 'English', 'Common', 900002)
                    """
                )
                statement.execute(
                    "INSERT INTO customer (user_name, full_name, street, city, country, is_professional) " +
                        "VALUES ('fakeBuyer', 'Fake Buyer', 'Fake Street 1', 'Faketown', 'Germany', 0)"
                )
                statement.execute(
                    "INSERT INTO cardmarket_order (id, customer_user_name, external_order_id, date_of_payment, article_count, merchandise_value, shipment_cost, total_value, commission) " +
                        "VALUES (1, 'fakeBuyer', 111, '2026-03-02', 2, 5.1, 1.25, 6.35, 0.3)"
                )
                statement.execute(
                    "INSERT INTO order_item (cardmarket_order_id, count, `condition`, price, is_first_edition, card_id_konami_set, card_id_konami_number) " +
                        "VALUES (1, 1, 'NM', 5.0, 1, 'Phantom Revenge', '032'), (1, 1, 'NM', 0.1, 1, 'Sample Set', '010')"
                )
                statement.execute(
                    "INSERT INTO invoice (id, order_id, created_at, invoice_pdf, sent_at) " +
                        "VALUES (7, 1, '2026-03-03 10:00:00', X'25504446', '2026-03-04 10:00:00')"
                )
                statement.execute(
                    "INSERT INTO cardmarket_purchase (id, seller_user_name, external_order_id, date_of_payment, article_count, merchandise_value, shipment_cost, trustee_fee, total_value) " +
                        "VALUES (1, 'fakeSeller', 222, '2026-04-17', 1, 19, 1.25, 0, 20.25)"
                )
                statement.execute(
                    "INSERT INTO purchase_item (cardmarket_purchase_id, count, `condition`, price, is_first_edition, card_id_konami_set, card_id_konami_number) " +
                        "VALUES (1, 1, 'NM', 19.0, 0, 'Phantom Revenge', '032')"
                )
            }
        }

        flyway("14").migrate()

        withConnection { connection ->
            connection.createStatement().use { statement ->
                val cards = statement.executeQuery("SELECT id, product_id, version, rarity FROM card ORDER BY product_id").use { rs ->
                    generateSequence { if (rs.next()) listOf(rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getString(4)) else null }.toList()
                }
                assertEquals(2, cards.size)
                assertEquals(listOf(900001L, "V.1", "Secret Rare"), cards[0].drop(1))
                assertEquals(900002L, cards[1][1])
                assertNull(cards[1][2])
                val dragonId = cards[0][0]
                val plainId = cards[1][0]

                val orderItems = statement.executeQuery("SELECT card_id, language FROM order_item ORDER BY id").use { rs ->
                    generateSequence { if (rs.next()) rs.getLong(1) to rs.getString(2) else null }.toList()
                }
                assertEquals(listOf(dragonId to "German", plainId to "English"), orderItems)

                val purchaseItems = statement.executeQuery("SELECT card_id, language FROM purchase_item").use { rs ->
                    generateSequence { if (rs.next()) rs.getLong(1) to rs.getString(2) else null }.toList()
                }
                assertEquals(listOf(dragonId to "German"), purchaseItems)

                statement.executeQuery("SELECT id, order_id, invoice_pdf, DATE_FORMAT(sent_at, '%Y-%m-%d %H:%i:%s') AS sent_at FROM invoice").use { rs ->
                    rs.next()
                    assertEquals(7L, rs.getLong("id"))
                    assertEquals(1, rs.getInt("order_id"))
                    assertArrayEquals(byteArrayOf(0x25, 0x50, 0x44, 0x46), rs.getBytes("invoice_pdf"))
                    assertEquals("2026-03-04 10:00:00", rs.getString("sent_at"))
                }

                val removedColumns = statement.executeQuery(
                    """
                    SELECT COUNT(*) FROM information_schema.columns
                    WHERE table_schema = DATABASE()
                      AND ((table_name IN ('order_item', 'purchase_item') AND column_name LIKE 'card_id_konami%')
                        OR (table_name = 'card' AND column_name = 'language'))
                    """
                ).use { rs -> rs.next(); rs.getInt(1) }
                assertEquals(0, removedColumns)
            }
        }
    }
}
