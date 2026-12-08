package com.example.lemacdatalab.data.repository

import com.example.lemacdatalab.data.local.SeedData
import com.example.lemacdatalab.data.local.dao.RegistroDao
import com.example.lemacdatalab.data.local.entity.toEntity
import com.example.lemacdatalab.data.local.entity.toModel
import com.example.lemacdatalab.data.model.RegistroAutoReporte
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * REPOSITORY: único punto por el que el ViewModel accede a los registros.
 * El ViewModel no sabe si detrás hay Room, memoria o una API.
 */
interface RegistroRepository {
    /** Flujo que emite la lista completa cada vez que cambia el almacenamiento. */
    fun observarRegistros(): Flow<List<RegistroAutoReporte>>
    suspend fun insertar(registro: RegistroAutoReporte)
    suspend fun actualizar(registro: RegistroAutoReporte)
    suspend fun eliminar(id: String)
}

/** Implementación real: persiste en la base de datos Room mediante el DAO. */
class RoomRegistroRepository(private val dao: RegistroDao) : RegistroRepository {
    override fun observarRegistros(): Flow<List<RegistroAutoReporte>> =
        dao.observarTodos().map { entidades -> entidades.map { it.toModel() } }

    override suspend fun insertar(registro: RegistroAutoReporte) = dao.insertar(registro.toEntity())

    override suspend fun actualizar(registro: RegistroAutoReporte) = dao.actualizar(registro.toEntity())

    override suspend fun eliminar(id: String) = dao.eliminarPorId(id)
}

/** Implementación en memoria: para tests y previews (no necesita Android ni Room). */
class InMemoryRegistroRepository(
    datos: List<RegistroAutoReporte> = SeedData.registrosIniciales
) : RegistroRepository {
    private val estado = MutableStateFlow(datos)

    override fun observarRegistros(): Flow<List<RegistroAutoReporte>> =
        estado.map { lista -> lista.sortedByDescending { it.fechaHora } }

    override suspend fun insertar(registro: RegistroAutoReporte) {
        estado.update { it + registro }
    }

    override suspend fun actualizar(registro: RegistroAutoReporte) {
        estado.update { lista -> lista.map { if (it.id == registro.id) registro else it } }
    }

    override suspend fun eliminar(id: String) {
        estado.update { lista -> lista.filterNot { it.id == id } }
    }
}
