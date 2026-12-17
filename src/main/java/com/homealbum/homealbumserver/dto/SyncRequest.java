/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.homealbum.homealbumserver.dto;

import java.util.List;

/**
 *
 * @author matiambrosi
 */
public record SyncRequest(
            List<String> fileHashList
        ) {
    
}
