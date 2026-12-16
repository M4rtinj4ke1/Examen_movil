package com.example.evaluacion2.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SesionDao {

    // Flow: la app reacciona sola cuando se inicia o se cierra la sesión
    @Query("SELECT * FROM sesion WHERE id = 1")
    fun observar(): Flow<SesionEntity?>

    @Query("SELECT * FROM sesion WHERE id = 1")
    suspend fun obtener(): SesionEntity?

    // REPLACE: si ya había una sesión, la reemplaza (siempre id = 1)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(sesion: SesionEntity)

    @Query("DELETE FROM sesion")
    suspend fun cerrar()
}
