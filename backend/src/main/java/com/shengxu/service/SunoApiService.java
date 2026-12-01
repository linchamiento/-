package com.shengxu.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.shengxu.entity.MusicTask;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.*;

@Service
public class SunoApiService {
    private final RestClient client;
    private final String key;
    private final String model;

    public SunoApiService(RestClient.Builder builder,
                          @Value("${app.suno.base-url}") String base,
                          @Value("${app.suno.api-key}") String key,
                          @Value("${app.suno.model}") String model) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(30));
        this.client = builder.requestFactory(requestFactory).baseUrl(base).build();
        this.key = key;
        this.model = model;
    }

    public boolean configured() {
        return key != null && !key.isBlank();
    }

    public List<ProviderSong> create(MusicTask task) {
        return create(new CreateSongRequest(
                task.getPrompt(),
                task.getStyle(),
                task.getMood(),
                task.getVocalType(),
                task.getLanguage(),
                task.getLyricsMode(),
                task.getInputLyrics(),
                task.getSongTitle(),
                task.getNegativeTags(),
                task.getModelVersion(),
                task.getSourceClipId(),
                task.getSourceType(),
                task.getSourceAudioUrl(),
                task.getSourceTitle(),
                task.getWeirdness(),
                task.getStyleWeight(),
                task.getDuration(),
                task.getVariety(),
                task.getAudioWeight(),
                Integer.valueOf(1).equals(task.getMaxMode()),
                task.getVoiceId(),
                task.getSoundType(),
                task.getSoundBpm(),
                task.getSoundKey(),
                Integer.valueOf(1).equals(task.getSoundLoop())
        ));
    }

    public List<ProviderSong> create(CreateSongRequest req) {
        String effectiveModel = (req.requestedModel() == null || req.requestedModel().isBlank())
                ? model
                : req.requestedModel().trim();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", effectiveModel);
        body.put("wait_completion", false);
        boolean instrumental = "INSTRUMENTAL".equals(req.vocal());
        body.put("instrumental", instrumental);
        if (Boolean.TRUE.equals(req.maxMode())) {
            body.put("max_mode", true);
        }

        boolean customMode = "CUSTOM".equalsIgnoreCase(req.sourceType());
        String styleDescription = customMode
                ? req.style()
                : String.join(", ",
                        req.style(),
                        req.mood() == null ? "" : req.mood(),
                        req.language() == null ? "" : req.language(),
                        req.prompt(),
                        req.negativeTags() == null ? "" : req.negativeTags());

        String path;
        if ("SOUND".equalsIgnoreCase(req.sourceType())) {
            path = "/api/music/sounds";
            body.clear();
            body.put("model", effectiveModel);
            body.put("description", req.prompt());
            if (req.soundType() != null && !req.soundType().isBlank()) {
                body.put("type", req.soundType());
            }
            body.put("loop", Boolean.TRUE.equals(req.soundLoop()));
            if (req.soundBpm() != null) body.put("bpm", req.soundBpm());
            if (req.soundKey() != null && !req.soundKey().isBlank()) body.put("key", req.soundKey());
        } else if (req.voiceId() != null && !req.voiceId().isBlank()) {
            path = "/api/music/voice-profile/cover";
            body.put("voice_id", req.voiceId());
            body.put("lyrics", "USER".equals(req.lyricsMode()) && !instrumental ? req.lyrics() : req.prompt());
            body.put("style_requirements", styleDescription);
            body.put("cover_requirements", styleDescription);
            body.put("model", effectiveModel);
            body.put("max_mode", Boolean.TRUE.equals(req.maxMode()));
            body.put("waitAudio", false);
            applyCommonOptionalFields(body, req, true);
        } else if (req.sourceClipId() != null && !req.sourceClipId().isBlank()) {
            path = "/api/music/generate-from-source";
            body.put("sourceClipId", req.sourceClipId());
            if (req.sourceAudioUrl() != null && !req.sourceAudioUrl().isBlank()) body.put("sourceAudioUrl", req.sourceAudioUrl());
            if (req.sourceTitle() != null && !req.sourceTitle().isBlank()) body.put("sourceTitle", req.sourceTitle());
            body.put("prompt", "USER".equals(req.lyricsMode()) && !instrumental ? req.lyrics() : req.prompt());
            body.put("customMode", "USER".equals(req.lyricsMode()));
            body.put("style", styleDescription);
            body.put("instrumental", instrumental);
            if (req.title() != null && !req.title().isBlank()) body.put("title", req.title());
            if (req.negativeTags() != null && !req.negativeTags().isBlank()) body.put("negativeTags", req.negativeTags());
            body.put("waitAudio", false);
            body.put("lyricsMode", req.lyricsMode());
            if ("MALE".equals(req.vocal()) || "FEMALE".equals(req.vocal())) {
                body.put("vocalGender", "MALE".equals(req.vocal()) ? "m" : "f");
            }
            if (req.weirdness() != null) body.put("weirdnessConstraint", req.weirdness() / 100.0);
            if (req.styleWeight() != null) body.put("styleWeight", req.styleWeight() / 100.0);
            if (req.duration() != null) body.put("duration", req.duration());
            if (req.variety() != null) body.put("variety", req.variety());
            if (req.audioWeight() != null) body.put("audio_weight", req.audioWeight());
        } else if ("CUSTOM".equalsIgnoreCase(req.sourceType()) || "USER".equals(req.lyricsMode())) {
            path = "/api/music/create/custom";
            body.put("lyrics", instrumental ? "" : req.lyrics());
            body.put("style_tags", styleDescription);
            body.put("instrumental", instrumental);
            body.put("wait_completion", false);
            applyCommonOptionalFields(body, req, false);
            if ("MALE".equals(req.vocal()) || "FEMALE".equals(req.vocal())) {
                body.put("vocal_gender", "MALE".equals(req.vocal()) ? "m" : "f");
            }
            if (Boolean.TRUE.equals(req.maxMode())) {
                body.put("max_mode", true);
            }
        } else {
            path = "/api/music/create";
            String voice = instrumental ? "纯音乐"
                    : "MALE".equals(req.vocal()) ? "男声"
                    : "FEMALE".equals(req.vocal()) ? "女声" : null;
            body.put("description", voice == null ? styleDescription : String.join("，", styleDescription, voice));
        }

        JsonNode response = client.post()
                .uri(path)
                .header("Authorization", "Bearer " + key)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class);
        return songs(response);
    }

    private void applyCommonOptionalFields(Map<String, Object> body, CreateSongRequest req, boolean voiceCover) {
        if (req.title() != null && !req.title().isBlank()) {
            body.put(voiceCover ? "title" : "song_title", req.title());
        }
        if (req.negativeTags() != null && !req.negativeTags().isBlank()) body.put("negative_tags", req.negativeTags());
        if (req.weirdness() != null) body.put("weirdness_constraint", req.weirdness() / 100.0);
        if (req.styleWeight() != null) body.put("style_weight", req.styleWeight() / 100.0);
        if (req.duration() != null) body.put("duration", req.duration());
        if (req.variety() != null) body.put("variety", req.variety());
        if (req.audioWeight() != null) body.put("audio_weight", req.audioWeight());
    }

    public List<ProviderSong> query(Collection<String> ids) {
        Map<String, Object> body = Map.of("model", model, "song_ids", String.join(",", ids));
        JsonNode response = client.post()
                .uri("/api/music/query")
                .header("Authorization", "Bearer " + key)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class);
        return songs(response);
    }

    private List<ProviderSong> songs(JsonNode response) {
        List<JsonNode> nodes = new ArrayList<>();
        collectSongNodes(response, nodes);
        List<ProviderSong> out = new ArrayList<>();
        for (JsonNode n : nodes) {
            String id = text(n, "song_id", text(n, "id", null));
            if (id == null || id.isBlank()) continue;
            out.add(new ProviderSong(
                    id,
                    text(n, "song_title", text(n, "title", "未命名作品")),
                    text(n, "status", "pending"),
                    text(n, "audio_url", null),
                    text(n, "cover_url", text(n, "image_url", null)),
                    text(n, "lyrics", null),
                    text(n, "style_tags", null),
                    decimal(n, "duration"),
                    text(n, "model_version", text(n, "model", model)),
                    text(n, "error_message", null)
            ));
        }
        return out;
    }

    private void collectSongNodes(JsonNode node, List<JsonNode> out) {
        if (node == null || node.isNull()) return;
        if (node.isArray()) {
            for (JsonNode child : node) collectSongNodes(child, out);
            return;
        }
        if (!node.isObject()) return;
        if (node.has("song_id") || node.has("audio_url") || node.has("cover_url")) {
            out.add(node);
            return;
        }
        for (String keyName : List.of("data", "songs", "items", "clips", "tasks", "results", "song", "clip")) {
            if (node.has(keyName)) collectSongNodes(node.get(keyName), out);
        }
    }

    private String text(JsonNode n, String k, String fallback) {
        JsonNode v = n.get(k);
        return v == null || v.isNull() ? fallback : v.asText();
    }

    private BigDecimal decimal(JsonNode n, String k) {
        return n.hasNonNull(k) ? n.get(k).decimalValue() : null;
    }

    public record CreateSongRequest(
            String prompt,
            String style,
            String mood,
            String vocal,
            String language,
            String lyricsMode,
            String lyrics,
            String title,
            String negativeTags,
            String requestedModel,
            String sourceClipId,
            String sourceType,
            String sourceAudioUrl,
            String sourceTitle,
            Integer weirdness,
            Integer styleWeight,
            Integer duration,
            Integer variety,
            BigDecimal audioWeight,
            Boolean maxMode,
            String voiceId,
            String soundType,
            Integer soundBpm,
            String soundKey,
            Boolean soundLoop
    ) {}

    public record ProviderSong(
            String id,
            String title,
            String status,
            String audioUrl,
            String coverUrl,
            String lyrics,
            String styleTags,
            BigDecimal duration,
            String model,
            String error
    ) {}
}
