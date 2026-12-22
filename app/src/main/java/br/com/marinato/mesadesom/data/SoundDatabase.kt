package br.com.marinato.mesadesom.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

@Entity(tableName = "boards")
data class Board(@PrimaryKey val id: String = newId(), val name: String, val createdAt: Long = System.currentTimeMillis())

@Entity(tableName = "assets", indices = [Index(value = ["sha256"], unique = true)])
data class AudioAsset(@PrimaryKey val id: String = newId(), val name: String, val fileName: String,
    val sha256: String, val durationMs: Long, val sizeBytes: Long)

@Entity(tableName = "pads", foreignKeys = [
    ForeignKey(entity = Board::class, parentColumns = ["id"], childColumns = ["boardId"], onDelete = ForeignKey.CASCADE),
    ForeignKey(entity = AudioAsset::class, parentColumns = ["id"], childColumns = ["assetId"], onDelete = ForeignKey.RESTRICT)
], indices = [Index("boardId"), Index("assetId")])
data class SoundPad(@PrimaryKey val id: String = newId(), val boardId: String, val assetId: String,
    val name: String, val startMs: Long = 0, val endMs: Long,
    val volume: Float = 1f, val color: Long = 0xFF244637, val emoji: String = "♪",
    val overlay: Boolean = false, val loop: Boolean = false, val fadeInMs: Long = 0,
    val fadeOutMs: Long = 0, val sortOrder: Long = System.currentTimeMillis())

data class PadWithAsset(@Embedded val pad: SoundPad,
    @Relation(parentColumn = "assetId", entityColumn = "id") val asset: AudioAsset)

@Dao
interface SoundDao {
    @Query("SELECT * FROM boards ORDER BY createdAt, id") fun boards(): Flow<List<Board>>
    @Query("SELECT * FROM boards ORDER BY createdAt, id LIMIT 1") suspend fun firstBoard(): Board?
    @Insert suspend fun addBoard(board: Board)
    @Update suspend fun updateBoard(board: Board)
    @Delete suspend fun deleteBoard(board: Board)
    @Transaction @Query("SELECT * FROM pads ORDER BY sortOrder, id") fun pads(): Flow<List<PadWithAsset>>
    @Query("SELECT * FROM assets ORDER BY name COLLATE NOCASE") fun assets(): Flow<List<AudioAsset>>
    @Query("SELECT * FROM assets WHERE sha256 = :hash LIMIT 1") suspend fun findAsset(hash: String): AudioAsset?
    @Query("SELECT COUNT(*) FROM pads WHERE assetId = :id") suspend fun assetUsage(id: String): Int
    @Insert suspend fun addAsset(asset: AudioAsset)
    @Delete suspend fun deleteAsset(asset: AudioAsset)
    @Query("SELECT * FROM pads WHERE boardId = :boardId ORDER BY sortOrder, id") suspend fun orderedPads(boardId: String): List<SoundPad>
    @Query("UPDATE pads SET sortOrder = :order WHERE id = :id") suspend fun setOrder(id: String, order: Long)
    @Insert suspend fun addPad(pad: SoundPad)
    @Update suspend fun updatePad(pad: SoundPad)
    @Delete suspend fun deletePad(pad: SoundPad)
}

@Database(entities = [Board::class, AudioAsset::class, SoundPad::class], version = 1, exportSchema = true)
abstract class SoundDatabase : RoomDatabase() { abstract fun sounds(): SoundDao }
