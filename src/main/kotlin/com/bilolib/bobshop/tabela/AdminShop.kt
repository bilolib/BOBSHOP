package com.bilolib.bobshop.adminshop

import com.bilolib.bobshop.tabela.TradeSessions
import com.bilolib.bobshop.manager.LangManager
import com.bilolib.bobshop.market.Market
import com.bilolib.bobshop.market.MarketMode
import com.bilolib.bobshop.market.MarketOlusturma
import net.milkbowl.vault.economy.Economy
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.player.PlayerInteractEvent
import kotlin.math.min

class AdminShop(private val economy: Economy) : Listener {

    @EventHandler(priority = org.bukkit.event.EventPriority.HIGH, ignoreCancelled = true)
    fun onSignClick(e: PlayerInteractEvent) {
        if (e.hand != org.bukkit.inventory.EquipmentSlot.HAND || e.action != Action.RIGHT_CLICK_BLOCK) return
        val block = e.clickedBlock ?: return
        if (block.state !is org.bukkit.block.Sign) return
        val market = com.bilolib.bobshop.market.MarketDatabase.findBySign(block.location) ?: return
        val player = e.player
        if (!market.adminShop || player.isSneaking) return
        e.isCancelled = true
        val buying = market.mode == MarketMode.BUY
        TradeSessions.open(player, market, buying) { amount ->
            if (buying) handleBuy(player, market, amount) else handleSell(player, market, amount)
        }
    }


    /** Admin shop BUY: oyuncu admin'den satın alır (stok sınırsız) */
    private fun handleBuy(player: Player, market: Market, amount: Int) =
        com.bilolib.bobshop.tabela.TransactionManager.execute(economy, player, market, amount, true)

    private fun handleSell(player: Player, market: Market, amount: Int) =
        com.bilolib.bobshop.tabela.TransactionManager.execute(economy, player, market, amount, false)
}
