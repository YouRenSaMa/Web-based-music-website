package com.dao;

import java.util.List;
import java.util.Map;

/**
 * 歌曲分类选项查询。表名和列名在 Mapper 中写死，不接受请求参数。
 */
public interface CommonDao{
	List<String> getOption(Map<String, Object> params);
}
