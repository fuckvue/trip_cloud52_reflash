package com.kawa.controller;


import com.kawa.entity.StrategyComment;
import com.kawa.key.StrategyRedisKeyPrefix;
import com.kawa.service.StrategyCommentService;
import com.kawa.utils.R;
import com.kawa.utils.RedisCache;
import com.kawa.vo.CommentQueryVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 攻略评论控制层
 */
@RestController
@RequestMapping("/strategies")
public class StrategyCommentController {


    @Autowired
    private StrategyCommentService strategyCommentService;

    @Autowired
    private RedisCache redisCache;


    /**
     * 用户端-攻略详情-攻略查询分页攻略评论
     *
     * @param vo
     * @return
     */
    @GetMapping("/comments/query")
    public R<Page<StrategyComment>> query(CommentQueryVO vo) {
        return R.ok(strategyCommentService.page(vo));
    }


    /**
     * 用户端-攻略详情-添加攻略评论
     *
     * @param comment
     * @return
     */
    @PostMapping("/comments/save")
    public R<Boolean> saveStrategyComment(StrategyComment comment) {
        //1mongo存评论
        strategyCommentService.saveStrategyComment(comment);

        //2操作redis 增加评论数
        strategyCommentService.increReplynum(comment.getStrategyId(), "replynum");

        //3 redis 存 攻略id 用来 给数据同步使用
        StrategyRedisKeyPrefix.setNewData(comment.getStrategyId(), redisCache);

        return R.ok();
    }
}
