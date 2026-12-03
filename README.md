<div align="center">
  <img src="assets/icon.png" alt="Logo" width="110">
  <h1>uipot's VeinDig</h1>
  <p><strong>I couldn't find any veinminer that worked for me, so I made my own (and it actually turned out well).</strong></p>
  <a href="https://modrinth.com/mod/uipots-veindig">
    <img src="assets/modrinth-available.png" alt="Available also on Modrinth" width="220">
  </a>
</div>

---

<h2 align="center">✨ Features ✨</h2>

- **In-Game Config Screen:** Full configuration GUI accessible via **Mod Menu**.
- **Balanced & Configurable:**
  - Adjust **Max Blocks** per dig (`1` to `256`).
  - Customize **Durability Multiplier** and **Hunger Multiplier**.
  - Allowing (or not) blocks using **Whitelist** and **Blacklist**.
- **Empty Hand Option:** Optional **Allow Empty Hand** toggle if you can dig with nothing in your hand.
- **Right Click Interactions:** Allows to use RMB on blocks like (examples):
  - Sweet Berry Bushes
  - Dirt-like blocks (with shovel and hoe)
  - Logs, Wood and Waxed Copper (with axe)
- **Tool Protection:** Optional **Prevent Tool Break** toggle stops digging right before your tool vanishes from existence.
- **Custom Dig Highlighting:** Preview every block that will be mined with a customizable outline color (R, G, B sliders in config).

---

<h2 align="center">📦 Requirements 📦</h2>

- **Minecraft:** `26.3`
- **Mod Loader:** [Fabric Loader](https://fabricmc.net/) (`>= 0.20.1`)
- **Required:** [Fabric API](https://modrinth.com/mod/fabric-api)
- **Optional (Recommended):** [Mod Menu](https://modrinth.com/mod/modmenu) for in-game configuration

---

<h2 align="center">⚙️ Configuration ⚙️</h2>

All settings can be changed in-game through **Mod Menu → uipot's VeinDig → Config**, or by editing `config/uipots-veindig.json`:

- **Max Blocks:** Maximum number of blocks mined in a single vein (default: `64`).
- **Durability Mult:** Multiplier for tool durability consumption (default: `1.0`).
- **Hunger Mult:** Multiplier for player exhaustion/hunger cost (default: `1.0`).
- **Prevent Tool Break:** Prevents breaking blocks if your tool only has 1 durability left (default: `ON`).
- **Allow Empty Hand:** Allows to veinmine without any item in hand (default: `OFF`).
- **Allow Right-Click Interactions:** Allows to mass use RMB on some blocks (default: `ON`).
- **Highlight Red / Green / Blue:** Custom RGB values (`0–255`) for the block outline and action bar counter.
- **Blacklist / Whitelist:** Comma-separated block IDs (e.g., `minecraft:bedrock, minecraft:spawner`).

---

<h2 align="center">🔗 Links & Author 🔗</h2>

- **Author:** uipotenter
- **Website / Contact:** [uipotenter.pl](https://uipotenter.pl)

---

<h2 align="center">📄 License 📄</h2>

This project is licensed under the **MIT License** – see the [LICENSE](LICENSE) file for details.
