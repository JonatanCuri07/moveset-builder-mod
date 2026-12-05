package dev.movesetbuilder;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.pokemon.Pokemon;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public final class MovesetBuilder implements ModInitializer {
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("moveset_builder", path);
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(Apply.TYPE, Apply.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Apply.TYPE, (request, context) ->
                apply(context.player(), request));
    }

    private static void apply(ServerPlayer player, Apply request) {
        if (BattleRegistry.getBattleByParticipatingPlayer(player) != null) {
            player.displayClientMessage(Component.translatable("moveset_builder.in_battle"), true);
            return;
        }
        for (Pokemon pokemon : Cobblemon.INSTANCE.getStorage().getParty(player)) {
            if (pokemon != null && pokemon.getUuid().equals(request.pokemon())) {
                for (Recommendations.Change change : Recommendations.plan(pokemon, request.role(), request.mode())) {
                    pokemon.exchangeMove(change.outgoing(), change.incoming());
                }
                return;
            }
        }
    }

    public record Apply(UUID pokemon, Recommendations.Role role, Recommendations.Mode mode) implements CustomPacketPayload {
        public static final Type<Apply> TYPE = new Type<>(id("apply_v2"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Apply> CODEC = StreamCodec.of(
                (buf, packet) -> {
                    UUIDUtil.STREAM_CODEC.encode(buf, packet.pokemon());
                    buf.writeEnum(packet.role());
                    buf.writeEnum(packet.mode());
                },
                buf -> new Apply(UUIDUtil.STREAM_CODEC.decode(buf), buf.readEnum(Recommendations.Role.class),
                        buf.readEnum(Recommendations.Mode.class))
        );

        @Override
        public Type<Apply> type() {
            return TYPE;
        }
    }
}
