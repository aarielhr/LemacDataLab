package com.example.lemacdatalab.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.lemacdatalab.data.model.RegistroAutoReporte

/**
 * ENTITY de Room: representa la tabla "registros" de la base de datos SQLite.
 * Cada propiedad es una columna; cada instancia, una fila.
 * Es distinta del modelo de dominio (RegistroAutoReporte) para que la capa de
 * almacenamiento pueda cambiar sin afectar a la interfaz.
 */
@Entity(tableName = "registros")
data class RegistroEntity(
    @PrimaryKey val id: String,
    val aliasUsuario: String,
    val ambito: String,
    val tipoActividad: String,
    val nivelIntensidad: Int,
    val desencadenanteEstrategia: String,
    val observacionesContexto: String,
    val fechaHora: Long,
    val latitud: Double?,
    val longitud: Double?
)

/** Entity (BD) -> modelo de dominio (lo que usan ViewModel y pantallas). */
fun RegistroEntity.toModel() = RegistroAutoReporte(
    id = id,
    aliasUsuario = aliasUsuario,
    ambito = ambito,
    tipoActividad = tipoActividad,
    nivelIntensidad = nivelIntensidad,
    desencadenanteEstrategia = desencadenanteEstrategia,
    observacionesContexto = observacionesContexto,
    fechaHora = fechaHora,
    latitud = latitud,
    longitud = longitud
)

/** Modelo de dominio -> Entity (lo que se guarda en la BD). */
fun RegistroAutoReporte.toEntity() = RegistroEntity(
    id = id,
    aliasUsuario = aliasUsuario,
    ambito = ambito,
    tipoActividad = tipoActividad,
    nivelIntensidad = nivelIntensidad,
    desencadenanteEstrategia = desencadenanteEstrategia,
    observacionesContexto = observacionesContexto,
    fechaHora = fechaHora,
    latitud = latitud,
    longitud = longitud
)
