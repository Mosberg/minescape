# MineScape — CONTRIBUTING

Thanks for wanting to contribute to MineScape! This guide explains how to set up,
make changes, and submit them.

---

## Repo Context

MineScape lives under `test-mods/minescape/` in the
[universal-minecraft-modder](https://github.com/Mosberg/universal-minecraft-modder)
monorepo. The parent repo's [AGENTS.md](../../AGENTS.md) applies: behaviour goes in
`scripts/lib/` at the monorepo level; this mod's `common/` module holds loader-neutral
logic. Fabric and NeoForge modules only wrap loader APIs.

---

## Prerequisites

- **JDK 25** (auto-provisioned by the Gradle foojay resolver if absent)
- **Git**
- **PowerShell / Bash** (this repo uses `gradlew` / `gradlew.bat`)

---

## Setup

```sh
cd test-mods/minescape
.\gradlew.bat --version        # Windows (PowerShell)
# or
./gradlew --version            # Bash / Git Bash
```

The first run downloads the Gradle wrapper distribution and the Java toolchain.

---

## Commands

| Command | Purpose |
|---------|---------|
| `./gradlew build` | Build all loader jars (`*/build/libs`) |
| `./gradlew :common:test` | Run JUnit 5 unit tests |
| `./gradlew :fabric:runClient` | Start Fabric dev client |
| `./gradlew :fabric:runServer` | Start Fabric dev server |
| `./gradlew :neoforge:runClient` | Start NeoForge dev client |
| `./gradlew :neoforge:runServer` | Start NeoForge dev server |
| `./gradlew :neoforge:runData` | Run NeoForge data generation |
| `./gradlew clean` | Clean build outputs |

---

## Making Changes

1. **Create a branch** from `main`:
   ```sh
   git checkout -b feature/your-feature-name
   ```

2. **Add loader-neutral code in `common/`** whenever possible (skill data, XP
   tables, economy values, content declarations). Avoid loader imports there.

3. **Add loader-specific code in `fabric/` or `neoforge/`** only when you need
   loader APIs (networking, events, GUI, registration).

4. **Update metadata** in `gradle.properties` if you change mod version, name,
   or description. Both loader descriptors use quoted Gradle resource-expansion
   placeholders; keep placeholders inside TOML strings in
   `neoforge.mods.toml` so the source remains valid TOML.

5. **Add assets** (JSON + PNG) for new items/blocks. Follow the existing naming
   convention (`minescape:<name>`).

6. **Add or update tests** in `common/src/test/java/.../rpg/MineScapeRpgTest.java`.

7. **Update documentation:**
   - `TODO.md` — mark new tasks or progress
   - `PLAN.md` — if your work changes the roadmap
   - `ARCHITECTURE.md` — if you add new subsystems
   - `README.md` — only for user-facing command/layout changes

8. **Run checks:**
   ```sh
   ./gradlew build
   ./gradlew :common:test
   ```

---

## Code Style

- Java 25, standard Google-ish style (4-space indentation, braces on same line).
- Enum constants use `UPPER_SNAKE_CASE`; fields/methods use `camelCase`.
- Classes are `final` unless designed for extension; constructors private for
  utility classes.
- Loader-neutral classes must not import `net.fabricmc.*`, `net.neoforged.*`,
  or `net.minecraftforge.*`.

---

## Submitting Changes

1. Push your branch:
   ```sh
   git push origin feature/your-feature-name
   ```
2. Open a Pull Request against `main` in the parent repository.
3. Include a summary of what changed, which loader(s) you tested on, and any
   relevant `TODO.md` / `PLAN.md` updates.

---

## Out of Scope

Per the parent repo's AGENTS.md, do not contribute:
- Anti-cheat or DRM bypasses
- Multiplayer cheats
- Redistributed Minecraft code or assets
- Secrets (API keys, tokens, passwords)

---

## Questions

Open an issue in the parent repository or ask in the project's Discord / discussions.