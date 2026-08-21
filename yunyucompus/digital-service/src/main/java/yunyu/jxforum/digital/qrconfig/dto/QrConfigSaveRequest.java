package yunyu.jxforum.digital.qrconfig.dto;
import jakarta.validation.constraints.*; import lombok.Getter; import lombok.Setter;
@Getter @Setter public class QrConfigSaveRequest { @NotBlank @Size(max=32) private String qrType; @NotBlank @Size(max=64) private String name; private Long schoolId,campusId; @NotBlank @Size(max=512) private String qrImageUrl; @Size(max=256) private String description; @Min(0) @Max(9999) private Integer sort; private Boolean enabled; }
