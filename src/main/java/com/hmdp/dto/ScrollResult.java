package com.hmdp.dto;

import lombok.Data;

import java.util.List;

@Data
public class ScrollResult {
    private List<?> list;     // 本页数据
    private Long minTime;     // 本页最小时间戳，下次的 max
    private Integer offset;   // 下次的 offset
}
