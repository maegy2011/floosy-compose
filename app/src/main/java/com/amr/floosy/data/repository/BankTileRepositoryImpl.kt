package com.amr.floosy.data.repository

import com.amr.floosy.data.local.dao.BankTileDao
import com.amr.floosy.data.local.entity.BankTileEntity
import com.amr.floosy.domain.repository.BankTile
import com.amr.floosy.domain.repository.BankTileAccount
import com.amr.floosy.domain.repository.BankTileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject

class BankTileRepositoryImpl @Inject constructor(
    private val dao: BankTileDao
) : BankTileRepository {
    override fun getAll(): Flow<List<BankTile>> = dao.getAll().map { list -> list.map { it.toDomain() } }
    override fun observe(id: String): Flow<BankTile?> = dao.observe(id).map { it?.toDomain() }
    override suspend fun getOnce(id: String): BankTile? = dao.get(id)?.toDomain()
    override suspend fun upsert(tile: BankTile) = dao.upsert(tile.toEntity())
    override suspend fun delete(id: String) = dao.deleteById(id)
}

private fun BankTileEntity.toDomain() = BankTile(
    id = id,
    name = name,
    iconPath = iconPath,
    account4 = account4,
    cardPath = cardPath,
    cards = cards.split('|').filter { it.isNotEmpty() },
    accounts = parseAccounts(accounts)
)

private fun BankTile.toEntity() = BankTileEntity(
    id = id,
    name = name,
    iconPath = iconPath,
    account4 = account4,
    cardPath = cardPath,
    cards = cards.filter { it.isNotEmpty() }.joinToString("|"),
    accounts = formatAccounts(accounts)
)

/** قراءة الحسابات JSON ({"n","p"}) مع تفكيك الصيغة القديمة "no|path||..." عند الفشل. */
private fun parseAccounts(raw: String): List<BankTileAccount> {
    if (raw.isBlank()) return emptyList()
    val out = ArrayList<BankTileAccount>()
    val parsed = runCatching {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(BankTileAccount(o.optString("n", ""), o.optString("p", "")))
        }
        true
    }.getOrDefault(false)
    if (parsed) return out
    out.clear()
    for (part in raw.split("||")) {
        if (part.isEmpty()) continue
        val k = part.indexOf('|')
        if (k < 0) out.add(BankTileAccount(part, ""))
        else out.add(BankTileAccount(part.substring(0, k), part.substring(k + 1)))
    }
    return out
}

private fun formatAccounts(accounts: List<BankTileAccount>): String {
    val arr = JSONArray()
    for (a in accounts) {
        runCatching {
            arr.put(JSONObject().put("n", a.accountNo).put("p", a.imagePath))
        }
    }
    return arr.toString()
}
