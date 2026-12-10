package com.bilolib.bobshop.util

import com.bilolib.bobshop.ayarmenu.more.ShopLimitManager
import com.bilolib.bobshop.ayarmenu.more.ShopPriceChangeListener
import com.bilolib.bobshop.market.MarketOlusturma
import com.bilolib.bobshop.menu.marketmenueventlist.DescriptionManager
import com.bilolib.bobshop.menu.marketmenueventlist.PriceChangeManager
import com.bilolib.bobshop.tabela.TradeSessions
import java.util.UUID

object ChatInput {
    fun clear(id: UUID) {
        TradeSessions.cancel(id)
        MarketOlusturma.waitingForPrice.remove(id)
        DescriptionManager.cancel(id)
        PriceChangeManager.cancel(id)
        ShopPriceChangeListener.cancel(id)
        ShopLimitManager.cancel(id)
    }
}
