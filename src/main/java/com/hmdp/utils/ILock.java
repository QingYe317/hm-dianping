package com.hmdp.utils;

public interface ILock {

    /**
     * 尝试获取锁
     * @param timeoutSec 锁自动释放时间（秒），防止死锁
     * @return true 抢到了；false 没抢到
     */
    boolean tryLock(long timeoutSec);

    /** 释放锁 */
    void unlock();
}