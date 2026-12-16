package com.example.evaluacion2.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ResultadoDao {

    @Query("SELECT * FROM resultados WHERE oportunidadId = :oportunidadId")
    fun observar(oportunidadId: Int): Flow<ResultadoEntity?>

    @Query("SELECT * FROM resultados WHERE oportunidadId = :oportunidadId")
    suspend fun obtener(oportunidadId: Int): ResultadoEntity?

    // REPLACE: si ya existía el resultado de esa oportunidad, lo actualiza
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(resultado: ResultadoEntity)

    @Query("DELETE FROM resultados WHERE oportunidadId = :oportunidadId")
    suspend fun eliminar(oportunidadId: Int)
}
