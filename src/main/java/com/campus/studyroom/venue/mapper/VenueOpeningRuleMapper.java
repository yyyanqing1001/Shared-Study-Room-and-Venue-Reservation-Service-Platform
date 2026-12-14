package com.campus.studyroom.venue.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.studyroom.venue.entity.VenueOpeningRule;
import org.apache.ibatis.annotations.Mapper;

/**
 * 场地开放规则数据访问（A同学负责）。
 */
@Mapper
public interface VenueOpeningRuleMapper extends BaseMapper<VenueOpeningRule> {
}
