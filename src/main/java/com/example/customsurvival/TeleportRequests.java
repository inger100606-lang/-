package com.example.customsurvival;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * /tpa <닉네임>  : 텔레포트 요청 보내기 (요청한 사람이 상대에게로 이동)
 * /tpaccept      : 받은 요청 수락
 * /tpdeny        : 받은 요청 거절
 */
public final class TeleportRequests implements CommandExecutor, Listener {
    private static final long EXPIRE_MILLIS = 60_000L;   // 요청 유효 시간
    private static final long COOLDOWN_MILLIS = 10_000L; // 같은 사람이 연속으로 보내는 간격

    private record Request(UUID from, long expiresAt) {}

    /** 받는 사람 UUID -> 요청 */
    private final Map<UUID, Request> pending = new HashMap<>();
    private final Map<UUID, Long> lastSent = new HashMap<>();

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("플레이어만 사용할 수 있습니다.");
            return true;
        }
        String name = command.getName().toLowerCase();
        if (name.equals("tpa")) {
            send(player, args);
        } else if (name.equals("tpaccept")) {
            accept(player);
        } else {
            deny(player);
        }
        return true;
    }

    private void send(Player from, String[] args) {
        if (args.length < 1) {
            from.sendMessage(Component.text("사용법: /tpa <플레이어 닉네임>", NamedTextColor.YELLOW));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            from.sendMessage(Component.text("접속 중인 플레이어가 아닙니다.", NamedTextColor.RED));
            return;
        }
        if (target.equals(from)) {
            from.sendMessage(Component.text("자기 자신에게는 보낼 수 없습니다.", NamedTextColor.RED));
            return;
        }

        long now = System.currentTimeMillis();
        Long last = lastSent.get(from.getUniqueId());
        if (last != null && now - last < COOLDOWN_MILLIS) {
            long wait = (COOLDOWN_MILLIS - (now - last) + 999) / 1000;
            from.sendMessage(Component.text("잠시 후에 다시 보낼 수 있어요. (" + wait + "초)", NamedTextColor.RED));
            return;
        }
        lastSent.put(from.getUniqueId(), now);
        pending.put(target.getUniqueId(), new Request(from.getUniqueId(), now + EXPIRE_MILLIS));

        from.sendMessage(Component.text(target.getName() + " 님에게 텔레포트 요청을 보냈습니다. (60초 안에 수락해야 해요)",
                NamedTextColor.GREEN));
        target.sendMessage(Component.text(from.getName() + " 님이 당신에게 텔레포트하고 싶어 합니다.  ", NamedTextColor.YELLOW)
                .append(Component.text("[수락]", NamedTextColor.GREEN).clickEvent(ClickEvent.runCommand("/tpaccept")))
                .append(Component.text("  "))
                .append(Component.text("[거절]", NamedTextColor.RED).clickEvent(ClickEvent.runCommand("/tpdeny"))));
    }

    private Request take(Player target) {
        Request request = pending.remove(target.getUniqueId());
        if (request == null) {
            target.sendMessage(Component.text("받은 텔레포트 요청이 없습니다.", NamedTextColor.RED));
            return null;
        }
        if (System.currentTimeMillis() > request.expiresAt()) {
            target.sendMessage(Component.text("텔레포트 요청이 만료되었습니다.", NamedTextColor.RED));
            return null;
        }
        return request;
    }

    private void accept(Player target) {
        Request request = take(target);
        if (request == null) return;
        Player from = Bukkit.getPlayer(request.from());
        if (from == null) {
            target.sendMessage(Component.text("요청한 플레이어가 접속 중이 아닙니다.", NamedTextColor.RED));
            return;
        }
        from.teleport(target.getLocation());
        from.sendMessage(Component.text(target.getName() + " 님에게 텔레포트했습니다.", NamedTextColor.GREEN));
        target.sendMessage(Component.text(from.getName() + " 님이 당신에게 텔레포트했습니다.", NamedTextColor.GREEN));
    }

    private void deny(Player target) {
        Request request = take(target);
        if (request == null) return;
        target.sendMessage(Component.text("텔레포트 요청을 거절했습니다.", NamedTextColor.GRAY));
        Player from = Bukkit.getPlayer(request.from());
        if (from != null) {
            from.sendMessage(Component.text(target.getName() + " 님이 텔레포트 요청을 거절했습니다.", NamedTextColor.RED));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        pending.remove(id);
        pending.values().removeIf(request -> request.from().equals(id));
        lastSent.remove(id);
    }
}
