package org.utl.cloishop.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Usuario::class, Direccion::class, Producto::class, CarritoItem::class,
    Pedido::class, DetallePedido::class, Envio::class], version = 2, exportSchema = true)
abstract class ShopDatabase : RoomDatabase() {
    abstract fun dao(): ShopDao
    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE usuarios ADD COLUMN rol TEXT NOT NULL DEFAULT 'CLIENTE'")
                db.execSQL("ALTER TABLE productos ADD COLUMN imagenLocal TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE productos ADD COLUMN publicado INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE productos ADD COLUMN tallas TEXT NOT NULL DEFAULT 'XS,S,M,L,XL'")
                db.execSQL("ALTER TABLE pedidos ADD COLUMN estado TEXT NOT NULL DEFAULT 'Recibido'")
                db.execSQL("ALTER TABLE pedidos ADD COLUMN observacionesAdmin TEXT NOT NULL DEFAULT ''")
                db.execSQL("""UPDATE pedidos SET estado = COALESCE((SELECT CASE
                    WHEN envios.estado = 'En preparación' THEN 'Empaquetando'
                    WHEN envios.estado = 'Pendiente' THEN 'Recibido'
                    ELSE envios.estado END FROM envios WHERE envios.pedidoId = pedidos.id LIMIT 1), 'Recibido')""")
                db.execSQL("UPDATE envios SET estado = 'Empaquetando' WHERE estado = 'En preparación'")
                db.execSQL("UPDATE pedidos SET observacionesAdmin = COALESCE((SELECT observaciones FROM envios WHERE envios.pedidoId = pedidos.id LIMIT 1), '')")
            }
        }
        @Volatile private var instance: ShopDatabase? = null
        fun get(context: Context): ShopDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, ShopDatabase::class.java, "cloishop.db")
                .addMigrations(MIGRATION_1_2)
                .build().also { instance = it }
        }
    }
}
