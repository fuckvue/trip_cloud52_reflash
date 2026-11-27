package com.kawa.service.impl;


import com.kawa.components.AuthenticationUtils;
import com.kawa.entity.TravelComment;
import com.kawa.entity.UserInfo;
import com.kawa.exception.BusinessException;
import com.kawa.mapper.TravelCommentRepository;
import com.kawa.service.TravelCommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Optional;

/**
 * 游记评论业务层接口业务实现类
 */
@Service
public class TravelCommentServiceImpl implements TravelCommentService {


    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private TravelCommentRepository travelCommentRepository;

    @Autowired
    private AuthenticationUtils authenticationUtils;

    /**
     * 用户端-旅游详情-查询评论和评论的评论
     *
     * @param travelId
     * @return
     */
    @Override
    public List<TravelComment> getTravelComments(Long travelId) {
        //1根据游记id查询评论信息
        Query query = new Query()
                .addCriteria(Criteria.where("travelId").is(travelId))
                .with(Sort.by(Sort.Direction.DESC, "createTime"));

        List<TravelComment> travelComments = mongoTemplate.find(query, TravelComment.class);

        //2评论列表 查询 评论的评论
        for (TravelComment travelComment : travelComments) {
            TravelComment refComment = travelComment.getRefComment();
            if (refComment != null && refComment.getId() != null) {
                //根据评论id查询评论的评论
                //java8语法 表示 帮我们加了判断 if
                Optional<TravelComment> comment = travelCommentRepository.findById(refComment.getId());

                //如果为空 给该对象设置 值
                TravelComment commentOpt = comment.orElse(null);

                //3把评论的评论 设置到到 评论对象的 评论属性中
                travelComment.setRefComment(commentOpt);
            }

        }

        return travelComments;

    }

    /**
     * 用户端-旅游详情-添加评论
     *
     * @param travelComment
     * @return
     */
    @Override
    public Boolean saveComment(TravelComment travelComment) {
        // 1. 获取用户信息
        UserInfo user = authenticationUtils.getUser();

        if (user == null) {
            throw new BusinessException(5001, "用户未登录");
        }

        // 2. 补充前端没有传的参数
        travelComment.setUserId(user.getId());
        travelComment.setNickname(user.getNickname());
        travelComment.setCity(user.getCity());
        travelComment.setLevel(user.getLevel());
        travelComment.setHeadImgUrl(user.getHeadImgUrl());
        travelComment.setCreateTime(new Date());

        // 3. 设置类型
        if (travelComment.getRefComment() != null) {
            travelComment.setType(TravelComment.TRAVLE_COMMENT_TYPE);
        } else {
            travelComment.setType(TravelComment.TRAVLE_COMMENT_TYPE_COMMENT);
        }

        // 4. 保存评论
        TravelComment save = travelCommentRepository.save(travelComment);

        return save != null;

    }
}
