package eu.pb4.serversmitecommand;

import com.mojang.brigadier.arguments.FloatArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;

import java.util.Collection;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class ServerSmiteCommand implements ModInitializer {
	private static final float DEFAULT_DAMAGE = 6.0F;

	@Override
	public void onInitialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				literal("smite")
						.requires(source -> Commands.LEVEL_GAMEMASTERS.check(source.permissions()))
						.then(argument("targets", EntityArgument.players())
								.executes(context -> smite(
										context.getSource(),
										EntityArgument.getPlayers(context, "targets"),
										DEFAULT_DAMAGE
								))
								.then(argument("damage", FloatArgumentType.floatArg(0.0F))
										.executes(context -> smite(
												context.getSource(),
												EntityArgument.getPlayers(context, "targets"),
												FloatArgumentType.getFloat(context, "damage")
										))))
		));
	}

	private static int smite(CommandSourceStack source, Collection<ServerPlayer> targets, float requestedDamage) {
		for (ServerPlayer target : targets) {
			strike(target);
			applyNonlethalDamage(target, requestedDamage);
		}

		source.sendSuccess(() -> Component.literal("Smote " + targets.size() + " player" + (targets.size() == 1 ? "" : "s") + "."), true);
		return targets.size();
	}

	private static void strike(ServerPlayer target) {
		ServerLevel level = target.level();
		LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.COMMAND);
		if (lightning == null) {
			return;
		}

		lightning.setVisualOnly(true);
		lightning.setPos(target.getX(), target.getY(), target.getZ());
		level.addFreshEntity(lightning);
	}

	private static void applyNonlethalDamage(ServerPlayer target, float requestedDamage) {
		float maxQuarterHealthDamage = target.getHealth() * 0.25F;
		float maxNonlethalDamage = Math.max(0.0F, target.getHealth() - 1.0F);
		float damage = Math.min(requestedDamage, Math.min(maxQuarterHealthDamage, maxNonlethalDamage));
		if (damage <= 0.0F) {
			return;
		}

		target.hurtServer(target.level(), target.damageSources().lightningBolt(), damage);
		if (target.getHealth() < 1.0F) {
			target.setHealth(1.0F);
		}
	}
}
