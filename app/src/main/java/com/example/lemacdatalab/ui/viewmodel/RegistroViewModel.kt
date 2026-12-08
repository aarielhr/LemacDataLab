package com.example.lemacdatalab.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lemacdatalab.data.model.Ambitos
import com.example.lemacdatalab.data.model.RegistroAutoReporte
import com.example.lemacdatalab.data.repository.InMemoryRegistroRepository
import com.example.lemacdatalab.data.repository.RegistroRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class RegistroViewModel(
    private val repository: RegistroRepository = InMemoryRegistroRepository()
) : ViewModel() {

    private val _formUiState = MutableStateFlow(RegistroFormUiState())
    val formUiState: StateFlow<RegistroFormUiState> = _formUiState.asStateFlow()

    private val _filtroAmbito = MutableStateFlow("Todos")
    val filtroAmbito: StateFlow<String> = _filtroAmbito.asStateFlow()

    // La lista viene de Room (vía Repository) como Flow: cada insert/update/delete
    // vuelve a emitir la lista y la interfaz se recompone sola.
    val registros: StateFlow<List<RegistroAutoReporte>> = repository.observarRegistros()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun prepararNuevoFormulario(aliasActual: String) {
        _formUiState.value = RegistroFormUiState(aliasUsuario = aliasActual)
    }

    fun cargarParaEdicion(registroId: String) {
        val registro = getRegistroById(registroId) ?: return
        _formUiState.value = RegistroFormUiState(
            idParaEditar = registro.id,
            aliasUsuario = registro.aliasUsuario,
            ambitoSeleccionado = registro.ambito,
            tipoActividad = registro.tipoActividad,
            nivelIntensidad = registro.nivelIntensidad.toFloat(),
            desencadenanteEstrategia = registro.desencadenanteEstrategia,
            observacionesContexto = registro.observacionesContexto,
            latitud = registro.latitud,
            longitud = registro.longitud
        )
    }

    fun onAmbitoChanged(nuevoAmbito: String) {
        _formUiState.update {
            it.copy(
                ambitoSeleccionado = nuevoAmbito,
                tipoActividad = "", // Limpiar tipo al cambiar ámbito
                tipoActividadError = null,
                desencadenanteError = null
            )
        }
    }

    fun onTipoActividadChanged(tipo: String) {
        _formUiState.update { it.copy(tipoActividad = tipo, tipoActividadError = null) }
    }

    fun onNivelIntensidadChanged(intensidad: Float) {
        // Corrección de error/bug: Float.NaN.coerceIn(1f, 10f) devuelve NaN en Kotlin,
        // lo que convertía la intensidad a 0. Se asegura el rango válido [1f, 10f] o 5f por defecto.
        val nivelSeguro = if (intensidad.isNaN()) 5f else intensidad.coerceIn(1f, 10f)
        _formUiState.update { it.copy(nivelIntensidad = nivelSeguro) }
    }

    fun onDesencadenanteChanged(desencadenante: String) {
        _formUiState.update { it.copy(desencadenanteEstrategia = desencadenante, desencadenanteError = null) }
    }

    fun onObservacionesChanged(obs: String) {
        _formUiState.update { it.copy(observacionesContexto = obs) }
    }

    fun onUbicacionObtenida(lat: Double, lon: Double) {
        _formUiState.update {
            it.copy(
                latitud = lat,
                longitud = lon,
                obteniendoUbicacion = false,
                ubicacionError = null
            )
        }
    }

    fun onUbicacionError(mensaje: String) {
        _formUiState.update {
            it.copy(
                obteniendoUbicacion = false,
                ubicacionError = mensaje
            )
        }
    }

    fun onObteniendoUbicacionChanged(obteniendo: Boolean) {
        _formUiState.update {
            it.copy(
                obteniendoUbicacion = obteniendo,
                ubicacionError = if (obteniendo) null else it.ubicacionError
            )
        }
    }

    fun onLimpiarUbicacion() {
        _formUiState.update {
            it.copy(
                latitud = null,
                longitud = null,
                ubicacionError = null
            )
        }
    }

    fun setFiltroAmbito(filtro: String) {
        _filtroAmbito.value = filtro
    }

    fun validarYGuardar(): Boolean {
        val currentState = _formUiState.value
        var hasError = false
        var tipoErr: String? = null
        var desencadenanteErr: String? = null

        // Validación 1: el tipo de actividad es obligatorio
        if (currentState.tipoActividad.isBlank()) {
            tipoErr = "Debe seleccionar o ingresar el tipo de actividad u habilidad"
            hasError = true
        }

        // Validación 2 (regla de dominio): desencadenante/estrategia obligatorio en DBT y Adicciones
        if ((currentState.ambitoSeleccionado == Ambitos.HABILIDADES_DBT ||
                    currentState.ambitoSeleccionado == Ambitos.ADICCIONES) &&
            currentState.desencadenanteEstrategia.isBlank()
        ) {
            desencadenanteErr = "Para ${currentState.ambitoSeleccionado} es obligatorio registrar la situación, desencadenante o acción protectora"
            hasError = true
        }

        if (hasError) {
            _formUiState.update {
                it.copy(tipoActividadError = tipoErr, desencadenanteError = desencadenanteErr)
            }
            return false
        }

        val registroExistente = if (currentState.idParaEditar != null) getRegistroById(currentState.idParaEditar) else null

        val registroProcesado = RegistroAutoReporte(
            id = registroExistente?.id ?: UUID.randomUUID().toString(),
            aliasUsuario = currentState.aliasUsuario.ifBlank { "Usuario_Prueba_01" },
            ambito = currentState.ambitoSeleccionado,
            tipoActividad = currentState.tipoActividad.trim(),
            nivelIntensidad = currentState.nivelIntensidad.toInt(),
            desencadenanteEstrategia = currentState.desencadenanteEstrategia.trim(),
            observacionesContexto = currentState.observacionesContexto.trim(),
            fechaHora = registroExistente?.fechaHora ?: System.currentTimeMillis(),
            latitud = currentState.latitud,
            longitud = currentState.longitud
        )

        viewModelScope.launch {
            if (registroExistente != null) {
                repository.actualizar(registroProcesado)
            } else {
                repository.insertar(registroProcesado)
            }
        }

        _formUiState.update {
            RegistroFormUiState(
                aliasUsuario = currentState.aliasUsuario,
                ambitoSeleccionado = currentState.ambitoSeleccionado,
                mensajeExito = if (registroExistente != null)
                    "¡Registro en '${registroProcesado.ambito}' actualizado exitosamente!"
                else
                    "¡Registro en '${registroProcesado.ambito}' guardado exitosamente!",
                registroCreadoId = registroProcesado.id
            )
        }
        return true
    }

    fun eliminarRegistro(id: String) {
        viewModelScope.launch { repository.eliminar(id) }
    }

    fun limpiarMensajeExito() {
        _formUiState.update { it.copy(mensajeExito = null, registroCreadoId = null) }
    }

    fun getRegistroById(id: String): RegistroAutoReporte? = registros.value.find { it.id == id }
}
