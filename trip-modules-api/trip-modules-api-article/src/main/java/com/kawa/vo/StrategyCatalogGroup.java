package com.kawa.vo;

import com.kawa.entity.StrategyCatalog;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class StrategyCatalogGroup {

    private Long destId;
    private String destName;
    private List<StrategyCatalog> catalogList = new ArrayList<>();

    /**
     *
     * {
     *     "code": 200,
     *     "msg": "操作成功",
     *     "data": [
     *         {
     *             "destId": 355,
     *             "destName": "广州",
     *             "catalogList": [
     *                 {
     *                     "id": 1,
     *                     "destId": 355,
     *                     "destName": "广州",
     *                     "state": 0,
     *                     "name": "长隆度假区777",
     *                     "seq": 1,
     *                     "strategies": []
     *                 },
     *                 {
     *                     "id": 2,
     *                     "destId": 355,
     *                     "destName": "广州",
     *                     "state": 0,
     *                     "name": "最广州",
     *                     "seq": 2,
     *                     "strategies": []
     *                 },
     *                 {
     *                     "id": 3,
     *                     "destId": 355,
     *                     "destName": "广州",
     *                     "state": 0,
     *                     "name": "广式美味",
     *                     "seq": 3,
     *                     "strategies": []
     *                 }
     *             ]
     *
     *
     *
     *
     *
     */
}
