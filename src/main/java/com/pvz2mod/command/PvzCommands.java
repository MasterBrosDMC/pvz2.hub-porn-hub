package com.pvz2mod.command;

import com.mojang.brigadier.CommandDispatcher;
import com.pvz2mod.system.CampaignManager;
import com.pvz2mod.world.NeighborhoodGenerator;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;

public class PvzCommands {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext ctx, Commands.CommandSelection sel) {
        dispatcher.register(Commands.literal("pvz")
                .then(Commands.literal("iniciar").executes(c -> {
                    CampaignManager.startStoryMode(c.getSource().getServer());
                    return 1;
                }))
                .then(Commands.literal("vecindario").executes(c -> {
                    var player = c.getSource().getPlayerOrException();
                    NeighborhoodGenerator.generateNeighborhood((ServerLevel) player.level(), player.blockPosition());
                    return 1;
                }))
                .then(Commands.literal("siguiente").executes(c -> {
                    CampaignManager.startNextLevel(c.getSource().getServer());
                    return 1;
                }))
                .then(Commands.literal("infinito").executes(c -> {
                    CampaignManager.startInfiniteMode(c.getSource().getServer());
                    return 1;
                }))
        );
    }
}
