package org.utl.cloishop.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Usuario::class, Direccion::class, Producto::class, CarritoItem::class,
    Pedido::class, DetallePedido::class, Envio::class, EstadoCatalogo::class], version = 3, exportSchema = true)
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
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE detalles_pedido_nuevo (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    pedidoId INTEGER NOT NULL, productoId INTEGER NOT NULL, nombre TEXT NOT NULL,
                    talla TEXT NOT NULL, cantidad INTEGER NOT NULL, precioCentavos INTEGER NOT NULL,
                    FOREIGN KEY(pedidoId) REFERENCES pedidos(id) ON UPDATE NO ACTION ON DELETE CASCADE)""")
                db.execSQL("INSERT INTO detalles_pedido_nuevo SELECT id, pedidoId, productoId, nombre, talla, cantidad, precioCentavos FROM detalles_pedido")
                db.execSQL("DROP TABLE detalles_pedido")
                db.execSQL("ALTER TABLE detalles_pedido_nuevo RENAME TO detalles_pedido")
                db.execSQL("CREATE INDEX index_detalles_pedido_pedidoId ON detalles_pedido(pedidoId)")
                db.execSQL("CREATE INDEX index_detalles_pedido_productoId ON detalles_pedido(productoId)")
                db.execSQL("CREATE TABLE estado_catalogo (id INTEGER NOT NULL PRIMARY KEY, siguienteId INTEGER NOT NULL)")
                db.execSQL("INSERT INTO estado_catalogo VALUES(1, MAX(13, (SELECT COALESCE(MAX(id), 0) + 1 FROM productos), (SELECT COALESCE(MAX(productoId), 0) + 1 FROM detalles_pedido)))")
            }
        }
        @Volatile private var instance: ShopDatabase? = null
        fun get(context: Context): ShopDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, ShopDatabase::class.java, "cloishop.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build().also { instance = it }
        }
    }
}
