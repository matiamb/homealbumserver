/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.homealbum.homealbumserver.service;

import com.homealbum.homealbumserver.dto.DiskSpaceResponse;
import com.homealbum.homealbumserver.dto.SyncRequest;
import com.homealbum.homealbumserver.dto.SyncResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

/**
 *
 * @author matiambrosi
 */
public interface IMediaFileService {
    Boolean checkIfPhotoExists(String fileHash);
    void saveFile(MultipartFile file, String hash, String folderName) throws Exception;
    void deleteMediaFile(List<String> fileHash) throws IOException;
    DiskSpaceResponse checkFileSystem() throws IOException;
    SyncResponse syncMediaFiles(SyncRequest request);
}
