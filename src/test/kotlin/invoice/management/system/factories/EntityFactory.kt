package invoice.management.system.factories

import invoice.management.system.entities.*
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate



class EntityFactory {

    companion object {

        fun createCustomer(
            userName: String = "fakeJohnny",
            fullName: String = "Johnny Test",
            street: String = "street",
            city: String = "city",
            country: String = "Germany",
            isProfessional: Boolean = true,
            vatNumber: String = "DE123456789",
            email: String? = null,
        ) = Customer(
            userName = userName,
            fullName = fullName,
            street = street,
            city = city,
            country = country,
            isProfessional = isProfessional,
            vatNumber = vatNumber,
            email = email,
        )

        fun createCardmarketOrder(
            id: Int? = null,
            customer: Customer = createCustomer(),
            orderId: Long = 1,
            dateOfPayment: LocalDate = LocalDate.now(),
            articleCount: Int = 1,
            merchandiseValue: Double = 1.0,
            shipmentCost: Double = 1.0,
            totalValue: Double = 1.0,
            commission: Double = 1.0,
            currency: String = "EUR",
            orderItems: MutableList<OrderItem> = mutableListOf()
        ) = CardmarketOrder(
            id = id,
            customer = customer,
            externalOrderId = orderId,
            dateOfPayment = dateOfPayment,
            articleCount = articleCount,
            merchandiseValue = merchandiseValue,
            shipmentCost = shipmentCost,
            totalValue = totalValue,
            commission = commission,
            currency = currency,
            orderItems = orderItems
        )

        fun createOrderItem(
            id: Int? = null,
            cardmarketOrder: CardmarketOrder = createCardmarketOrder(),
            count: Int = 1,
            condition: String = "new",
            price: Double = 1.0,
            isFirstEdition: Boolean = true,
            card: Card = createCard(),
            language: String = "German",
        ) = OrderItem(
            id = id,
            cardmarketOrder = cardmarketOrder,
            count = count,
            condition = condition,
            price = price,
            isFirstEdition = isFirstEdition,
            card = card,
            language = language,
        )

        fun createCard(
            id: Long? = null,
            konamiSet: String = "25th Anniversary Tin: Dueling Mirrors",
            konamiNumber: String = "147",
            version: String? = null,
            completeDescription: String = "1x Trident Dragion (25th Anniversary Tin: Dueling Mirrors) - 147 - Secret Rare - NM - German - FirstEd - 12,80 EUR",
            productName: String = "Trident Dragion",
            name: String = "Dreiköpfiger Drache",
            rarity: String = "Secret Rare",
            productId: Long = 788591
        ) = Card(
            id = id,
            konamiSet = konamiSet,
            konamiNumber = konamiNumber,
            version = version,
            completeDescription = completeDescription,
            productName = productName,
            name = name,
            rarity = rarity,
            productId = productId,
        )

        fun createCardmarketPurchase(
            sellerUserName: String = "fakeSeller",
            externalOrderId: Long = 1,
            dateOfPayment: LocalDate = LocalDate.now(),
            articleCount: Int = 1,
            merchandiseValue: Double = 1.0,
            shipmentCost: Double = 1.0,
            trusteeFee: Double = 0.0,
            totalValue: Double = 2.0,
            currency: String = "EUR",
            purchaseItems: MutableList<PurchaseItem> = mutableListOf(),
        ) = CardmarketPurchase(
            sellerUserName = sellerUserName,
            externalOrderId = externalOrderId,
            dateOfPayment = dateOfPayment,
            articleCount = articleCount,
            merchandiseValue = merchandiseValue,
            shipmentCost = shipmentCost,
            trusteeFee = trusteeFee,
            totalValue = totalValue,
            currency = currency,
            purchaseItems = purchaseItems,
        )

        fun createPurchaseItem(
            cardmarketPurchase: CardmarketPurchase = createCardmarketPurchase(),
            count: Int = 1,
            condition: String = "NM",
            price: Double = 1.0,
            isFirstEdition: Boolean = true,
            card: Card = createCard(),
            language: String = "German",
        ) = PurchaseItem(
            cardmarketPurchase = cardmarketPurchase,
            count = count,
            condition = condition,
            price = price,
            isFirstEdition = isFirstEdition,
            card = card,
            language = language,
        )

        fun createInvoice(
            order: CardmarketOrder = createCardmarketOrder(),
            createdAt: Instant = Instant.now(),
            invoicePdf: ByteArray? = null,
            sentAt: Instant? = null,
        ) = Invoice(
            order = order,
            createdAt = createdAt,
            invoicePdf = invoicePdf,
            sentAt = sentAt,
        )

        fun createUser(
            username: String = "testuser",
            password: String = "password123",
            firstName: String = "John",
            lastName: String = "Doe",
            zipCode: String = "12345",
            city: String = "Berlin",
            street: String = "Main Street 1",
            email: String = "john.doe@example.com",
        ) = User(
            username = username,
            password = password,
            firstName = firstName,
            lastName = lastName,
            zipCode = zipCode,
            city = city,
            street = street,
            email = email,
        )

        fun createPurchaseInvoice(
            productName: String = "Test Product",
            totalPrice: BigDecimal = BigDecimal.ZERO,
            items: MutableList<PurchaseInvoiceItem> = mutableListOf()
        ) = PurchaseInvoice(
            productName = productName,
            totalPrice = totalPrice,
            items = items
        )

        fun createPurchaseInvoiceItem(
            purchaseType: PurchaseType = PurchaseType.BOOSTER,
            amount: Int = 2,
            price: BigDecimal = BigDecimal("9.99"),
            invoiceDate: LocalDate = LocalDate.of(2024, 1, 15),
            invoice: PurchaseInvoice? = null,
        ) = PurchaseInvoiceItem(
            purchaseType = purchaseType,
            amount = amount,
            price = price,
            invoiceDate = invoiceDate,
            invoice = invoice,
        )
    }
}