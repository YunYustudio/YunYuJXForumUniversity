package yunyu.jxforum.digital.guide.service.impl;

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
import yunyu.jxforum.digital.guide.dto.CampusGuideCreateRequest;
import yunyu.jxforum.digital.guide.dto.CampusGuideUpdateRequest;
import yunyu.jxforum.digital.guide.entity.CampusGuide;
import yunyu.jxforum.digital.guide.mapper.CampusGuideMapper;
import yunyu.jxforum.digital.guide.service.CampusGuideService;
import yunyu.jxforum.digital.guide.vo.CampusGuideVO;

/**
 * 校园指南服务实现（用户端查询走 Redis 模块缓存，写操作失效缓存）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CampusGuideServiceImpl implements CampusGuideService {

    private static final String CACHE_PREFIX = "guide:";
    private static final long CACHE_TTL = 300L;

    private final CampusGuideMapper guideMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public PageResult<CampusGuideVO> list(Long schoolId, Long campusId, String moduleKey, int page, int size) {
        String cacheKey = cacheKey(schoolId, campusId, moduleKey);
        try {
            String cached = stringRedisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                List<CampusGuideVO> list = objectMapper.readValue(cached,
                        new TypeReference<>() {
                        });
                return PageResult.of(list, list.size(), 1, list.size());
            }
        } catch (Exception e) {
            log.debug("[GUIDE] 读缓存失败，走 DB cause={}", e.getMessage());
        }
        List<CampusGuide> records = guideMapper.selectList(Wrappers.<CampusGuide>lambdaQuery()
                .eq(CampusGuide::getSchoolId, schoolId)
                .eq(campusId != null, CampusGuide::getCampusId, campusId)
                .eq(moduleKey != null && !moduleKey.isBlank(), CampusGuide::getModuleKey, moduleKey)
                .eq(CampusGuide::getStatus, "published")
                .orderByDesc(CampusGuide::getSort)
                .orderByDesc(CampusGuide::getCreatedAt));
        List<CampusGuideVO> vos = records.stream().map(CampusGuideVO::of).toList();
        try {
            stringRedisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(vos),
                    CACHE_TTL, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.debug("[GUIDE] 写缓存失败（已忽略）cause={}", e.getMessage());
        }
        return PageResult.of(vos, vos.size(), 1, vos.size());
    }

    @Override
    public CampusGuideVO detail(Long id) {
        CampusGuide g = guideMapper.selectById(id);
        if (g == null) {
            throw BizException.of(ResultCode.COMMON_NOT_FOUND);
        }
        return CampusGuideVO.of(g);
    }

    @Override
    public PageResult<CampusGuideVO> adminPage(int page, int size) {
        Page<CampusGuide> p = guideMapper.selectPage(Page.of(page, size),
                Wrappers.<CampusGuide>lambdaQuery().orderByDesc(CampusGuide::getSort).orderByDesc(CampusGuide::getCreatedAt));
        return PageResult.of(p.getRecords().stream().map(CampusGuideVO::of).toList(), p.getTotal(), page, size);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CampusGuideVO create(CampusGuideCreateRequest request) {
        long now = Instant.now().toEpochMilli();
        CampusGuide g = new CampusGuide();
        g.setSchoolId(request.getSchoolId());
        g.setCampusId(request.getCampusId());
        g.setModuleKey(request.getModuleKey());
        g.setTitle(request.getTitle());
        g.setSummary(request.getSummary());
        g.setContent(request.getContent());
        g.setCoverUrl(request.getCoverUrl());
        g.setImages(request.getImages());
        g.setSource(request.getSource());
        g.setSort(request.getSort() == null ? 0 : request.getSort());
        g.setStatus(request.getStatus() == null ? "published" : request.getStatus());
        g.setCreatedAt(now);
        g.setUpdatedAt(now);
        guideMapper.insert(g);
        evictCache(request.getSchoolId(), request.getCampusId(), request.getModuleKey());
        return CampusGuideVO.of(g);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CampusGuideVO update(Long id, CampusGuideUpdateRequest request) {
        CampusGuide g = guideMapper.selectById(id);
        if (g == null) {
            throw BizException.of(ResultCode.COMMON_NOT_FOUND);
        }
        if (request.getSchoolId() != null) {
            g.setSchoolId(request.getSchoolId());
        }
        if (request.getCampusId() != null) {
            g.setCampusId(request.getCampusId());
        }
        if (request.getModuleKey() != null) {
            g.setModuleKey(request.getModuleKey());
        }
        if (request.getTitle() != null) {
            g.setTitle(request.getTitle());
        }
        if (request.getSummary() != null) {
            g.setSummary(request.getSummary());
        }
        if (request.getContent() != null) {
            g.setContent(request.getContent());
        }
        if (request.getCoverUrl() != null) {
            g.setCoverUrl(request.getCoverUrl());
        }
        if (request.getImages() != null) {
            g.setImages(request.getImages());
        }
        if (request.getSource() != null) {
            g.setSource(request.getSource());
        }
        if (request.getSort() != null) {
            g.setSort(request.getSort());
        }
        if (request.getStatus() != null) {
            g.setStatus(request.getStatus());
        }
        g.setUpdatedAt(Instant.now().toEpochMilli());
        guideMapper.updateById(g);
        evictCache(g.getSchoolId(), g.getCampusId(), g.getModuleKey());
        return CampusGuideVO.of(g);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long id) {
        CampusGuide g = guideMapper.selectById(id);
        if (g == null) {
            throw BizException.of(ResultCode.COMMON_NOT_FOUND);
        }
        g.setDeletedAt(Instant.now().toEpochMilli());
        g.setUpdatedAt(Instant.now().toEpochMilli());
        guideMapper.updateById(g);
        evictCache(g.getSchoolId(), g.getCampusId(), g.getModuleKey());
    }

    private String cacheKey(Long schoolId, Long campusId, String moduleKey) {
        return CACHE_PREFIX + schoolId + ":" + (campusId == null ? "*" : campusId) + ":" + (moduleKey == null ? "*" : moduleKey);
    }

    private void evictCache(Long schoolId, Long campusId, String moduleKey) {
        try {
            stringRedisTemplate.delete(cacheKey(schoolId, campusId, moduleKey));
        } catch (Exception e) {
            log.debug("[GUIDE] 失效缓存失败（已忽略）cause={}", e.getMessage());
        }
    }
}
