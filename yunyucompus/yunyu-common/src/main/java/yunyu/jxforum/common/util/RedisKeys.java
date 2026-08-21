package yunyu.jxforum.common.util;

import yunyu.jxforum.common.constant.CommonConstants;

/**
 * Redis Key 生成器，集中收口避免各处手拼字符串（《ARCHITECTURE.md》7.3）。
 */
public final class RedisKeys {

    private RedisKeys() {
    }

    /** 首页信息流：feed:{campus}:{page} */
    public static String feed(Long campusId, long page) {
        return CommonConstants.CACHE_FEED + campusId + ":" + page;
    }

    /**
     * 信息流缓存版本号：feed:ver:{campus}。
     * <p>发帖/删帖后 INCR 该值即可让本校区所有分页缓存整体失效（旧 Key 自然 TTL 过期），
     * 避免用 {@code KEYS}/{@code SCAN} 扫前缀删 Key——那在生产上是禁忌。
     */
    public static String feedVersion(Long campusId) {
        return CommonConstants.CACHE_FEED + "ver:" + campusId;
    }

    /** 热榜：trending:{campus}:{limit} */
    public static String trending(Long campusId, int limit) {
        return CommonConstants.CACHE_TRENDING + campusId + ":" + limit;
    }

    /** 用户摘要：user:{id} */
    public static String user(Long userId) {
        return CommonConstants.CACHE_USER + userId;
    }

    /** 用户最近 24 小时浏览足迹：ZSET(member=postId, score=viewedAt)。 */
    public static String userViewHistory(Long userId) {
        return "view:h:" + userId;
    }

    /** 会话：session:{openid} */
    public static String session(String openId) {
        return CommonConstants.CACHE_SESSION + openId;
    }

    /** 分布式锁：lock:{biz}:{id} */
    public static String lock(String biz, Object id) {
        return CommonConstants.LOCK_PREFIX + biz + ":" + id;
    }

    /** 限流：rate:{scope}:{key} */
    public static String rate(String scope, String key) {
        return CommonConstants.RATE_PREFIX + scope + ":" + key;
    }

    /** 幂等：idem:{biz}:{key} */
    public static String idem(String biz, String key) {
        return CommonConstants.IDEM_PREFIX + biz + ":" + key;
    }
}
