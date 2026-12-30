package com.zet.modernindustry.registry;

import java.util.List;
import java.util.Objects;

import com.simibubi.create.content.fluids.VirtualFluid;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.util.entry.FluidEntry;
import com.tterrag.registrate.util.entry.ItemEntry;
import com.zet.modernindustry.ModernIndustry;

import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.capability.wrappers.FluidBucketWrapper;

/**
 * All Create: Modern Industry fluids and their bucket/filter items.
 *
 * <ul>
 *   <li><b>Liquids</b> ({@code caustic_solution}, {@code copper_sulfate_solution},
 *       {@code volatile_electrolyte}, {@code synthetic_fuel}) are placeable
 *       {@link BaseFlowingFluid}s with full blocks and buckets.</li>
 *   <li><b>Gases</b> ({@code hydrogen}, {@code oxygen}, {@code chlorine},
 *       {@code steam}) remain {@link VirtualFluid}s (no floating world gas
 *       blocks) with real {@link BucketItem}s so players can fill/drain tanks,
 *       use Create Spouts, and configure Create {@code Smart Fluid Pipe} filters.</li>
 * </ul>
 */
public final class ModFluids {

    private static final CreateRegistrate REGISTRATE = ModernIndustry.REGISTRATE;

    public static final FluidEntry<VirtualFluid> HYDROGEN = REGISTRATE
            .<VirtualFluid>virtualFluid("hydrogen",
                    ModernIndustry.asResource("fluid/hydrogen_still"),
                    ModernIndustry.asResource("fluid/hydrogen_flow"),
                    CreateRegistrate::defaultFluidType,
                    props -> new GasVirtualFluid(props, true, () -> ModFluids.HYDROGEN_BUCKET.get()),
                    props -> new GasVirtualFluid(props, false, () -> ModFluids.HYDROGEN_BUCKET.get()))
            .lang("Hydrogen")
            .properties(p -> p.density(-500).viscosity(80).temperature(300))
            .register();

    public static final FluidEntry<VirtualFluid> OXYGEN = REGISTRATE
            .<VirtualFluid>virtualFluid("oxygen",
                    ModernIndustry.asResource("fluid/oxygen_still"),
                    ModernIndustry.asResource("fluid/oxygen_flow"),
                    CreateRegistrate::defaultFluidType,
                    props -> new GasVirtualFluid(props, true, () -> ModFluids.OXYGEN_BUCKET.get()),
                    props -> new GasVirtualFluid(props, false, () -> ModFluids.OXYGEN_BUCKET.get()))
            .lang("Oxygen")
            .properties(p -> p.density(-300).viscosity(80).temperature(300))
            .register();

    public static final FluidEntry<VirtualFluid> CHLORINE = REGISTRATE
            .<VirtualFluid>virtualFluid("chlorine",
                    ModernIndustry.asResource("fluid/chlorine_still"),
                    ModernIndustry.asResource("fluid/chlorine_flow"),
                    CreateRegistrate::defaultFluidType,
                    props -> new GasVirtualFluid(props, true, () -> ModFluids.CHLORINE_BUCKET.get()),
                    props -> new GasVirtualFluid(props, false, () -> ModFluids.CHLORINE_BUCKET.get()))
            .lang("Chlorine")
            .properties(p -> p.density(-200).viscosity(100).temperature(300))
            .register();

    /** Pressurized vapor produced by Fuel Burner / Blaze Burner boilers to spin Industrial Turbines. */
    public static final FluidEntry<VirtualFluid> STEAM = REGISTRATE
            .<VirtualFluid>virtualFluid("steam",
                    ModernIndustry.asResource("fluid/steam_still"),
                    ModernIndustry.asResource("fluid/steam_flow"),
                    CreateRegistrate::defaultFluidType,
                    props -> new GasVirtualFluid(props, true, () -> ModFluids.STEAM_BUCKET.get()),
                    props -> new GasVirtualFluid(props, false, () -> ModFluids.STEAM_BUCKET.get()))
            .lang("Steam")
            .properties(p -> p.density(-400).viscosity(60).temperature(373))
            .register();

    /** Same water vapor sprites as steam, with a distinct ID that cannot power a turbine. */
    public static final FluidEntry<VirtualFluid> SPENT_STEAM = REGISTRATE
            .<VirtualFluid>virtualFluid("spent_steam",
                    ModernIndustry.asResource("fluid/steam_still"),
                    ModernIndustry.asResource("fluid/steam_flow"),
                    CreateRegistrate::defaultFluidType,
                    props -> new GasVirtualFluid(props, true, () -> ModFluids.SPENT_STEAM_BUCKET.get()),
                    props -> new GasVirtualFluid(props, false, () -> ModFluids.SPENT_STEAM_BUCKET.get()))
            .lang("Spent Steam")
            .properties(p -> p.density(-400).viscosity(60).temperature(373))
            .register();

    public static final FluidEntry<BaseFlowingFluid.Flowing> CAUSTIC_SOLUTION = REGISTRATE
            .standardFluid("caustic_solution")
            .lang("Caustic Solution")
            .properties(p -> p.density(1200).viscosity(1500).temperature(300))
            .source(BaseFlowingFluid.Source::new)
            .block()
            .lang("Caustic Solution")
            .build()
            .bucket()
            .lang("Caustic Solution Bucket")
            .build()
            .register();

    /** Regular (non-gas) byproduct of electrorefining crushed raw copper. */
    public static final FluidEntry<BaseFlowingFluid.Flowing> COPPER_SULFATE_SOLUTION = REGISTRATE
            .standardFluid("copper_sulfate_solution")
            .lang("Copper Sulfate Solution")
            .properties(p -> p.density(1100).viscosity(1400).temperature(300))
            .source(BaseFlowingFluid.Source::new)
            .block()
            .lang("Copper Sulfate Solution")
            .build()
            .bucket()
            .lang("Copper Sulfate Solution Bucket")
            .build()
            .register();

    /** Hot uncooled chemical fuel produced in a heated Create Basin before fan cooling. */
    public static final FluidEntry<BaseFlowingFluid.Flowing> VOLATILE_ELECTROLYTE = REGISTRATE
            .standardFluid("volatile_electrolyte")
            .lang("Volatile Electrolyte")
            .properties(p -> p.density(1050).viscosity(1200).temperature(420).lightLevel(6))
            .source(BaseFlowingFluid.Source::new)
            .block()
            .lang("Volatile Electrolyte")
            .build()
            .bucket()
            .lang("Volatile Electrolyte Bucket")
            .build()
            .register();

    /** Refined emerald-teal synthetic fuel powering the Fuel Burner and Fuel Engine. */
    public static final FluidEntry<BaseFlowingFluid.Flowing> SYNTHETIC_FUEL = REGISTRATE
            .standardFluid("synthetic_fuel")
            .lang("Synthetic Fuel")
            .properties(p -> p.density(880).viscosity(600).temperature(300).lightLevel(4))
            .source(BaseFlowingFluid.Source::new)
            .block()
            .lang("Synthetic Fuel")
            .build()
            .bucket()
            .lang("Synthetic Fuel Bucket")
            .build()
            .register();

    public static final FluidEntry<BaseFlowingFluid.Flowing> MOLTEN_SALT = REGISTRATE
            .standardFluid("molten_salt")
            .lang("Molten Salt")
            .properties(p -> p.density(1900).viscosity(2200).temperature(730).lightLevel(4))
            .source(BaseFlowingFluid.Source::new)
            .block()
            .lang("Molten Salt")
            .build()
            .bucket()
            .lang("Molten Salt Bucket")
            .build()
            .register();

    public static final FluidEntry<BaseFlowingFluid.Flowing> SUPERHEATED_MOLTEN_SALT = REGISTRATE
            .standardFluid("superheated_molten_salt")
            .lang("Superheated Molten Salt")
            .properties(p -> p.density(1800).viscosity(1400).temperature(1150).lightLevel(12))
            .source(BaseFlowingFluid.Source::new)
            .block()
            .lang("Superheated Molten Salt")
            .build()
            .bucket()
            .lang("Superheated Molten Salt Bucket")
            .build()
            .register();

    /** PACER 2.1 Phase 2: white-gold molten salt drawn from a peak-heat (Tier 4) cavity. */
    public static final FluidEntry<BaseFlowingFluid.Flowing> CRITICAL_MOLTEN_SALT = REGISTRATE
            .standardFluid("critical_molten_salt")
            .lang("Critical Molten Salt")
            .properties(p -> p.density(1700).viscosity(1100).temperature(1500).lightLevel(15))
            .source(BaseFlowingFluid.Source::new)
            .block()
            .lang("Critical Molten Salt")
            .build()
            .bucket()
            .lang("Critical Molten Salt Bucket")
            .build()
            .register();

    /** PACER 2.1 Phase 3: finite heavy water (D2O) recovered from irradiated salt washing. */
    public static final FluidEntry<BaseFlowingFluid.Flowing> HEAVY_WATER = REGISTRATE
            .standardFluid("heavy_water")
            .lang("Heavy Water")
            .properties(p -> p.density(1105).viscosity(1100).temperature(300).canConvertToSource(false))
            .source(BaseFlowingFluid.Source::new)
            .block()
            .lang("Heavy Water")
            .build()
            .bucket()
            .lang("Heavy Water Bucket")
            .build()
            .register();

    public static final FluidEntry<VirtualFluid> VENT_GAS = REGISTRATE
            .<VirtualFluid>virtualFluid("vent_gas",
                    ModernIndustry.asResource("fluid/vent_gas_still"),
                    ModernIndustry.asResource("fluid/vent_gas_flow"),
                    CreateRegistrate::defaultFluidType,
                    props -> new GasVirtualFluid(props, true, () -> ModFluids.VENT_GAS_BUCKET.get()),
                    props -> new GasVirtualFluid(props, false, () -> ModFluids.VENT_GAS_BUCKET.get()))
            .lang("Vent Gas")
            .properties(p -> p.density(-450).viscosity(60).temperature(400))
            .register();

    /** PACER-exclusive 20x-density steam leaving ordinary Mixer/Boiler steam untouched. */
    public static final FluidEntry<VirtualFluid> SUPERCRITICAL_STEAM = REGISTRATE
            .<VirtualFluid>virtualFluid("supercritical_steam",
                    ModernIndustry.asResource("fluid/supercritical_steam_still"),
                    ModernIndustry.asResource("fluid/supercritical_steam_flow"),
                    CreateRegistrate::defaultFluidType,
                    props -> new GasVirtualFluid(props, true, () -> ModFluids.SUPERCRITICAL_STEAM_BUCKET.get()),
                    props -> new GasVirtualFluid(props, false, () -> ModFluids.SUPERCRITICAL_STEAM_BUCKET.get()))
            .lang("Supercritical Steam")
            .properties(p -> p.density(-600).viscosity(40).temperature(700).lightLevel(8))
            .register();

    /** PACER 2.1 Phase 2: 4x-density intermediate steam for compound turbine expansion. */
    public static final FluidEntry<VirtualFluid> PRESSURIZED_STEAM = REGISTRATE
            .<VirtualFluid>virtualFluid("pressurized_steam",
                    ModernIndustry.asResource("fluid/pressurized_steam_still"),
                    ModernIndustry.asResource("fluid/pressurized_steam_flow"),
                    CreateRegistrate::defaultFluidType,
                    props -> new GasVirtualFluid(props, true, () -> ModFluids.PRESSURIZED_STEAM_BUCKET.get()),
                    props -> new GasVirtualFluid(props, false, () -> ModFluids.PRESSURIZED_STEAM_BUCKET.get()))
            .lang("Pressurized Steam")
            .properties(p -> p.density(-520).viscosity(45).temperature(580).lightLevel(4))
            .register();

    /** PACER 2.1 Phase 3: rare fusion byproduct recovered from HY shots and Vent Gas cracking. */
    public static final FluidEntry<VirtualFluid> HELIUM_3 = REGISTRATE
            .<VirtualFluid>virtualFluid("helium_3",
                    ModernIndustry.asResource("fluid/helium_3_still"),
                    ModernIndustry.asResource("fluid/helium_3_flow"),
                    CreateRegistrate::defaultFluidType,
                    props -> new GasVirtualFluid(props, true, () -> ModFluids.HELIUM_3_BUCKET.get()),
                    props -> new GasVirtualFluid(props, false, () -> ModFluids.HELIUM_3_BUCKET.get()))
            .lang("Helium-3")
            .properties(p -> p.density(-900).viscosity(20).temperature(300).lightLevel(4))
            .register();

    // Virtual gas bucket/filter items (do not place floating gas blocks in-world).
    public static final ItemEntry<BucketItem> HYDROGEN_BUCKET = gasBucket("hydrogen_bucket", HYDROGEN);
    public static final ItemEntry<BucketItem> OXYGEN_BUCKET = gasBucket("oxygen_bucket", OXYGEN);
    public static final ItemEntry<BucketItem> CHLORINE_BUCKET = gasBucket("chlorine_bucket", CHLORINE);
    public static final ItemEntry<BucketItem> STEAM_BUCKET = gasBucket("steam_bucket", STEAM);
    public static final ItemEntry<BucketItem> SPENT_STEAM_BUCKET = gasBucket("spent_steam_bucket", SPENT_STEAM);
    public static final ItemEntry<BucketItem> PRESSURIZED_STEAM_BUCKET = gasBucket("pressurized_steam_bucket", PRESSURIZED_STEAM);
    public static final ItemEntry<BucketItem> SUPERCRITICAL_STEAM_BUCKET = gasBucket("supercritical_steam_bucket", SUPERCRITICAL_STEAM);
    public static final ItemEntry<BucketItem> HELIUM_3_BUCKET = gasBucket("helium_3_bucket", HELIUM_3);

    public static final ItemEntry<BucketItem> VENT_GAS_BUCKET = gasBucket("vent_gas_bucket", VENT_GAS);

    private static ItemEntry<BucketItem> gasBucket(String name, FluidEntry<VirtualFluid> fluid) {
        return REGISTRATE.item(name, p -> new BucketItem(fluid.getSource(), p))
                .properties(p -> p.craftRemainder(Items.BUCKET).stacksTo(1))
                .register();
    }

    public static void registerBucketCapabilities(RegisterCapabilitiesEvent event) {
        for (Item item : List.of(
                HYDROGEN_BUCKET.get(), OXYGEN_BUCKET.get(), CHLORINE_BUCKET.get(), STEAM_BUCKET.get(),
                SPENT_STEAM_BUCKET.get(), PRESSURIZED_STEAM_BUCKET.get(), SUPERCRITICAL_STEAM_BUCKET.get(),
                HELIUM_3_BUCKET.get(), VENT_GAS_BUCKET.get())) {
            event.registerItem(Capabilities.FluidHandler.ITEM, (stack, ctx) -> new FluidBucketWrapper(stack), item);
        }
    }

    private static final class GasVirtualFluid extends VirtualFluid {
        private final java.util.function.Supplier<Item> bucketSupplier;

        private GasVirtualFluid(Properties properties, boolean source, java.util.function.Supplier<Item> bucketSupplier) {
            super(properties, source);
            this.bucketSupplier = bucketSupplier;
        }

        @Override
        public Item getBucket() {
            return bucketSupplier.get();
        }
    }

    private ModFluids() {
    }

    public static void register() {
        Objects.requireNonNull(HYDROGEN, "HYDROGEN failed to register");
        Objects.requireNonNull(OXYGEN, "OXYGEN failed to register");
        Objects.requireNonNull(CHLORINE, "CHLORINE failed to register");
        Objects.requireNonNull(STEAM, "STEAM failed to register");
        Objects.requireNonNull(CAUSTIC_SOLUTION, "CAUSTIC_SOLUTION failed to register");
        Objects.requireNonNull(COPPER_SULFATE_SOLUTION, "COPPER_SULFATE_SOLUTION failed to register");
        Objects.requireNonNull(VOLATILE_ELECTROLYTE, "VOLATILE_ELECTROLYTE failed to register");
        Objects.requireNonNull(SYNTHETIC_FUEL, "SYNTHETIC_FUEL failed to register");
        Objects.requireNonNull(HYDROGEN_BUCKET, "HYDROGEN_BUCKET failed to register");
        Objects.requireNonNull(OXYGEN_BUCKET, "OXYGEN_BUCKET failed to register");
        Objects.requireNonNull(CHLORINE_BUCKET, "CHLORINE_BUCKET failed to register");
        Objects.requireNonNull(SPENT_STEAM, "SPENT_STEAM failed to register");
        Objects.requireNonNull(SPENT_STEAM_BUCKET, "SPENT_STEAM_BUCKET failed to register");
        Objects.requireNonNull(STEAM_BUCKET, "STEAM_BUCKET failed to register");
        Objects.requireNonNull(SUPERCRITICAL_STEAM, "SUPERCRITICAL_STEAM failed to register");
        Objects.requireNonNull(SUPERCRITICAL_STEAM_BUCKET, "SUPERCRITICAL_STEAM_BUCKET failed to register");
        Objects.requireNonNull(PRESSURIZED_STEAM, "PRESSURIZED_STEAM failed to register");
        Objects.requireNonNull(PRESSURIZED_STEAM_BUCKET, "PRESSURIZED_STEAM_BUCKET failed to register");
        Objects.requireNonNull(CRITICAL_MOLTEN_SALT, "CRITICAL_MOLTEN_SALT failed to register");
        Objects.requireNonNull(HEAVY_WATER, "HEAVY_WATER failed to register");
        Objects.requireNonNull(HELIUM_3, "HELIUM_3 failed to register");
        Objects.requireNonNull(HELIUM_3_BUCKET, "HELIUM_3_BUCKET failed to register");
    }
}
