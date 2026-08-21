package yunyu.jxforum.digital.guide.vo;

import lombok.Data;

import yunyu.jxforum.digital.guide.entity.CampusGuide;

/**
 * 校园指南视图。
 */
@Data
public class CampusGuideVO {

    private Long id;
    private Long schoolId;
    private Long campusId;
    private String moduleKey;
    private String title;
    private String summary;
    private String content;
    private String coverUrl;
    private String images;
    private String source;
    private String status;
    private Integer sort;

    public static CampusGuideVO of(CampusGuide g) {
        if (g == null) {
            return null;
        }
        CampusGuideVO vo = new CampusGuideVO();
        vo.setId(g.getId());
        vo.setSchoolId(g.getSchoolId());
        vo.setCampusId(g.getCampusId());
        vo.setModuleKey(g.getModuleKey());
        vo.setTitle(g.getTitle());
        vo.setSummary(g.getSummary());
        vo.setContent(g.getContent());
        vo.setCoverUrl(g.getCoverUrl());
        vo.setImages(g.getImages());
        vo.setSource(g.getSource());
        vo.setStatus(g.getStatus());
        vo.setSort(g.getSort());
        return vo;
    }
}
