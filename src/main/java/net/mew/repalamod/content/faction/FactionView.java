package net.mew.repalamod.content.faction;

import net.mew.repalamod.content.faction.Faction.Claim;
import net.mew.repalamod.content.faction.Faction.Rank;
import net.mew.repalamod.content.faction.Factions.Answer;
import net.mew.repalamod.content.hub.Hub.Ask;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * What the faction page shows to one player. {@code name} is empty without a faction; {@code land} holds, for each
 * chunk around the player, the number of its owner in {@code owners} plus one, or zero.
 */
public record FactionView(String name, int rank, double power, int claims, boolean home, List<Member> members, List<String> allies, List<String> invitations, List<String> guests, List<Known> strongest,
                          byte[] land, List<Owner> owners, int level, int experience, long bank, Component message) {
    /** Chunks shown on each side of the one of the player. */
    public static final int REACH = 6, SIDE = 2 * REACH + 1;
    private static final int LIST = 40, TOP = 8;

    public record Member(String name, int rank, boolean online) {
        Member(FriendlyByteBuf buffer) {
            this(buffer.readUtf(), buffer.readVarInt(), buffer.readBoolean());
        }
    }

    public record Known(String name, double power, int claims, int members) {
        Known(FriendlyByteBuf buffer) {
            this(buffer.readUtf(), buffer.readDouble(), buffer.readVarInt(), buffer.readVarInt());
        }
    }

    /** {@code side}: 0 for one's own, 1 for an ally, 2 for the others. */
    public record Owner(String name, int side) {
        Owner(FriendlyByteBuf buffer) {
            this(buffer.readUtf(), buffer.readVarInt());
        }
    }

    public FactionView(FriendlyByteBuf b) {
        this(b.readUtf(), b.readVarInt(), b.readDouble(), b.readVarInt(), b.readBoolean(), b.readList(Member::new), b.readList(FriendlyByteBuf::readUtf), b.readList(FriendlyByteBuf::readUtf), b.readList(FriendlyByteBuf::readUtf),
                b.readList(Known::new), b.readByteArray(SIDE * SIDE), b.readList(Owner::new), b.readVarInt(), b.readVarInt(), b.readVarLong(), b.readComponent());
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeUtf(name).writeVarInt(rank).writeDouble(power);
        buffer.writeVarInt(claims).writeBoolean(home);
        buffer.writeCollection(members, (b, member) -> b.writeUtf(member.name).writeVarInt(member.rank).writeBoolean(member.online));
        buffer.writeCollection(allies, FriendlyByteBuf::writeUtf);
        buffer.writeCollection(invitations, FriendlyByteBuf::writeUtf);
        buffer.writeCollection(guests, FriendlyByteBuf::writeUtf);
        buffer.writeCollection(strongest, (b, known) -> {
            b.writeUtf(known.name).writeDouble(known.power);
            b.writeVarInt(known.claims).writeVarInt(known.members);
        });
        buffer.writeByteArray(land).writeCollection(owners, (b, owner) -> b.writeUtf(owner.name).writeVarInt(owner.side));
        buffer.writeVarInt(level).writeVarInt(experience).writeVarLong(bank);
        buffer.writeComponent(message);
    }

    public static FactionView answer(ServerPlayer player, Ask ask) {
        Factions factions = Factions.of(player.server);
        Answer answer = act(factions, player, ask);
        Faction own = factions.of(player);
        List<Member> members = own == null ? List.of() : own.members.entrySet().stream().sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .map(entry -> new Member(factions.nameOf(entry.getKey()), entry.getValue().ordinal(), player.server.getPlayerList().getPlayer(entry.getKey()) != null)).toList();
        List<String> allies = own == null ? List.of() : factions.all().stream().filter(other -> other != own && factions.allied(own, other)).map(other -> other.name).limit(LIST).toList();
        List<String> invitations = own != null ? List.of() : factions.all().stream().filter(faction -> faction.invited.contains(player.getUUID())).map(faction -> faction.name).limit(LIST).toList();
        List<String> guests = own == null ? List.of() : player.server.getPlayerList().getPlayers().stream().filter(other -> other != player && factions.of(other) == null).map(other -> other.getGameProfile().getName()).limit(LIST).toList();
        List<Known> strongest = factions.strongest().stream().limit(TOP).map(faction -> new Known(faction.name, factions.power(faction), faction.claims.size(), faction.members.size())).toList();

        byte[] land = new byte[SIDE * SIDE];
        List<Faction> seen = new ArrayList<>();
        Claim here = Claim.of(player.level(), player.blockPosition());
        for (int i = 0; i < land.length; i++) {
            Faction owner = factions.at(here.offset(i % SIDE - REACH, i / SIDE - REACH));
            if (owner == null) continue;
            if (!seen.contains(owner)) seen.add(owner);
            land[i] = (byte) (seen.indexOf(owner) + 1);
        }
        List<Owner> owners = seen.stream().map(owner -> new Owner(owner.name, owner == own ? 0 : own != null && factions.allied(own, owner) ? 1 : 2)).toList();
        return new FactionView(own == null ? "" : own.name, own == null ? 0 : own.members.get(player.getUUID()).ordinal(), own == null ? factions.power(player.getUUID()) : factions.power(own), own == null ? 0 : own.claims.size(),
                own != null && own.home != null, members, allies, invitations, guests, strongest, land, owners,
                own == null ? 0 : own.level(), own == null ? 0 : own.experience(), own == null ? 0 : own.bank, answer == null ? CommonComponents.EMPTY : answer.message());
    }

    private static Answer act(Factions factions, ServerPlayer player, Ask ask) {
        return switch (ask.action()) {
            case CREATE -> factions.create(player, ask.text());
            case JOIN -> factions.join(player, ask.text());
            case LEAVE -> factions.leave(player);
            case KICK -> factions.kick(player, ask.text());
            case PROMOTE -> factions.rank(player, ask.text(), Rank.OFFICER);
            case DEMOTE -> factions.rank(player, ask.text(), Rank.MEMBER);
            case ALLY -> factions.ally(player, ask.text());
            case NEUTRAL -> factions.neutral(player, ask.text());
            case SET_HOME -> factions.setHome(player);
            case INVITE -> {
                ServerPlayer guest = player.server.getPlayerList().getPlayerByName(ask.text());
                yield guest == null ? null : FactionCommand.invite(player, guest);
            }
            case CLAIM, UNCLAIM -> {
                // as far as the map goes
                if (Math.abs(ask.first()) > REACH || Math.abs(ask.second()) > REACH) yield null;
                Claim claim = Claim.of(player.level(), player.blockPosition()).offset((int) ask.first(), (int) ask.second());
                yield ask.action() == net.mew.repalamod.content.hub.Hub.Action.CLAIM ? factions.claim(player, claim) : factions.unclaim(player, claim);
            }
            default -> null;
        };
    }
}
