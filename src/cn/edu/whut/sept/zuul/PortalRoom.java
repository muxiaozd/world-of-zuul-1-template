package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 传送房间，进入时从固定候选集合中随机选择一个普通房间作为实际落点。
 */
public class PortalRoom extends Room
{
    /** 传送目的地的保护性副本，不可修改。 */
    private final List<Room> destinations;
    /** 用于选择传送目的地的随机源。 */
    private final Random random;

    /**
     * 创建传送房间并复制候选目的地集合。
     *
     * @param description 传送房间的位置描述
     * @param destinations 非空且不含空元素的目的地集合
     * @param random 用于随机选择目的地的非空随机源
     * @throws IllegalArgumentException 目的地集合为空、含空元素或随机源为空时抛出
     */
    public PortalRoom(String description, Collection<Room> destinations, Random random)
    {
        super(description);
        if (destinations == null || destinations.isEmpty()) {
            throw new IllegalArgumentException("destinations must not be empty");
        }
        List<Room> copy = new ArrayList<>(destinations);
        if (copy.contains(null)) {
            throw new IllegalArgumentException("destinations must not contain null");
        }
        if (random == null) {
            throw new IllegalArgumentException("random must not be null");
        }
        this.destinations = Collections.unmodifiableList(copy);
        this.random = random;
    }

    /**
     * 从候选目的地中随机选出一个落点，每次调用都重新抽取且不连锁传送。
     *
     * @return 本次传送实际抵达的候选房间
     */
    @Override
    public Room resolveArrival()
    {
        return destinations.get(random.nextInt(destinations.size()));
    }
}
