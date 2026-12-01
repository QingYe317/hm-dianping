-- KEYS[1]：锁的 key
-- ARGV[1]：当前线程的标识
-- 判断锁里的标识和当前线程标识是否一致
if (redis.call('get', KEYS[1]) == ARGV[1]) then
    -- 一致，删除锁
    return redis.call('del', KEYS[1])
end
-- 不一致，什么都不做
return 0