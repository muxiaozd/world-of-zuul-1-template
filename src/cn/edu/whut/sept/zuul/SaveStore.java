package cn.edu.whut.sept.zuul;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * 使用单张 SQLite 表保存和读取按槽名索引的存档，不负责存档内容的语义校验。
 */
final class SaveStore
{
    /** 当前存档格式版本。 */
    static final int FORMAT_VERSION = 1;
    /** 未指定槽名时使用的默认槽名。 */
    static final String DEFAULT_SLOT = "default";

    /** 建表语句，以槽名为主键并保存格式版本、地图版本、详细显示设置和进度 JSON。 */
    private static final String CREATE_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS saves ("
            + "slot TEXT PRIMARY KEY, "
            + "format_version INTEGER NOT NULL, "
            + "map_version TEXT NOT NULL, "
            + "detail_on INTEGER NOT NULL, "
            + "progress_json TEXT NOT NULL)";
    /** 单条语句完成插入或覆盖，保证已有存档只在整条语句成功时更新。 */
    private static final String UPSERT_SQL =
            "INSERT INTO saves (slot, format_version, map_version, detail_on, progress_json) "
            + "VALUES (?, ?, ?, ?, ?) "
            + "ON CONFLICT(slot) DO UPDATE SET "
            + "format_version = excluded.format_version, "
            + "map_version = excluded.map_version, "
            + "detail_on = excluded.detail_on, "
            + "progress_json = excluded.progress_json";
    /** 按槽名读取一条存档。 */
    private static final String SELECT_SQL =
            "SELECT format_version, typeof(format_version) AS format_version_type, "
            + "map_version, detail_on, typeof(detail_on) AS detail_on_type, progress_json "
            + "FROM saves WHERE slot = ?";
    /** 按槽名排序列出全部存档槽。 */
    private static final String LIST_SQL = "SELECT slot FROM saves ORDER BY slot";

    /** 存档数据库文件路径。 */
    private final Path databasePath;

    /**
     * 创建指向指定数据库文件的存档存储，构造时不创建文件。
     *
     * @param databasePath 非空的存档数据库文件路径
     * @throws IllegalArgumentException 路径为空时抛出
     */
    SaveStore(Path databasePath)
    {
        if (databasePath == null) {
            throw new IllegalArgumentException("databasePath must not be null");
        }
        this.databasePath = databasePath;
    }

    /**
     * 判断槽名是否满足 {@code [a-zA-Z0-9_-]{1,32}}。
     *
     * @param slot 待检查的槽名
     * @return 槽名非空、长度不超过 32 且仅含允许字符时返回 {@code true}
     */
    static boolean isValidSlot(String slot)
    {
        if (slot == null || slot.isEmpty() || slot.length() > 32) {
            return false;
        }
        for (int index = 0; index < slot.length(); index++) {
            char character = slot.charAt(index);
            boolean allowed = (character >= 'a' && character <= 'z')
                    || (character >= 'A' && character <= 'Z')
                    || (character >= '0' && character <= '9')
                    || character == '_'
                    || character == '-';
            if (!allowed) {
                return false;
            }
        }
        return true;
    }

    /**
     * 插入或覆盖指定槽名的存档，使用单条 upsert 保证失败时保留旧存档。
     *
     * @param slot 已校验的非空槽名
     * @param mapVersion 当前世界配置版本
     * @param detailOn 是否开启物品详细显示
     * @param progressJson 非空的进度 JSON 文本
     * @throws IllegalArgumentException 槽名或参数不合法时抛出
     * @throws SaveException 数据库不可用或写入失败时抛出
     */
    void save(String slot, String mapVersion, boolean detailOn, String progressJson)
            throws SaveException
    {
        if (!isValidSlot(slot)) {
            throw new IllegalArgumentException("invalid slot name: " + slot);
        }
        if (mapVersion == null || mapVersion.trim().isEmpty()) {
            throw new IllegalArgumentException("mapVersion must not be blank");
        }
        if (progressJson == null) {
            throw new IllegalArgumentException("progressJson must not be null");
        }
        try (Connection connection = DriverManager.getConnection(jdbcUrl());
                PreparedStatement create = connection.prepareStatement(CREATE_TABLE_SQL)) {
            create.executeUpdate();
            try (PreparedStatement upsert = connection.prepareStatement(UPSERT_SQL)) {
                upsert.setString(1, slot);
                upsert.setInt(2, FORMAT_VERSION);
                upsert.setString(3, mapVersion);
                upsert.setInt(4, detailOn ? 1 : 0);
                upsert.setString(5, progressJson);
                upsert.executeUpdate();
            }
        } catch (SQLException exception) {
            throw new SaveException(describe(exception), exception);
        }
    }

    /**
     * 读取指定槽名的存档记录，数据库或存档槽不存在时返回 {@code null}。
     *
     * @param slot 已校验的非空槽名
     * @return 存档记录，槽或数据库不存在时返回 {@code null}
     * @throws IllegalArgumentException 槽名不合法时抛出
     * @throws SaveException 数据库损坏或读取失败时抛出
     */
    SaveRecord load(String slot) throws SaveException
    {
        if (!isValidSlot(slot)) {
            throw new IllegalArgumentException("invalid slot name: " + slot);
        }
        if (!Files.exists(databasePath)) {
            return null;
        }
        try (Connection connection = DriverManager.getConnection(jdbcUrl());
                PreparedStatement select = connection.prepareStatement(SELECT_SQL)) {
            select.setString(1, slot);
            try (ResultSet resultSet = select.executeQuery()) {
                if (!resultSet.next()) {
                    return null;
                }
                long formatVersionValue = readSqliteInteger(
                        resultSet, "format_version", "format_version_type");
                if (formatVersionValue < Integer.MIN_VALUE
                        || formatVersionValue > Integer.MAX_VALUE) {
                    throw new SaveException("corrupt save: format version is out of range");
                }
                int formatVersion = (int) formatVersionValue;
                String mapVersion = resultSet.getString("map_version");
                long detailValue = readSqliteInteger(resultSet, "detail_on", "detail_on_type");
                String progressJson = resultSet.getString("progress_json");
                if (mapVersion == null || mapVersion.trim().isEmpty()) {
                    throw new SaveException("corrupt save: map version is missing");
                }
                if (progressJson == null) {
                    throw new SaveException("corrupt save: progress data is missing");
                }
                if (detailValue != 0 && detailValue != 1) {
                    throw new SaveException("corrupt save: invalid detail setting");
                }
                return new SaveRecord(formatVersion, mapVersion, detailValue == 1, progressJson);
            }
        } catch (SQLException exception) {
            if (isMissingTable(exception)) {
                return null;
            }
            throw new SaveException(describe(exception), exception);
        }
    }

    /**
     * 列出全部存档槽名；数据库或存档表不存在时返回空列表且不创建数据库。
     *
     * @return 按槽名排序的槽名列表
     * @throws SaveException 数据库损坏或读取失败时抛出
     */
    List<String> listSlots() throws SaveException
    {
        if (!Files.exists(databasePath)) {
            return Collections.emptyList();
        }
        try (Connection connection = DriverManager.getConnection(jdbcUrl());
                PreparedStatement select = connection.prepareStatement(LIST_SQL);
                ResultSet resultSet = select.executeQuery()) {
            List<String> slots = new ArrayList<>();
            while (resultSet.next()) {
                slots.add(resultSet.getString("slot"));
            }
            return slots;
        } catch (SQLException exception) {
            if (isMissingTable(exception)) {
                return Collections.emptyList();
            }
            throw new SaveException(describe(exception), exception);
        }
    }

    /**
     * 构造当前数据库路径对应的 SQLite JDBC URL。
     *
     * @return SQLite JDBC 连接 URL
     */
    private String jdbcUrl()
    {
        return "jdbc:sqlite:" + databasePath.toAbsolutePath();
    }

    /**
     * 读取 SQLite 整数字段，要求类型为 integer 且能用 long 精确解析。
     *
     * @param resultSet 当前结果行
     * @param valueColumn 待读取的数值列名
     * @param typeColumn 对应 {@code typeof} 结果的列名
     * @return 精确解析出的 long 值
     * @throws SQLException 读取结果集失败时抛出
     * @throws SaveException 字段不是 SQLite 整数或无法解析时抛出
     */
    private static long readSqliteInteger(ResultSet resultSet, String valueColumn,
            String typeColumn) throws SQLException, SaveException
    {
        if (!"integer".equals(resultSet.getString(typeColumn))) {
            throw new SaveException("corrupt save: " + valueColumn + " must be an integer");
        }
        String rawValue = resultSet.getString(valueColumn);
        if (rawValue == null) {
            throw new SaveException("corrupt save: " + valueColumn + " is missing");
        }
        try {
            return Long.parseLong(rawValue);
        } catch (NumberFormatException exception) {
            throw new SaveException("corrupt save: " + valueColumn + " must be an integer");
        }
    }

    /**
     * 判断数据库异常是否表示缺少存档表。
     *
     * @param exception 数据库异常
     * @return 异常链信息包含缺少存档表说明时返回 {@code true}
     */
    private static boolean isMissingTable(SQLException exception)
    {
        Throwable current = exception;
        while (current != null) {
            String message = current.getMessage();
            if (message != null
                    && message.toLowerCase(Locale.ROOT).contains("no such table")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    /**
     * 提取非空的数据库错误说明。
     *
     * @param exception 数据库异常
     * @return 可直接拼接到反馈中的英文错误说明
     */
    private static String describe(SQLException exception)
    {
        String message = exception.getMessage();
        if (message == null || message.trim().isEmpty()) {
            return exception.getClass().getSimpleName();
        }
        return message;
    }

    /** 存储层读写失败或存档表结构损坏时抛出的受检异常。 */
    static final class SaveException extends Exception
    {
        /**
         * 创建带错误说明的存档异常。
         *
         * @param message 英文错误说明
         */
        SaveException(String message)
        {
            super(message);
        }

        /**
         * 创建带错误说明和原始原因的存档异常。
         *
         * @param message 英文错误说明
         * @param cause 原始异常
         */
        SaveException(String message, Throwable cause)
        {
            super(message, cause);
        }
    }

    /** 从数据库读取的一条存档记录。 */
    static final class SaveRecord
    {
        /** 存档格式版本。 */
        private final int formatVersion;
        /** 保存时的地图配置版本。 */
        private final String mapVersion;
        /** 保存时是否开启物品详细显示。 */
        private final boolean detailOn;
        /** 进度 JSON 文本。 */
        private final String progressJson;

        /**
         * 创建存档记录。
         *
         * @param formatVersion 存档格式版本
         * @param mapVersion 地图配置版本
         * @param detailOn 是否开启物品详细显示
         * @param progressJson 进度 JSON 文本
         */
        SaveRecord(int formatVersion, String mapVersion, boolean detailOn, String progressJson)
        {
            this.formatVersion = formatVersion;
            this.mapVersion = mapVersion;
            this.detailOn = detailOn;
            this.progressJson = progressJson;
        }

        /**
         * 读取存档格式版本。
         *
         * @return 存档格式版本
         */
        int getFormatVersion()
        {
            return formatVersion;
        }

        /**
         * 读取地图配置版本。
         *
         * @return 地图配置版本
         */
        String getMapVersion()
        {
            return mapVersion;
        }

        /**
         * 判断保存时是否开启物品详细显示。
         *
         * @return 开启时返回 {@code true}
         */
        boolean isDetailOn()
        {
            return detailOn;
        }

        /**
         * 读取进度 JSON 文本。
         *
         * @return 进度 JSON 文本
         */
        String getProgressJson()
        {
            return progressJson;
        }
    }
}
