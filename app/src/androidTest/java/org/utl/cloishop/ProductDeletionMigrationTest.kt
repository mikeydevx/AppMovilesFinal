package org.utl.cloishop

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.utl.cloishop.data.*

class ProductDeletionMigrationTest {
    @Test fun versionDosPermiteBorrarSinPerderComprasNiRecrearPrendas() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "delete-migration-${System.nanoTime()}.db"
        val schema = JSONObject(InstrumentationRegistry.getInstrumentation().context.assets
            .open("org.utl.cloishop.data.ShopDatabase/2.json").bufferedReader().use { it.readText() }).getJSONObject("database")
        val helper = FrameworkSQLiteOpenHelperFactory().create(SupportSQLiteOpenHelper.Configuration.builder(context).name(name)
            .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    val entities = schema.getJSONArray("entities")
                    for (i in 0 until entities.length()) {
                        val e = entities.getJSONObject(i)
                        db.execSQL(e.getString("createSql").replace("\${TABLE_NAME}", e.getString("tableName")))
                        val indexes = e.optJSONArray("indices")
                        for (j in 0 until (indexes?.length() ?: 0)) db.execSQL(indexes!!.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", e.getString("tableName")))
                    }
                    db.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
                    db.execSQL("INSERT INTO room_master_table VALUES(42,?)", arrayOf(schema.getString("identityHash")))
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }).build())
        val salt = PasswordHasher.salt()
        try {
            helper.writableDatabase.apply {
                execSQL("INSERT INTO usuarios(id,nombre,correo,telefono,passwordHash,salt) VALUES(1,'Cliente','migracion@prueba.com','',?,?)", arrayOf(PasswordHasher.hash("Prueba123", salt), salt))
                execSQL("INSERT INTO productos(id,nombre,descripcion,categoria,genero,precioCentavos,estilo,tono) VALUES(20,'Prenda anterior','Descripción anterior','Playeras','Mujer',29900,'playera',123)")
                execSQL("INSERT INTO carrito VALUES(1,1,20,'M',1)")
                execSQL("INSERT INTO pedidos(id,usuarioId,fecha,totalCentavos,direccion,nota,estado) VALUES(1,1,1000,29900,'Dirección anterior','Nota','Enviado')")
                execSQL("INSERT INTO detalles_pedido VALUES(1,1,20,'Prenda anterior','M',1,29900)")
                execSQL("INSERT INTO envios VALUES(1,1,'Cloi Express','GUIA-20','Enviado','En tránsito')")
            }
        } finally { helper.close() }
        fun abrir() = Room.databaseBuilder(context, ShopDatabase::class.java, name).addMigrations(ShopDatabase.MIGRATION_2_3).build()
        var db = abrir()
        try {
            var repo = ShopRepository(db)
            repo.seed()
            assertEquals(1L, repo.login("migracion@prueba.com", "Prueba123").id)
            val admin = repo.login(AdminAccount.EMAIL, AdminAccount.PASSWORD)
            repo.eliminarProducto(admin.id, 20)
            assertTrue(repo.dao.carritoActual(1).isEmpty())
            assertEquals("Prenda anterior", repo.dao.pedido(1, 1)!!.detalles.single().nombre)
            assertEquals("GUIA-20", repo.dao.pedido(1, 1)!!.envios.single().guia)
            db.close(); db = abrir(); repo = ShopRepository(db); repo.seed()
            assertTrue(repo.dao.productosAdmin().first().isEmpty())
            assertEquals(29900L, repo.dao.pedido(1, 1)!!.pedido.totalCentavos)
            assertEquals(21L, repo.dao.estadoCatalogo()!!.siguienteId)
        } finally { db.close(); context.deleteDatabase(name) }
    }
}
