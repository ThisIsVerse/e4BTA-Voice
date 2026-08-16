package com.verse.e4btavoice.network;

import net.minecraft.core.entity.player.Player;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;

public final class VoiceGroupManager {
    public record Summary(String name, boolean locked, int members) {}
    private record Membership(String group, boolean outside) {}
    private static final Map<String, Group> GROUPS = new LinkedHashMap<>();
    private static final Map<UUID, Membership> MEMBERS = new HashMap<>();
    private static final SecureRandom RANDOM = new SecureRandom();

    private VoiceGroupManager() {}

    public static synchronized String create(Player player, String rawName, String password) {
        String name = clean(rawName);
        if (name.isEmpty()) return "Group name is required";
        if (GROUPS.keySet().stream().anyMatch(key -> key.equalsIgnoreCase(name))) return "Group already exists";
        leave(player.uuid);
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        GROUPS.put(name, new Group(name, salt, hash(salt, password), new HashSet<>()));
        GROUPS.get(name).members.add(player.uuid);
        MEMBERS.put(player.uuid, new Membership(name, false));
        return "Created " + name;
    }

    public static synchronized String join(Player player, String name, String password) {
        Group group = find(name);
        if (group == null) return "Group not found";
        if (!MessageDigest.isEqual(group.passwordHash, hash(group.salt, password))) return "Incorrect password";
        leave(player.uuid);
        group.members.add(player.uuid);
        MEMBERS.put(player.uuid, new Membership(group.name, false));
        return "Joined " + group.name;
    }

    public static synchronized String leave(UUID player) {
        Membership membership = MEMBERS.remove(player);
        if (membership == null) return "Not in a group";
        Group group = GROUPS.get(membership.group);
        if (group != null && (group.members.remove(player) & group.members.isEmpty())) GROUPS.remove(group.name);
        return "Left group";
    }

    public static synchronized boolean toggleOutside(UUID player) {
        Membership membership = MEMBERS.get(player);
        if (membership == null) return false;
        MEMBERS.put(player, new Membership(membership.group, !membership.outside));
        return !membership.outside;
    }

    public static synchronized String group(UUID player) {
        Membership membership = MEMBERS.get(player);
        return membership == null ? "" : membership.group;
    }

    public static synchronized boolean outside(UUID player) {
        Membership membership = MEMBERS.get(player);
        return membership != null && membership.outside;
    }

    public static synchronized List<Summary> summaries() {
        return GROUPS.values().stream()
                .map(group -> new Summary(group.name, group.passwordHash.length > 0, group.members.size()))
                .toList();
    }

    private static Group find(String name) {
        return GROUPS.values().stream()
                .filter(group -> group.name.equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }

    private static String clean(String value) {
        String clean = value == null ? "" : value.trim().replaceAll("[^A-Za-z0-9 _-]", "");
        return clean.substring(0, Math.min(24, clean.length()));
    }

    private static byte[] hash(byte[] salt, String password) {
        String value = password == null ? "" : password;
        if (value.isEmpty()) return new byte[0];
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(salt);
            return digest.digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static final class Group {
        private final String name;
        private final byte[] salt;
        private final byte[] passwordHash;
        private final Set<UUID> members;

        private Group(String name, byte[] salt, byte[] passwordHash, Set<UUID> members) {
            this.name = name;
            this.salt = salt;
            this.passwordHash = passwordHash;
            this.members = members;
        }
    }
}
