package com.bilolib.bobshop.shopholo

import org.bukkit.ChatColor
import org.bukkit.Location
import org.bukkit.entity.Display
import org.bukkit.entity.ItemDisplay
import org.bukkit.entity.TextDisplay
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.java.JavaPlugin

object ShopItemHolo {
    private class Hologram(val icon: ItemDisplay, val lines: MutableList<TextDisplay> = mutableListOf())
    private val holograms = mutableMapOf<Location, Hologram>()
    private val colors = Regex("&[0-9a-fk-or]", RegexOption.IGNORE_CASE)

    private fun stripColorCodes(s: String): String {
        return s.replace(colors, "")
    }

    private fun wrapMultiline(desc: String, maxChars: Int, maxLines: Int): List<String> {
        val words = desc.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        var currentLen = 0

        fun pushLine() {
            if (current.isNotEmpty()) {
                lines.add(current.toString().trim())
                current = StringBuilder()
                currentLen = 0
            }
        }

        for (word in words) {
            val visibleLen = stripColorCodes(word).length
            if (visibleLen > maxChars) {
                var remaining = word
                while (stripColorCodes(remaining).length > maxChars && lines.size < maxLines) {
                    var take = 0
                    var visible = 0
                    while (take < remaining.length && visible < maxChars) {
                        if (take + 1 < remaining.length && remaining[take] == '&' &&
                            remaining[take + 1].lowercaseChar() in "0123456789abcdefklmnor"
                        ) {
                            take += 2
                        } else {
                            take += 1
                            visible += 1
                        }
                    }
                    lines.add(remaining.substring(0, take))
                    remaining = remaining.substring(take)
                }
                if (remaining.isNotEmpty()) {
                    current.append(remaining).append(' ')
                    currentLen = stripColorCodes(current.toString()).length
                }
                if (lines.size >= maxLines) break
                continue
            }

            if (currentLen + visibleLen > maxChars && current.isNotEmpty()) {
                pushLine()
                if (lines.size >= maxLines) break
            }
            current.append(word).append(' ')
            currentLen += visibleLen
        }

        if (lines.size < maxLines) pushLine()
        return lines.take(maxLines)
    }

    fun spawnOrUpdateHologram(plugin: JavaPlugin, chestLocation: Location, item: ItemStack, description: String? = null) {
        val world = chestLocation.world ?: return
        if (!plugin.config.getBoolean("hologram", true) ||
            !world.isChunkLoaded(chestLocation.blockX shr 4, chestLocation.blockZ shr 4)) return

        val base = chestLocation.clone().add(0.5, 1.25, 0.5)
        var holo = holograms[chestLocation]
        if (holo == null || !holo.icon.isValid) {
            removeHologram(chestLocation)
            val icon = world.spawn(base, ItemDisplay::class.java) {
                it.isPersistent = false
                it.billboard = Display.Billboard.VERTICAL
                it.itemDisplayTransform = ItemDisplay.ItemDisplayTransform.GROUND
            }
            holo = Hologram(icon)
            holograms[chestLocation.clone()] = holo
        }
        holo.icon.setItemStack(item.clone())
        val lines = if (plugin.config.getBoolean("holo-description.enabled", true) && !description.isNullOrBlank()) {
            wrapMultiline(description.trim(), plugin.config.getInt("holo-description.maxlinechars", 12).coerceAtLeast(1),
                plugin.config.getInt("holo-description.maxlines", 3).coerceAtLeast(0))
        } else emptyList()
        val spacing = plugin.config.getDouble("holo-description.linespacing", 0.22)
        while (holo.lines.size > lines.size) holo.lines.removeAt(holo.lines.lastIndex).remove()
        for ((i, line) in lines.withIndex()) {
            val loc = base.clone().add(0.0, spacing * (lines.size + 1 - i), 0.0)
            val display = holo.lines.getOrNull(i) ?: world.spawn(loc, TextDisplay::class.java) {
                it.isPersistent = false
                it.billboard = Display.Billboard.CENTER
                it.backgroundColor = org.bukkit.Color.fromARGB(0, 0, 0, 0)
            }.also(holo.lines::add)
            if (display.location != loc) display.teleport(loc)
            display.text = ChatColor.translateAlternateColorCodes('&', line)
        }
    }

    fun removeAll() = holograms.keys.toList().forEach(::removeHologram)

    fun removeHologram(chestLocation: Location) {
        val holo = holograms.remove(chestLocation) ?: return
        holo.icon.remove()
        holo.lines.forEach { it.remove() }
    }
}
