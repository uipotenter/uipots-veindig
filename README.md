# uipot's VeinDig

**I couldn't find any veinminer that worked for me, so I made my own (and it actually turned out well).**

## ✨ Features ✨



- **In-Game Config Screen:** Full configuration GUI accessible via **Mod Menu**.
- **Balanced & Configurable:**
  - Adjust **Max Blocks** per dig (`1` to `256`).
  - Customize **Durability Multiplier** and **Hunger Multiplier**.
  - Allowing (or not) blocks using **Whitelist** and **Blacklist**.
- **Tool Protection:** Optional **Prevent Tool Break** toggle stops digging right before your tool vanishes from existence.
- **Custom Dig Highlighting:** Preview every block that will be mined with a customizable outline color (R, G, B sliders in config).
---

## 📦 Requirements 📦

- **Minecraft:** `26.3`
- **Mod Loader:** [Fabric Loader](https://fabricmc.net/) (`>= 0.20.1`)
- **Required:** [Fabric API](https://modrinth.com/mod/fabric-api)
- **Optional (Recommended):** [Mod Menu](https://modrinth.com/mod/modmenu) for in-game configuration

---

## ⚙️ Configuration ⚙️

All settings can be changed in-game through **Mod Menu → uipot's VeinDig → Config**, or by editing `config/uipots-veindig.json`:

- **Max Blocks:** Maximum number of blocks mined in a single vein (default: `64`).
- **Durability Mult:** Multiplier for tool durability consumption (default: `1.0`).
- **Hunger Mult:** Multiplier for player exhaustion/hunger cost (default: `1.0`).
- **Prevent Tool Break:** Prevents breaking blocks if your tool only has 1 durability left (default: `ON`).
- **Highlight Red / Green / Blue:** Custom RGB values (`0–255`) for the block outline and action bar counter.
- **Blacklist / Whitelist:** Comma-separated block IDs (e.g., `minecraft:bedrock, minecraft:spawner`).

---

## 🔗 Links & Author

- **Author:** uipotenter
- **Website / Contact:** [uipotenter.pl](https://uipotenter.pl)
- **Source Code:** [GitHub](https://github.com/uipotenter/uipots-veindig)

---

## 📄 License

This project is licensed under the **MIT License** – see the [LICENSE](LICENSE) file for details.
