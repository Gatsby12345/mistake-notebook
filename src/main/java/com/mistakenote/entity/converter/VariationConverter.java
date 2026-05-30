package com.mistakenote.entity.converter;

import com.mistakenote.entity.domain.VariationDO;
import com.mistakenote.entity.domain.VariationTaskDO;
import com.mistakenote.entity.vo.VariationTaskVO;
import com.mistakenote.entity.vo.VariationVO;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 变式题转换器
 * <p>
 * 负责变式题相关实体与 VO 之间的转换
 *
 * @author mistake-note
 * @version 1.0.0
 */
@Component
public class VariationConverter {

    /**
     * 将 VariationTaskDO 转换为 VariationTaskVO
     *
     * @param task 任务实体
     * @return 任务 VO
     */
    public VariationTaskVO toTaskVO(VariationTaskDO task) {
        if (task == null) {
            return null;
        }
        VariationTaskVO vo = new VariationTaskVO();
        BeanUtils.copyProperties(task, vo);
        vo.setTaskId(task.getId());
        return vo;
    }

    /**
     * 将 VariationDO 转换为 VariationVO
     *
     * @param variation 变式题实体
     * @return 变式题 VO
     */
    public VariationVO toVO(VariationDO variation) {
        if (variation == null) {
            return null;
        }
        VariationVO vo = new VariationVO();
        BeanUtils.copyProperties(variation, vo);
        return vo;
    }

    /**
     * 批量转换 VariationDO 列表为 VariationVO 列表
     *
     * @param variations 变式题实体列表
     * @return 变式题 VO 列表
     */
    public List<VariationVO> toVOList(List<VariationDO> variations) {
        if (variations == null) {
            return List.of();
        }
        return variations.stream()
                .map(this::toVO)
                .toList();
    }
}
