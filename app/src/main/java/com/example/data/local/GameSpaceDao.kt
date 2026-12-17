package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

import androidx.room.Transaction

@Dao
interface GameSpaceDao {
  @Query("SELECT * FROM games WHERE isPinnedToSpace = 1 ORDER BY lastPlayedAt DESC, displayName ASC")
  fun observePinnedGames(): Flow<List<GameEntryEntity>>

  @Query("SELECT * FROM games")
  fun observeAllStoredGames(): Flow<List<GameEntryEntity>>

  @Query("SELECT * FROM games WHERE packageName = :packageName LIMIT 1")
  suspend fun getGameByPackage(packageName: String): GameEntryEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertGame(game: GameEntryEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertGamesIfAbsent(games: List<GameEntryEntity>)

  @Update
  suspend fun updateGame(game: GameEntryEntity)

  @Query("UPDATE games SET isPinnedToSpace = :pinned WHERE packageName = :packageName")
  suspend fun setPinned(packageName: String, pinned: Boolean)

  @Query(
    "UPDATE games SET sessionCount = sessionCount + 1, lastPlayedAt = :timestamp, totalPlaySeconds = totalPlaySeconds + :addedSeconds WHERE packageName = :packageName"
  )
  suspend fun recordLaunchSession(packageName: String, timestamp: Long, addedSeconds: Long = 0L)

  @Query("SELECT * FROM touch_profiles ORDER BY createdAt DESC")
  fun observeTouchProfiles(): Flow<List<TouchProfileEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTouchProfile(profile: TouchProfileEntity): Long

  @Query("DELETE FROM touch_profiles WHERE id = :id")
  suspend fun deleteTouchProfile(id: Int)

  @Query("SELECT COUNT(*) FROM touch_profiles")
  suspend fun countTouchProfiles(): Int

  @Query("SELECT * FROM macros ORDER BY createdAt DESC")
  fun observeMacros(): Flow<List<MacroEntity>>

  @Query("SELECT * FROM macro_steps ORDER BY macroId ASC, stepOrder ASC")
  fun observeAllMacroSteps(): Flow<List<MacroStepEntity>>

  @Query("SELECT * FROM macro_steps WHERE macroId = :macroId ORDER BY stepOrder ASC")
  suspend fun getStepsForMacro(macroId: Int): List<MacroStepEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMacro(macro: MacroEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMacroSteps(steps: List<MacroStepEntity>)

  @Query("DELETE FROM macro_steps WHERE macroId = :macroId")
  suspend fun deleteStepsForMacro(macroId: Int)

  @Query("DELETE FROM macros WHERE id = :macroId")
  suspend fun deleteMacroById(macroId: Int)

  @Query("SELECT COUNT(*) FROM macros")
  suspend fun countMacros(): Int

  @Transaction
  suspend fun saveMacroWithSteps(macro: MacroEntity, steps: List<MacroStepEntity>): Int {
    val savedId = upsertMacro(macro).toInt()
    val effectiveId = if (macro.id != 0) macro.id else savedId
    deleteStepsForMacro(effectiveId)
    if (steps.isNotEmpty()) {
      insertMacroSteps(
        steps.mapIndexed { idx, step ->
          step.copy(id = 0, macroId = effectiveId, stepOrder = idx)
        }
      )
    }
    return effectiveId
  }

  @Transaction
  suspend fun deleteMacroAndSteps(macroId: Int) {
    deleteStepsForMacro(macroId)
    deleteMacroById(macroId)
  }
}
