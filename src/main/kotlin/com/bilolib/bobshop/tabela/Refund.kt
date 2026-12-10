package com.bilolib.bobshop.tabela

import com.bilolib.bobshop.BOBShop
import com.bilolib.bobshop.manager.LangManager
import net.milkbowl.vault.economy.Economy
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player

internal fun reportRefund(economy: Economy, payer: OfflinePlayer, amount: Double, customer: Player, successKey: String) {
    val result = runCatching { economy.depositPlayer(payer, amount) }
    val response = result.getOrNull()
    if (response?.transactionSuccess() == true) {
        customer.sendMessage(LangManager.getMessage(successKey))
        return
    }
    BOBShop.instance.logger.severe("Refund failed: payer=${payer.uniqueId}, customer=${customer.uniqueId}, amount=$amount, reason=${response?.errorMessage ?: result.exceptionOrNull()?.message}")
    TransactionManager.lock("Refund failed payer=${payer.uniqueId}, amount=$amount")
    customer.sendMessage(LangManager.getMessage("economy-refund-failed"))
    if (payer.uniqueId != customer.uniqueId) payer.player?.sendMessage(LangManager.getMessage("economy-refund-failed"))
}
