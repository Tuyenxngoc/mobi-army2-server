package com.teamobi.mobiarmy2.dao;

import com.teamobi.mobiarmy2.entity.LevelXpRequired;
import com.teamobi.mobiarmy2.server.ClanXpManager;
import com.teamobi.mobiarmy2.server.HikariCPManager;
import com.teamobi.mobiarmy2.server.UserXpManager;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class ExperienceLevelDAO {
    private final HikariCPManager hikariCPManager;

    public ExperienceLevelDAO(HikariCPManager hikariCPManager) {
        this.hikariCPManager = hikariCPManager;
    }

    public void loadAll() {
        try (Connection connection = hikariCPManager.getConnection();
             Statement statement = connection.createStatement()) {
            try (ResultSet resultSet = statement.executeQuery("SELECT exp_user, exp_clan, level FROM `experience_levels` ORDER BY level")) {
                ClanXpManager.LEVEL_XP_REQUIRED_LIST.clear();
                UserXpManager.LEVEL_XP_REQUIRED_LIST.clear();

                int previousUserXp = 0;
                int previousClanXp = 0;
                int expectedUserLevel = 1;
                int expectedClanLevel = 1;
                boolean reachedMaxUserLevel = false;
                boolean reachedMaxClanLevel = false;

                while (resultSet.next()) {
                    Integer expUser = resultSet.getObject("exp_user", Integer.class);
                    Integer expClan = resultSet.getObject("exp_clan", Integer.class);
                    short level = resultSet.getShort("level");

                    if (!reachedMaxUserLevel) {
                        if (expUser == null) {
                            reachedMaxUserLevel = true;
                        } else {
                            if (level != expectedUserLevel) {
                                throw new SQLException(String.format("Cấp độ player không liên tục: kỳ vọng level %d nhưng gặp level %d!", expectedUserLevel, level));
                            }
                            // Kiểm tra tính hợp lệ của XP cho player
                            if (expUser < previousUserXp) {
                                throw new SQLException(String.format("XP của cấp độ tiếp theo cho player (%d) nhỏ hơn XP của cấp độ trước đó (%d)!", expUser, previousUserXp));
                            }

                            // Tạo bản ghi cho player
                            LevelXpRequired playerXpRequired = new LevelXpRequired(level, expUser);
                            UserXpManager.LEVEL_XP_REQUIRED_LIST.add(playerXpRequired);

                            previousUserXp = expUser;
                            expectedUserLevel++;
                        }
                    }

                    if (!reachedMaxClanLevel) {
                        if (expClan == null) {
                            reachedMaxClanLevel = true;
                        } else {
                            if (level != expectedClanLevel) {
                                throw new SQLException(String.format("Cấp độ clan không liên tục: kỳ vọng level %d nhưng gặp level %d!", expectedClanLevel, level));
                            }
                            // Kiểm tra tính hợp lệ của XP cho clan
                            if (expClan < previousClanXp) {
                                throw new SQLException(String.format("XP của cấp độ tiếp theo cho clan (%d) nhỏ hơn XP của cấp độ trước đó (%d)!", expClan, previousClanXp));
                            }

                            // Tạo bản ghi cho clan
                            LevelXpRequired clanXpRequired = new LevelXpRequired(level, expClan);
                            ClanXpManager.LEVEL_XP_REQUIRED_LIST.add(clanXpRequired);

                            previousClanXp = expClan;
                            expectedClanLevel++;
                        }
                    }

                    if (reachedMaxUserLevel && reachedMaxClanLevel) {
                        break;
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            System.exit(1);
        }
    }
}
