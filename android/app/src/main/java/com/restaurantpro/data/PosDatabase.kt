package com.restaurantpro.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [BusinessSettings::class, Category::class, Product::class, Ingredient::class, Recipe::class, Lot::class, Customer::class, Staff::class, DiningTable::class, CashSession::class, Sale::class, SaleItem::class, Movement::class, PointsEntry::class, Comanda::class, Supplier::class, Expense::class, Purchase::class, PurchaseItem::class, AlertDismissal::class, OperationReceipt::class, AuditEntry::class], version = 1, exportSchema = true)
abstract class PosDatabase : RoomDatabase() {
    abstract fun dao(): PosDao
    companion object {
        val TABLES = listOf("settings", "categories", "products", "ingredients", "recipes", "lots", "customers", "staff", "dining_tables", "cash_sessions", "sales", "sale_items", "movements", "customer_points", "comandas", "suppliers", "expenses", "purchases", "purchase_items", "alert_dismissals", "operation_receipts", "audit_log")
    }
}
