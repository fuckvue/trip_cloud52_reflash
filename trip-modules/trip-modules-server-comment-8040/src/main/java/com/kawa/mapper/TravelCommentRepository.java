package com.kawa.mapper;


import com.kawa.entity.TravelComment;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * 游记评论业务持久层
 */
public interface TravelCommentRepository extends MongoRepository<TravelComment, String> {


}
