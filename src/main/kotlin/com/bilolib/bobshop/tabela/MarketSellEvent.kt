package com.bilolib.bobshop.tabela

import com.bilolib.bobshop.tabela.TradeSessions
import com.bilolib.bobshop.manager.LangManager
import com.bilolib.bobshop.market.Market
import com.bilolib.bobshop.market.MarketOlusturma
import com.bilolib.bobshop.market.MarketMode
import net.milkbowl.vault.economy.Economy
import org.bukkit.Bukkit
import org.bukkit.block.Chest
import org.bukkit.block.Sign
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.ItemStack
import kotlin.math.min

class MarketSellEvent(private val economy: Economy) : Listener {

    @EventHandler(priority = org.bukkit.event.EventPriority.HIGH, ignoreCancelled = true)
    fun onSignClick(e: PlayerInteractEvent) {
        if (e.hand != org.bukkit.inventory.EquipmentSlot.HAND || e.action != Action.RIGHT_CLICK_BLOCK) return
        val block = e.clickedBlock ?: return
        if (block.state !is org.bukkit.block.Sign) return
        val market = com.bilolib.bobshop.market.MarketDatabase.findBySign(block.location) ?: return
        val player = e.player
        if ((player.isSneaking && player.hasPermission("bobshop.admin")) || market.adminShop || market.owner == player.uniqueId || market.mode != MarketMode.SELL) return
        e.isCancelled = true
        val buying = false
        TradeSessions.open(player, market, buying) { amount ->
            handleSell(player, amount, market)
        }
    }


    private fun handleSell(player: Player, amount: Int, market: Market) =
        TransactionManager.execute(economy, player, market, amount, false)
}
