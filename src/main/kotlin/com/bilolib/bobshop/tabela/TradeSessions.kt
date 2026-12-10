package com.bilolib.bobshop.tabela

import com.bilolib.bobshop.BOBShop
import com.bilolib.bobshop.manager.LangManager
import com.bilolib.bobshop.market.Market
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.AsyncPlayerChatEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.scheduler.BukkitTask
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

object TradeSessions : Listener {
    private class Session(val market: Market, val buying: Boolean, val trade: (Int) -> Unit) {
        lateinit var timeout: BukkitTask
    }

    private val active = ConcurrentHashMap<UUID, Session>()

    fun open(player: Player, market: Market, buying: Boolean, trade: (Int) -> Unit) {
        if (!player.hasPermission("bobshop.trade")) { player.sendMessage(LangManager.getMessage("no-permission")); return }
        val id = player.uniqueId
        com.bilolib.bobshop.util.ChatInput.clear(id)
        val session = Session(market, buying, trade)
        session.timeout = Bukkit.getScheduler().runTaskLater(BOBShop.instance, Runnable {
            if (active.remove(id, session)) player.sendMessage(LangManager.getMessage("purchase-timeout"))
        }, BOBShop.instance.config.getLong("trade.timeout-seconds", 15L).coerceIn(5L, 120L) * 20L)
        active.put(id, session)?.timeout?.cancel()
        player.sendMessage(LangManager.getMessage(if (buying) "enter-amount.buy" else "enter-amount.sell"))
    }

    fun cancel(id: UUID) { active.remove(id)?.timeout?.cancel() }

    fun invalidate(market: Market) {
        for ((id, session) in active) {
            if (session.market.chestLocation == market.chestLocation && active.remove(id, session)) {
                session.timeout.cancel()
                Bukkit.getPlayer(id)?.sendMessage(cancelMessage(session))
            }
        }
    }

    private fun cancelMessage(session: Session) =
        LangManager.getMessage(if (session.buying) "purchase-cancelled" else "sell-cancelled")

    @EventHandler
    fun onChat(event: AsyncPlayerChatEvent) {
        val player = event.player
        val id = player.uniqueId
        val session = active[id] ?: return
        val input = event.message.trim()
        event.isCancelled = true
        Bukkit.getScheduler().runTask(BOBShop.instance, Runnable {
            if (active[id] !== session || !player.isOnline) return@Runnable
            val cancelled = input.equals(LangManager.getMessage("cancel"), ignoreCase = true)
            val amount = input.toIntOrNull()
            if (!cancelled && (amount == null || amount !in 1..TransactionManager.limit())) {
                player.sendMessage(LangManager.getMessage("invalid-number"))
                return@Runnable
            }
            if (!active.remove(id, session)) return@Runnable
            session.timeout.cancel()
            if (cancelled || !(session.market.price * (amount ?: 0)).isFinite() || !TransactionManager.validPrice(session.market.price)) {
                player.sendMessage(cancelMessage(session))
            } else {
                session.trade(requireNotNull(amount))
            }
        })
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        com.bilolib.bobshop.util.ChatInput.clear(event.player.uniqueId)
    }
}
