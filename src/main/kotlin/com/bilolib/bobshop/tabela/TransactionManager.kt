package com.bilolib.bobshop.tabela

import com.bilolib.bobshop.BOBShop
import com.bilolib.bobshop.market.*
import com.bilolib.bobshop.manager.LangManager
import net.milkbowl.vault.economy.Economy
import org.bukkit.Bukkit
import org.bukkit.OfflinePlayer
import org.bukkit.block.Chest
import org.bukkit.entity.Player
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import java.util.Locale
import java.util.UUID
import java.util.logging.Level

/** Main-thread only. Vault has no atomic transfer API; ambiguous outcomes are audited, not retried. */
object TransactionManager {
    private val busy = mutableSetOf<UUID>()
    private var locked = false
    private fun lockFile() = java.io.File(BOBShop.instance.dataFolder, "transactions.lock")
    fun isLocked() = locked || lockFile().exists()
    fun lock(reason: String) {
        locked = true
        runCatching { lockFile().appendText("${java.time.Instant.now()} $reason\n") }
            .onFailure { BOBShop.instance.logger.log(Level.SEVERE, "Cannot persist transaction lock", it) }
        BOBShop.instance.logger.severe("Trading suspended: $reason. Reconcile transactions before deleting transactions.lock and restarting.")
    }
    fun limit() = BOBShop.instance.config.getInt("trade.max-items", 2304).coerceIn(1, 3456)
    fun maxPrice() = BOBShop.instance.config.getDouble("trade.max-unit-price", 1_000_000_000.0)
        .takeIf { it.isFinite() && it > 0 }?.coerceAtMost(1_000_000_000.0) ?: 1_000_000_000.0
    fun validPrice(price: Double) = price.isFinite() && price > 0 && price <= maxPrice()
    fun nearby(player: Player, market: Market): Boolean {
        val loc = market.signLocation
        val distance = BOBShop.instance.config.getDouble("trade.max-distance", 8.0).takeIf { it.isFinite() }?.coerceIn(1.0, 32.0) ?: 8.0
        return player.world == loc.world && player.location.distanceSquared(loc.clone().add(0.5, 0.5, 0.5)) <= distance * distance
    }
    private fun snapshot(inv: Inventory) = inv.storageContents.map { it?.clone() }.toTypedArray()
    private fun copy(items: Array<ItemStack?>) = items.map { it?.clone() }.toTypedArray()
    internal fun remove(items: Array<ItemStack?>, proto: ItemStack, amount: Int): Boolean {
        var left = amount
        for (i in items.indices) {
            val s = items[i] ?: continue
            if (!s.isSimilar(proto)) continue
            val n = minOf(left, s.amount)
            s.amount -= n; left -= n
            if (s.amount == 0) items[i] = null
            if (left == 0) return true
        }
        return false
    }
    internal fun insert(items: Array<ItemStack?>, proto: ItemStack, amount: Int, inventoryMax: Int): Boolean {
        var left = amount
        val cap = minOf(proto.maxStackSize, inventoryMax).coerceAtLeast(1)
        for (s in items.filterNotNull()) {
            if (!s.isSimilar(proto)) continue
            val n = minOf(left, (cap - s.amount).coerceAtLeast(0))
            s.amount += n; left -= n
            if (left == 0) return true
        }
        for (i in items.indices) {
            if (items[i]?.type?.isAir == false) continue
            val n = minOf(left, cap)
            items[i] = proto.clone().apply { this.amount = n }; left -= n
            if (left == 0) return true
        }
        return false
    }
    private fun audit(id: UUID, player: Player, market: Market, detail: String, error: Exception? = null) {
        val message = "Trade $id player=${player.uniqueId} owner=${market.owner} chest=${market.chestLocation} $detail"
        BOBShop.instance.logger.log(Level.SEVERE, message, error)
        // Keep a separate durable audit trail for manual reconciliation.
        runCatching { java.io.File(BOBShop.instance.dataFolder, "transaction-errors.log").appendText("${java.time.Instant.now()} $message\n") }
            .onFailure { BOBShop.instance.logger.log(Level.SEVERE, "Cannot write transaction audit", it) }
    }
    fun execute(economy: Economy, player: Player, market: Market, amount: Int, buying: Boolean) {
        check(Bukkit.isPrimaryThread())
        if (isLocked() || !player.isOnline || !player.hasPermission("bobshop.trade") || !nearby(player, market) ||
            MarketDatabase.getMarket(market.chestLocation) !== market || (market.mode == MarketMode.BUY) != buying ||
            (!market.adminShop && market.owner == player.uniqueId) || amount !in 1..limit() || !validPrice(market.price)) {
            player.sendMessage(LangManager.getMessage("trade-unavailable")); return
        }
        val total = market.price * amount
        if (!total.isFinite() || total <= 0) return
        if (!busy.add(player.uniqueId)) return
        val id = UUID.randomUUID()
        try {
            val chest = market.chestLocation.block.state as? Chest
            if (chest == null || market.signLocation.block.state !is org.bukkit.block.Sign) {
                player.sendMessage(LangManager.getMessage("invalid-chest")); return
            }
            val double = chest.inventory.holder as? org.bukkit.block.DoubleChest
            if (double != null && listOf(double.leftSide, double.rightSide).filterIsInstance<Chest>()
                    .mapNotNull { MarketDatabase.getMarket(it.location) }.any { it !== market }) {
                player.sendMessage(LangManager.getMessage("trade-unavailable")); return
            }
            val pInv = player.inventory
            val cInv = if (market.adminShop) null else chest.inventory
            val pBefore = snapshot(pInv); val pAfter = copy(pBefore)
            val cBefore = cInv?.let(::snapshot); val cAfter = cBefore?.let(::copy)
            val proto = market.itemStack
            if (buying) {
                if (cAfter != null && !remove(cAfter, proto, amount)) {
                    val stock = cBefore!!.filterNotNull().filter { it.isSimilar(proto) }.sumOf { it.amount }
                    player.sendMessage(LangManager.getMessage("not-enough-stock").replace("{stock}", stock.toString())); return
                }
                if (!insert(pAfter, proto, amount, pInv.maxStackSize)) { player.sendMessage(LangManager.getMessage("trade-inventory-full")); return }
            } else {
                if (!remove(pAfter, proto, amount)) { player.sendMessage(LangManager.getMessage("not-enough-items").replace("{item}", proto.type.name)); return }
                if (cAfter != null && !insert(cAfter, proto, amount, cInv!!.maxStackSize)) { player.sendMessage(LangManager.getMessage("trade-inventory-full")); return }
            }
            val owner = Bukkit.getOfflinePlayer(market.owner)
            val payer: OfflinePlayer? = if (buying) player else if (market.adminShop) null else owner
            val payee: OfflinePlayer? = if (!buying) player else if (market.adminShop) null else owner
            var debited = false
            var credited = false
            var itemsApplied = false
            var stage = "prepare"
            fun restoreItems() {
                pInv.storageContents = pBefore
                if (cInv != null && cBefore != null) cInv.storageContents = cBefore
            }
            fun compensate() {
                // Reverse a confirmed credit before refunding a confirmed debit.
                if (credited && payee != null) {
                    if (!economy.withdrawPlayer(payee, total).transactionSuccess()) {
                        audit(id, player, market, "credit reversal failed amount=$total; manual reconciliation required"); lock("Trade $id credit reversal failed"); return
                    }
                }
                if (debited && payer != null && !economy.depositPlayer(payer, total).transactionSuccess()) {
                    audit(id, player, market, "refund failed amount=$total; manual reconciliation required")
                    lock("Trade $id refund failed")
                }
            }
            try {
                if (payer != null) {
                    stage = "withdraw"
                    if (!economy.withdrawPlayer(payer, total).transactionSuccess()) {
                        player.sendMessage(LangManager.getMessage(if (buying) "economy-withdraw-failed" else "owner-not-enough-money")); return
                    }
                    debited = true
                }
                stage = "inventory"
                itemsApplied = true
                pInv.storageContents = pAfter
                if (cInv != null && cAfter != null) cInv.storageContents = cAfter
                if (payee != null) {
                    stage = "deposit"
                    if (!economy.depositPlayer(payee, total).transactionSuccess()) {
                        stage = "rollback"
                        restoreItems(); compensate()
                        player.sendMessage(LangManager.getMessage("trade-failed")); return
                    }
                    credited = true
                }
            } catch (ex: Exception) {
                audit(id, player, market, "stage=$stage amount=$total debited=$debited credited=$credited", ex)
                lock("Trade $id failed at $stage")
                // A Vault exception can occur AFTER money changed; never blindly retry it.
                if (stage == "inventory") {
                    runCatching { if (itemsApplied) restoreItems(); compensate() }.onFailure {
                        audit(id, player, market, "rollback failed amount=$total", it as? Exception)
                    }
                } else if (stage == "deposit") {
                    runCatching { restoreItems() }.onFailure { audit(id, player, market, "inventory restore failed", it as? Exception) }
                }
                player.sendMessage(LangManager.getMessage("trade-failed")); return
            }
            val price = String.format(Locale.US, "%.2f", total)
            val name = proto.itemMeta?.displayName ?: proto.type.name
            player.sendMessage(LangManager.getMessage(if (buying) "purchase-success" else "sold-success")
                .replace("{amount}", amount.toString()).replace("{price}", price).replace("{item}", name).replace("{player}", player.name))
            if (buying && !market.adminShop) owner.player?.sendMessage(LangManager.getMessage("sold-success")
                .replace("{amount}", amount.toString()).replace("{price}", price).replace("{item}", name).replace("{player}", player.name))
            TabelaUpdate.update(market)
        } catch (ex: Exception) {
            audit(id, player, market, "unexpected failure; verify trade state", ex)
        } finally { busy.remove(player.uniqueId) }
    }
}
