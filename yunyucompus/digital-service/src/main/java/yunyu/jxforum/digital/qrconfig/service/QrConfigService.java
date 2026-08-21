package yunyu.jxforum.digital.qrconfig.service;
import yunyu.jxforum.common.api.PageResult; import yunyu.jxforum.digital.qrconfig.dto.QrConfigSaveRequest; import yunyu.jxforum.digital.qrconfig.vo.*;
public interface QrConfigService { QrConfigPublicVO query(String type,Long schoolId,Long campusId); PageResult<QrConfigVO> page(int page,int size,String type,Long schoolId,Long campusId); QrConfigVO save(QrConfigSaveRequest r,Long id); void toggle(Long id,boolean enabled); void remove(Long id); }
