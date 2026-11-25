package com.shengxu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shengxu.dto.InspirationTemplateDtos.TemplateRequest;
import com.shengxu.dto.InspirationTemplateDtos.TemplateView;
import com.shengxu.dto.MusicDtos.PageView;
import com.shengxu.entity.InspirationTemplate;
import com.shengxu.mapper.InspirationTemplateMapper;
import com.shengxu.utils.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Set;

@Service
public class InspirationTemplateService {
    private static final Set<String> MODELS = Set.of("suno-v6", "suno-v6-wild", "suno-v6-mini");
    private final InspirationTemplateMapper templates;

    public InspirationTemplateService(InspirationTemplateMapper templates) {
        this.templates = templates;
    }

    public PageView<TemplateView> list(Long userId, String q, String style, String mood, long page, long pageSize) {
        if (page < 1 || pageSize < 1) throw badRequest("分页参数必须大于零");
        if (q != null && q.length() > 200) throw badRequest("搜索内容不能超过 200 个字符");
        if ((style != null && style.length() > 80) || (mood != null && mood.length() > 40)) {
            throw badRequest("筛选内容过长");
        }
        var query = new LambdaQueryWrapper<InspirationTemplate>().eq(InspirationTemplate::getUserId, userId);
        if (q != null && !q.isBlank()) {
            String term = q.trim();
            query.and(w -> w.like(InspirationTemplate::getTitle, term).or().like(InspirationTemplate::getPrompt, term));
        }
        if (style != null && !style.isBlank()) query.eq(InspirationTemplate::getStyle, style.trim());
        if (mood != null && !mood.isBlank()) query.eq(InspirationTemplate::getMood, mood.trim());
        query.orderByDesc(InspirationTemplate::getUpdatedAt).orderByDesc(InspirationTemplate::getId);
        var result = templates.selectPage(new Page<>(page, Math.min(pageSize, 50)), query);
        return new PageView<>(result.getRecords().stream().map(InspirationTemplateService::view).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    public TemplateView create(Long userId, TemplateRequest request) {
        InspirationTemplate template = new InspirationTemplate();
        template.setId(IdWorker.getId());
        template.setUserId(userId);
        apply(template, request);
        template.setCreatedAt(LocalDateTime.now());
        template.setUpdatedAt(template.getCreatedAt());
        templates.insert(template);
        return view(template);
    }

    public TemplateView update(Long userId, Long id, TemplateRequest request) {
        InspirationTemplate template = owned(userId, id);
        apply(template, request);
        template.setUpdatedAt(LocalDateTime.now());
        if (templates.update(template, ownedQuery(userId, id)) != 1) throw notFound();
        return view(template);
    }

    public void delete(Long userId, Long id) {
        if (templates.delete(ownedQuery(userId, id)) != 1) throw notFound();
    }

    private InspirationTemplate owned(Long userId, Long id) {
        InspirationTemplate template = templates.selectOne(ownedQuery(userId, id));
        if (template == null) throw notFound();
        return template;
    }

    private LambdaQueryWrapper<InspirationTemplate> ownedQuery(Long userId, Long id) {
        return new LambdaQueryWrapper<InspirationTemplate>()
                .eq(InspirationTemplate::getId, id).eq(InspirationTemplate::getUserId, userId);
    }

    private void apply(InspirationTemplate template, TemplateRequest request) {
        String model = request.model() == null || request.model().isBlank() ? "suno-v6" : request.model().trim();
        if (!MODELS.contains(model)) throw badRequest("不支持的音乐模型");
        template.setTitle(request.title().trim());
        template.setPrompt(request.prompt().trim());
        template.setStyle(request.style().trim());
        template.setMood(request.mood().trim());
        template.setModel(model);
    }

    private static TemplateView view(InspirationTemplate template) {
        return new TemplateView(template.getId(), template.getTitle(), template.getPrompt(), template.getStyle(),
                template.getMood(), template.getModel(), template.getCreatedAt(), template.getUpdatedAt());
    }

    private BusinessException badRequest(String message) { return new BusinessException(HttpStatus.BAD_REQUEST, message); }
    private BusinessException notFound() { return new BusinessException(HttpStatus.NOT_FOUND, "模板不存在"); }
}
