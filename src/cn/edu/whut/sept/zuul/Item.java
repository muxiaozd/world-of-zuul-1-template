package cn.edu.whut.sept.zuul;

import java.util.Collection;

/**
 * 不可变物品，保存小写单词标识、描述和正整数重量。
 */
public final class Item
{
    /** 小写单词形式的物品标识。 */
    private final String id;
    /** 物品的文字描述。 */
    private final String description;
    /** 物品的正整数重量。 */
    private final int weight;

    /**
     * 创建不可变物品。
     *
     * @param id 仅由小写英文字母组成的非空标识
     * @param description 非空的物品描述
     * @param weight 正整数重量
     * @throws IllegalArgumentException 标识、描述或重量不合法时抛出
     */
    public Item(String id, String description, int weight)
    {
        if (!isLowerWord(id)) {
            throw new IllegalArgumentException("id must be a non-empty lowercase word");
        }
        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("description must not be blank");
        }
        if (weight <= 0) {
            throw new IllegalArgumentException("weight must be positive");
        }
        this.id = id;
        this.description = description;
        this.weight = weight;
    }

    /**
     * 判断文本是否为非空的小写英文字母单词。
     *
     * @param text 待检查的文本
     * @return 非空且仅含小写英文字母时返回 {@code true}
     */
    private static boolean isLowerWord(String text)
    {
        if (text == null || text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch < 'a' || ch > 'z') {
                return false;
            }
        }
        return true;
    }

    /**
     * 读取物品标识。
     *
     * @return 小写单词标识
     */
    public String getId()
    {
        return id;
    }

    /**
     * 读取物品描述。
     *
     * @return 物品的文字描述
     */
    public String getDescription()
    {
        return description;
    }

    /**
     * 读取物品重量。
     *
     * @return 正整数重量
     */
    public int getWeight()
    {
        return weight;
    }

    /**
     * 生成包含标识、描述和重量的物品明细文本。
     *
     * @return 形如 {@code id - description (weight N)} 的文本
     */
    public String getDetails()
    {
        return id + " - " + description + " (weight " + weight + ")";
    }

    /**
     * 计算物品集合的总重量，使用 long 避免求和溢出。
     *
     * @param items 待求和的物品集合
     * @return 以 long 表示的总重量，空集合为 0
     * @throws IllegalArgumentException 集合为空引用时抛出
     */
    public static long totalWeight(Collection<Item> items)
    {
        if (items == null) {
            throw new IllegalArgumentException("items must not be null");
        }
        long total = 0;
        for (Item item : items) {
            total += item.getWeight();
        }
        return total;
    }
}
