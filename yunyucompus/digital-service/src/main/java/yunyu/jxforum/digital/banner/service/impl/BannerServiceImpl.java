package yunyu.jxforum.digital.banner.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.digital.banner.dto.BannerCreateRequest;
import yunyu.jxforum.digital.banner.dto.BannerUpdateRequest;
import yunyu.jxforum.digital.banner.entity.Banner;
import yunyu.jxforum.digital.banner.mapper.BannerMapper;
import yunyu.jxforum.digital.banner.service.BannerService;
import yunyu.jxforum.digital.banner.vo.BannerVO;

/**
 * 轮播图服务实现（用户端查询走 Redis 缓存，写操作失效缓存）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BannerServiceImpl implements BannerService {

    private static final String CACHE_KEY = "banner:list";
    private static final long CACHE_TTL = 300L;

    private final BannerMapper bannerMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public List<BannerVO> list() {
        try {
            String cached = stringRedisTemplate.opsForValue().get(CACHE_KEY);
            if (cached != null) {
                return objectMapper.readValue(cached, new TypeReference<>() {
                });
            }
        } catch (Exception e) {
            log.debug("[BANNER] 读缓存失败，走 DB cause={}", e.getMessage());
        }
        List<Banner> records = bannerMapper.selectList(Wrappers.<Banner>lambdaQuery()
                .eq(Banner::getEnabled, true)
                .orderByDesc(Banner::getSort)
                .orderByDesc(Banner::getCreatedAt));
        List<BannerVO> vos = records.stream().map(BannerVO::of).toList();
        try {
            stringRedisTemplate.opsForValue().set(CACHE_KEY, objectMapper.writeValueAsString(vos),
                    CACHE_TTL, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.debug("[BANNER] 写缓存失败（已忽略）cause={}", e.getMessage());
        }
        return vos;
    }

    @Override
    public PageResult<BannerVO> adminPage(int page, int size) {
        Page<Banner> p = bannerMapper.selectPage(Page.of(page, size),
                Wrappers.<Banner>lambdaQuery().orderByDesc(Banner::getSort).orderByDesc(Banner::getCreatedAt));
        return PageResult.of(p.getRecords().stream().map(BannerVO::of).toList(), p.getTotal(), page, size);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BannerVO create(BannerCreateRequest request) {
        long now = Instant.now().toEpochMilli();
        Banner b = new Banner();
        b.setTitle(request.getTitle());
        b.setImageUrl(request.getImageUrl());
        b.setLinkUrl(request.getLinkUrl());
        b.setLinkType(request.getLinkType() == null ? "none" : request.getLinkType());
        b.setSort(request.getSort() == null ? 0 : request.getSort());
        b.setEnabled(request.getEnabled() == null || request.getEnabled());
        b.setCreatedAt(now);
        b.setUpdatedAt(now);
        bannerMapper.insert(b);
        evictCache();
        return BannerVO.of(b);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BannerVO update(Long id, BannerUpdateRequest request) {
        Banner b = bannerMapper.selectById(id);
        if (b == null) {
            throw BizException.of(ResultCode.COMMON_NOT_FOUND);
        }
        b.setTitle(request.getTitle());
        b.setImageUrl(request.getImageUrl());
        b.setLinkUrl(request.getLinkUrl());
        b.setLinkType(request.getLinkType() == null ? "none" : request.getLinkType());
        b.setSort(request.getSort() == null ? 0 : request.getSort());
        b.setEnabled(request.getEnabled() == null || request.getEnabled());
        b.setUpdatedAt(Instant.now().toEpochMilli());
        bannerMapper.updateById(b);
        evictCache();
        return BannerVO.of(b);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long id) {
        Banner b = bannerMapper.selectById(id);
        if (b == null) {
            throw BizException.of(ResultCode.COMMON_NOT_FOUND);
        }
        b.setDeletedAt(Instant.now().toEpochMilli());
        b.setUpdatedAt(Instant.now().toEpochMilli());
        bannerMapper.updateById(b);
        evictCache();
    }

    private void evictCache() {
        try {
            stringRedisTemplate.delete(CACHE_KEY);
        } catch (Exception e) {
            log.debug("[BANNER] 失效缓存失败（已忽略）cause={}", e.getMessage());
        }
    }
}