# Pose Stack Guard

Client-side **NeoForge 1.21.1** mod that fixes rendering conflicts between **Better End: New Dawn** (armored elytra / "Lytra"), **Touch'n Motion**, and **Entity Model Features (EMF)**, while adding a safety net for unbalanced render poses.

> [!IMPORTANT]
> **Client-Side Only:** This mod does not affect gameplay, saves, or network packets; it only changes how the player is rendered. Install on clients only.

### Tested Environment
* **Mod Loader:** NeoForge `1.21.1`
* **Target Mods:** Better End: New Dawn `21.0.39`, BCLib: New Dawn `21.0.29`, Touch'n Motion `1.0.5`, EMF `3.3.12`

---

## The Two Problems & Fixes

### 1. Crash: `IllegalStateException: Pose stack not empty`
Wearing a Better End armored elytra with Touch'n Motion installed crashed the client with `IllegalStateException: Pose stack not empty` (thrown by vanilla's `LevelRenderer.checkPoseStack` at the end of the frame).

**The Cause:**  
Both mods inject into vanilla's `CapeLayer.render`:
1. **Touch'n Motion** injects at the start of the method (`CapeTurnMixin`), calling `CapeAndElytra.beginLayer` (which pushes a pose) and shifting the player's `yBodyRot`.
2. **Better End** also injects at the start (`CapeLayerMixin`) and cancels the method when the chest item is an `ArmoredElytra` so the cape isn't drawn underneath the wings.
3. **Touch'n Motion's** cleanup (`endLayer`, restoring `yBodyRot`) is injected at normal return points, which an early cancel skips—leaving one pose unpopped and `yBodyRot` unrestored.

**The Fix (`CapeLayerMixin`):**  
Wraps the entire method using MixinExtras `@WrapMethod` to return early when the chest item is Better End's `ArmoredElytra`. Because a method wrapper executes outside other mods' injections, neither Touch'n Motion's `beginLayer` nor Better End's cancel triggers, keeping the pose stack balanced.

---

### 2. Wings Ignoring Animations
With EMF or Touch'n Motion installed, vanilla elytra wings follow the animated player body, whereas Lytra wings remained rigid in their unanimated position.

**The Cause:**  
Better End: New Dawn renders its wings using a custom `ArmoredElytraLayer` (extending `RenderLayer` rather than vanilla's `ElytraLayer`) and its own `ArmoredElytraModel` to prevent double-rendering with animation mods (Better End issue #70). As a result, hooks placed on vanilla's `ElytraLayer` by Touch'n Motion (`ElytraFollowMixin`), ETF, and EMF never apply to the Lytra.

**The Fix (`ElytraLayerMixin` + `ArmoredElytraLayerMixin`):**  
Routes chest-slot Lytras through vanilla's `ElytraLayer`:
* `shouldRender` (NeoForge's overridable hook) returns `true` for BCLib elytra items.
* `RenderType.armorCutoutNoCull` is wrapped to swap in the item's own wing texture (`BCLElytraItem.getModelTexture()`), preventing vanilla from defaulting to the player's cape texture.
* Better End's custom render layer is skipped for chest-slot Lytras so wings aren't drawn twice.

> [!NOTE]
> **Visual Trade-off:** Because the wings now use vanilla's elytra model, they appear slightly larger than Better End's original model (which reaches roughly ankle height). Use the `lytraWingScale` config option to adjust their size. Elytras equipped in other slots (via BCLib's slot provider) continue to use Better End's layer.

---

## Safety Net
`EntityRenderDispatcherMixin` records the pose stack depth before each entity renders. If the stack is deeper afterward, it automatically pops the leftover poses and logs a single-line warning once per entity type. With the fixes above, this remains silent during normal play.

---

## Configuration (`config/posestackguard-client.toml`)
Config values are read live while the game is running. The cape fix, vanilla-layer routing, and pose-stack safety net are always active.

| Option | Default | Effect |
| :--- | :---: | :--- |
| `lytraWingScale` | `1.0` | Scale of the Lytra wings (`0.5` to `1.5`). `1.0` matches vanilla elytra size; try `~0.9` to match Better End's original proportions. |
| `debugLogging` | `false` | Logs (once per class) any render layer that leaves an unpopped pose behind. |

---

## Project Layout
* `PoseStackGuardMod` — Client-only `@Mod` entry point that registers the configuration.
* `PoseStackGuardConfig` — Live configuration definitions.
* `BclElytraCompat` — Locates BCLib's `BCLElytraItem` via reflection so Better End and BCLib are not required as compile-time dependencies. Kept outside the `mixin` package intentionally.
* `mixin/` — Contains `CapeLayerMixin`, `ElytraLayerMixin`, `ArmoredElytraLayerMixin`, `EntityRenderDispatcherMixin`, `LivingEntityRendererMixin` (debug), and `PoseStackAccessor`.
* `src/main/resources/posestackguard.mixins.json` — Mixin configuration (all registered under `client`).
* `src/main/templates/META-INF/neoforge.mods.toml` — NeoForge mod metadata.

---

## Building from Source
1. Ensure you have **JDK 21**, **IntelliJ IDEA**, and the **NeoForge 1.21.1 MDK** (ModDevGradle).
2. Replace the MDK's `src/` directory with this repository's `src/` folder, and set `mod_id=posestackguard` in `gradle.properties`.
   > Ensure `neoforge.mods.toml` exists in only **one** location (`src/main/templates/META-INF/` or `src/main/resources/META-INF/`).
3. Run the Gradle tasks via terminal or IntelliJ:
   ```bash
   # Test in a development client
   ./gradlew runClient

   # Compile the release JAR
   ./gradlew build
