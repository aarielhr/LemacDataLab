package com.example.lemacdatalab.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.core.content.contentValuesOf
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.lemacdatalab.data.local.dao.RegistroDao
import com.example.lemacdatalab.data.local.entity.RegistroEntity
import com.example.lemacdatalab.data.local.entity.toEntity

/**
 * Base de datos Room para el autorreporte.
 * Declara qué Entities contiene y expone los DAO.
 */
@Database(entities = [RegistroEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun registroDao(): RegistroDao

    companion object {
        private const val NOMBRE_BD = "lemacdatalab.db"

        @Volatile
        private var instancia: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: construir(context.applicationContext).also { instancia = it }
            }

        private fun construir(appContext: Context): AppDatabase =
            Room.databaseBuilder(appContext, AppDatabase::class.java, NOMBRE_BD)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        SeedData.registrosIniciales.forEach { registro ->
                            db.insert("registros", SQLiteDatabase.CONFLICT_REPLACE, valores(registro.toEntity()))
                        }
                    }
                })
                .build()

        private fun valores(e: RegistroEntity) = contentValuesOf(
            "id" to e.id,
            "aliasUsuario" to e.aliasUsuario,
            "ambito" to e.ambito,
            "tipoActividad" to e.tipoActividad,
            "nivelIntensidad" to e.nivelIntensidad,
            "desencadenanteEstrategia" to e.desencadenanteEstrategia,
            "observacionesContexto" to e.observacionesContexto,
            "fechaHora" to e.fechaHora,
            "latitud" to e.latitud,
            "longitud" to e.longitud
        )
    }
}
