package com.hmdp;

import com.hmdp.dto.UserDTO;
import com.hmdp.entity.Shop;
import com.hmdp.service.IVoucherOrderService;
import com.hmdp.service.impl.ShopServiceImpl;
import com.hmdp.utils.RedisIdWorker;
import com.hmdp.utils.UserHolder;
import org.junit.jupiter.api.Test;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static com.hmdp.utils.RedisConstants.SHOP_GEO_KEY;

@SpringBootTest
class HmDianPingApplicationTests {

    @Resource
    private ShopServiceImpl shopService;
    @Resource
    private RedisIdWorker redisIdWorker;
    @Resource
    private IVoucherOrderService voucherOrderService;
    @Resource
    private RedissonClient redissonClient;
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    private ExecutorService es = Executors.newFixedThreadPool(500);

    @Test
    void testSaveShop() {
        // 把 id=1 的店铺写入缓存，逻辑过期时间 10 秒（方便观察）
        //shopService.saveShop2Redis(1L, 10L);
    }

    @Test
    void testIdWorker() throws InterruptedException {
        // 300 个任务，每个生成 100 个 ID，共 3 万个
        CountDownLatch latch = new CountDownLatch(300);

        Runnable task = () -> {
            for (int i = 0; i < 100; i++) {
                long id = redisIdWorker.nextId("order");
                System.out.println("id = " + id);
            }
            latch.countDown();
        };

        long begin = System.currentTimeMillis();
        for (int i = 0; i < 300; i++) {
            es.submit(task);
        }
        latch.await();      // 等 300 个任务全跑完
        long end = System.currentTimeMillis();
        System.out.println("time = " + (end - begin));
    }


    @Test
    void testConcurrentSeckill() throws InterruptedException {
        int threadCount = 200;
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch start = new CountDownLatch(1);   // 发令枪
        CountDownLatch done = new CountDownLatch(threadCount);

        for (int i = 0; i < threadCount; i++) {
            pool.submit(() -> {
                try {
                    // 【关键】每个线程都要自己往 ThreadLocal 里放用户，否则 NPE
                    UserDTO user = new UserDTO();
                    user.setId(1L);
                    UserHolder.saveUser(user);

                    start.await();                           // 一起等发令枪
                    voucherOrderService.seckillVoucher(10L); // 同时抢
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    done.countDown();
                }
            });
        }

        start.countDown();    // 放行
        done.await();         // 等 200 个都跑完
        pool.shutdown();
    }

    @Test
    void testRedisson() throws Exception {
        // 1.获取锁（可重入），给锁起个名
        RLock lock = redissonClient.getLock("anyLock");
        // 2.尝试获取锁：最多等 1 秒，锁 10 秒后自动释放
        boolean isLock = lock.tryLock(1, 10, TimeUnit.SECONDS);
        if (isLock) {
            try {
                System.out.println("执行业务");
            } finally {
                lock.unlock();
            }
        }
    }

    @Test
    void loadShopData() {
        // 1.查出所有店铺
        List<Shop> list = shopService.list();
        // 2.按 typeId 分组：{1: [店铺1, 店铺2], 2: [...]}
        Map<Long, List<Shop>> map = list.stream().collect(Collectors.groupingBy(Shop::getTypeId));

        // 3.逐组写入
        for (Map.Entry<Long, List<Shop>> entry : map.entrySet()) {
            Long typeId = entry.getKey();
            String key = SHOP_GEO_KEY + typeId;
            List<Shop> shops = entry.getValue();

            // 3.1 批量组装（一次 GEOADD 传多个成员，比循环单条快几十倍）
            List<RedisGeoCommands.GeoLocation<String>> locations = new ArrayList<>(shops.size());
            for (Shop shop : shops) {
                locations.add(new RedisGeoCommands.GeoLocation<>(
                        shop.getId().toString(),                    // member = 店铺 id
                        new Point(shop.getX(), shop.getY())         // 经纬度
                ));
            }
            // 3.2 一次性写入
            stringRedisTemplate.opsForGeo().add(key, locations);
        }
    }

    @Test
    void testHyperLogLog() {
        String[] values = new String[1000];
        int j = 0;
        // 插入 100 万个不同的值
        for (int i = 0; i < 1000000; i++) {
            j = i % 1000;
            values[j] = "user_" + i;
            if (j == 999) {
                // 每攒够 1000 个批量发一次（减少网络往返）
                stringRedisTemplate.opsForHyperLogLog().add("hl2", values);
            }
        }
        // 统计
        Long count = stringRedisTemplate.opsForHyperLogLog().size("hl2");
        System.out.println("count = " + count);   // 大概是 997593 左右，误差 < 0.81%
    }

    @Test
    void testHyperLogLogMemory() {
        // 看内存占用
        // redis-cli MEMORY USAGE hl2  → 约 12KB
    }

}
