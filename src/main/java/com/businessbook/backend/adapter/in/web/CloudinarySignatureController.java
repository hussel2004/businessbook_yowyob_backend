package com.businessbook.backend.adapter.in.web;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/uploads")
@Tag(name = "Uploads", description = "File upload endpoints")
public class CloudinarySignatureController {

    // Bean absent si credentials Cloudinary non configurées — voir CloudinaryConfig.
    @Autowired(required = false)
    private Cloudinary cloudinary;

    @Value("${cloudinary.cloud-name}")
    private String cloudName;

    @Value("${cloudinary.api-key}")
    private String apiKey;

    @Value("${cloudinary.api-secret}")
    private String apiSecret;

    @GetMapping("/signature")
    @Operation(summary = "Get upload signature", description = "Generate a signature for direct Cloudinary upload")
    public Mono<Map<String, Object>> getUploadSignature(
            @RequestParam(required = false) String folder,
            @RequestParam(required = false) String source) {

        if (cloudinary == null) {
            // Cloudinary non configuré : le frontend détecte des champs vides et
            // bascule sur l'upload proxifié (/api/uploads/{category} -> kernel-core).
            Map<String, Object> response = new HashMap<>();
            response.put("signature", "");
            response.put("timestamp", 0);
            response.put("cloudName", "");
            response.put("apiKey", "");
            response.put("folder", "");
            return Mono.just(response);
        }

        return Mono.fromCallable(() -> {
            long timestamp = System.currentTimeMillis() / 1000;
            String actualFolder = folder != null && !folder.isEmpty()
                    ? "businessbook/" + folder
                    : "businessbook";

            Map<String, Object> params = new HashMap<>();
            params.put("folder", actualFolder);
            params.put("timestamp", timestamp);

            // Use Cloudinary's apiSignRequest method
            String signature = cloudinary.apiSignRequest(params, apiSecret);

            Map<String, Object> response = new HashMap<>();
            response.put("signature", signature);
            response.put("timestamp", timestamp);
            response.put("cloudName", cloudName);
            response.put("apiKey", apiKey);
            response.put("folder", actualFolder);

            return response;
        });
    }
}
