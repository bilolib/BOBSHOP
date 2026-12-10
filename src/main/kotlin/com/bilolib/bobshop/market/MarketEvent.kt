package com.bilolib.bobshop.market

import com.bilolib.bobshop.manager.LangManager
import org.bukkit.block.Block
import org.bukkit.block.Chest
import org.bukkit.block.DoubleChest
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.*
import org.bukkit.event.entity.EntityExplodeEvent
import org.bukkit.event.inventory.InventoryMoveItemEvent
import org.bukkit.event.inventory.InventoryOpenEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.Inventory

class MarketEvent : Listener {
    companion object {
        fun forInventory(inv: Inventory): Market? = when (val holder = inv.holder) {
            is Chest -> MarketDatabase.getMarket(holder.location) ?: (holder.inventory.holder as? DoubleChest)?.let { doubleMarket(it) }
            is DoubleChest -> doubleMarket(holder)
            else -> null
        }
        private fun doubleMarket(holder: DoubleChest): Market? = listOf(holder.leftSide, holder.rightSide)
            .filterIsInstance<Chest>().firstNotNullOfOrNull { MarketDatabase.getMarket(it.location) }
        fun forChest(block: Block): Market? = MarketDatabase.getMarket(block.location) ?: (if (block.type == org.bukkit.Material.CHEST || block.type == org.bukkit.Material.TRAPPED_CHEST) (block.state as? Chest)?.let { forInventory(it.inventory) } else null)
        fun isProtected(block: Block) = MarketDatabase.findBySign(block.location) != null || forChest(block) != null
    }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onBlockBreak(e: BlockBreakEvent) {
        if (!isProtected(e.block)) return
        e.isCancelled = true
        e.player.sendMessage(LangManager.getMessage("cannot-break-chest"))
    }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onChestClick(e: PlayerInteractEvent) {
        if (e.action != Action.RIGHT_CLICK_BLOCK && e.action != Action.LEFT_CLICK_BLOCK) return
        val market = e.clickedBlock?.let(::forChest) ?: return
        if (market.owner != e.player.uniqueId) {
            e.isCancelled = true
            e.player.sendMessage(LangManager.getMessage("market-not-owner"))
        }
    }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onOpen(e: InventoryOpenEvent) {
        val market = forInventory(e.inventory) ?: return
        if (market.owner != e.player.uniqueId) e.isCancelled = true
    }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onHopper(e: InventoryMoveItemEvent) {
        if (forInventory(e.source) != null || forInventory(e.destination) != null) e.isCancelled = true
    }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onEntityExplode(e: EntityExplodeEvent) { e.blockList().removeIf(::isProtected) }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onBlockExplode(e: BlockExplodeEvent) { e.blockList().removeIf(::isProtected) }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onPistonExtend(e: BlockPistonExtendEvent) { if (e.blocks.any { isProtected(it) || isProtected(it.getRelative(e.direction)) }) e.isCancelled = true }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onPistonRetract(e: BlockPistonRetractEvent) { if (e.blocks.any { isProtected(it) || isProtected(it.getRelative(e.direction.oppositeFace)) }) e.isCancelled = true }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onBurn(e: BlockBurnEvent) { if (isProtected(e.block)) e.isCancelled = true }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onSignChange(e: SignChangeEvent) { if (MarketDatabase.findBySign(e.block.location) != null) e.isCancelled = true }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onPlace(e: BlockPlaceEvent) {
        val chest = e.blockPlaced.state as? Chest ?: return
        val double = chest.inventory.holder as? DoubleChest
        if (double != null && doubleMarket(double) != null) { e.isCancelled = true; return }
        val data = chest.blockData as? org.bukkit.block.data.type.Chest ?: return
        for (face in listOf(org.bukkit.block.BlockFace.NORTH, org.bukkit.block.BlockFace.SOUTH, org.bukkit.block.BlockFace.EAST, org.bukkit.block.BlockFace.WEST)) {
            val adjacent = chest.block.getRelative(face)
            val other = adjacent.blockData as? org.bukkit.block.data.type.Chest ?: continue
            if (adjacent.type == chest.type && other.facing == data.facing && forChest(adjacent) != null) {
                e.isCancelled = true; return
            }
        }
    }
}
