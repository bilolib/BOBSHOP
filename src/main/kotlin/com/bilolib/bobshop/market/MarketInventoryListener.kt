package com.bilolib.bobshop.market

import com.bilolib.bobshop.manager.LangManager
import org.bukkit.ChatColor
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryOpenEvent
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.block.Block
import org.bukkit.inventory.Inventory
import org.bukkit.block.Sign


class MarketInventoryListener : Listener {

    @EventHandler
    fun onInventoryOpen(event: InventoryOpenEvent) {
        if (event.isCancelled) return
        MarketEvent.forInventory(event.inventory)?.let(::updateMarketSign)
    }

    private fun updateMarketSign(market: Market) = com.bilolib.bobshop.tabela.TabelaUpdate.update(market)
}
