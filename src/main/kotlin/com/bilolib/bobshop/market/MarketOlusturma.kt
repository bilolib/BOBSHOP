package com.bilolib.bobshop.market

import com.bilolib.bobshop.BOBShop
import com.bilolib.bobshop.shopholo.ShopItemHolo
import com.bilolib.bobshop.manager.LangManager
import net.milkbowl.vault.economy.Economy
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.Material
import org.bukkit.block.Chest
import org.bukkit.block.DoubleChest
import org.bukkit.block.Sign
import org.bukkit.block.data.type.Chest as ChestData
import org.bukkit.block.data.type.WallSign
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.player.AsyncPlayerChatEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack
import java.util.Locale
import java.util.UUID

class MarketOlusturma : Listener {

    private val economy: Economy = BOBShop.instance.server.servicesManager
        .getRegistration(Economy::class.java)?.provider
        ?: throw IllegalStateException("Vault Economy bulunamadı!")

    companion object {
        class ShopSetup(val location: org.bukkit.Location, val item: ItemStack)
        val waitingForPrice = java.util.concurrent.ConcurrentHashMap<UUID, ShopSetup>()
        val markets = mutableListOf<Market>()
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.HIGH, ignoreCancelled = true)
    fun onChestClick(e: PlayerInteractEvent) {
        if (e.action != Action.LEFT_CLICK_BLOCK || e.hand != org.bukkit.inventory.EquipmentSlot.HAND) return
        val block = e.clickedBlock ?: return
        if (block.type != Material.CHEST) return

        val chest = block.state as? Chest ?: return
        val player = e.player

        // Bu sandıkta zaten market var mı?
        if (MarketEvent.forChest(block) != null) {
            return
        }

        if (!player.hasPermission("bobshop.create")) return
        if (com.bilolib.bobshop.tabela.TransactionManager.isLocked()) { player.sendMessage(LangManager.getMessage("trade-failed")); return }
        // Market limiti
        val shopLimit = BOBShop.instance.config.getInt("shop-limit", 5)
        if (!player.hasPermission("bobshop.admin")) {
            val count = markets.count { it.owner == player.uniqueId }
            if (count >= shopLimit) {
                val msg = LangManager.getMessage("market-limit-reached")
                    .replace("{limit}", shopLimit.toString())
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', msg))
                return
            }
        }

        // Elde item yoksa
        val item = player.inventory.itemInMainHand
        if (item.type.isAir) return

        if (!ChestOwnership.canCreate(player, chest)) {
            player.sendMessage(LangManager.getMessage("chest-ownership-required")); return
        }
        com.bilolib.bobshop.util.ChatInput.clear(player.uniqueId)
        val setup = ShopSetup(chest.location, item.clone())
        waitingForPrice[player.uniqueId] = setup
        Bukkit.getScheduler().runTaskLater(BOBShop.instance, Runnable {
            if (waitingForPrice.remove(player.uniqueId, setup)) player.sendMessage(LangManager.getMessage("creation-timeout"))
        }, BOBShop.instance.config.getLong("protection.creation-timeout-seconds", 30L).coerceIn(5L, 120L) * 20L)
        e.isCancelled = true
        player.sendMessage(LangManager.getMessage("enter-price"))
    }

    @EventHandler
    fun onChat(e: AsyncPlayerChatEvent) {
        val player = e.player
        val uid = player.uniqueId
        val setup = waitingForPrice[uid] ?: return

        e.isCancelled = true
        val raw = e.message.trim()

        // İptal
        val cancelWord = LangManager.getMessage("cancel")
        if (raw.equals(cancelWord, ignoreCase = true)) {
            Bukkit.getScheduler().runTask(BOBShop.instance, Runnable {
                if (!waitingForPrice.remove(uid, setup)) return@Runnable
                player.sendMessage(LangManager.getMessage("price-cancelled"))
                player.closeInventory()
            })
            return
        }

        // Fiyat parse (virgül desteği)
        val parsed = raw.replace(',', '.').toDoubleOrNull()
        val price = parsed?.takeIf { it.isFinite() && it > 0.0 }
        if (price == null) {
            Bukkit.getScheduler().runTask(BOBShop.instance, Runnable {
                player.sendMessage(LangManager.getMessage("shop-price-invalid-number"))
            })
            return
        }

        // Ana thread: ekonomi ve kurulum
        Bukkit.getScheduler().runTask(BOBShop.instance, Runnable {
            if (!player.isOnline || waitingForPrice[uid] !== setup) return@Runnable
            if (com.bilolib.bobshop.tabela.TransactionManager.isLocked() || !player.hasPermission("bobshop.create") || !com.bilolib.bobshop.tabela.TransactionManager.validPrice(price)) {
                player.sendMessage(LangManager.getMessage("shop-price-invalid-number")); return@Runnable
            }
            val creationCost = BOBShop.instance.config.getDouble("shop-price", 10.0)
            if (!creationCost.isFinite() || creationCost < 0) return@Runnable
            if (player.world != setup.location.world || player.location.distanceSquared(setup.location) > 64.0) {
                waitingForPrice.remove(uid, setup); player.sendMessage(LangManager.getMessage("trade-unavailable")); return@Runnable
            }
            val chest = setup.location.block.state as? Chest
            if (chest == null || !ChestOwnership.canCreate(player, chest) || MarketEvent.forChest(chest.block) != null) {
                waitingForPrice.remove(uid, setup); player.sendMessage(LangManager.getMessage("invalid-chest")); return@Runnable
            }
            // Recheck access with a non-destructive interaction event.
            val parts = (chest.inventory.holder as? DoubleChest)?.let { listOf(it.leftSide, it.rightSide).filterIsInstance<Chest>() } ?: listOf(chest)
            if (parts.any { part ->
                val probe = org.bukkit.event.player.PlayerInteractEvent(player, Action.RIGHT_CLICK_BLOCK, player.inventory.itemInMainHand, part.block, org.bukkit.block.BlockFace.UP, org.bukkit.inventory.EquipmentSlot.HAND)
                Bukkit.getPluginManager().callEvent(probe)
                probe.useInteractedBlock() == org.bukkit.event.Event.Result.DENY
            }) {
                waitingForPrice.remove(uid, setup); player.sendMessage(LangManager.getMessage("no-permission")); return@Runnable
            }
            if (!waitingForPrice.remove(uid, setup)) return@Runnable
            val limit = BOBShop.instance.config.getInt("shop-limit", 5)
            if (!player.hasPermission("bobshop.admin") && MarketDatabase.countOwned(uid) >= limit) {
                player.sendMessage(LangManager.getMessage("market-limit-reached").replace("{limit}", limit.toString())); return@Runnable
            }
            // Tabela yerleştir ve marketi oluştur
            placeShopSign(player, chest, setup.item, price, creationCost)
        })
    }

    @EventHandler
    fun onQuit(e: org.bukkit.event.player.PlayerQuitEvent) { waitingForPrice.remove(e.player.uniqueId) }

    private fun normalizeToWallSign(materialName: String): Material {
        // "OAK_SIGN" gelirse "OAK_WALL_SIGN" yap
        val upper = materialName.uppercase(Locale.ENGLISH)
        if (upper.endsWith("_WALL_SIGN")) {
            return Material.getMaterial(upper) ?: Material.OAK_WALL_SIGN
        }
        val candidate = if (upper.endsWith("_SIGN")) {
            upper.replace("_SIGN", "_WALL_SIGN")
        } else {
            "${upper}_WALL_SIGN"
        }
        return Material.getMaterial(candidate) ?: Material.OAK_WALL_SIGN
    }

    private fun placeShopSign(player: Player, chest: Chest, item: ItemStack, price: Double, creationCost: Double) {
        val chestData = chest.block.blockData as? ChestData ?: run {
            player.sendMessage(LangManager.getMessage("invalid-chest"))
            return
        }
        val chestFacing = chestData.facing
        val target = chest.block.getRelative(chestFacing)

        val signCfg = LangManager.getConfig().getString("sign") ?: "OAK_WALL_SIGN"
        val signMaterial = normalizeToWallSign(signCfg)

        if (!target.type.isAir) {
            player.sendMessage(LangManager.getMessage("invalid-sign"))
            return
        }

        if (signMaterial.createBlockData() !is WallSign) {
            player.sendMessage(LangManager.getMessage("invalid-sign"))
            return
        }
        val replaced = target.state
        var charged = false
        var withdrawing = false
        var committed = false
        try {
            target.setType(signMaterial, false)
            val wall = target.blockData as WallSign
            wall.facing = chestFacing
            target.setBlockData(wall, false)
            val signItem = ItemStack(Material.getMaterial(signMaterial.name.replace("_WALL_SIGN", "_SIGN")) ?: Material.OAK_SIGN)
            val place = org.bukkit.event.block.BlockPlaceEvent(target, replaced, chest.block, signItem, player, true, org.bukkit.inventory.EquipmentSlot.HAND)
            Bukkit.getPluginManager().callEvent(place)
            if (place.isCancelled || !place.canBuild()) {
                player.sendMessage(LangManager.getMessage("no-permission")); return
            }
            val state = target.state as? Sign ?: return
            if (creationCost > 0) {
                withdrawing = true
                val response = economy.withdrawPlayer(player, creationCost)
                withdrawing = false
                if (!response.transactionSuccess()) {
                    player.sendMessage(LangManager.getMessage("economy-withdraw-failed")); return
                }
                charged = true
            }
        val inv = (chest.inventory.holder as? DoubleChest)?.inventory ?: chest.inventory
        val totalAmount = inv.contents.filterNotNull().filter { it.isSimilar(item) }.sumOf { it.amount }

        val itemName = if (item.itemMeta?.hasDisplayName() == true)
            item.itemMeta!!.displayName
        else
            item.type.name.lowercase().replace("_", " ").replaceFirstChar { it.uppercase() }

        val amountText = if (totalAmount <= 0) LangManager.getMessage("empty") else totalAmount.toString()

        // Mode: enum
        val marketMode = MarketMode.BUY
        val modeText = LangManager.getMessage("market-modes.buy")
        val priceStr = String.format(Locale.US, "%.2f", price)

        val lines = (1..4).map { i ->
            val template = LangManager.getMessage("sign.$i")
            ChatColor.translateAlternateColorCodes(
                '&',
                template.replace("{owner}", player.name)
                    .replace("{item}", itemName)
                    .replace("{price}", priceStr)
                    .replace("{amount}", amountText)
                    .replace("{mode}", modeText)
            )
        }

        for (i in 0..3) state.setLine(i, lines[i])
        check(state.update(true, false)) { "Sign update failed" }

        val newMarket = Market(
            owner = player.uniqueId,
            chestLocation = chest.location,
            signLocation = target.location,
            itemStack = item.clone().apply { amount = 1 },
            amount = totalAmount,
            price = price,
            mode = marketMode,
            description = null,
            adminShop = false
        )

        MarketDatabase.createMarket(newMarket)
        committed = true
        markets.add(newMarket)

        if (BOBShop.instance.config.getBoolean("hologram", true)) {
            ShopItemHolo.spawnOrUpdateHologram(BOBShop.instance, chest.location, item)
        } else {
            ShopItemHolo.removeHologram(chest.location)
        }

        player.sendMessage(LangManager.getMessage("market-created"))
        } catch (ex: Exception) {
            if (withdrawing) com.bilolib.bobshop.tabela.TransactionManager.lock("Unknown creation withdrawal player=${player.uniqueId} cost=$creationCost")
            BOBShop.instance.logger.log(java.util.logging.Level.SEVERE, "Shop creation error player=${player.uniqueId} chest=${chest.location} cost=$creationCost charged=$charged committed=$committed", ex)
            player.sendMessage(LangManager.getMessage("trade-failed"))
        } finally {
            if (!committed) {
                replaced.update(true, false)
                if (charged) com.bilolib.bobshop.tabela.reportRefund(economy, player, creationCost, player, "economy-deposit-failed-refunded")
            }
        }
    }
}
