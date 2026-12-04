package org.utl.cloishop

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.utl.cloishop.data.*

class ShopMigrationTest {
    @Test fun actualizarDesdeVersionUnoConservaCuentaCarritoYPedido() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-${System.nanoTime()}.db"
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        val schema = JSONObject(assets.open("org.utl.cloishop.data.ShopDatabase/1.json").bufferedReader().use { it.readText() }).getJSONObject("database")
        val helper = FrameworkSQLiteOpenHelperFactory().create(SupportSQLiteOpenHelper.Configuration.builder(context).name(name)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    val entities = schema.getJSONArray("entities")
                    for (i in 0 until entities.length()) {
                        val e = entities.getJSONObject(i)
                        db.execSQL(e.getString("createSql").replace("\${TABLE_NAME}", e.getString("tableName")))
                        val indexes = e.optJSONArray("indices")
                        for (j in 0 until (indexes?.length() ?: 0)) db.execSQL(indexes!!.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", e.getString("tableName")))
                    }
                    db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
                    db.execSQL("INSERT INTO room_master_table(id,identity_hash) VALUES(42,?)", arrayOf(schema.getString("identityHash")))
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }).build())
        val salt = PasswordHasher.salt()
        try {
            helper.writableDatabase.apply {
                execSQL("INSERT INTO usuarios VALUES(1,'Cliente anterior','anterior@prueba.com','',?,?)", arrayOf(PasswordHasher.hash("Prueba123", salt), salt))
                execSQL("INSERT INTO productos VALUES(1,'Prenda original','Descripción original','Playeras','Mujer',19900,'playera',123)")
                execSQL("INSERT INTO carrito VALUES(1,1,1,'M',2)")
                execSQL("INSERT INTO pedidos VALUES(1,1,1000,39800,'Dirección anterior','Nota anterior')")
                execSQL("INSERT INTO detalles_pedido VALUES(1,1,1,'Prenda original','M',2,19900)")
                execSQL("INSERT INTO envios VALUES(1,1,'Cloi Express','ANTERIOR-1','En preparación','Observación anterior')")
            }
        } finally { helper.close() }
        val db = Room.databaseBuilder(context, ShopDatabase::class.java, name).addMigrations(ShopDatabase.MIGRATION_1_2, ShopDatabase.MIGRATION_2_3).build()
        try {
            val repo = ShopRepository(db)
            assertEquals("CLIENTE", repo.login("anterior@prueba.com", "Prueba123").rol)
            assertEquals(2, repo.dao.carritoActual(1).single().cantidad)
            val p = repo.dao.pedido(1, 1)!!
            assertEquals("Empaquetando", p.estado)
            assertEquals("Nota anterior", p.pedido.nota)
            assertEquals("Observación anterior", p.pedido.observacionesAdmin)
            assertEquals("ANTERIOR-1", p.envios.single().guia)
            assertEquals(39800L, p.pedido.totalCentavos)
            assertTrue(repo.dao.producto(1)!!.publicado)
            repo.seed()
            assertTrue(repo.login(AdminAccount.EMAIL, AdminAccount.PASSWORD).esAdmin)
            assertEquals("Nota anterior", repo.dao.pedido(1, 1)?.pedido?.nota)
        } finally { db.close(); context.deleteDatabase(name) }
    }
}
