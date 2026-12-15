package cn.edu.whut.sept.zuul;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 玩家背包，按唯一标识保存物品并限制总重量，默认负重上限为 5。
 */
public class Inventory
{
    /** 默认负重上限。 */
    public static final long DEFAULT_WEIGHT_LIMIT = 5L;
    /** 魔法饼干的物品标识。 */
    public static final String MAGIC_COOKIE_ID = "cookie";

    /** 物品标识到物品的映射，保留放入顺序且标识不可重复。 */
    private final Map<String, Item> items;
    /** 背包允许承载的最大总重量，食用魔法饼干后可永久增加，使用 long 避免重量求和溢出。 */
    private long weightLimit;

    /** 创建负重上限为默认值 5 的空背包。 */
    public Inventory()
    {
        this(DEFAULT_WEIGHT_LIMIT);
    }

    /**
     * 创建指定负重上限的空背包。
     *
     * @param weightLimit 正整数负重上限
     * @throws IllegalArgumentException 负重上限非正时抛出
     */
    public Inventory(long weightLimit)
    {
        if (weightLimit <= 0) {
            throw new IllegalArgumentException("weightLimit must be positive");
        }
        this.weightLimit = weightLimit;
        this.items = new LinkedHashMap<>();
    }

    /**
     * 读取背包负重上限。
     *
     * @return 正整数负重上限
     */
    public long getWeightLimit()
    {
        return weightLimit;
    }

    /**
     * 计算背包当前物品的总重量。
     *
     * @return 以 long 表示的总重量，空背包为 0
     */
    public long getTotalWeight()
    {
        return Item.totalWeight(items.values());
    }

    /**
     * 按标识判断背包中是否已有物品。
     *
     * @param id 物品标识
     * @return 已存在该标识时返回 {@code true}
     */
    public boolean contains(String id)
    {
        return items.containsKey(id);
    }

    /**
     * 按标识查询背包内的物品。
     *
     * @param id 物品标识
     * @return 对应物品，不存在时返回 {@code null}
     */
    public Item getItem(String id)
    {
        return items.get(id);
    }

    /**
     * 判断物品能否放入背包，要求物品非空、标识不重复且总重量不超过上限。
     *
     * @param item 待检查的物品，可为 {@code null}
     * @return 可以放入时返回 {@code true}
     */
    public boolean canAdd(Item item)
    {
        if (item == null || items.containsKey(item.getId())) {
            return false;
        }
        return fits(item);
    }

    /**
     * 向背包放入一件物品，保持对象身份；刚好达到上限时允许放入。
     *
     * @param item 要放入的物品
     * @throws IllegalArgumentException 物品为空、标识已存在或超出负重上限时抛出
     */
    public void addItem(Item item)
    {
        if (item == null) {
            throw new IllegalArgumentException("item must not be null");
        }
        if (items.containsKey(item.getId())) {
            throw new IllegalArgumentException("item id already exists: " + item.getId());
        }
        if (!fits(item)) {
            throw new IllegalArgumentException("item exceeds weight limit: " + item.getId());
        }
        items.put(item.getId(), item);
    }

    /**
     * 判断物品重量是否能被当前剩余容量容纳，避免加法溢出。
     *
     * @param item 非空物品
     * @return 放入后总重量不超过上限时返回 {@code true}
     */
    private boolean fits(Item item)
    {
        return item.getWeight() <= weightLimit - getTotalWeight();
    }

    /**
     * 按标识移出背包内的物品。
     *
     * @param id 物品标识
     * @return 被移出的物品，不存在时返回 {@code null}
     */
    public Item removeItem(String id)
    {
        return items.remove(id);
    }

    /**
     * 尝试食用背包中的魔法饼干。只有背包内存在饼干且增加容量不会溢出时，
     * 才移除饼干并永久增加 2 点负重上限；任何失败都不消耗物品也不修改上限。
     *
     * @return 成功移除饼干并增加容量时返回 {@code true}，否则返回 {@code false}
     */
    public boolean eatMagicCookie()
    {
        if (!items.containsKey(MAGIC_COOKIE_ID)) {
            return false;
        }
        if (weightLimit > Long.MAX_VALUE - 2L) {
            return false;
        }
        items.remove(MAGIC_COOKIE_ID);
        weightLimit += 2L;
        return true;
    }

    /**
     * 获取背包内物品的只读视图。
     *
     * @return 标识到物品的不可修改映射
     */
    public Map<String, Item> getItems()
    {
        return Collections.unmodifiableMap(items);
    }
}
