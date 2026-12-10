package com.bilolib.bobshop.market

import com.bilolib.bobshop.BOBShop
import org.bukkit.NamespacedKey
import org.bukkit.block.Chest
import org.bukkit.block.DoubleChest
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.persistence.PersistentDataType

class ChestOwnership : Listener {
    companion object {
        private fun key() = NamespacedKey(BOBShop.instance, "chest_owner")
        fun canCreate(player: Player, chest: Chest): Boolean {
            if (player.hasPermission("bobshop.admin")) return true
            val holder = chest.inventory.holder
            val parts = if (holder is DoubleChest) listOf(holder.leftSide, holder.rightSide).filterIsInstance<Chest>() else listOf(chest)
            val requireOwner = BOBShop.instance.config.getBoolean("protection.require-owned-chest", true)
            return parts.all { part ->
                val owner = part.persistentDataContainer.get(key(), PersistentDataType.STRING)
                owner == player.uniqueId.toString() || (owner == null && !requireOwner)
            }
        }
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onPlace(e: BlockPlaceEvent) {
        val chest = e.blockPlaced.state as? Chest ?: return
        chest.persistentDataContainer.set(key(), PersistentDataType.STRING, e.player.uniqueId.toString())
        chest.update(false, false)
    }
}
