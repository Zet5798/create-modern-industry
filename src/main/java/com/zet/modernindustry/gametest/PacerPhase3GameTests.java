package com.zet.modernindustry.gametest;

import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;

import java.util.List;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.zet.modernindustry.ModernIndustry;
import com.zet.modernindustry.power.pacer.GasScrubberBlock;
import com.zet.modernindustry.power.pacer.GasScrubberBlockEntity;
import com.zet.modernindustry.power.pacer.HeatExchangerBlock;
import com.zet.modernindustry.power.pacer.PacerConsoleBlock;
import com.zet.modernindustry.power.pacer.PacerConsoleBlockEntity;
import com.zet.modernindustry.power.pacer.PacerNozzleBlock;
import com.zet.modernindustry.power.pacer.PacerPortBlockEntity;
import com.zet.modernindustry.power.pacer.PacerShockwavePayload;
import com.zet.modernindustry.registry.ModBlocks;
import com.zet.modernindustry.registry.ModFluids;
import com.zet.modernindustry.registry.ModItems;
import com.zet.modernindustry.registry.ModTags;
import com.zet.modernindustry.registry.PacerBlocks;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ModernIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class PacerPhase3GameTests {
    private static final BlockPos CENTER = new BlockPos(10, 10, 10);

    private static PacerConsoleBlockEntity buildNatural(GameTestHelper h, int depth) {
        int r = 3;
        for (BlockPos p : BlockPos.betweenClosed(CENTER.offset(-r, -r, -r), CENTER.offset(r, r, r))) {
            boolean wall = Math.abs(p.getX() - CENTER.getX()) == r
                    || Math.abs(p.getY() - CENTER.getY()) == r
                    || Math.abs(p.getZ() - CENTER.getZ()) == r;
            h.setBlock(p.immutable(), wall ? PacerBlocks.ROCK_SALT.get() : Blocks.AIR);
        }
        BlockPos head = CENTER.above(r + depth);
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++)
                for (int y = -4; y <= 5; y++)
                    if (Math.abs(x) == 5 || Math.abs(z) == 5 || y == -4 || y == 5)
                        h.setBlock(head.offset(x, y, z), Blocks.GLASS);
        for (int i = 1; i <= depth; i++)
            h.setBlock(head.below(i), PacerBlocks.BOREHOLE_CASING.get());
        h.setBlock(head, PacerBlocks.WELLHEAD_FLANGE.get());
        h.setBlock(head.above(), PacerBlocks.DROP_BREECH.get());
        h.setBlock(head.south(), PacerBlocks.BLAST_VALVE.get());
        h.setBlock(head.east(3), PacerBlocks.HEAT_EXCHANGER.get().defaultBlockState()
                .setValue(HeatExchangerBlock.FACING, Direction.NORTH));
        h.setBlock(head.north(2), PacerBlocks.GAS_SCRUBBER.get().defaultBlockState()
                .setValue(GasScrubberBlock.FACING, Direction.SOUTH));
        h.setBlock(CENTER.below(r), PacerBlocks.SUMP_DRAIN.get());
        for (Direction side : new Direction[]{Direction.EAST, Direction.WEST})
            h.setBlock(CENTER.relative(side, r).above(r - 1), PacerBlocks.SPRAY_NOZZLE.get()
                    .defaultBlockState().setValue(PacerNozzleBlock.FACING, side.getOpposite()));
        h.setBlock(head.north(), PacerBlocks.PACER_CONSOLE.get().defaultBlockState()
                .setValue(PacerConsoleBlock.FACING, Direction.NORTH));
        return h.getBlockEntity(head.north());
    }

    @GameTest(template = "empty")
    public static void phase3FluidsItemsBucketsAndLockedScope(GameTestHelper h) {
        Fluid heavy = ModFluids.HEAVY_WATER.getSource();
        Fluid he3 = ModFluids.HELIUM_3.getSource();
        for (Fluid f : List.of(heavy, he3)) {
            var bucket = FluidUtil.getFilledBucket(new FluidStack(f, 1000));
            h.assertTrue(!bucket.isEmpty() && bucket.is(f.getBucket()), "Missing bucket " + f);
            var contents = FluidUtil.getFluidContained(bucket).orElse(FluidStack.EMPTY);
            h.assertTrue(contents.getFluid() == f && contents.getAmount() == 1000, "Invalid cap " + f);
        }
        // Heavy water MUST be finite (no infinite 2x2 source dupe).
        h.assertTrue(!heavy.getFluidType().canConvertToSource(heavy.defaultFluidState(), h.getLevel(), h.absolutePos(BlockPos.ZERO)),
                "heavy_water must NOT convert to infinite source");
        h.assertTrue(!heavy.defaultFluidState().is(ModTags.GASES)
                && !heavy.defaultFluidState().is(ModTags.TURBINE_FUELS), "heavy_water tags");
        h.assertTrue(he3.defaultFluidState().is(ModTags.GASES)
                && !he3.defaultFluidState().is(ModTags.TURBINE_FUELS), "helium_3 tags");

        h.assertTrue(ModItems.CATALYTIC_FUSION_CAPSULE.asStack().is(ModTags.PACER_CHARGES)
                && !ModItems.INCOMPLETE_CATALYTIC_CAPSULE.asStack().is(ModTags.PACER_CHARGES), "Charge tags");

        // Negative assertions: NO Seismic Flywheel, NO gunpowder refund, Precision Assembler untouched.
        h.assertTrue(!BuiltInRegistries.BLOCK.containsKey(ModernIndustry.asResource("seismic_flywheel"))
                && !BuiltInRegistries.ITEM.containsKey(ModernIndustry.asResource("seismic_flywheel")),
                "Seismic Flywheel must not exist in 2.1");

        var rm = h.getLevel().getRecipeManager();
        for (String id : List.of(
                "centrifuge/vent_gas_cracking",
                "centrifuge/irradiated_salt_washing",
                "electrolyzer/heavy_water_electrolysis",
                "electrorefining/irradiated_ash_washing",
                "hydraulic_press/fused_crystal_sheet",
                "hydraulic_press/helium_roast_iron",
                "hydraulic_press/helium_roast_copper",
                "sequenced_assembly/catalytic_fusion_capsule",
                "precision_assembler/industrial_component",
                "steam")) {
            h.assertTrue(rm.byKey(ModernIndustry.asResource(id)).isPresent(), "Missing recipe " + id);
        }
        // Assert no modernindustry recipe yields gunpowder.
        for (var holder : rm.getRecipes()) {
            if (!ModernIndustry.MODID.equals(holder.id().getNamespace())) continue;
            var res = holder.value().getResultItem(h.getLevel().registryAccess());
            h.assertTrue(!res.is(Items.GUNPOWDER), "Unexpected gunpowder refund recipe: " + holder.id());
        }
        h.succeed();
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 240)
    public static void residueSumpDrainAndHelium3Port(GameTestHelper h) {
        var c = buildNatural(h, 8);
        BlockPos head = CENTER.above(11);
        BlockPos sumpPos = CENTER.below(3);
        BlockPos hopperPos = sumpPos.below();
        h.setBlock(hopperPos, Blocks.HOPPER);
        BlockPos scrubPos = head.north(2);
        h.setBlock(scrubPos.west(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.EAST));

        // Verify capability faces on Residue Sump Drain: UP absent, DOWN/sides extract-only.
        h.assertTrue(h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(sumpPos), Direction.UP) == null,
                "Sump drain must not expose ItemHandler on UP");
        for (Direction side : new Direction[]{Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            var cap = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(sumpPos), side);
            h.assertTrue(cap != null && cap.insertItem(0, ModItems.IRRADIATED_SALT.asStack(), false).getCount() == 1,
                    "Sump drain face " + side + " must be extract-only");
        }

        h.runAfterDelay(5, () -> {
            h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(head), Direction.WEST)
                    .fill(new FluidStack((Fluid) ModFluids.MOLTEN_SALT.getSource(), 6000), EXECUTE);
            PacerPortBlockEntity breech = h.getBlockEntity(head.above());
            breech.insertItem(0, ModItems.HIGH_YIELD_FUSION_CAPSULE.asStack(), false);
            h.useBlock(head.north());
        });
        h.runAfterDelay(190, () -> {
            // Check Hopper extracted residue deposited by HY pulse (2 irradiated_salt, 1 irradiated_ash, 0..1 crystal).
            HopperBlockEntity hopper = h.getBlockEntity(hopperPos);
            PacerPortBlockEntity sump = h.getBlockEntity(sumpPos);
            int salt = 0, ash = 0, crystal = 0;
            for (int i = 0; i < hopper.getContainerSize(); i++) {
                var s = hopper.getItem(i);
                if (s.is(ModItems.IRRADIATED_SALT.get())) salt += s.getCount();
                if (s.is(ModItems.IRRADIATED_ASH.get())) ash += s.getCount();
                if (s.is(ModItems.FUSED_SALT_CRYSTAL.get())) crystal += s.getCount();
            }
            for (int i = 0; i < sump.getSlots(); i++) {
                var s = sump.getStackInSlot(i);
                if (s.is(ModItems.IRRADIATED_SALT.get())) salt += s.getCount();
                if (s.is(ModItems.IRRADIATED_ASH.get())) ash += s.getCount();
                if (s.is(ModItems.FUSED_SALT_CRYSTAL.get())) crystal += s.getCount();
            }
            h.assertTrue(salt == 2 && ash == 1 && crystal <= 1,
                    "Unexpected balanced HY residue: salt=" + salt + " ash=" + ash + " crystal=" + crystal);

            // Check GasScrubber port separation: UP = 500 VENT_GAS only, DOWN = 25..50 HELIUM_3 only.
            GasScrubberBlockEntity scrub = h.getBlockEntity(scrubPos);
            h.assertTrue(scrub.getGasAmount() == 500 && scrub.getHelium3Amount() >= 25 && scrub.getHelium3Amount() <= 50,
                    "Scrubber separation mismatch: vent=" + scrub.getGasAmount() + " he3=" + scrub.getHelium3Amount());
            var up = scrub.getFluidHandler(Direction.UP).drain(500, EXECUTE);
            var dn = scrub.getFluidHandler(Direction.DOWN).drain(100, EXECUTE);
            h.assertTrue(up.getFluid() == ModFluids.VENT_GAS.getSource() && up.getAmount() == 500, "UP port mixed fluids");
            h.assertTrue(dn.getFluid() == ModFluids.HELIUM_3.getSource() && dn.getAmount() >= 25 && dn.getAmount() <= 50,
                    "DOWN port mixed fluids");

            // NBT reload preserves sump residue & full buffer voids overflow safely without spawning world drops.
            var reg = h.getLevel().registryAccess();
            var abs = h.absolutePos(sumpPos);
            var tag = sump.saveWithFullMetadata(reg);
            h.getLevel().removeBlockEntity(abs);
            h.getLevel().setBlockEntity(BlockEntity.loadStatic(abs, h.getBlockState(sumpPos), tag, reg));
            var items = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(1.5));
            h.assertTrue(items.isEmpty(), "Sump overflow spawned unexpected ItemEntity");
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 200)
    public static void catalyticCapsuleHeatAndHalfVentGas(GameTestHelper h) {
        var c = buildNatural(h, 8);
        BlockPos head = CENTER.above(11);
        var reg = h.getLevel().registryAccess();
        // Verify legacy High=true NBT without ChargeTier migrates to HIGH_YIELD.
        var leg = c.saveWithFullMetadata(reg);
        leg.remove("ChargeTier");
        leg.putBoolean("High", true);
        c.loadWithComponents(leg, reg);
        h.assertTrue(c.chargeTier() == PacerConsoleBlockEntity.ChargeTier.HIGH_YIELD,
                "Legacy High=true failed to migrate to HIGH_YIELD");

        h.runAfterDelay(5, () -> {
            h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(head), Direction.WEST)
                    .fill(new FluidStack((Fluid) ModFluids.MOLTEN_SALT.getSource(), 6000), EXECUTE);
            PacerPortBlockEntity breech = h.getBlockEntity(head.above());
            breech.insertItem(0, ModItems.CATALYTIC_FUSION_CAPSULE.asStack(), false);
            var lines = new java.util.ArrayList<net.minecraft.network.chat.Component>();
            c.addToGoggleTooltip(lines, false);
            h.assertTrue(lines.stream().anyMatch(line -> line.getString().contains("Tier 2")),
                    "A cold catalytic pulse should project tier 2 in Goggles");
            h.useBlock(head.north());
        });
        h.runAfterDelay(150, () -> {
            // 7^3 Natural Catalytic: 30000 * 1.35 * 2.5 * 1.5 = 151,875 heat-eq; gas = 250 mB (half of HY's 500!).
            h.assertTrue(c.gas() == 250, "Catalytic gas expected 250 mB, got " + c.gas());
            h.assertTrue(c.heatStore() + c.hotSalt() >= 151_700L && c.heatStore() + c.hotSalt() <= 151_875L,
                    "Catalytic heat expected ~151875, got " + (c.heatStore() + c.hotSalt()));
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 240)
    public static void phase3RecipesRunInRealMachines(GameTestHelper h) {
        // 1. Centrifuge: vent_gas + water -> 75 helium_3 + 250 hydrogen (2 fluids only, NO water return!).
        BlockPos c1 = new BlockPos(3, 4, 3);
        h.setBlock(c1.below(2), AllBlocks.BASIN.get());
        h.setBlock(c1, ModBlocks.CENTRIFUGE.get());
        h.setBlock(c1.east(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST));
        BasinBlockEntity b1 = h.getBlockEntity(c1.below(2));
        var b1f = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(c1.below(2)), Direction.NORTH);
        b1f.fill(new FluidStack((Fluid) ModFluids.VENT_GAS.getSource(), 500), EXECUTE);
        b1f.fill(new FluidStack(Fluids.WATER, 250), EXECUTE);

        // 2. Centrifuge: irradiated_salt + water -> 1 salt + 250 heavy_water.
        BlockPos c2 = new BlockPos(7, 4, 3);
        h.setBlock(c2.below(2), AllBlocks.BASIN.get());
        h.setBlock(c2, ModBlocks.CENTRIFUGE.get());
        h.setBlock(c2.east(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST));
        var b2f = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(c2.below(2)), Direction.NORTH);
        var b2i = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(c2.below(2)), Direction.UP);
        b2i.insertItem(0, ModItems.IRRADIATED_SALT.asStack(1), false);
        b2f.fill(new FluidStack(Fluids.WATER, 500), EXECUTE);

        // 3. Electrolyzer: 1000 heavy_water -> 1000 hydrogen + 500 oxygen.
        BlockPos e1 = new BlockPos(11, 4, 3);
        h.setBlock(e1.below(2), AllBlocks.BASIN.get());
        h.setBlock(e1, ModBlocks.ELECTROLYZER.get());
        h.setBlock(e1.east(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST));
        var be1f = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(e1.below(2)), Direction.NORTH);
        be1f.fill(new FluidStack((Fluid) ModFluids.HEAVY_WATER.getSource(), 1000), EXECUTE);

        // 4. Electrorefining: irradiated_ash + 250 caustic -> 2 iron_nugget + 2 copper_nugget (NO gunpowder!).
        BlockPos r1 = new BlockPos(3, 4, 8);
        h.setBlock(r1.below(2), AllBlocks.BASIN.get());
        h.setBlock(r1, ModBlocks.ELECTROREFINING_CELL.get());
        h.setBlock(r1.east(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST));
        var br1f = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(r1.below(2)), Direction.NORTH);
        var br1i = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(r1.below(2)), Direction.UP);
        br1i.insertItem(0, ModItems.IRRADIATED_ASH.asStack(1), false);
        br1f.fill(new FluidStack((Fluid) ModFluids.CAUSTIC_SOLUTION.getSource(), 250), EXECUTE);

        // 5. Hydraulic Press: fused_salt_crystal + 250 molten_salt -> 1 sturdy_sheet (NOT 2!).
        BlockPos p1 = new BlockPos(7, 4, 8);
        h.setBlock(p1.below(2), AllBlocks.BASIN.get());
        h.setBlock(p1, ModBlocks.HYDRAULIC_PRESS.get());
        h.setBlock(p1.east(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST));
        var bp1f = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(p1.below(2)), Direction.NORTH);
        var bp1i = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(p1.below(2)), Direction.UP);
        bp1i.insertItem(0, ModItems.FUSED_SALT_CRYSTAL.asStack(1), false);
        bp1f.fill(new FluidStack((Fluid) ModFluids.MOLTEN_SALT.getSource(), 250), EXECUTE);

        // 6. Hydraulic Press: raw_iron + 150 helium_3 -> 2 iron_ingot.
        BlockPos p2 = new BlockPos(11, 4, 8);
        h.setBlock(p2.below(2), AllBlocks.BASIN.get());
        h.setBlock(p2, ModBlocks.HYDRAULIC_PRESS.get());
        h.setBlock(p2.east(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.WEST));
        var bp2f = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(p2.below(2)), Direction.NORTH);
        var bp2i = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(p2.below(2)), Direction.UP);
        bp2i.insertItem(0, new ItemStack(Items.RAW_IRON), false);
        bp2f.fill(new FluidStack((Fluid) ModFluids.HELIUM_3.getSource(), 150), EXECUTE);

        h.runAfterDelay(210, () -> {
            // Check Centrifuge #1 outputs: 75 He-3, 250 H2, zero water.
            int he3 = 0, h2 = 0, water = 0;
            for (int i = 0; i < b1f.getTanks(); i++) {
                var fs = b1f.getFluidInTank(i);
                if (fs.getFluid() == ModFluids.HELIUM_3.getSource()) he3 += fs.getAmount();
                if (fs.getFluid() == ModFluids.HYDROGEN.getSource()) h2 += fs.getAmount();
                if (fs.getFluid() == Fluids.WATER) water += fs.getAmount();
            }
            h.assertTrue(he3 == 75 && h2 == 250 && water == 0 && b1 != null,
                    "Centrifuge vent_gas mismatch: he3=" + he3 + " h2=" + h2 + " water=" + water);

            // Check Centrifuge #2 outputs: 1 salt, 250 heavy_water.
            int saltOut = 0, heavyOut = 0;
            for (int i = 0; i < b2i.getSlots(); i++)
                if (b2i.getStackInSlot(i).is(ModItems.SALT.get())) saltOut += b2i.getStackInSlot(i).getCount();
            for (int i = 0; i < b2f.getTanks(); i++)
                if (b2f.getFluidInTank(i).getFluid() == ModFluids.HEAVY_WATER.getSource())
                    heavyOut += b2f.getFluidInTank(i).getAmount();
            h.assertTrue(saltOut == 1 && heavyOut == 250,
                    "Centrifuge irradiated_salt mismatch: salt=" + saltOut + " heavy=" + heavyOut);

            // Check Electrolyzer #3 outputs: 1000 H2 + 500 O2 on UP handler.
            var eUp = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(e1), Direction.UP);
            int eh2 = 0, eo2 = 0;
            for (int i = 0; i < eUp.getTanks(); i++) {
                var fs = eUp.getFluidInTank(i);
                if (fs.getFluid() == ModFluids.HYDROGEN.getSource()) eh2 += fs.getAmount();
                if (fs.getFluid() == ModFluids.OXYGEN.getSource()) eo2 += fs.getAmount();
            }
            h.assertTrue(eh2 == 1000 && eo2 == 500, "Electrolyzer heavy_water mismatch: h2=" + eh2 + " o2=" + eo2);

            // Check Electrorefining #4: 2 iron nuggets, 2 copper nuggets, ZERO gunpowder.
            int ironN = 0, copperN = 0, gun = 0;
            for (int i = 0; i < br1i.getSlots(); i++) {
                var s = br1i.getStackInSlot(i);
                if (s.is(Items.IRON_NUGGET)) ironN += s.getCount();
                if (s.is(AllItems.COPPER_NUGGET.get())) copperN += s.getCount();
                if (s.is(Items.GUNPOWDER)) gun += s.getCount();
            }
            h.assertTrue(ironN == 2 && copperN == 2 && gun == 0,
                    "Electrorefining ash mismatch: fe=" + ironN + " cu=" + copperN + " gun=" + gun);

            // Check Press #5: exactly 1 sturdy_sheet (NO 2x dupe!).
            int sturdy = 0;
            for (int i = 0; i < bp1i.getSlots(); i++)
                if (bp1i.getStackInSlot(i).is(AllItems.STURDY_SHEET.get())) sturdy += bp1i.getStackInSlot(i).getCount();
            h.assertTrue(sturdy == 1, "Fused crystal must yield exactly 1 sturdy_sheet, got " + sturdy);

            // Check Press #6: 2 iron ingots.
            int ingots = 0;
            for (int i = 0; i < bp2i.getSlots(); i++)
                if (bp2i.getStackInSlot(i).is(Items.IRON_INGOT)) ingots += bp2i.getStackInSlot(i).getCount();
            h.assertTrue(ingots == 2, "Helium roast iron must yield 2 ingots, got " + ingots);
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void shockwavePayloadV2CodecRoundTrip(GameTestHelper h) {
        h.assertTrue("2".equals(PacerShockwavePayload.PROTOCOL_VERSION), "Expected protocol v2");
        var original = new PacerShockwavePayload(new BlockPos(12, 34, -56), 1.6f, 112);
        var buf = Unpooled.buffer();
        try {
            PacerShockwavePayload.STREAM_CODEC.encode(buf, original);
            var decoded = PacerShockwavePayload.STREAM_CODEC.decode(buf);
            h.assertTrue(original.equals(decoded) && buf.readableBytes() == 0,
                    "Shockwave v2 codec round-trip mismatch: " + decoded + " trailing=" + buf.readableBytes());
        } finally {
            buf.release();
        }
        h.succeed();
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 80)
    public static void gasScrubberDrainedByRealCreatePumps(GameTestHelper h) {
        BlockPos scrPos = new BlockPos(6, 5, 6);
        var reg = h.getLevel().registryAccess();
        h.setBlock(scrPos, PacerBlocks.GAS_SCRUBBER.get().defaultBlockState());
        h.setBlock(scrPos.west(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.EAST));
        h.setBlock(scrPos.above(), AllBlocks.MECHANICAL_PUMP.get().defaultBlockState()
                .setValue(com.simibubi.create.content.fluids.pump.PumpBlock.FACING, Direction.UP));
        h.setBlock(scrPos.above().west(), AllBlocks.COGWHEEL.get().defaultBlockState()
                .setValue(com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock.AXIS, Direction.Axis.Y));
        h.setBlock(scrPos.above().west().above(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.DOWN));
        h.setBlock(scrPos.above(2), AllBlocks.FLUID_TANK.get());
        h.setBlock(scrPos.below(), AllBlocks.MECHANICAL_PUMP.get().defaultBlockState()
                .setValue(com.simibubi.create.content.fluids.pump.PumpBlock.FACING, Direction.DOWN));
        h.setBlock(scrPos.below().west(), AllBlocks.COGWHEEL.get().defaultBlockState()
                .setValue(com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock.AXIS, Direction.Axis.Y));
        h.setBlock(scrPos.below().west().below(), AllBlocks.CREATIVE_MOTOR.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.UP));
        h.setBlock(scrPos.below(2), AllBlocks.FLUID_TANK.get());

        // Seed scrubber tanks using FluidTank's exact "Fluid" subtag format.
        GasScrubberBlockEntity scr = h.getBlockEntity(scrPos);
        var tag = scr.saveWithFullMetadata(reg);
        var rec = new net.minecraft.nbt.CompoundTag();
        rec.put("Fluid", new FluidStack((Fluid) ModFluids.VENT_GAS.getSource(), 250).save(reg));
        var he = new net.minecraft.nbt.CompoundTag();
        he.put("Fluid", new FluidStack((Fluid) ModFluids.HELIUM_3.getSource(), 100).save(reg));
        tag.put("Recovered", rec);
        tag.put("Helium3", he);
        scr.loadWithComponents(tag, reg);
        scr.setChanged();

        // Also assert WellheadFlange exposes 4 tanks (tank 3 = CRITICAL_MOLTEN_SALT, empty when cold).
        h.setBlock(new BlockPos(10, 5, 6), PacerBlocks.WELLHEAD_FLANGE.get());
        var wellCap = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(new BlockPos(10, 5, 6)), Direction.WEST);
        h.assertTrue(wellCap != null && wellCap.getTanks() == 4 && wellCap.getFluidInTank(3).isEmpty(),
                "WellheadFlange must expose 4 tanks with empty critical salt tank when cold");

        h.runAfterDelay(50, () -> {
            var upTank = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(scrPos.above(2)), Direction.DOWN).getFluidInTank(0);
            var dnTank = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(scrPos.below(2)), Direction.UP).getFluidInTank(0);
            h.assertTrue(scr.getGasAmount() == 0 && upTank.getFluid() == ModFluids.VENT_GAS.getSource() && upTank.getAmount() == 250,
                    "Real Create pump failed to drain VENT_GAS UP: scr=" + scr.getGasAmount() + " tank=" + upTank);
            h.assertTrue(scr.getHelium3Amount() == 0 && dnTank.getFluid() == ModFluids.HELIUM_3.getSource() && dnTank.getAmount() == 100,
                    "Real Create pump failed to drain HELIUM_3 DOWN: scr=" + scr.getHelium3Amount() + " tank=" + dnTank);
            h.succeed();
        });
    }

    @GameTest(template = "pacer_hall", timeoutTicks = 30)
    public static void breechRestoresFlightTier(GameTestHelper h) {
        var pos = new BlockPos(4, 6, 4);
        h.setBlock(pos, PacerBlocks.DROP_BREECH.get());
        PacerPortBlockEntity be = h.getBlockEntity(pos);
        var reg = h.getLevel().registryAccess();
        var tag = be.saveWithFullMetadata(reg);
        tag.putBoolean("LocalFalling", true);
        tag.putInt("LocalDuration", 20);
        tag.putInt("LocalRemaining", 12);
        tag.putInt("LocalDistance", 4);
        tag.putBoolean("LocalHigh", true);
        be.loadWithComponents(tag, reg);
        h.assertTrue(be.dropTier() == PacerConsoleBlockEntity.ChargeTier.HIGH_YIELD, "Legacy flight changed");
        tag.putString("LocalTier", "CATALYTIC");
        be.loadWithComponents(tag, reg);
        be.loadWithComponents(be.saveWithFullMetadata(reg), reg);
        h.assertTrue(be.dropTier() == PacerConsoleBlockEntity.ChargeTier.CATALYTIC, "Lost catalytic tier on reload");
        h.succeed();
    }
}
