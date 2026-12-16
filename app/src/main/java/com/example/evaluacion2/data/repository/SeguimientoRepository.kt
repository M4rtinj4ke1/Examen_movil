package com.example.evaluacion2.data.repository

import com.example.evaluacion2.data.local.ResultadoDao
import com.example.evaluacion2.data.local.ResultadoEntity
import com.example.evaluacion2.data.local.SeguimientoDao
import com.example.evaluacion2.data.local.SeguimientoEntity
import kotlinx.coroutines.flow.Flow

/**
 * Repositorio de la gestión comercial de cada oportunidad: seguimientos (historial)
 * y resultado de la activación. Se guardan en Room (almacenamiento local), porque son
 * registros de trabajo del ejecutivo que deben poder consultarse aunque no haya conexión.
 */
class SeguimientoRepository(
    private val seguimientoDao: SeguimientoDao,
    private val resultadoDao: ResultadoDao
) {

    val todos: Flow<List<SeguimientoEntity>> = seguimientoDao.observarTodos()

    fun historial(oportunidadId: Int): Flow<List<SeguimientoEntity>> =
        seguimientoDao.observarPorOportunidad(oportunidadId)

    suspend fun obtener(id: Int): SeguimientoEntity? = seguimientoDao.obtenerPorId(id)

    suspend fun guardar(seguimiento: SeguimientoEntity) {
        if (seguimiento.id == 0) seguimientoDao.insertar(seguimiento) else seguimientoDao.actualizar(seguimiento)
    }

    suspend fun eliminar(seguimiento: SeguimientoEntity) = seguimientoDao.eliminar(seguimiento)

    // Registra automáticamente un cambio de estado en el historial
    suspend fun registrarCambioEstado(
        oportunidadId: Int, usuarioNombre: String, estadoAnterior: String?, estadoNuevo: String, fecha: String
    ) {
        val resultado = if (estadoAnterior == null) "Oportunidad registrada como \"$estadoNuevo\""
        else "Estado cambiado de \"$estadoAnterior\" a \"$estadoNuevo\""
        seguimientoDao.insertar(
            SeguimientoEntity(
                oportunidadId = oportunidadId,
                usuarioNombre = usuarioNombre,
                tipoAccion = "Cambio de estado",
                fecha = fecha,
                resultado = resultado,
                esCambioEstado = true
            )
        )
    }

    // ---------- Resultado de la activación ----------

    fun resultado(oportunidadId: Int): Flow<ResultadoEntity?> = resultadoDao.observar(oportunidadId)

    suspend fun obtenerResultado(oportunidadId: Int): ResultadoEntity? = resultadoDao.obtener(oportunidadId)

    suspend fun guardarResultado(resultado: ResultadoEntity) = resultadoDao.guardar(resultado)

    // Al eliminar una oportunidad se borra también su historial y su resultado
    suspend fun eliminarDeOportunidad(oportunidadId: Int) {
        seguimientoDao.eliminarPorOportunidad(oportunidadId)
        resultadoDao.eliminar(oportunidadId)
    }
}
