package com.kawa.service;


import com.kawa.entity.StrategyComment;
import com.kawa.vo.CommentQueryVO;
import org.springframework.data.domain.Page;

/**
 * 攻略评论业务层接口
 */
public interface StrategyCommentService {

    //用户端-攻略详情-攻略查询分页攻略评论
    Page<StrategyComment> page(CommentQueryVO vo);

    //用户端-攻略详情-添加攻略评论
    void saveStrategyComment(StrategyComment comment);

    //用户端-添加评论-评论数+1
    void increReplynum(Long strategyId, String hashkey);

}
