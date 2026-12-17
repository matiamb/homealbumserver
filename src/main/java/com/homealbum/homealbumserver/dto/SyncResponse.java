/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.homealbum.homealbumserver.dto;

import java.util.List;
import java.util.Map;

/**
 *
 * @author matiambrosi
 */
public record SyncResponse(
            List<String> missingHashes,
            Map<String, String> storedFolders
        ) {
    
}
