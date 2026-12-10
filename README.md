<p align="center">
  <img src="https://cdn.modrinth.com/data/cached_images/fd977f8c7c72708c2b28de4e0c14262f98ee784a.png" alt="BOBSHOP" width="400">
</p>

<h1 align="center">BOBSHOP — Player Shop & Economy System</h1>

<p align="center">
  <strong>Create. Trade. Grow.</strong>
</p>

<p align="center">
  Create and manage player shops with customizable settings,
  built-in holograms and transaction safeguards.
</p>

<p align="center">
  <em>Free • GUI-Based • Customizable • Vault Economy</em>
</p>

<p align="center">
  <a href="https://github.com/bilolib/BOBSHOP">
    <img src="https://img.shields.io/badge/GitHub-Source-black?logo=github" alt="GitHub">
  </a>
  <a href="https://github.com/bilolib/BOBSHOP/blob/main/LICENSE.md">
    <img src="https://img.shields.io/badge/License-Non--Commercial-blue" alt="License">
  </a>
  <a href="https://papermc.io/">
    <img src="https://img.shields.io/badge/Platform-Paper-blue" alt="Paper">
  </a>
  <img src="https://img.shields.io/badge/Java-25-orange" alt="Java 25">
</p>

<p align="center">
  <a href="https://modrinth.com/plugin/bobshop/versions">Downloads</a> •
  <a href="https://github.com/bilolib/BOBSHOP/issues">Report a Bug</a> •
  <a href="https://modrinth.com/user/BiloliB">More Projects</a>
</p>

![BobShopBanner](https://cdn.modrinth.com/data/cached_images/87efdcf3d39987d8f92a519ef34e64ea4a57804d.png)

---

## 🌟 What is BOBSHOP?

**BOBSHOP** is a chest-based player shop plugin designed for Paper servers.

It allows players to create their own shops, buy and sell items, manage prices, and customize shop displays through an intuitive in-game interface.

Whether you are running a Survival, SMP or economy-focused server, BOBSHOP provides the tools to build a player-driven marketplace.

With built-in holograms, persistent SQLite storage and transaction safeguards, BOBSHOP keeps shop management simple without requiring external hologram plugins.

---

## ✨ Features

### 🛒 Player Shops

- Create shops using Minecraft chests.
- Single and double chest support.
- Buy and sell modes.
- Customizable item prices.
- Automatic shop sign creation.
- Automatic stock information updates.
- Change shop items without recreating the shop.
- Manage shops through in-game GUI menus.
- Configurable shop creation costs.
- Configurable shop limits.

### 💰 Economy Integration

- Vault economy integration.
- Support for compatible Vault economy providers.
- Player-to-player transactions.
- Admin shops with unlimited stock.
- Configurable maximum transaction amounts.
- Configurable maximum item prices.
- Inventory space and stock validation.
- Economy balance validation.

### 🪧 Built-in Holograms

- Floating item displays above shops.
- Custom holographic descriptions.
- Automatic hologram updates.
- Configurable description length.
- Configurable line spacing.
- Enable or disable holograms globally.
- No external hologram plugin required.

### 🛡️ Protection & Transaction Safeguards

- Chest ownership validation.
- Permission-based shop creation and trading.
- Shop interaction protection.
- Configurable transaction distance limits.
- Transaction and shop creation timeouts.
- Invalid price and amount validation.
- Compensation mechanisms for failed economy transactions.
- Transaction error logging.
- Automatic trading suspension when critical transaction failures are detected.
- Inventory interaction safeguards in management menus.

These safeguards are designed to improve transaction reliability. Complete exploit resistance and crash recovery are not guaranteed.

### 💾 Data & Configuration

- Persistent SQLite database.
- Automatic database backups.
- Configurable backup intervals.
- Configurable backup retention.
- Customizable language files.
- English language file included.
- Configuration and language reload support.

---

## 📋 Requirements

| Requirement | Details |
| --- | --- |
| Server Software | Paper |
| Minecraft | 26.1.2 — current source build target |
| Java | 25 |
| Vault | Required |
| Economy Provider | Required |
| Hologram Plugin | Not required |
| External Database | Not required |
| Client-Side Mods | Not required |

Other Minecraft versions and server implementations should be tested before production use.

### Required Plugins

- [Vault](https://modrinth.com/plugin/vault)
- A compatible Vault economy provider, such as EssentialsX Economy or XConomy.

**Important:** Vault is an economy bridge and does not provide an economy system by itself. A compatible economy provider must also be installed.

---

## 📦 Installation

1. Download the appropriate BOBSHOP release from the [Versions page](https://modrinth.com/plugin/bobshop/versions).
2. Make sure your server meets the version and Java requirements.
3. Install Vault and a compatible economy provider.
4. Place the BOBSHOP `.jar` file inside your server's `plugins/` folder.
5. Start your server.
6. Run `/bobshop` as an administrator.
7. Configure your shop settings and start creating shops.

### Updating from an Older Version

Before updating:

- Stop your server.
- Back up your existing plugin JAR.
- Back up the entire BOBSHOP data folder.
- Replace the old JAR with the new version.
- Restart your server.

Do not delete your existing database unless you intend to reset all saved shops.

Use a full server restart when installing or updating the plugin.

---

## 🎮 How to Use

<details>
<summary>🛒 Creating a Player Shop</summary>

### Step 1 — Place a Chest

Place a chest in the desired shop location.

Chest ownership protection is enabled by default. Players must use a chest they own.

Older chests without ownership information may need to be replaced.

### Step 2 — Select an Item

Hold the item you want to trade in your main hand.

### Step 3 — Create the Shop

Left-click the chest while holding the selected item.

Enter the desired unit price in chat.

### Step 4 — Start Trading

BOBSHOP automatically creates the shop sign and, when enabled, its hologram.

Your shop is now ready to use.

Make sure the chest contains enough stock when selling items to other players.

</details>

<details>
<summary>⚙️ Plugin Settings Menu</summary>

### /bobshop

<p align="center">
  <img src="https://cdn.modrinth.com/data/cached_images/feb52c856eff98f691708046c1c4528041421ddc.gif" width="700" alt="BOBSHOP Settings Menu">
</p>

The settings menu allows administrators to manage the main plugin options directly in-game.

| Option | Description |
| --- | --- |
| Shop Creation Price | Configure how much players pay to create a shop. |
| Hologram Toggle | Enable or disable shop holograms. |
| Description Toggle | Enable or disable holographic descriptions. |
| Shop Limit | Set the maximum number of shops per player. |

Requires `bobshop.admin`.

</details>

<details>
<summary>🛍️ Player Shop Management Menu</summary>

### Right-click your own shop sign

<p align="center">
  <img src="https://cdn.modrinth.com/data/cached_images/0ac75916a521c799fee5077c2d8405cc555d3dcc.gif" width="700" alt="Player Shop Management Menu">
</p>

Players can manage their own shops without manually editing configuration files.

| Option | Description |
| --- | --- |
| Change Price | Change the unit price of the selected item. |
| Change Item | Select a different item to trade. |
| Change Mode | Switch between Buy and Sell modes. |
| Description | Customize the floating description above the shop. |
| Remove Shop | Remove the shop from the marketplace. |

</details>

<details>
<summary>🏦 Admin Shop Management Menu</summary>

### Shift + Right-click a shop sign

<p align="center">
  <img src="https://cdn.modrinth.com/data/cached_images/c5ff18b7fb4e5e04ab91ec1a75302e16c8838901.gif" width="700" alt="Admin Shop Management Menu">
</p>

Administrators can manage existing player shops through a dedicated administration menu.

| Option | Description |
| --- | --- |
| Change Price | Modify the shop's unit price. |
| Change Item | Change the selected shop item. |
| Change Mode | Switch between Buy and Sell modes. |
| Description | Edit the shop's holographic description. |
| Admin Shop | Toggle unlimited-stock server shop mode. |
| Remove Shop | Remove the selected shop. |

Admin shops do not depend on a player's chest stock or economy balance in the same way as regular player shops.

Requires `bobshop.admin`.

</details>

<details>
<summary>💰 Buying & Selling Items</summary>

Trading with shops is simple.

1. Find a shop.
2. Check the item, price and shop mode.
3. Right-click the shop sign.
4. Enter the desired amount in chat.

BOBSHOP validates the transaction before transferring items and money.

### Shop Modes

| Mode | Description |
| --- | --- |
| Buy | Players purchase items from the shop. |
| Sell | Players sell items to the shop. |

Always check the displayed unit price before entering an amount.

Type `cancel` to cancel a pending transaction when using the default English language file.

Pending transactions expire automatically after the configured timeout.

</details>

---

## ⚔️ Commands & Permissions

### Commands

| Command | Description | Permission |
| --- | --- | --- |
| `/bobshop` | Open the plugin settings menu. | `bobshop.admin` |
| `/bobshop reload` | Reload supported configuration and language settings. | `bobshop.admin` |

### Permissions

| Permission | Description | Default |
| --- | --- | --- |
| `bobshop.admin` | Manage all shops and plugin settings. | OP |
| `bobshop.create` | Create player shops. | Everyone |
| `bobshop.trade` | Buy and sell items through shops. | Everyone |

Administrators inherit the shop creation and trading permissions.

---

## ⚙️ Configuration Guide

<details>
<summary>📋 General Settings</summary>

BOBSHOP generates a configuration file when the plugin is started.

### Shop Settings

```yaml
language: en

sign: OAK_WALL_SIGN

shop-price: 10
shop-limit: 5

hologram: true
```

| Setting | Description |
| --- | --- |
| `language` | Active language file. |
| `sign` | Wall sign material used for shops. |
| `shop-price` | Cost of creating a new shop. |
| `shop-limit` | Maximum shops per regular player. |
| `hologram` | Enable or disable shop holograms. |

</details>

<details>
<summary>🪧 Hologram Configuration</summary>

```yaml
holo-description:
  maxlinechars: 12
  maxlines: 3
  maxchars: 30
  linespacing: 0.22
  enabled: true
```

| Setting | Description |
| --- | --- |
| `maxlinechars` | Maximum characters per line. |
| `maxlines` | Maximum number of description lines. |
| `maxchars` | Maximum total description characters. |
| `linespacing` | Vertical spacing between lines. |
| `enabled` | Enable holographic descriptions. |

BOBSHOP includes its own hologram system.

No external hologram plugin is required.

</details>

<details>
<summary>🛡️ Transaction & Protection Settings</summary>

```yaml
trade:
  max-items: 2304
  max-unit-price: 1000000000.0
  max-distance: 8.0
  timeout-seconds: 15

protection:
  require-owned-chest: true
  creation-timeout-seconds: 30
```

| Setting | Description |
| --- | --- |
| `max-items` | Maximum item amount per transaction. |
| `max-unit-price` | Maximum permitted unit price. |
| `max-distance` | Maximum allowed transaction distance. |
| `timeout-seconds` | Time allowed to enter a transaction amount. |
| `require-owned-chest` | Require chest ownership when creating shops. |
| `creation-timeout-seconds` | Time allowed to complete shop creation. |

These settings help prevent invalid transactions and unauthorized shop creation.

</details>

<details>
<summary>💾 Database & Automatic Backups</summary>

BOBSHOP uses SQLite to store shop information.

An external MySQL or MariaDB server is not required.

### Default Backup Settings

```yaml
backups: true
backup-interval: 30
keep: 5
```

| Setting | Description |
| --- | --- |
| `backups` | Enable automatic database backups. |
| `backup-interval` | Backup interval in minutes. |
| `keep` | Number of backups to retain. |

Database backups are not a replacement for full server backups.

Always back up your server before installing major updates.

</details>

<details>
<summary>🌍 Language Customization</summary>

BOBSHOP supports customizable language files through its `lang/` directory.

English (`en.yml`) is included by default.

You can create your own translation by copying the English language file and editing its messages.

For example, to use a custom Turkish translation:

```yaml
language: tr
```

Make sure the corresponding `tr.yml` file exists inside the plugin's `lang/` directory.

Custom translations are welcome!

After editing supported configuration or language settings, execute:

```text
/bobshop reload
```

</details>

---

## 🔒 Transaction Reliability

BOBSHOP includes transaction safeguards designed to reduce common shop and economy issues.

The plugin validates:

- Player permissions.
- Shop availability.
- Item amounts.
- Item prices.
- Available inventory space.
- Available shop stock.
- Economy transaction results.
- Player distance from the shop.

If a critical economy transaction failure occurs, BOBSHOP can suspend trading and record the issue for administrator review.

Relevant diagnostic files may include:

```text
transactions.lock
transaction-errors.log
```

Administrators should investigate and reconcile affected transactions before removing the transaction lock and restarting the server.

Vault does not provide an atomic transfer API, so complete protection against every economy provider failure cannot be guaranteed.

---

## 🛠️ Development

BOBSHOP is developed using:

- Kotlin
- Maven
- Paper API
- Vault API
- SQLite
- HikariCP

The source code is publicly available on GitHub.

[View Source Code](https://github.com/bilolib/BOBSHOP)

---

## ⚠️ Important Information

BOBSHOP is under active development.

- Paper is the current development target.
- Folia support is not currently provided.
- Barrel-based shops are not currently supported.
- Tax systems and permission-based tax discounts are not included in the current source version.
- English is the only bundled language file.
- Compatibility with third-party economy and protection plugins may vary.
- Test new releases on a development server before using them in production.

Please report any unexpected behavior or compatibility issues.

---

## 💙 Why BOBSHOP?

BOBSHOP focuses on providing an accessible player marketplace without unnecessary complexity.

- No external hologram plugin.
- No external database server.
- No client-side mods.
- In-game shop management.
- Customizable shop displays.
- Player and admin shops.
- Transaction validation and safeguards.

Build your economy. Let your players trade.

---

## 🤝 Support & Feedback

BOBSHOP was inspired by QuickShop and developed with its own features and implementation.

As an independent developer, I appreciate feedback, suggestions, translation contributions and bug reports.

When reporting an issue, please include:

- BOBSHOP version.
- Minecraft and Paper version.
- Java version.
- Economy provider.
- Steps to reproduce the issue.
- Relevant console errors or logs.

[Report a Bug or Suggest a Feature](https://github.com/bilolib/BOBSHOP/issues)

---

## 📜 License

BOBSHOP is distributed under a modified MIT license with a non-commercial restriction.

The software is free to use for non-commercial purposes under the included license.

Commercial use and sale of the software are restricted.

Please refer to the complete license terms before using or redistributing the software.

[Read the Full License](https://github.com/bilolib/BOBSHOP/blob/main/LICENSE.md)

---

## ❤️ More Projects

### [BOBCASE](https://modrinth.com/plugin/bobcase)

A customizable crate-opening plugin featuring:

- CS:GO-style opening animations.
- Roulette animations.
- Scratch-to-Win animations.
- Custom rewards and probabilities.
- GUI-based administration.
- Ten bundled languages.
- Persistent SQLite storage.

### [BOBITEM](https://github.com/bilolib/BOBITEM)

A custom content engine for Paper featuring:

- Custom items and blocks.
- 2D textures and 3D models.
- Custom armor and shields.
- Custom ore generation.
- Automatic resource pack generation.
- Built-in resource pack hosting.
- Developer API.

Discover all my projects on my [Modrinth profile](https://modrinth.com/user/BiloliB).

---

<h2 align="center">Create. Trade. Grow.</h2>

<p align="center">
  <em>More Than Just a Shop.</em>
</p>

<p align="center">
  Developed by <a href="https://github.com/bilolib">BiloliB</a>
</p>

---

## 📜 License

This project is licensed under the **MIT License**.

- Free for personal and commercial use.
- Modification and redistribution are permitted.
- Copyright and license notices must be preserved.
- Third-party content remains subject to its respective licenses.

© 2025-2026 BiloliB
