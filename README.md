# Pose Stack Guard

Client-side NeoForge 1.21.1 mod that fixes a rendering conflict between
**Better End: New Dawn** (armored elytra / "Lytra"), **Touch'n Motion** and
**Entity Model Features (EMF)**, and adds a small safety net for unbalanced render poses.

Developed against: NeoForge 1.21.1, Better End New Dawn 21.0.39, BCLib New Dawn 21.0.29,
Touch'n Motion 1.0.5, EMF 3.3.12.
It only changes how the player is drawn. Install on clients only.

## The two problems

### 1. Crash: "Pose stack not empty"
Wearing a Better End armored elytra with Touch'n Motion installed crashed the client
with `IllegalStateException: Pose stack not empty` (thrown by vanilla's
`LevelRenderer.checkPoseStack` at the end of the frame).

The cause is an interaction between two mixins on vanilla's `CapeLayer.render`:

1. Touch'n Motion injects at the start of the method (`CapeTurnMixin`). It calls
   `CapeAndElytra.beginLayer`, which pushes a pose, and shifts the player's `yBodyRot`.
2. Better End injects at the start too (`CapeLayerMixin`) and cancels the method
   when the chest item is an `ArmoredElytra`, so the cape isn't drawn under the wings.
3. Touch'n Motion's matching cleanup (`endLayer`, undoing `yBodyRot`) is injected at the
   method's normal return points, which the cancel skips.

Result: one pose is never popped, and `yBodyRot` isn't restored either, which causes a crash.

**Fix:** skip vanilla cape rendering for Better End's armored elytra before the conflicting hooks run.

### 2. Wings ignoring animations
With EMF/Touch'n Motion, vanilla elytra wings follow the animated body, but the Lytra
wings stay where the unanimated model would be.

The cause (from reading the decompiled classes): Better End New Dawn draws the wings
with its own `ArmoredElytraLayer`, which extends `RenderLayer` (not vanilla's `ElytraLayer`)
and has its own `ArmoredElytraModel`. That was done to stop wings being drawn twice with
animation mods (Better End issue #70). The side effect is that every hook other mods put on
vanilla's `ElytraLayer` (Touch'n Motion's `ElytraFollowMixin`, ETF, EMF's elytra support) never apply to the Lytra.

**Fix:** route chest-slot elytra through vanilla's layer and preserve Better End's texture by default.

The wings now use vanilla's elytra model, so they look slightly larger than with
Better End's model. The `lytraWingScale` option shrinks or grows them.
Elytras in other slots (BCLib's slot provider) still use Better End's layer. I haven't encountered other mods that do that so it's not implemented. Hey if it bites me it bites me ¯\\\_(ツ)_/¯

### 3. Bedrock armor capes
Attach the cape render to Spectrum and Pastel's bedrock armor model. `bedrockArmorCape` optionally
shows the player's regular cape instead.

## Extra Safety Net
`EntityRenderDispatcherMixin` records the pose stack depth before each entity renders. If it is deeper
afterwards, some mod pushed without popping: the extra poses are popped and a one-line warning
is logged once per entity type. With the fix above it should normally stay silent.

## Config (`config/posestackguard-client.toml`)
Values are read live while the game runs.

| Option | Default | Effect |
|---|---|---|
| `lytraWingScale` | `1.0` | Size of the Elytra wings (0.5 to 1.5). 1.0 is vanilla elytra size; try about 0.95 to approach Better End's original size. |
| `wingsUseCapeTexture` | `false` | Show your cape / custom elytra texture on the armored elytra wings instead of Better End's default texture. Players without capes still get Better End's texture. |
| `debugLogging` | `false` | Log (once per class) any render layer that leaves a pose behind. Logging only. |
| `bedrockArmorCape` | `false` | For Spectrum/Pastel bedrock armor, show the player's regular cape instead of the armor cape. |

The cape fix, the vanilla-layer routing and the pose-stack safety net are always on.

## Project layout
- `PoseStackGuardMod`: empty client-only `@Mod` class that registers the config.
- `PoseStackGuardConfig`: the options above. Values are read live. No need for reboots.
- `BclElytraCompat`: finds BCLib's `BCLElytraItem` by reflection, so Better End and BCLib
  aren't needed to compile. It lives outside the mixin package on purpose: mixin classes can't be
  referenced directly, ordinary helpers can.
- `mixin/`: `CapeLayerMixin`, `ElytraLayerMixin`, `ArmoredElytraLayerMixin`,
  `EntityRenderDispatcherMixin`, `LivingEntityRendererMixin` (debug), `PoseStackAccessor`.
- `src/main/resources/posestackguard.mixins.json`: lists the mixins (all under `client`).
- `src/main/templates/META-INF/neoforge.mods.toml`: mod metadata.
