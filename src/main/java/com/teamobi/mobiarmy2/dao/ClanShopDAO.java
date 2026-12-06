package com.teamobi.mobiarmy2.dao;

import com.teamobi.mobiarmy2.entity.ClanItemShop;
import com.teamobi.mobiarmy2.server.CacheManager;
import com.teamobi.mobiarmy2.server.ClanItemManager;
import com.teamobi.mobiarmy2.server.HikariCPManager;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class ClanShopDAO {
    private final HikariCPManager hikariCPManager;

    public ClanShopDAO(HikariCPManager hikariCPManager) {
        this.hikariCPManager = hikariCPManager;
    }

    public void loadAll() {
        try (Connection connection = hikariCPManager.getConnection();
             Statement statement = connection.createStatement()) {
            try (ResultSet resultSet = statement.executeQuery("SELECT clan_shop_id, level, name, time, on_sale, xu, luong FROM `clan_shops`")) {
                ClanItemManager.CLAN_ITEM_MAP.clear();
                CacheManager.cachedClanItemShop = null;

                while (resultSet.next()) {
                    ClanItemShop item = new ClanItemShop();
                    item.setId(resultSet.getByte("clan_shop_id"));
                    item.setLevel(resultSet.getByte("level"));
                    item.setName(resultSet.getString("name"));
                    item.setTime(resultSet.getByte("time"));
                    item.setOnSale(resultSet.getByte("on_sale"));
                    item.setXu(resultSet.getInt("xu"));
                    item.setLuong(resultSet.getInt("luong"));

                    ClanItemManager.addClanItemShop(item);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            System.exit(1);
        }
    }
}
