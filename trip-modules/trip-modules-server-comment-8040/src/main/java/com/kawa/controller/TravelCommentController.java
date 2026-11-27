package com.kawa.controller;


import com.kawa.entity.TravelComment;
import com.kawa.service.TravelCommentService;
import com.kawa.utils.R;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 游记控制层
 */
@RestController
@RequestMapping("/travels")
public class TravelCommentController {


    @Autowired
    private TravelCommentService travelCommentService;


    /**
     * 用户端-旅游详情-查询评论和评论的评论
     */
    @GetMapping("/comments/query")
    public R<List<TravelComment>> getTravelComments(Long travelId) {
        return R.ok(travelCommentService.getTravelComments(travelId));
    }


    /**
     * 用户端-旅游详情-添加评论
     *
     * @param travelComment
     * @return
     */
    @PostMapping("/comments/save")
    public R<Boolean> saveComment(TravelComment travelComment) {
        return R.ok(travelCommentService.saveComment(travelComment));
    }


}
