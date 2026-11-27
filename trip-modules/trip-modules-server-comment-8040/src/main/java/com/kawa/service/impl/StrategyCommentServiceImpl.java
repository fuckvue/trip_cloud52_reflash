package com.kawa.service.impl;


import com.kawa.components.AuthenticationUtils;
import com.kawa.entity.StrategyComment;
import com.kawa.entity.UserInfo;
import com.kawa.exception.BusinessException;
import com.kawa.key.StrategyRedisKeyPrefix;
import com.kawa.mapper.StrategyCommentRepository;
import com.kawa.service.StrategyCommentService;
import com.kawa.utils.RedisCache;
import com.kawa.vo.CommentQueryVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * 攻略评论业务层接口业务实现类
 */
@Service
public class StrategyCommentServiceImpl implements StrategyCommentService {

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private AuthenticationUtils authenticationUtils;

    @Autowired
    private StrategyCommentRepository strategyCommentRepository;

    @Autowired
    private RedisCache redisCache;

    /**
     * 用户端-攻略详情-攻略查询分页攻略评论
     *
     * @param vo
     * @return
     */
    @Override
    public Page<StrategyComment> page(CommentQueryVO vo) {
        // 1. 拼接查询条件
        Criteria criteria = Criteria.where("strategyId").is(vo.getArticleId());

        // 2. 创建查询对象, 关联条件
        Query query = new Query();
        query.addCriteria(criteria);

        // 统计总数
        long total = mongoTemplate.count(query, StrategyComment.class);

        if (total == 0) {
            return Page.empty();
        }

        // 3. 设置分页参数
        // 计算分页参数
        PageRequest request = PageRequest.of(vo.getCurrent() - 1, vo.getSize());

        query.skip(request.getOffset()).limit(request.getPageSize());

        // 4. 按照时间排序
        query.with(Sort.by(Sort.Direction.DESC, "createTime"));

        // 5. 分页查询
        List<StrategyComment> list = mongoTemplate.find(query, StrategyComment.class);

        return new PageImpl<>(list, request, total);

    }

    /**
     * 用户端-攻略详情-添加攻略评论
     *
     * @param comment
     */
    @Override
    public void saveStrategyComment(StrategyComment comment) {
        // 获取当前登录的用户
        UserInfo user = authenticationUtils.getUser();

        if (user == null) {
            throw new BusinessException(5001, "用户未登录");
        }

        comment.setUserId(user.getId());
        comment.setNickname(user.getNickname());
        comment.setCity(user.getCity());
        comment.setLevel(user.getLevel());
        comment.setHeadImgUrl(user.getHeadImgUrl());
        comment.setCreateTime(new Date());

        // 保存到 mongodb
        strategyCommentRepository.save(comment);
    }

    /**
     * 攻略详情评论数+1
     *
     * @param strategyId
     * @param hashkey
     */
    @Override
    public void increReplynum(Long strategyId, String hashkey) {
        redisCache.hashIncrement(StrategyRedisKeyPrefix.STRATEGIES_STAT_DATA_MAP, hashkey, 1, strategyId + "");
    }
}
