package com.bilolib.bobshop.adminmenu

import com.bilolib.bobshop.BOBShop
import com.bilolib.bobshop.shopholo.ShopItemHolo
import com.bilolib.bobshop.manager.LangManager
import com.bilolib.bobshop.market.Market
import com.bilolib.bobshop.market.MarketDatabase
import com.bilolib.bobshop.market.MarketMode
import com.bilolib.bobshop.market.MarketOlusturma
import com.bilolib.bobshop.menu.marketmenueventlist.ChangeItemMenu
import com.bilolib.bobshop.menu.marketmenueventlist.DescriptionManager
import com.bilolib.bobshop.menu.marketmenueventlist.PriceChangeManager
import com.bilolib.bobshop.tabela.TabelaUpdate
import com.bilolib.bobshop.util.displayMode
import org.bukkit.ChatColor
import org.bukkit.Material
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import java.util.*

class AdminMenuEvent : Listener {

    @EventHandler
    fun onDrag(e: org.bukkit.event.inventory.InventoryDragEvent) {
        if (e.view.topInventory.holder is AdminView) e.isCancelled = true
    }

    @EventHandler
    fun onInventoryClick(e: InventoryClickEvent) {
        val player = e.whoClicked as? Player ?: return
        val view = e.view.topInventory.holder as? AdminView ?: return
        e.isCancelled = true
        if (e.clickedInventory != e.view.topInventory || !player.hasPermission("bobshop.admin")) return
        if (!e.isLeftClick && !e.isRightClick || e.isShiftClick) return
        val market = MarketDatabase.getMarket(view.chest) ?: return
        when (e.rawSlot) {
            35 -> {
                if (!MarketDatabase.removeMarket(market)) { player.sendMessage(LangManager.getMessage("trade-failed")); return }
                MarketOlusturma.markets.removeIf { it.chestLocation == market.chestLocation }
                ShopItemHolo.removeHologram(market.chestLocation)
                player.sendMessage(LangManager.getMessage("market-removed"))
                player.closeInventory()
            }
            10 -> {
                PriceChangeManager.requestPriceChange(player, market)
            }
            13 -> {
                DescriptionManager.requestDescription(player.uniqueId, market)
            }
            12 -> {
                toggleMarketMode(player, market)
            }
            11 -> {
                player.closeInventory()
                ChangeItemMenu.openPlayerInventoryMenu(player, market)
            }
            else -> return
        }
    }


    private fun toggleMarketMode(player: Player, market: Market) {
        // Güvenlik: main thread değilse ana threade dön
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(BOBShop.instance, Runnable { toggleMarketMode(player, market) })
            return
        }

        // 1) Enum ile çevir
        val before = market.mode
        market.mode = if (before == MarketMode.BUY) MarketMode.SELL else MarketMode.BUY

        // 2) RAM + DB (cache’i de günceller)
        MarketDatabase.saveOrUpdateMarket(market)

        // 3) UI'yi tek yerden yenile
        TabelaUpdate.update(market)
        ShopItemHolo.spawnOrUpdateHologram(
            BOBShop.instance,
            market.chestLocation,
            market.itemStack,
            market.description
        )

        // 4) Oyuncu bildirimi
        player.sendMessage(
            LangManager.getMessage("market-mode-changed")
                .replace("{mode}", displayMode(market.mode)) // displayMode(MarketMode)
        )

        player.closeInventory()
    }
}
