# Foundry workshop

[Watch the assembly cycle](foundry/gantry.mp4) · [See the radial engine run](foundry/radial.mp4) · [View the inventory art](foundry/items.png) · [Ponder scenes](foundry/workshop-ponder.jpg) · [JEI recipes](foundry/workshop-jei.png)

Both clips were captured in Minecraft 1.21.1 with Create 6.0.10, Iris and Complementary Unbound on High. The engine in the clip has four cylinders and two active intakes. The two illuminated pistons show which intakes are getting air.

## Connect the nine machines

For each of the five overhead machines, leave one clear block above the workspace. Wrench the top to turn the head a quarter turn or the side to flip it. A Display Link reports status and progress. A comparator reads 15 during active processing.

| Machine | Supply and collection | Wrench and monitoring |
|---|---|---|
| Electrolyzer | Fill the Basin with water. Pump the two gases from the head with separate filtered pipes. | Overhead controls. Leave the underside clear. |
| Electrorefining Cell | Put crushed ore and water in the Basin and extract the ingot from it. | Overhead controls |
| Hydraulic Press | Feed a Depot from a belt. Pump recipe fluid into the head or use a Deployer. Collect the plate before feeding the next ingot. | Overhead controls |
| Centrifuge | Pipe solution into the Basin. Collect both the solid and liquid outputs. | Overhead controls |
| Precision Assembler | Supply parts and recipe fluid to the Basin. A Deployer can also supply the head's fluid buffer. | Overhead controls |
| Reaction Vat | Feed the pool and pump out the product. Leave the top open for cooling. | Empty the pool before pickup. A Display Link shows cooling rate and both volumes. |
| Fuel Burner | Feed a fuel bucket or canister with a Deployer. Pipe oxygen to the smaller buffer. | Wrench pickup waits for empty tanks. A Display Link shows heat and both volumes. |
| Industrial Turbine | Reserve the shaft face for output. Pipe steam in and spent steam out through other faces. | Align the shaft with the Wrench. Read status, RPM and SU with a Display Link. |
| Fuel Engine | Leave the front for the shaft. Supply fuel from the back by pipe or Deployer. | Orient the shaft before adding cylinders. A Display Link shows fuel, cylinders and output. |

**Return the containers.** Put a row of four Create Item Drains between the supply belt and an empty return Depot. Each takes up to 1,000 mB from a full 4,000 mB Fuel Canister. Pump each Drain into storage, then pipe fuel to the machines. A single Drain works for an oxygen bucket. The burner only holds 500 mB oxygen at once, so leave space in the Drain for the remainder. For direct Deployer use, extract empty containers from the Deployer between deliveries.

[See all nine machines running together](CREATE_INTEGRATION_TEST.md#workshop) · [Wire the PACER controls](PACER.md#build-the-create-controls)

## Build a radial Fuel Engine

Start with a **Fuel Engine** on Synthetic Fuel. Leave the shaft end clear for the drive and pipe fuel into the back. A plain engine still delivers **1,024 SU at 32 RPM**.

1. Craft an **Engine Cylinder** with copper, brass and copper sheets in the top row. Put a piston between two Iron Sheets (`#c:plates/iron`) in the middle and a Gear Blank directly below the piston.
2. Click the side of the engine to fit the cylinder. Point the grille away from the engine. Click the grille with a wrench to reverse a cylinder. Use the other faces to turn it.
3. Fit the next cylinder directly opposite the first. An opposed pair earns 512 SU. Leave space under the engine for the lower cylinder.
4. For extra power, place an **Encased Fan** directly against a grille. Power it from outside and blow inward at 32 RPM or faster. Check the fan count with Engineer’s Goggles. Reverse the fan if the count stays at zero.

The four-way layout viewed from the output shaft looks like this. Each arrow shows airflow.

```text
                  Fan
                   ↓
                Cylinder
                   │
Fan → Cylinder ─ Engine ─ Cylinder ← Fan
                   │
                Cylinder
                   ↑
                  Fan
```

| Layout | Gross SU at 32 RPM | Fuel per second | Runtime per bucket |
|---|---:|---:|---:|
| Engine alone | 1,024 | 5 mB | 200 s |
| One cylinder | 2,048 | 10 mB | 100 s |
| Two adjacent | 3,072 | 15 mB | ~67 s |
| One opposed pair | 3,584 | 15 mB | ~67 s |
| Two opposed pairs | 6,144 | 25 mB | 40 s |
| Two pairs and two fans | 7,168 | 25 mB | 40 s |
| Two pairs and four fans | 8,192 | 25 mB | 40 s |

These figures use the default configuration. Fans consume stress on their own drives. When running fans off the engine itself, start with loads that fit the unassisted output. A stopped fan provides no boost. Hydrogen always bypasses the cylinders and runs the engine at 256 SU and 16 RPM.

Hold the Ponder key on an **Engine Cylinder** to see the sequence in game. The existing steam plant and water return loop still work independently.

## Press an item on a Depot

Put the **Hydraulic Press** two blocks above the **Depot** with one clear block in between. Power a side shaft, fill the press or connect a drainable fluid supply, then place the item on the Depot. A full press buffer can be recovered with an empty bucket.

| Iron, copper, gold, or zinc input | Fluid per stroke | Result |
|---|---:|---|
| Ordinary iron or copper ingot | 100 mB Water | 1 Create sheet |
| Ordinary iron or copper ingot | 100 mB Oxygen | 2 Create sheets |
| Raw iron, copper, gold, or zinc | 150 mB Oxygen | 1 ingot + 50% bonus ingot (merged on Depot/Belt) |

Use a Basin for multi-ingredient jobs such as a Gear Blank (`2×` iron/copper sheets + `250 mB` water). Check Engineer’s Goggles for blocked clearance, recipe and fluid warnings.

## Watch a component come together

Mount the **Precision Assembler** two blocks above a Basin. Place an Iron or Copper Sheet (`#c:plates/iron` or `#c:plates/copper`), Gear Blank and Electron Tube in the Basin, then supply 250 mB Hydrogen through the head or Basin. Turn a side shaft. At 16 RPM the cycle takes six seconds.

The gripper lifts each part, traverses the screw and seats it on the copper jig. The final stroke joins the parts, and the finished Industrial Component drops into the Basin. Stop rotation mid-cycle to inspect a step. Beyond 24 blocks the gripper and table keep moving, while component icons are hidden unless you use a spyglass. JEI shows the parts for the selected recipe.

## Read the buckets

Brass valves mark the virtual gases. Open rims mark the placeable liquids. Each bucket carries a distinct symbol, including separate marks for Steam, Spent Steam, and Vent Gas (v1.0.0 ships 12 fluids in total; the historical sheet below predates the removal of refined metal items).

![All 19 item sprites with their inventory names](foundry/items.png)
