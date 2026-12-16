package com.example.evaluacion2.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SeguimientoDao {

    // Historial de una oportunidad: lo más reciente primero
    @Query("SELECT * FROM seguimientos WHERE oportunidadId = :oportunidadId ORDER BY fecha DESC, id DESC")
    fun observarPorOportunidad(oportunidadId: Int): Flow<List<SeguimientoEntity>>

    // Todos los seguimientos (para calcular alertas de seguimientos atrasados o próximos)
    @Query("SELECT * FROM seguimientos ORDER BY fecha DESC, id DESC")
    fun observarTodos(): Flow<List<SeguimientoEntity>>

    @Query("SELECT * FROM seguimientos WHERE id = :id")
    suspend fun obtenerPorId(id: Int): SeguimientoEntity?

    @Insert
    suspend fun insertar(seguimiento: SeguimientoEntity): Long

    @Update
    suspend fun actualizar(seguimiento: SeguimientoEntity)

    @Delete
    suspend fun eliminar(seguimiento: SeguimientoEntity)

    @Query("DELETE FROM seguimientos WHERE oportunidadId = :oportunidadId")
    suspend fun eliminarPorOportunidad(oportunidadId: Int)
}
