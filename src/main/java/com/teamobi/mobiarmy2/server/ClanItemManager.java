package com.teamobi.mobiarmy2.server;

import com.teamobi.mobiarmy2.entity.ClanItemShop;

import java.util.Map;
import java.util.TreeMap;

public class ClanItemManager {
    public static final int DEFAULT_CLAN_ITEM_SLOTS = 16;
    public static final Map<Byte, ClanItemShop> CLAN_ITEM_MAP = new TreeMap<>();

    public static ClanItemShop getItemClanById(byte id) {
        return CLAN_ITEM_MAP.get(id);
    }

    public static void addClanItemShop(ClanItemShop item) {
        CLAN_ITEM_MAP.put(item.getId(), item);
    }

    public static int getClanItemArraySize() {
        int maxId = DEFAULT_CLAN_ITEM_SLOTS;
        for (Byte id : CLAN_ITEM_MAP.keySet()) {
            if (id != null && id > maxId) {
                maxId = id;
            }
        }
        return maxId;
    }
}
