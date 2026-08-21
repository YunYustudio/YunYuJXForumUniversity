package yunyu.jxforum.common.config;

import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;

/**
 * 审计字段自动填充。
 * <p>全链路时间统一为 BIGINT 毫秒时间戳（《ARCHITECTURE.md》7.2 全局规范）。
 */
@Component
public class TimestampMetaObjectHandler implements MetaObjectHandler {

    private static final String CREATED_AT = "createdAt";
    private static final String UPDATED_AT = "updatedAt";

    @Override
    public void insertFill(MetaObject metaObject) {
        long now = System.currentTimeMillis();
        this.strictInsertFill(metaObject, CREATED_AT, Long.class, now);
        this.strictInsertFill(metaObject, UPDATED_AT, Long.class, now);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, UPDATED_AT, Long.class, System.currentTimeMillis());
    }
}
