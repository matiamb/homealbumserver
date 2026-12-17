/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.homealbum.homealbumserver.service;

import com.homealbum.homealbumserver.model.MediaFile;
import com.homealbum.homealbumserver.repository.MediaFileRepository;
import com.homealbum.homealbumserver.dto.DiskSpaceResponse;
import com.homealbum.homealbumserver.dto.SyncRequest;
import com.homealbum.homealbumserver.dto.SyncResponse;
import java.io.IOException;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 *
 * @author matiambrosi
 */
@Service
@RequiredArgsConstructor
public class MediaFileService implements IMediaFileService{
    
    private final MediaFileRepository mediaFileRepository;
    @Value("${storage.base-path}")
    private String basePath;
    
    @Override
    public Boolean checkIfPhotoExists(String fileHash) {
        return mediaFileRepository.existsByFileHash(fileHash);
    }

    @Override
    public void saveFile(MultipartFile file, String fileHash, String folderName) throws Exception{
        if (checkIfPhotoExists(fileHash)){
            return;          
        }
        Path rootPath = getRootPath();
        String normalizedFolder = normalizeFolderPath(folderName);
        Path folderPath = rootPath.resolve(normalizedFolder).normalize();
        String fileName = file.getOriginalFilename();
        if (fileName == null || fileName.isBlank()){throw new IllegalArgumentException("Invalid file name");}
        Path filePath = folderPath.resolve(fileName).normalize();
        String fileType = file.getContentType();
        if (fileType == null){throw new IllegalArgumentException("File not supported");}
        if(!validateDiskSpace(file)) {
            throw new IOException("Disk space low");
        }
        if (!(fileType.startsWith("image/") || fileType.startsWith("video/"))){
            throw new IOException("File not supported");
        }
        if(!filePath.startsWith(rootPath)){
            throw new InvalidPathException( filePath.toString(), "Invalid folder path");
        }
        else {
                if(!Files.exists(folderPath)){
                    Files.createDirectories(folderPath);
                }
                Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
                MediaFile mediaFile = MediaFile.builder()
                        .fileHash(fileHash)
                        .fileName(fileName)
                        .folderName(normalizedFolder)
                        .mimeType(fileType)
                        .build();
                mediaFileRepository.save(mediaFile);
        }
    }

    @Override
    public void deleteMediaFile(List<String> fileHashList) throws IOException {
        List<MediaFile> mediaList = mediaFileRepository.findAllByFileHashIn(fileHashList);
        Path rootPath = getRootPath();
        for(MediaFile media : mediaList){
            String normalizedFolder = normalizeFolderPath(media.getFolderName());
            Path folderPath = Paths.get(basePath, normalizedFolder).toAbsolutePath().normalize();
            Path filePath = folderPath.resolve(media.getFileName()).normalize();
            Files.deleteIfExists(filePath);
            mediaFileRepository.delete(media);
            if(Files.isDirectory(folderPath) && !folderPath.equals(rootPath)){
                try(Stream<Path> files = Files.list(folderPath)){
                    if(files.findAny().isEmpty()){
                        Files.deleteIfExists(folderPath);
                    }
                }
            }
        }      
    }

    @Override
    public DiskSpaceResponse checkFileSystem() throws IOException {
        Path folderPath = Paths.get(basePath).toAbsolutePath().normalize();
        if(!Files.exists(folderPath)){
            Files.createDirectories(folderPath);
        }
        FileStore fileStore = Files.getFileStore(folderPath);

        long totalSpace = fileStore.getTotalSpace();
        long freeSpace = fileStore.getUsableSpace();
        long usedSpace = totalSpace - freeSpace;
        DiskSpaceResponse diskSpace = new DiskSpaceResponse(totalSpace, freeSpace, usedSpace);
        return diskSpace;
    }

    @Override
    public SyncResponse syncMediaFiles(SyncRequest request) {
        if (request == null || request.fileHashList() == null || request.fileHashList().isEmpty()) {
            return new SyncResponse(List.of(), Map.of());
        }
        List<String> requestedHashes = request.fileHashList();
        Set<String> uniqueRequested = new LinkedHashSet<>(requestedHashes);
        List<MediaFile> existingFiles = mediaFileRepository.findAllByFileHashIn(new ArrayList<>(uniqueRequested));
        Map<String, String> storedFolders = new LinkedHashMap<>();
        for (MediaFile media : existingFiles) {
            storedFolders.put(media.getFileHash(), normalizeFolderPath(media.getFolderName()));
        }
        List<String> missingHashes = new ArrayList<>();
        for (String hash : uniqueRequested) {
            if (!storedFolders.containsKey(hash)) {
                missingHashes.add(hash);
            }
        }
        return new SyncResponse(missingHashes, storedFolders);
    }

    private boolean validateDiskSpace(MultipartFile file) throws IOException{
        DiskSpaceResponse diskSpace = checkFileSystem();
        long fileSize = file.getSize();
        return fileSize < diskSpace.availableSpaceBytes();
    }
    private Path getRootPath() {
        return Paths.get(basePath).toAbsolutePath().normalize();
    }

    private String normalizeFolderPath(String rawFolder) {
        if (rawFolder == null || rawFolder.isBlank()) {
            return "";
        }
        String cleaned = rawFolder.trim().replace('\\', '/');
        Path rootPath = getRootPath();
        Path resolved = Paths.get(rootPath.toString(), cleaned).normalize();
        if (!resolved.startsWith(rootPath)) {
            throw new InvalidPathException(resolved.toString(), "Invalid folder path");
        }
        return rootPath.relativize(resolved).toString().replace('\\', '/');
    }
}
