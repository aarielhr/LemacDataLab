package com.example.lemacdatalab

import com.example.lemacdatalab.data.local.entity.toEntity
import com.example.lemacdatalab.data.local.entity.toModel
import com.example.lemacdatalab.data.model.Ambitos
import com.example.lemacdatalab.data.model.RegistroAutoReporte
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pruebas de la conversión Entity (Room) <-> modelo de dominio.
 * - Función probada: RegistroAutoReporte.toEntity() y RegistroEntity.toModel()
 * - Resultado esperado: convertir ida y vuelta no pierde ni cambia ningún dato.
 * - Si falla: se estaría guardando o leyendo mal algún campo de la base de datos.
 */
class RegistroEntityMapperTest {

    private val registro = RegistroAutoReporte(
        id = "r-1",
        aliasUsuario = "Usuario_Prueba_01",
        ambito = Ambitos.HABILIDADES_DBT,
        tipoActividad = "Mente Sabia",
        nivelIntensidad = 7,
        desencadenanteEstrategia = "Discusión",
        observacionesContexto = "Nota",
        fechaHora = 1_700_000_000_000L,
        latitud = -33.04,
        longitud = -71.62
    )

    @Test
    fun `ida y vuelta conserva todos los campos`() {
        assertEquals(registro, registro.toEntity().toModel())
    }

    @Test
    fun `sin ubicacion las coordenadas quedan nulas`() {
        val sinGps = registro.copy(latitud = null, longitud = null)

        val resultado = sinGps.toEntity().toModel()

        assertNull(resultado.latitud)
        assertNull(resultado.longitud)
    }

    @Test
    fun `la entity copia el id que sera la clave primaria`() {
        assertEquals("r-1", registro.toEntity().id)
    }
}
