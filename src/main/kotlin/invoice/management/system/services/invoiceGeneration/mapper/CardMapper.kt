package invoice.management.system.services.invoiceGeneration.mapper

import invoice.management.system.entities.Card
import invoice.management.system.model.CardDto
import invoice.management.system.model.PurchaseItemCardDto

fun Card.toDto() : CardDto {
    return CardDto(
        id = requireNotNull(id) { "Card with productId $productId is not saved yet" },
        konamiSet = konamiSet,
        konamiNumber = konamiNumber,
        version = version,
        completeDescription = completeDescription,
        productName = productName,
        name = name,
        rarity = rarity,
        productId = productId
    )
}

fun Card.toPurchaseItemCardDto() :  PurchaseItemCardDto {
    return PurchaseItemCardDto(
        id = requireNotNull(id) { "Card with productId $productId is not saved yet" },
        konamiSet = konamiSet,
        konamiNumber = konamiNumber,
        version = version,
        completeDescription = completeDescription,
        productName = productName,
        name = name,
        rarity = rarity,
        productId = productId
    )
}
