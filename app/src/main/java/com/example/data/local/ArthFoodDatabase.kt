package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        PackSizeEntity::class,
        VendorEntity::class,
        CatalogItemEntity::class,
        OrderEntity::class,
        OrderItemEntity::class,
        VendorPaymentEntity::class,
        CustomerPaymentEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class ArthFoodDatabase : RoomDatabase() {
    abstract fun packSizeDao(): PackSizeDao
    abstract fun vendorDao(): VendorDao
    abstract fun catalogDao(): CatalogDao
    abstract fun orderDao(): OrderDao
    abstract fun vendorPaymentDao(): VendorPaymentDao
    abstract fun customerPaymentDao(): CustomerPaymentDao

    companion object {
        @Volatile
        private var INSTANCE: ArthFoodDatabase? = null

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `customer_payments` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `orderId` INTEGER NOT NULL,
                        `invoiceNumber` TEXT NOT NULL,
                        `customerKey` TEXT NOT NULL,
                        `customerName` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `paymentDate` INTEGER NOT NULL,
                        `mode` TEXT NOT NULL,
                        `note` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_customer_payments_orderId` ON `customer_payments` (`orderId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_customer_payments_customerKey` ON `customer_payments` (`customerKey`)")
            }
        }

        fun getInstance(context: Context): ArthFoodDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): ArthFoodDatabase {
            return Room.databaseBuilder(
                appContext,
                ArthFoodDatabase::class.java,
                "arthfood_billing.db"
            )
                .addMigrations(MIGRATION_4_5)
                .fallbackToDestructiveMigration(true)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            val instance = getInstance(appContext)
                            instance.packSizeDao().insertAll(
                                listOf(
                                    PackSizeEntity(250, "", 1),
                                    PackSizeEntity(500, "", 2),
                                    PackSizeEntity(750, "", 3),
                                    PackSizeEntity(1000, "1 kg", 4)
                                )
                            )
                        }
                    }
                })
                .build()
        }
    }
}
