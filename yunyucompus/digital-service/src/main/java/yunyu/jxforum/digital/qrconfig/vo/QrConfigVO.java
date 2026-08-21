package yunyu.jxforum.digital.qrconfig.vo;
import lombok.*; import yunyu.jxforum.digital.qrconfig.entity.QrConfig;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor public class QrConfigVO { private Long id; private String qrType,name; private Long schoolId,campusId; private String qrImageUrl,description; private Integer sort; private Boolean enabled; public static QrConfigVO of(QrConfig q){return new QrConfigVO(q.getId(),q.getQrType(),q.getName(),q.getSchoolId(),q.getCampusId(),q.getQrImageUrl(),q.getDescription(),q.getSort(),q.getEnabled());} }
