# Machine Framework: how to add a machine

Everything is kinetic only (Create `KineticBlockEntity` / `BlockStressValues`).
This is the Phase 1 recipe used to build the Hydraulic Press; copy that
machine when adding the next one.

## 1. Block

```java
public class MyMachineBlock extends IndustrialMachineBlock<MyMachineBlockEntity> {
    public MyMachineBlock(Properties properties) { super(properties); }

    @Override public Class<MyMachineBlockEntity> getBlockEntityClass() { return MyMachineBlockEntity.class; }
    @Override public BlockEntityType<? extends MyMachineBlockEntity> getBlockEntityType() {
        return ModBlockEntities.MY_MACHINE.get();
    }

    // Optional: override useItemOn for item/fluid-container interaction and
    // fall back to super.useItemOn(...) for empty-hand output collection.
}
```

`IndustrialMachineBlock<T>` extends Create's `HorizontalAxisKineticBlock` and
`IBE<T>`:

- the shaft axis (`axis=x` / `axis=z`) is chosen on placement and is what
  `getRotationAxis` / `hasShaftTowards` use;
- wrench rotation works through Create's `IWrenchable`;
- empty-hand right-click calls `be.collectOutput(player)`;
- drop handling is inherited — do not add `onRemove`.

Register the block in `registry/ModBlocks` with
`REGISTRATE.block(...)`, `SharedProperties::stone`, `TagGen.pickaxeOnly()`,
`horizontalAxisBlockProvider(true)`, a `BlockStressValues.IMPACTS.register(...)`
supplier using a `ModConfig` value, and `.simpleItem()`.

## 2. Block entity

```java
public class MyMachineBlockEntity extends IndustrialMachineBlockEntity {
    public MyMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // Component hooks — return literal constants (they are read during
    // SmartBlockEntity's constructor before subclass fields are initialised).
    @Override protected int inputSlotCount()  { return 1; }
    @Override protected int outputSlotCount() { return 1; }
    @Override protected int inputTankCount()  { return 1; }   // any number
    @Override protected int outputTankCount() { return 0; }   // any number
    @Override protected int inputTankCapacity()  { return 8000; }
    @Override protected int outputTankCapacity() { return 8000; }

    @Override protected ModRecipeTypes getRecipeType() { return ModRecipeTypes.MY_MACHINE; }
    @Override protected float machineSpeedMultiplier() {
        return (float) ModConfig.MY_MACHINE_SPEED_MULTIPLIER.get().doubleValue();
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.MY_MACHINE.get(),
                (be, ctx) -> be.getInventoryHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.MY_MACHINE.get(),
                (be, ctx) -> be.getFluidHandler());
    }
}
```

Register the block entity in `registry/ModBlockEntities` with
`validBlocks(ModBlocks.MY_MACHINE)`, and add
`modBus.addListener(MyMachineBlockEntity::registerCapabilities)` in
`ModernIndustry`.

### What the base class already does

- **Items**: input slots + output slots, combined into one capability.
  Pipes/funnels may insert into input slots only; hoppers may extract from
  output slots only. `insertInput(ItemStack)` inserts one item for hand
  interaction; `getInventoryHandler()` exposes the capability handler.
- **Fluids**: any number of input and output tanks. Input tanks accept fill
  only; output tanks accept drain only. `getFluidHandler()` is the combined
  capability. Tanks save and sync through `SmartFluidTankBehaviour`
  (one single-tank behaviour per tank with a stable unique `BehaviourType`
  name; this also keeps raw tanks accessible for internal draining).
- **Progress**: `workDone` / `workRequired`. `getWorkRate()` scales with
  `|speed| / 16` times `ModConfig.SPEED_MULTIPLIER` and
  `machineSpeedMultiplier()`. Work stops at 0 RPM and while overstressed.
  Progress, active recipe id and inventories are saved; progress is synced
  with `sendData()`.
- **Recipe loop** (`tickServer`): looks up `getRecipeType()`, checks item
  match + fluid ingredients (`hasRequiredFluids`), records the active recipe
  id, and sets `canProgress = canAcceptOutputs(recipe)`. `accumulateWork`
  pauses without consuming inputs when outputs cannot accept the results.
  On completion `onWorkComplete()` re-checks output space, consumes items
  (`consumeItemIngredients`) and fluids (`consumeFluidIngredients`), and
  emits results (`emitOutputs`).
- **Goggles**: `addToGoggleTooltip` adds speed/RPM, progress and every tank.
- **NBT**: `write` / `read` persist input/output inventories, progress and
  active recipe id in addition to behaviours.

### Hooks for custom behaviour

Override any of: `tickServer()`, `accumulateWork()`, `getWorkRate()`,
`onWorkComplete()`, `setWorkRequired(int)`, `canAcceptOutputs(recipe)`,
`canFitItemOutputs(results)`, `canFitFluidOutputs(results)`,
`hasRequiredFluids(recipe)`, `consumeItemIngredients(recipe)`,
`consumeFluidIngredients(recipe)`, `emitOutputs(recipe)`,
`isOutputTankAllowed(tankIndex, stack)` (e.g. Electrolyzer: gas tanks vs
liquid tank), `getEffectiveItemResults(recipe)` /
`getEffectiveFluidResults(recipe)` (config-driven yields, e.g.
Electrorefining Cell), `isInputSlotValid(slot, stack)` (fixed role input
slots, e.g. Precision Assembler: plate / gear blank / electron tube).
`getOutputTank(int)` exposes a raw output tank for
tests/diagnostics. Machines that pull fluid from a neighbouring capability
instead of an input tank (Electrolyzer) override `tickServer()` and
`onWorkComplete()` fully. Duplicate item ingredients (e.g. 2 plates) are
matched and consumed count-aware, either from distinct slots or one stack.

## 3. Recipe

```java
public class MyMachineRecipe extends AbstractIndustrialRecipe {
    public MyMachineRecipe(ModRecipeTypes type, List<Ingredient> ingredients,
            List<SizedFluidIngredient> fluidIngredients, List<ItemStack> results,
            List<FluidStack> fluidResults, int processingTime) {
        super(type, ingredients, fluidIngredients, results, fluidResults, processingTime);
    }
}
```

`AbstractIndustrialRecipe` is a plain Minecraft `Recipe<RecipeInput>` — never
extend Create's `ProcessingRecipe` or `ProcessingRecipeSerializer` (see
`docs/API-NOTES.md`). Add the constant to `registry/ModRecipeTypes`:

```java
MY_MACHINE(MyMachineRecipe::new);
```

`IndustrialRecipeSerializer` supplies the `MapCodec` (JSON) and
`StreamCodec` (network). JSON format:

```json
{
  "type": "modernindustry:my_machine",
  "ingredients": [ { "item": "minecraft:iron_ingot" } ],
  "fluid_ingredients": [ { "fluid": "minecraft:water", "amount": 100 } ],
  "results": [ { "id": "create:iron_sheet", "count": 1 } ],
  "fluid_results": [],
  "processing_time": 40
}
```

`fluid_ingredients` and `fluid_results` may be omitted; `processing_time` is
in work units (1 work/tick at 16 RPM with multipliers 1.0) and defaults to
100. Item ingredients match distinct input slots; fluid ingredients are
checked against input tanks by the block entity.

## 4. JEI

Extend `compat.jei.AbstractIndustrialCategory<T>` and implement
`setRecipe(IRecipeLayoutBuilder, T, IFocusGroup)`; the base provides the
`RecipeHolder<T>` type, title, background, icon, arrow, processing-time
text and recipe id for JEI's codec. Then add the category and recipes in
`compat.jei.ModernIndustryJeiPlugin` (`registerCategories`, `registerRecipes`
using `ModRecipeTypes.MY_MACHINE.getTypeAs()`, and `registerRecipeCatalysts`).

## 5. Resources and verification checklist

For every machine add:

- `assets/modernindustry/blockstates/<id>.json` with `axis=x` and `axis=z`
  variants, block model, item model, placeholder texture (Phase 4 building
  blocks and future blocks are generated by `./gradlew runData` via
  `datagen/ModernIndustryDataGen`; do not hand-edit `src/generated/resources`);
- lang entries in `datagen/ModLanguageProvider` (generated `en_us.json`);
- `data/modernindustry/loot_table/blocks/<id>.json` (or datagen `ModBlockLoot`);
- `data/minecraft/tags/block/mineable/pickaxe.json` entry (or datagen `ModBlockTagsProvider`);
- `data/modernindustry/recipe/<id>.json` crafting recipe (or datagen `ModRecipeProvider`);
- test recipes under `data/modernindustry/recipe/<type>/`;
- `ModConfig` values used by stress registration / speed multiplier;
- a `@GameTestHolder(ModernIndustry.MODID)` `@PrefixGameTestTemplate(false)`
  GameTest class using `@GameTest(template = "empty")` (structure template at
  `data/modernindustry/structure/empty.nbt`), covering process-under-rotation,
  idle, blocked output and save/load;
- `./gradlew build` and `./gradlew runGameTestServer` must pass, and any
  client-side checks go to `HUMAN_QA.md`.
