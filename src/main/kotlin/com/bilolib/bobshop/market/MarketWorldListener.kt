package com.bilolib.bobshop.market

import com.bilolib.bobshop.BOBShop
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.world.WorldLoadEvent
import org.bukkit.event.world.WorldUnloadEvent

class MarketWorldListener : Listener {
    @EventHandler
    fun onLoad(e: WorldLoadEvent) {
        try {
            MarketDatabase.flush()
            MarketOlusturma.markets.addAll(MarketDatabase.loadMarkets(e.world.name))
        } catch (ex: Exception) { BOBShop.instance.logger.log(java.util.logging.Level.SEVERE, "Cannot load shops in ${e.world.name}", ex) }
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onUnload(e: WorldUnloadEvent) { MarketDatabase.unloadWorld(e.world) }
}
