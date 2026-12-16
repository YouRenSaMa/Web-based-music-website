
package com.controller;


import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.annotation.IgnoreAuth;
import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.entity.ConfigEntity;
import com.service.ConfigService;
import com.utils.PageUtils;
import com.utils.R;

/**
 * 系统配置。未登录接口只返回轮播图片配置，完整配置仅管理员可访问。
 */
@RequestMapping("config")
@RestController
public class ConfigController{
	
	@Autowired
	private ConfigService configService;

	private boolean isAdmin(HttpServletRequest request) {
		return "users".equals(request.getSession().getAttribute("tableName"));
	}

	private boolean isPublicPicture(ConfigEntity config) {
		return config != null && config.getName() != null
				&& config.getName().matches("(?i)picture[0-9]*");
	}

	private int positiveInt(Object value, int fallback, int maximum) {
		try {
			int parsed = Integer.parseInt(String.valueOf(value));
			return Math.max(1, Math.min(parsed, maximum));
		} catch (Exception e) {
			return fallback;
		}
	}

	/**
     * 列表
     */
    @RequestMapping("/page")
    public R page(@RequestParam Map<String, Object> params,ConfigEntity config, HttpServletRequest request){
        if(!isAdmin(request)) { return R.error(403, "只有管理员可以访问"); }
    	PageUtils page = configService.queryPage(params);
        return R.ok().put("data", page);
    }
    
	/**
     * 前台轮播图列表。不能返回配置表中的 API 密钥等其他配置。
     */
    @IgnoreAuth
    @RequestMapping("/list")
    public R list(@RequestParam Map<String, Object> params,ConfigEntity config){
        List<ConfigEntity> candidates = configService.selectList(
        		new EntityWrapper<ConfigEntity>().like("name", "picture"));
        List<ConfigEntity> pictures = new ArrayList<ConfigEntity>();
        for(ConfigEntity item : candidates) {
        	if(isPublicPicture(item)) {
        		pictures.add(item);
        	}
        }
        int page = positiveInt(params.get("page"), 1, 100000);
        int limit = positiveInt(params.get("limit"), 5, 100);
        int from = Math.min((page - 1) * limit, pictures.size());
        int to = Math.min(from + limit, pictures.size());
        PageUtils pageUtils = new PageUtils(pictures.subList(from, to), pictures.size(), limit, page);
        return R.ok().put("data", pageUtils);
    }

    /**
     * 信息
     */
    @RequestMapping("/info/{id}")
    public R info(@PathVariable("id") String id, HttpServletRequest request){
        if(!isAdmin(request)) { return R.error(403, "只有管理员可以访问"); }
        ConfigEntity config = configService.selectById(id);
        return R.ok().put("data", config);
    }
    
    /**
     * 前台详情只允许轮播图片配置。
     */
    @IgnoreAuth
    @RequestMapping("/detail/{id}")
    public R detail(@PathVariable("id") String id){
        ConfigEntity config = configService.selectById(id);
        if(!isPublicPicture(config)) {
        	return R.error(403, "该配置不可公开访问");
        }
        return R.ok().put("data", config);
    }
    
    /**
     * 根据name获取信息，仅管理员可访问完整配置。
     */
    @RequestMapping("/info")
    public R infoByName(@RequestParam String name, HttpServletRequest request){
        if(!isAdmin(request)) { return R.error(403, "只有管理员可以访问"); }
        ConfigEntity config = configService.selectOne(new EntityWrapper<ConfigEntity>().eq("name", name));
        return R.ok().put("data", config);
    }
    
    /**
     * 保存
     */
    @PostMapping("/save")
    public R save(@RequestBody ConfigEntity config, HttpServletRequest request){
        if(!isAdmin(request)) { return R.error(403, "只有管理员可以访问"); }
    	configService.insert(config);
        return R.ok();
    }

    /**
     * 修改
     */
    @RequestMapping("/update")
    public R update(@RequestBody ConfigEntity config, HttpServletRequest request){
        if(!isAdmin(request)) { return R.error(403, "只有管理员可以访问"); }
        configService.updateById(config);
        return R.ok();
    }

    /**
     * 删除
     */
    @RequestMapping("/delete")
    public R delete(@RequestBody Long[] ids, HttpServletRequest request){
        if(!isAdmin(request)) { return R.error(403, "只有管理员可以访问"); }
    	configService.deleteBatchIds(Arrays.asList(ids));
        return R.ok();
    }
}
