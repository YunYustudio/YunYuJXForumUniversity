package yunyu.jxforum.digital.qrconfig.vo;
import lombok.*; @Getter @Setter @NoArgsConstructor @AllArgsConstructor public class QrConfigPublicVO { private boolean available; private String type,name,qrImageUrl,description; public static QrConfigPublicVO empty(String t){return new QrConfigPublicVO(false,t,null,null,null);} }
