package com.kawa.mapper;


import com.kawa.entity.StrategyComment;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * 攻略评论业务持久层
 */
public interface StrategyCommentRepository extends MongoRepository<StrategyComment, String> {
}
