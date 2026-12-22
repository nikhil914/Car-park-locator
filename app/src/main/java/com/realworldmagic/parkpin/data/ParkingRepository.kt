package com.realworldmagic.parkpin.data

import com.realworldmagic.parkpin.data.db.ParkingDao
import com.realworldmagic.parkpin.data.db.toDomain
import com.realworldmagic.parkpin.data.db.toEntity
import com.realworldmagic.parkpin.domain.ParkingSpot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

interface ParkingRepository {
    fun observeActiveSpot(): Flow<ParkingSpot?>
    fun observeHistory(): Flow<List<ParkingSpot>>
    fun observeSpot(id: Long): Flow<ParkingSpot?>
    suspend fun saveNewSpot(spot: ParkingSpot): Long   // deactivates previous active
    suspend fun update(spot: ParkingSpot)
    suspend fun clearActive()                          // "I found my car"
    suspend fun delete(id: Long)

    /** One-shot read (e.g. from a Worker). */
    suspend fun getSpot(id: Long): ParkingSpot?

    /** Privacy: wipe all history. */
    suspend fun deleteAll()
}

class ParkingRepositoryImpl(private val dao: ParkingDao, private val photos: SpotPhotoStore) : ParkingRepository {
    override fun observeActiveSpot(): Flow<ParkingSpot?> =
        dao.observeActive().map { it?.toDomain() }.distinctUntilChanged()

    override fun observeHistory(): Flow<List<ParkingSpot>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }.distinctUntilChanged()

    override fun observeSpot(id: Long): Flow<ParkingSpot?> =
        dao.observeById(id).map { it?.toDomain() }.distinctUntilChanged()

    override suspend fun saveNewSpot(spot: ParkingSpot): Long = dao.insertAsActive(spot.toEntity())

    override suspend fun update(spot: ParkingSpot) {
        val oldPhoto = dao.getById(spot.id)?.photoUri
        dao.updateKeepingSingleActive(spot.toEntity())
        if (oldPhoto != spot.photoUri) photos.delete(oldPhoto)
    }

    override suspend fun clearActive() = dao.deactivateAll()

    override suspend fun delete(id: Long) {
        val photo = dao.getById(id)?.photoUri
        dao.deleteById(id)
        photos.delete(photo)
    }

    override suspend fun getSpot(id: Long): ParkingSpot? = dao.getById(id)?.toDomain()

    override suspend fun deleteAll() {
        dao.deleteAll()
        photos.deleteAll()
    }
}
