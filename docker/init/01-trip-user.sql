USE trip_user;
/*
 Navicat Premium Data Transfer

 Source Server         : 本地
 Source Server Type    : MySQL
 Source Server Version : 50549
 Source Host           : localhost:3306
 Source Schema         : trip-user

 Target Server Type    : MySQL
 Target Server Version : 50549
 File Encoding         : 65001

 Date: 13/10/2023 13:51:33
*/

drop database if exists trip_user;
create database trip_user;
use trip_user;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for user_info
-- ----------------------------
DROP TABLE IF EXISTS `user_info`;
CREATE TABLE `user_info`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `nickname` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL,
  `phone` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL,
  `email` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL,
  `password` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL,
  `gender` int(255) NULL DEFAULT NULL,
  `level` int(255) NULL DEFAULT NULL,
  `city` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL,
  `head_img_url` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL,
  `info` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL,
  `state` int(255) NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8 COLLATE = utf8_general_ci ROW_FORMAT = Compact;

-- ----------------------------
-- Records of user_info
-- ----------------------------
INSERT INTO `user_info` VALUES (1, 'dafei', '15111111111', 'dafeiyes@wolfcode.cn', '1111', 1, 1000, '广州', '/images/default.jpg', '广州最靓的仔', 0);
INSERT INTO `user_info` VALUES (2, 'xiaofei', '13700000001', 'xiaofeiyes@wolfcode.cn', '1111', 1, 0, '广州', '/images/default.jpg', '广州最靓的仔', 0);
INSERT INTO `user_info` VALUES (3, 'lyf', '13700000002', 'lyf@wolfcode.cn', '1111', 0, 11, '广州', '/images/test/personal/lyf.jpg', '广州最靓的妞', 0);
INSERT INTO `user_info` VALUES (4, 'qsz', '13700000003', 'qsz@wolfcode.cn', '1111', 0, 11, '广州', '/images/test/personal/qsz.jpg', '广州最靓的妞', 0);
INSERT INTO `user_info` VALUES (5, 'zhy', '13700000004', 'zhy@wolfcode.cn', '1111', 0, 11, '广州', '/images/test/personal/zhy.jpg', '广州最靓的妞', 0);
INSERT INTO `user_info` VALUES (6, '15111111112', '15111111112', NULL, 'E273634B8D169513F05AF434B04F6538', 0, 0, NULL, '/images/default.jpg', '这个人很懒, 什么都没写.', 0);

SET FOREIGN_KEY_CHECKS = 1;


CREATE TABLE `user_favor_strategies` (
  `user_id` bigint(20) NOT NULL COMMENT '用户id',
  `strategy_id` bigint(20) NOT NULL COMMENT '攻略id'
) ENGINE=InnoDB DEFAULT CHARSET=utf8 ROW_FORMAT=COMPACT COMMENT='用户收藏攻略表';
