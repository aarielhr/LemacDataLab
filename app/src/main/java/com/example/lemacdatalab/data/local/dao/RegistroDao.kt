package com.example.lemacdatalab.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.lemacdatalab.data.local.entity.RegistroEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO: define las operaciones sobre la tabla "registros"
 * Room genera la implementación en tiempo de compilacion
 */
@Dao
interface RegistroDao {

    /** recuperacion: todos los registros, el más reciente primero. */
    @Query("SELECT * FROM registros ORDER BY fechaHora DESC")
    fun observarTodos(): Flow<List<RegistroEntity>>

    /** almacenamiento: inserta un registro nuevo (si el id ya existe, lo reemplaza). */
    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insertar(registro: RegistroEntity)

    /** actualizacion: modifica la fila cuyo id coincide con el de la entidad. */
    @Update
    suspend fun actualizar(registro: RegistroEntity)

    /** eliminacion por id. */
    @Query("DELETE FROM registros WHERE id = :id")
    suspend fun eliminarPorId(id: String)
}
