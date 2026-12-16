
package com.controller;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.ResourceUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.annotation.IgnoreAuth;
import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.entity.ConfigEntity;
import com.entity.EIException;
import com.service.ConfigService;
import com.utils.R;

/**
 * 上传文件映射表
 */
@RestController
@RequestMapping("file")
public class FileController{
	@Autowired
    private ConfigService configService;

	// 表单实际需要海报/头像、音乐和歌曲视频。主动内容和可执行文件一律拒绝。
	private static final Set<String> IMAGE_EXTENSIONS = new HashSet<String>(
			Arrays.asList("jpg", "jpeg", "png", "gif", "webp"));
	private static final Set<String> AUDIO_EXTENSIONS = new HashSet<String>(
			Arrays.asList("mp3", "wav", "ogg", "m4a", "aac", "flac"));
	private static final Set<String> VIDEO_EXTENSIONS = new HashSet<String>(
			Arrays.asList("mp4", "webm", "mov"));

	private File uploadDirectory() throws IOException {
		File path = new File(ResourceUtils.getURL("classpath:static").getPath());
		if(!path.exists()) {
		    path = new File("");
		}
		File upload = new File(path.getAbsolutePath(), "/upload/");
		if(!upload.exists()) {
		    upload.mkdirs();
		}
		return upload.getCanonicalFile();
	}

	private String extension(String fileName) {
		if(fileName == null) {
			return "";
		}
		int dot = fileName.lastIndexOf('.');
		return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
	}

	private boolean isAllowedExtension(String ext) {
		return IMAGE_EXTENSIONS.contains(ext) || AUDIO_EXTENSIONS.contains(ext)
				|| VIDEO_EXTENSIONS.contains(ext);
	}

	private boolean contentTypeMatches(String ext, String contentType) {
		if(StringUtils.isBlank(contentType)) {
			return false;
		}
		String type = contentType.toLowerCase(Locale.ROOT).split(";")[0].trim();
		if(IMAGE_EXTENSIONS.contains(ext)) {
			return type.startsWith("image/");
		}
		if(AUDIO_EXTENSIONS.contains(ext)) {
			return type.startsWith("audio/") || "application/ogg".equals(type);
		}
		return type.startsWith("video/");
	}

	/**
	 * 上传文件
	 */
	@RequestMapping("/upload")
	public R upload(@RequestParam("file") MultipartFile file,String type) throws Exception {
		if (file.isEmpty()) {
			throw new EIException("上传文件不能为空");
		}
		String fileExt = extension(file.getOriginalFilename());
		if(!isAllowedExtension(fileExt) || !contentTypeMatches(fileExt, file.getContentType())) {
			return R.error(400, "只允许上传图片、音频或视频文件");
		}
		File upload = uploadDirectory();
		String fileName = UUID.randomUUID().toString().replace("-", "") + "." + fileExt;
		File dest = new File(upload, fileName).getCanonicalFile();
		if(!dest.getPath().startsWith(upload.getPath() + File.separator)) {
			return R.error(400, "文件名不合法");
		}
		file.transferTo(dest);
		if(StringUtils.isNotBlank(type) && type.equals("1")) {
			ConfigEntity configEntity = configService.selectOne(new EntityWrapper<ConfigEntity>().eq("name", "faceFile"));
			if(configEntity==null) {
				configEntity = new ConfigEntity();
				configEntity.setName("faceFile");
				configEntity.setValue(fileName);
			} else {
				configEntity.setValue(fileName);
			}
			configService.insertOrUpdate(configEntity);
		}
		return R.ok().put("file", fileName);
	}
	
	/**
	 * 下载文件。只接受上传目录内的单个安全文件名。
	 */
	@IgnoreAuth
	@RequestMapping("/download")
	public ResponseEntity<byte[]> download(@RequestParam String fileName) {
		try {
			if(fileName == null || !fileName.matches("[A-Za-z0-9._-]+")
					|| fileName.contains("..") || !isAllowedExtension(extension(fileName))) {
				return new ResponseEntity<byte[]>(HttpStatus.BAD_REQUEST);
			}
			File upload = uploadDirectory();
			File file = new File(upload, fileName).getCanonicalFile();
			if(!file.getPath().startsWith(upload.getPath() + File.separator)) {
				return new ResponseEntity<byte[]>(HttpStatus.BAD_REQUEST);
			}
			if(file.isFile()){
				HttpHeaders headers = new HttpHeaders();
			    headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
			    headers.setContentDispositionFormData("attachment", file.getName());
			    return new ResponseEntity<byte[]>(FileUtils.readFileToByteArray(file),headers, HttpStatus.OK);
			}
			return new ResponseEntity<byte[]>(HttpStatus.NOT_FOUND);
		} catch (IOException e) {
			return new ResponseEntity<byte[]>(HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
}
