package com.niferx.hostilehumans.world;

import com.niferx.hostilehumans.Config;
import com.niferx.hostilehumans.GivenNames;
import com.niferx.hostilehumans.ModEntities;
import com.niferx.hostilehumans.PlayerSkins;
import com.niferx.hostilehumans.entity.HostileHumanEntity;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.entity.SpawnReason;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.state.properties.ChestType;
import net.minecraft.tileentity.BarrelTileEntity;
import net.minecraft.tileentity.ChestTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MutableBoundingBox;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.ISeedReader;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.feature.structure.IStructurePieceType;
import net.minecraft.world.gen.feature.structure.StructureManager;
import net.minecraft.world.gen.feature.structure.StructurePiece;
import net.minecraft.world.gen.feature.template.TemplateManager;

import java.util.HashSet;
import java.util.Random;

/**
 * Pose une schématique (moulin, pêcheur, maison, tour ou cabane) et y fait apparaître les humains.
 */
public class HousePiece extends StructurePiece {
    private static final ResourceLocation LOOT = new ResourceLocation("hostilehumans", "chests/house");
    private static final Rotation[] ROTATIONS = {
            Rotation.NONE, Rotation.CLOCKWISE_90, Rotation.CLOCKWISE_180, Rotation.COUNTERCLOCKWISE_90
    };

    public static IStructurePieceType TYPE;

    private final String schematic;
    private final int rotation;
    private int toSpawn;
    private int spawnedMask;

    public HousePiece(Random random, int x, int y, int z, String schematic) {
        this(x, y, z, schematic, random.nextInt(4));
    }

    public HousePiece(int x, int y, int z, String schematic, int rotation) {
        super(TYPE, 0);
        this.schematic = schematic == null ? "" : schematic;
        this.rotation = rotation & 3;
        this.toSpawn = -1;
        this.spawnedMask = 0;
        this.fitBox(x, y, z);
    }

    public HousePiece(TemplateManager templates, CompoundNBT tag) {
        super(TYPE, tag);
        this.schematic = tag.getString("Schematic");
        this.rotation = tag.getInt("Rotation") & 3;
        this.toSpawn = tag.contains("ToSpawn") ? tag.getInt("ToSpawn") : -1;
        this.spawnedMask = tag.getInt("SpawnMask");
    }

    public static void register() {
        TYPE = IStructurePieceType.setPieceId(HousePiece::new, "hostilehumans:house");
    }

    private void fitBox(int x, int y, int z) {
        Schematics.Plan plan = Schematics.get(this.schematic);
        int sizeX = plan.width;
        int sizeZ = plan.length;
        if ((this.rotation & 1) == 1) {
            sizeX = plan.length;
            sizeZ = plan.width;
        }
        int top = y + plan.height - 1;
        if (top > 255) {
            y = Math.max(1, 255 - plan.height);
            top = y + plan.height - 1;
        }
        this.boundingBox = new MutableBoundingBox(x, y, z, x + sizeX - 1, top, z + sizeZ - 1);
    }

    @Override
    protected void addAdditionalSaveData(CompoundNBT tag) {
        tag.putString("Schematic", this.schematic);
        tag.putInt("Rotation", this.rotation);
        tag.putInt("ToSpawn", this.toSpawn);
        tag.putInt("SpawnMask", this.spawnedMask);
    }

    @Override
    public boolean postProcess(ISeedReader world, StructureManager manager, ChunkGenerator generator, Random random, MutableBoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        if (this.schematic.isEmpty()) {
            return true;
        }
        Schematics.Plan plan = Schematics.get(this.schematic);
        Rotation turned = ROTATIONS[this.rotation];
        BlockPos.Mutable cursor = new BlockPos.Mutable();
        for (int y = 0; y < plan.height; y++) {
            for (int z = 0; z < plan.length; z++) {
                for (int x = 0; x < plan.width; x++) {
                    int[] xz = Schematics.rotate(x, z, this.rotation, plan.width, plan.length);
                    cursor.set(this.boundingBox.x0 + xz[0], this.boundingBox.y0 + y, this.boundingBox.z0 + xz[1]);
                    if (!chunkBox.isInside(cursor)) {
                        continue;
                    }
                    BlockState state = plan.stateAt(x, y, z).rotate(turned);
                    world.setBlock(cursor, state, 2);
                    if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.RIGHT) {
                        TileEntity tile = world.getBlockEntity(cursor);
                        if (tile instanceof ChestTileEntity) {
                            ((ChestTileEntity) tile).setLootTable(LOOT, random.nextLong());
                        }
                    } else if (state.getBlock() instanceof BarrelBlock) {
                        TileEntity tile = world.getBlockEntity(cursor);
                        if (tile instanceof BarrelTileEntity) {
                            ((BarrelTileEntity) tile).setLootTable(LOOT, random.nextLong());
                        }
                    }
                }
            }
        }
        plantFoundations(world, plan, chunkBox);
        spawnHumans(world, plan, random, chunkBox);
        return true;
    }

    private void plantFoundations(ISeedReader world, Schematics.Plan plan, MutableBoundingBox chunkBox) {
        BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();
        BlockPos.Mutable cursor = new BlockPos.Mutable();
        for (int z = 0; z < plan.length; z++) {
            for (int x = 0; x < plan.width; x++) {
                int lowest = -1;
                for (int y = 0; y < plan.height; y++) {
                    if (!plan.stateAt(x, y, z).isAir()) {
                        lowest = y;
                        break;
                    }
                }
                if (lowest < 0) {
                    continue;
                }
                int[] xz = Schematics.rotate(x, z, this.rotation, plan.width, plan.length);
                int wx = this.boundingBox.x0 + xz[0];
                int wz = this.boundingBox.z0 + xz[1];
                int wy = this.boundingBox.y0 + lowest - 1;
                if (wx < chunkBox.x0 || wx > chunkBox.x1 || wz < chunkBox.z0 || wz > chunkBox.z1) {
                    continue;
                }
                cursor.set(wx, wy, wz);
                for (int step = 0; step < 8 && cursor.getY() > 1; step++) {
                    BlockState below = world.getBlockState(cursor);
                    if (!below.getFluidState().isEmpty() || below.getMaterial().isSolidBlocking()) {
                        break;
                    }
                    world.setBlock(cursor, cobble, 2);
                    cursor.move(net.minecraft.util.Direction.DOWN);
                }
            }
        }
    }

    private void spawnHumans(ISeedReader world, Schematics.Plan plan, Random random, MutableBoundingBox chunkBox) {
        if (plan.spawns.length == 0 || world.getLevel() == null) {
            return;
        }
        if (this.toSpawn < 0) {
            int min = Config.MIN_HUMANS.get();
            int max = Math.max(min, Config.MAX_HUMANS.get());
            this.toSpawn = Math.min(plan.spawns.length, min + random.nextInt(max - min + 1));
        }
        HashSet<String> names = new HashSet<String>();
        HashSet<String> skins = new HashSet<String>();
        BlockPos home = new BlockPos(
                (this.boundingBox.x0 + this.boundingBox.x1) / 2,
                this.boundingBox.y0 + Math.max(1, plan.doorY),
                (this.boundingBox.z0 + this.boundingBox.z1) / 2);
        for (int i = 0; i < this.toSpawn && i < plan.spawns.length; i++) {
            if ((this.spawnedMask & (1 << i)) != 0) {
                continue;
            }
            int[] spot = plan.spawns[i];
            int[] xz = Schematics.rotate(spot[0], spot[2], this.rotation, plan.width, plan.length);
            BlockPos pos = new BlockPos(this.boundingBox.x0 + xz[0], this.boundingBox.y0 + spot[1], this.boundingBox.z0 + xz[1]);
            if (!chunkBox.isInside(pos)) {
                continue;
            }
            this.spawnedMask |= 1 << i;
            HostileHumanEntity human = ModEntities.HUMAN.get().create(world.getLevel());
            if (human == null) {
                continue;
            }
            human.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
            human.setSkinName(PlayerSkins.pick(random, skins));
            human.setCustomName(new StringTextComponent(GivenNames.pick(random, names)));
            human.setCustomNameVisible(true);
            human.finalizeSpawn(world, world.getCurrentDifficultyAt(pos), SpawnReason.STRUCTURE, null, null);
            human.setHome(home);
            world.addFreshEntity(human);
        }
    }
}
