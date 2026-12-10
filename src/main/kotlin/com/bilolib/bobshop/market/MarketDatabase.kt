package com.bilolib.bobshop.market

import com.bilolib.bobshop.BOBShop
import com.bilolib.bobshop.shopholo.ShopItemHolo
import com.bilolib.bobshop.tabela.TradeSessions
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.bukkit.util.io.BukkitObjectInputStream
import org.bukkit.util.io.BukkitObjectOutputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.sql.ResultSet
import java.util.Base64
import java.util.Locale
import java.util.UUID

object MarketDatabase {
    private fun newWriter() = java.util.concurrent.Executors.newSingleThreadExecutor { job ->
        Thread(job, "BOBShop-database").apply { isDaemon = true }
    }
    private var writer = newWriter()
    private val signCache = mutableMapOf<String, Market>()
    private var ready = false

    fun enqueue(job: () -> Unit) {
        writer.execute {
            try { job() } catch (ex: Exception) {
                BOBShop.instance.logger.log(java.util.logging.Level.SEVERE, "Database operation failed", ex)
            }
        }
    }

    private lateinit var ds: HikariDataSource

    // basit bellek cache (lokasyona göre)
    private val cache = mutableMapOf<String, Market>()

    private fun marketKey(m: Market) =
        "${m.chestLocation.world.name}:${m.chestLocation.blockX}:${m.chestLocation.blockY}:${m.chestLocation.blockZ}"

    private fun marketKey(loc: Location) =
        "${loc.world.name}:${loc.blockX}:${loc.blockY}:${loc.blockZ}"

    // --- MODE parse (DB -> Enum) ---
    private fun parseMode(s: String?): MarketMode {
        val raw = (s ?: "BUY").trim().uppercase(Locale.ENGLISH)
        return if (raw == "BUY") MarketMode.BUY else if (raw == "SELL") MarketMode.SELL else MarketMode.BUY
    }

    fun connect(dataFolder: File) {
        if (writer.isShutdown) writer = newWriter()
        cache.clear(); signCache.clear(); ready = false
        val dataDir = File(dataFolder, "data").apply { if (!exists()) mkdirs() }
        val dbFile = File(dataDir, "shop.db")

        val cfg = HikariConfig().apply {
            jdbcUrl = "jdbc:sqlite:${dbFile.absolutePath}"
            maximumPoolSize = 2
            connectionTimeout = 5000
            poolName = "BOBShop-SQLite"
            addDataSourceProperty("journalMode", "WAL")
            addDataSourceProperty("busy_timeout", "3000")
            addDataSourceProperty("foreign_keys", "on")
        }
        ds = HikariDataSource(cfg)

        exec("PRAGMA journal_mode = WAL;")
        exec("PRAGMA synchronous = NORMAL;")
        exec("PRAGMA foreign_keys = ON;")

        createTable()
        migrate()
        ready = true
        BOBShop.instance.logger.info("SQLite/Hikari bağlantısı hazır.")
    }

    fun disconnect() {
        try {
            writer.shutdown()
            if (!writer.awaitTermination(10, java.util.concurrent.TimeUnit.SECONDS)) {
                val pending = writer.shutdownNow()
                BOBShop.instance.logger.severe("Database shutdown timeout; ${pending.size} queued operations may not be saved")
            }
            ready = false
            cache.clear(); signCache.clear()
            if (::ds.isInitialized) {
                ds.close()
                BOBShop.instance.logger.info("DATABASE POOL CLOSED.")
            }
        } catch (e: Exception) {
            BOBShop.instance.logger.severe("DATA BASE ERROR: ${e.message}")
        }
    }

    /* ---------------- helpers ---------------- */

    private inline fun <T> withConn(block: (java.sql.Connection) -> T): T {
        ds.connection.use { c -> return block(c) }
    }

    private fun exec(sql: String, binder: (java.sql.PreparedStatement.() -> Unit)? = null) {
        withConn { c ->
            c.prepareStatement(sql).use { ps ->
                binder?.invoke(ps)
                ps.execute()
            }
        }
    }

    private fun <T> query(
        sql: String,
        binder: (java.sql.PreparedStatement.() -> Unit)? = null,
        mapper: (ResultSet) -> T
    ): List<T> {
        return withConn { c ->
            c.prepareStatement(sql).use { ps ->
                binder?.invoke(ps)
                ps.executeQuery().use { rs ->
                    val out = mutableListOf<T>()
                    while (rs.next()) out += mapper(rs)
                    out
                }
            }
        }
    }

    private fun createTable() {
        exec(
            """
            CREATE TABLE IF NOT EXISTS markets(
                owner TEXT NOT NULL,
                chestX INTEGER NOT NULL,
                chestY INTEGER NOT NULL,
                chestZ INTEGER NOT NULL,
                chestWorld TEXT NOT NULL,
                signX INTEGER,
                signY INTEGER,
                signZ INTEGER,
                signWorld TEXT,
                item TEXT NOT NULL,
                amount INTEGER NOT NULL,
                price REAL NOT NULL,
                mode TEXT DEFAULT 'BUY',
                description TEXT DEFAULT '',
                adminShop INTEGER DEFAULT 0,
                PRIMARY KEY(owner, chestX, chestY, chestZ, chestWorld)
            );
            """.trimIndent()
        )
    }

    private fun migrate() {
        val version = query("PRAGMA user_version") { it.getInt(1) }.first()
        require(version <= 1) { "Unsupported future database schema: $version" }
        if (version == 0) {
            val columns = query("PRAGMA table_info(markets)") { it.getString("name") }.toSet()
            val additions = mapOf("mode" to "TEXT DEFAULT 'BUY'", "description" to "TEXT DEFAULT ''", "adminShop" to "INTEGER DEFAULT 0")
            for ((column, definition) in additions) if (column !in columns) exec("ALTER TABLE markets ADD COLUMN $column $definition")
            // Refuse ambiguous legacy duplicates rather than silently deleting shops.
            exec("CREATE UNIQUE INDEX IF NOT EXISTS markets_chest_unique ON markets(chestWorld, chestX, chestY, chestZ)")
            exec("PRAGMA user_version = 1")
        }
    }

    /* ---------------- item <-> base64 ---------------- */

    private fun itemToBase64(item: ItemStack): String = try {
        ByteArrayOutputStream().use { byteOut ->
            BukkitObjectOutputStream(byteOut).use { out -> out.writeObject(item) }
            Base64.getEncoder().encodeToString(byteOut.toByteArray())
        }
    } catch (ex: Exception) {
        BOBShop.instance.logger.severe("ItemStack kaydedilirken hata: ${ex.message}")
        throw ex
    }

    private fun itemFromBase64(data: String): ItemStack? = try {
        val bytes = Base64.getDecoder().decode(data)
        ByteArrayInputStream(bytes).use { byteIn ->
            BukkitObjectInputStream(byteIn).use { inp ->
                inp.readObject() as? ItemStack
            }
        }
    } catch (ex: Exception) {
        BOBShop.instance.logger.severe("ItemStack yüklenirken hata: ${ex.message}")
        null
    }

    /* ---------------- CRUD ---------------- */

    private fun snapshot(m: Market) = listOf(
        m.owner.toString(), m.chestLocation.blockX, m.chestLocation.blockY, m.chestLocation.blockZ,
        m.chestLocation.world.name, m.signLocation.blockX, m.signLocation.blockY, m.signLocation.blockZ,
        m.signLocation.world.name, itemToBase64(m.itemStack), m.amount, m.price, m.mode.name,
        m.description.orEmpty(), if (m.adminShop) 1 else 0
    )

    private fun persist(values: List<Any>) {
        val sql = """
                INSERT INTO markets 
                (owner, chestX, chestY, chestZ, chestWorld, signX, signY, signZ, signWorld, item, amount, price, mode, description, adminShop)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(owner, chestX, chestY, chestZ, chestWorld) DO UPDATE SET
                    signX = excluded.signX,
                    signY = excluded.signY,
                    signZ = excluded.signZ,
                    signWorld = excluded.signWorld,
                    item = excluded.item,
                    amount = excluded.amount,
                    price = excluded.price,
                    mode = excluded.mode,
                    description = excluded.description,
                    adminShop = excluded.adminShop;
            """.trimIndent()
        exec(sql) { values.forEachIndexed { index, value -> setObject(index + 1, value) } }
    }

    fun createMarket(market: Market) {
        check(ready && getMarket(market.chestLocation) == null)
        flush()
        persist(snapshot(market))
        index(market)
    }

    fun saveOrUpdateMarket(market: Market) {
        val row = snapshot(market)
        TradeSessions.invalidate(market)
        index(market)
        enqueue { persist(row) }
    }

    fun countOwned(owner: UUID): Int {
        flush()
        return query("SELECT COUNT(*) FROM markets WHERE owner=?", { setString(1, owner.toString()) }) { it.getInt(1) }.first()
    }

    fun removeMarket(market: Market): Boolean {
        if (getMarket(market.chestLocation) !== market) return false
        val loc = market.chestLocation
        val key = listOf(market.owner.toString(), loc.blockX, loc.blockY, loc.blockZ, loc.world.name)
        try {
            flush()
            exec("DELETE FROM markets WHERE owner=? AND chestX=? AND chestY=? AND chestZ=? AND chestWorld=?") {
                key.forEachIndexed { index, value -> setObject(index + 1, value) }
            }
        } catch (ex: Exception) {
            BOBShop.instance.logger.log(java.util.logging.Level.SEVERE, "Cannot remove market $loc", ex)
            return false
        }
        TradeSessions.invalidate(market)
        cache.remove(marketKey(market))
        signCache.remove(marketKey(market.signLocation))
        com.bilolib.bobshop.tabela.TabelaUpdate.forget(market.chestLocation)
        MarketOlusturma.markets.removeIf { it.chestLocation == market.chestLocation }
        ShopItemHolo.removeHologram(market.chestLocation)
        val block = market.signLocation.block
        if (block.state is org.bukkit.block.Sign) block.type = Material.AIR
        return true
    }

    /**
     * Tüm marketleri DB’den okur, RAM’e ekler, hologramı basar ve liste döndürür.
     * (onEnable gibi main thread’den çağır.)
     */
    fun loadMarkets(worldName: String? = null): List<Market> {
        if (!ready) return emptyList()
        val rows = query("SELECT * FROM markets") { rs ->
            DbRow(
                owner = rs.getString("owner"),
                chestWorld = rs.getString("chestWorld"),
                chestX = rs.getInt("chestX"),
                chestY = rs.getInt("chestY"),
                chestZ = rs.getInt("chestZ"),
                signWorld = rs.getString("signWorld"),
                signX = rs.getInt("signX"),
                signY = rs.getInt("signY"),
                signZ = rs.getInt("signZ"),
                item = rs.getString("item"),
                amount = rs.getInt("amount"),
                price = rs.getDouble("price"),
                mode = rs.getString("mode"),
                description = rs.getString("description"),
                adminShop = rs.getInt("adminShop") == 1
            )
        }

        val list = mutableListOf<Market>()
        val seen = mutableSetOf<Location>()

        // main thread'de çağrıldığı varsayımıyla Bukkit API kullanıyoruz
        for (r in rows) {
            if (worldName != null && r.chestWorld != worldName && r.signWorld != worldName) continue
            val worldChest = Bukkit.getWorld(r.chestWorld) ?: continue
            val chestLoc = Location(worldChest, r.chestX.toDouble(), r.chestY.toDouble(), r.chestZ.toDouble())

            // RAM'de varsa tekrar ekleme
            if (!seen.add(chestLoc) || getMarket(chestLoc) != null) continue

            val worldSign = if (r.signWorld == null) worldChest else Bukkit.getWorld(r.signWorld) ?: continue
            val signLoc = Location(worldSign, r.signX.toDouble(), r.signY.toDouble(), r.signZ.toDouble())

            val owner = runCatching { UUID.fromString(r.owner) }.getOrNull() ?: continue
            val itemStack = itemFromBase64(r.item) ?: continue

            val modeEnum = parseMode(r.mode) // DB -> Enum
            val market = Market(
                owner = owner,
                chestLocation = chestLoc,
                signLocation  = signLoc,
                itemStack = itemStack,
                amount = r.amount,
                price  = r.price,
                mode   = modeEnum,
                description = r.description ?: "",
                adminShop   = r.adminShop
            )

            list += market
            index(market)


            // hologram
            ShopItemHolo.spawnOrUpdateHologram(BOBShop.instance, chestLoc, itemStack, market.description)
        }

        return list
    }

    private fun index(market: Market) {
        cache.put(marketKey(market), market)?.let { old -> signCache.remove(marketKey(old.signLocation)) }
        signCache[marketKey(market.signLocation)] = market
    }
    fun getMarket(location: Location): Market? = cache[marketKey(location)]
    fun findBySign(location: Location): Market? = signCache[marketKey(location)]
    fun unloadWorld(world: org.bukkit.World) {
        val affected = MarketOlusturma.markets.filter { it.chestLocation.world == world || it.signLocation.world == world }
        for (m in affected) {
            TradeSessions.invalidate(m)
            cache.remove(marketKey(m)); signCache.remove(marketKey(m.signLocation))
            com.bilolib.bobshop.tabela.TabelaUpdate.forget(m.chestLocation)
            ShopItemHolo.removeHologram(m.chestLocation)
        }
        MarketOlusturma.markets.removeAll(affected.toSet())
    }
    fun flush() { if (ready) writer.submit {}.get(10, java.util.concurrent.TimeUnit.SECONDS) }


    fun saveMarketsSync() {
        // SQLite kendi flush’ını yapar; ekstra bir şey yok.
    }

    /* --- DB row taşıyıcı --- */
    private data class DbRow(
        val owner: String,
        val chestWorld: String,
        val chestX: Int, val chestY: Int, val chestZ: Int,
        val signWorld: String?,
        val signX: Int, val signY: Int, val signZ: Int,
        val item: String,
        val amount: Int,
        val price: Double,
        val mode: String?,
        val description: String?,
        val adminShop: Boolean
    )

    fun saveAllSync(markets: Iterable<Market>) {
        if (!ready) return
        // Queue final snapshots behind previous CRUD operations; do not race the writer.
        val rows = markets.map(::snapshot)
        writer.submit { for (row in rows) persist(row) }.get(10, java.util.concurrent.TimeUnit.SECONDS)
    }

    fun execRaw(sql: String) {
        withConn { c ->
            c.createStatement().use { st ->
                st.execute(sql)
            }
        }
    }
}
