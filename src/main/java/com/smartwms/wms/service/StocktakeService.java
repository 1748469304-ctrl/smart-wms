package com.smartwms.wms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.smartwms.wms.dto.StocktakeCountDTO;
import com.smartwms.wms.dto.StocktakeCreateDTO;
import com.smartwms.wms.dto.StocktakeQueryDTO;
import com.smartwms.wms.entity.WmsStocktake;
import com.smartwms.wms.vo.StocktakeVO;

/**
 * 盘点单服务
 */
public interface StocktakeService {

    IPage<WmsStocktake> pageQuery(StocktakeQueryDTO q);

    StocktakeVO getDetail(Long id);

    /** 新建盘点单：快照账面数 */
    Long createStocktake(StocktakeCreateDTO dto);

    /** 录入实盘数（待盘点状态） */
    void recordCount(Long id, StocktakeCountDTO dto);

    /** 提交审核（待盘点 -> 已盘点待审核） */
    void submit(Long id);

    /** 审核通过：按差异调整库存并写流水（已盘点待审核 -> 已审核） */
    void audit(Long id);

    /** 取消（待盘点/已盘点待审核 -> 已取消） */
    void cancel(Long id);
}
