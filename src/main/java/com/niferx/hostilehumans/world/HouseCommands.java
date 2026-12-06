package com.niferx.hostilehumans.world;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.niferx.hostilehumans.HostileHumans;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MutableBoundingBox;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HostileHumans.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HouseCommands {
    private HouseCommands() {}

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSource> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("hostilehumans")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("moulin").executes(ctx -> place(ctx.getSource(), "watermill", "Moulin à eau posé devant toi.")))
                .then(Commands.literal("pecheur").executes(ctx -> place(ctx.getSource(), "fisher", "Cabane de pêcheur posée devant toi.")))
                .then(Commands.literal("maison").executes(ctx -> place(ctx.getSource(), "house", "Maison de survie posée devant toi.")))
                .then(Commands.literal("tour").executes(ctx -> place(ctx.getSource(), "tower", "Tour à horloge posée devant toi.")))
                .then(Commands.literal("cabane").executes(ctx -> place(ctx.getSource(), "cabin", "Cabane posée devant toi."))));
    }

    private static int place(CommandSource source, String id, String message) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrException();
        ServerWorld world = source.getLevel();
        Schematics.Plan plan = Schematics.get(id);
        Direction look = player.getDirection();
        Direction desired = look.getOpposite();
        int rotation = 0;
        Direction facing = plan.doorFacing;
        while (facing != desired && rotation < 4) {
            facing = facing.getClockWise();
            rotation++;
        }
        rotation = rotation & 3;
        int[] door = Schematics.rotate(plan.doorX, plan.doorZ, rotation, plan.width, plan.length);
        int sizeX = (rotation & 1) == 1 ? plan.length : plan.width;
        int sizeZ = (rotation & 1) == 1 ? plan.width : plan.length;
        int extra = 0;
        if (look == Direction.EAST) {
            extra = door[0];
        } else if (look == Direction.WEST) {
            extra = sizeX - 1 - door[0];
        } else if (look == Direction.SOUTH) {
            extra = door[1];
        } else if (look == Direction.NORTH) {
            extra = sizeZ - 1 - door[1];
        }
        BlockPos doorWorld = player.blockPosition().relative(look, 3 + extra);
        int originX = doorWorld.getX() - door[0];
        int originZ = doorWorld.getZ() - door[1];
        int originY = player.blockPosition().getY() - 1;
        HousePiece piece = new HousePiece(originX, originY, originZ, id, rotation);
        MutableBoundingBox box = piece.getBoundingBox();
        for (int cx = box.x0 >> 4; cx <= box.x1 >> 4; cx++) {
            for (int cz = box.z0 >> 4; cz <= box.z1 >> 4; cz++) {
                world.getChunk(cx, cz);
            }
        }
        piece.postProcess(world, world.structureFeatureManager(), world.getChunkSource().getGenerator(), world.getRandom(), box, new net.minecraft.util.math.ChunkPos(originX >> 4, originZ >> 4), BlockPos.ZERO);
        source.sendSuccess(new StringTextComponent(message), true);
        return 1;
    }
}
