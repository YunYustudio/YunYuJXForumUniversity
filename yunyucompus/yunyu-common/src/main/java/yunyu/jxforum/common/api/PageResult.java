package yunyu.jxforum.common.api;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 统一分页出参：{@code { list, total, hasMore }}（《ARCHITECTURE.md》8.4）。
 */
public class PageResult<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private List<T> list;
    private long total;
    private boolean hasMore;

    public PageResult() {
        this.list = Collections.emptyList();
    }

    public PageResult(List<T> list, long total, boolean hasMore) {
        this.list = list == null ? Collections.emptyList() : list;
        this.total = total;
        this.hasMore = hasMore;
    }

    public static <T> PageResult<T> of(List<T> list, long total, long page, long size) {
        boolean hasMore = size > 0 && page * size < total;
        return new PageResult<>(list, total, hasMore);
    }

    public static <T> PageResult<T> empty() {
        return new PageResult<>(Collections.emptyList(), 0L, false);
    }

    public List<T> getList() {
        return list;
    }

    public void setList(List<T> list) {
        this.list = list;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public boolean isHasMore() {
        return hasMore;
    }

    public void setHasMore(boolean hasMore) {
        this.hasMore = hasMore;
    }
}
