# Pose Stack Guard

Client-side NeoForge 1.21.1 mod that fixes a rendering conflict between
**Better End: New Dawn** (armored elytra / "Lytra"), **Touch'n Motion** and
**Entity Model Features (EMF)**, and adds a small safety net for unbalanced render poses.

Developed against: NeoForge 1.21.1, Better End New Dawn 21.0.39, BCLib New Dawn 21.0.29,
Touch'n Motion 1.0.5, EMF 3.3.12. It does nothing to gameplay, saves or the network;
it only changes how the player is drawn. Install on clients only.

## The two problems

### 1. Crash: "Pose stack not empty"
Wearing a Better End armored elytra with Touch'n Motion installed crashed the client
with `IllegalStateException: Pose stack not empty` (thrown by vanilla's
`LevelRenderer.checkPoseStack` at the end of the frame).

The cause is an interaction between two mixins on vanilla's `CapeLayer.render`
(there is no extra cape layer; both mods inject into the one that already exists):

1. Touch'n Motion injects at the start of the method (`CapeTurnMixin`). It calls
   `CapeAndElytra.beginLayer`, which pushes a pose, and shifts the player's `yBodyRot`.
2. Better End injects at the start too (`CapeLayerMixin`) and cancels the method
   when the chest item is an `ArmoredElytra`, so the cape isn't drawn under the wings.
3. Touch'n Motion's matching cleanup (`endLayer`, undoing `yBodyRot`) is injected at the
   method's normal return points, which a cancel skips.

Result: one pose is never popped, and `yBodyRot` isn't restored either.

**Fix (`CapeLayerMixin`):** wrap the whole method with MixinExtras `@WrapMethod` and
return early when the chest item is Better End's `ArmoredElytra`. A method wrapper runs outside
other mods' injections, so neither Touch'n Motion's begin nor Better End's cancel happens,
and nothing is left unbalanced. The cape was going to be hidden anyway.

### 2. Wings ignoring animations
With EMF/Touch'n Motion, vanilla elytra wings follow the animated body, but the Lytra
wings stayed where the unanimated model would be.

The cause (from reading the decompiled classes): Better End New Dawn draws the wings
with its own `ArmoredElytraLayer`, which extends `RenderLayer` (not vanilla's `ElytraLayer`)
and has its own `ArmoredElytraModel`. That was done to stop wings being drawn twice with
animation mods (Better End issue #70). The side effect is that every hook other mods put on
vanilla's `ElytraLayer` (Touch'n Motion's `ElytraFollowMixin`, ETF, EMF's elytra support)
never applies to the Lytra.

**Fix (`ElytraLayerMixin` + `ArmoredElytraLayerMixin`):** send a chest-slot Lytra through
vanilla's `ElytraLayer` instead.
- `shouldRender` (NeoForge's overridable hook) returns true for BCLib elytra items.
- The call to `RenderType.armorCutoutNoCull` is wrapped to swap in the item's own wing texture
  (`BCLElytraItem.getModelTexture()`). Vanilla would otherwise prefer the player's cape/elytra skin.
- Better End's own layer is skipped for a chest-slot Lytra so the wings aren't drawn twice.

Trade-off: the wings now use vanilla's elytra model, so they look slightly larger than with
Better End's model (which reaches roughly ankle height). The `lytraWingScale` option shrinks or grows them.
Elytras in other slots (BCLib's slot provider) still use Better End's layer.

## Safety net
`EntityRenderDispatcherMixin` records the pose stack depth before each entity renders. If it is deeper
afterwards, some mod pushed without popping: the extra poses are popped and a one-line warning
is logged once per entity type. With the fix above it should normally stay silent.

## Config (`config/posestackguard-client.toml`)
Values are read live while the game runs.
| Option | Default | Effect |
|---|---|---|
| `lytraWingScale` | `1.0` | Size of the Lytra wings (0.5 to 1.5). 1.0 is vanilla elytra size; try about 0.9 to approach Better End's original size. |
| `debugLogging` | `false` | Log (once per class) any render layer that leaves a pose behind. Logging only. |

The cape fix, the vanilla-layer routing and the pose-stack safety net are always on.

## Project layout
- `PoseStackGuardMod`: empty client-only `@Mod` class that registers the config.
- `PoseStackGuardConfig`: the options above. Values are read live.
- `BclElytraCompat`: finds BCLib's `BCLElytraItem` by reflection, so Better End and BCLib
  aren't needed to compile. It lives outside the mixin package on purpose: mixin classes can't be
  referenced directly, ordinary helpers can.
- `mixin/`: `CapeLayerMixin`, `ElytraLayerMixin`, `ArmoredElytraLayerMixin`,
  `EntityRenderDispatcherMixin`, `LivingEntityRendererMixin` (debug), `PoseStackAccessor`.
- `src/main/resources/posestackguard.mixins.json`: lists the mixins (all under `client`).
- `src/main/templates/META-INF/neoforge.mods.toml`: mod metadata.

## Building
1. JDK 21, IntelliJ IDEA Community, and the NeoForge 1.21.1 MDK (ModDevGradle).
2. Put this `src/` folder in place of the MDK's `src/`; set `mod_id=posestackguard` in `gradle.properties`.
3. `gradlew runClient` to test, `gradlew build` to build. Use the jar in `build/libs/` without `-sources`.
   (The mods.toml must exist in only one place: `src/main/templates/META-INF/` or `src/main/resources/META-INF/`.)

## Finding and fixing other render conflicts
1. Turn on `debugLogging` and look in `logs/latest.log` for `[PoseStackGuard]` lines naming the layer.
2. Launch with `-Dmixin.debug.export=true`. Merged classes appear in `.mixin.out/class/...`; open them in
   IntelliJ. Merged code is marked `@MixinMerged(mixin = "...")`, which tells you which mod added what, and in what order.
3. Add a mixin class under `mixin/`, list it in `posestackguard.mixins.json` under `client`, and prefer
   `@WrapMethod`/`@WrapOperation` over `@Redirect` so you compose with other mods instead of fighting them.
4. After updating Better End, BCLib, Touch'n Motion or EMF, check `latest.log` for mixin errors: these mixins
   target classes in those mods and can break if names or signatures change.

## Ideas for upstream
- Better End New Dawn could let vanilla's `ElytraLayer` draw BCLib elytras through the `shouldRender` hook
  and texture hooks NeoForge provides, instead of a separate layer.
- Touch'n Motion could pair `beginLayer`/`endLayer` with try/finally or inject after other mods' cancels.

## Mod icon
Put a square PNG (128x128 or 256x256 works well) in `src/main/resources/` and point to it from
`neoforge.mods.toml` inside the `[[mods]]` block: `logoFile="posestackguard.png"`. For pixel art,
add `logoBlur=false`. The Mods screen shows it. CurseForge and Modrinth take their own project icon at upload.
