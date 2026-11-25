package com.shengxu.controller;
import com.shengxu.dto.ApiResponse; import org.springframework.web.bind.annotation.*; import java.util.*;
import com.shengxu.dto.InspirationTemplateDtos.TemplateRequest;
import com.shengxu.dto.InspirationTemplateDtos.TemplateView;
import com.shengxu.dto.MusicDtos.PageView;
import com.shengxu.service.InspirationTemplateService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
@RestController @RequestMapping("/api/v1/templates") public class TemplateController {
 private final InspirationTemplateService templates;
 public TemplateController(InspirationTemplateService templates){this.templates=templates;}
 @GetMapping public ApiResponse<List<Map<String,String>>> list(){return ApiResponse.ok(List.of(t("海岸公路","夏日海边、公路旅行与明亮合成器","Pop","快乐"),t("深夜霓虹","克制的都市夜行节拍","Lo-fi","治愈"),t("破晓之前","鼓点推进的热血摇滚","Rock","热血"),t("月下长安","古琴与笛声交织的东方叙事","古风","治愈"),t("低频宣言","硬朗节拍和清晰说唱段落","HipHop","热血"),t("失重舞池","空间感合成器与有力低音","EDM","快乐")));}
 @GetMapping("/mine") public ApiResponse<PageView<TemplateView>> mine(Authentication auth,@RequestParam(required=false) String q,@RequestParam(required=false) String style,@RequestParam(required=false) String mood,@RequestParam(defaultValue="1") long page,@RequestParam(defaultValue="12") long pageSize){return ApiResponse.ok(templates.list((Long)auth.getPrincipal(),q,style,mood,page,pageSize));}
 @PostMapping("/mine") public ApiResponse<TemplateView> create(Authentication auth,@Valid @RequestBody TemplateRequest request){return ApiResponse.ok(templates.create((Long)auth.getPrincipal(),request));}
 @PutMapping("/mine/{id}") public ApiResponse<TemplateView> update(Authentication auth,@PathVariable Long id,@Valid @RequestBody TemplateRequest request){return ApiResponse.ok(templates.update((Long)auth.getPrincipal(),id,request));}
 @DeleteMapping("/mine/{id}") public ApiResponse<Void> delete(Authentication auth,@PathVariable Long id){templates.delete((Long)auth.getPrincipal(),id);return ApiResponse.ok(null);}
 private Map<String,String> t(String title,String prompt,String style,String mood){return Map.of("title",title,"prompt",prompt,"style",style,"mood",mood);}
}
