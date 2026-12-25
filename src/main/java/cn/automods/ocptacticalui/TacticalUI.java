package cn.automods.ocptacticalui;

import com.mojang.brigadier.Command;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import static net.minecraft.commands.Commands.*;

@Mod(TacticalUI.ID)
public final class TacticalUI {
    public static final String ID="ocptacticalui";
    private static final String VERSION="1";
    private static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(ID,"switch"),()->VERSION,TacticalUI::compatible,TacticalUI::compatible);
    private static boolean compatible(String version) {
        return VERSION.equals(version) || NetworkRegistry.ABSENT.equals(version) || NetworkRegistry.ACCEPTVANILLA.equals(version);
    }
    static boolean reports(net.minecraft.network.Connection c){return CHANNEL.isRemotePresent(c);}
    enum Action { ON, OFF, TOGGLE }
    // Assigned only on physical clients. No client class is linked from the server.
    static Consumer<Action> onSwitch=action->{};
    static Consumer<DamageReport> onDamage=report->{};
    public TacticalUI() {
        CHANNEL.messageBuilder(DamageReport.class,1,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((r,b)->b.writeFloat(r.damage()).writeFloat(r.meters()))
                .decoder(b->new DamageReport(b.readFloat(),b.readFloat()))
                .consumerMainThread((r,ctx)->onDamage.accept(r)).add();
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, this::hit);
        CHANNEL.messageBuilder(Action.class,0,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((a,b)->b.writeEnum(a)).decoder(b->b.readEnum(Action.class))
                .consumerMainThread((a,ctx)->onSwitch.accept(a)).add();
        MinecraftForge.EVENT_BUS.addListener(this::register);
    }
    private void hit(net.minecraftforge.event.entity.living.LivingDamageEvent e){
        if(e.getEntity() instanceof net.minecraft.world.entity.player.Player || !(e.getSource().getEntity() instanceof ServerPlayer player)
            || player.connection==null || e.getAmount()<=0 || !Float.isFinite(e.getAmount()) || !reports(player.connection.connection))return;
        CHANNEL.send(PacketDistributor.PLAYER.with(()->player),new DamageReport(e.getAmount(),player.distanceTo(e.getEntity())));
    }
    private void register(RegisterCommandsEvent event) {
        registerRoot(event, ID);
        registerRoot(event, "tacticalui");
    }
    private void registerRoot(RegisterCommandsEvent event, String name) {
        var root=literal(name).executes(c->send(c.getSource(),List.of(c.getSource().getPlayerOrException()),Action.TOGGLE));
        for (var op:Action.values()) {
            Command<CommandSourceStack> targets=c->send(c.getSource(),EntityArgument.getPlayers(c,"players"),op);
            root.then(literal(op.name().toLowerCase(Locale.ROOT))
                    .executes(c->send(c.getSource(),List.of(c.getSource().getPlayerOrException()),op))
                    .then(argument("players",EntityArgument.players()).requires(s->s.hasPermission(2)).executes(targets)));
        }
        event.getDispatcher().register(root);
    }
    private static int send(CommandSourceStack source,Collection<ServerPlayer> players,Action op) {
        int sent=0;
        for (ServerPlayer p:players) {
            if (!CHANNEL.isRemotePresent(p.connection.connection)) continue;
            CHANNEL.send(PacketDistributor.PLAYER.with(()->p),op);
            sent++;
        }
        int n=sent;
        if (n>0) source.sendSuccess(()->Component.literal("一方战术UI · 已发送 "+n+" 人"+(n<players.size()?"，跳过 "+(players.size()-n)+" 人":"")),false);
        else source.sendFailure(Component.literal("目标客户端未连接一方战术UI通道"));
        return n;
    }
}
