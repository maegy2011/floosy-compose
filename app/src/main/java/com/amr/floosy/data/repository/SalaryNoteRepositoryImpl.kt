package com.amr.floosy.data.repository

import com.amr.floosy.data.local.dao.SalaryNoteDao
import com.amr.floosy.data.local.entity.SalaryNoteEntity
import com.amr.floosy.domain.model.SalaryNote
import com.amr.floosy.domain.repository.SalaryNoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class SalaryNoteRepositoryImpl @Inject constructor(
    private val dao: SalaryNoteDao
) : SalaryNoteRepository {
    override fun getAll(): Flow<List<SalaryNote>> = dao.getAll().map { l -> l.map { it.toModel() } }
    override suspend fun getOnce(key: String): SalaryNote? = dao.getOnce(key)?.toModel()
    override suspend fun upsert(item: SalaryNote) = dao.upsert(item.toEntity())
    override suspend fun deleteById(key: String) = dao.deleteById(key)
    override suspend fun clear() = dao.deleteAll()

    private fun SalaryNoteEntity.toModel() = SalaryNote(key, year, month, note)
    private fun SalaryNote.toEntity() = SalaryNoteEntity(key, year, month, note)
}
