package com.example.project.service;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Service
@RequiredArgsConstructor // lombok의 기능중하나 final 필드 @NonNull 붙은 필드만 생성자에 포함된다.
public class S3Service {

	private final S3Client s3Client; // config 에서 만든 객체가 자동으로 주입함 @RequiredArgsConstructor

	@Value("${cloud.aws.s3.bucket}")
	private String bucket;
	
	public List<String> uploadFile(List<MultipartFile> files) {
		if (files == null || files.isEmpty()) {
			throw new RuntimeException("업로드할 파일이 없습니다.");
		}
		List<String> fileInfos = new ArrayList<>();
		try {
			for (MultipartFile file : files) {
				if (file.isEmpty()) {
					continue;
				}
				String original = file.getOriginalFilename();				
				if (original == null || !original.contains(".")) {
					continue;
				}
				
				if (original.contains("|") || original.contains(",")) {
				    throw new RuntimeException("파일명에 | 또는 , 문자는 사용할 수 없습니다.");
				}
				String ext = original.substring(original.lastIndexOf("."));
				String uuidFileName = UUID.randomUUID() + ext;
				String tempFileKey = "tempFile/" + uuidFileName;
				PutObjectRequest request = PutObjectRequest.builder()
				        .bucket(bucket)
				        .key(tempFileKey)
				        .contentType(file.getContentType())
				        .contentDisposition(
				            "attachment; filename=\"" +
				            URLEncoder.encode(original, StandardCharsets.UTF_8) +
				            "\""
				        ).build(); // 파일 다운로드용
				        
				s3Client.putObject(request, software.amazon.awssdk.core.sync.RequestBody.fromBytes(file.getBytes()));
				// tempFile/uuid.pdf|원본파일명.pdf
				fileInfos.add(tempFileKey + "|" + original);
			}
			return fileInfos;
		} catch (Exception e) {
			throw new RuntimeException("S3 업로드 중 오류가 발생했습니다 :" + e.getMessage());
		}
	}
	
	public String upload(MultipartFile file) {
	    if (file == null || file.isEmpty()) {
	        throw new RuntimeException("업로드할 이미지가 없습니다.");
	    }

	    try {
	    	String original = file.getOriginalFilename();
	    	String ext = original.substring(original.lastIndexOf("."));
	        String fileName = UUID.randomUUID() + ext;
	        String tempImsiKey = "tempImsi/" + fileName;

	        PutObjectRequest request = PutObjectRequest.builder()
	                .bucket(bucket)
	                .key(tempImsiKey)
	                .contentType(file.getContentType())
	                .build();

	        s3Client.putObject(
	                request,
	                software.amazon.awssdk.core.sync.RequestBody.fromBytes(file.getBytes())
	        );

	        return s3Client.utilities()
	                .getUrl(builder -> builder.bucket(bucket).key(tempImsiKey))
	                .toExternalForm();

	    } catch (IOException e) {
	        throw new RuntimeException("이미지 읽기 중 오류가 발생했습니다.");
	    } catch (Exception e) {
	        throw new RuntimeException("S3 업로드 중 오류가 발생했습니다.");
	    }
	}
	
	public boolean deleteFiles(List<String> deleteList) {
	    if (deleteList == null || deleteList.isEmpty()) {
	        return true;
	    }
	    try {
	        List<ObjectIdentifier> objects = deleteList.stream()
	                .map(key -> ObjectIdentifier.builder().key(key).build()).toList();

	        DeleteObjectsRequest request = DeleteObjectsRequest.builder().bucket(bucket)
	                .delete(Delete.builder().objects(objects).build()).build();

	        s3Client.deleteObjects(request); // 여러개 삭제
	        return true;
	    } catch (Exception e) {
	        return false;
	    }
	}
	
	public List<String> extractFileKey(String content, String folder){
	    List<String> keylist = new ArrayList<>();
	    Matcher matcher = Pattern.compile(folder + "/[^\"'\\s>]+").matcher(content);
	    while(matcher.find()) {
	        keylist.add(matcher.group());
	    }
	    return keylist;
	}
	
	public boolean movePostImg(String tempKey,String gubun) { // 임시 저장한데이터를 다시 옮김 그리고 삭제함
		String postKey = tempKey.replace("tempImsi/", "postImg/");
		// 복사
		try {
	    s3Client.copyObject(build ->
	    	  build.sourceBucket(bucket) // 복사할 원본버킷
	               .sourceKey(tempKey) // 복사할 파일 전체 경로
	               .destinationBucket(bucket) // 복사해서 넣을 버킷
	               .destinationKey(postKey) // 복사넣을 경로
	    );
	    // 기존 tempImsi 내용 삭제
	    if("register".equals(gubun)) {
	    	s3Client.deleteObject(build -> build.bucket(bucket).key(tempKey)); // 단일삭제	    	
	    }	    
	    return true;
	    
		}catch(Exception e) {
			return false;
		}
	}
	
	
	public boolean movePostFile(String tempKey,String gubun) { // 임시 저장한데이터를 다시 옮김 그리고 삭제함
		String postKey = tempKey.replace("tempFile/", "postFile/");
		// 복사
		try {
	    s3Client.copyObject(build ->
	    	  build.sourceBucket(bucket) // 복사할 원본버킷
	               .sourceKey(tempKey) // 복사할 파일 전체 경로
	               .destinationBucket(bucket) // 복사해서 넣을 버킷
	               .destinationKey(postKey) // 복사넣을 경로
	    );
	    if("register".equals(gubun)) {
	    	s3Client.deleteObject(build -> build.bucket(bucket).key(tempKey)); // 단일삭제	    	
	    }	    
	    return true;
	    
		}catch(Exception e) {
			return false;
		}
	}

}
