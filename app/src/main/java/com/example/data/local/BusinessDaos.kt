package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LabelDao {
    @Query("SELECT * FROM aob_labels ORDER BY isPrimary DESC, name ASC")
    fun observeLabels(): Flow<List<LabelEntity>>

    @Query("SELECT * FROM aob_labels ORDER BY isPrimary DESC, name ASC")
    suspend fun getLabelsOnce(): List<LabelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLabel(label: LabelEntity): Long

    @Query("DELETE FROM aob_labels WHERE id = :id")
    suspend fun deleteLabel(id: Long)
}

@Dao
interface ArtistClientDao {
    @Query("SELECT * FROM aob_artists_clients ORDER BY stageName ASC")
    fun observeArtistsClients(): Flow<List<ArtistClientEntity>>

    @Query("SELECT * FROM aob_artists_clients ORDER BY stageName ASC")
    suspend fun getArtistsClientsOnce(): List<ArtistClientEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArtistClient(entry: ArtistClientEntity): Long

    @Query("DELETE FROM aob_artists_clients WHERE id = :id")
    suspend fun deleteArtistClient(id: Long)
}

@Dao
interface DistributorConnectionDao {
    @Query("SELECT * FROM aob_distributors ORDER BY isPrimary DESC, name ASC")
    fun observeDistributors(): Flow<List<DistributorConnectionEntity>>

    @Query("SELECT * FROM aob_distributors ORDER BY isPrimary DESC, name ASC")
    suspend fun getDistributorsOnce(): List<DistributorConnectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDistributor(distributor: DistributorConnectionEntity): Long

    @Update
    suspend fun updateDistributor(distributor: DistributorConnectionEntity)

    @Query("DELETE FROM aob_distributors WHERE id = :id")
    suspend fun deleteDistributor(id: Long)
}

@Dao
interface MusicReleaseDao {
    @Query("SELECT * FROM aob_releases ORDER BY updatedAt DESC")
    fun observeReleases(): Flow<List<MusicReleaseEntity>>

    @Query("SELECT * FROM aob_releases ORDER BY updatedAt DESC")
    suspend fun getReleasesOnce(): List<MusicReleaseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRelease(release: MusicReleaseEntity): Long

    @Update
    suspend fun updateRelease(release: MusicReleaseEntity)

    @Query("DELETE FROM aob_releases WHERE id = :id")
    suspend fun deleteRelease(id: Long)
}
