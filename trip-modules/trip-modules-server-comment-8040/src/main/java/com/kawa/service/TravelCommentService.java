package com.kawa.service;


import com.kawa.entity.TravelComment;

import java.util.List;

/**
 * 游记评论业务层接口
 */
public interface TravelCommentService {

    //用户端-旅游详情-查询评论和评论的评论
    List<TravelComment> getTravelComments(Long travelId);

    //用户端-旅游详情-添加评论
    Boolean saveComment(TravelComment travelComment);

}
