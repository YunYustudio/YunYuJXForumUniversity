package yunyu.jxforum.digital.checkin.service.impl;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.digital.checkin.entity.UserCheckin;
import yunyu.jxforum.digital.checkin.mapper.UserCheckinMapper;
import yunyu.jxforum.digital.checkin.service.CheckinService;
import yunyu.jxforum.digital.checkin.vo.CheckinStatusVO;
import yunyu.jxforum.digital.checkin.vo.UserCheckinVO;
import yunyu.jxforum.digital.points.service.PointsService;

/**
 * 签到服务实现（streak 按昨日是否签到递推）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CheckinServiceImpl implements CheckinService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final UserCheckinMapper checkinMapper;
    private final PointsService pointsService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserCheckinVO checkin(Long userId) {
        String today = LocalDate.now(ZONE).format(FMT);
        UserCheckin existing = checkinMapper.selectOne(Wrappers.<UserCheckin>lambdaQuery()
                .eq(UserCheckin::getUserId, userId)
                .eq(UserCheckin::getCheckinDate, today));
        if (existing != null) {
            return UserCheckinVO.of(existing);
        }
        // 连续天数：昨日存在则 +1，否则重置为 1
        String yesterday = LocalDate.now(ZONE).minusDays(1).format(FMT);
        UserCheckin y = checkinMapper.selectOne(Wrappers.<UserCheckin>lambdaQuery()
                .eq(UserCheckin::getUserId, userId)
                .eq(UserCheckin::getCheckinDate, yesterday));
        int streak = (y != null && y.getStreakDays() != null ? y.getStreakDays() : 0) + 1;

        UserCheckin record = new UserCheckin();
        record.setUserId(userId);
        record.setCheckinDate(today);
        record.setStreakDays(streak);
        record.setCreatedAt(Instant.now().toEpochMilli());
        try {
            checkinMapper.insert(record);
        } catch (DuplicateKeyException e) {
            // 并发同日重复签到：返回已有记录，不重复发奖
            UserCheckin dup = checkinMapper.selectOne(Wrappers.<UserCheckin>lambdaQuery()
                    .eq(UserCheckin::getUserId, userId)
                    .eq(UserCheckin::getCheckinDate, today));
            return UserCheckinVO.of(dup);
        }
        // 签到奖励积分（同步入账，与签到同一事务）
        int reward = rewardOf(streak);
        pointsService.earn(userId, reward, "checkin", "checkin:" + today, "每日签到奖励+" + reward);
        log.info("[CHECKIN] userId={} date={} streak={} reward={}", userId, today, streak, reward);
        return UserCheckinVO.of(record);
    }

    @Override
    public CheckinStatusVO status(Long userId) {
        CheckinStatusVO vo = new CheckinStatusVO();
        String today = LocalDate.now(ZONE).format(FMT);
        UserCheckin latest = checkinMapper.selectOne(Wrappers.<UserCheckin>lambdaQuery()
                .eq(UserCheckin::getUserId, userId)
                .orderByDesc(UserCheckin::getCheckinDate)
                .last("LIMIT 1"));
        int streak = 0;
        if (latest != null) {
            String yesterday = LocalDate.now(ZONE).minusDays(1).format(FMT);
            if (latest.getCheckinDate().equals(today) || latest.getCheckinDate().equals(yesterday)) {
                streak = latest.getStreakDays() == null ? 0 : latest.getStreakDays();
            }
        }
        vo.setStreakDays(streak);

        String monthPrefix = today.substring(0, 7); // yyyy-MM
        long monthTotal = checkinMapper.selectCount(Wrappers.<UserCheckin>lambdaQuery()
                .eq(UserCheckin::getUserId, userId)
                .likeRight(UserCheckin::getCheckinDate, monthPrefix));
        vo.setMonthTotal((int) monthTotal);
        List<UserCheckin> list = checkinMapper.selectList(Wrappers.<UserCheckin>lambdaQuery()
                .eq(UserCheckin::getUserId, userId)
                .likeRight(UserCheckin::getCheckinDate, monthPrefix)
                .select(UserCheckin::getCheckinDate)
                .orderByAsc(UserCheckin::getCheckinDate));
        vo.setCheckedDates(list.stream().map(UserCheckin::getCheckinDate).toList());
        return vo;
    }

    /** 连续签到奖励：基础 5 分，每多连续 1 天 +1，封顶 +10（即 5~15）。 */
    private int rewardOf(int streak) {
        return 5 + Math.min(Math.max(streak - 1, 0), 10);
    }
}
