package yunyu.jxforum.digital.qrconfig.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.Getter; import lombok.Setter;
@Getter @Setter @TableName("yunyu_compus_digital_qr_config")
public class QrConfig { @TableId(type=IdType.AUTO) private Long id; private String qrType,name; private Long schoolId,campusId; private String qrImageUrl,description; private Integer sort; private Boolean enabled; @TableField(fill=FieldFill.INSERT) private Long createdAt; @TableField(fill=FieldFill.INSERT_UPDATE) private Long updatedAt; private Long deletedAt; }
