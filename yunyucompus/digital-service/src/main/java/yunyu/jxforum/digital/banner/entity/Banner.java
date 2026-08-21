package yunyu.jxforum.digital.banner.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 首页运营轮播图（实例级配置，无租户维度）。
 * <p>仅承载内容向素材：校园活动、公告、信息导流；无运营内容时首页整层隐藏。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_banner")
public class Banner {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 轮播标题。 */
    private String title;
    /** 轮播图地址。 */
    private String imageUrl;
    /** 点击跳转链接（可选）。 */
    private String linkUrl;
    /** 跳转类型：none无跳转/page小程序页面/post帖子详情/external外链。 */
    private String linkType;
    /** 排序，越大越靠前。 */
    private Integer sort;
    /** 是否启用：1启用/0停用，仅启用项进 C 端轮播。 */
    private Boolean enabled;
    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;
    private Long deletedAt;
}