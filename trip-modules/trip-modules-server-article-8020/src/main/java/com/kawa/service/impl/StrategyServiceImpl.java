package com.kawa.service.impl;

import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.kawa.components.AuthenticationUtils;
import com.kawa.entity.*;
import com.kawa.exception.BusinessException;
import com.kawa.key.StrategyRedisKeyPrefix;
import com.kawa.mapper.StrategyMapper;
import com.kawa.qo.StrategyQuery;
import com.kawa.service.*;
import com.kawa.utils.DateUtils;
import com.kawa.utils.QiniuUtils;
import com.kawa.utils.RedisCache;
import com.kawa.vo.StrategyCondition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 *
 */
@Service
public class StrategyServiceImpl extends ServiceImpl<StrategyMapper, Strategy> implements StrategyService {

    @Autowired
    private StrategyMapper strategyMapper;

    @Autowired
    private QiniuUtils qiniuUtils;

    @Autowired
    private StrategyCatalogService strategyCatalogService;

    @Autowired
    private DestinationService destinationService;

    @Autowired
    private StrategyThemeService strategyThemeService;

    @Autowired
    private StrategyContentService strategyContentService;

    @Autowired
    private StrategyRankService strategyRankService;

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private AuthenticationUtils authenticationUtils;


    /**
     * 用户端+营运端 分页查询攻略文章
     *
     * @param qo
     * @return
     */
    @Override
    public Page<Strategy> queryPage(StrategyQuery qo) {


        //兼容 用户端
        //用户端-旅游攻略-旅游攻略分类列表

        //根据 类型 兼容用户端      根据  类型 1国内攻略 2国外攻略 3主题攻略 进行查询
        if (qo.getType() != null) {
            if (qo.getType() == 3) {
                //根据 主题 进行分类
                qo.setThemeId(qo.getRefid());
            } else {
                //根据  目的地 进行分类
                qo.setDestId(qo.getRefid());
            }
        }

        Page<Strategy> page = new Page<>(qo.getCurrent(), qo.getSize());

        QueryWrapper<Strategy> queryWrapper = new QueryWrapper<>();

        queryWrapper.like(!StringUtils.isEmpty(qo.getKeyword()), "title", qo.getKeyword());
        //兼容了 用户端 旅游攻略下的 根据主题进行分类
        queryWrapper.eq(qo.getThemeId() != null, "theme_id", qo.getThemeId());

        //兼容了 用户端 旅游攻略下的 根据主题进行分类
        queryWrapper.eq(qo.getDestId() != null, "dest_id", qo.getDestId());

        //排序
        queryWrapper.orderByDesc(qo.getOrderBy() != null && qo.getOrderBy().equals(StrategyQuery.ORDER_BY_VIEWNUM), "viewnum");
        queryWrapper.orderByDesc(qo.getOrderBy() != null && qo.getOrderBy().equals(StrategyQuery.ORDER_BY_CREATE_TIME), "create_time");

        Page<Strategy> strategyPage = strategyMapper.selectPage(page, queryWrapper);

        return strategyPage;
    }

    /**
     * 运营端-攻略管理-攻略明细管理-保存攻略
     *
     * @param strategy 攻略
     * @return
     */
    @Override
    public boolean saveStrategy(Strategy strategy) {

        //必须放在 保存 攻略之前 不然会影响到添加攻略内容的逻辑
        Long strategyId = strategy.getId();

        //1,2,3,4,5,6通用的 更新 或者保存 逻辑
        this.saveOrUpdateStrategy(strategy);

        // 7. 设置各种数量为0
        strategy.setViewnum(0);
        strategy.setSharenum(0);
        strategy.setThumbsupnum(0);
        strategy.setReplynum(0);
        strategy.setFavornum(0);

        // 8. 重新设置默认状态, 覆盖前端提交的值
        // todo 审核文章
        strategy.setState(0);


        // 9. 保存攻略对象, 得到攻略自增的 id
        int saveStrategy = strategyMapper.insert(strategy);

        // 10. 将攻略 id 设置到内容对象中, 并保存内容对象
        //通用的更新或者保存 攻略明细
        //通过初始的id判断该接口为 更新还是保存


        boolean saveStrategyContent = this.saveOrUpdateStrategyContent(strategy, strategyId);

        // 更新操作
        return saveStrategy >= 1 && saveStrategyContent;
    }

    /**
     * 运营端+用户端 攻略详情
     *
     * @param id
     * @return
     */
    @Override
    public Strategy detail(Long id) {

        //1_查询攻略对象
        Strategy strategy = strategyMapper.selectById(id);


        // 从 redis 中查询最新的统计数据
        Map<String, Object> statData = redisCache.getCacheMap(StrategyRedisKeyPrefix.STRATEGIES_STAT_DATA_MAP.fullKey(id + ""));
        if (statData != null) {
            //阅读数
            strategy.setViewnum((Integer) statData.get("viewnum"));
            //回复数
            strategy.setReplynum((Integer) statData.get("replynum"));
            //收藏数
            strategy.setFavornum((Integer) statData.get("favornum"));
            //分享数
            strategy.setSharenum((Integer) statData.get("sharenum"));
            //点赞数
            strategy.setThumbsupnum((Integer) statData.get("thumbsupnum"));
        }

        //2_查询攻略内容对象
        StrategyContent content = strategyContentService.getById(id);

        //3_设置内容对象到攻略对象中去
        strategy.setContent(content);

        return strategy;
    }

    /**
     * 运营端-攻略管理-攻略明细管理-上传图片
     *
     * @param multipartFile
     * @return
     */
    @Override
    public JSONObject uploadImg(MultipartFile multipartFile) {
        JSONObject result = new JSONObject();
        JSONObject error = new JSONObject();
        //1 校验前端是否传来图片
        if (multipartFile == null) {
            result.put("uploaded", 0);
            error.put("message", "请选择要上传的文件!");
            result.put("error", error);
            return result;
        }
        //2 组装上传图片的名称
        String filename = multipartFile.getOriginalFilename();

        //得到文件的后缀名
        String extensionName = StringUtils.getFilenameExtension(filename);
        //前缀名称
        String preName = UUID.randomUUID().toString().replace("-", "") + ".";
        //完整名称
        String fullName = preName + extensionName;

        //3 调用工具类进行文件上传
        try {
            qiniuUtils.upload2Qiniu(multipartFile.getBytes(), fullName);
        } catch (Exception e) {
            e.printStackTrace();
            result.put("uploaded", 0);
            error.put("message", "上传文件失败,请联系管理员!");
            result.put("error", error);
            return result;
        }

        //4 返回json对象
        result.put("uploaded", 1);
        result.put("fileName", fullName);
        result.put("url", qiniuUtils.domainName + fullName);
        return result;

    }

    /**
     * 更新攻略
     *
     * @param strategy
     * @return
     */
    @Override
    public boolean updateStrategy(Strategy strategy) {

        //通用的更新或者添加方法
        this.saveOrUpdateStrategy(strategy);

        //更新攻略
        boolean updateStrategy = super.updateById(strategy);

        //更新攻略内容
        boolean saveStrategyContent = this.saveOrUpdateStrategyContent(strategy, strategy.getId());

        //返回结果
        return updateStrategy && saveStrategyContent;

    }

    /**
     * 用户端-目的地-地区攻略的概述
     *
     * @param destId
     * @return
     */
    @Override
    public List<Strategy> groups(Long destId) {
        return strategyMapper.groups(destId);
    }

    /**
     * 用户端-旅游攻略-全部旅游攻略导航
     *
     * @return
     */
    @Override
    public Map<String, List<StrategyCondition>> conditions() {
        HashMap<String, List<StrategyCondition>> map = new HashMap<>();

        //1_查询国内的攻略导航
        List<StrategyCondition> chinaCondition = strategyMapper.conditions(StrategyCondition.ABROAD_NO);
        map.put(StrategyCondition.CHINA_CONDITION, chinaCondition);

        //2_查询国外的攻略导航
        List<StrategyCondition> abroadCondition = strategyMapper.conditions(StrategyCondition.ABROAD_YES);
        map.put(StrategyCondition.ABROAD_CONDITION, abroadCondition);

        //3_查询主题的攻略导航
        List<StrategyCondition> themeCondition = strategyMapper.themCondition();
        map.put(StrategyCondition.THEME_CONDITION, themeCondition);

        return map;
    }

    /**
     * 用户端-旅游攻略-排行榜单
     *
     * @return
     */
    @Override
    public Map<String, List<StrategyRank>> ranks() {
        HashMap<String, List<StrategyRank>> map = new HashMap<>();

        //1_查询国内的攻略排行
        List<StrategyRank> chinaRank = strategyRankService.rank(StrategyRank.TYPE_CHINA);
        map.put(StrategyRank.TYPE_CHINA_KEY, chinaRank);

        //2_查询国外的攻略排行
        List<StrategyRank> abroadRank = strategyRankService.rank(StrategyRank.TYPE_ABROAD);
        map.put(StrategyRank.TYPE_ABROAD_KEY, abroadRank);

        //3_查询主题的攻略排行
        List<StrategyRank> themeRank = strategyRankService.rank(StrategyRank.TYPE_HOT);
        map.put(StrategyRank.TYPE_HOT_KEY, themeRank);

        return map;
    }

    /**
     * 用户端-添加浏览数
     *
     * @param id
     */
    @Override
    public void addViewNum(Long id) {
        this.statDataIncr("viewnum", id);
    }

    /**
     * 通用方法
     * /回复数/点赞数/指定数/...
     *
     * @param hashKey
     * @param id
     */
    @Override
    public void statDataIncr(String hashKey, Long id) {
        redisCache.hashIncrement(StrategyRedisKeyPrefix.STRATEGIES_STAT_DATA_MAP, hashKey, 1, id + "");
    }

    /**
     * 用户端-攻略详情-添加评论后刷新最新的攻略数据
     *
     * @param id
     * @return
     */
    @Override
    public Map<String, Object> strategyData(Long id) {
        //拼接key
        String fullKey = StrategyRedisKeyPrefix.STRATEGIES_STAT_DATA_MAP.fullKey(id + "");
        //通过key 拿到 map
        Map<String, Object> cacheMap = redisCache.getCacheMap(fullKey);
        return cacheMap;
    }

    /**
     * 用户端-攻略详情-用户置顶 一天只能指定一次
     *
     * @param sid
     * @return
     */
    @Override
    public Boolean thumbnumIncr(Long sid) {
        //判断用户是否登录
        // 1. 获取当前登录的用户
        UserInfo user = authenticationUtils.getUser();

        if (null == user) {
            throw new BusinessException(5001, "用户未登录");
        }

        // 1. 查询 redis 记录, 判断是否已经置顶过, 如果有直接抛出异常
        // 设置key值
        StrategyRedisKeyPrefix keyPrefix = StrategyRedisKeyPrefix.STRATEGIES_TOP_MAP;

        //设置过期时间
        keyPrefix.setTimeout(DateUtils.getLastMillisSeconds()); //获取当前时间距离当前凌晨 间隔多少毫秒值

        //设置时间单位
        // 2. 否则先记录当前用户已经针对该文章置顶, 并设置过期时间为今天最后一秒
        // 获取到从当前时间开始->今天的最后一秒
        keyPrefix.setUnit(TimeUnit.MILLISECONDS);

        Long result = redisCache.hashIncrement(keyPrefix, user.getId() + "", 1, sid + "");

        if (result > 1) {
            // 说明之前已经存过值了
            throw new BusinessException(5001, "当天已经置顶啦,请明日操作置顶");
        }

        // 3. 置顶数+1
        this.statDataIncr("thumbsupnum", sid);

        //3 redis 存 攻略id 用来 给数据同步使用
        //StrategyRedisKeyPrefix.setNewData(sid,redisCache);

        return true;

    }


    /**
     * 通用的更新或者保存 攻略明细
     *
     * @param strategy
     * @return
     */
    private boolean saveOrUpdateStrategyContent(Strategy strategy, Long strategyId) {
        strategy.getContent().setId(strategy.getId());
        //保存
        if (strategyId == null) {
            return strategyContentService.save(strategy.getContent());
        } else {
            //更新操作
            return strategyContentService.updateById(strategy.getContent());
        }
    }

    /**
     * 1,2,3,4,5,6通用的 更新 或者保存 逻辑
     *
     * @param strategy
     */
    private void saveOrUpdateStrategy(Strategy strategy) {
        // 1. 完成封面图片的上传, 且得到 url 后重新设置到 cover 属性中
        saveImg(strategy);

        // 2. 补充分类名称
        getStrategyCatalogNmae(strategy);

        // 4. 基于目的地判断是否是国外
        isabroad(strategy);

        // 5. 查询主题, 设置主题名称
        setThemeName(strategy);
        //if ()

        // TODO 判断是更新还是新增

        // 6. 设置创建时间
        strategy.setCreateTime(new Date());
    }

    /**
     * 文件上传
     *
     * @param strategy
     */
    private void saveImg(Strategy strategy) {
        //判断前端 base64 字符串 是否为空
        if (!StringUtils.isEmpty(strategy.getCoverUrl())) {
            //得到 base64的字符串
            String coverUrl = strategy.getCoverUrl();
            //通过调用qiniuyun工具类进行文件上传
            String fullName = qiniuUtils.md5Save2Qiniu(coverUrl);
            //http:qiniuyunabc.jpg
            //后面在数据库中保存的 图片 为 文件网络地址
            strategy.setCoverUrl(qiniuUtils.domainName + fullName);

        }
    }

    /**
     * 补充分类名称
     *
     * @param strategy
     */
    private void getStrategyCatalogNmae(Strategy strategy) {
        //判断 分类id 不为空
        if (strategy.getCatalogId() != null) {
            //通过分类id查询分类对象
            StrategyCatalog strategyCatalog = strategyCatalogService.getById(strategy.getCatalogId());
            if (strategyCatalog != null) {
                //攻略对象set 分类名称属性
                strategy.setCatalogName(strategyCatalog.getName());

                // 3. 根据分类中的目的地id/名称设置到攻略对象中
                strategy.setDestId(strategyCatalog.getDestId());
                strategy.setDestName(strategyCatalog.getDestName());
            }
        }
    }


    /**
     * 基于目的地判断是否是国外
     *
     * @param strategy
     */
    private void isabroad(Strategy strategy) {

        //判断地区id是否为空
        if (strategy.getDestId() != null) {
            //通过地区id 查询地区对象
            List<Destination> destinationList = destinationService.getToastsDestination(strategy.getDestId());
            //地区列表不为空
            if (!CollectionUtils.isEmpty(destinationList)) {
                //第0条数据
                Destination destination = destinationList.get(0);
                //在国内 中国id = 1
                strategy.setIsabroad(destination.getId() == 1 ? Strategy.ABROAD_NO : Strategy.ABROAD_YES);
            }
        }
    }

    /**
     * 查询主题, 设置主题名称
     *
     * @param strategy
     */
    private void setThemeName(Strategy strategy) {
        //判断主题id不为空
        if (strategy.getThemeId() != null) {
            //通过主题id查询主题对象
            StrategyTheme strategyTheme = strategyThemeService.getById(strategy.getThemeId());
            //判断主题对象不为空的情况下
            if (strategyTheme != null) {
                //给攻略对象set 主题名称
                strategy.setThemeName(strategyTheme.getName());
            }
        }
    }
}




