package com.controller;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.ResourceUtils;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.annotation.IgnoreAuth;
import com.baidu.aip.face.AipFace;
import com.baidu.aip.face.MatchRequest;
import com.baidu.aip.util.Base64Util;
import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.entity.ConfigEntity;
import com.service.CommonService;
import com.service.ConfigService;
import com.utils.BaiduUtil;
import com.utils.FileUtil;
import com.utils.R;

/**
 * 通用接口
 */
@RestController
public class CommonController{
	@Autowired
	private CommonService commonService;
	
	@Autowired
	private ConfigService configService;
	
	private static AipFace client = null;
	
	private static String BAIDU_DITU_AK = null;
	
	@RequestMapping("/location")
	public R location(String lng,String lat) {
		if(BAIDU_DITU_AK==null) {
			ConfigEntity config = configService.selectOne(new EntityWrapper<ConfigEntity>().eq("name", "baidu_ditu_ak"));
			BAIDU_DITU_AK = config == null ? null : config.getValue();
			if(BAIDU_DITU_AK==null) {
				return R.error("请在配置管理中正确配置baidu_ditu_ak");
			}
		}
		Map<String, String> map = BaiduUtil.getCityByLonLat(BAIDU_DITU_AK, lng, lat);
		return R.ok().put("data", map);
	}
	
	/**
	 * 人脸比对
	 * 
	 * @param face1 人脸1
	 * @param face2 人脸2
	 * @return
	 */
	@RequestMapping("/matchFace")
	public R matchFace(String face1, String face2) {
		if(client==null) {
			ConfigEntity apiKeyConfig = configService.selectOne(new EntityWrapper<ConfigEntity>().eq("name", "APIKey"));
			ConfigEntity secretKeyConfig = configService.selectOne(new EntityWrapper<ConfigEntity>().eq("name", "SecretKey"));
			if(apiKeyConfig == null || secretKeyConfig == null) {
				return R.error("请在配置管理中正确配置APIKey和SecretKey");
			}
			String APIKey = apiKeyConfig.getValue();
			String SecretKey = secretKeyConfig.getValue();
			String token = BaiduUtil.getAuth(APIKey, SecretKey);
			if(token==null) {
				return R.error("请在配置管理中正确配置APIKey和SecretKey");
			}
			client = new AipFace(null, APIKey, SecretKey);
			client.setConnectionTimeoutInMillis(2000);
			client.setSocketTimeoutInMillis(60000);
		}
		JSONObject res = null;
		try {
			File file1 = resolveUploadFile(face1);
			File file2 = resolveUploadFile(face2);
			if(file1 == null || file2 == null) {
				return R.error(400, "文件名不合法");
			}
			String img1 = Base64Util.encode(FileUtil.FileToByte(file1));
			String img2 = Base64Util.encode(FileUtil.FileToByte(file2));
			MatchRequest req1 = new MatchRequest(img1, "BASE64");
			MatchRequest req2 = new MatchRequest(img2, "BASE64");
			ArrayList<MatchRequest> requests = new ArrayList<MatchRequest>();
			requests.add(req1);
			requests.add(req2);
			res = client.match(requests);
		} catch (FileNotFoundException e) {
			return R.error("文件不存在");
		} catch (IOException e) {
			return R.error("文件读取失败");
		}
		if(res == null || !res.has("result") || res.isNull("result")) {
			return R.error("人脸比对失败");
		}
		return R.ok().put("data", com.alibaba.fastjson.JSONObject.parse(res.get("result").toString()));
	}

	private File resolveUploadFile(String fileName) throws IOException {
		if(fileName == null || !fileName.matches("[A-Za-z0-9._-]+") || fileName.contains("..")) {
			return null;
		}
		File upload = ResourceUtils.getFile("classpath:static/upload").getCanonicalFile();
		File file = new File(upload, fileName).getCanonicalFile();
		if(!file.getPath().startsWith(upload.getPath() + File.separator)) {
			return null;
		}
		return file;
	}
    
	/**
	 * 歌曲分类下拉选项。
	 *
	 * 旧版接口允许请求任意指定表名和列名，并把它们拼接进 SQL。
	 * 前端实际只调用 option/gequfenlei/gequfenlei，因此这里只保留
	 * 这一条服务端写死的查询；任意表读取、审核和统计接口已删除。
	 */
	@IgnoreAuth
	@RequestMapping("/option/{tableName}/{columnName}")
	public R getOption(@PathVariable("tableName") String tableName, @PathVariable("columnName") String columnName,String level,String parent) {
		if(!"gequfenlei".equals(tableName) || !"gequfenlei".equals(columnName)) {
			return R.error(403, "不允许的查询");
		}
		List<String> data = commonService.getOption(Collections.<String, Object>emptyMap());
		return R.ok().put("data", data);
	}
}
