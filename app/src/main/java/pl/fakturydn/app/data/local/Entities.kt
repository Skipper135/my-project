package pl.fakturydn.app.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import pl.fakturydn.app.data.model.DocumentStatus
import pl.fakturydn.app.data.model.DocumentType
import pl.fakturydn.app.data.model.PaymentMethod

@Entity(tableName = "clients")
data class ClientEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val addressLine1: String,
    val addressLine2: String,
    val nip: String = "",
    val email: String = "",
    val phone: String = ""
) {
    val formattedAddress: String
        get() = listOf(addressLine1.trim(), addressLine2.trim())
            .filter { it.isNotEmpty() }
            .joinToString("\n")
}

@Entity(
    tableName = "invoices",
    indices = [Index(value = ["number"]), Index(value = ["saleDateEpochDay"])]
)
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: DocumentType,
    val number: String,
    val status: DocumentStatus,
    val issueDateEpochDay: Long,
    val saleDateEpochDay: Long,
    val dueDateEpochDay: Long,
    val paymentMethod: PaymentMethod,
    val issueCity: String,
    val sellerName: String,
    val sellerAlias: String,
    val sellerAddress: String,
    val sellerNipOrPesel: String,
    val sellerBankAccount: String,
    val sellerBankName: String,
    val sellerEmail: String,
    val sellerPhone: String,
    val buyerName: String,
    val buyerAddress: String,
    val buyerNip: String,
    val vatExemptionBasis: String,
    val notes: String,
    val totalGrosze: Long,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "invoice_items",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["invoiceId"])]
)
data class InvoiceItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val invoiceId: Long = 0,
    val position: Int,
    val name: String,
    val unit: String,
    val quantity: Double,
    val unitPriceGrosze: Long,
    val totalGrosze: Long
)

data class InvoiceWithItems(
    @Embedded val invoice: InvoiceEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "invoiceId"
    )
    val items: List<InvoiceItemEntity>
) {
    val sortedItems: List<InvoiceItemEntity>
        get() = items.sortedBy { it.position }
}

@Entity(
    tableName = "manual_sales",
    indices = [Index(value = ["saleDateEpochDay"])]
)
data class ManualSaleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val saleDateEpochDay: Long,
    val description: String,
    val amountGrosze: Long,
    val notes: String = ""
)
