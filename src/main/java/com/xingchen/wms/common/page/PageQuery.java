package com.xingchen.wms.common.page;

import lombok.Data;

@Data
public class PageQuery {

    /** 单页最大条数，防止恶意大分页拖库 */
    public static final int MAX_PAGE_SIZE = 100;

    private Integer pageNum = 1;

    private Integer pageSize = 10;

    public Integer getPageNum() {
        return (pageNum == null || pageNum < 1) ? 1 : pageNum;
    }

    public Integer getPageSize() {
        if (pageSize == null || pageSize < 1) {
            return 10;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }
}
