-- ===== 1. 参数 =====
-- ARGV[1] 优惠券 id
-- ARGV[2] 用户 id
-- ARGV[3] 订单 id
local voucherId = ARGV[1]
local userId = ARGV[2]
local orderId = ARGV[3]

-- ===== 2. key =====
local stockKey = 'seckill:stock:' .. voucherId
local orderKey = 'seckill:order:' .. voucherId

-- ===== 3. 业务 =====
-- 3.1 库存不足 → 返回 1
if (tonumber(redis.call('get', stockKey)) <= 0) then
    return 1
end

-- 3.2 已经买过 → 返回 2
if (redis.call('sismember', orderKey, userId) == 1) then
    return 2
end

-- 3.3 有资格：扣库存、记录用户
redis.call('incrby', stockKey, -1)
redis.call('sadd', orderKey, userId)

-- 3.4 发送消息到队列，交给后台线程下单
-- XADD stream.orders * userId 10 voucherId 5 id 123456789
redis.call('xadd', 'stream.orders', '*', 'userId', userId, 'voucherId', voucherId, 'id', orderId)
return 0