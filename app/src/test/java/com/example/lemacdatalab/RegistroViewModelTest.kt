package com.example.lemacdatalab

import com.example.lemacdatalab.data.model.Ambitos
import com.example.lemacdatalab.data.repository.InMemoryRegistroRepository
import com.example.lemacdatalab.data.repository.RegistroRepository
import com.example.lemacdatalab.ui.viewmodel.RegistroViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

/**
 * Pruebas unitarias para RegistroViewModel.
 * Verifica validaciones de formulario, reglas de negocio de dominio y resolución de fallas.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RegistroViewModelTest {

    private lateinit var repository: InMemoryRegistroRepository
    private lateinit var viewModel: RegistroViewModel

    @Before
    fun setUp() {
        // viewModelScope usa Dispatchers.Main; en tests se reemplaza por uno que ejecuta de inmediato
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = InMemoryRegistroRepository()
        viewModel = RegistroViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /**
     * PRUEBA 2: CASO INVÁLIDO O DE BORDE
     * - Función probada: RegistroViewModel.validarYGuardar()
     * - Datos de entrada: Formulario con tipoActividad = "" (vacío).
     * - Resultado esperado: La función devuelve false, genera un mensaje de error y no incrementa los registros.
     * - Assert utilizado: assertFalse(resultado), assertNotNull(tipoActividadError), assertEquals(cantidadInicial, ...)
     * - Comportamiento verificado: Bloqueo de guardado cuando falta el campo obligatorio de tipo de actividad.
     * - Importancia: Evita la creación de entradas incompletas o vacías en la base de datos.
     */
    @Test
    fun `tipo de actividad vacio muestra error y no guarda`() {
        val cantidadInicial = viewModel.registros.value.size

        val resultado = viewModel.validarYGuardar()

        assertFalse(resultado)
        assertNotNull(viewModel.formUiState.value.tipoActividadError)
        assertEquals(cantidadInicial, viewModel.registros.value.size)
    }

    /**
     * PRUEBA REGLA DE DOMINIO: HABILIDADES DBT
     * - Función probada: RegistroViewModel.validarYGuardar()
     * - Datos de entrada: ámbito = HABILIDADES_DBT, tipoActividad = "Mente Sabia", desencadenante = ""
     * - Resultado esperado: false (error de regla de negocio en desencadenante).
     * - Assert utilizado: assertFalse(), assertNotNull()
     * - Comportamiento verificado: Exigencia de desencadenante en DBT.
     */
    @Test
    fun `DBT sin desencadenante muestra error de regla de dominio`() {
        viewModel.onAmbitoChanged(Ambitos.HABILIDADES_DBT)
        viewModel.onTipoActividadChanged("Mente Sabia")

        assertFalse(viewModel.validarYGuardar())
        assertNotNull(viewModel.formUiState.value.desencadenanteError)
    }

    /**
     * PRUEBA REGLA DE DOMINIO: ADICCIONES
     * - Función probada: RegistroViewModel.validarYGuardar()
     * - Datos de entrada: ámbito = ADICCIONES, tipoActividad = "Control de Craving", desencadenante = ""
     * - Resultado esperado: false (error de regla de negocio en desencadenante).
     * - Assert utilizado: assertFalse(), assertNotNull()
     */
    @Test
    fun `Adicciones sin desencadenante muestra error de regla de dominio`() {
        viewModel.onAmbitoChanged(Ambitos.ADICCIONES)
        viewModel.onTipoActividadChanged("Control de Craving / Impulso")

        assertFalse(viewModel.validarYGuardar())
        assertNotNull(viewModel.formUiState.value.desencadenanteError)
    }

    /**
     * PRUEBA REGLA DE DOMINIO: NEURODESARROLLO
     * - Función probada: RegistroViewModel.validarYGuardar()
     * - Datos de entrada: ámbito = NEURODESARROLLO, tipoActividad = "Pausa de autorregulación", desencadenante = ""
     * - Resultado esperado: true (Neurodesarrollo no exige desencadenante obligatoriamente).
     * - Assert utilizado: assertTrue(), assertNull()
     */
    @Test
    fun `Neurodesarrollo no exige desencadenante`() {
        viewModel.onAmbitoChanged(Ambitos.NEURODESARROLLO)
        viewModel.onTipoActividadChanged("Pausa de autorregulación")

        assertTrue(viewModel.validarYGuardar())
        assertNull(viewModel.formUiState.value.desencadenanteError)
    }

    /**
     * PRUEBA 1: CASO VÁLIDO
     * - Función probada: RegistroViewModel.validarYGuardar()
     * - Datos de entrada: Datos completos y válidos en ámbito DBT con coordenadas GPS.
     * - Resultado esperado: true (El registro se crea, se agrega al inicio de la lista y se persiste).
     * - Assert utilizado: assertTrue(), assertNotNull(), assertEquals()
     * - Comportamiento verificado: Correcto procesamiento, creación de ID y almacenamiento.
     * - Importancia: Garantiza que la funcionalidad principal de guardado opere sin fallos.
     */
    @Test
    fun `datos validos agregan el registro al inicio y lo persisten`() {
        val cantidadInicial = viewModel.registros.value.size
        viewModel.onAmbitoChanged(Ambitos.HABILIDADES_DBT)
        viewModel.onTipoActividadChanged("Mente Sabia")
        viewModel.onDesencadenanteChanged("Discusión en el trabajo")
        viewModel.onNivelIntensidadChanged(9f)
        viewModel.onUbicacionObtenida(-34.9011, -56.1645)

        assertTrue(viewModel.validarYGuardar())

        val nuevoId = viewModel.formUiState.value.registroCreadoId
        assertNotNull(nuevoId)
        assertEquals(cantidadInicial + 1, viewModel.registros.value.size)
        val registroCreado = viewModel.registros.value.first()
        assertEquals(nuevoId, registroCreado.id)
        assertEquals(9, registroCreado.nivelIntensidad)
        assertEquals(-34.9011, registroCreado.latitud!!, 0.0001)
        assertEquals(-56.1645, registroCreado.longitud!!, 0.0001)

        // Un ViewModel nuevo sobre el mismo repositorio ve el registro guardado
        assertNotNull(RegistroViewModel(repository).getRegistroById(nuevoId!!))
    }

    /**
     * PRUEBA CON MOCKITO (VERIFICACIÓN DE COMPORTAMIENTO CON MOCK):
     * - Función probada: RegistroViewModel.validarYGuardar()
     * - Objeto simulado con Mockito: RegistroRepository (mock)
     * - Comportamiento verificado: Se simula la carga del repositorio y se comprueba mediante `verify`
     *   que el método `insertar()` se invoque exactamente 1 vez con el nuevo registro al ingresar datos válidos.
     * - Importancia: Demuestra la verificación de interacción de llamadas a métodos externos usando Mockito.
     */
    @Test
    fun `datos validos guardan y verifican llamada al repositorio utilizando Mockito`() = runTest {
        val repositoryMock = mock<RegistroRepository>()
        whenever(repositoryMock.observarRegistros()).thenReturn(flowOf(emptyList()))
        val customViewModel = RegistroViewModel(repositoryMock)

        customViewModel.onAmbitoChanged(Ambitos.HABILIDADES_DBT)
        customViewModel.onTipoActividadChanged("Mente Sabia")
        customViewModel.onDesencadenanteChanged("Discusión en el trabajo")
        customViewModel.onNivelIntensidadChanged(8f)

        assertTrue(customViewModel.validarYGuardar())

        // Verificación con Mockito: el repositorio fue llamado exactamente 1 vez para insertar
        verify(repositoryMock, times(1)).insertar(any())
    }

    /**
     * PRUEBA UPDATE DEL CRUD
     * - Función probada: RegistroViewModel.validarYGuardar() en modo edición
     * - Datos de entrada: un registro existente cargado en el formulario y con el tipo de actividad modificado.
     * - Resultado esperado: se actualiza el mismo registro (mismo id), sin duplicarlo ni cambiar su fecha.
     * - Assert utilizado: assertEquals(cantidad, ...), assertEquals(nuevoTipo, ...)
     */
    @Test
    fun `editar actualiza el registro existente sin duplicarlo`() {
        val original = viewModel.registros.value.first()
        val cantidadInicial = viewModel.registros.value.size

        viewModel.cargarParaEdicion(original.id)
        viewModel.onTipoActividadChanged("Tipo editado")
        assertTrue(viewModel.validarYGuardar())

        assertEquals(cantidadInicial, viewModel.registros.value.size)
        val editado = viewModel.getRegistroById(original.id)!!
        assertEquals("Tipo editado", editado.tipoActividad)
        assertEquals(original.fechaHora, editado.fechaHora)
    }

    /**
     * PRUEBA 3: DETECCIÓN Y CORRECCIÓN DE ERROR / CASO DE BORDE
     * - Función probada: RegistroViewModel.onNivelIntensidadChanged(intensidad)
     * - Datos de entrada: Float.NaN (valor numérico no válido o Indefinido).
     * - Resultado esperado: La función reemplaza Float.NaN por 5f (valor por defecto dentro del rango válido [1..10]).
     * - Assert utilizado: assertEquals(5f, viewModel.formUiState.value.nivelIntensidad, 0f)
     * - Comportamiento verificado: Protección de límites numéricos contra valores NaN en el slider.
     * - Importancia: Previene la corrupción del modelo donde Float.NaN.toInt() producía 0, fuera del rango 1..10.
     */
    @Test
    fun `deteccion y correccion de error - valor NaN en intensidad asigna valor por defecto dentro del rango`() {
        viewModel.onNivelIntensidadChanged(Float.NaN)

        assertEquals(5f, viewModel.formUiState.value.nivelIntensidad, 0f)
    }

    /**
     * PRUEBA DE LÍMITES NUMÉRICOS DE INTENSIDAD
     * - Función probada: RegistroViewModel.onNivelIntensidadChanged(intensidad)
     * - Datos de entrada: 42f (exceso superior) y -3f (exceso inferior).
     * - Resultado esperado: Acotado estrictamente entre 1f y 10f.
     * - Assert utilizado: assertEquals(10f, ...), assertEquals(1f, ...)
     */
    @Test
    fun `la intensidad se limita al rango 1 a 10`() {
        viewModel.onNivelIntensidadChanged(42f)
        assertEquals(10f, viewModel.formUiState.value.nivelIntensidad, 0f)

        viewModel.onNivelIntensidadChanged(-3f)
        assertEquals(1f, viewModel.formUiState.value.nivelIntensidad, 0f)
    }

    /**
     * PRUEBA DE ESTADO GPS
     * - Función probada: onObteniendoUbicacionChanged, onUbicacionError, onUbicacionObtenida, onLimpiarUbicacion
     * - Datos de entrada: Coordenadas y mensajes de estado.
     * - Resultado esperado: La UI reacciona y refleja los cambios de ubicación.
     */
    @Test
    fun `gestion de estado de ubicacion GPS funciona correctamente`() {
        viewModel.onObteniendoUbicacionChanged(true)
        assertTrue(viewModel.formUiState.value.obteniendoUbicacion)

        viewModel.onUbicacionError("Sin señal GPS")
        assertFalse(viewModel.formUiState.value.obteniendoUbicacion)
        assertEquals("Sin señal GPS", viewModel.formUiState.value.ubicacionError)

        viewModel.onUbicacionObtenida(-34.90, -56.16)
        assertFalse(viewModel.formUiState.value.obteniendoUbicacion)
        assertNull(viewModel.formUiState.value.ubicacionError)
        assertEquals(-34.90, viewModel.formUiState.value.latitud!!, 0.001)
        assertEquals(-56.16, viewModel.formUiState.value.longitud!!, 0.001)

        viewModel.onLimpiarUbicacion()
        assertNull(viewModel.formUiState.value.latitud)
        assertNull(viewModel.formUiState.value.longitud)
    }

    /**
     * PRUEBA OPERACIÓN DELETE DEL CRUD
     * - Función probada: RegistroViewModel.eliminarRegistro(id)
     * - Datos de entrada: ID de un registro existente.
     * - Resultado esperado: El registro es eliminado de la lista y no se encuentra al buscarlo.
     * - Assert utilizado: assertNull(viewModel.getRegistroById(id))
     */
    @Test
    fun `eliminar quita el registro`() {
        val id = viewModel.registros.value.first().id

        viewModel.eliminarRegistro(id)

        assertNull(viewModel.getRegistroById(id))
    }

    /**
     * PRUEBA DE PERSISTENCIA TRAS VACIAR LISTA
     * - Función probada: RegistroViewModel.eliminarRegistro(id)
     * - Datos de entrada: Eliminación de todos los elementos.
     * - Resultado esperado: La lista queda vacía y no reaparecen datos de ejemplo.
     * - Assert utilizado: assertTrue(lista.isEmpty())
     */
    @Test
    fun `borrar todos los registros no hace reaparecer los de ejemplo`() {
        viewModel.registros.value.map { it.id }.forEach { viewModel.eliminarRegistro(it) }

        assertTrue(viewModel.registros.value.isEmpty())
        assertTrue(RegistroViewModel(repository).registros.value.isEmpty())
    }

    /**
     * PRUEBA DE REINICIO AL CAMBIAR ÁMBITO
     * - Función probada: RegistroViewModel.onAmbitoChanged(nuevoAmbito)
     * - Datos de entrada: Cambiar el ámbito seleccionado.
     * - Resultado esperado: El campo tipoActividad se limpia a "".
     * - Assert utilizado: assertEquals("", ...)
     */
    @Test
    fun `cambiar de ambito limpia el tipo de actividad`() {
        viewModel.onTipoActividadChanged("Algo")
        viewModel.onAmbitoChanged(Ambitos.ESTADO_ANIMO)

        assertEquals("", viewModel.formUiState.value.tipoActividad)
    }
}
