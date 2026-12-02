package com.restaurantpro.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PosDao {
    @Query("SELECT * FROM settings") suspend fun allBusinessSettings(): List<BusinessSettings>
    @Upsert suspend fun save(value: BusinessSettings): Long
    @Query("SELECT * FROM categories") suspend fun allCategory(): List<Category>
    @Upsert suspend fun save(value: Category): Long
    @Query("SELECT * FROM products") suspend fun allProduct(): List<Product>
    @Upsert suspend fun save(value: Product): Long
    @Query("SELECT * FROM ingredients") suspend fun allIngredient(): List<Ingredient>
    @Upsert suspend fun save(value: Ingredient): Long
    @Query("SELECT * FROM recipes") suspend fun allRecipe(): List<Recipe>
    @Upsert suspend fun save(value: Recipe): Long
    @Query("SELECT * FROM lots") suspend fun allLot(): List<Lot>
    @Upsert suspend fun save(value: Lot): Long
    @Query("SELECT * FROM customers") suspend fun allCustomer(): List<Customer>
    @Upsert suspend fun save(value: Customer): Long
    @Query("SELECT * FROM staff") suspend fun allStaff(): List<Staff>
    @Upsert suspend fun save(value: Staff): Long
    @Query("SELECT * FROM dining_tables") suspend fun allDiningTable(): List<DiningTable>
    @Upsert suspend fun save(value: DiningTable): Long
    @Query("SELECT * FROM cash_sessions") suspend fun allCashSession(): List<CashSession>
    @Upsert suspend fun save(value: CashSession): Long
    @Query("SELECT * FROM sales") suspend fun allSale(): List<Sale>
    @Upsert suspend fun save(value: Sale): Long
    @Query("SELECT * FROM sale_items") suspend fun allSaleItem(): List<SaleItem>
    @Upsert suspend fun save(value: SaleItem): Long
    @Query("SELECT * FROM movements") suspend fun allMovement(): List<Movement>
    @Upsert suspend fun save(value: Movement): Long
    @Query("SELECT * FROM customer_points") suspend fun allPointsEntry(): List<PointsEntry>
    @Upsert suspend fun save(value: PointsEntry): Long
    @Query("SELECT * FROM comandas") suspend fun allComanda(): List<Comanda>
    @Upsert suspend fun save(value: Comanda): Long
    @Query("SELECT * FROM suppliers") suspend fun allSupplier(): List<Supplier>
    @Upsert suspend fun save(value: Supplier): Long
    @Query("SELECT * FROM expenses") suspend fun allExpense(): List<Expense>
    @Upsert suspend fun save(value: Expense): Long
    @Query("SELECT * FROM purchases") suspend fun allPurchase(): List<Purchase>
    @Upsert suspend fun save(value: Purchase): Long
    @Query("SELECT * FROM purchase_items") suspend fun allPurchaseItem(): List<PurchaseItem>
    @Upsert suspend fun save(value: PurchaseItem): Long
    @Query("SELECT * FROM alert_dismissals") suspend fun allAlertDismissal(): List<AlertDismissal>
    @Upsert suspend fun save(value: AlertDismissal): Long
    @Query("SELECT * FROM operation_receipts") suspend fun allOperationReceipt(): List<OperationReceipt>
    @Upsert suspend fun save(value: OperationReceipt): Long
    @Query("SELECT * FROM audit_log") suspend fun allAuditEntry(): List<AuditEntry>
    @Upsert suspend fun save(value: AuditEntry): Long
    @Query("SELECT * FROM audit_log ORDER BY id DESC LIMIT 1") fun events(): Flow<List<AuditEntry>>
    @Query("SELECT * FROM settings WHERE id=1") suspend fun settings(): BusinessSettings?
    @Query("SELECT * FROM products WHERE id=:id") suspend fun product(id: Long): Product?
    @Query("SELECT * FROM ingredients WHERE id=:id") suspend fun ingredient(id: Long): Ingredient?
    @Query("SELECT * FROM customers WHERE id=:id") suspend fun customer(id: Long): Customer?
    @Query("SELECT * FROM staff WHERE id=:id") suspend fun staff(id: Long): Staff?
    @Query("SELECT * FROM comandas WHERE id=:id") suspend fun comanda(id: Long): Comanda?
    @Query("SELECT * FROM cash_sessions WHERE closedAt IS NULL LIMIT 1") suspend fun openSession(): CashSession?
    @Query("SELECT * FROM recipes WHERE productId=:id") suspend fun recipe(id: Long): List<Recipe>
    @Query("DELETE FROM recipes WHERE productId=:id") suspend fun clearRecipe(id: Long)
    @Query("SELECT * FROM lots WHERE ingredientId=:id AND quantity>0") suspend fun lots(id: Long): List<Lot>
    @Query("SELECT * FROM sale_items WHERE saleId=:id") suspend fun saleItems(id: Long): List<SaleItem>
    @Query("SELECT * FROM sales WHERE id=:id") suspend fun sale(id: Long): Sale?
    @Query("SELECT * FROM sales WHERE sessionId=:id") suspend fun sessionSales(id: Long): List<Sale>
    @Query("SELECT * FROM operation_receipts WHERE `key`=:key") suspend fun receipt(key: String): OperationReceipt?
    @Query("DELETE FROM comandas WHERE createdById=:id") suspend fun deleteOwned(id: Long): Int
    @Query("UPDATE comandas SET waiterId=0 WHERE waiterId=:id") suspend fun unlinkWaiter(id: Long)
    @Query("UPDATE comandas SET kitchenId=0 WHERE kitchenId=:id") suspend fun unlinkKitchen(id: Long)
    @Query("DELETE FROM staff WHERE id=:id") suspend fun deleteStaff(id: Long)
    @Query("UPDATE sales SET customerId=NULL WHERE customerId=:id") suspend fun unlinkCustomerSales(id: Long)
    @Query("UPDATE comandas SET customerId=NULL WHERE customerId=:id") suspend fun unlinkCustomerOrders(id: Long)
    @Query("DELETE FROM customers WHERE id=:id") suspend fun deleteCustomer(id: Long)
    @Query("DELETE FROM products WHERE id=:id") suspend fun deleteProduct(id: Long)
    @Query("DELETE FROM categories WHERE id=:id") suspend fun deleteCategory(id: Long)
    @Query("DELETE FROM dining_tables WHERE id=:id") suspend fun deleteTable(id: Long)
    @Query("DELETE FROM suppliers WHERE id=:id") suspend fun deleteSupplier(id: Long)
    @Query("DELETE FROM expenses WHERE id=:id") suspend fun deleteExpense(id: Long)
    @Query("DELETE FROM purchases WHERE id=:id") suspend fun deletePurchase(id: Long)
    @Query("SELECT * FROM purchases WHERE id=:id") suspend fun purchase(id: Long): Purchase?
    @Query("SELECT * FROM purchase_items WHERE purchaseId=:id") suspend fun purchaseItems(id: Long): List<PurchaseItem>
}
