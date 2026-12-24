package com.example.cappucare.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.cappucare.BuildConfig
import com.example.cappucare.data.mock.MockData
import com.example.cappucare.data.model.Movimiento
import com.example.cappucare.data.model.Producto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [Producto::class, Movimiento::class], version = 5, exportSchema = false)
@TypeConverters(ConvertidoresRoom::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun productoDao(): ProductoDao
    abstract fun movimientoDao(): MovimientoDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRACION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE movimientos ADD COLUMN rechazado INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cappucare_database"
                )
                    .addMigrations(MIGRACION_4_5)
                    .fallbackToDestructiveMigrationFrom(1, 2, 3)
                    .addCallback(AppDatabaseCallback(context.applicationContext))
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private class AppDatabaseCallback(
            private val context: Context
        ) : Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        poblarBaseDeDatos(database)
                    }
                }
            }

            suspend fun poblarBaseDeDatos(db: AppDatabase) {
                if (!BuildConfig.DEBUG) return

                val productoDao = db.productoDao()
                val movimientoDao = db.movimientoDao()

                if (productoDao.contarProductos() == 0) {
                    MockData.sampleProducts.forEach { product ->
                        productoDao.insertarProducto(product)
                    }
                }

                if (movimientoDao.contarMovimientos() == 0) {
                    MockData.sampleMovements.forEach { movement ->
                        movimientoDao.insertarMovimiento(movement)
                    }
                }
            }
        }
    }
}