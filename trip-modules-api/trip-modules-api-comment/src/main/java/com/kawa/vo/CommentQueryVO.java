package com.kawa.vo;

import com.kawa.qo.QueryObject;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CommentQueryVO extends QueryObject {

    private Long articleId;
}
