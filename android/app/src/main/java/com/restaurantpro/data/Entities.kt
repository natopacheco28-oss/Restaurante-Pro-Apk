package com.restaurantpro.data

import androidx.room.*

fun now(): String = java.time.LocalDateTime.now().withNano(0).toString().replace('T', ' ')

@Entity(tableName = "settings")
data class BusinessSettings(
    @PrimaryKey val id: Int = 1, val name: String, val currency: String = "$",
    val taxBasisPoints: Int = 1600, val adminName: String = "admin", val adminHash: String,
    val address: String = "", val phone: String = "", val taxId: String = "", val social: String = "",
    val footer: String = "¡Gracias por su preferencia!", val logo: String = "",
    val loyaltyEnabled: Boolean = false, val centsPerPoint: Long = 10000, val pointValue: Long = 100,
    val allowNegativeStock: Boolean = false, val port: Int = 5510, val networkToken: String = "",
    val legacyEnabled: Boolean = false, val paperWidth: Int = 48,
    val printerHost: String = "", val printerPort: Int = 9100, val autoCut: Boolean = true,
    val openDrawer: Boolean = false, val printerType: String = "tcp", val printerAddress: String = "",
    val expiryWarningDays: Int = 7, val staleDays: Int = 30
)
@Entity(tableName = "categories", indices = [Index(value = ["name"], unique = true)])
data class Category(@PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String, val sort: Int = 0)
@Entity(tableName = "products", foreignKeys = [ForeignKey(entity = Category::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.SET_NULL)], indices = [Index("categoryId"), Index(value = ["name"], unique = true)])
data class Product(@PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String, val price: Long,
    val categoryId: Long? = null, val image: String = "", val available: Boolean = true, val updatedAt: String = now())
@Entity(tableName = "ingredients", indices = [Index(value = ["name"], unique = true)])
data class Ingredient(@PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String, val unit: String = "pza",
    val stock: Long = 0, val minimum: Long = 0, val ideal: Long = 0, val cost: Long = 0,
    val supplier: String = "", val warningDays: Int = 0, val kind: String = "")
@Entity(tableName = "recipes", primaryKeys = ["productId", "ingredientId"], foreignKeys = [
    ForeignKey(entity = Product::class, parentColumns = ["id"], childColumns = ["productId"], onDelete = ForeignKey.CASCADE),
    ForeignKey(entity = Ingredient::class, parentColumns = ["id"], childColumns = ["ingredientId"], onDelete = ForeignKey.RESTRICT)], indices = [Index("ingredientId")])
data class Recipe(val productId: Long, val ingredientId: Long, val quantity: Long)
@Entity(tableName = "lots", foreignKeys = [ForeignKey(entity = Ingredient::class, parentColumns = ["id"], childColumns = ["ingredientId"], onDelete = ForeignKey.RESTRICT)], indices = [Index("ingredientId")])
data class Lot(@PrimaryKey(autoGenerate = true) val id: Long = 0, val ingredientId: Long,
    val number: String, val expiration: String? = null, val quantity: Long, val cost: Long = 0, val supplier: String = "", val receivedAt: String = now())
@Entity(tableName = "customers", indices = [Index("phone")])
data class Customer(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String,
    val phone: String = "", val notes: String = "", val points: Long = 0, val earnedTotal: Long = 0, val active: Boolean = true)
@Entity(tableName = "staff", indices = [Index(value = ["normalizedName"], unique = true)])
data class Staff(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String,
    val normalizedName: String, val role: String, val pinHash: String = "", val active: Boolean = true)
@Entity(tableName = "dining_tables", indices = [Index(value = ["name"], unique = true)])
data class DiningTable(@PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String, val seats: Int = 4, val active: Boolean = true, val createdAt: String = now())
@Entity(tableName = "cash_sessions")
data class CashSession(@PrimaryKey(autoGenerate = true) val id: Long = 0, val initialFund: Long,
    val openedAt: String = now(), val closedAt: String? = null, val counted: Long? = null,
    val expected: Long? = null, val difference: Long? = null, val operator: String = "", val note: String = "")
@Entity(tableName = "sales", indices = [Index("sessionId"), Index("customerId")], foreignKeys = [
    ForeignKey(entity = CashSession::class, parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = Customer::class, parentColumns = ["id"], childColumns = ["customerId"], onDelete = ForeignKey.SET_NULL)])
data class Sale(@PrimaryKey(autoGenerate = true) val id: Long = 0, val createdAt: String = now(),
    val sessionId: Long, val orderType: String, val method: String, val subtotal: Long, val discount: Long,
    val tax: Long, val tip: Long, val total: Long, val paid: Long, val change: Long,
    val customerId: Long? = null, val customerName: String = "", val waiter: String = "",
    val tableName: String = "", val note: String = "", val pointsEarned: Long = 0, val pointsBalance: Long = 0,
    val taxBasisPoints: Int = 0, val ticketSettings: String = "")
@Entity(tableName = "sale_items", foreignKeys = [ForeignKey(entity = Sale::class, parentColumns = ["id"], childColumns = ["saleId"], onDelete = ForeignKey.CASCADE)], indices = [Index("saleId")])
data class SaleItem(@PrimaryKey(autoGenerate = true) val id: Long = 0, val saleId: Long, val productId: Long,
    val name: String, val price: Long, val quantity: Long, val note: String = "")
@Entity(tableName = "movements", foreignKeys = [
    ForeignKey(entity = Ingredient::class, parentColumns = ["id"], childColumns = ["ingredientId"], onDelete = ForeignKey.RESTRICT),
    ForeignKey(entity = Lot::class, parentColumns = ["id"], childColumns = ["lotId"], onDelete = ForeignKey.RESTRICT)], indices = [Index("ingredientId"), Index("lotId")])
data class Movement(@PrimaryKey(autoGenerate = true) val id: Long = 0, val ingredientId: Long,
    val type: String, val quantity: Long, val stockAfter: Long, val lotId: Long? = null, val unitCost: Long = 0,
    val reason: String = "", val user: String = "", val saleId: Long? = null, val createdAt: String = now())
@Entity(tableName = "customer_points", foreignKeys = [ForeignKey(entity = Customer::class, parentColumns = ["id"], childColumns = ["customerId"], onDelete = ForeignKey.CASCADE)], indices = [Index("customerId")])
data class PointsEntry(@PrimaryKey(autoGenerate = true) val id: Long = 0, val customerId: Long,
    val saleId: Long? = null, val delta: Long, val balance: Long, val concept: String, val createdAt: String = now())
@Entity(tableName = "comandas", indices = [Index("createdById")])
data class Comanda(@PrimaryKey(autoGenerate = true) val id: Long = 0, val waiter: String = "", val waiterId: Long = 0,
    val tableName: String = "", val note: String = "", val items: String, val status: String = "pendiente",
    val device: String = "", val customerId: Long? = null, val createdById: Long? = null, val createdByRole: String = "",
    val kitchenId: Long = 0, val kitchenUser: String = "", val createdAt: String = now(), val updatedAt: String = now(),
    val revision: Long = 1, val saleId: Long? = null)
@Entity(tableName = "suppliers", indices = [Index(value = ["name"], unique = true)])
data class Supplier(@PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String, val contact: String = "", val phone: String = "",
    val email: String = "", val category: String = "", val notes: String = "", val active: Boolean = true)
@Entity(tableName = "expenses")
data class Expense(@PrimaryKey(autoGenerate = true) val id: Long = 0, val concept: String, val amount: Long,
    val category: String = "Otros", val method: String = "efectivo", val date: String = java.time.LocalDate.now().toString(),
    val supplierId: Long? = null, val notes: String = "")
@Entity(tableName = "purchases")
data class Purchase(@PrimaryKey(autoGenerate = true) val id: Long = 0, val status: String = "pendiente", val note: String = "", val createdAt: String = now())
@Entity(tableName = "purchase_items", foreignKeys = [ForeignKey(entity = Purchase::class, parentColumns = ["id"], childColumns = ["purchaseId"], onDelete = ForeignKey.CASCADE)], indices = [Index("purchaseId")])
data class PurchaseItem(@PrimaryKey(autoGenerate = true) val id: Long = 0, val purchaseId: Long,
    val ingredientId: Long, val name: String, val quantity: Long, val cost: Long, val supplier: String = "", val checked: Boolean = true)
@Entity(tableName = "alert_dismissals")
data class AlertDismissal(@PrimaryKey val key: String, val snapshot: String, val snoozeUntil: Long = 0)
@Entity(tableName = "operation_receipts")
data class OperationReceipt(@PrimaryKey val key: String, val requestHash: String, val response: String, val createdAt: String = now())
@Entity(tableName = "audit_log")
data class AuditEntry(@PrimaryKey(autoGenerate = true) val id: Long = 0, val action: String,
    val actor: String, val detail: String, val createdAt: String = now())
